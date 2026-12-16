package com.smartintern.student.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shapes of the IIS mobile API (smi_system/docs/API.md). Gson builds each object through its no-argument constructor, so a
 * field the server leaves out keeps the default written here instead of becoming a hidden null.
 */
public final class Models {
    private Models() {}

    // ---------- account ----------
    public static class LoginReq {
        public String login, password, device_name = "android";
        public LoginReq(String login, String password) { this.login = login; this.password = password; }
    }
    public static class RegisterReq {
        public String name, email, student_id, password, password_confirmation;
        public RegisterReq(String name, String email, String studentId, String password, String confirmation) {
            this.name = name; this.email = email; this.student_id = studentId; this.password = password; this.password_confirmation = confirmation;
        }
    }
    public static class UserDto {
        public int id;
        public String name = "", email = "", student_id, role = "", avatar_url;
        public boolean isSupervisor() { return "supervisor".equals(role); }
    }
    public static class LoginRes { public String token = ""; public UserDto user = new UserDto(); }
    public static class MeRes { public UserDto user = new UserDto(); }
    public static class MessageRes { public String message; public Integer id; }
    public static class PasswordReq {
        public String current_password, password, password_confirmation;
        public PasswordReq(String current, String next, String confirmation) { current_password = current; password = next; password_confirmation = confirmation; }
    }
    public static class ProfileUpdate {
        public String phone, location, birth_date;
        public ProfileUpdate(String phone, String location, String birthDate) { this.phone = phone; this.location = location; this.birth_date = birthDate; }
    }
    public static class Cv { public String name = "", size = "", uploaded = ""; }
    public static class Profile {
        public int id;
        public String name = "", email = "", role = "", student_id, phone, location, birth_date, avatar_url, department, major, cohort;
        public boolean email_verified;
        public String initials = "", birth_date_label;
        public Cv cv;
    }

    // ---------- shared pieces ----------
    public static class Meta { public int page = 1, per_page, total, last_page = 1; }
    public static class Person {
        public int id;
        public String name = "", role, avatar_url, student_id, email, phone, major, cohort;
    }
    public static class Company {
        public Integer id;
        public String name, industry, address, phone, email, contact_name, logo_url, description;
    }

    // ---------- programs and applications (student) ----------
    public static class LegacyMeeting {
        public int id;
        public String kind, title = "", topic, day = "", month = "", year = "", start_time = "", time = "";
    }
    public static class StudentStats { public int applications, approved, rejected, activities; }
    public static class StudentDashboard { public String name = ""; public StudentStats stats = new StudentStats(); public LegacyMeeting next_meeting; }
    public static class ProgramItem {
        public int id;
        public String title = "", company = "", type_label = "", location = "";
        public boolean has_applied;
    }
    public static class ProgramsRes { public List<ProgramItem> items = new ArrayList<>(); }
    public static class MyApplication { public int id; public String status = ""; }
    public static class ProgramDetail {
        public int id;
        public String title = "", description, department, employment_type, start_date, end_date;
        public int slots, slots_left;
        public boolean accepting;
        public Company company = new Company();
        public MyApplication my_application;
    }
    public static class Counts { public int all, pending, approved, rejected, completed; }
    public static class ApplicationItem {
        public int id;
        public String title = "", company = "", status = "", applied_label = "", lifecycle_status;
        public boolean can_withdraw;
        public Integer program_id;
    }
    public static class ApplicationsRes { public Counts counts = new Counts(); public List<ApplicationItem> items = new ArrayList<>(); }
    public static class ReasonReq { public String reason; public ReasonReq(String reason) { this.reason = reason; } }

    // ---------- placements and monitoring ----------
    public static class ProgramRef { public Integer id; public String title, start_date, end_date, employment_type, description, department; }
    public static class Progress {
        public int elapsed_percent, days_left, days_attended;
        public double hours;
        public String last_attended;
        public int weekly_due, weekly_sent, weekly_approved;
        public String final_status;
        public List<String> issues = new ArrayList<>();
        public boolean attention;
    }
    public static class EvaluationRef { public int id; public double grade; }
    public static class CertificateRef { public int id; public String serial = ""; public boolean valid = true; }
    public static class Placement {
        public int id;
        public String status = "", status_label = "";
        public boolean active;
        public ProgramRef program = new ProgramRef();
        public Company company = new Company();
        public Person student, supervisor;
        public String applied_on, started_at, completed_at, cohort;
        public Progress progress;
        public boolean checked_in_now;
        public EvaluationRef evaluation;
        public CertificateRef certificate;
        public String cancelled_reason;
        public boolean evaluated;
    }
    public static class PlacementsRes { public List<Placement> items = new ArrayList<>(); }
    public static class SupervisorStats { public int students, present_today, reports_to_review, documents_to_review, needing_attention, evaluations_due; }
    public static class SupervisorDashboard {
        public String name = "";
        public SupervisorStats stats = new SupervisorStats();
        public List<Placement> attention = new ArrayList<>();
        public List<Meeting> upcoming = new ArrayList<>();
        public List<Announcement> announcements = new ArrayList<>();
    }

    // ---------- reports ----------
    public static class Feedback { public int id; public String decision = "", comment; public Person author; public String created_at; }
    public static class Report {
        public int id;
        public Integer registration_id;
        public String type = "weekly";
        public Integer week_number;
        public String title = "", notes, status = "", status_label, feedback, period_start, period_end, submitted_at;
        public Person student;
        /** Students: status is draft|submitted and review_status holds draft|pending|approved|rejected. */
        public String review_status, period_label, program, company;
        public boolean can_review, can_resubmit;
        public List<Feedback> thread = new ArrayList<>();
        /** The review state for either role: draft, pending, approved or rejected. */
        public String reviewState() { return review_status != null ? review_status : status; }
    }
    public static class ReportsRes { public List<Report> items = new ArrayList<>(); public Meta meta; }
    public static class ReportReq {
        public String type, notes; public boolean submit; public Integer registration_id;
        public ReportReq(String type, String notes, boolean submit, Integer registrationId) { this.type = type; this.notes = notes; this.submit = submit; this.registration_id = registrationId; }
    }
    public static class ReportUpdate { public String notes; public boolean submit; public ReportUpdate(String notes, boolean submit) { this.notes = notes; this.submit = submit; } }
    public static class ReviewReq { public String status, feedback; public ReviewReq(String status, String feedback) { this.status = status; this.feedback = feedback; } }
    public static class CommentReq { public String comment; public CommentReq(String comment) { this.comment = comment; } }
    public static class NotesReq { public String notes; public NotesReq(String notes) { this.notes = notes; } }

    // ---------- attendance ----------
    public static class Attendance {
        public int id, registration_id;
        public String work_date = "", checked_in, checked_out;
        public double hours;
        public String method;
        public boolean corrected;
        public String note;
    }
    public static class Totals { public int days; public double hours; public int open; }
    public static class AttendanceRes { public List<Attendance> items = new ArrayList<>(); public Meta meta; public Totals totals = new Totals(); }
    public static class PunchReq { public String action; public PunchReq(String action) { this.action = action; } }
    public static class ScanReq { public String url; public ScanReq(String url) { this.url = url; } }
    public static class AttendanceCode { public String action = "in", url = "", expires_at = ""; }
    public static class CorrectReq {
        public String check_in, check_out, note;
        public CorrectReq(String checkIn, String checkOut, String note) { check_in = checkIn; check_out = checkOut; this.note = note; }
    }

    // ---------- schedule ----------
    public static class Meeting {
        public int id;
        public Integer registration_id;
        public String kind = "meeting", title = "", topic, starts_at = "", ends_at;
        public Person student;
    }
    public static class ProgramEnd { public int registration_id; public String program = "", date = ""; }
    public static class ScheduleRes {
        public String from = "", to = "";
        public List<Meeting> items = new ArrayList<>();
        public List<ProgramEnd> program_ends = new ArrayList<>();
    }
    public static class MeetingReq {
        public int registration_id; public String kind, title, topic, starts_at, ends_at;
        public MeetingReq(int registrationId, String kind, String title, String topic, String startsAt, String endsAt) {
            registration_id = registrationId; this.kind = kind; this.title = title; this.topic = topic; starts_at = startsAt; ends_at = endsAt;
        }
    }

    // ---------- documents ----------
    public static class Document {
        public int id, registration_id;
        public String kind = "", kind_label = "", name = "", status = "", status_label = "", review_note;
        public Person uploaded_by;
        public String uploaded_at, reviewed_at;
    }
    public static class DocumentKind { public String key = "", label = ""; }
    public static class DocumentsRes { public List<Document> items = new ArrayList<>(); public Meta meta; public List<DocumentKind> kinds = new ArrayList<>(); }
    public static class DocumentReviewReq { public String status, reason; public DocumentReviewReq(String status, String reason) { this.status = status; this.reason = reason; } }

    // ---------- evaluations and certificates ----------
    public static class Score { public int criterion_id; public String name; public double score, max_score; public int weight = 1; }
    public static class Evaluation {
        public int id, registration_id;
        public double grade;
        public String band;
        public boolean passed;
        public String notes, evaluated_on;
        public Person supervisor;
        public List<Score> scores = new ArrayList<>();
        public Person student;
        public String program;
    }
    public static class EvaluationsRes { public double pass_mark = 50.0; public List<Evaluation> items = new ArrayList<>(); }
    public static class Criterion { public int id; public String name = "", description; public double max_score = 5.0; public int weight = 1; }
    public static class CriteriaRes { public List<Criterion> items = new ArrayList<>(); }
    public static class EvaluationReq {
        public int registration_id; public String notes; public Map<String, Double> scores;
        public EvaluationReq(int registrationId, String notes, Map<String, Double> scores) { registration_id = registrationId; this.notes = notes; this.scores = scores; }
    }
    public static class Certificate {
        public int id, registration_id;
        public String serial = "";
        public boolean valid = true;
        public String issued_at, revoked_at, revoked_reason;
        public Map<String, Object> details;
        public String verify_url = "";
    }
    public static class CertificatesRes { public List<Certificate> items = new ArrayList<>(); }

    // ---------- communication ----------
    public static class Contact { public int id; public String name = "", role = ""; public int unread; }
    public static class ContactsRes { public List<Contact> items = new ArrayList<>(); }
    public static class ChatMessage { public int id; public boolean mine; public String body = "", time = ""; }
    public static class ChatRes { public List<ChatMessage> items = new ArrayList<>(); }
    public static class SendMessageReq { public String body; public Integer to_user_id; public SendMessageReq(String body, Integer to) { this.body = body; this.to_user_id = to; } }
    public static class AppNotification {
        public int id;
        public String type = "", title = "", body, ago = "";
        public boolean read;
        public String created_at;
    }
    public static class NotificationsRes { public int unread; public List<AppNotification> items = new ArrayList<>(); }
    public static class Announcement { public int id; public String title = "", body = "", audience, published_at, author; }
    public static class AnnouncementsRes { public List<Announcement> items = new ArrayList<>(); public Meta meta; }
}
