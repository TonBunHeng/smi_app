package com.smartintern.student.data

/*
 * Shapes of the IIS mobile API (smi_system/docs/API.md). Every field has a default so Gson builds objects through the
 * no-argument constructor: a field the server leaves out becomes its default instead of a hidden null.
 */

// ---------- account ----------
data class LoginReq(val login: String = "", val password: String = "", val device_name: String = "android")
data class RegisterReq(val name: String = "", val email: String = "", val student_id: String? = null, val password: String = "", val password_confirmation: String = "")
data class UserDto(val id: Int = 0, val name: String = "", val email: String = "", val student_id: String? = null, val role: String = "", val avatar_url: String? = null) {
    val isSupervisor get() = role == "supervisor"
}
data class LoginRes(val token: String = "", val user: UserDto = UserDto())
data class MeRes(val user: UserDto = UserDto())
data class MessageRes(val message: String? = null, val id: Int? = null)
data class PasswordReq(val current_password: String, val password: String, val password_confirmation: String)
data class ProfileUpdate(val phone: String?, val location: String? = null, val birth_date: String? = null)
data class Cv(val name: String = "", val size: String = "", val uploaded: String = "")
data class Profile(
    val id: Int = 0, val name: String = "", val email: String = "", val role: String = "", val student_id: String? = null,
    val phone: String? = null, val location: String? = null, val birth_date: String? = null, val avatar_url: String? = null,
    val department: String? = null, val major: String? = null, val cohort: String? = null, val email_verified: Boolean = false,
    val initials: String = "", val birth_date_label: String? = null, val cv: Cv? = null,
)

// ---------- shared pieces ----------
data class Meta(val page: Int = 1, val per_page: Int = 0, val total: Int = 0, val last_page: Int = 1)
data class Person(
    val id: Int = 0, val name: String = "", val role: String? = null, val avatar_url: String? = null, val student_id: String? = null,
    val email: String? = null, val phone: String? = null, val major: String? = null, val cohort: String? = null,
)
data class Company(
    val id: Int? = null, val name: String? = null, val industry: String? = null, val address: String? = null, val phone: String? = null,
    val email: String? = null, val contact_name: String? = null, val logo_url: String? = null, val description: String? = null,
)

// ---------- programs and applications (student) ----------
data class LegacyMeeting(val id: Int = 0, val kind: String? = null, val title: String = "", val topic: String? = null, val day: String = "",
                         val month: String = "", val year: String = "", val start_time: String = "", val time: String = "")
data class StudentStats(val applications: Int = 0, val approved: Int = 0, val rejected: Int = 0, val activities: Int = 0)
data class StudentDashboard(val name: String = "", val stats: StudentStats = StudentStats(), val next_meeting: LegacyMeeting? = null)
data class ProgramItem(val id: Int = 0, val title: String = "", val company: String = "", val type_label: String = "", val location: String = "", val has_applied: Boolean = false)
data class ProgramsRes(val items: List<ProgramItem> = emptyList())
data class MyApplication(val id: Int = 0, val status: String = "")
data class ProgramDetail(
    val id: Int = 0, val title: String = "", val description: String? = null, val department: String? = null, val employment_type: String? = null,
    val start_date: String? = null, val end_date: String? = null, val slots: Int = 0, val slots_left: Int = 0, val accepting: Boolean = false,
    val company: Company = Company(), val my_application: MyApplication? = null,
)
data class Counts(val all: Int = 0, val pending: Int = 0, val approved: Int = 0, val rejected: Int = 0, val completed: Int = 0)
data class ApplicationItem(
    val id: Int = 0, val title: String = "", val company: String = "", val status: String = "", val applied_label: String = "",
    val lifecycle_status: String? = null, val can_withdraw: Boolean = false, val program_id: Int? = null,
)
data class ApplicationsRes(val counts: Counts = Counts(), val items: List<ApplicationItem> = emptyList())
data class ReasonReq(val reason: String? = null)

// ---------- placements and monitoring ----------
data class ProgramRef(val id: Int? = null, val title: String? = null, val start_date: String? = null, val end_date: String? = null,
                      val employment_type: String? = null, val description: String? = null, val department: String? = null)
data class Progress(
    val elapsed_percent: Int = 0, val days_left: Int = 0, val days_attended: Int = 0, val hours: Double = 0.0, val last_attended: String? = null,
    val weekly_due: Int = 0, val weekly_sent: Int = 0, val weekly_approved: Int = 0, val final_status: String? = null,
    val issues: List<String> = emptyList(), val attention: Boolean = false,
)
data class EvaluationRef(val id: Int = 0, val grade: Double = 0.0)
data class CertificateRef(val id: Int = 0, val serial: String = "", val valid: Boolean = true)
data class Placement(
    val id: Int = 0, val status: String = "", val status_label: String = "", val active: Boolean = false,
    val program: ProgramRef = ProgramRef(), val company: Company = Company(), val student: Person? = null, val supervisor: Person? = null,
    val applied_on: String? = null, val started_at: String? = null, val completed_at: String? = null, val cohort: String? = null,
    val progress: Progress? = null, val checked_in_now: Boolean = false, val evaluation: EvaluationRef? = null,
    val certificate: CertificateRef? = null, val cancelled_reason: String? = null, val evaluated: Boolean = false,
)
data class PlacementsRes(val items: List<Placement> = emptyList())
data class SupervisorStats(val students: Int = 0, val present_today: Int = 0, val reports_to_review: Int = 0, val documents_to_review: Int = 0,
                           val needing_attention: Int = 0, val evaluations_due: Int = 0)
data class SupervisorDashboard(val name: String = "", val stats: SupervisorStats = SupervisorStats(), val attention: List<Placement> = emptyList(),
                               val upcoming: List<Meeting> = emptyList(), val announcements: List<Announcement> = emptyList())

// ---------- reports ----------
data class Feedback(val id: Int = 0, val decision: String = "", val comment: String? = null, val author: Person? = null, val created_at: String? = null)
data class Report(
    val id: Int = 0, val registration_id: Int? = null, val type: String = "weekly", val week_number: Int? = null, val title: String = "",
    val notes: String? = null, val status: String = "", val status_label: String? = null, val feedback: String? = null,
    val period_start: String? = null, val period_end: String? = null, val submitted_at: String? = null, val student: Person? = null,
    // Students: status is draft|submitted and review_status holds draft|pending|approved|rejected.
    val review_status: String? = null, val period_label: String? = null,
    val program: String? = null, val company: String? = null, val can_review: Boolean = false, val can_resubmit: Boolean = false,
    val thread: List<Feedback> = emptyList(),
) {
    /** The review state for either role: draft, pending, approved or rejected. */
    val reviewState get() = review_status ?: status
}
data class ReportsRes(val items: List<Report> = emptyList(), val meta: Meta? = null)
data class ReportReq(val type: String, val notes: String?, val submit: Boolean, val registration_id: Int? = null)
data class ReportUpdate(val notes: String?, val submit: Boolean)
data class ReviewReq(val status: String, val feedback: String?)
data class CommentReq(val comment: String)
data class NotesReq(val notes: String)

// ---------- attendance ----------
data class Attendance(val id: Int = 0, val registration_id: Int = 0, val work_date: String = "", val checked_in: String? = null, val checked_out: String? = null,
                      val hours: Double = 0.0, val method: String? = null, val corrected: Boolean = false, val note: String? = null)
data class Totals(val days: Int = 0, val hours: Double = 0.0, val open: Int = 0)
data class AttendanceRes(val items: List<Attendance> = emptyList(), val meta: Meta? = null, val totals: Totals = Totals())
data class PunchReq(val action: String)
data class ScanReq(val url: String)
data class AttendanceCode(val action: String = "in", val url: String = "", val expires_at: String = "")
data class CorrectReq(val check_in: String, val check_out: String?, val note: String)

// ---------- schedule ----------
data class Meeting(val id: Int = 0, val registration_id: Int? = null, val kind: String = "meeting", val title: String = "", val topic: String? = null,
                   val starts_at: String = "", val ends_at: String? = null, val student: Person? = null)
data class ProgramEnd(val registration_id: Int = 0, val program: String = "", val date: String = "")
data class ScheduleRes(val from: String = "", val to: String = "", val items: List<Meeting> = emptyList(), val program_ends: List<ProgramEnd> = emptyList())
data class MeetingReq(val registration_id: Int, val kind: String, val title: String, val topic: String?, val starts_at: String, val ends_at: String?)

// ---------- documents ----------
data class Document(val id: Int = 0, val registration_id: Int = 0, val kind: String = "", val kind_label: String = "", val name: String = "",
                    val status: String = "", val status_label: String = "", val review_note: String? = null, val uploaded_by: Person? = null,
                    val uploaded_at: String? = null, val reviewed_at: String? = null)
data class DocumentKind(val key: String = "", val label: String = "")
data class DocumentsRes(val items: List<Document> = emptyList(), val meta: Meta? = null, val kinds: List<DocumentKind> = emptyList())
data class DocumentReviewReq(val status: String, val reason: String?)

// ---------- evaluations and certificates ----------
data class Score(val criterion_id: Int = 0, val name: String? = null, val score: Double = 0.0, val max_score: Double = 0.0, val weight: Int = 1)
data class Evaluation(val id: Int = 0, val registration_id: Int = 0, val grade: Double = 0.0, val band: String? = null, val passed: Boolean = false,
                      val notes: String? = null, val evaluated_on: String? = null, val supervisor: Person? = null, val scores: List<Score> = emptyList(),
                      val student: Person? = null, val program: String? = null)
data class EvaluationsRes(val pass_mark: Double = 50.0, val items: List<Evaluation> = emptyList())
data class Criterion(val id: Int = 0, val name: String = "", val description: String? = null, val max_score: Double = 5.0, val weight: Int = 1)
data class CriteriaRes(val items: List<Criterion> = emptyList())
data class EvaluationReq(val registration_id: Int, val notes: String, val scores: Map<String, Double>)
data class Certificate(val id: Int = 0, val registration_id: Int = 0, val serial: String = "", val valid: Boolean = true, val issued_at: String? = null,
                       val revoked_at: String? = null, val revoked_reason: String? = null, val details: Map<String, Any?>? = null, val verify_url: String = "")
data class CertificatesRes(val items: List<Certificate> = emptyList())

// ---------- communication ----------
data class Contact(val id: Int = 0, val name: String = "", val role: String = "", val unread: Int = 0)
data class ContactsRes(val items: List<Contact> = emptyList())
data class ChatMessage(val id: Int = 0, val mine: Boolean = false, val body: String = "", val time: String = "")
data class ChatRes(val items: List<ChatMessage> = emptyList())
data class SendMessageReq(val body: String, val to_user_id: Int?)
data class AppNotification(val id: Int = 0, val type: String = "", val title: String = "", val body: String? = null, val ago: String = "",
                           val read: Boolean = false, val created_at: String? = null)
data class NotificationsRes(val unread: Int = 0, val items: List<AppNotification> = emptyList())
data class Announcement(val id: Int = 0, val title: String = "", val body: String = "", val audience: String? = null, val published_at: String? = null, val author: String? = null)
data class AnnouncementsRes(val items: List<Announcement> = emptyList(), val meta: Meta? = null)
