package com.smartintern.student.ui.student

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.smartintern.student.data.*
import com.smartintern.student.ui.*
import com.smartintern.student.ui.common.ProgressCard

data class StudentHomeData(val dash: StudentDashboard, val placements: List<Placement>, val unread: Int)

@Composable
fun StudentHome(nav: NavHostController, user: UserDto) {
    val vm = rememberData("s_home") { api -> StudentHomeData(api.studentDashboard(), api.placements().items, api.notifications().unread) }
    LaunchedEffect(Unit) { vm.refresh() }
    Page("សួស្តី ${user.name}", null, actions = {
        BadgedBox({ vm.data?.unread?.takeIf { it > 0 }?.let { Badge(Modifier.offset((-10).dp, 10.dp)) { Text("$it") } } }, Modifier.padding(end = 4.dp)) {
            IconButton({ nav.navigate("notifications") }, Modifier.testTag("bell")) { Icon(Icons.Filled.Notifications, "Notifications") }
        }
    }) { pad ->
        Loaded(vm, pad) { d ->
            val current = d.placements.firstOrNull { it.active }
            ListBody("s_home") {
                item {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("${d.dash.stats.applications}", "ពាក្យស្នើសុំ", Blue, Modifier.weight(1f)) { nav.navigate("applications") }
                        StatTile("${d.dash.stats.approved}", "បានទទួល", Green, Modifier.weight(1f)) { nav.navigate("applications") }
                        StatTile("${d.dash.stats.activities}", "សកម្មភាព", Teal, Modifier.weight(1f)) { nav.navigate("s_reports") }
                    }
                }
                item { SectionTitle("កម្មសិក្សាបច្ចុប្បន្ន · Current internship") }
                item {
                    if (current == null) WhiteCard {
                        Text("អ្នកមិនទាន់មានកម្មសិក្សាកំពុងដំណើរការ។", color = Muted)
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("ស្វែងរកកម្មវិធី · Browse programs", icon = Icons.Filled.Search) { nav.navigate("programs") }
                    } else WhiteCard(Modifier.testTag("current_placement"), onClick = { nav.navigate("placement/${current.id}") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(current.program.title.orEmpty(), fontWeight = FontWeight.Bold, color = Ink)
                                Text(current.company.name.orEmpty(), color = Muted, fontSize = 13.sp)
                                Text("អ្នកណែនាំ៖ ${current.supervisor?.name ?: "មិនទាន់ចាត់តាំង"}", color = Muted, fontSize = 12.sp)
                            }
                            StatusPill(current.status, current.status_label)
                        }
                    }
                }
                if (current != null) item {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickAction("វត្តមាន", Icons.Filled.EventAvailable, "qa_attendance", Modifier.weight(1f)) { nav.navigate("attendance/${current.id}") }
                        QuickAction("របាយការណ៍", Icons.Filled.EditNote, "qa_report", Modifier.weight(1f)) { nav.navigate("report_new/weekly") }
                        QuickAction("ឯកសារ", Icons.Filled.Folder, "qa_documents", Modifier.weight(1f)) { nav.navigate("documents/${current.id}") }
                        QuickAction("កាលវិភាគ", Icons.Filled.CalendarMonth, "qa_schedule", Modifier.weight(1f)) { nav.navigate("schedule") }
                    }
                }
                item { SectionTitle("ការណាត់ជួបបន្ទាប់ · Next meeting") }
                item {
                    val m = d.dash.next_meeting
                    WhiteCard(onClick = { nav.navigate("schedule") }) {
                        if (m == null) Text("មិនមានការណាត់ជួប។", color = Muted) else Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.widthIn(min = 52.dp).clip(RoundedCornerShape(10.dp)).background(Blue.copy(alpha = .1f)).padding(horizontal = 12.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(m.day, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Blue); Text(m.month, fontSize = 11.sp, color = Blue)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column { Text(m.title, fontWeight = FontWeight.SemiBold, color = Ink); Text(m.time, color = Muted, fontSize = 12.sp); m.topic?.let { Text(it, color = Muted, fontSize = 12.sp) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAction(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tag: String, modifier: Modifier, onClick: () -> Unit) {
    WhiteCard(modifier.fillMaxHeight().testTag(tag), onClick) {
        Icon(icon, null, tint = Blue, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(text, fontSize = 11.sp, color = Ink, modifier = Modifier.align(Alignment.CenterHorizontally), maxLines = 1)
    }
}

@Composable
fun InternshipHub(nav: NavHostController) {
    val vm = rememberData("s_internship") { it.placements() }
    LaunchedEffect(Unit) { vm.refresh() }
    Page("កម្មសិក្សា · Internship", null) { pad ->
        Loaded(vm, pad) { res ->
            ListBody("s_internship") {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { MenuRow("កម្មវិធី", Icons.Filled.Search, "hub_programs", sub = "Programs") { nav.navigate("programs") } }
                        Box(Modifier.weight(1f)) { MenuRow("ពាក្យស្នើសុំ", Icons.Filled.Assignment, "hub_applications", sub = "Status") { nav.navigate("applications") } }
                    }
                }
                item { SectionTitle("កន្លែងកម្មសិក្សា · Placements") }
                if (res.items.isEmpty()) item { Empty("មិនទាន់មានកន្លែងកម្មសិក្សា។ ពាក្យស្នើសុំដែលបានអនុម័តនឹងបង្ហាញនៅទីនេះ។") }
                items(res.items, key = { it.id }) { p ->
                    WhiteCard(Modifier.testTag("placement_${p.id}"), onClick = { nav.navigate("placement/${p.id}") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.program.title.orEmpty(), fontWeight = FontWeight.Bold, color = Ink)
                                Text(p.company.name.orEmpty(), color = Muted, fontSize = 13.sp)
                                Text("${Fmt.date(p.program.start_date)} – ${Fmt.date(p.program.end_date)}", color = Muted, fontSize = 12.sp)
                                Text("អ្នកណែនាំ៖ ${p.supervisor?.name ?: "មិនទាន់ចាត់តាំង"}", color = Muted, fontSize = 12.sp)
                            }
                            StatusPill(p.status, p.status_label)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Programs(nav: NavHostController, onBack: () -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var applied by remember { mutableStateOf(Pair(q, type)) }
    val vm = rememberData("programs:${applied.first}:${applied.second}") { it.programs(applied.first.ifBlank { null }, applied.second) }
    Page("កម្មវិធីកម្មសិក្សា · Programs", onBack) { pad ->
        Column(Modifier.padding(pad)) {
            Row(Modifier.padding(16.dp, 12.dp, 16.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(q, { q = it }, Modifier.weight(1f).testTag("program_search"), placeholder = { Text("ស្វែងរក…") }, singleLine = true,
                    trailingIcon = { IconButton({ applied = Pair(q, type) }, Modifier.testTag("program_go")) { Icon(Icons.Filled.Search, "Search") } })
            }
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "ទាំងអស់", "full_time" to "Full-time", "part_time" to "Part-time").forEach { (k, label) ->
                    FilterChip(type == k, { type = k; applied = Pair(q, k) }, { Text(label) })
                }
            }
            Loaded(vm) { res ->
                ListBody("programs") {
                    if (res.items.isEmpty()) item { Empty("មិនមានកម្មវិធីបើកទទួលពាក្យទេ។") }
                    items(res.items, key = { it.id }) { p ->
                        WhiteCard(Modifier.testTag("program_${p.id}"), onClick = { nav.navigate("program/${p.id}") }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(p.company, 44)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(p.title, fontWeight = FontWeight.Bold, color = Ink)
                                    Text(p.company, color = Muted, fontSize = 13.sp)
                                    Text("${p.type_label} · ${p.location}", color = Muted, fontSize = 12.sp)
                                }
                                if (p.has_applied) Pill("បានដាក់ពាក្យ", Color(0xFFE8F5E9), Green)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProgramDetailScreen(id: Int, onBack: () -> Unit) {
    val vm = rememberData("program$id") { it.program(id) }
    Page("កម្មវិធី · Program", onBack) { pad ->
        Loaded(vm, pad) { p ->
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WhiteCard {
                    Text(p.title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
                    Text(p.company.name.orEmpty(), color = Blue)
                    Spacer(Modifier.height(6.dp))
                    InfoRow("ផ្នែក", p.department)
                    InfoRow("ប្រភេទ", if (p.employment_type == "part_time") "Part-time" else "Full-time")
                    InfoRow("កាលបរិច្ឆេទ", "${Fmt.date(p.start_date)} – ${Fmt.date(p.end_date)}")
                    InfoRow("កន្លែងទំនេរ", "${p.slots_left} / ${p.slots}")
                    p.description?.let { Spacer(Modifier.height(6.dp)); Text(it, color = Ink) }
                }
                WhiteCard {
                    SectionTitle("ក្រុមហ៊ុន · Company")
                    InfoRow("វិស័យ", p.company.industry)
                    InfoRow("អាសយដ្ឋាន", p.company.address)
                    p.company.description?.let { Text(it, color = Muted, fontSize = 13.sp) }
                }
                val mine = p.my_application
                when {
                    mine != null -> WhiteCard(Modifier.testTag("my_application")) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("ពាក្យស្នើសុំរបស់អ្នក", Modifier.weight(1f), color = Ink); StatusPill(mine.status) }
                    }
                    p.accepting -> PrimaryButton(if (vm.busy) "កំពុងផ្ញើ…" else "ដាក់ពាក្យ · Apply", Modifier.testTag("apply"), enabled = !vm.busy, color = Green) {
                        vm.act { it.apply(p.id) }
                    }
                    else -> Text("កម្មវិធីនេះមិនទទួលពាក្យទៀតទេ (ពេញ ឬបិទ)។", color = Orange)
                }
            }
        }
    }
}

@Composable
fun Applications(nav: NavHostController, onBack: () -> Unit) {
    val vm = rememberData("applications") { it.applications() }
    var withdraw by remember { mutableStateOf<ApplicationItem?>(null) }
    var reason by remember { mutableStateOf("") }
    Page("ពាក្យស្នើសុំ · Applications", onBack) { pad ->
        Loaded(vm, pad) { res ->
            ListBody("applications") {
                item {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatTile("${res.counts.pending}", "រង់ចាំ", Blue, Modifier.weight(1f))
                        StatTile("${res.counts.approved}", "អនុម័ត", Green, Modifier.weight(1f))
                        StatTile("${res.counts.rejected}", "បដិសេធ", Orange, Modifier.weight(1f))
                        StatTile("${res.counts.completed}", "បញ្ចប់", Teal, Modifier.weight(1f))
                    }
                }
                if (res.items.isEmpty()) item { Empty("អ្នកមិនទាន់ដាក់ពាក្យ។") }
                items(res.items, key = { it.id }) { a ->
                    WhiteCard(Modifier.testTag("application_${a.id}"), onClick = a.program_id?.let { pid -> { nav.navigate("program/$pid") } }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(a.title, fontWeight = FontWeight.Bold, color = Ink)
                                Text(a.company, color = Muted, fontSize = 13.sp)
                                Text("ដាក់ពាក្យ ${a.applied_label}", color = Muted, fontSize = 12.sp)
                            }
                            StatusPill(a.lifecycle_status ?: a.status)
                        }
                        if (a.can_withdraw) TextButton({ withdraw = a }, Modifier.testTag("withdraw_${a.id}")) { Text("ដកពាក្យវិញ", color = Color(0xFFC62828)) }
                    }
                }
            }
            withdraw?.let { a ->
                AlertDialog(onDismissRequest = { withdraw = null }, title = { Text("ដកពាក្យ ${a.title}?") },
                    text = { Field(reason, { reason = it }, "មូលហេតុ (ស្រេចចិត្ត)", "withdraw_reason") },
                    confirmButton = { TextButton({ vm.act(then = { withdraw = null; reason = "" }) { it.withdraw(a.id, ReasonReq(reason.ifBlank { null })) } }, Modifier.testTag("confirm")) { Text("ដកពាក្យ") } },
                    dismissButton = { TextButton({ withdraw = null }) { Text("បោះបង់") } })
            }
        }
    }
}

@Composable
fun StudentReports(nav: NavHostController) {
    var type by rememberSaveable { mutableStateOf("weekly") }
    val vm = rememberData("s_reports_$type") { it.reports(type) }
    LaunchedEffect(type) { vm.refresh() }
    Page("របាយការណ៍ · Reports", null, fab = {
        FloatingActionButton({ nav.navigate("report_new/$type") }, Modifier.testTag("new_report"), containerColor = Blue) { Icon(Icons.Filled.Add, "New", tint = Color.White) }
    }) { pad ->
        Column(Modifier.padding(pad)) {
            TabRow(if (type == "weekly") 0 else 1, containerColor = Color.White) {
                Tab(type == "weekly", { type = "weekly" }, Modifier.testTag("tab_weekly"), text = { Text("ប្រចាំសប្តាហ៍") })
                Tab(type == "final", { type = "final" }, Modifier.testTag("tab_final"), text = { Text("ចុងក្រោយ") })
            }
            Loaded(vm) { res ->
                ListBody("reports") {
                    if (res.items.isEmpty()) item { Empty(if (type == "weekly") "មិនទាន់មានរបាយការណ៍ប្រចាំសប្តាហ៍។" else "មិនទាន់មានរបាយការណ៍ចុងក្រោយ។") }
                    items(res.items, key = { it.id }) { r ->
                        WhiteCard(Modifier.testTag("report_${r.id}"), onClick = { nav.navigate("report/${r.id}") }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.title, fontWeight = FontWeight.SemiBold, color = Ink)
                                    Text(r.period_label?.takeIf { it.isNotBlank() } ?: Fmt.dateTime(r.submitted_at), color = Muted, fontSize = 12.sp)
                                }
                                StatusPill(r.reviewState)
                            }
                            r.feedback?.takeIf { it.isNotBlank() }?.let { Text(it, color = Blue, fontSize = 12.sp, maxLines = 2) }
                        }
                    }
                }
            }
        }
    }
}

data class EditorData(val report: Report?, val placements: List<Placement>)

/** Writes a new report ([id] null) or edits a draft or pending one. */
@Composable
fun ReportEditor(type: String, id: Int?, onBack: () -> Unit) {
    val vm = rememberData("editor:$type:$id") { api -> EditorData(id?.let { api.report(it) }, api.placements(status = "active").items) }
    Page(if (id == null) (if (type == "final") "របាយការណ៍ចុងក្រោយថ្មី" else "របាយការណ៍ប្រចាំសប្តាហ៍ថ្មី") else "កែរបាយការណ៍", onBack) { pad ->
        Loaded(vm, pad) { d ->
            var notes by rememberSaveable { mutableStateOf(d.report?.notes.orEmpty()) }
            var target by remember { mutableStateOf(d.placements.firstOrNull()?.id) }
            Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (id == null && d.placements.isEmpty()) {
                    WhiteCard { Text("អ្នកអាចផ្ញើរបាយការណ៍បាន តែពេលមានកម្មសិក្សាកំពុងដំណើរការប៉ុណ្ណោះ។", color = Orange, modifier = Modifier.testTag("no_placement")) }
                    return@Column
                }
                if (id == null && d.placements.size > 1) WhiteCard {
                    Text("កម្មសិក្សា", fontWeight = FontWeight.SemiBold)
                    d.placements.forEach { p -> Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(target == p.id, { target = p.id }); Text(p.program.title.orEmpty()) } }
                }
                Field(notes, { notes = it }, if (type == "final") "សេចក្តីសង្ខេបកម្មសិក្សា" else "ការងារដែលបានធ្វើសប្តាហ៍នេះ", "report_text", minLines = 8)
                Text("អតិបរមា 5000 តួ · ${notes.length}", color = Muted, fontSize = 11.sp)
                val save: (Boolean) -> Unit = { submit ->
                    vm.act(success = if (submit) "បានដាក់ស្នើ" else "បានរក្សាទុកសេចក្តីព្រាង", reload = false, then = { onBack() }) { api ->
                        if (id == null) api.createReport(ReportReq(type, notes.ifBlank { null }, submit, target)) else api.updateReport(id, ReportUpdate(notes.ifBlank { null }, submit))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (d.report == null || d.report.reviewState == "draft") OutlinedButton({ save(false) }, Modifier.weight(1f).testTag("save_draft"), enabled = !vm.busy) { Text("រក្សាទុកព្រាង") }
                    Button({ save(true) }, Modifier.weight(1f).testTag("submit_report"), enabled = !vm.busy && notes.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("ដាក់ស្នើ") }
                }
            }
        }
    }
}
