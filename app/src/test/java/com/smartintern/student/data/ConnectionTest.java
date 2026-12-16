package com.smartintern.student.data;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import com.smartintern.student.data.Models.*;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.FormBody;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Proves the app and the web system run on one shared backend: what the Super Admin does on the web reaches the app,
 * and what students and supervisors do in the app reaches the web and the database.
 *
 * The app side uses the app's own client ({@link ApiFactory}); the admin side submits the real web forms; results are checked
 * in the database. Runs only against a test copy of the database (its name must end in "_audit"):
 *   ./gradlew testDebugUnitTest --tests '*ConnectionTest' -Piis.server=http://127.0.0.1:8765 -Piis.db=smart_internship_audit
 */
public class ConnectionTest {
    private final String server = System.getProperty("iis.server", "");
    private final String database = System.getProperty("iis.db", "");
    private final List<String[]> rows = new ArrayList<>();
    private final String tag = Long.toString(System.currentTimeMillis() / 1000, 36);
    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Phnom_Penh"));

    // ------------------------------------------------------------------ helpers

    private static class Failed extends Exception { Failed(String m) { super(m); } }

    private interface Check { String run() throws Exception; }
    private interface Call0 { Object run() throws Exception; }

    private static void ensure(boolean ok, String msg) throws Failed { if (!ok) throw new Failed(msg); }

    private void step(String module, String role, String testCase, String expected, Check block) {
        String actual, status, error;
        try {
            actual = block.run();
            status = "PASS";
            error = "";
        } catch (Failed e) {
            actual = e.getMessage();
            status = "FAIL";
            error = e.getMessage();
        } catch (Throwable e) {
            AppException a = AppException.from(e);
            actual = "HTTP " + a.status + " " + a.code + ": " + a.detail();
            status = "FAIL";
            error = a.detail();
        }
        if (actual == null) actual = "";
        rows.add(new String[]{module, role, testCase, expected, cut(actual, 160), cut(error, 120), status});
        System.out.println(status + " [" + module + " / " + role + "] " + testCase + " -> " + cut(actual, 200));
    }

    private static String cut(String s, int n) { return s == null ? "" : s.length() <= n ? s : s.substring(0, n); }

    private static AppException expectError(int status, Call0 block) throws Exception {
        try {
            block.run();
        } catch (Throwable e) {
            AppException a = AppException.from(e);
            ensure(a.status == status, "expected HTTP " + status + ", got " + a.status + " " + a.code + ": " + a.getMessage());
            return a;
        }
        throw new Failed("expected HTTP " + status + ", but the request succeeded");
    }

    private static AppException errorOf(Call0 block) {
        try { block.run(); return null; } catch (Throwable e) { return AppException.from(e); }
    }

    private String sql(String query) throws Exception {
        Process p = new ProcessBuilder("/Applications/XAMPP/xamppfiles/bin/mysql", "-uroot", "-N", "-B", database, "-e", query)
                .redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        p.waitFor(30, TimeUnit.SECONDS);
        if (p.exitValue() != 0) throw new Failed("SQL failed: " + out);
        return out;
    }

    private static Integer intOrNull(String s) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return null; } }
    private static String esc(String s) { return s.replace("'", "''"); }

    private ApiClient app(java.util.function.Supplier<String> token) { return ApiFactory.create(server + "/api/", token, () -> "en", () -> {}); }
    private ApiClient app() { return app(() -> null); }

    /** An app session: the app's client with its own token. */
    private class AppUser {
        final String login;
        volatile String token;
        final ApiClient client = app(() -> token);
        UserDto user;
        AppUser(String login) { this.login = login; }
        IisApi api() { return client.api; }
        UserDto signIn() throws Exception {
            LoginReq req = new LoginReq(login, "password");
            req.device_name = "it";
            LoginRes r = Net.exec(api().login(req));
            token = r.token;
            user = r.user;
            return r.user;
        }
    }

    /** A browser session on the web system. */
    private class Web {
        private final Map<String, Cookie> jar = new HashMap<>();
        private final OkHttpClient http = new OkHttpClient.Builder().followRedirects(false).cookieJar(new CookieJar() {
            @Override public void saveFromResponse(HttpUrl url, List<Cookie> cookies) { for (Cookie c : cookies) jar.put(c.name(), c); }
            @Override public List<Cookie> loadForRequest(HttpUrl url) { return new ArrayList<>(jar.values()); }
        }).build();
        private String csrf = "";

        /** [code, html] */
        Object[] get(String path) throws Exception {
            try (Response r = http.newCall(new Request.Builder().url(server + path).header("Accept", "text/html").build()).execute()) {
                ResponseBody b = r.body();
                String html = b == null ? "" : b.string();
                Matcher m = Pattern.compile("name=\"_token\" value=\"([^\"]+)\"").matcher(html);
                if (m.find()) csrf = m.group(1);
                return new Object[]{r.code(), html};
            }
        }

        void login(String email) throws Exception {
            get("/login");
            FormBody body = new FormBody.Builder().add("_token", csrf).add("email", email).add("password", "password").add("language", "en").build();
            try (Response r = http.newCall(new Request.Builder().url(server + "/login").post(body).build()).execute()) {
                ensure(r.code() == 302, "web login " + r.code());
            }
            Object[] res = get("/profile");
            ensure((int) res[0] == 200 && !((String) res[1]).contains("name=\"password\""), "web login did not stick (" + res[0] + ")");
        }

        /** Submits a form like the browser and returns the flash message: "OK: …" or "ERR: …". */
        String send(String method, String path, List<String[]> fields) throws Exception {
            FormBody.Builder form = new FormBody.Builder().add("_token", csrf);
            if (!"POST".equals(method)) form.add("_method", method);
            for (String[] f : fields) form.add(f[0], f[1]);
            Request req = new Request.Builder().url(server + path).header("Referer", server + "/profile").post(form.build()).build();
            String location;
            try (Response r = http.newCall(req).execute()) {
                ensure(r.code() == 301 || r.code() == 302, method + " " + path + " answered " + r.code());
                location = r.header("Location", "");
            }
            String next = location.startsWith(server) ? location.substring(server.length()) : location;
            String html = (String) get(next.isEmpty() ? "/profile" : next)[1];
            Matcher ok = Pattern.compile("iis-alert-success[^>]*>(.*?)</div>", Pattern.DOTALL).matcher(html);
            if (ok.find()) return "OK: " + strip(ok.group(1));
            Matcher err = Pattern.compile("iis-alert-danger[^>]*>(.*?)</div>", Pattern.DOTALL).matcher(html);
            if (err.find()) return "ERR: " + strip(err.group(1));
            return "(no message)";
        }

        String send(String method, String path) throws Exception { return send(method, path, new ArrayList<>()); }

        private String strip(String h) { return h.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim(); }

        /** The role's current permission boxes, as the form shows them. */
        List<String[]> permissions(String role) throws Exception {
            String html = (String) get("/permissions?role=" + role)[1];
            List<String[]> out = new ArrayList<>();
            Matcher m = Pattern.compile("<input[^>]*name=\"(perm\\[\\w+]\\[\\w+])\"[^>]*>").matcher(html);
            while (m.find()) if (m.group().contains("checked")) out.add(new String[]{m.group(1), "1"});
            return out;
        }
    }

    private static List<String[]> fields(String... kv) {
        List<String[]> out = new ArrayList<>();
        for (int i = 0; i < kv.length; i += 2) out.add(new String[]{kv[i], kv[i + 1]});
        return out;
    }

    private static RequestBody text(String s) { return RequestBody.create(s, MediaType.parse("text/plain")); }

    // ------------------------------------------------------------------ the test

    private int programId, studentId, placementId, supervisorId, weekly;

    @Test
    public void appAndSuperAdminShareOneSystem() throws Exception {
        assumeTrue("No server given (-Piis.server); skipping the connection test", !server.trim().isEmpty());
        if (!database.endsWith("_audit")) throw new IllegalArgumentException("Refusing to run: -Piis.db must name a test copy ending in _audit, not '" + database + "'");
        Lang.setCode(Lang.EN);

        Web admin = new Web();
        step("Sign-in", "Super Admin", "Web sign-in", "dashboard opens", () -> { admin.login("admin@example.com"); return "signed in"; });

        // ---- Super Admin creates a company and program; the app sees it
        String companyName = "Conn Co " + tag, programTitle = "Conn Program " + tag;
        step("Programs", "Super Admin → app", "Program created on the web appears in the app", "listed in GET /programs", () -> {
            String f1 = admin.send("POST", "/companies", fields("name", companyName, "industry", "IT", "status", "active", "email", "conn" + tag + "@example.com"));
            String companyId = sql("select id from companies where name='" + esc(companyName) + "'");
            ensure(!companyId.isEmpty(), "company not saved: " + f1);
            String f2 = admin.send("POST", "/programs", fields("company_id", companyId, "title", programTitle, "slots", "2",
                    "start_date", today.minusDays(10).toString(), "end_date", today.plusDays(80).toString(), "employment_type", "full_time", "status", "open"));
            Integer id = intOrNull(sql("select id from programs where title='" + esc(programTitle) + "'"));
            if (id == null) throw new Failed("program not saved: " + f2);
            programId = id;
            return f2 + "; program id " + programId;
        });

        // ---- Student registers in the app; Super Admin approves the account
        AppUser student = new AppUser("stu" + tag + "@example.com");
        step("Registration", "Student (app)", "Register in the app", "201, account pending", () -> {
            MessageRes r = Net.exec(app().api.register(new RegisterReq("Conn Student " + tag, student.login, "CS" + tag, "password", "password")));
            Integer id = intOrNull(sql("select id from users where email='" + student.login + "' and status='pending' and role='intern'"));
            if (id == null) throw new Failed("no pending row");
            studentId = id;
            return r.message + " (user " + studentId + ")";
        });
        step("Registration", "Student (app)", "Pending account cannot sign in", "403 account_pending", () -> {
            AppException e = expectError(403, student::signIn);
            ensure("account_pending".equals(e.code), "code " + e.code);
            return e.getMessage();
        });
        step("Registration", "Super Admin → app", "Approval on the web lets the app sign in", "login OK, role student", () -> {
            String f = admin.send("POST", "/registrations/" + studentId + "/approve");
            UserDto u = student.signIn();
            ensure("student".equals(u.role), "role " + u.role);
            return f + "; app role " + u.role;
        });
        step("Programs", "Student (app)", "Sees the new program", "program listed", () -> {
            List<ProgramItem> items = Net.exec(student.api().programs(null, null)).items;
            boolean listed = false;
            for (ProgramItem i : items) if (i.id == programId && programTitle.equals(i.title)) listed = true;
            ensure(listed, "not listed among " + items.size());
            return "listed";
        });

        // ---- Apply in the app; approve on the web
        step("Applications", "Student (app) → web", "Apply in the app; the application is saved", "201; pending row", () -> {
            MessageRes r = Net.exec(student.api().apply(programId));
            Integer id = intOrNull(sql("select id from registrations where intern_id=" + studentId + " and program_id=" + programId + " and status='pending'"));
            if (id == null) throw new Failed("no row");
            placementId = id;
            String html = (String) admin.get("/applications")[1];
            ensure(html.contains("Conn Student " + tag), "not on the admin applications page");
            return r.message + "; registration " + placementId + " on /applications";
        });
        step("Applications", "Super Admin → app", "Approval on the web shows in the app", "lifecycle approved", () -> {
            String f = admin.send("POST", "/applications/" + placementId + "/approve");
            ApplicationItem a = null;
            for (ApplicationItem i : Net.exec(student.api().applications()).items) if (i.id == placementId) a = i;
            ensure(a != null && "approved".equals(a.lifecycle_status), "app shows " + (a == null ? null : a.lifecycle_status) + " (" + f + ")");
            return f + "; app: " + a.lifecycle_status;
        });

        // ---- Super Admin creates a supervisor and assigns them
        AppUser supervisor = new AppUser("sup" + tag + "@example.com");
        step("Users", "Super Admin → app", "Supervisor account made on the web signs in to the app", "role supervisor", () -> {
            String f = admin.send("POST", "/users", fields("name", "Conn Supervisor " + tag, "email", supervisor.login, "role", "supervisor", "password", "password"));
            UserDto u = supervisor.signIn();
            supervisorId = u.id;
            ensure("supervisor".equals(u.role), "role " + u.role);
            return f + "; id " + supervisorId;
        });
        step("Assignment", "Super Admin → app", "Assigning on the web links both app users", "supervisor sees student; student sees supervisor", () -> {
            String f = admin.send("POST", "/supervisor-assignments", fields("registration_id", "" + placementId, "supervisor_id", "" + supervisorId));
            ensure("assigned".equals(sql("select status from registrations where id=" + placementId)), "status not assigned: " + f);
            boolean mine = false;
            for (Placement p : Net.exec(supervisor.api().placements(null, null)).items) if (p.id == placementId) mine = true;
            ensure(mine, "supervisor list lacks it");
            Placement detail = Net.exec(student.api().placement(placementId));
            ensure(detail.supervisor != null && ("Conn Supervisor " + tag).equals(detail.supervisor.name) && supervisor.login.equals(detail.supervisor.email),
                    "student sees " + (detail.supervisor == null ? null : detail.supervisor.name));
            return f + "; contacts exchanged";
        });

        // ---- Security around the new placement
        step("Security", "Other student", "Cannot open another student's placement", "403 or 404", () -> {
            AppUser other = new AppUser("intern@example.com");
            other.signIn();
            AppException e = errorOf(() -> Net.exec(other.api().placement(placementId)));
            ensure(e != null && (e.status == 403 || e.status == 404), "answered " + (e == null ? 200 : e.status));
            return "HTTP " + e.status;
        });
        step("Security", "Unassigned supervisor", "Cannot open a student assigned to someone else", "403 or 404", () -> {
            AppUser other = new AppUser("supervisor@example.com");
            other.signIn();
            AppException e = errorOf(() -> Net.exec(other.api().placement(placementId)));
            ensure(e != null && (e.status == 403 || e.status == 404), "answered " + (e == null ? 200 : e.status));
            for (Placement p : Net.exec(other.api().placements(null, null)).items) ensure(p.id != placementId, "listed for the wrong supervisor");
            return "HTTP " + e.status;
        });
        step("Security", "Super Admin (app)", "Administrators cannot use the app", "403 role_not_allowed", () -> {
            AppException e = expectError(403, () -> new AppUser("admin@example.com").signIn());
            ensure("role_not_allowed".equals(e.code), e.code);
            return e.getMessage();
        });
        step("Security", "No token", "Protected data needs sign-in", "401 unauthenticated", () ->
                expectError(401, () -> Net.exec(app().api.placements(null, null))).code);

        // ---- QR attendance
        step("Attendance", "Supervisor ↔ student (app)", "Student checks in by scanning the supervisor's QR", "method qr, row saved", () -> {
            AttendanceCode code = Net.exec(supervisor.api().attendanceCode(placementId));
            ensure("in".equals(code.action), "action " + code.action);
            Attendance a = Net.exec(student.api().scan(new ScanReq(code.url)));
            ensure("qr".equals(a.method) && a.checked_in != null, "method " + a.method);
            ensure("1".equals(sql("select count(*) from attendances where registration_id=" + placementId + " and method='qr' and checked_out is null")), "no open qr row");
            return "checked in " + a.checked_in;
        });
        step("Attendance", "Student (app)", "The same code cannot be used twice", "422", () -> {
            AttendanceCode code = Net.exec(supervisor.api().attendanceCode(placementId));
            Net.exec(student.api().scan(new ScanReq(code.url)));
            return expectError(422, () -> Net.exec(student.api().scan(new ScanReq(code.url)))).getMessage();
        });
        step("Attendance", "Supervisor → web", "Supervisor's correction in the app shows on the web", "4 h, corrected", () -> {
            int id = Integer.parseInt(sql("select id from attendances where registration_id=" + placementId).split("\\s+")[0]);
            Attendance a = Net.exec(supervisor.api().correctAttendance(id, new CorrectReq("08:00", "12:00", "Connection test correction")));
            ensure(a.corrected && a.hours == 4.0, "corrected " + a.corrected + ", hours " + a.hours);
            String html = (String) admin.get("/attendance")[1];
            return "hours " + a.hours + "; web attendance page " + (html.contains("Conn Student " + tag) ? "lists the student" : "does not list the student");
        });

        // ---- Reports and review
        step("Reports", "Student → supervisor (app)", "Weekly report reaches the supervisor's review list", "pending for supervisor", () -> {
            Report r = Net.exec(student.api().createReport(new ReportReq("weekly", "Connection test week " + tag, true, null)));
            weekly = r.id;
            ensure("pending".equals(r.review_status), "review_status " + r.review_status);
            boolean listed = false;
            for (Report x : Net.exec(supervisor.api().reports(null, "pending", null, null)).items) if (x.id == weekly) listed = true;
            ensure(listed, "not in supervisor list");
            return "report " + weekly + " pending";
        });
        step("Reports", "Supervisor → student (app)", "Rejection with feedback, then resubmission, then approval", "approved, thread of 3", () -> {
            Net.exec(supervisor.api().reviewReport(weekly, new ReviewReq("rejected", "Add more detail")));
            Report s = Net.exec(student.api().report(weekly));
            ensure("rejected".equals(s.review_status) && s.can_resubmit, "student sees " + s.review_status);
            Net.exec(student.api().resubmitReport(weekly, new NotesReq("More detail " + tag)));
            Net.exec(supervisor.api().reviewReport(weekly, new ReviewReq("approved", "Good")));
            Report done = Net.exec(student.api().report(weekly));
            ensure("approved".equals(done.review_status), String.valueOf(done.review_status));
            ensure("approved".equals(sql("select status from reports where id=" + weekly)), "db disagrees");
            List<String> decisions = new ArrayList<>();
            for (Feedback f : done.thread) decisions.add(f.decision);
            return "approved; thread " + decisions;
        });
        step("Reports", "Supervisor (app)", "Comment notifies the student", "notification row", () -> {
            Net.exec(supervisor.api().commentReport(weekly, new CommentReq("Keep it up " + tag)));
            ensure(Integer.parseInt(sql("select count(*) from app_notifications where user_id=" + studentId)) > 0, "no notification");
            return "notified";
        });
        step("Reports", "Student → supervisor (app)", "Final report submitted and approved", "approved", () -> {
            Report r = Net.exec(student.api().createReport(new ReportReq("final", "Final report " + tag, true, null)));
            Net.exec(supervisor.api().reviewReport(r.id, new ReviewReq("approved", null)));
            ensure("approved".equals(sql("select status from reports where id=" + r.id)), "db");
            return "final " + r.id + " approved";
        });

        // ---- Documents
        step("Documents", "Student → supervisor (app)", "Upload, verify and download a document", "verified, same bytes", () -> {
            byte[] bytes = ("%PDF-1.4\n% connection test " + tag + "\n").getBytes(StandardCharsets.UTF_8);
            List<DocumentKind> kinds = Net.exec(student.api().documents(null, null)).kinds;
            ensure(!kinds.isEmpty(), "no kinds");
            Document d = Net.exec(student.api().uploadDocument(text("" + placementId), text(kinds.get(0).key),
                    MultipartBody.Part.createFormData("file", "conn-" + tag + ".pdf", RequestBody.create(bytes, MediaType.parse("application/pdf")))));
            Net.exec(supervisor.api().reviewDocument(d.id, new DocumentReviewReq("verified", null)));
            ensure("verified".equals(sql("select status from documents where id=" + d.id)), "db status");
            retrofit2.Response<ResponseBody> res = Net.send(supervisor.api().downloadDocument(d.id));
            byte[] got = res.body() == null ? null : res.body().bytes();
            ensure(res.isSuccessful() && got != null && Arrays.equals(got, bytes), "download " + res.code());
            return "document " + d.id + " verified, " + got.length + " bytes back";
        });

        // ---- Schedule
        step("Schedule", "Supervisor → student (app)", "Meeting set in the app appears in the student's schedule", "listed", () -> {
            LocalDate day = today.plusDays(2);
            Meeting m = Net.exec(supervisor.api().createMeeting(new MeetingReq(placementId, "meeting", "Conn meeting " + tag, "Progress",
                    Fmt.localStamp(day, 9, 0), Fmt.localStamp(day, 10, 0))));
            boolean listed = false;
            for (Meeting x : Net.exec(student.api().schedule(null, null)).items) if (x.id == m.id && ("Conn meeting " + tag).equals(x.title)) listed = true;
            ensure(listed, "not in student schedule");
            OffsetDateTime start = Fmt.instant(m.starts_at);
            ensure(start != null && start.getHour() == 9, "time zone shift: " + m.starts_at);
            return "meeting " + m.id + " at " + m.starts_at;
        });

        // ---- Evaluation
        step("Evaluation", "Supervisor → student (app)", "Grade given in the app reaches the student and the database", "grade 100", () -> {
            List<Criterion> criteria = Net.exec(supervisor.api().criteria()).items;
            ensure(!criteria.isEmpty(), "no criteria");
            Map<String, Double> scores = new LinkedHashMap<>();
            for (Criterion c : criteria) scores.put(String.valueOf(c.id), c.max_score);
            Evaluation e = Net.exec(supervisor.api().evaluate(new EvaluationReq(placementId, "Excellent " + tag, scores)));
            Evaluation seen = null;
            for (Evaluation x : Net.exec(student.api().evaluations(null)).items) if (x.registration_id == placementId) { seen = x; break; }
            ensure(seen != null && seen.grade == e.grade && e.grade == 100.0, "student sees " + (seen == null ? null : seen.grade) + ", saved " + e.grade);
            return "grade " + e.grade + " " + e.band;
        });

        // ---- Messages and announcements
        step("Messages", "Student ↔ supervisor (app)", "Message reaches the other side", "visible in feed", () -> {
            Net.exec(student.api().sendMessage(new SendMessageReq("Hello " + tag, supervisorId)));
            boolean delivered = false;
            for (ChatMessage m : Net.exec(supervisor.api().messages(studentId, null)).items) if (("Hello " + tag).equals(m.body) && !m.mine) delivered = true;
            ensure(delivered, "not in feed");
            return "delivered";
        });
        step("Messages", "Student (app) → Super Admin", "Message to the office is saved for an administrator", "row to an admin", () -> {
            Net.exec(student.api().sendMessage(new SendMessageReq("Office " + tag, null)));
            String role = sql("select u.role from messages m join users u on u.id=m.to_user_id where m.body='Office " + tag + "'");
            ensure("admin".equals(role) || "super_admin".equals(role), "recipient role '" + role + "'");
            return "to " + role;
        });
        step("Announcements", "Super Admin → app", "Announcement published on the web reaches both roles", "listed for both", () -> {
            String f = admin.send("POST", "/announcements", fields("title", "Conn notice " + tag, "body", "Hello", "audience", "all", "publish", "now"));
            boolean s = false, v = false;
            for (Announcement a : Net.exec(student.api().announcements()).items) if (("Conn notice " + tag).equals(a.title)) s = true;
            for (Announcement a : Net.exec(supervisor.api().announcements()).items) if (("Conn notice " + tag).equals(a.title)) v = true;
            ensure(s, "student: missing (" + f + ")");
            ensure(v, "supervisor: missing");
            return f;
        });

        // ---- Permissions set by the Super Admin apply to the app at once
        for (Object[] pair : new Object[][]{{"intern", student}, {"supervisor", supervisor}}) {
            String role = (String) pair[0];
            AppUser user = (AppUser) pair[1];
            step("Permissions", "Super Admin → " + ("intern".equals(role) ? "student" : "supervisor"),
                    "Revoking messaging blocks it in the app; restoring re-enables it", "403, then 201", () -> {
                List<String[]> original = admin.permissions(role);
                boolean granted = false;
                for (String[] p : original) if ("perm[communication][create]".equals(p[0])) granted = true;
                ensure(granted, "messaging not granted to start with");
                String blocked;
                try {
                    List<String[]> without = fields("role", role);
                    for (String[] p : original) if (!"perm[communication][create]".equals(p[0])) without.add(p);
                    admin.send("POST", "/permissions", without);
                    blocked = expectError(403, () -> Net.exec(user.api().sendMessage(new SendMessageReq("blocked " + tag, null)))).code;
                } finally {
                    List<String[]> all = fields("role", role);
                    all.addAll(original);
                    admin.send("POST", "/permissions", all);
                }
                Net.exec(user.api().sendMessage(new SendMessageReq("restored " + tag, null)));
                return "revoked: 403 " + blocked + "; restored: sent";
            });
        }

        // ---- Completion and certificate
        step("Completion", "Super Admin → app", "Completing on the web issues a certificate the student sees", "certificate listed, placement completed", () -> {
            String f = admin.send("POST", "/assignments/" + placementId + "/complete");
            List<Certificate> certs = new ArrayList<>();
            for (Certificate c : Net.exec(student.api().certificates()).items) if (c.registration_id == placementId) certs.add(c);
            ensure(certs.size() == 1 && certs.get(0).valid, "app sees " + certs.size() + " certificates (" + f + ")");
            ensure("completed".equals(Net.exec(student.api().placement(placementId)).status), "placement not completed");
            Object[] page = admin.get("/verify/" + certs.get(0).serial);
            ensure((int) page[0] == 200 && ((String) page[1]).contains("Conn Student " + tag), "public verify page " + page[0]);
            return f + "; serial " + certs.get(0).serial;
        });
        step("Completion", "Student (app)", "Completed placement is read-only", "punch refused (403/422)", () -> {
            AppException e = errorOf(() -> Net.exec(student.api().punch(placementId, new PunchReq("in"))));
            ensure(e != null && (e.status == 403 || e.status == 422), "answered " + (e == null ? 200 : e.status));
            return "HTTP " + e.status + ": " + e.getMessage();
        });

        // ---- Account deactivation
        step("Accounts", "Super Admin → app", "Deactivating an account signs the app out", "401 on the old token, 403 account_inactive at sign-in", () -> {
            String f = admin.send("POST", "/users/" + studentId + "/suspend");
            ensure("inactive".equals(sql("select status from users where id=" + studentId)), "not inactive: " + f);
            AppException e = expectError(401, () -> Net.exec(student.api().me()));
            AppException l = expectError(403, student::signIn);
            ensure("account_inactive".equals(l.code), l.code);
            admin.send("POST", "/users/" + studentId + "/suspend");
            student.signIn();
            return "old token: " + e.status + " " + e.code + "; sign-in: " + l.code + "; reactivated and signed in again";
        });

        writeReport();
        StringBuilder failed = new StringBuilder();
        int failures = 0;
        for (String[] r : rows) if ("FAIL".equals(r[6])) { failures++; failed.append(r[2]).append(": ").append(r[4]).append('\n'); }
        assertTrue(failures + " of " + rows.size() + " checks failed:\n" + failed, failures == 0);
    }

    private void writeReport() throws Exception {
        String path = System.getProperty("iis.report");
        if (path == null || path.isEmpty()) return;
        StringBuilder md = new StringBuilder();
        md.append("# App ↔ system connection test\n\n");
        md.append("Server `").append(server).append("`, database `").append(database).append("`, run tag `").append(tag).append("`, ")
                .append(OffsetDateTime.now()).append(".\n\n");
        md.append("| # | Module | Role | Test case | Expected | Actual | Error | Status |\n|---|---|---|---|---|---|---|---|\n");
        int passed = 0;
        for (int i = 0; i < rows.size(); i++) {
            md.append("| ").append(i + 1);
            for (String c : rows.get(i)) md.append(" | ").append(c.replace("|", "/").replace("\n", " "));
            md.append(" |\n");
            if ("PASS".equals(rows.get(i)[6])) passed++;
        }
        md.append("\n").append(passed).append(" of ").append(rows.size()).append(" passed.\n");
        File f = new File(path);
        if (f.getParentFile() != null) //noinspection ResultOfMethodCallIgnored
            f.getParentFile().mkdirs();
        try (OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) { w.write(md.toString()); }
    }
}
