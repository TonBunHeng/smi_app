package com.smartintern.student.ui.supervisor

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.smartintern.student.data.*
import com.smartintern.student.ui.*
import com.smartintern.student.ui.common.ProgressCard
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.OffsetDateTime

@Composable
fun SupervisorHome(nav: NavHostController, user: UserDto) {
    val vm = rememberData("v_home") { it.supervisorDashboard() }
    LaunchedEffect(Unit) { vm.refresh() }
    Page("សួស្តី ${user.name}", null, actions = {
        IconButton({ nav.navigate("notifications") }, Modifier.testTag("bell")) { Icon(Icons.Filled.Notifications, "Notifications") }
    }) { pad ->
        Loaded(vm, pad) { d ->
            val s = d.stats
            ListBody("v_home") {
                item {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("${s.students}", "និស្សិត", Blue, Modifier.weight(1f).testTag("stat_students")) { nav.tab("v_students") }
                        StatTile("${s.present_today}", "មកថ្ងៃនេះ", Green, Modifier.weight(1f)) { nav.navigate("attendance/0") }
                        StatTile("${s.reports_to_review}", "របាយការណ៍ត្រូវពិនិត្យ", Orange, Modifier.weight(1f).testTag("stat_reports")) { nav.tab("v_reviews") }
                    }
                }
                item {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("${s.documents_to_review}", "ឯកសារត្រូវពិនិត្យ", Teal, Modifier.weight(1f)) { nav.navigate("documents/0") }
                        StatTile("${s.needing_attention}", "ត្រូវយកចិត្តទុកដាក់", Color(0xFFC62828), Modifier.weight(1f)) { nav.navigate("monitoring") }
                        StatTile("${s.evaluations_due}", "ត្រូវវាយតម្លៃ", Blue, Modifier.weight(1f)) { nav.navigate("monitoring") }
                    }
                }
                item { SectionTitle("ត្រូវយកចិត្តទុកដាក់ · Needs attention") }
                if (d.attention.isEmpty()) item { WhiteCard { Text("គ្មាននិស្សិតត្រូវយកចិត្តទុកដាក់។", color = Muted) } }
                items(d.attention, key = { "a${it.id}" }) { p -> PlacementCard(p) { nav.navigate("placement/${p.id}") } }
                item { SectionTitle("ព្រឹត្តិការណ៍ខាងមុខ · Upcoming") }
                if (d.upcoming.isEmpty()) item { WhiteCard { Text("គ្មានការណាត់ជួប។", color = Muted) } }
                items(d.upcoming, key = { "m${it.id}" }) { m ->
                    WhiteCard(onClick = { nav.navigate("schedule") }) {
                        Text(m.title, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("${Fmt.dateTime(m.starts_at)} · ${m.student?.name.orEmpty()}", color = Muted, fontSize = 12.sp)
                    }
                }
                if (d.announcements.isNotEmpty()) {
                    item { SectionTitle("សេចក្តីប្រកាស · Announcements") }
                    items(d.announcements, key = { "n${it.id}" }) { a ->
                        WhiteCard(onClick = { nav.navigate("announcements") }) {
                            Text(a.title, fontWeight = FontWeight.SemiBold, color = Ink)
                            Text(a.body, color = Muted, fontSize = 12.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlacementCard(p: Placement, onClick: () -> Unit) {
    WhiteCard(Modifier.testTag("student_${p.id}"), onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(p.student?.name ?: "?")
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(p.student?.name.orEmpty(), fontWeight = FontWeight.Bold, color = Ink)
                Text("${p.program.title.orEmpty()} · ${p.company.name.orEmpty()}", color = Muted, fontSize = 12.sp, maxLines = 1)
                p.progress?.let { pr ->
                    Text("${pr.elapsed_percent}% · ${pr.days_attended} ថ្ងៃ · របាយការណ៍ ${pr.weekly_sent}/${pr.weekly_due}", color = Muted, fontSize = 11.sp)
                    pr.issues.firstOrNull()?.let { Text(it, color = Orange, fontSize = 11.sp, maxLines = 1) }
                }
            }
            StatusPill(p.status, p.status_label)
        }
    }
}

@Composable
fun StudentsList(nav: NavHostController) {
    var status by rememberSaveable { mutableStateOf("active") }
    var q by rememberSaveable { mutableStateOf("") }
    var search by remember { mutableStateOf(q) }
    val vm = rememberData("v_students:$status:$search") { it.placements(status, search.ifBlank { null }) }
    Page("និស្សិតរបស់ខ្ញុំ · Students", null) { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 12.dp, 16.dp, 0.dp).testTag("student_search"), singleLine = true,
                placeholder = { Text("ឈ្មោះ ឬអត្តលេខ") }, trailingIcon = { IconButton({ search = q }) { Icon(Icons.Filled.Search, "Search") } })
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("active" to "កំពុងអនុវត្ត", "completed" to "បានបញ្ចប់", "cancelled" to "លុបចោល").forEach { (k, label) ->
                    FilterChip(status == k, { status = k }, { Text(label) }, Modifier.testTag("filter_$k"))
                }
            }
            Loaded(vm) { res ->
                ListBody("students") {
                    if (res.items.isEmpty()) item { Empty("គ្មាននិស្សិតក្នុងបញ្ជីនេះ។") }
                    items(res.items, key = { it.id }) { p -> PlacementCard(p) { nav.navigate("placement/${p.id}") } }
                }
            }
        }
    }
}

/** Reports waiting for review first. [placement] 0 lists every assigned student's reports. */
@Composable
fun ReviewQueue(nav: NavHostController, placement: Int, onBack: (() -> Unit)?) {
    var status by rememberSaveable { mutableStateOf<String?>(if (placement == 0) "pending" else null) }
    val vm = rememberData("reviews:$placement:$status") { it.reports(status = status, placement = placement.takeIf { p -> p > 0 }) }
    LaunchedEffect(Unit) { vm.refresh() }
    Page("ពិនិត្យរបាយការណ៍ · Reviews", onBack) { pad ->
        Column(Modifier.padding(pad)) {
            Row(Modifier.padding(16.dp, 12.dp, 16.dp, 0.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("pending" to "រង់ចាំ", "approved" to "អនុម័ត", "rejected" to "បដិសេធ", null to "ទាំងអស់").forEach { (k, label) ->
                    FilterChip(status == k, { status = k }, { Text(label) }, Modifier.testTag("rfilter_${k ?: "all"}"))
                }
            }
            Loaded(vm) { res ->
                ListBody("reviews") {
                    if (res.items.isEmpty()) item { Empty("គ្មានរបាយការណ៍។") }
                    items(res.items, key = { it.id }) { r ->
                        WhiteCard(Modifier.testTag("review_${r.id}"), onClick = { nav.navigate("report/${r.id}") }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.student?.name.orEmpty(), fontWeight = FontWeight.Bold, color = Ink)
                                    Text(r.title, color = Ink, fontSize = 13.sp)
                                    Text("ផ្ញើ ${Fmt.dateTime(r.submitted_at)}", color = Muted, fontSize = 11.sp)
                                }
                                StatusPill(r.status, r.status_label)
                            }
                        }
                    }
                    res.meta?.takeIf { it.last_page > 1 }?.let { m -> item { Text("បង្ហាញ ${res.items.size} នៃ ${m.total}", color = Muted, fontSize = 11.sp) } }
                }
            }
        }
    }
}

@Composable
fun Monitoring(nav: NavHostController, onBack: () -> Unit) {
    var attention by rememberSaveable { mutableStateOf(false) }
    val vm = rememberData("monitoring:$attention") { it.progress(if (attention) 1 else null) }
    Page("តាមដាន · Monitoring", onBack) { pad ->
        Column(Modifier.padding(pad)) {
            Row(Modifier.padding(16.dp, 12.dp, 16.dp, 0.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!attention, { attention = false }, { Text("ទាំងអស់") })
                FilterChip(attention, { attention = true }, { Text("ត្រូវយកចិត្តទុកដាក់") }, Modifier.testTag("only_attention"))
            }
            Loaded(vm) { res ->
                ListBody("monitoring") {
                    if (res.items.isEmpty()) item { Empty("គ្មានកម្មសិក្សាកំពុងដំណើរការ។") }
                    items(res.items, key = { it.id }) { p ->
                        Column {
                            PlacementCard(p) { nav.navigate("placement/${p.id}") }
                            p.progress?.let { Spacer(Modifier.height(4.dp)); ProgressCard(it) }
                        }
                    }
                }
            }
        }
    }
}

data class Summary(val dash: SupervisorDashboard, val running: List<Placement>, val completed: List<Placement>, val evaluations: EvaluationsRes)

/** A summary of every assigned student: attendance, reports, evaluation and outcome. */
@Composable
fun SummaryReport(nav: NavHostController, onBack: () -> Unit) {
    val vm = rememberData("summary") { api ->
        Summary(api.supervisorDashboard(), api.progress().items, api.placements("completed").items, api.evaluations())
    }
    Page("របាយការណ៍សង្ខេប · Reports", onBack) { pad ->
        Loaded(vm, pad) { d ->
            val grades = d.evaluations.items.associate { it.registration_id to it }
            ListBody("summary") {
                item {
                    WhiteCard {
                        SectionTitle("សរុប · Totals")
                        InfoRow("និស្សិតកំពុងអនុវត្ត", "${d.running.size}")
                        InfoRow("បានបញ្ចប់", "${d.completed.size}")
                        InfoRow("មកធ្វើការថ្ងៃនេះ", "${d.dash.stats.present_today}")
                        InfoRow("ម៉ោងសរុប", "%.1f".format(d.running.sumOf { it.progress?.hours ?: 0.0 }))
                        InfoRow("របាយការណ៍ត្រូវពិនិត្យ", "${d.dash.stats.reports_to_review}")
                        InfoRow("ការវាយតម្លៃ", "${d.evaluations.items.size} · ជាប់ ${d.evaluations.items.count { it.passed }}")
                        val avg = d.evaluations.items.takeIf { it.isNotEmpty() }?.map { it.grade }?.average()
                        InfoRow("ពិន្ទុមធ្យម", avg?.let { "%.1f".format(it) })
                    }
                }
                item { SectionTitle("កំពុងអនុវត្ត · Running") }
                items(d.running, key = { "r${it.id}" }) { p -> SummaryRow(p, grades[p.id]) { nav.navigate("placement/${p.id}") } }
                if (d.completed.isNotEmpty()) {
                    item { SectionTitle("បានបញ្ចប់ · Completed") }
                    items(d.completed, key = { "c${it.id}" }) { p -> SummaryRow(p, grades[p.id]) { nav.navigate("placement/${p.id}") } }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(p: Placement, e: Evaluation?, onClick: () -> Unit) {
    WhiteCard(onClick = onClick) {
        Text(p.student?.name.orEmpty(), fontWeight = FontWeight.Bold, color = Ink)
        Text(p.program.title.orEmpty(), color = Muted, fontSize = 12.sp)
        p.progress?.let { Text("${it.days_attended} ថ្ងៃ · %.1f ម៉ោង · របាយការណ៍ ${it.weekly_approved}/${it.weekly_due} អនុម័ត".format(it.hours), color = Ink, fontSize = 12.sp) }
        Text(e?.let { "ពិន្ទុ %.1f (${it.band}) ${if (it.passed) "ជាប់" else "ធ្លាក់"}".format(it.grade) } ?: "មិនទាន់វាយតម្លៃ", color = if (e?.passed == true) Green else Muted, fontSize = 12.sp)
    }
}

/** The attendance QR code for a student to scan. It expires after five minutes and is then replaced. */
@Composable
fun AttendanceQr(placement: Int, onBack: () -> Unit) {
    val vm = rememberData("qr$placement") { it.attendanceCode(placement) }
    var now by remember { mutableStateOf(OffsetDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = OffsetDateTime.now() } }
    Page("QR វត្តមាន · Attendance QR", onBack) { pad ->
        Loaded(vm, pad) { c ->
            val expires = Fmt.instant(c.expires_at)
            val left = expires?.let { Duration.between(now, it).seconds } ?: 0
            LaunchedEffect(left <= 0) { if (left <= 0) vm.load(silent = true) }
            val bitmap = remember(c.url) { BarcodeEncoder().encodeBitmap(c.url, BarcodeFormat.QR_CODE, 720, 720) }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (c.action == "in") "Check-in" else "Check-out", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = if (c.action == "in") Green else Orange)
                Text("ឲ្យនិស្សិតស្កេនកូដនេះជាមួយកម្មវិធី", color = Muted)
                Spacer(Modifier.height(16.dp))
                Image(bitmap.asImageBitmap(), "QR", Modifier.size(300.dp).testTag("qr_image"))
                Spacer(Modifier.height(12.dp))
                Text(if (left > 0) "ផុតកំណត់ក្នុង %d:%02d".format(left / 60, left % 60) else "កំពុងបង្កើតកូដថ្មី…", color = Ink, modifier = Modifier.testTag("qr_countdown"))
                Spacer(Modifier.height(12.dp))
                OutlinedButton({ vm.load() }) { Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(4.dp)); Text("កូដថ្មី") }
            }
        }
    }
}

data class EvaluateData(val placement: Placement, val criteria: List<Criterion>)

@Composable
fun EvaluateScreen(placement: Int, onBack: () -> Unit) {
    val vm = rememberData("evaluate$placement") { api -> EvaluateData(api.placement(placement), api.criteria().items) }
    Page("វាយតម្លៃ · Evaluate", onBack) { pad ->
        Loaded(vm, pad) { d ->
            val scores = remember { mutableStateMapOf<Int, String>() }
            var notes by rememberSaveable { mutableStateOf("") }
            Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WhiteCard {
                    Text(d.placement.student?.name.orEmpty(), fontWeight = FontWeight.Bold, color = Ink)
                    Text(d.placement.program.title.orEmpty(), color = Muted)
                    if (d.placement.evaluated) Text("និស្សិតនេះបានវាយតម្លៃរួច។ ការផ្ញើថ្មីនឹងជំនួសលទ្ធផលចាស់។", color = Orange, fontSize = 12.sp)
                }
                if (d.criteria.isEmpty()) Text("រដ្ឋបាលមិនទាន់កំណត់លក្ខណៈវិនិច្ឆ័យ។", color = Orange)
                d.criteria.forEach { c ->
                    WhiteCard {
                        Text("${c.name} (0–%.0f · ទម្ងន់ ${c.weight})".format(c.max_score), fontWeight = FontWeight.SemiBold, color = Ink)
                        c.description?.let { Text(it, color = Muted, fontSize = 12.sp) }
                        Field(scores[c.id].orEmpty(), { scores[c.id] = it }, "ពិន្ទុ", "score_${c.id}",
                            keyboard = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
                    }
                }
                Field(notes, { notes = it }, "មតិយោបល់ · Comments (ចាំបាច់)", "evaluation_notes", minLines = 3)
                val parsed = d.criteria.associate { it.id.toString() to scores[it.id]?.replace(',', '.')?.toDoubleOrNull() }
                val ready = parsed.values.all { it != null } && notes.isNotBlank() && d.criteria.isNotEmpty()
                val preview = if (ready) d.criteria.sumOf { parsed[it.id.toString()]!! / it.max_score * it.weight } / d.criteria.sumOf { it.weight } * 100 else null
                preview?.let { Text("ពិន្ទុប្រហាក់ប្រហែល៖ %.1f / 100".format(it), color = Blue) }
                PrimaryButton(if (vm.busy) "កំពុងផ្ញើ…" else "ផ្ញើការវាយតម្លៃ", Modifier.testTag("submit_evaluation"), enabled = ready && !vm.busy) {
                    vm.act(reload = false, then = { e: Evaluation -> onBack() }, success = "បានរក្សាទុកការវាយតម្លៃ") {
                        it.evaluate(EvaluationReq(placement, notes, parsed.mapValues { (_, v) -> v!! }))
                    }
                }
            }
        }
    }
}

/** Schedules a meeting or deadline for one assigned student. */
@Composable
fun MeetingEditor(onBack: () -> Unit) {
    val vm = rememberData("meeting_new") { it.placements("active") }
    Page("ការណាត់ជួបថ្មី · New event", onBack) { pad ->
        Loaded(vm, pad) { res ->
            var target by remember { mutableStateOf(res.items.firstOrNull()?.id) }
            var kind by remember { mutableStateOf("meeting") }
            var title by rememberSaveable { mutableStateOf("") }
            var topic by rememberSaveable { mutableStateOf("") }
            var day by remember { mutableStateOf(Fmt.today().plusDays(1)) }
            var start by remember { mutableStateOf(9 to 0) }
            var end by remember { mutableStateOf<Pair<Int, Int>?>(10 to 0) }
            var pick by remember { mutableStateOf(0) }
            Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (res.items.isEmpty()) { Text("គ្មាននិស្សិតកំពុងអនុវត្ត។", color = Orange); return@Column }
                WhiteCard {
                    Text("និស្សិត", fontWeight = FontWeight.SemiBold)
                    res.items.forEach { p -> Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(target == p.id, { target = p.id }, Modifier.testTag("pick_${p.id}")); Text(p.student?.name.orEmpty()) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(kind == "meeting", { kind = "meeting" }, { Text("ការប្រជុំ") })
                    FilterChip(kind == "deadline", { kind = "deadline"; end = null }, { Text("ថ្ងៃកំណត់") })
                }
                Field(title, { title = it }, "ចំណងជើង · Title", "meeting_title")
                Field(topic, { topic = it }, "ប្រធានបទ · Topic", "meeting_topic")
                OutlinedButton({ pick = 1 }, Modifier.fillMaxWidth()) { Text("ថ្ងៃ៖ ${Fmt.date(day)}") }
                OutlinedButton({ pick = 2 }, Modifier.fillMaxWidth()) { Text("ចាប់ផ្តើម៖ %02d:%02d".format(start.first, start.second)) }
                if (kind == "meeting") OutlinedButton({ pick = 3 }, Modifier.fillMaxWidth()) { Text("បញ្ចប់៖ " + (end?.let { "%02d:%02d".format(it.first, it.second) } ?: "—")) }
                PrimaryButton("រក្សាទុក", Modifier.testTag("save_meeting"), enabled = target != null && title.isNotBlank() && !vm.busy) {
                    vm.act(success = "បានបង្កើត · សិស្សបានទទួលការជូនដំណឹង", reload = false, then = { _: Meeting -> onBack() }) {
                        it.createMeeting(MeetingReq(target!!, kind, title, topic.ifBlank { null }, Fmt.localStamp(day, start.first, start.second),
                            end?.let { e -> Fmt.localStamp(day, e.first, e.second) }))
                    }
                }
            }
            when (pick) {
                1 -> DatePick(day, { pick = 0 }) { day = it }
                2 -> TimePick(start.first, start.second, { pick = 0 }) { h, m -> start = h to m }
                3 -> TimePick(end?.first ?: 10, end?.second ?: 0, { pick = 0 }) { h, m -> end = h to m }
            }
        }
    }
}
