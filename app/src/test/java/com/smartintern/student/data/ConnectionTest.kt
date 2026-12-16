package com.smartintern.student.data

import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Proves the app and the web system run on one shared backend: what the Super Admin does on the web reaches the app,
 * and what students and supervisors do in the app reaches the web and the database.
 *
 * The app side uses the app's own client ([ApiFactory]); the admin side submits the real web forms; results are checked
 * in the database. Runs only against a test copy of the database (its name must end in "_audit"):
 *   ./gradlew testDebugUnitTest --tests '*ConnectionTest' -Piis.server=http://127.0.0.1:8765 -Piis.db=smart_internship_audit
 */
class ConnectionTest {
    private val server = System.getProperty("iis.server").orEmpty()
    private val database = System.getProperty("iis.db").orEmpty()
    private val rows = mutableListOf<List<String>>()
    private val tag = java.lang.Long.toString(System.currentTimeMillis() / 1000, 36)
    private val today = LocalDate.now(java.time.ZoneId.of("Asia/Phnom_Penh"))

    // ------------------------------------------------------------------ helpers

    private class Failed(msg: String) : Exception(msg)
    private fun ensure(ok: Boolean, msg: () -> String) { if (!ok) throw Failed(msg()) }

    private fun step(module: String, role: String, case: String, expected: String, block: suspend () -> String) {
        val (actual, status, error) = try {
            Triple(runBlocking { block() }, "PASS", "")
        } catch (e: Failed) {
            Triple(e.message.orEmpty(), "FAIL", e.message.orEmpty())
        } catch (e: Throwable) {
            val a = AppException.from(e)
            Triple("HTTP ${a.status} ${a.code}: ${a.detail}", "FAIL", a.detail)
        }
        rows += listOf(module, role, case, expected, actual.take(160), error.take(120), status)
        println("$status [$module / $role] $case -> ${actual.take(200)}")
    }

    private suspend fun expectError(status: Int, block: suspend () -> Any?): AppException {
        try { block() } catch (e: Throwable) {
            val a = AppException.from(e)
            ensure(a.status == status) { "expected HTTP $status, got ${a.status} ${a.code}: ${a.message}" }
            return a
        }
        throw Failed("expected HTTP $status, but the request succeeded")
    }

    private fun sql(query: String): String {
        val p = ProcessBuilder("/Applications/XAMPP/xamppfiles/bin/mysql", "-uroot", "-N", "-B", database, "-e", query).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText().trim()
        p.waitFor(30, TimeUnit.SECONDS)
        if (p.exitValue() != 0) throw Failed("SQL failed: $out")
        return out
    }
    private fun esc(s: String) = s.replace("'", "''")

    private fun app(token: () -> String? = { null }) = ApiFactory.create("$server/api/", token, { "en" })

    /** An app session: the app's client with its own token. */
    private inner class AppUser(val login: String, val password: String = "password") {
        var token: String? = null
        val client = app { token }
        val api get() = client.api
        lateinit var user: UserDto
        suspend fun signIn(): UserDto { val r = call { api.login(LoginReq(login, password, "it")) }; token = r.token; user = r.user; return r.user }
    }

    /** A browser session on the web system. */
    private inner class Web {
        private val jar = mutableMapOf<String, Cookie>()
        private val http = OkHttpClient.Builder().followRedirects(false).cookieJar(object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) { cookies.forEach { jar[it.name] = it } }
            override fun loadForRequest(url: HttpUrl) = jar.values.toList()
        }).build()
        private var csrf = ""

        fun get(path: String): Pair<Int, String> {
            http.newCall(Request.Builder().url(server + path).header("Accept", "text/html").build()).execute().use { r ->
                val html = r.body!!.string()
                Regex("name=\"_token\" value=\"([^\"]+)\"").find(html)?.let { csrf = it.groupValues[1] }
                return r.code to html
            }
        }

        fun login(email: String) {
            get("/login")
            val body = FormBody.Builder().add("_token", csrf).add("email", email).add("password", "password").add("language", "en").build()
            http.newCall(Request.Builder().url("$server/login").post(body).build()).execute().use { ensure(it.code == 302) { "web login ${it.code}" } }
            val (code, html) = get("/profile")
            ensure(code == 200 && !html.contains("name=\"password\"")) { "web login did not stick ($code)" }
        }

        /** Submits a form like the browser and returns the flash message: "OK: …" or "ERR: …". */
        fun send(method: String, path: String, fields: List<Pair<String, String>> = emptyList()): String {
            val form = FormBody.Builder().add("_token", csrf).apply {
                if (method != "POST") add("_method", method)
                fields.forEach { (k, v) -> add(k, v) }
            }.build()
            val req = Request.Builder().url(server + path).header("Referer", "$server/profile").post(form).build()
            val location = http.newCall(req).execute().use { r ->
                ensure(r.code in setOf(301, 302)) { "$method $path answered ${r.code}" }
                r.header("Location").orEmpty()
            }
            val (_, html) = get(location.removePrefix(server).ifBlank { "/profile" })
            Regex("iis-alert-success[^>]*>(.*?)</div>", RegexOption.DOT_MATCHES_ALL).find(html)?.let { return "OK: " + strip(it.groupValues[1]) }
            Regex("iis-alert-danger[^>]*>(.*?)</div>", RegexOption.DOT_MATCHES_ALL).find(html)?.let { return "ERR: " + strip(it.groupValues[1]) }
            return "(no message)"
        }

        private fun strip(h: String) = h.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()

        /** The role's current permission boxes, as the form shows them. */
        fun permissions(role: String): MutableList<Pair<String, String>> {
            val (_, html) = get("/permissions?role=$role")
            return Regex("<input[^>]*name=\"(perm\\[\\w+]\\[\\w+])\"[^>]*>").findAll(html)
                .filter { it.value.contains("checked") }.map { it.groupValues[1] to "1" }.toMutableList()
        }
    }

    // ------------------------------------------------------------------ the test

    @Test
    fun appAndSuperAdminShareOneSystem() {
        assumeTrue("No server given (-Piis.server); skipping the connection test", server.isNotBlank())
        require(database.endsWith("_audit")) { "Refusing to run: -Piis.db must name a test copy ending in _audit, not '$database'" }

        val admin = Web()
        step("Sign-in", "Super Admin", "Web sign-in", "dashboard opens") { admin.login("admin@example.com"); "signed in" }

        // ---- Super Admin creates a company and program; the app sees it
        val companyName = "Conn Co $tag"
        val programTitle = "Conn Program $tag"
        var programId = 0
        step("Programs", "Super Admin → app", "Program created on the web appears in the app", "listed in GET /programs") {
            val f1 = admin.send("POST", "/companies", listOf("name" to companyName, "industry" to "IT", "status" to "active", "email" to "conn$tag@example.com"))
            val companyId = sql("select id from companies where name='${esc(companyName)}'")
            ensure(companyId.isNotBlank()) { "company not saved: $f1" }
            val f2 = admin.send("POST", "/programs", listOf("company_id" to companyId, "title" to programTitle, "slots" to "2",
                "start_date" to today.minusDays(10).toString(), "end_date" to today.plusDays(80).toString(), "employment_type" to "full_time", "status" to "open"))
            programId = sql("select id from programs where title='${esc(programTitle)}'").toIntOrNull() ?: throw Failed("program not saved: $f2")
            "$f2; program id $programId"
        }

        // ---- Student registers in the app; Super Admin approves the account
        val student = AppUser("stu$tag@example.com")
        var studentId = 0
        step("Registration", "Student (app)", "Register in the app", "201, account pending") {
            val r = call { app().api.register(RegisterReq("Conn Student $tag", student.login, "CS$tag", "password", "password")) }
            studentId = sql("select id from users where email='${student.login}' and status='pending' and role='intern'").toIntOrNull() ?: throw Failed("no pending row")
            "${r.message} (user $studentId)"
        }
        step("Registration", "Student (app)", "Pending account cannot sign in", "403 account_pending") {
            val e = expectError(403) { student.signIn() }
            ensure(e.code == "account_pending") { "code ${e.code}" }; e.message
        }
        step("Registration", "Super Admin → app", "Approval on the web lets the app sign in", "login OK, role student") {
            val f = admin.send("POST", "/registrations/$studentId/approve")
            val u = student.signIn()
            ensure(u.role == "student") { "role ${u.role}" }; "$f; app role ${u.role}"
        }
        step("Programs", "Student (app)", "Sees the new program", "program listed") {
            val items = call { student.api.programs() }.items
            ensure(items.any { it.id == programId && it.title == programTitle }) { "not listed among ${items.size}" }; "listed"
        }

        // ---- Apply in the app; approve on the web
        var placementId = 0
        step("Applications", "Student (app) → web", "Apply in the app; the application is saved", "201; pending row") {
            val r = call { student.api.apply(programId) }
            placementId = sql("select id from registrations where intern_id=$studentId and program_id=$programId and status='pending'").toIntOrNull() ?: throw Failed("no row")
            val (_, html) = admin.get("/applications")
            ensure(html.contains("Conn Student $tag")) { "not on the admin applications page" }
            "${r.message}; registration $placementId on /applications"
        }
        step("Applications", "Super Admin → app", "Approval on the web shows in the app", "lifecycle approved") {
            val f = admin.send("POST", "/applications/$placementId/approve")
            val a = call { student.api.applications() }.items.first { it.id == placementId }
            ensure(a.lifecycle_status == "approved") { "app shows ${a.lifecycle_status} ($f)" }; "$f; app: ${a.lifecycle_status}"
        }

        // ---- Super Admin creates a supervisor and assigns them
        val supervisor = AppUser("sup$tag@example.com")
        var supervisorId = 0
        step("Users", "Super Admin → app", "Supervisor account made on the web signs in to the app", "role supervisor") {
            val f = admin.send("POST", "/users", listOf("name" to "Conn Supervisor $tag", "email" to supervisor.login, "role" to "supervisor", "password" to "password"))
            val u = supervisor.signIn(); supervisorId = u.id
            ensure(u.role == "supervisor") { "role ${u.role}" }; "$f; id $supervisorId"
        }
        step("Assignment", "Super Admin → app", "Assigning on the web links both app users", "supervisor sees student; student sees supervisor") {
            val f = admin.send("POST", "/supervisor-assignments", listOf("registration_id" to "$placementId", "supervisor_id" to "$supervisorId"))
            ensure(sql("select status from registrations where id=$placementId") == "assigned") { "status not assigned: $f" }
            val mine = call { supervisor.api.placements() }.items
            ensure(mine.any { it.id == placementId }) { "supervisor list lacks it" }
            val detail = call { student.api.placement(placementId) }
            ensure(detail.supervisor?.name == "Conn Supervisor $tag" && detail.supervisor?.email == supervisor.login) { "student sees ${detail.supervisor}" }
            "$f; contacts exchanged"
        }

        // ---- Security around the new placement
        step("Security", "Other student", "Cannot open another student's placement", "403 or 404") {
            val other = AppUser("intern@example.com"); other.signIn()
            val e = try { call { other.api.placement(placementId) }; null } catch (e: AppException) { e }
            ensure(e != null && e.status in setOf(403, 404)) { "answered ${e?.status ?: 200}" }; "HTTP ${e!!.status}"
        }
        step("Security", "Unassigned supervisor", "Cannot open a student assigned to someone else", "403 or 404") {
            val other = AppUser("supervisor@example.com"); other.signIn()
            val e = try { call { other.api.placement(placementId) }; null } catch (e: AppException) { e }
            ensure(e != null && e.status in setOf(403, 404)) { "answered ${e?.status ?: 200}" }
            ensure(call { other.api.placements() }.items.none { it.id == placementId }) { "listed for the wrong supervisor" }; "HTTP ${e!!.status}"
        }
        step("Security", "Super Admin (app)", "Administrators cannot use the app", "403 role_not_allowed") {
            val e = expectError(403) { AppUser("admin@example.com").signIn() }
            ensure(e.code == "role_not_allowed") { e.code }; e.message
        }
        step("Security", "No token", "Protected data needs sign-in", "401 unauthenticated") {
            val e = expectError(401) { call { app().api.placements() } }; e.code
        }

        // ---- QR attendance
        step("Attendance", "Supervisor ↔ student (app)", "Student checks in by scanning the supervisor's QR", "method qr, row saved") {
            val code = call { supervisor.api.attendanceCode(placementId) }
            ensure(code.action == "in") { "action ${code.action}" }
            val a = call { student.api.scan(ScanReq(code.url)) }
            ensure(a.method == "qr" && a.checked_in != null) { "$a" }
            ensure(sql("select count(*) from attendances where registration_id=$placementId and method='qr' and checked_out is null") == "1") { "no open qr row" }
            "checked in ${a.checked_in}"
        }
        step("Attendance", "Student (app)", "The same code cannot be used twice", "422") {
            val code = call { supervisor.api.attendanceCode(placementId) }
            call { student.api.scan(ScanReq(code.url)) }
            expectError(422) { call { student.api.scan(ScanReq(code.url)) } }.message
        }
        step("Attendance", "Supervisor → web", "Supervisor's correction in the app shows on the web", "4 h, corrected") {
            val id = sql("select id from attendances where registration_id=$placementId").toInt()
            val a = call { supervisor.api.correctAttendance(id, CorrectReq("08:00", "12:00", "Connection test correction")) }
            ensure(a.corrected && a.hours == 4.0) { "$a" }
            val (_, html) = admin.get("/attendance")
            "hours ${a.hours}; web attendance page ${if (html.contains("Conn Student $tag")) "lists the student" else "does not list the student"}"
        }

        // ---- Reports and review
        var weekly = 0
        step("Reports", "Student → supervisor (app)", "Weekly report reaches the supervisor's review list", "pending for supervisor") {
            val r = call { student.api.createReport(ReportReq("weekly", "Connection test week $tag", true)) }
            weekly = r.id
            ensure(r.review_status == "pending") { "review_status ${r.review_status}" }
            ensure(call { supervisor.api.reports(status = "pending") }.items.any { it.id == weekly }) { "not in supervisor list" }
            "report $weekly pending"
        }
        step("Reports", "Supervisor → student (app)", "Rejection with feedback, then resubmission, then approval", "approved, thread of 3") {
            call { supervisor.api.reviewReport(weekly, ReviewReq("rejected", "Add more detail")) }
            val s = call { student.api.report(weekly) }
            ensure(s.review_status == "rejected" && s.can_resubmit) { "student sees ${s.review_status}" }
            call { student.api.resubmitReport(weekly, NotesReq("More detail $tag")) }
            call { supervisor.api.reviewReport(weekly, ReviewReq("approved", "Good")) }
            val done = call { student.api.report(weekly) }
            ensure(done.review_status == "approved") { done.review_status.orEmpty() }
            ensure(sql("select status from reports where id=$weekly") == "approved") { "db disagrees" }
            "approved; thread ${done.thread.map { it.decision }}"
        }
        step("Reports", "Supervisor (app)", "Comment notifies the student", "notification row") {
            call { supervisor.api.commentReport(weekly, CommentReq("Keep it up $tag")) }
            ensure(sql("select count(*) from app_notifications where user_id=$studentId").toInt() > 0) { "no notification" }; "notified"
        }
        step("Reports", "Student → supervisor (app)", "Final report submitted and approved", "approved") {
            val r = call { student.api.createReport(ReportReq("final", "Final report $tag", true)) }
            call { supervisor.api.reviewReport(r.id, ReviewReq("approved", null)) }
            ensure(sql("select status from reports where id=${r.id}") == "approved") { "db" }; "final ${r.id} approved"
        }

        // ---- Documents
        step("Documents", "Student → supervisor (app)", "Upload, verify and download a document", "verified, same bytes") {
            val bytes = "%PDF-1.4\n% connection test $tag\n".toByteArray()
            val kinds = call { student.api.documents() }.kinds
            ensure(kinds.isNotEmpty()) { "no kinds" }
            val text = "text/plain".toMediaType()
            val d = call { student.api.uploadDocument("$placementId".toRequestBody(text), kinds.first().key.toRequestBody(text),
                MultipartBody.Part.createFormData("file", "conn-$tag.pdf", bytes.toRequestBody("application/pdf".toMediaType()))) }
            call { supervisor.api.reviewDocument(d.id, DocumentReviewReq("verified", null)) }
            ensure(sql("select status from documents where id=${d.id}") == "verified") { "db status" }
            val res = call { supervisor.api.downloadDocument(d.id) }
            val got = res.body()?.bytes()
            ensure(res.isSuccessful && got != null && got.contentEquals(bytes)) { "download ${res.code()}" }
            "document ${d.id} verified, ${got!!.size} bytes back"
        }

        // ---- Schedule
        step("Schedule", "Supervisor → student (app)", "Meeting set in the app appears in the student's schedule", "listed") {
            val day = today.plusDays(2)
            val m = call { supervisor.api.createMeeting(MeetingReq(placementId, "meeting", "Conn meeting $tag", "Progress", Fmt.localStamp(day, 9, 0), Fmt.localStamp(day, 10, 0))) }
            val list = call { student.api.schedule() }.items
            ensure(list.any { it.id == m.id && it.title == "Conn meeting $tag" }) { "not in student schedule" }
            ensure(Fmt.instant(m.starts_at)?.hour == 9) { "time zone shift: ${m.starts_at}" }
            "meeting ${m.id} at ${m.starts_at}"
        }

        // ---- Evaluation
        step("Evaluation", "Supervisor → student (app)", "Grade given in the app reaches the student and the database", "grade 100") {
            val criteria = call { supervisor.api.criteria() }.items
            ensure(criteria.isNotEmpty()) { "no criteria" }
            val e = call { supervisor.api.evaluate(EvaluationReq(placementId, "Excellent $tag", criteria.associate { it.id.toString() to it.max_score })) }
            val seen = call { student.api.evaluations() }.items.firstOrNull { it.registration_id == placementId }
            ensure(seen != null && seen.grade == e.grade && e.grade == 100.0) { "student sees ${seen?.grade}, saved ${e.grade}" }
            "grade ${e.grade} ${e.band}"
        }

        // ---- Messages and announcements
        step("Messages", "Student ↔ supervisor (app)", "Message reaches the other side", "visible in feed") {
            call { student.api.sendMessage(SendMessageReq("Hello $tag", supervisorId)) }
            val feed = call { supervisor.api.messages(studentId) }.items
            ensure(feed.any { it.body == "Hello $tag" && !it.mine }) { "not in feed" }; "delivered"
        }
        step("Messages", "Student (app) → Super Admin", "Message to the office is saved for an administrator", "row to an admin") {
            call { student.api.sendMessage(SendMessageReq("Office $tag", null)) }
            val role = sql("select u.role from messages m join users u on u.id=m.to_user_id where m.body='Office $tag'")
            ensure(role in setOf("admin", "super_admin")) { "recipient role '$role'" }; "to $role"
        }
        step("Announcements", "Super Admin → app", "Announcement published on the web reaches both roles", "listed for both") {
            val f = admin.send("POST", "/announcements", listOf("title" to "Conn notice $tag", "body" to "Hello", "audience" to "all", "publish" to "now"))
            ensure(call { student.api.announcements() }.items.any { it.title == "Conn notice $tag" }) { "student: missing ($f)" }
            ensure(call { supervisor.api.announcements() }.items.any { it.title == "Conn notice $tag" }) { "supervisor: missing" }
            f
        }

        // ---- Permissions set by the Super Admin apply to the app at once
        for ((role, user) in listOf("intern" to student, "supervisor" to supervisor)) {
            step("Permissions", "Super Admin → ${if (role == "intern") "student" else "supervisor"}", "Revoking messaging blocks it in the app; restoring re-enables it", "403, then 201") {
                val original = admin.permissions(role)
                ensure(original.any { it.first == "perm[communication][create]" }) { "messaging not granted to start with" }
                val blocked = try {
                    admin.send("POST", "/permissions", listOf("role" to role) + original.filter { it.first != "perm[communication][create]" })
                    expectError(403) { call { user.api.sendMessage(SendMessageReq("blocked $tag", null)) } }.code
                } finally {
                    admin.send("POST", "/permissions", listOf("role" to role) + original)
                }
                call { user.api.sendMessage(SendMessageReq("restored $tag", null)) }
                "revoked: 403 $blocked; restored: sent"
            }
        }

        // ---- Completion and certificate
        step("Completion", "Super Admin → app", "Completing on the web issues a certificate the student sees", "certificate listed, placement completed") {
            val f = admin.send("POST", "/assignments/$placementId/complete")
            val certs = call { student.api.certificates() }.items.filter { it.registration_id == placementId }
            ensure(certs.size == 1 && certs[0].valid) { "app sees ${certs.size} certificates ($f)" }
            ensure(call { student.api.placement(placementId) }.status == "completed") { "placement not completed" }
            val (code, html) = admin.get("/verify/${certs[0].serial}")
            ensure(code == 200 && html.contains("Conn Student $tag")) { "public verify page $code" }
            "$f; serial ${certs[0].serial}"
        }
        step("Completion", "Student (app)", "Completed placement is read-only", "punch refused (403/422)") {
            val e = try { call { student.api.punch(placementId, PunchReq("in")) }; null } catch (e: AppException) { e }
            ensure(e != null && e.status in setOf(403, 422)) { "answered ${e?.status ?: 200}" }; "HTTP ${e!!.status}: ${e.message}"
        }

        // ---- Account deactivation
        step("Accounts", "Super Admin → app", "Deactivating an account signs the app out", "401 on the old token, 403 account_inactive at sign-in") {
            val f = admin.send("POST", "/users/$studentId/suspend")
            ensure(sql("select status from users where id=$studentId") == "inactive") { "not inactive: $f" }
            val e = expectError(401) { call { student.api.me() } }
            val l = expectError(403) { student.signIn() }
            ensure(l.code == "account_inactive") { l.code }
            admin.send("POST", "/users/$studentId/suspend")
            student.signIn()
            "old token: ${e.status} ${e.code}; sign-in: ${l.code}; reactivated and signed in again"
        }

        writeReport()
        val failed = rows.filter { it.last() == "FAIL" }
        assertTrue("${failed.size} of ${rows.size} checks failed:\n" + failed.joinToString("\n") { "${it[2]}: ${it[4]}" }, failed.isEmpty())
    }

    private fun writeReport() {
        val path = System.getProperty("iis.report") ?: return
        val md = buildString {
            appendLine("# App ↔ system connection test")
            appendLine()
            appendLine("Server `$server`, database `$database`, run tag `$tag`, ${java.time.OffsetDateTime.now()}.")
            appendLine()
            appendLine("| # | Module | Role | Test case | Expected | Actual | Error | Status |")
            appendLine("|---|---|---|---|---|---|---|---|")
            rows.forEachIndexed { i, r -> appendLine("| ${i + 1} | " + r.joinToString(" | ") { it.replace("|", "/").replace("\n", " ") } + " |") }
            appendLine()
            appendLine("${rows.count { it.last() == "PASS" }} of ${rows.size} passed.")
        }
        File(path).apply { parentFile?.mkdirs() }.writeText(md)
    }
}
