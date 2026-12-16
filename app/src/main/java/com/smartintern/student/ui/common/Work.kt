package com.smartintern.student.ui.common

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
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
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import com.smartintern.student.Iis
import com.smartintern.student.data.*
import com.smartintern.student.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

private val Red = Color(0xFFC62828)

// ---------------------------------------------------------------- reports

/** A report and its review thread. Students edit, resubmit and comment; supervisors approve, reject and comment. */
@Composable
fun ReportDetail(nav: NavHostController, id: Int, sup: Boolean, onBack: () -> Unit) {
    val vm = rememberData("report$id") { it.report(id) }
    var comment by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var resubmit by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.refresh() }
    Page("របាយការណ៍ · Report", onBack) { pad ->
        Loaded(vm, pad) { r ->
            ListBody("report") {
                item {
                    WhiteCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Ink)
                                Text(listOfNotNull(r.student?.name, r.program, r.company).joinToString(" · "), color = Muted, fontSize = 12.sp)
                            }
                            StatusPill(r.reviewState, if (sup) r.status_label else null)
                        }
                        InfoRow("ប្រភេទ", if (r.type == "final") "របាយការណ៍ចុងក្រោយ" else "ប្រចាំសប្តាហ៍ ទី ${r.week_number ?: "-"}")
                        InfoRow("រយៈពេល", r.period_label?.takeIf { it.isNotBlank() } ?: "${Fmt.date(r.period_start)} – ${Fmt.date(r.period_end)}")
                        InfoRow("ផ្ញើនៅ", Fmt.dateTime(r.submitted_at))
                        Spacer(Modifier.height(6.dp))
                        Text(r.notes?.takeIf { it.isNotBlank() } ?: "(គ្មានខ្លឹមសារ)", color = Ink, modifier = Modifier.testTag("report_notes"))
                        r.feedback?.takeIf { it.isNotBlank() }?.let {
                            Spacer(Modifier.height(8.dp))
                            Text("មតិយោបល់៖ $it", color = Blue, fontSize = 13.sp)
                        }
                    }
                }
                if (!sup && r.reviewState in setOf("draft", "pending")) item {
                    OutlinedButton({ nav.navigate("report_edit/${r.id}") }, Modifier.fillMaxWidth().testTag("edit_report")) { Icon(Icons.Filled.Edit, null); Spacer(Modifier.width(6.dp)); Text("កែសម្រួល") }
                }
                if (r.can_review) item {
                    WhiteCard(Modifier.testTag("review_box")) {
                        SectionTitle("ពិនិត្យ · Review")
                        Field(feedback, { feedback = it }, "មតិយោបល់ · Feedback (ចាំបាច់ពេលបដិសេធ)", "review_feedback", minLines = 2)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ vm.act(success = "បានអនុម័ត") { it.reviewReport(r.id, ReviewReq("approved", feedback.ifBlank { null })) } },
                                Modifier.weight(1f).testTag("approve"), enabled = !vm.busy, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("អនុម័ត") }
                            Button({ vm.act(success = "បានបដិសេធ") { it.reviewReport(r.id, ReviewReq("rejected", feedback.ifBlank { null })) } },
                                Modifier.weight(1f).testTag("reject"), enabled = !vm.busy, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("បដិសេធ") }
                        }
                    }
                }
                if (r.can_resubmit) item {
                    WhiteCard(Modifier.testTag("resubmit_box")) {
                        SectionTitle("កែ និងផ្ញើម្តងទៀត · Resubmit")
                        Field(resubmit, { resubmit = it }, "ខ្លឹមសារដែលបានកែ", "resubmit_notes", minLines = 4)
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("ផ្ញើម្តងទៀត", enabled = resubmit.isNotBlank() && !vm.busy) {
                            vm.act(success = "បានផ្ញើម្តងទៀត", then = { resubmit = "" }) { it.resubmitReport(r.id, NotesReq(resubmit)) }
                        }
                    }
                }
                item { SectionTitle("ការសន្ទនា · Thread (${r.thread.size})") }
                items(r.thread, key = { it.id }) { f ->
                    WhiteCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(f.author?.name.orEmpty(), fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
                            StatusPill(f.decision, decisionText(f.decision))
                        }
                        f.comment?.let { Text(it, color = Ink, fontSize = 14.sp) }
                        Text(Fmt.dateTime(f.created_at), color = Muted, fontSize = 11.sp)
                    }
                }
                if (r.reviewState != "draft") item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(comment, { comment = it }, Modifier.weight(1f).testTag("comment_input"), placeholder = { Text("សរសេរមតិ…") })
                        IconButton({ vm.act(success = "បានផ្ញើមតិ", then = { comment = "" }) { it.commentReport(r.id, CommentReq(comment)) } },
                            Modifier.testTag("comment_send"), enabled = comment.isNotBlank() && !vm.busy) { Icon(Icons.Filled.Send, "Send", tint = Blue) }
                    }
                }
            }
        }
    }
}

fun decisionText(d: String) = when (d) {
    "approved" -> "អនុម័ត"; "rejected" -> "បដិសេធ"; "comment" -> "មតិ"; "resubmitted" -> "ផ្ញើម្តងទៀត"; "submitted" -> "បានផ្ញើ"; else -> d
}

// ---------------------------------------------------------------- documents

data class DocumentsData(val res: DocumentsRes, val placements: List<Placement>)

@Composable
fun DocumentsScreen(placement: Int, sup: Boolean, onBack: () -> Unit) {
    val vm = rememberData("documents$placement") { api ->
        DocumentsData(api.documents(placement.takeIf { it > 0 }), if (placement > 0) emptyList() else api.placements(status = "active").items)
    }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = Iis.session.state.value.user?.id
    var uploading by remember { mutableStateOf(false) }
    var kind by remember { mutableStateOf("") }
    var target by remember { mutableStateOf(placement) }
    var reviewing by remember { mutableStateOf<Document?>(null) }
    var deleting by remember { mutableStateOf<Document?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.act(success = "បានផ្ទុកឯកសារឡើង", then = { uploading = false }) {
            val text = "text/plain".toMediaType()
            it.uploadDocument(target.toString().toRequestBody(text), kind.toRequestBody(text), ctx.toPart(uri))
        }
    }
    Page("ឯកសារ · Documents", onBack, fab = {
        FloatingActionButton({ uploading = true }, Modifier.testTag("add_document"), containerColor = Blue) { Icon(Icons.Filled.Upload, "Upload", tint = Color.White) }
    }) { pad ->
        Loaded(vm, pad) { d ->
            ListBody("documents") {
                if (d.res.items.isEmpty()) item { Empty("មិនទាន់មានឯកសារ។") }
                items(d.res.items, key = { it.id }) { doc ->
                    WhiteCard(Modifier.testTag("doc_${doc.id}")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Description, null, tint = Blue)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(doc.name, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 2)
                                Text("${doc.kind_label} · ${doc.uploaded_by?.name.orEmpty()} · ${Fmt.dateTime(doc.uploaded_at)}", color = Muted, fontSize = 11.sp)
                            }
                            StatusPill(doc.status, doc.status_label)
                        }
                        doc.review_note?.let { Text("កំណត់ចំណាំ៖ $it", color = Orange, fontSize = 12.sp) }
                        Row {
                            TextButton({ scope.launch { open(ctx, doc) } }, Modifier.testTag("open_${doc.id}")) { Icon(Icons.Filled.Download, null); Text("បើក") }
                            if (sup && doc.status == "submitted") TextButton({ reviewing = doc }, Modifier.testTag("review_${doc.id}")) { Text("ពិនិត្យ") }
                            if (doc.uploaded_by?.id == me && doc.status != "verified") TextButton({ deleting = doc }) { Text("លុប", color = Red) }
                        }
                    }
                }
            }
            if (uploading) {
                val choices = if (placement > 0) emptyList() else d.placements
                if (target == 0) target = choices.firstOrNull()?.id ?: 0
                if (kind.isEmpty()) kind = d.res.kinds.firstOrNull()?.key.orEmpty()
                AlertDialog(onDismissRequest = { uploading = false }, title = { Text("ផ្ទុកឯកសារឡើង") },
                    text = {
                        Column {
                            if (placement == 0 && choices.isEmpty()) Text("គ្មានកម្មសិក្សាកំពុងដំណើរការ។", color = Red)
                            choices.takeIf { it.size > 1 }?.forEach { p ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(target == p.id, { target = p.id }); Text(p.student?.name ?: p.program.title.orEmpty())
                                }
                            }
                            Text("ប្រភេទ", fontWeight = FontWeight.SemiBold)
                            d.res.kinds.forEach { k ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(kind == k.key, { kind = k.key }, Modifier.testTag("kind_${k.key}")); Text(k.label)
                                }
                            }
                            Text("PDF, DOC, DOCX, JPG ឬ PNG · អតិបរមា 5 MB", color = Muted, fontSize = 11.sp)
                        }
                    },
                    confirmButton = {
                        TextButton({ picker.launch(arrayOf("application/pdf", "application/msword", "image/jpeg", "image/png",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) }, enabled = target > 0 && kind.isNotEmpty()) { Text("ជ្រើសឯកសារ") }
                    },
                    dismissButton = { TextButton({ uploading = false }) { Text("បោះបង់") } })
            }
            reviewing?.let { doc ->
                var reason by remember { mutableStateOf("") }
                AlertDialog(onDismissRequest = { reviewing = null }, title = { Text("ពិនិត្យ ${doc.name}") },
                    text = { Field(reason, { reason = it }, "មូលហេតុ (ពេលបដិសេធ)", "doc_reason") },
                    confirmButton = {
                        TextButton({ vm.act(success = "បានផ្ទៀងផ្ទាត់", then = { reviewing = null }) { it.reviewDocument(doc.id, DocumentReviewReq("verified", null)) } },
                            Modifier.testTag("verify_doc")) { Text("ផ្ទៀងផ្ទាត់") }
                    },
                    dismissButton = {
                        TextButton({ vm.act(success = "បានបដិសេធ", then = { reviewing = null }) { it.reviewDocument(doc.id, DocumentReviewReq("rejected", reason.ifBlank { null })) } },
                            Modifier.testTag("reject_doc")) { Text("បដិសេធ", color = Red) }
                    })
            }
            deleting?.let { doc -> Confirm("លុបឯកសារ", "លុប ${doc.name}?", "លុប", { deleting = null }) { vm.act(success = "បានលុប") { it.deleteDocument(doc.id) } } }
        }
    }
}

/** Downloads a document into the app's cache and opens it in another app. */
private suspend fun open(ctx: android.content.Context, doc: Document) {
    try {
        val file = withContext(Dispatchers.IO) {
            val res = call { Iis.api.downloadDocument(doc.id) }
            if (!res.isSuccessful) throw AppException.from(retrofit2.HttpException(res))
            val dir = File(ctx.cacheDir, "documents").apply { mkdirs() }
            val safe = doc.name.replace(Regex("[^\\p{L}\\p{N}._ -]"), "_").ifBlank { "document-${doc.id}" }
            File(dir, "${doc.id}-$safe").also { f -> res.body()!!.byteStream().use { i -> f.outputStream().use { o -> i.copyTo(o) } } }
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
        val type = ctx.contentResolver.getType(uri) ?: "application/octet-stream"
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try { ctx.startActivity(Intent.createChooser(view, doc.name)) } catch (e: Exception) { toast(ctx, "បានទាញយក ប៉ុន្តែគ្មានកម្មវិធីបើកឯកសារប្រភេទនេះ។") }
    } catch (e: Throwable) {
        toast(ctx, AppException.from(e).detail)
    }
}

// ---------------------------------------------------------------- evaluations

@Composable
fun EvaluationsScreen(nav: NavHostController, placement: Int, sup: Boolean, onBack: () -> Unit) {
    val vm = rememberData("evaluations$placement") { it.evaluations(placement.takeIf { p -> p > 0 }) }
    LaunchedEffect(Unit) { vm.refresh() }
    Page("ការវាយតម្លៃ · Evaluations", onBack, actions = {
        if (sup && placement > 0) IconButton({ nav.navigate("evaluate/$placement") }, Modifier.testTag("evaluate")) { Icon(Icons.Filled.RateReview, "Evaluate") }
    }) { pad ->
        Loaded(vm, pad) { res ->
            ListBody("evaluations") {
                item { Text("ពិន្ទុជាប់៖ %.0f / 100".format(res.pass_mark), color = Muted, fontSize = 12.sp) }
                if (res.items.isEmpty()) item { Empty("មិនទាន់មានការវាយតម្លៃ។") }
                items(res.items, key = { it.id }) { e ->
                    WhiteCard(Modifier.testTag("evaluation_${e.id}")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.student?.name ?: e.program ?: "ការវាយតម្លៃ", fontWeight = FontWeight.Bold, color = Ink)
                                Text("${e.supervisor?.name.orEmpty()} · ${Fmt.date(e.evaluated_on)}", color = Muted, fontSize = 12.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("%.1f".format(e.grade), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (e.passed) Green else Red)
                                Text("${e.band ?: ""} · ${if (e.passed) "ជាប់" else "ធ្លាក់"}", fontSize = 12.sp, color = Muted)
                            }
                        }
                        e.scores.forEach { s ->
                            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                Text(s.name.orEmpty(), color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text("%.1f / %.0f".format(s.score, s.max_score), color = Muted, fontSize = 13.sp)
                            }
                        }
                        e.notes?.let { Spacer(Modifier.height(6.dp)); Text(it, color = Ink, fontSize = 13.sp) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- schedule

@Composable
fun ScheduleScreen(nav: NavHostController, sup: Boolean, onBack: () -> Unit) {
    val vm = rememberData("schedule") { it.schedule() }
    var cancel by remember { mutableStateOf<Meeting?>(null) }
    LaunchedEffect(Unit) { vm.refresh() }
    Page("កាលវិភាគ · Schedule", onBack, fab = {
        if (sup) FloatingActionButton({ nav.navigate("schedule_new") }, Modifier.testTag("add_meeting"), containerColor = Blue) { Icon(Icons.Filled.Add, "New", tint = Color.White) }
    }) { pad ->
        Loaded(vm, pad) { res ->
            ListBody("schedule") {
                item { Text("${Fmt.date(res.from)} – ${Fmt.date(res.to)}", color = Muted, fontSize = 12.sp) }
                if (res.items.isEmpty()) item { Empty("គ្មានការប្រជុំ ឬថ្ងៃកំណត់ក្នុងរយៈពេលនេះ។") }
                items(res.items, key = { it.id }) { m ->
                    WhiteCard(Modifier.testTag("meeting_${m.id}")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (m.kind == "deadline") Icons.Filled.Alarm else Icons.Filled.Groups, null, tint = if (m.kind == "deadline") Orange else Blue)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(m.title, fontWeight = FontWeight.SemiBold, color = Ink)
                                Text(Fmt.dateTime(m.starts_at) + (m.ends_at?.let { " – ${Fmt.time(it)}" } ?: ""), color = Muted, fontSize = 12.sp)
                                m.student?.let { Text(it.name, color = Muted, fontSize = 12.sp) }
                                m.topic?.let { Text(it, color = Ink, fontSize = 13.sp) }
                            }
                            if (sup) IconButton({ cancel = m }, Modifier.testTag("cancel_${m.id}")) { Icon(Icons.Filled.Delete, "Cancel", tint = Red) }
                        }
                    }
                }
                if (res.program_ends.isNotEmpty()) {
                    item { SectionTitle("ថ្ងៃបញ្ចប់កម្មសិក្សា") }
                    items(res.program_ends, key = { "end${it.registration_id}" }) { e ->
                        WhiteCard { Text(e.program, color = Ink); Text(Fmt.date(e.date), color = Orange, fontSize = 12.sp) }
                    }
                }
            }
            cancel?.let { m -> Confirm("លុបចោល", "លុបចោល \"${m.title}\"? និស្សិតនឹងទទួលបានការជូនដំណឹង។", "លុបចោល", { cancel = null }) {
                vm.act(success = "បានលុបចោល") { it.cancelMeeting(m.id) } } }
        }
    }
}

// ---------------------------------------------------------------- certificates

@Composable
fun CertificatesScreen(onBack: () -> Unit) {
    val vm = rememberData("certificates") { it.certificates() }
    val ctx = LocalContext.current
    Page("វិញ្ញាបនបត្រ · Certificates", onBack) { pad ->
        Loaded(vm, pad) { res ->
            ListBody("certificates") {
                if (res.items.isEmpty()) item { Empty("មិនទាន់មានវិញ្ញាបនបត្រ។ វិញ្ញាបនបត្រចេញបន្ទាប់ពីបញ្ចប់កម្មសិក្សា។") }
                items(res.items, key = { it.id }) { c ->
                    WhiteCard(Modifier.testTag("certificate_${c.id}")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WorkspacePremium, null, tint = if (c.valid) Green else Red, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.serial, fontWeight = FontWeight.Bold, color = Ink)
                                Text("ចេញ ${Fmt.date(c.issued_at)}", color = Muted, fontSize = 12.sp)
                            }
                            if (c.valid) Pill("មានសុពលភាព", Color(0xFFE8F5E9), Green) else Pill("ដកហូត", Color(0xFFFDECEA), Red)
                        }
                        c.details?.forEach { (k, v) -> if (v != null && v !is Map<*, *> && v !is List<*>) InfoRow(k.replace('_', ' '), v.toString().removeSuffix(".0")) }
                        c.revoked_reason?.let { Text("មូលហេតុ៖ $it", color = Red, fontSize = 12.sp) }
                        TextButton({ ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(c.verify_url))) }, Modifier.testTag("verify_${c.id}")) {
                            Icon(Icons.Filled.OpenInBrowser, null); Spacer(Modifier.width(4.dp)); Text("បើក និងផ្ទៀងផ្ទាត់")
                        }
                    }
                }
            }
        }
    }
}
