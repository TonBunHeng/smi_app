package com.smartintern.student.data

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.*

/** Every endpoint of the IIS mobile API (smi_system/docs/API.md). Paths are relative to the base URL, which ends in /api/. */
interface IisApi {
    // account
    @POST("login") suspend fun login(@Body b: LoginReq): LoginRes
    @POST("register") suspend fun register(@Body b: RegisterReq): MessageRes
    @POST("logout") suspend fun logout(): MessageRes
    @GET("me") suspend fun me(): MeRes
    @POST("password") suspend fun changePassword(@Body b: PasswordReq): MessageRes
    @GET("profile") suspend fun profile(): Profile
    @PUT("profile") suspend fun updateProfile(@Body b: ProfileUpdate): Profile
    @Multipart @POST("profile/cv") suspend fun uploadCv(@Part file: MultipartBody.Part): MessageRes
    @DELETE("profile/cv") suspend fun deleteCv(): MessageRes

    // student: programs and applications
    @GET("dashboard") suspend fun studentDashboard(): StudentDashboard
    @GET("programs") suspend fun programs(@Query("q") q: String? = null, @Query("type") type: String? = null): ProgramsRes
    @GET("programs/{id}") suspend fun program(@Path("id") id: Int): ProgramDetail
    @POST("programs/{id}/apply") suspend fun apply(@Path("id") id: Int): MessageRes
    @GET("applications") suspend fun applications(): ApplicationsRes
    @POST("applications/{id}/cancel") suspend fun withdraw(@Path("id") id: Int, @Body b: ReasonReq): MessageRes

    // placements and monitoring
    @GET("placements") suspend fun placements(@Query("status") status: String? = null, @Query("q") q: String? = null): PlacementsRes
    @GET("placements/{id}") suspend fun placement(@Path("id") id: Int): Placement
    @GET("supervisor/dashboard") suspend fun supervisorDashboard(): SupervisorDashboard
    @GET("supervisor/progress") suspend fun progress(@Query("attention") attention: Int? = null): PlacementsRes

    // reports
    @GET("reports") suspend fun reports(@Query("type") type: String? = null, @Query("status") status: String? = null,
                                        @Query("placement") placement: Int? = null, @Query("page") page: Int? = null): ReportsRes
    @GET("reports/{id}") suspend fun report(@Path("id") id: Int): Report
    @POST("reports") suspend fun createReport(@Body b: ReportReq): Report
    @PUT("reports/{id}") suspend fun updateReport(@Path("id") id: Int, @Body b: ReportUpdate): Report
    @POST("reports/{id}/resubmit") suspend fun resubmitReport(@Path("id") id: Int, @Body b: NotesReq): Report
    @POST("reports/{id}/comment") suspend fun commentReport(@Path("id") id: Int, @Body b: CommentReq): Feedback
    @POST("reports/{id}/review") suspend fun reviewReport(@Path("id") id: Int, @Body b: ReviewReq): Report

    // attendance
    @GET("attendance") suspend fun attendance(@Query("placement") placement: Int? = null, @Query("page") page: Int? = null): AttendanceRes
    @POST("attendance/{placement}/punch") suspend fun punch(@Path("placement") placement: Int, @Body b: PunchReq): Attendance
    @POST("attendance/scan") suspend fun scan(@Body b: ScanReq): Attendance
    @GET("attendance/{placement}/code") suspend fun attendanceCode(@Path("placement") placement: Int): AttendanceCode
    @PUT("attendance/{id}") suspend fun correctAttendance(@Path("id") id: Int, @Body b: CorrectReq): Attendance

    // schedule
    @GET("schedule") suspend fun schedule(@Query("from") from: String? = null, @Query("to") to: String? = null): ScheduleRes
    @POST("schedule") suspend fun createMeeting(@Body b: MeetingReq): Meeting
    @DELETE("schedule/{id}") suspend fun cancelMeeting(@Path("id") id: Int): MessageRes

    // documents
    @GET("documents") suspend fun documents(@Query("placement") placement: Int? = null, @Query("status") status: String? = null): DocumentsRes
    @Multipart @POST("documents") suspend fun uploadDocument(@Part("registration_id") placement: RequestBody, @Part("kind") kind: RequestBody,
                                                             @Part file: MultipartBody.Part): Document
    @Streaming @GET("documents/{id}/download") suspend fun downloadDocument(@Path("id") id: Int): retrofit2.Response<ResponseBody>
    @POST("documents/{id}/review") suspend fun reviewDocument(@Path("id") id: Int, @Body b: DocumentReviewReq): Document
    @DELETE("documents/{id}") suspend fun deleteDocument(@Path("id") id: Int): MessageRes

    // evaluations and certificates
    @GET("evaluations") suspend fun evaluations(@Query("placement") placement: Int? = null): EvaluationsRes
    @GET("evaluation-criteria") suspend fun criteria(): CriteriaRes
    @POST("evaluations") suspend fun evaluate(@Body b: EvaluationReq): Evaluation
    @GET("certificates") suspend fun certificates(): CertificatesRes

    // communication
    @GET("contacts") suspend fun contacts(): ContactsRes
    @GET("messages/{contact}") suspend fun messages(@Path("contact") contact: Int, @Query("after") after: Int? = null): ChatRes
    @POST("messages") suspend fun sendMessage(@Body b: SendMessageReq): MessageRes
    @GET("notifications") suspend fun notifications(): NotificationsRes
    @POST("notifications/read") suspend fun readAllNotifications(): MessageRes
    @POST("notifications/{id}/read") suspend fun readNotification(@Path("id") id: Int): MessageRes
    @GET("announcements") suspend fun announcements(): AnnouncementsRes
}
