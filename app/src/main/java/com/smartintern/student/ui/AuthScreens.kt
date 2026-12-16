package com.smartintern.student.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartintern.student.BuildConfig
import com.smartintern.student.Iis
import com.smartintern.student.R
import com.smartintern.student.data.AppException
import com.smartintern.student.data.LoginReq
import com.smartintern.student.data.RegisterReq
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(expired: Boolean, onRegister: () -> Unit) {
    val scope = rememberCoroutineScope()
    var login by rememberSaveable { mutableStateOf(Iis.session.lastLogin) }
    var password by rememberSaveable { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<AppException?>(null) }

    DarkStatusBarIcons()
    // Bars and keyboard padding go outside the scroll, so the content stays clear of the status bar and scrolls above the keyboard.
    Column(Modifier.fillMaxSize().background(Bg).systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(40.dp))
        // app_logo.png is a white rounded tile on a black square with no transparency: zoom past the black edge and
        // clip to the tile's own rounded shape, so only the tile shows.
        Box(Modifier.size(88.dp).clip(RoundedCornerShape(22)).border(1.dp, Line, RoundedCornerShape(22))) {
            Image(painterResource(R.drawable.app_logo), null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.13f; scaleY = 1.13f })
        }
        Spacer(Modifier.height(12.dp))
        Text("Internship Information System", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Ink)
        Text("ប្រព័ន្ធព័ត៌មានកម្មសិក្សា · និស្សិត និងអ្នកណែនាំ", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        if (expired) {
            Text("សម័យប្រើប្រាស់បានផុតកំណត់ ឬគណនីត្រូវបានបិទ។ សូមចូលម្តងទៀត។", color = Orange, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().testTag("expired").padding(bottom = 12.dp))
        }
        WhiteCard {
            Field(login, { login = it.trim() }, "អ៊ីមែល ឬ អត្តលេខនិស្សិត · Email or student ID", "login",
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Email), error = error?.fieldErrors?.get("login")?.firstOrNull())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth().testTag("password"), label = { Text("ពាក្យសម្ងាត់ · Password") },
                singleLine = true, visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = { IconButton({ show = !show }) { Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null) } })
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it.message, color = Color(0xFFC62828), fontSize = 13.sp, modifier = Modifier.testTag("login_error"))
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(if (busy) "កំពុងចូល…" else "ចូល · Sign in", Modifier.testTag("sign_in"), enabled = !busy && login.isNotBlank() && password.isNotBlank()) {
                busy = true; error = null
                scope.launch {
                    try {
                        val res = com.smartintern.student.data.call { Iis.api.login(LoginReq(login, password, "android")) }
                        Iis.session.signIn(res, login)
                    } catch (e: Throwable) {
                        error = AppException.from(e)
                    } finally { busy = false }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onRegister, Modifier.testTag("go_register")) { Text("មិនទាន់មានគណនី? ចុះឈ្មោះជានិស្សិត") }
        Text("v${BuildConfig.VERSION_NAME}", color = Muted, fontSize = 11.sp)
    }
}

@Composable
fun RegisterScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var sid by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var pass2 by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<AppException?>(null) }
    var done by remember { mutableStateOf<String?>(null) }

    Page("ចុះឈ្មោះ · Register", onBack) { pad ->
        Column(Modifier.padding(pad).imePadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
            val f = error?.fieldErrors.orEmpty()
            if (done != null) {
                WhiteCard {
                    Text(done!!, color = Green, modifier = Modifier.testTag("register_done"))
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("ត្រឡប់ទៅចូល", onClick = onBack)
                }
                return@Column
            }
            WhiteCard {
                Field(name, { name = it }, "ឈ្មោះពេញ · Full name", "reg_name", error = f["name"]?.first())
                Field(email, { email = it.trim() }, "អ៊ីមែល · Email", "reg_email", error = f["email"]?.first(), keyboard = KeyboardOptions(keyboardType = KeyboardType.Email))
                Field(sid, { sid = it.trim() }, "អត្តលេខនិស្សិត · Student ID (optional)", "reg_sid", error = f["student_id"]?.first())
                Field(pass, { pass = it }, "ពាក្យសម្ងាត់ · Password", "reg_pass", error = f["password"]?.first(), visual = PasswordVisualTransformation())
                Field(pass2, { pass2 = it }, "បញ្ជាក់ពាក្យសម្ងាត់ · Confirm password", "reg_pass2", visual = PasswordVisualTransformation())
                error?.takeIf { it.fieldErrors.isEmpty() }?.let { Text(it.message, color = Color(0xFFC62828)) }
                Spacer(Modifier.height(12.dp))
                PrimaryButton(if (busy) "កំពុងផ្ញើ…" else "ចុះឈ្មោះ", enabled = !busy) {
                    busy = true; error = null
                    scope.launch {
                        try {
                            val r = com.smartintern.student.data.call { Iis.api.register(RegisterReq(name, email, sid.ifBlank { null }, pass, pass2)) }
                            done = r.message ?: "បានចុះឈ្មោះ។ សូមរង់ចាំការអនុម័តពីរដ្ឋបាល។"
                        } catch (e: Throwable) { error = AppException.from(e) } finally { busy = false }
                    }
                }
            }
        }
    }
}
