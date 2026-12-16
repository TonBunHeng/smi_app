package com.smartintern.student

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opens every screen of both roles against a real IIS server and fails on any error card.
 * Run: ./gradlew connectedDebugAndroidTest -Piis.baseUrl=http://10.0.2.2:8765/api/ (the app is built for that server)
 */
@RunWith(AndroidJUnit4::class)
class ScreensTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val visited = mutableListOf<String>()

    /** A list entry such as program_14. */
    private fun item(prefix: String) = SemanticsMatcher("tag $prefix<id>") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.matches(Regex("${prefix}_\\d+")) == true
    }

    private fun has(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun text(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
        .joinToString(" ") { n -> n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty() }

    /** Waits for the screen to finish loading and fails if it shows an error. */
    private fun settled(name: String, wait: String? = null) {
        compose.waitForIdle()
        compose.waitUntil(20_000) { !has("loading") && (wait == null || has(wait) || has("error")) }
        if (has("error")) {
            val detail = compose.onAllNodes(hasAnyAncestor(hasTestTag("error")), useUnmergedTree = true).fetchSemanticsNodes()
                .mapNotNull { n -> n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } }.joinToString(" / ")
            throw AssertionError("Screen '$name' shows an error: $detail")
        }
        visited += name
    }

    /** Taps [tag], scrolling any list until it is composed and visible. */
    private fun tap(tag: String) {
        compose.waitForIdle()
        if (!has(tag)) {
            val lists = compose.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().size
            for (i in 0 until lists) runCatching { compose.onAllNodes(hasScrollToNodeAction())[i].performScrollToNode(hasTestTag(tag)) }
        }
        compose.waitUntil(10_000) { has(tag) }
        runCatching { compose.onNodeWithTag(tag, useUnmergedTree = true).performScrollTo() }
        compose.onNodeWithTag(tag, useUnmergedTree = true).performClick()
    }
    private fun tapNoScroll(tag: String) { compose.waitUntil(10_000) { has(tag) }; compose.onNodeWithTag(tag, useUnmergedTree = true).performClick() }
    private fun back() = tapNoScroll("back")
    private fun more(tag: String, name: String, wait: String? = null) { tapNoScroll("tab_more"); settled("More"); tap(tag); settled(name, wait); back() }

    private fun signOutIfNeeded() {
        compose.waitUntil(15_000) { has("login") || has("tab_more") }
        if (has("tab_more")) { tapNoScroll("tab_more"); tap("m_logout"); tapNoScroll("confirm"); compose.waitUntil(15_000) { has("login") } }
    }

    private fun signIn(login: String) {
        signOutIfNeeded()
        compose.onNodeWithTag("login").performTextReplacement(login)
        compose.onNodeWithTag("password").performTextReplacement("password")
        tapNoScroll("sign_in")
        compose.waitUntil(20_000) { has("tab_more") || has("login_error") }
        if (has("login_error")) throw AssertionError("Sign-in failed: " + text("login_error"))
    }

    @Test
    fun studentScreens() {
        signIn("intern@example.com")
        settled("Student home", "s_home")
        tap("current_placement"); settled("Placement", "placement")
        if (has("message_other")) { tap("message_other"); settled("Chat with supervisor", "chat"); back() }
        tap("p_attendance"); settled("Attendance (placement)", "attendance"); back()
        tap("p_documents"); settled("Documents (placement)", "documents"); back()
        tap("p_evaluations"); settled("Evaluations (placement)", "evaluations"); back()
        back()

        tapNoScroll("tab_s_internship"); settled("Internship hub", "s_internship")
        tap("hub_programs"); settled("Programs", "programs")
        compose.onAllNodes(item("program") and hasClickAction()).onFirst().performClick(); settled("Program detail"); back()
        back()
        tap("hub_applications"); settled("Applications", "applications"); back()

        tapNoScroll("tab_s_reports"); settled("Weekly reports", "reports")
        tapNoScroll("tab_final"); settled("Final reports", "reports")
        tapNoScroll("tab_weekly"); settled("Weekly reports again", "reports")
        if (compose.onAllNodes(item("report") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) {
            compose.onAllNodes(item("report") and hasClickAction()).onFirst().performClick(); settled("Report detail", "report"); back()
        }
        tapNoScroll("new_report"); settled("Report editor")
        if (has("report_text")) {
            compose.onNodeWithTag("report_text").performTextReplacement("UI test draft ${System.currentTimeMillis()}")
            tapNoScroll("save_draft")
            compose.waitUntil(15_000) { has("reports") }
            settled("Draft saved → list", "reports")
        } else back()

        tapNoScroll("tab_messages"); settled("Contacts", "contacts")
        compose.onAllNodes(item("contact")).onFirst().performClick(); settled("Chat", "chat")
        val body = "UI test ${System.currentTimeMillis()}"
        compose.onNodeWithTag("chat_input").performTextReplacement(body)
        tapNoScroll("chat_send")
        compose.waitUntil(15_000) { compose.onAllNodesWithText(body, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        back()

        more("m_notifications", "Notifications", "notifications")
        more("m_announcements", "Announcements", "announcements")
        more("m_programs", "Programs (menu)", "programs")
        more("m_applications", "Applications (menu)", "applications")
        more("m_attendance", "Attendance (all)", "attendance")
        more("m_schedule", "Schedule", "schedule")
        more("m_documents", "Documents (all)", "documents")
        more("m_evaluations", "Evaluations (all)", "evaluations")
        more("m_certificates", "Certificates", "certificates")
        more("m_password", "Password")
        tapNoScroll("tab_more"); tap("m_notifications"); settled("Notifications"); back()
        tapNoScroll("tab_more"); compose.onNodeWithTag("more").onChildAt(0).performClick(); settled("Profile", "profile"); back()
        signOutIfNeeded()
        println("Student screens OK: $visited")
    }

    @Test
    fun supervisorScreens() {
        signIn("supervisor@example.com")
        settled("Supervisor home", "v_home")
        tapNoScroll("tab_v_students"); settled("Students", "students")
        tapNoScroll("filter_completed"); settled("Students completed", "students")
        tapNoScroll("filter_active"); settled("Students active", "students")
        compose.onAllNodes(item("student") and hasClickAction()).onFirst().performClick(); settled("Student detail", "placement")
        tap("p_attendance"); settled("Attendance review", "attendance")
        if (has("show_qr")) { tapNoScroll("show_qr"); settled("Attendance QR", "qr_image"); back() }
        back()
        tap("p_reports"); settled("Student's reports", "reviews"); back()
        tap("p_documents"); settled("Student's documents", "documents"); back()
        tap("p_evaluations"); settled("Student's evaluations", "evaluations"); back()
        if (has("p_evaluate")) { tap("p_evaluate"); settled("Evaluate form", "submit_evaluation"); back() }
        back()

        tapNoScroll("tab_v_reviews"); settled("Review queue", "reviews")
        tapNoScroll("rfilter_all"); settled("All reports", "reviews")
        if (compose.onAllNodes(item("review") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) {
            compose.onAllNodes(item("review") and hasClickAction()).onFirst().performClick(); settled("Report review detail", "report"); back()
        }
        tapNoScroll("tab_messages"); settled("Contacts", "contacts")
        compose.onAllNodes(item("contact")).onFirst().performClick(); settled("Chat", "chat"); back()

        more("m_monitoring", "Monitoring", "monitoring")
        more("m_summary", "Summary report", "summary")
        more("m_attendance", "Attendance (all)", "attendance")
        tapNoScroll("tab_more"); tap("m_schedule"); settled("Schedule", "schedule"); tapNoScroll("add_meeting"); settled("New meeting"); back(); back()
        more("m_documents", "Documents (all)", "documents")
        more("m_evaluations", "Evaluations (all)", "evaluations")
        more("m_certificates", "Certificates", "certificates")
        more("m_notifications", "Notifications", "notifications")
        more("m_announcements", "Announcements", "announcements")
        tapNoScroll("tab_more"); compose.onNodeWithTag("more").onChildAt(0).performClick(); settled("Profile", "profile"); back()
        signOutIfNeeded()
        println("Supervisor screens OK: $visited")
    }
}
