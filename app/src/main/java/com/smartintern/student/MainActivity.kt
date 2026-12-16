package com.smartintern.student

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartintern.student.ui.AppTheme
import com.smartintern.student.ui.LoginScreen
import com.smartintern.student.ui.MainNav
import com.smartintern.student.ui.RegisterScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                val s by Iis.session.state.collectAsStateWithLifecycle()
                val user = s.user
                when {
                    !s.ready -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                    user == null -> {
                        val nav = rememberNavController()
                        NavHost(nav, "login") {
                            composable("login") { LoginScreen(s.expired) { nav.navigate("register") } }
                            composable("register") { RegisterScreen { nav.popBackStack() } }
                        }
                    }
                    // A new navigation graph per account, so nothing from the last account's screens survives sign-out.
                    else -> key(user.id, user.role) { MainNav(user) }
                }
            }
        }
    }
}
