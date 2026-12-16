package com.smartintern.student.data;

import com.smartintern.student.data.Models.*;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.*;

/** Every endpoint of the IIS mobile API (smi_system/docs/API.md). Paths are relative to the base URL, which ends in /api/. */
public interface IisApi {
    // account
    @POST("login") Call<LoginRes> login(@Body LoginReq b);
    @POST("register") Call<MessageRes> register(@Body RegisterReq b);
    @POST("logout") Call<MessageRes> logout();
    @GET("me") Call<MeRes> me();
    @POST("password") Call<MessageRes> changePassword(@Body PasswordReq b);
    @GET("profile") Call<Profile> profile();
    @PUT("profile") Call<Profile> updateProfile(@Body ProfileUpdate b);
    @Multipart @POST("profile/cv") Call<MessageRes> uploadCv(@Part MultipartBody.Part file);
    @DELETE("profile/cv") Call<MessageRes> deleteCv();

    // student: programs and applications
    @GET("dashboard") Call<StudentDashboard> studentDashboard();
    @GET("programs") Call<ProgramsRes> programs(@Query("q") String q, @Query("type") String type);
    @GET("programs/{id}") Call<ProgramDetail> program(@Path("id") int id);
    @POST("programs/{id}/apply") Call<MessageRes> apply(@Path("id") int id);
    @GET("applications") Call<ApplicationsRes> applications();
    @POST("applications/{id}/cancel") Call<MessageRes> withdraw(@Path("id") int id, @Body ReasonReq b);

    // placements and monitoring
    @GET("placements") Call<PlacementsRes> placements(@Query("status") String status, @Query("q") String q);
    @GET("placements/{id}") Call<Placement> placement(@Path("id") int id);
    @GET("supervisor/dashboard") Call<SupervisorDashboard> supervisorDashboard();
    @GET("supervisor/progress") Call<PlacementsRes> progress(@Query("attention") Integer attention);

    // reports
    @GET("reports") Call<ReportsRes> reports(@Query("type") String type, @Query("status") String status,
                                             @Query("placement") Integer placement, @Query("page") Integer page);
    @GET("reports/{id}") Call<Report> report(@Path("id") int id);
    @POST("reports") Call<Report> createReport(@Body ReportReq b);
    @PUT("reports/{id}") Call<Report> updateReport(@Path("id") int id, @Body ReportUpdate b);
    @POST("reports/{id}/resubmit") Call<Report> resubmitReport(@Path("id") int id, @Body NotesReq b);
    @POST("reports/{id}/comment") Call<Feedback> commentReport(@Path("id") int id, @Body CommentReq b);
    @POST("reports/{id}/review") Call<Report> reviewReport(@Path("id") int id, @Body ReviewReq b);

    // attendance
    @GET("attendance") Call<AttendanceRes> attendance(@Query("placement") Integer placement, @Query("page") Integer page);
    @POST("attendance/{placement}/punch") Call<Attendance> punch(@Path("placement") int placement, @Body PunchReq b);
    @POST("attendance/scan") Call<Attendance> scan(@Body ScanReq b);
    @GET("attendance/{placement}/code") Call<AttendanceCode> attendanceCode(@Path("placement") int placement);
    @PUT("attendance/{id}") Call<Attendance> correctAttendance(@Path("id") int id, @Body CorrectReq b);

    // schedule
    @GET("schedule") Call<ScheduleRes> schedule(@Query("from") String from, @Query("to") String to);
    @POST("schedule") Call<Meeting> createMeeting(@Body MeetingReq b);
    @DELETE("schedule/{id}") Call<MessageRes> cancelMeeting(@Path("id") int id);

    // documents
    @GET("documents") Call<DocumentsRes> documents(@Query("placement") Integer placement, @Query("status") String status);
    @Multipart @POST("documents") Call<Document> uploadDocument(@Part("registration_id") RequestBody placement, @Part("kind") RequestBody kind,
                                                               @Part MultipartBody.Part file);
    @Streaming @GET("documents/{id}/download") Call<ResponseBody> downloadDocument(@Path("id") int id);
    @POST("documents/{id}/review") Call<Document> reviewDocument(@Path("id") int id, @Body DocumentReviewReq b);
    @DELETE("documents/{id}") Call<MessageRes> deleteDocument(@Path("id") int id);

    // evaluations and certificates
    @GET("evaluations") Call<EvaluationsRes> evaluations(@Query("placement") Integer placement);
    @GET("evaluation-criteria") Call<CriteriaRes> criteria();
    @POST("evaluations") Call<Evaluation> evaluate(@Body EvaluationReq b);
    @GET("certificates") Call<CertificatesRes> certificates();

    // communication
    @GET("contacts") Call<ContactsRes> contacts();
    @GET("messages/{contact}") Call<ChatRes> messages(@Path("contact") int contact, @Query("after") Integer after);
    @POST("messages") Call<MessageRes> sendMessage(@Body SendMessageReq b);
    @GET("notifications") Call<NotificationsRes> notifications();
    @POST("notifications/read") Call<MessageRes> readAllNotifications();
    @POST("notifications/{id}/read") Call<MessageRes> readNotification(@Path("id") int id);
    @GET("announcements") Call<AnnouncementsRes> announcements();
}
