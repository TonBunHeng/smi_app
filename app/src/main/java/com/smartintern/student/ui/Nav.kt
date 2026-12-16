package com.smartintern.student.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.smartintern.student.data.UserDto
import com.smartintern.student.ui.common.*
import com.smartintern.student.ui.student.*
import com.smartintern.student.ui.supervisor.*

private data class Tab(val route: String, val kh: String, val en: String, val icon: ImageVector)

private val studentTabs = listOf(
    Tab("s_home", "ទំព័រដើម", "Home", Icons.Filled.Home),
    Tab("s_internship", "កម្មសិក្សា", "Internship", Icons.Filled.Work),
    Tab("s_reports", "របាយការណ៍", "Reports", Icons.Filled.Description),
    Tab("messages", "សារ", "Messages", Icons.AutoMirrored.Filled.Chat),
    Tab("more", "ផ្សេងៗ", "More", Icons.Filled.Menu),
)
private val supervisorTabs = listOf(
    Tab("v_home", "ទំព័រដើម", "Home", Icons.Filled.Home),
    Tab("v_students", "និស្សិត", "Students", Icons.Filled.Groups),
    Tab("v_reviews", "ពិនិត្យ", "Reviews", Icons.Filled.FactCheck),
    Tab("messages", "សារ", "Messages", Icons.AutoMirrored.Filled.Chat),
    Tab("more", "ផ្សេងៗ", "More", Icons.Filled.Menu),
)

// Screen changes. The navigation library's default is a 700 ms cross-fade on every change, which made each tap feel slow:
// a new screen slides in from the right with a fade (Back reverses it), and tabs switch with a short fade.
private const val PUSH_MS = 220
private const val TAB_MS = 150
private fun <T> push() = tween<T>(PUSH_MS, easing = FastOutSlowInEasing)
private val NavBackStackEntry.isTab get() = destination.route in tabRoutes
private val tabRoutes = (studentTabs + supervisorTabs).map { it.route }.toSet()
private val AnimatedContentTransitionScope<NavBackStackEntry>.tabSwitch get() = initialState.isTab && targetState.isTab

val screenEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    if (tabSwitch) fadeIn(tween(TAB_MS)) else slideInHorizontally(push()) { it / 5 } + fadeIn(push())
}
val screenExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    fadeOut(tween(if (tabSwitch) TAB_MS else PUSH_MS / 2))
}
val screenPopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    fadeIn(tween(if (tabSwitch) TAB_MS else PUSH_MS / 2))
}
val screenPopExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    if (tabSwitch) fadeOut(tween(TAB_MS)) else slideOutHorizontally(push()) { it / 5 } + fadeOut(push())
}

/** Moves to a bottom-bar tab, keeping one copy of each tab on the back stack. */
fun NavHostController.tab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun MainNav(user: UserDto) {
    val nav = rememberNavController()
    val sup = user.isSupervisor
    val tabs = if (sup) supervisorTabs else studentTabs
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    Scaffold(
        containerColor = Bg,
        contentWindowInsets = WindowInsetsZero,
        bottomBar = {
            if (tabs.any { it.route == current }) NavigationBar(containerColor = Color.White) {
                tabs.forEach { t ->
                    NavigationBarItem(selected = current == t.route, onClick = { nav.tab(t.route) }, modifier = Modifier.testTag("tab_${t.route}"),
                        icon = { Icon(t.icon, t.en) },
                        label = { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(t.kh, fontSize = 10.sp); Text(t.en, fontSize = 9.sp) } },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue, selectedTextColor = Blue, indicatorColor = Blue.copy(alpha = .1f),
                            unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        },
    ) { pad ->
        val back: () -> Unit = { nav.popBackStack() }
        val id = navArgument("id") { type = NavType.IntType }
        // consumeWindowInsets: the bottom bar already covers the system navigation bar, so screens inside must not pad for it again.
        NavHost(nav, tabs.first().route, Modifier.padding(pad).consumeWindowInsets(pad),
            enterTransition = screenEnter, exitTransition = screenExit, popEnterTransition = screenPopEnter, popExitTransition = screenPopExit) {
            // tabs
            composable("s_home") { StudentHome(nav, user) }
            composable("s_internship") { InternshipHub(nav) }
            composable("s_reports") { StudentReports(nav) }
            composable("v_home") { SupervisorHome(nav, user) }
            composable("v_students") { StudentsList(nav) }
            composable("v_reviews") { ReviewQueue(nav, 0, null) }
            composable("reviews/{id}", listOf(id)) { ReviewQueue(nav, it.arguments!!.getInt("id"), back) }
            composable("messages") { Contacts(nav) }
            composable("more") { MoreMenu(nav, user) }

            // student
            composable("programs") { Programs(nav, back) }
            composable("program/{id}", listOf(id)) { ProgramDetailScreen(it.arguments!!.getInt("id"), back) }
            composable("applications") { Applications(nav, back) }
            composable("report_new/{type}") { ReportEditor(it.arguments!!.getString("type")!!, null, back) }
            composable("report_edit/{id}", listOf(id)) { ReportEditor("weekly", it.arguments!!.getInt("id"), back) }
            composable("scan/{id}", listOf(id)) { ScanAttendance(it.arguments!!.getInt("id"), back) }

            // supervisor
            composable("monitoring") { Monitoring(nav, back) }
            composable("summary") { SummaryReport(nav, back) }
            composable("qr/{id}", listOf(id)) { AttendanceQr(it.arguments!!.getInt("id"), back) }
            composable("evaluate/{id}", listOf(id)) { EvaluateScreen(it.arguments!!.getInt("id"), back) }
            composable("schedule_new") { MeetingEditor(back) }

            // both roles
            composable("placement/{id}", listOf(id)) { PlacementScreen(nav, it.arguments!!.getInt("id"), sup, back) }
            composable("attendance/{id}", listOf(id)) { AttendanceScreen(nav, it.arguments!!.getInt("id"), sup, back) }
            composable("report/{id}", listOf(id)) { ReportDetail(nav, it.arguments!!.getInt("id"), sup, back) }
            composable("documents/{id}", listOf(id)) { DocumentsScreen(it.arguments!!.getInt("id"), sup, back) }
            composable("evaluations/{id}", listOf(id)) { EvaluationsScreen(nav, it.arguments!!.getInt("id"), sup, back) }
            composable("schedule") { ScheduleScreen(nav, sup, back) }
            composable("certificates") { CertificatesScreen(back) }
            composable("chat/{id}/{name}", listOf(id)) { Chat(it.arguments!!.getInt("id"), it.arguments!!.getString("name")!!, back) }
            composable("notifications") { NotificationsScreen(back) }
            composable("announcements") { AnnouncementsScreen(back) }
            composable("profile") { ProfileScreen(nav, sup, back) }
            composable("password") { PasswordScreen(back) }
        }
    }
}

private val WindowInsetsZero = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
