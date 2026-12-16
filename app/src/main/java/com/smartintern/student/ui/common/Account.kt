package com.smartintern.student.ui.common

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.smartintern.student.Iis
import com.smartintern.student.data.*
import com.smartintern.student.ui.*
import kotlinx.coroutines.launch

@Composable
fun MoreMenu(nav: NavHostController, user: UserDto) {
    val sup = user.isSupervisor
    val notes = rememberData("more_notifications") { it.notifications() }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { notes.refresh() }
    Page("ផ្សេងៗ · More", null) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp).testTag("more"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(onClick = { nav.navigate("profile") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(user.name, 52)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(user.name, fontWeight = FontWeight.Bold, color = Ink)
                        Text("${roleText(user.role)} · ${user.email}", color = Muted, fontSize = 12.sp)
                    }
                }
            }
            MenuRow("ការជូនដំណឹង · Notifications", Icons.Filled.Notifications, "m_notifications", badge = notes.data?.unread ?: 0) { nav.navigate("notifications") }
            MenuRow("សេចក្តីប្រកាស · Announcements", Icons.Filled.Campaign, "m_announcements") { nav.navigate("announcements") }
            if (sup) {
                MenuRow("តាមដាន · Monitoring", Icons.Filled.MonitorHeart, "m_monitoring") { nav.navigate("monitoring") }
                MenuRow("របាយការណ៍សង្ខេប · Reports", Icons.Filled.Assessment, "m_summary") { nav.navigate("summary") }
            } else {
                MenuRow("កម្មវិធីកម្មសិក្សា · Programs", Icons.Filled.Search, "m_programs") { nav.navigate("programs") }
                MenuRow("ពាក្យស្នើសុំ · Applications", Icons.Filled.Assignment, "m_applications") { nav.navigate("applications") }
            }
            MenuRow("វត្តមាន · Attendance", Icons.Filled.EventAvailable, "m_attendance") { nav.navigate("attendance/0") }
            MenuRow("កាលវិភាគ · Schedule", Icons.Filled.CalendarMonth, "m_schedule") { nav.navigate("schedule") }
            MenuRow("ឯកសារ · Documents", Icons.Filled.Folder, "m_documents") { nav.navigate("documents/0") }
            MenuRow("ការវាយតម្លៃ · Evaluations", Icons.Filled.Grade, "m_evaluations") { nav.navigate("evaluations/0") }
            MenuRow("វិញ្ញាបនបត្រ · Certificates", Icons.Filled.WorkspacePremium, "m_certificates") { nav.navigate("certificates") }
            MenuRow("ប្តូរពាក្យសម្ងាត់ · Password", Icons.Filled.Lock, "m_password") { nav.navigate("password") }
            MenuRow("ចាកចេញ · Sign out", Icons.AutoMirrored.Filled.Logout, "m_logout") { confirm = true }
        }
    }
    if (confirm) Confirm("ចាកចេញ", "ចាកចេញពីគណនីនេះ?", "ចាកចេញ", { confirm = false }) {
        scope.launch {
            // Revoke the token on the server; if that fails, say so, then forget it on this device anyway.
            runCatching { call { Iis.api.logout() } }.onFailure { toast(ctx, "បានចាកចេញពីឧបករណ៍នេះ ប៉ុន្តែម៉ាស៊ីនមេមិនបានឆ្លើយតប៖ ${(it as? AppException)?.message}") }
            Iis.session.signOut()
        }
    }
}

@Composable
fun ProfileScreen(nav: NavHostController, sup: Boolean, onBack: () -> Unit) {
    val vm = rememberData("profile") { it.profile() }
    val ctx = LocalContext.current
    var editing by remember { mutableStateOf(false) }
    var removeCv by remember { mutableStateOf(false) }
    val pickCv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.act(success = "បានផ្ទុក CV ឡើង") { it.uploadCv(ctx.toPart(uri)) }
    }
    Page("ប្រវត្តិរូប · Profile", onBack, actions = {
        IconButton({ editing = true }, Modifier.testTag("edit_profile")) { Icon(Icons.Filled.Edit, "Edit") }
    }) { pad ->
        Loaded(vm, pad) { p ->
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp).testTag("profile"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WhiteCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p.name, 60)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(p.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
                            Text(roleText(p.role), color = Blue)
                            if (!p.email_verified) Text("អ៊ីមែលមិនទាន់ផ្ទៀងផ្ទាត់", color = Orange, fontSize = 11.sp)
                        }
                    }
                }
                WhiteCard {
                    InfoRow("អ៊ីមែល", p.email, Icons.Filled.Email)
                    InfoRow("ទូរស័ព្ទ", p.phone, Icons.Filled.Phone)
                    if (!sup) {
                        InfoRow("អត្តលេខ", p.student_id, Icons.Filled.Badge)
                        InfoRow("ទីតាំង", p.location, Icons.Filled.Place)
                        InfoRow("ថ្ងៃកំណើត", p.birth_date_label ?: Fmt.date(p.birth_date), Icons.Filled.Cake)
                        InfoRow("ជំនាញ", p.major, Icons.Filled.School)
                        InfoRow("ជំនាន់", p.cohort, Icons.Filled.Groups)
                    }
                    InfoRow("ដេប៉ាតឺម៉ង់", p.department, Icons.Filled.Apartment)
                }
                if (!sup) WhiteCard {
                    SectionTitle("CV")
                    val cv = p.cv
                    if (cv == null) Text("មិនទាន់មាន CV។", color = Muted) else {
                        Text(cv.name, color = Ink, fontWeight = FontWeight.Medium, modifier = Modifier.testTag("cv_name"))
                        Text("${cv.size} · ${cv.uploaded}", color = Muted, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({ pickCv.launch(arrayOf("application/pdf", "application/msword",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) }, Modifier.testTag("upload_cv")) {
                            Icon(Icons.Filled.Upload, null); Spacer(Modifier.width(4.dp)); Text(if (cv == null) "ផ្ទុកឡើង" else "ជំនួស")
                        }
                        if (cv != null) OutlinedButton({ removeCv = true }) { Text("លុប", color = Color(0xFFC62828)) }
                    }
                    Text("PDF, DOC ឬ DOCX · អតិបរមា 5 MB", color = Muted, fontSize = 11.sp)
                }
            }
            if (editing) EditProfile(p, sup, { editing = false }) { req -> vm.act(success = "បានរក្សាទុក", then = { editing = false }) { it.updateProfile(req) } }
            if (removeCv) Confirm("លុប CV", "លុប CV របស់អ្នក?", "លុប", { removeCv = false }) { vm.act { it.deleteCv() } }
        }
    }
}

@Composable
private fun EditProfile(p: Profile, sup: Boolean, onDismiss: () -> Unit, onSave: (ProfileUpdate) -> Unit) {
    var phone by remember { mutableStateOf(p.phone.orEmpty()) }
    var location by remember { mutableStateOf(p.location.orEmpty()) }
    var birth by remember { mutableStateOf(Fmt.day(p.birth_date)) }
    var picking by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("កែប្រវត្តិរូប") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Field(phone, { phone = it }, "ទូរស័ព្ទ · Phone", "edit_phone", keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone))
                if (!sup) {
                    Field(location, { location = it }, "ទីតាំង · Location", "edit_location")
                    OutlinedButton({ picking = true }, Modifier.fillMaxWidth()) { Text("ថ្ងៃកំណើត៖ ${Fmt.date(birth)}") }
                }
                Text("ឈ្មោះ អ៊ីមែល និងតួនាទី អាចកែបានដោយរដ្ឋបាលតែប៉ុណ្ណោះ។", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = { TextButton({ onSave(if (sup) ProfileUpdate(phone) else ProfileUpdate(phone, location, birth?.toString())) }, Modifier.testTag("save_profile")) { Text("រក្សាទុក") } },
        dismissButton = { TextButton(onDismiss) { Text("បោះបង់") } })
    if (picking) DatePick(birth ?: Fmt.today().minusYears(20), { picking = false }) { birth = it }
}

@Composable
fun PasswordScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<AppException?>(null) }
    Page("ប្តូរពាក្យសម្ងាត់ · Password", onBack) { pad ->
        Column(Modifier.padding(pad).padding(16.dp)) {
            WhiteCard {
                val f = error?.fieldErrors.orEmpty()
                Field(current, { current = it }, "ពាក្យសម្ងាត់បច្ចុប្បន្ន", "pw_current", error = f["current_password"]?.first(), visual = PasswordVisualTransformation())
                Field(next, { next = it }, "ពាក្យសម្ងាត់ថ្មី (យ៉ាងតិច 8 តួ)", "pw_new", error = f["password"]?.first(), visual = PasswordVisualTransformation())
                Field(confirm, { confirm = it }, "បញ្ជាក់ពាក្យសម្ងាត់ថ្មី", "pw_confirm", visual = PasswordVisualTransformation())
                error?.takeIf { it.fieldErrors.isEmpty() }?.let { Text(it.message, color = Color(0xFFC62828)) }
                Spacer(Modifier.height(12.dp))
                PrimaryButton("រក្សាទុក", enabled = !busy && current.isNotEmpty() && next.isNotEmpty()) {
                    busy = true; error = null
                    scope.launch {
                        try {
                            val r = call { Iis.api.changePassword(PasswordReq(current, next, confirm)) }
                            toast(ctx, r.message ?: "បានប្តូរពាក្យសម្ងាត់")
                            onBack()
                        } catch (e: Throwable) { error = AppException.from(e) } finally { busy = false }
                    }
                }
                Text("ឧបករណ៍ផ្សេងទៀតនឹងត្រូវចាកចេញ។", color = Muted, fontSize = 11.sp)
            }
        }
    }
}
