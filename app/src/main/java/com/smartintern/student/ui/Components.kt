package com.smartintern.student.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.smartintern.student.data.AppException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

fun toast(ctx: Context, msg: String?) { if (!msg.isNullOrBlank()) Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show() }

/** Shows each action's result message as a toast. */
@Composable
fun <T> Events(vm: DataViewModel<T>) {
    val ctx = LocalContext.current
    LaunchedEffect(vm) { vm.events.collect { toast(ctx, it.text) } }
}

/** A screen with a top bar and back arrow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, fab: @Composable () -> Unit = {},
         content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(title = { Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { if (onBack != null) IconButton(onBack, Modifier.testTag("back")) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Blue, titleContentColor = Color.White,
                    navigationIconContentColor = Color.White, actionIconContentColor = Color.White))
        },
        floatingActionButton = fab,
    ) { pad ->
        // Marks the bars' space as used, so imePadding() inside a screen adds only the keyboard's height above it.
        Box(Modifier.fillMaxSize().consumeWindowInsets(pad)) { content(pad) }
    }
}

/** Dark status-bar icons while this screen is shown, for screens without the blue top bar (the app's default is white icons). */
@Composable
fun DarkStatusBarIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        var c = view.context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val bars = (c as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        bars?.isAppearanceLightStatusBars = true
        onDispose { bars?.isAppearanceLightStatusBars = false }
    }
}

/** Loads [vm] and shows [content] with pull-to-refresh, or the error with a retry button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Loaded(vm: DataViewModel<T>, padding: PaddingValues = PaddingValues(0.dp), content: @Composable (T) -> Unit) {
    Events(vm)
    Box(Modifier.fillMaxSize().padding(padding)) {
        when (val s = vm.state) {
            UiState.Loading -> Box(Modifier.fillMaxSize().testTag("loading"), Alignment.Center) { CircularProgressIndicator(color = Blue) }
            is UiState.Err -> ErrorView(s.error) { vm.load() }
            is UiState.Ok -> PullToRefreshBox(isRefreshing = vm.refreshing, onRefresh = { vm.pullRefresh() }, modifier = Modifier.fillMaxSize()) {
                content(s.data)
            }
        }
        if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter), color = Orange)
    }
}

@Composable
fun ErrorView(e: AppException, retry: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp).testTag("error"), Arrangement.Center, Alignment.CenterHorizontally) {
        Icon(if (e.isNetwork) Icons.Filled.CloudOff else Icons.Filled.ErrorOutline, null, tint = Orange, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text(e.detail, color = Ink, textAlign = TextAlign.Center)
        if (e.status > 0) Text("HTTP ${e.status} · ${e.code}", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        Button(retry, colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("ព្យាយាមម្តងទៀត") }
    }
}

/** A scrolling list with standard padding. */
@Composable
fun ListBody(tag: String = "list", content: LazyListScope.() -> Unit) {
    LazyColumn(Modifier.fillMaxSize().testTag(tag), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
fun Empty(text: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp).testTag("empty"), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.Inbox, null, tint = Line, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(8.dp))
        Text(text, color = Muted, textAlign = TextAlign.Center)
    }
}

@Composable
fun SectionTitle(text: String) = Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))

@Composable
fun WhiteCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val m = modifier.fillMaxWidth()
    val colors = CardDefaults.cardColors(containerColor = Color.White)
    val shape = RoundedCornerShape(14.dp)
    val border = BorderStroke(1.dp, Line)
    // The column fills the card, so content aligned to the centre or end lines up with the card, not with its widest child.
    if (onClick != null) Card(onClick, m, shape = shape, colors = colors, border = border) { Column(Modifier.fillMaxWidth().padding(14.dp), content = content) }
    else Card(m, shape = shape, colors = colors, border = border) { Column(Modifier.fillMaxWidth().padding(14.dp), content = content) }
}

@Composable
fun Pill(text: String, bg: Color, fg: Color) {
    Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp))
}

private val good = setOf("approved", "verified", "completed", "in_progress", "assigned", "submitted", "valid", "passed")
private val bad = setOf("rejected", "cancelled", "revoked", "failed")
private val warn = setOf("draft", "under_review")

/** A coloured status label. [label] is the server's translated text when it sends one. */
@Composable
fun StatusPill(status: String, label: String? = null) {
    val text = label ?: statusText(status)
    when (status) {
        in good -> Pill(text, Color(0xFFE8F5E9), Green)
        in bad -> Pill(text, Color(0xFFFDECEA), Color(0xFFC62828))
        in warn -> Pill(text, Color(0xFFFFF3E0), Orange)
        else -> Pill(text, Color(0xFFE3F2FD), Blue)
    }
}

fun statusText(s: String): String = when (s) {
    "pending" -> "កំពុងរង់ចាំ"
    "under_review" -> "កំពុងពិនិត្យ"
    "approved" -> "បានអនុម័ត"
    "rejected" -> "បានបដិសេធ"
    "assigned" -> "បានចាត់តាំង"
    "in_progress" -> "កំពុងអនុវត្ត"
    "completed" -> "បានបញ្ចប់"
    "cancelled" -> "បានលុបចោល"
    "draft" -> "ព្រាង"
    "submitted" -> "បានដាក់ស្នើ"
    "verified" -> "បានផ្ទៀងផ្ទាត់"
    else -> s
}

/** A label and value on one line. */
@Composable
fun InfoRow(label: String, value: String?, icon: ImageVector? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        if (icon != null) { Icon(icon, null, tint = Muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.weight(.42f))
        Text(value?.takeIf { it.isNotBlank() } ?: "—", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(.58f))
    }
}

/** A tappable menu entry. */
@Composable
fun MenuRow(text: String, icon: ImageVector, tag: String, badge: Int = 0, sub: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).clickable(onClick = onClick).testTag(tag)
        .padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Blue.copy(alpha = .1f)), Alignment.Center) { Icon(icon, null, tint = Blue, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text, color = Ink, fontWeight = FontWeight.SemiBold)
            if (sub != null) Text(sub, color = Muted, fontSize = 12.sp)
        }
        if (badge > 0) Badge(containerColor = Orange) { Text("$badge") }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Muted)
    }
}

/** A number with a caption, for dashboards. Put tiles in a Row with Modifier.height(IntrinsicSize.Min) so they share one height. */
@Composable
fun StatTile(value: String, label: String, color: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    WhiteCard(modifier.fillMaxHeight(), onClick) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 12.sp, color = Muted, maxLines = 2)
    }
}

/** "Demo Supervisor" → "DS"; a single name gives its first two letters. */
fun initials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return (if (words.size >= 2) "${words[0].take(1)}${words[1].take(1)}" else name.trim().take(2)).uppercase()
}

@Composable
fun Avatar(name: String, size: Int = 44) {
    val palette = listOf(Color(0xFF0B3A6F), Color(0xFFF57C20), Teal, Color(0xFF6A1B9A), Color(0xFFC62828), Blue)
    val color = palette[(name.hashCode() and 0x7fffffff) % palette.size]
    Box(Modifier.size(size.dp).clip(CircleShape).background(color), Alignment.Center) {
        Text(initials(name), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size / 3).sp)
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Blue, icon: ImageVector? = null, onClick: () -> Unit) {
    Button(onClick, modifier.fillMaxWidth().height(48.dp), enabled = enabled, shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Field(value: String, onChange: (String) -> Unit, label: String, tag: String, modifier: Modifier = Modifier, minLines: Int = 1,
          error: String? = null, keyboard: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
          visual: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None) {
    OutlinedTextField(value, onChange, modifier.fillMaxWidth().testTag(tag), label = { Text(label) }, minLines = minLines,
        singleLine = minLines == 1, isError = error != null, supportingText = error?.let { { Text(it) } },
        keyboardOptions = keyboard, visualTransformation = visual)
}

/** Asks before an action that can't be undone. */
@Composable
fun Confirm(title: String, text: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(text) },
        confirmButton = { TextButton({ onDismiss(); onConfirm() }, Modifier.testTag("confirm")) { Text(confirm) } },
        dismissButton = { TextButton(onDismiss) { Text("បោះបង់") } })
}

/** Reads a picked file into a multipart part. */
fun Context.toPart(uri: Uri, field: String = "file"): MultipartBody.Part {
    val name = contentResolver.query(uri, null, null, null, null)?.use { c ->
        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (c.moveToFirst() && i >= 0) c.getString(i) else null } ?: "file"
    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read the file")
    return MultipartBody.Part.createFormData(field, name, bytes.toRequestBody((contentResolver.getType(uri) ?: "application/octet-stream").toMediaTypeOrNull()))
}
