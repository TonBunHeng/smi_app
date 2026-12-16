package com.smartintern.student.ui.common

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.smartintern.student.BuildConfig
import com.smartintern.student.data.*
import com.smartintern.student.ui.*

/** One placement: the internship, company, the other person's contact, progress and links to its records. */
@Composable
fun PlacementScreen(nav: NavHostController, id: Int, sup: Boolean, onBack: () -> Unit) {
    val vm = rememberData("placement$id") { it.placement(id) }
    val ctx = LocalContext.current
    Page(if (sup) "ព័ត៌មាននិស្សិត · Student" else "កន្លែងកម្មសិក្សា · Placement", onBack) { pad ->
        Loaded(vm, pad) { p ->
            ListBody("placement") {
                item {
                    WhiteCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.program.title.orEmpty(), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Ink)
                                Text(p.company.name.orEmpty(), color = Muted)
                            }
                            StatusPill(p.status, p.status_label)
                        }
                        Spacer(Modifier.height(8.dp))
                        InfoRow("កាលបរិច្ឆេទ", "${Fmt.date(p.program.start_date)} – ${Fmt.date(p.program.end_date)}", Icons.Filled.DateRange)
                        InfoRow("ផ្នែក", p.program.department, Icons.Filled.Apartment)
                        InfoRow("ដាក់ពាក្យ", Fmt.date(p.applied_on), Icons.Filled.Send)
                        InfoRow("ចាប់ផ្តើម", Fmt.dateTime(p.started_at), Icons.Filled.PlayArrow)
                        if (p.completed_at != null) InfoRow("បញ្ចប់", Fmt.dateTime(p.completed_at), Icons.Filled.Flag)
                        p.cancelled_reason?.let { InfoRow("មូលហេតុលុបចោល", it, Icons.Filled.Info) }
                        if (p.checked_in_now) Text("កំពុងធ្វើការ (បាន Check-in)", color = Green, fontSize = 12.sp)
                    }
                }
                val other = if (sup) p.student else p.supervisor
                item {
                    WhiteCard(Modifier.testTag("contact_card")) {
                        SectionTitle(if (sup) "និស្សិត · Student" else "អ្នកណែនាំ · Supervisor")
                        if (other == null) Text("មិនទាន់មានអ្នកណែនាំ។ រដ្ឋបាលនឹងចាត់តាំងឆាប់ៗ។", color = Muted)
                        else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(other.name)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(other.name, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.testTag("other_name"))
                                    Text(listOfNotNull(other.student_id, other.major, other.cohort).joinToString(" · "), color = Muted, fontSize = 12.sp)
                                }
                                IconButton({ nav.chat(other.id, other.name) }, Modifier.testTag("message_other")) { Icon(Icons.AutoMirrored.Filled.Chat, "Message", tint = Blue) }
                            }
                            other.email?.let { e -> TextButton({ ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$e"))) }) { Icon(Icons.Filled.Email, null); Spacer(Modifier.width(6.dp)); Text(e) } }
                            other.phone?.let { ph -> TextButton({ ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ph"))) }) { Icon(Icons.Filled.Phone, null); Spacer(Modifier.width(6.dp)); Text(ph) } }
                        }
                    }
                }
                item {
                    WhiteCard {
                        SectionTitle("ក្រុមហ៊ុន · Company")
                        InfoRow("ឈ្មោះ", p.company.name, Icons.Filled.Business)
                        InfoRow("វិស័យ", p.company.industry, Icons.Filled.Category)
                        InfoRow("អាសយដ្ឋាន", p.company.address, Icons.Filled.Place)
                        InfoRow("អ្នកទំនាក់ទំនង", p.company.contact_name, Icons.Filled.Person)
                        InfoRow("ទូរស័ព្ទ", p.company.phone, Icons.Filled.Phone)
                        InfoRow("អ៊ីមែល", p.company.email, Icons.Filled.Email)
                    }
                }
                p.progress?.let { pr -> item { ProgressCard(pr) } }
                item {
                    WhiteCard {
                        SectionTitle("លទ្ធផល · Results")
                        InfoRow("ការវាយតម្លៃ", p.evaluation?.let { "%.1f / 100".format(it.grade) } ?: "មិនទាន់", Icons.Filled.Grade)
                        InfoRow("វិញ្ញាបនបត្រ", p.certificate?.let { it.serial + if (it.valid) "" else " (ដកហូត)" } ?: "មិនទាន់", Icons.Filled.WorkspacePremium)
                    }
                }
                item { SectionTitle("កំណត់ត្រា · Records") }
                item { MenuRow("វត្តមាន · Attendance", Icons.Filled.EventAvailable, "p_attendance") { nav.navigate("attendance/${p.id}") } }
                if (sup) item { MenuRow("របាយការណ៍ · Reports", Icons.Filled.Description, "p_reports") { nav.navigate("reviews/${p.id}") } }
                item { MenuRow("ឯកសារ · Documents", Icons.Filled.Folder, "p_documents") { nav.navigate("documents/${p.id}") } }
                item { MenuRow("ការវាយតម្លៃ · Evaluation", Icons.Filled.Grade, "p_evaluations") { nav.navigate("evaluations/${p.id}") } }
                if (sup && p.active) {
                    item { MenuRow("បង្ហាញ QR វត្តមាន · Attendance QR", Icons.Filled.QrCode2, "p_qr") { nav.navigate("qr/${p.id}") } }
                    item { MenuRow("វាយតម្លៃនិស្សិត · Evaluate", Icons.Filled.RateReview, "p_evaluate", sub = if (p.evaluated) "បានវាយតម្លៃរួច" else null) { nav.navigate("evaluate/${p.id}") } }
                }
            }
        }
    }
}

@Composable
fun ProgressCard(pr: Progress) {
    WhiteCard(Modifier.testTag("progress")) {
        SectionTitle("វឌ្ឍនភាព · Progress")
        LinearProgressIndicator({ pr.elapsed_percent / 100f }, Modifier.fillMaxWidth().padding(vertical = 6.dp), color = Blue, trackColor = Line)
        Text("${pr.elapsed_percent}% នៃរយៈពេល · នៅសល់ ${pr.days_left} ថ្ងៃ", color = Muted, fontSize = 12.sp)
        InfoRow("ថ្ងៃមកធ្វើការ", "${pr.days_attended} ថ្ងៃ · %.1f ម៉ោង".format(pr.hours))
        InfoRow("មកចុងក្រោយ", Fmt.date(pr.last_attended))
        InfoRow("របាយការណ៍ប្រចាំសប្តាហ៍", "ផ្ញើ ${pr.weekly_sent} · អនុម័ត ${pr.weekly_approved} · ត្រូវការ ${pr.weekly_due}")
        InfoRow("របាយការណ៍ចុងក្រោយ", pr.final_status?.let { statusText(it) } ?: "មិនទាន់ផ្ញើ")
        if (pr.issues.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            pr.issues.forEach { Text("• $it", color = Orange, fontSize = 12.sp) }
        }
    }
}

data class AttendanceData(val res: AttendanceRes, val placements: List<Placement>)

/**
 * Attendance. Students check in and out (button or the supervisor's QR code); supervisors correct a shift and show the QR code.
 * [placement] 0 means every placement the user can see.
 */
@Composable
fun AttendanceScreen(nav: NavHostController, placement: Int, sup: Boolean, onBack: () -> Unit) {
    val vm = rememberData("attendance$placement") { api ->
        AttendanceData(api.attendance(placement.takeIf { it > 0 }), api.placements(status = "active").items)
    }
    var correcting by remember { mutableStateOf<Attendance?>(null) }
    Page("វត្តមាន · Attendance", onBack, actions = {
        if (sup && placement > 0) IconButton({ nav.navigate("qr/$placement") }, Modifier.testTag("show_qr")) { Icon(Icons.Filled.QrCode2, "QR") }
    }) { pad ->
        Loaded(vm, pad) { d ->
            val names = d.placements.associate { it.id to (it.student?.name ?: it.program.title.orEmpty()) }
            ListBody("attendance") {
                item {
                    WhiteCard {
                        Row(Modifier.height(IntrinsicSize.Min)) {
                            StatTile("${d.res.totals.days}", "ថ្ងៃ · days", Blue, Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            StatTile("%.1f".format(d.res.totals.hours), "ម៉ោង · hours", Green, Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            StatTile("${d.res.totals.open}", "មិនទាន់ check-out", Orange, Modifier.weight(1f))
                        }
                    }
                }
                if (!sup) {
                    val active = d.placements.filter { placement == 0 || it.id == placement }
                    if (active.isEmpty()) item { WhiteCard { Text("អ្នកមិនទាន់មានកម្មសិក្សាកំពុងដំណើរការ ដូច្នេះមិនអាចកត់វត្តមានបានទេ។", color = Muted) } }
                    items(active, key = { "p${it.id}" }) { p ->
                        val today = d.res.items.firstOrNull { it.registration_id == p.id && Fmt.day(it.work_date) == Fmt.today() }
                        val action = when { today == null -> "in"; today.checked_out == null -> "out"; else -> null }
                        WhiteCard {
                            Text(p.program.title.orEmpty(), fontWeight = FontWeight.SemiBold, color = Ink)
                            Text(when (action) {
                                "in" -> "ថ្ងៃនេះមិនទាន់ check-in"
                                "out" -> "បាន check-in ម៉ោង ${Fmt.time(today?.checked_in)}"
                                else -> "ថ្ងៃនេះបានបញ្ចប់ (%.1f ម៉ោង)".format(today?.hours ?: 0.0)
                            }, color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            if (action != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button({ vm.act(success = if (action == "in") "បាន check-in" else "បាន check-out") { it.punch(p.id, PunchReq(action)) } },
                                    Modifier.weight(1f).testTag("punch_$action"), enabled = !vm.busy,
                                    colors = ButtonDefaults.buttonColors(containerColor = if (action == "in") Green else Orange)) {
                                    Text(if (action == "in") "Check-in" else "Check-out")
                                }
                                OutlinedButton({ nav.navigate("scan/${p.id}") }, Modifier.weight(1f).testTag("scan_qr")) {
                                    Icon(Icons.Filled.QrCodeScanner, null); Spacer(Modifier.width(4.dp)); Text("ស្កេន QR")
                                }
                            }
                        }
                    }
                } else if (placement == 0) {
                    item { SectionTitle("ជ្រើសនិស្សិតដើម្បីកែ ឬបង្ហាញ QR") }
                    items(d.placements, key = { "p${it.id}" }) { p ->
                        MenuRow(p.student?.name.orEmpty(), Icons.Filled.Person, "att_p${p.id}", sub = p.program.title) { nav.navigate("attendance/${p.id}") }
                    }
                }
                item { SectionTitle("ប្រវត្តិ · History") }
                if (d.res.items.isEmpty()) item { Empty("មិនទាន់មានកំណត់ត្រាវត្តមាន។") }
                items(d.res.items, key = { it.id }) { a ->
                    WhiteCard(Modifier.testTag("shift_${a.id}"), onClick = if (sup) ({ correcting = a }) else null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(Fmt.date(a.work_date), fontWeight = FontWeight.SemiBold, color = Ink)
                                if (sup && placement == 0) Text(names[a.registration_id].orEmpty(), color = Muted, fontSize = 12.sp)
                                Text("${Fmt.time(a.checked_in)} → ${Fmt.time(a.checked_out)} · %.1f ម៉ោង".format(a.hours), color = Muted, fontSize = 12.sp)
                                a.note?.let { Text(it, color = Muted, fontSize = 11.sp) }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Pill((a.method ?: "manual").uppercase(), Color(0xFFE3F2FD), Blue)
                                if (a.corrected) Text("បានកែ", color = Orange, fontSize = 11.sp)
                            }
                        }
                    }
                }
                d.res.meta?.takeIf { it.last_page > 1 }?.let { m -> item { Text("បង្ហាញ ${d.res.items.size} នៃ ${m.total}", color = Muted, fontSize = 11.sp) } }
            }
            correcting?.let { a -> CorrectShift(a, { correcting = null }) { req -> vm.act(success = "បានកែវត្តមាន", then = { correcting = null }) { it.correctAttendance(a.id, req) } } }
        }
    }
}

@Composable
private fun CorrectShift(a: Attendance, onDismiss: () -> Unit, onSave: (CorrectReq) -> Unit) {
    val inAt = Fmt.instant(a.checked_in)
    val outAt = Fmt.instant(a.checked_out)
    var inH by remember { mutableStateOf(inAt?.hour ?: 8) }
    var inM by remember { mutableStateOf(inAt?.minute ?: 0) }
    var outH by remember { mutableStateOf(outAt?.hour) }
    var outM by remember { mutableStateOf(outAt?.minute ?: 0) }
    var note by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(0) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("កែវត្តមាន ${Fmt.date(a.work_date)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton({ pick = 1 }, Modifier.fillMaxWidth().testTag("pick_in")) { Text("ចូល %02d:%02d".format(inH, inM)) }
                OutlinedButton({ pick = 2 }, Modifier.fillMaxWidth().testTag("pick_out")) { Text("ចេញ " + (outH?.let { "%02d:%02d".format(it, outM) } ?: "—")) }
                Field(note, { note = it }, "មូលហេតុ (ចាំបាច់) · Reason", "correct_note")
            }
        },
        confirmButton = {
            TextButton({ onSave(CorrectReq("%02d:%02d".format(inH, inM), outH?.let { "%02d:%02d".format(it, outM) }, note)) },
                Modifier.testTag("save_correction"), enabled = note.isNotBlank()) { Text("រក្សាទុក") }
        },
        dismissButton = { TextButton(onDismiss) { Text("បោះបង់") } })
    if (pick == 1) TimePick(inH, inM, { pick = 0 }) { h, m -> inH = h; inM = m }
    if (pick == 2) TimePick(outH ?: 17, outM, { pick = 0 }) { h, m -> outH = h; outM = m }
}

/** The student scans the supervisor's QR code; the server checks its signature and expiry. */
@Composable
fun ScanAttendance(placement: Int, onBack: () -> Unit) {
    val vm = rememberData("scan$placement") { it.placement(placement) }
    var manual by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Attendance?>(null) }
    val scanner = androidx.activity.compose.rememberLauncherForActivityResult(com.journeyapps.barcodescanner.ScanContract()) { r ->
        r.contents?.let { url -> vm.act(reload = false, then = { a: Attendance -> result = a }) { it.scan(ScanReq(url)) } }
    }
    Page("ស្កេន QR វត្តមាន", onBack) { pad ->
        Loaded(vm, pad) { p ->
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WhiteCard {
                    Text(p.program.title.orEmpty(), fontWeight = FontWeight.Bold, color = Ink)
                    Text("ស្កេន QR ដែលអ្នកណែនាំបង្ហាញ ដើម្បី check-in ឬ check-out។ QR មានសុពលភាព 5 នាទី។", color = Muted, fontSize = 13.sp)
                }
                PrimaryButton("បើកកាមេរ៉ា · Scan", icon = Icons.Filled.QrCodeScanner, enabled = !vm.busy) {
                    scanner.launch(com.journeyapps.barcodescanner.ScanOptions().setDesiredBarcodeFormats(com.journeyapps.barcodescanner.ScanOptions.QR_CODE)
                        .setPrompt("ស្កេន QR វត្តមាន").setBeepEnabled(false).setOrientationLocked(false))
                }
                result?.let { a ->
                    WhiteCard(Modifier.testTag("scan_result")) {
                        Text(if (a.checked_out == null) "បាន check-in ម៉ោង ${Fmt.time(a.checked_in)}" else "បាន check-out ម៉ោង ${Fmt.time(a.checked_out)}",
                            color = Green, fontWeight = FontWeight.Bold)
                        Text("វិធី៖ ${a.method}", color = Muted, fontSize = 12.sp)
                    }
                }
                if (BuildConfig.DEBUG) {
                    // Emulators have no real camera: paste the code's link instead. Debug builds only.
                    Field(manual, { manual = it.trim() }, "QR link (debug)", "manual_qr")
                    OutlinedButton({ vm.act(reload = false, then = { a: Attendance -> result = a }) { it.scan(ScanReq(manual)) } },
                        Modifier.testTag("manual_scan"), enabled = manual.isNotBlank()) { Text("ផ្ញើ") }
                }
            }
        }
    }
}
