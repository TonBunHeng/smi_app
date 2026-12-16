package com.smartintern.student.ui.common

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DoneAll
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
import com.smartintern.student.data.Fmt
import com.smartintern.student.data.SendMessageReq
import com.smartintern.student.ui.*
import kotlinx.coroutines.delay

fun NavHostController.chat(id: Int, name: String) = navigate("chat/$id/${Uri.encode(name)}")

fun roleText(role: String?) = when (role) {
    "intern", "student" -> "និស្សិត"
    "supervisor" -> "អ្នកណែនាំ"
    "admin" -> "រដ្ឋបាល"
    "super_admin" -> "រដ្ឋបាលជាន់ខ្ពស់"
    else -> role.orEmpty()
}

@Composable
fun Contacts(nav: NavHostController) {
    val vm = rememberData("contacts") { it.contacts() }
    Page("សារ · Messages", null) { pad ->
        Loaded(vm, pad) { res ->
            ListBody("contacts") {
                if (res.items.isEmpty()) item { Empty("មិនទាន់មានអ្នកទំនាក់ទំនង។") }
                items(res.items, key = { it.id }) { c ->
                    WhiteCard(Modifier.testTag("contact_${c.id}"), onClick = { nav.chat(c.id, c.name) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(c.name)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.name, fontWeight = FontWeight.SemiBold, color = Ink)
                                Text(roleText(c.role), color = Muted, fontSize = 12.sp)
                            }
                            if (c.unread > 0) Badge(containerColor = Orange) { Text("${c.unread}") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Chat(contact: Int, name: String, onBack: () -> Unit) {
    val vm = rememberData("chat$contact") { it.messages(contact) }
    var text by rememberSaveable { mutableStateOf("") }
    // New messages arrive by polling every few seconds while the conversation is open.
    LaunchedEffect(contact) { while (true) { delay(5000); vm.load(silent = true) } }
    Page(name, onBack) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding()) {
            Box(Modifier.weight(1f)) {
                Loaded(vm) { res ->
                    val list = rememberLazyListState()
                    LaunchedEffect(res.items.size) { if (res.items.isNotEmpty()) list.scrollToItem(res.items.size - 1) }
                    LazyColumn(Modifier.fillMaxSize().testTag("chat"), list, PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (res.items.isEmpty()) item { Empty("មិនទាន់មានសារ។ ចាប់ផ្តើមការសន្ទនា។") }
                        items(res.items, key = { it.id }) { m ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
                                Column(Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(14.dp))
                                    .background(if (m.mine) Blue else Color.White).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(m.body, color = if (m.mine) Color.White else Ink)
                                    Text(m.time, color = if (m.mine) Color.White.copy(alpha = .7f) else Muted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(Color.White).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(text, { text = it }, Modifier.weight(1f).testTag("chat_input"), placeholder = { Text("សរសេរសារ…") }, maxLines = 4)
                IconButton({ val body = text.trim(); vm.act(then = { text = "" }) { it.sendMessage(SendMessageReq(body, contact)) } },
                    Modifier.testTag("chat_send"), enabled = text.isNotBlank() && !vm.busy) { Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = Blue) }
            }
        }
    }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    val vm = rememberData("notifications") { it.notifications() }
    Page("ការជូនដំណឹង · Notifications", onBack, actions = {
        IconButton({ vm.act(success = "បានសម្គាល់ថាបានអានទាំងអស់") { it.readAllNotifications() } }, Modifier.testTag("read_all")) { Icon(Icons.Filled.DoneAll, "Mark all read") }
    }) { pad ->
        Loaded(vm, pad) { res ->
            ListBody("notifications") {
                item { Text("មិនទាន់អាន ${res.unread}", color = Muted, fontSize = 12.sp) }
                if (res.items.isEmpty()) item { Empty("មិនមានការជូនដំណឹង។") }
                items(res.items, key = { it.id }) { n ->
                    WhiteCard(onClick = if (!n.read) ({ vm.act(reload = true) { it.readNotification(n.id) } }) else null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!n.read) Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(Orange))
                            if (!n.read) Spacer(Modifier.width(8.dp))
                            Text(n.title, fontWeight = if (n.read) FontWeight.Normal else FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                        }
                        n.body?.let { Text(it, color = Muted, fontSize = 13.sp) }
                        Text("${n.ago} · ${Fmt.dateTime(n.created_at)}", color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AnnouncementsScreen(onBack: () -> Unit) {
    val vm = rememberData("announcements") { it.announcements() }
    Page("សេចក្តីប្រកាស · Announcements", onBack) { pad ->
        Loaded(vm, pad) { res ->
            ListBody("announcements") {
                if (res.items.isEmpty()) item { Empty("មិនមានសេចក្តីប្រកាស។") }
                items(res.items, key = { it.id }) { a ->
                    WhiteCard {
                        Text(a.title, fontWeight = FontWeight.Bold, color = Ink)
                        Text("${a.author.orEmpty()} · ${Fmt.dateTime(a.published_at)}", color = Muted, fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(a.body, color = Ink, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
