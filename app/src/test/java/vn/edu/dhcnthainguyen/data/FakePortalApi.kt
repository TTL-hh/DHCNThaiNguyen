/**
 * Cài đặt giả PortalApi cho unit test: trả phản hồi JSON/text mẫu, dựng response lỗi và dữ liệu otp/thông báo.
 */
package vn.edu.dhcnthainguyen.data

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

/**
 * PortalApi giả lập: mỗi endpoint là một lambda có thể ghi lại tham số gọi.
 * Mặc định trả lỗi 500 để test nào quên cấu hình sẽ lộ ra ngay.
 */
class FakePortalApi : PortalApi {
    var loginHandler: suspend (grantType: String, username: String, password: String, uri: String, vaitro: String, mgr: Int) -> Response<LoginResponse> =
        { _, _, _, _, _, _ -> error("login chưa được cấu hình") }
    var refreshHandler: suspend (grantType: String, refreshToken: String) -> Response<LoginResponse> =
        { _, _ -> error("refresh chưa được cấu hình") }
    var getNotificationsHandler: suspend (NotificationRequest) -> Response<ApiResponse<NotificationData>> =
        { error("getNotifications chưa được cấu hình") }
    var markReadHandler: suspend (MarkReadRequest) -> Response<ApiResponse<NotificationData>> =
        { error("markRead chưa được cấu hình") }
    var checkOtpHandler: suspend (Map<String, String>) -> Response<JsonElement> =
        { error("checkOtp chưa được cấu hình") }
    var setupOtpHandler: suspend (Map<String, String>) -> Response<ApiResponse<JsonElement>> =
        { error("setupOtp chưa được cấu hình") }
    var validateOtpHandler: suspend (code: String, Map<String, String>) -> Response<ApiResponse<JsonElement>> =
        { _, _ -> error("validateOtp chưa được cấu hình") }

    // --- Nghiệp vụ sinh viên ---
    var timetableSemestersHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getTimetableSemesters chưa được cấu hình") }
    var timetableWeeksHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getTimetableWeeks chưa được cấu hình") }
    var examSemestersHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getExamSemesters chưa được cấu hình") }
    var examScheduleHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getExamSchedule chưa được cấu hình") }
    var tuitionSemestersHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getTuitionSemesters chưa được cấu hình") }
    var tuitionSummaryHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getTuitionSummary chưa được cấu hình") }
    var tuitionDetailHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getTuitionDetail chưa được cấu hình") }
    var tuitionBillsHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getTuitionBills chưa được cấu hình") }
    var banksHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getBanks chưa được cấu hình") }
    var createPaymentHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("createTuitionPayment chưa được cấu hình") }
    var invoiceSemestersHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getInvoiceSemesters chưa được cấu hình") }
    var invoicesHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getInvoices chưa được cấu hình") }
    var viettelInvoiceHandler: suspend (id: String, ghiChu: String) -> Response<ResponseBody> =
        { _, _ -> error("downloadViettelInvoice chưa được cấu hình") }
    var vnptInvoiceHandler: suspend (id: String, ghiChu: String) -> Response<ResponseBody> =
        { _, _ -> error("downloadVnptInvoice chưa được cấu hình") }
    var wintechInvoiceHandler: suspend (id: String, ghiChu: String) -> Response<ResponseBody> =
        { _, _ -> error("downloadWintechInvoice chưa được cấu hình") }
    var dreamsoftInvoiceHandler: suspend (id: String, ghiChu: String) -> Response<ResponseBody> =
        { _, _ -> error("downloadDreamsoftInvoice chưa được cấu hình") }
    var gradeSettingsHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getGradeSettings chưa được cấu hình") }
    var evaluationDoneHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("checkEvaluationDone chưa được cấu hình") }
    var evaluationSemesterHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getEvaluationSemester chưa được cấu hình") }
    var incompleteEvaluationHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getIncompleteEvaluationSubjects chưa được cấu hình") }
    var gradesHandler: suspend (showByRegistration: Int, JsonElement) -> Response<JsonElement> =
        { _, _ -> error("getGrades chưa được cấu hình") }
    var registrationGroupsHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getRegistrationGroups chưa được cấu hình") }
    var registeredCoursesHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getRegisteredCourses chưa được cấu hình") }
    var submitRegistrationHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("submitRegistration chưa được cấu hình") }
    var certificateConditionHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("checkCertificateCondition chưa được cấu hình") }
    var certificateTypesHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getCertificateTypes chưa được cấu hình") }
    var certificateRegistrationsHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getCertificateRegistrations chưa được cấu hình") }
    var saveCertificateHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("saveCertificateRegistration chưa được cấu hình") }
    var deleteCertificateHandler: suspend (idGiayCnSv: String, JsonElement) -> Response<JsonElement> =
        { _, _ -> error("deleteCertificateRegistration chưa được cấu hình") }
    var certificateGuideHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getCertificateGuide chưa được cấu hình") }

    // --- Ký túc xá ---
    var checkKtxRegistrationHandler: suspend (maSv: String, JsonElement) -> Response<JsonElement> =
        { _, _ -> error("checkKtxRegistration chưa được cấu hình") }
    var getKtxCategoriesHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getKtxCategories chưa được cấu hình") }
    var getKtxRoomsHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getKtxRooms chưa được cấu hình") }
    var submitKtxRegistrationHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("submitKtxRegistration chưa được cấu hình") }
    var getKtxRegisteredListHandler: suspend (maSv: String, JsonElement) -> Response<JsonElement> =
        { _, _ -> error("getKtxRegisteredList chưa được cấu hình") }
    var extendKtxHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("extendKtx chưa được cấu hình") }
    var deleteKtxRegistrationHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("deleteKtxRegistration chưa được cấu hình") }

    // --- Điểm danh, rèn luyện sinh viên, tốt nghiệp ---
    var timetableSemesterHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getTimetableSemester chưa được cấu hình") }
    var attendanceStatusesHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getAttendanceStatuses chưa được cấu hình") }
    var attendanceHandler: suspend (semesterId: String, JsonElement) -> Response<JsonElement> =
        { _, _ -> error("getAttendance chưa được cấu hình") }
    var trainingSemestersHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getTrainingSemesters chưa được cấu hình") }
    var trainingEvaluationHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getTrainingEvaluation chưa được cấu hình") }
    var saveTrainingEvaluationHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("saveTrainingEvaluation chưa được cấu hình") }
    var graduationResultHandler: suspend (JsonElement) -> Response<JsonElement> =
        { error("getGraduationResult chưa được cấu hình") }

    val loginCalls = mutableListOf<List<Any?>>()
    val refreshCalls = mutableListOf<String>()
    val notificationRequests = mutableListOf<NotificationRequest>()
    val markReadRequests = mutableListOf<MarkReadRequest>()
    val validateCodes = mutableListOf<String>()
    var setupOtpCalls = 0
    var checkOtpCalls = 0

    val timetableSemesterRequests = mutableListOf<JsonElement>()
    val timetableWeekRequests = mutableListOf<JsonElement>()
    val examSemesterRequests = mutableListOf<JsonElement>()
    val examScheduleRequests = mutableListOf<JsonElement>()
    val tuitionSemesterRequests = mutableListOf<JsonElement>()
    val tuitionSummaryRequests = mutableListOf<JsonElement>()
    val tuitionDetailRequests = mutableListOf<JsonElement>()
    val tuitionBillsRequests = mutableListOf<JsonElement>()
    val banksRequests = mutableListOf<JsonElement>()
    val createPaymentRequests = mutableListOf<JsonElement>()
    val invoiceSemesterRequests = mutableListOf<JsonElement>()
    val invoiceRequests = mutableListOf<JsonElement>()
    val gradeSettingRequests = mutableListOf<JsonElement>()
    val evaluationDoneRequests = mutableListOf<JsonElement>()
    val evaluationSemesterRequests = mutableListOf<JsonElement>()
    val incompleteEvaluationRequests = mutableListOf<JsonElement>()
    val gradesRequests = mutableListOf<Pair<Int, JsonElement>>()
    val registrationGroupRequests = mutableListOf<JsonElement>()
    val registeredCourseRequests = mutableListOf<JsonElement>()
    val submitRegistrationRequests = mutableListOf<JsonElement>()
    val certificateConditionRequests = mutableListOf<JsonElement>()
    val certificateTypeRequests = mutableListOf<JsonElement>()
    val certificateRegistrationRequests = mutableListOf<JsonElement>()
    val saveCertificateRequests = mutableListOf<JsonElement>()
    val deleteCertificateRequests = mutableListOf<Pair<String, JsonElement>>()
    val certificateGuideRequests = mutableListOf<JsonElement>()
    val invoiceDownloadRequests = mutableListOf<String>()
    val timetableSemesterApiRequests = mutableListOf<JsonElement>()
    val attendanceStatusRequests = mutableListOf<JsonElement>()
    val attendanceRequests = mutableListOf<Pair<String, JsonElement>>()
    val trainingSemesterRequests = mutableListOf<JsonElement>()
    val trainingEvaluationRequests = mutableListOf<JsonElement>()
    val saveTrainingEvaluationRequests = mutableListOf<JsonElement>()
    val graduationResultRequests = mutableListOf<JsonElement>()
    val ktxRegisteredListRequests = mutableListOf<Pair<String, JsonElement>>()

    override suspend fun login(
        grantType: String,
        username: String,
        password: String,
        uri: String,
        vaitro: String,
        mgr: Int
    ): Response<LoginResponse> {
        loginCalls += listOf(grantType, username, password, uri, vaitro, mgr)
        return loginHandler(grantType, username, password, uri, vaitro, mgr)
    }

    override suspend fun refresh(grantType: String, refreshToken: String): Response<LoginResponse> {
        refreshCalls += refreshToken
        return refreshHandler(grantType, refreshToken)
    }

    override suspend fun getNotifications(body: NotificationRequest): Response<ApiResponse<NotificationData>> {
        notificationRequests += body
        return getNotificationsHandler(body)
    }

    override suspend fun markRead(body: MarkReadRequest): Response<ApiResponse<NotificationData>> {
        markReadRequests += body
        return markReadHandler(body)
    }

    override suspend fun checkOtp(body: Map<String, String>): Response<JsonElement> {
        checkOtpCalls++
        return checkOtpHandler(body)
    }

    override suspend fun setupOtp(body: Map<String, String>): Response<ApiResponse<JsonElement>> {
        setupOtpCalls++
        return setupOtpHandler(body)
    }

    override suspend fun validateOtp(code: String, body: Map<String, String>): Response<ApiResponse<JsonElement>> {
        validateCodes += code
        return validateOtpHandler(code, body)
    }

    override suspend fun getTimetableSemesters(body: JsonElement): Response<JsonElement> {
        timetableSemesterRequests += body
        return timetableSemestersHandler(body)
    }

    override suspend fun getTimetableWeeks(body: JsonElement): Response<JsonElement> {
        timetableWeekRequests += body
        return timetableWeeksHandler(body)
    }

    override suspend fun getExamSemesters(body: JsonElement): Response<JsonElement> {
        examSemesterRequests += body
        return examSemestersHandler(body)
    }

    override suspend fun getExamSchedule(body: JsonElement): Response<JsonElement> {
        examScheduleRequests += body
        return examScheduleHandler(body)
    }

    override suspend fun getTuitionSemesters(body: JsonElement): Response<JsonElement> {
        tuitionSemesterRequests += body
        return tuitionSemestersHandler(body)
    }

    override suspend fun getTuitionSummary(body: JsonElement): Response<JsonElement> {
        tuitionSummaryRequests += body
        return tuitionSummaryHandler(body)
    }

    override suspend fun getTuitionDetail(body: JsonElement): Response<JsonElement> {
        tuitionDetailRequests += body
        return tuitionDetailHandler(body)
    }

    override suspend fun getTuitionBills(body: JsonElement): Response<JsonElement> {
        tuitionBillsRequests += body
        return tuitionBillsHandler(body)
    }

    override suspend fun getBanks(body: JsonElement): Response<JsonElement> {
        banksRequests += body
        return banksHandler(body)
    }

    override suspend fun createTuitionPayment(body: JsonElement): Response<JsonElement> {
        createPaymentRequests += body
        return createPaymentHandler(body)
    }

    override suspend fun getInvoiceSemesters(body: JsonElement): Response<JsonElement> {
        invoiceSemesterRequests += body
        return invoiceSemestersHandler(body)
    }

    override suspend fun getInvoices(body: JsonElement): Response<JsonElement> {
        invoiceRequests += body
        return invoicesHandler(body)
    }

    override suspend fun downloadViettelInvoice(idPhieuThu: String, ghiChu: String): Response<ResponseBody> {
        invoiceDownloadRequests += "viettel:$idPhieuThu:$ghiChu"
        return viettelInvoiceHandler(idPhieuThu, ghiChu)
    }

    override suspend fun downloadVnptInvoice(idPhieuThu: String, ghiChu: String): Response<ResponseBody> {
        invoiceDownloadRequests += "vnpt:$idPhieuThu:$ghiChu"
        return vnptInvoiceHandler(idPhieuThu, ghiChu)
    }

    override suspend fun downloadWintechInvoice(idPhieuThu: String, ghiChu: String): Response<ResponseBody> {
        invoiceDownloadRequests += "wintech:$idPhieuThu:$ghiChu"
        return wintechInvoiceHandler(idPhieuThu, ghiChu)
    }

    override suspend fun downloadDreamsoftInvoice(idPhieuThu: String, ghiChu: String): Response<ResponseBody> {
        invoiceDownloadRequests += "dreamsoft:$idPhieuThu:$ghiChu"
        return dreamsoftInvoiceHandler(idPhieuThu, ghiChu)
    }

    override suspend fun getGradeSettings(body: JsonElement): Response<JsonElement> {
        gradeSettingRequests += body
        return gradeSettingsHandler(body)
    }

    override suspend fun checkEvaluationDone(body: JsonElement): Response<JsonElement> {
        evaluationDoneRequests += body
        return evaluationDoneHandler(body)
    }

    override suspend fun getEvaluationSemester(body: JsonElement): Response<JsonElement> {
        evaluationSemesterRequests += body
        return evaluationSemesterHandler(body)
    }

    override suspend fun getIncompleteEvaluationSubjects(body: JsonElement): Response<JsonElement> {
        incompleteEvaluationRequests += body
        return incompleteEvaluationHandler(body)
    }

    override suspend fun getGrades(showByRegistration: Int, body: JsonElement): Response<JsonElement> {
        gradesRequests += showByRegistration to body
        return gradesHandler(showByRegistration, body)
    }

    override suspend fun getRegistrationGroups(body: JsonElement): Response<JsonElement> {
        registrationGroupRequests += body
        return registrationGroupsHandler(body)
    }

    override suspend fun getRegisteredCourses(body: JsonElement): Response<JsonElement> {
        registeredCourseRequests += body
        return registeredCoursesHandler(body)
    }

    override suspend fun submitRegistration(body: JsonElement): Response<JsonElement> {
        submitRegistrationRequests += body
        return submitRegistrationHandler(body)
    }

    override suspend fun checkCertificateCondition(body: JsonElement): Response<JsonElement> {
        certificateConditionRequests += body
        return certificateConditionHandler(body)
    }

    override suspend fun getCertificateTypes(body: JsonElement): Response<JsonElement> {
        certificateTypeRequests += body
        return certificateTypesHandler(body)
    }

    override suspend fun getCertificateRegistrations(body: JsonElement): Response<JsonElement> {
        certificateRegistrationRequests += body
        return certificateRegistrationsHandler(body)
    }

    override suspend fun saveCertificateRegistration(body: JsonElement): Response<JsonElement> {
        saveCertificateRequests += body
        return saveCertificateHandler(body)
    }

    override suspend fun deleteCertificateRegistration(
        idGiayCnSv: String,
        body: JsonElement
    ): Response<JsonElement> {
        deleteCertificateRequests += idGiayCnSv to body
        return deleteCertificateHandler(idGiayCnSv, body)
    }

    override suspend fun getCertificateGuide(body: JsonElement): Response<JsonElement> {
        certificateGuideRequests += body
        return certificateGuideHandler(body)
    }

    // --- Ký túc xá ---
    override suspend fun checkKtxRegistration(
        maSv: String,
        body: JsonElement
    ): Response<JsonElement> = checkKtxRegistrationHandler(maSv, body)

    override suspend fun getKtxCategories(body: JsonElement): Response<JsonElement> =
        getKtxCategoriesHandler(body)

    override suspend fun getKtxRooms(body: JsonElement): Response<JsonElement> =
        getKtxRoomsHandler(body)

    override suspend fun submitKtxRegistration(body: JsonElement): Response<JsonElement> =
        submitKtxRegistrationHandler(body)

    override suspend fun getKtxRegisteredList(
        maDtKtx: String,
        body: JsonElement
    ): Response<JsonElement> {
        ktxRegisteredListRequests += maDtKtx to body
        return getKtxRegisteredListHandler(maDtKtx, body)
    }

    override suspend fun extendKtx(body: JsonElement): Response<JsonElement> =
        extendKtxHandler(body)

    override suspend fun deleteKtxRegistration(body: JsonElement): Response<JsonElement> =
        deleteKtxRegistrationHandler(body)

    // --- Điểm danh, rèn luyện sinh viên, tốt nghiệp ---
    override suspend fun getTimetableSemester(body: JsonElement): Response<JsonElement> {
        timetableSemesterApiRequests += body
        return timetableSemesterHandler(body)
    }

    override suspend fun getAttendanceStatuses(body: JsonElement): Response<JsonElement> {
        attendanceStatusRequests += body
        return attendanceStatusesHandler(body)
    }

    override suspend fun getAttendance(
        semesterId: String,
        body: JsonElement
    ): Response<JsonElement> {
        attendanceRequests += semesterId to body
        return attendanceHandler(semesterId, body)
    }

    override suspend fun getTrainingSemesters(body: JsonElement): Response<JsonElement> {
        trainingSemesterRequests += body
        return trainingSemestersHandler(body)
    }

    override suspend fun getTrainingEvaluation(body: JsonElement): Response<JsonElement> {
        trainingEvaluationRequests += body
        return trainingEvaluationHandler(body)
    }

    override suspend fun saveTrainingEvaluation(body: JsonElement): Response<JsonElement> {
        saveTrainingEvaluationRequests += body
        return saveTrainingEvaluationHandler(body)
    }

    override suspend fun getGraduationResult(body: JsonElement): Response<JsonElement> {
        graduationResultRequests += body
        return graduationResultHandler(body)
    }
}

fun jsonBody(json: String): ResponseBody = json.toResponseBody("application/json".toMediaType())

fun textBody(text: String): ResponseBody = text.toResponseBody("text/plain".toMediaType())

fun <T> errorResponse(httpCode: Int, json: String): Response<T> =
    Response.error(httpCode, jsonBody(json))

fun jsonSuccess(json: String): Response<JsonElement> =
    Response.success(JsonParser.parseString(json))

fun textSuccess(text: String): Response<ResponseBody> = Response.success(textBody(text))

fun otpVerified(): Response<ApiResponse<JsonElement>> =
    Response.success(ApiResponse(result = true, code = 200, message = "ok"))

/** w-checkotp thật trả HTTP 200 với body là chuỗi JSON `"otp"`. */
fun checkOtpRawOtp(): Response<JsonElement> =
    Response.success(JsonParser.parseString("\"otp\""))

/** w-checkotp dạng object {result, code, message} khi cần kiểm tra code. */
fun checkOtpObject(
    code: Int? = 200,
    message: String? = null,
    result: Boolean? = code == 200
): Response<JsonElement> {
    val obj = JsonObject()
    if (result != null) obj.addProperty("result", result)
    if (code != null) obj.addProperty("code", code)
    if (message != null) obj.addProperty("message", message)
    return Response.success(obj)
}

fun otpCode(code: Int, message: String? = null, data: JsonElement? = null): Response<ApiResponse<JsonElement>> =
    Response.success(ApiResponse(result = code == 200, code = code, message = message, data = data))

fun sampleItem(id: String, read: Boolean = false, title: String = "Thông báo $id") = NotificationItem(
    id = id,
    title = title,
    content = "<p>Nội dung $id</p>",
    sentAt = "2026-12-14T08:30:00+07:00",
    isRead = read
)

fun notificationSuccess(
    items: List<NotificationItem>,
    total: Int = items.size
): Response<ApiResponse<NotificationData>> = Response.success(
    ApiResponse(
        result = true,
        code = 200,
        message = "ok",
        data = NotificationData(rawItems = items, totalItems = total, notification = items.count { !it.isRead })
    )
)

fun authErrorBody(): Response<ApiResponse<NotificationData>> = Response.success(
    ApiResponse(result = false, code = 401, message = "Token expired", data = null)
)

fun emailData(email: String): JsonElement = JsonPrimitive(email)
