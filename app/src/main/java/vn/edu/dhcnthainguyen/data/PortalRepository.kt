/**
 * Nghiệp vụ chính gọi portal: đăng nhập/OTP, tự refresh token khi gặp 401, thông báo + cache, và các tính năng TKB, lịch thi, học phí, hóa đơn, điểm, ĐKMH, GCN.
 */
package vn.edu.dhcnthainguyen.data

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.Response
import vn.edu.dhcnthainguyen.BuildConfig
import java.io.IOException
import java.net.URLEncoder
import java.time.LocalDate

/** Lỗi nghiệp vụ / kết nối có message hiển thị được cho người dùng. */
class PortalException(message: String) : Exception(message)

class SessionExpiredException(
    message: String = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
) : Exception(message)

class OtpRequiredException(
    message: String = "Phiên đăng nhập cần xác thực OTP. Vui lòng đăng nhập lại."
) : Exception(message)

sealed interface OtpCheckResult {
    /** Không cần OTP hoặc OTP đã được xác thực. */
    data object Verified : OtpCheckResult

    /** Cần nhập mã OTP đã gửi tới email. */
    data class Challenge(val email: String?) : OtpCheckResult
}

class PortalRepository(
    private val api: PortalApi,
    private val session: SessionStore,
    private val gson: Gson = Gson()
) {
    private val refreshMutex = Mutex()

    // ---------------------------------------------------------------------
    // Đăng nhập / OTP
    // ---------------------------------------------------------------------

    suspend fun login(username: String, password: String): LoginResponse {
        // Xoá phiên cũ (nếu có) trước khi đăng nhập để không lẫn tài khoản.
        session.clearAuth()

        val response = networkCall {
            api.login(
                grantType = "password",
                username = username,
                password = password,
                uri = Network.LOGIN_URI,
                vaitro = "",
                mgr = 1
            )
        }
        val body = response.body()
        if (!response.isSuccessful || body == null || body.accessToken.isNullOrBlank()) {
            val message = body?.message
                ?: parseMessage(response.errorBody()?.string())
                ?: defaultLoginError(response.code())
            throw PortalException(message)
        }

        session.saveAuth(body)
        // Chưa coi là đăng nhập xong cho tới khi kiểm tra OTP.
        session.otpPending = true
        return body
    }

    /**
     * Gọi web/w-checkotp. Nếu HTTP 412 nghĩa là tài khoản phải xác thực OTP:
     * gọi otp/setup để gửi mã và trả về email nhận mã.
     */
    suspend fun checkOtpStatus(): OtpCheckResult {
        val response = networkCall { api.checkOtp(emptyMap()) }

        if (response.code() == 412) {
            session.otpPending = true
            return requestOtp()
        }
        if (response.code() == 401) {
            session.clearAuth()
            throw SessionExpiredException()
        }
        if (!response.isSuccessful) {
            throw PortalException(
                parseMessage(response.errorBody()?.string())
                    ?: "Không kiểm tra được OTP (${response.code()})."
            )
        }

        // Portal thật trả HTTP 200 với body là chuỗi JSON `"otp"` (không phải object
        // {code, data...}) khi không cần OTP; web coi mọi phản hồi 2xx của w-checkotp là đạt.
        // Chỉ kiểm tra code/message khi body là object.
        val body = response.body()
        if (body != null && body.isJsonObject) {
            val obj = body.asJsonObject
            val code = obj.get("code").lenientInt()
            val message = obj.get("message").primitiveText()
            if (code == 401) {
                session.clearAuth()
                throw SessionExpiredException()
            }
            if (code == 412) {
                session.otpPending = true
                return requestOtp()
            }
            if (code != null && code != 200) {
                throw PortalException(
                    message?.takeIf { it.isNotBlank() }
                        ?: "Không kiểm tra được OTP ($code)."
                )
            }
        }

        session.otpPending = false
        return OtpCheckResult.Verified
    }

    /** Gửi lại mã OTP (otp/setup). */
    suspend fun sendOtp(): OtpCheckResult = requestOtp()

    /**
     * otp/setup trả code 200 kèm email, code 499 nếu OTP đã xác thực sẵn,
     * hoặc code 401 "No Email" nếu tài khoản chưa cấu hình email.
     */
    private suspend fun requestOtp(): OtpCheckResult {
        val response = networkCall { api.setupOtp(emptyMap()) }
        val body = response.body()

        if (!response.isSuccessful || body == null) {
            throw PortalException(
                parseMessage(response.errorBody()?.string())
                    ?: "Không gửi được mã OTP (${response.code()})."
            )
        }

        return when (body.code) {
            200 -> {
                session.otpPending = true
                val email = body.data
                    ?.takeIf { it.isJsonPrimitive }
                    ?.asString
                    ?.takeIf { it.isNotBlank() }
                OtpCheckResult.Challenge(email)
            }

            499 -> {
                session.otpPending = false
                OtpCheckResult.Verified
            }

            401 -> {
                val message = body.message.orEmpty()
                if (message.equals("No Email", ignoreCase = true)) {
                    throw PortalException(
                        "Tài khoản chưa có email nhận OTP. Hãy cập nhật email trên " +
                            "portal.tnut.edu.vn rồi đăng nhập lại."
                    )
                }
                throw PortalException(
                    message.takeIf { it.isNotBlank() } ?: "Không gửi được mã OTP."
                )
            }

            else -> throw PortalException(
                body.message?.takeIf { it.isNotBlank() }
                    ?: "Không gửi được mã OTP (${body.code ?: "?"})."
            )
        }
    }

    suspend fun validateOtp(code: String) {
        val response = networkCall { api.validateOtp(code, emptyMap()) }
        val body = response.body()

        if (!response.isSuccessful || body == null) {
            val message = body?.message?.takeIf { it.isNotBlank() }
                ?: parseMessage(response.errorBody()?.string())
                ?: "Mã OTP không đúng hoặc đã hết hiệu lực."
            throw PortalException(message)
        }
        if (body.code != 200) {
            throw PortalException(
                body.message?.takeIf { it.isNotBlank() }
                    ?: "Mã OTP không đúng hoặc đã hết hiệu lực."
            )
        }
        session.otpPending = false
    }

    // ---------------------------------------------------------------------
    // Thông báo
    // ---------------------------------------------------------------------

    suspend fun getNotifications(page: Int = 1, limit: Int = 50): NotificationData {
        val request = NotificationRequest(
            additional = NotificationRequest.Additional(
                paging = NotificationRequest.Paging(limit = limit, page = page)
            )
        )
        val response = authorizedCall { api.getNotifications(request) }
        val body = response.body()

        if (!response.isSuccessful || body == null) {
            throw PortalException(
                messageFromErrorBody(response)
                    ?: "Không tải được thông báo (${response.code()})."
            )
        }
        if (body.result == false || (body.code != null && body.code != 200)) {
            if (body.code == 401) {
                session.clearAuth()
                throw SessionExpiredException()
            }
            throw PortalException(
                body.message?.takeIf { it.isNotBlank() }
                    ?: "Không tải được thông báo (${body.code ?: "?"})."
            )
        }
        return body.data ?: throw PortalException("Portal không trả về dữ liệu thông báo.")
    }

    /** Trả về data mới (nếu server gửi kèm danh sách vừa cập nhật), có thể null. */
    suspend fun markRead(id: String, reply: String? = null): NotificationData? {
        val request = MarkReadRequest(
            filter = MarkReadRequest.MarkReadFilter(id = id, phanHoi = reply)
        )
        val response = authorizedCall { api.markRead(request) }
        val body = response.body()

        if (!response.isSuccessful || body == null) {
            throw PortalException(
                messageFromErrorBody(response)
                    ?: "Không thể đánh dấu đã đọc (${response.code()})."
            )
        }
        if (body.code != 200) {
            if (body.code == 401) {
                session.clearAuth()
                throw SessionExpiredException()
            }
            throw PortalException(
                body.message?.takeIf { it.isNotBlank() }
                    ?: "Không thể đánh dấu đã đọc (${body.code ?: "?"})."
            )
        }
        return body.data
    }

    // ---------------------------------------------------------------------
    // Cache danh sách thông báo (để mở app hiển thị ngay / xem offline)
    // ---------------------------------------------------------------------

    fun cacheNotifications(items: List<NotificationItem>, totalItems: Int) {
        session.cachedItemsJson = gson.toJson(items.take(MAX_CACHED_ITEMS))
        session.cachedTotalItems = totalItems
        session.lastSyncAt = System.currentTimeMillis()
    }

    fun readCachedNotifications(): List<NotificationItem> {
        val json = session.cachedItemsJson ?: return emptyList()
        return runCatching {
            val type = object : TypeToken<List<NotificationItem>>() {}.type
            gson.fromJson<List<NotificationItem>?>(json, type).orEmpty()
        }.getOrDefault(emptyList())
    }

    // ---------------------------------------------------------------------
    // Cache offline: thời khóa biểu, lịch thi, lý lịch sinh viên
    // ---------------------------------------------------------------------

    /** Lưu TKB hiện tại; chỉ giữ dữ liệu từ tuần này trở đi để tuần cũ tự bị xoá khi sang tuần. */
    fun cacheTimetable(
        semesters: List<Semester>,
        semester: Semester,
        data: TimetableData,
        semesterData: TimetableData? = null,
        today: LocalDate = LocalDate.now()
    ) {
        val weekKey = TimetableWeekPolicy.weekKey(today)
        val cache = TimetableCache(
            semesters = semesters,
            selected = semester,
            weekKey = weekKey,
            data = TimetableWeekPolicy.trimTimetableForWeek(data, today),
            semesterData = semesterData?.let { TimetableWeekPolicy.trimTimetableForWeek(it, today) }
        )
        session.cachedTimetableJson = gson.toJson(cache)
        session.cachedTimetableWeekKey = weekKey
    }

    /** Đọc cache TKB; nếu cache thuộc tuần trước thì xoá luôn và trả null để buộc tải tuần mới. */
    fun readCachedTimetable(today: LocalDate = LocalDate.now()): TimetableCache? {
        val json = session.cachedTimetableJson ?: return null
        if (TimetableWeekPolicy.isNewWeek(session.cachedTimetableWeekKey, today)) {
            clearCachedTimetable()
            return null
        }
        return runCatching {
            gson.fromJson(json, TimetableCache::class.java)
        }.getOrNull()?.takeIf { it.selected != null && it.data != null }
    }

    fun clearCachedTimetable() {
        session.cachedTimetableJson = null
        session.cachedTimetableWeekKey = null
    }

    /** Xoá cache TKB nếu đã sang tuần mới. Trả true khi cache cũ bị xoá. */
    fun invalidateTimetableCacheIfNewWeek(today: LocalDate = LocalDate.now()): Boolean {
        val key = session.cachedTimetableWeekKey ?: return false
        if (!TimetableWeekPolicy.isNewWeek(key, today)) return false
        clearCachedTimetable()
        return true
    }

    /**
     * Gọi định kỳ (worker) hoặc khi mở app: sang tuần mới thì xoá TKB tuần trước
     * rồi tự tải TKB học kỳ đang xem của tuần này và lưu lại cache.
     * Trả true khi đã tải và lưu được dữ liệu tuần mới.
     */
    suspend fun refreshTimetableForNewWeek(today: LocalDate = LocalDate.now()): Boolean {
        val currentKey = TimetableWeekPolicy.weekKey(today)
        val hasFreshCache = session.cachedTimetableWeekKey == currentKey &&
            !session.cachedTimetableJson.isNullOrBlank()
        if (hasFreshCache) return false

        // Đọc học kỳ đang xem từ cache cũ (nếu có) trước khi xoá dữ liệu tuần trước.
        val previous = runCatching {
            session.cachedTimetableJson?.let { gson.fromJson(it, TimetableCache::class.java) }
        }.getOrNull()
        clearCachedTimetable()

        val semesters = runCatching { getTimetableSemesters() }.getOrElse { return false }
        if (semesters.isEmpty()) return false
        val selected = previous?.selected?.takeIf { old -> semesters.any { it.hocKy == old.hocKy } }
            ?: semesters.firstOrNull()
            ?: return false
        val data = runCatching { getTimetable(selected) }.getOrElse { return false }
        cacheTimetable(
            semesters = semesters,
            semester = selected,
            data = data,
            today = today
        )
        return true
    }

    fun cacheExams(
        semesters: List<Semester>,
        selected: Semester,
        midterm: Boolean,
        data: ExamSchedule
    ) {
        val cache = ExamCache(
            semesters = semesters,
            selected = selected,
            midterm = midterm,
            data = data
        )
        session.cachedExamJson = gson.toJson(cache)
    }

    fun readCachedExams(): ExamCache? {
        val json = session.cachedExamJson ?: return null
        return runCatching {
            gson.fromJson(json, ExamCache::class.java)
        }.getOrNull()?.takeIf { it.selected != null && it.data != null }
    }

    /**
     * Tải lịch thi (giữa kỳ và cuối kỳ) của học kỳ mới nhất để lưu cache và làm nguồn nhắc lịch thi.
     * Luôn lưu cuối kỳ sau cùng để màn Lịch thi mở ra đúng bộ cuối kỳ như mặc định.
     */
    suspend fun fetchExamSchedulesForReminders(): List<ExamSchedule> {
        val result = mutableListOf<ExamSchedule>()
        val semesters = runCatching { getExamSemesters() }.getOrElse { return emptyList() }
        val selected = semesters.firstOrNull() ?: return emptyList()
        for (midterm in listOf(true, false)) {
            val data = runCatching { getExamSchedule(selected, midterm) }.getOrNull() ?: continue
            result += data
            cacheExams(
                semesters = semesters,
                selected = selected,
                midterm = midterm,
                data = data
            )
        }
        return result
    }

    fun cacheProfile(profile: StudentProfile) {
        session.cachedProfileJson = gson.toJson(profile)
    }

    fun readCachedProfile(): StudentProfile? {
        val json = session.cachedProfileJson ?: return null
        return runCatching {
            gson.fromJson(json, StudentProfile::class.java)
        }.getOrNull()
    }

    // ---------------------------------------------------------------------
    // Nghiệp vụ sinh viên: Thời khóa biểu, lịch thi, học phí, hóa đơn, điểm, ĐKMH
    // ---------------------------------------------------------------------

    suspend fun getTimetableSemesters(): List<Semester> =
        FeatureJson.parseSemesters(
            authorizedRawCall {
                api.getTimetableSemesters(semesterFilterBody("hoc_ky"))
            }
        )

    suspend fun getTimetable(semester: Semester): TimetableData {
        val body = jsonObject(
            "filter" to jsonObject(
                "hoc_ky" to semester.requestValue,
                "ten_hoc_ky" to ""
            ),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parseTimetable(
            authorizedRawCall { api.getTimetableWeeks(body) },
            semester.tenHocKy
        )
    }

    /** Thời khóa biểu toàn bộ học kỳ (danh sách buổi học phẳng). */
    suspend fun getTimetableSemester(semester: Semester): TimetableData {
        val body = jsonObject(
            "filter" to jsonObject(
                "hoc_ky" to semester.requestValue,
                "ten_hoc_ky" to ""
            ),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 1000, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parseTimetable(
            authorizedRawCall { api.getTimetableSemester(body) },
            semester.tenHocKy
        )
    }

    /** Điểm danh sinh viên theo học kỳ kèm danh mục tên trạng thái (nếu có). */
    suspend fun getAttendance(semester: Semester): AttendanceData {
        val statuses = runCatching {
            FeatureJson.parseAttendanceStatuses(
                authorizedRawCall(allowNon200 = true) {
                    api.getAttendanceStatuses(JsonPrimitive(""))
                }
            )
        }.getOrDefault(emptyMap())
        val body = jsonObject("nhhk" to semester.requestValue)
        return FeatureJson.parseAttendance(
            authorizedRawCall { api.getAttendance(semester.hocKy, body) },
            statuses
        )
    }

    suspend fun getTrainingSemesters(): List<Semester> =
        FeatureJson.parseTrainingSemesters(
            authorizedRawCall { api.getTrainingSemesters(semesterFilterBody("hoc_ky")) }
        )

    suspend fun getTrainingEvaluation(semester: Semester, maSv: String): TrainingEvaluation? {
        val body = jsonObject(
            "nhhk" to semester.requestValue,
            "ma_sinh_vien" to maSv,
            "is_sinh_vien" to true,
            "is_cvht" to false,
            "is_can_bo_khoa" to false
        )
        return FeatureJson.parseTrainingEvaluation(
            authorizedRawCall { api.getTrainingEvaluation(body) }
        )
    }

    suspend fun saveTrainingEvaluation(body: JsonObject): JsonElement =
        authorizedRawCall { api.saveTrainingEvaluation(body) }

    suspend fun getGraduationResult(isGraduation: Boolean): GraduationResult =
        FeatureJson.parseGraduationResult(
            authorizedRawCall(allowNon200 = true) {
                api.getGraduationResult(jsonObject("is_tot_nghiep" to isGraduation))
            },
            isGraduation
        )

    suspend fun getExamSemesters(): List<Semester> =
        FeatureJson.parseSemesters(
            authorizedRawCall {
                api.getExamSemesters(semesterFilterBody(orderName = null, orderType = 1))
            }
        )

    suspend fun getExamSchedule(semester: Semester, midterm: Boolean): ExamSchedule {
        val body = jsonObject(
            "filter" to jsonObject(
                "hoc_ky" to semester.requestValue,
                "is_giua_ky" to midterm
            ),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parseExams(
            authorizedRawCall { api.getExamSchedule(body) },
            midterm
        )
    }

    suspend fun getTuitionSemesters(): List<Semester> =
        FeatureJson.parseSemesters(
            authorizedRawCall { api.getTuitionSemesters(semesterFilterBody("hoc_ky")) }
        )

    suspend fun getTuitionSummary(): TuitionSummary =
        FeatureJson.parseTuitionSummary(
            authorizedRawCall { api.getTuitionSummary(emptyJsonObject()) }
        )

    suspend fun getTuitionDetail(semester: Semester): TuitionDetail {
        val body = jsonObject(
            "filter" to jsonObject("hoc_ky" to semester.requestValue),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parseTuitionDetail(
            authorizedRawCall { api.getTuitionDetail(body) }
        )
    }

    suspend fun getTuitionBills(): TuitionBills =
        FeatureJson.parseTuitionBills(
            authorizedRawCall { api.getTuitionBills(emptyJsonObject()) }
        )

    suspend fun getBanks(): List<BankOption> =
        FeatureJson.parseBanks(authorizedRawCall { api.getBanks(emptyJsonObject()) })

    /**
     * Gửi lại phiếu báo học phí (giữ nguyên object gốc từ server, thêm ngân hàng đã chọn)
     * để lấy URL cổng thanh toán. Không tự mở link, không lưu thông tin thanh toán.
     * Khi trường cho phép nhập số tiền ([amount] khác null), ghi đè `phai_thu` như web.
     */
    suspend fun createTuitionPayment(
        bill: TuitionBill,
        bankId: String,
        amount: Double? = null
    ): String {
        val payload = bill.raw.deepCopy()
        payload.addProperty("idx_ngan_hang", bankId)
        payload.addProperty("state", true)
        payload.addProperty("readonly", false)
        val effective = amount ?: bill.phaiThu
        if (effective != null) {
            payload.addProperty("thanh_toan", effective)
            if (amount != null) payload.addProperty("phai_thu", amount)
        }
        val body = JsonArray().apply { add(payload) }
        val response = authorizedRawCall { api.createTuitionPayment(body) }
        val url = FeatureJson.parsePaymentUrl(response)
        if (url.isNullOrBlank()) {
            throw PortalException(
                FeatureJson.parseErrorMessage(response)
                    ?: "Không tạo được giao dịch thanh toán. Vui lòng thử lại trên portal."
            )
        }
        return url
    }

    suspend fun getInvoiceSemesters(): List<Semester> =
        FeatureJson.parseSemesters(
            authorizedRawCall(treatBodyCode401AsAuth = false) {
                api.getInvoiceSemesters(semesterFilterBody("hoc_ky"))
            }
        )

    suspend fun getInvoices(
        semester: Semester,
        query: String,
        page: Int,
        limit: Int = INVOICE_PAGE_SIZE
    ): InvoicePage {
        val body = jsonObject(
            "filter" to jsonObject(
                "hoc_ky" to semester.requestValue,
                "tim_kiem" to query.trim()
            ),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to limit, "page" to page),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to "hoc_ky", "order_type" to 1))
                    add(jsonObject("name" to "so_hoa_don", "order_type" to 0))
                }
            )
        )
        return FeatureJson.parseInvoices(authorizedRawCall { api.getInvoices(body) })
    }

    /**
     * Tải hóa đơn điện tử PDF. Viettel/VNPT/DreamSoft trả base64; Wintech trả link;
     * MISA tải trực tiếp qua URL tra cứu nên chỉ cần mở trình duyệt.
     */
    suspend fun downloadInvoice(item: InvoiceItem, provider: InvoiceProvider): InvoiceDownload {
        val id = item.idPhieuThu.orEmpty()
        val ghiChu = item.ghiChu.orEmpty()
        val raw: InvoiceDownload = when (provider) {
            InvoiceProvider.VIETTEL -> FeatureJson.parseViettelInvoice(
                parseJsonOrNull(authorizedTextCall { api.downloadViettelInvoice(id, ghiChu) })
            )
            InvoiceProvider.VNPT -> FeatureJson.parseVnptInvoice(
                authorizedTextCall { api.downloadVnptInvoice(id, ghiChu) }
            )
            InvoiceProvider.DREAMSOFT -> FeatureJson.parseDreamsoftInvoice(
                parseJsonOrNull(authorizedTextCall { api.downloadDreamsoftInvoice(id, ghiChu) })
            )
            InvoiceProvider.WINTECH -> FeatureJson.parseWintechInvoice(
                parseJsonOrNull(authorizedTextCall { api.downloadWintechInvoice(id, ghiChu) })
            )
            InvoiceProvider.MISA -> {
                val code = item.codeHoaDon.orEmpty()
                if (code.isBlank()) {
                    throw PortalException("Hóa đơn chưa có mã tra cứu MISA.")
                }
                val encoded = URLEncoder.encode(code, "UTF-8")
                InvoiceDownload.OpenUrl(
                    "https://www.meinvoice.vn/tra-cuu/downloadhandler.ashx?type=pdf&code=$encoded"
                )
            }
            InvoiceProvider.UNKNOWN ->
                throw PortalException("Chưa xác định được nhà cung cấp hóa đơn điện tử.")
        }
        if (raw is InvoiceDownload.Pdf) {
            val base = item.soHoaDon?.takeIf { it.isNotBlank() }
                ?: id.takeIf { it.isNotBlank() }
                ?: "hd"
            val safe = base.replace(Regex("[^A-Za-z0-9._-]"), "_")
            return raw.copy(fileName = "hoa-don-$safe.pdf")
        }
        return raw
    }

    /**
     * Lấy bảng điểm. Tôn trọng cấu hình xem điểm của trường:
     * 0 = xem bình thường; 1..4 = phải hoàn thành đánh giá rèn luyện trước,
     * trong đó 2 che điểm học kỳ đang đánh giá, 4 che toàn bộ, 3 che môn chưa đánh giá.
     */
    suspend fun getGrades(): GradesResult {
        val setting = FeatureJson.parseGradeSetting(
            authorizedRawCall { api.getGradeSettings(emptyJsonObject()) }
        )
        var maskMode = 0
        var maskSemester: String? = null
        val incomplete = mutableListOf<JsonObject>()
        var notice: String? = null

        if (setting != 0) {
            val userName = session.userName.orEmpty()
            val restricted = FeatureJson.parseEvaluationRestricted(
                authorizedRawCall {
                    api.checkEvaluationDone(jsonObject("ma_sinh_vien" to userName))
                }
            )
            if (restricted) {
                when (setting) {
                    1 -> return GradesResult(
                        blocked = true,
                        note = "Bạn chưa hoàn thành đánh giá rèn luyện nên chưa được xem điểm."
                    )
                    2 -> {
                        maskMode = 2
                        maskSemester = runCatching {
                            FeatureJson.parseEvaluationSemester(
                                authorizedRawCall { api.getEvaluationSemester(emptyJsonObject()) }
                            )
                        }.getOrNull()
                        notice = "Bạn chưa hoàn thành đánh giá rèn luyện. Điểm học kỳ đang đánh giá tạm thời bị ẩn."
                    }
                    3 -> {
                        maskMode = 3
                        incomplete += FeatureJson.parseIncompleteEvaluationSubjects(
                            authorizedRawCall {
                                api.getIncompleteEvaluationSubjects(
                                    jsonObject("ma_sinh_vien" to userName)
                                )
                            }
                        )
                        notice = "Một số môn chưa hoàn thành đánh giá rèn luyện đang được ẩn điểm."
                    }
                    4 -> {
                        maskMode = 4
                        notice = "Bạn chưa hoàn thành đánh giá rèn luyện nên điểm tạm thời bị ẩn."
                    }
                }
            }
        }

        val body = authorizedRawCall { api.getGrades(1, emptyJsonObject()) }
        val root = body.takeIf { it.isJsonObject }?.asJsonObject
        val ghiChu = root?.obj("data")?.firstStr("ghi_chu_xem_diem")
        val terms = FeatureJson.parseGrades(body)

        if (maskMode == 0) {
            return GradesResult(terms = terms, note = notice, ghiChuXemDiem = ghiChu)
        }
        return GradesResult(
            terms = applyGradeMask(terms, maskMode, maskSemester, incomplete),
            note = notice,
            ghiChuXemDiem = ghiChu
        )
    }

    private fun applyGradeMask(
        terms: List<GradeTerm>,
        mode: Int,
        semester: String?,
        incomplete: List<JsonObject>
    ): List<GradeTerm> {
        val incompleteKeys = incomplete.mapNotNull { obj ->
            val hocKy = obj.str("hoc_ky") ?: return@mapNotNull null
            val maMon = obj.firstStr("ma_mon_hoc", "ma_mon")?.lowercase() ?: return@mapNotNull null
            val nhom = obj.str("nhom_to")?.lowercase().orEmpty()
            Triple(hocKy, maMon, nhom)
        }
        return terms.map { term ->
            // Chế độ 2: chỉ ẩn điểm môn của học kỳ đang đánh giá (không ẩn điểm trung bình kỳ).
            // Chế độ 4: ẩn toàn bộ điểm môn + điểm trung bình.
            // Chế độ 3: ẩn các môn có trong danh sách chưa đánh giá (khớp hoc_ky + ma_mon).
            val termFullyMasked = mode == 4
            val subjects = term.subjects.map { subject ->
                val hide = when (mode) {
                    4 -> true
                    // Không xác định được học kỳ đang đánh giá thì ẩn tất cả môn để tránh lộ điểm.
                    2 -> semester == null || term.hocKy == semester
                    else -> incompleteKeys.any { (hocKy, maMon) ->
                        hocKy == term.hocKy && maMon == subject.maMon?.lowercase()
                    }
                }
                if (hide) maskSubject(subject) else subject
            }
            if (termFullyMasked) {
                term.copy(
                    dtbHkHe4 = MASK,
                    dtbHkHe10 = MASK,
                    soTinChiDatHk = MASK,
                    diemRlHk = MASK,
                    phanLoaiRlHk = MASK,
                    phanLoaiRlHkEg = MASK,
                    dtbTichLuyHe4 = MASK,
                    dtbTichLuyHe10 = MASK,
                    soTinChiDatTichLuy = MASK,
                    diemRlHkTl = MASK,
                    xepLoaiTkbHk = MASK,
                    xepLoaiTkbHkEg = MASK,
                    subjects = subjects
                )
            } else {
                term.copy(subjects = subjects)
            }
        }
    }

    private fun maskSubject(subject: GradeSubject): GradeSubject = subject.copy(
        diemTk = MASK,
        diemTkSo = MASK,
        diemTkChu = MASK,
        diemThi = MASK,
        diemK1 = MASK,
        ketQua = null,
        components = emptyList()
    )

    // ------------------------- Đăng ký môn học -------------------------

    suspend fun getRegistrationData(): RegistrationData {
        val body = jsonObject(
            "is_CVHT" to false,
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 99999, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to "", "order_type" to ""))
                }
            )
        )
        return FeatureJson.parseRegistrationData(
            authorizedRawCall { api.getRegistrationGroups(body) }
        )
    }

    suspend fun getRegisteredCourses(): List<RegisteredCourse> {
        val body = jsonObject("is_CVHT" to false, "is_Clear" to false)
        return FeatureJson.parseRegisteredCourses(
            authorizedRawCall { api.getRegisteredCourses(body) }
        )
    }

    suspend fun submitRegistration(idToHoc: JsonElement, register: Boolean): RegistrationResult {
        val body = jsonObject(
            "filter" to jsonObject(
                "id_to_hoc" to idToHoc,
                "is_checked" to register,
                "sv_nganh" to 1
            )
        )
        return FeatureJson.parseRegistrationResult(
            authorizedRawCall { api.submitRegistration(body) }
        )
    }

    // ------------------------- Chương trình đào tạo & môn tiên quyết -------------------------

    suspend fun getCurriculumOptions(): List<CurriculumOption> =
        FeatureJson.parseCurriculumOptions(
            authorizedRawCall { api.getCurriculumOptions(JsonPrimitive("")) }
        )

    suspend fun getCurriculum(option: CurriculumOption): CurriculumData {
        val body = jsonObject(
            "filter" to jsonObject("loai_chuong_trinh_dao_tao" to option.requestValue),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 500, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parseCurriculum(
            authorizedRawCall { api.getCurriculum(body) }
        )
    }

    suspend fun getPrerequisiteTypes(): List<CurriculumOption> =
        FeatureJson.parsePrerequisiteTypes(
            authorizedRawCall { api.getPrerequisiteTypes(JsonPrimitive("")) }
        )

    suspend fun getPrerequisites(type: CurriculumOption): PrerequisiteData {
        val body = jsonObject(
            "loai_tien_quyet" to type.requestValue,
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 40, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parsePrerequisites(
            authorizedRawCall { api.getPrerequisites(body) }
        )
    }

    // ------------------------- Đăng ký môn nguyện vọng -------------------------

    suspend fun getWishCatalog(): WishCatalog {
        val body = jsonObject(
            "is_CVHT" to false,
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 500, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to "", "order_type" to ""))
                }
            )
        )
        return FeatureJson.parseWishCatalog(authorizedRawCall { api.getWishCatalog(body) })
    }

    suspend fun getWishRegistered(): WishRegisteredData =
        FeatureJson.parseWishRegistered(
            authorizedRawCall { api.getWishRegistered(JsonPrimitive("")) }
        )

    suspend fun saveWish(
        maMon: String,
        idToHoc: JsonElement,
        lyDo: String,
        thuTiet: List<Pair<Int, Int>>
    ): JsonElement {
        val slots = JsonArray()
        thuTiet.forEach { (thu, tietBd) ->
            slots.add(jsonObject("thu" to thu, "tiet_bd" to tietBd))
        }
        val body = jsonObject(
            "ma_mon_hoc" to maMon,
            "id_to_hoc" to idToHoc,
            "ly_do" to lyDo,
            "ds_thu_tiet" to slots
        )
        return authorizedRawCall { api.saveWish(body) }
    }

    suspend fun deleteWish(idMonNguyenVong: String): JsonElement =
        authorizedRawCall { api.deleteWish(idMonNguyenVong, JsonPrimitive("")) }

    // ------------------------- Phiếu nộp tiền -------------------------

    suspend fun getPaymentReceipts(): List<PaymentReceipt> {
        val body = jsonObject(
            "filter" to emptyJsonObject(),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to "hoc_ky", "order_type" to 1))
                    add(jsonObject("name" to "so_phieu_bao", "order_type" to 0))
                }
            )
        )
        return FeatureJson.parsePaymentReceipts(authorizedRawCall { api.getPaymentReceipts(body) })
    }

    suspend fun getPaymentReceiptDetailPdf(idPhieuBao: String): ByteArray {
        val body = jsonObject("id_phieu_bao" to idPhieuBao, "sub" to "")
        val response = authorizedRawCall { api.getPaymentReceiptDetail(body) }
        return FeatureJson.parsePdfBase64(response)
            ?: throw PortalException("Portal không trả về tệp PDF chi tiết phiếu nộp tiền.")
    }

    suspend fun printPaymentReceiptPdf(idPhieuBao: String, sub: Int): ByteArray {
        val body = jsonObject(
            "filter" to jsonObject("id_phieu_bao" to idPhieuBao, "sub" to sub),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to "", "order_type" to ""))
                }
            )
        )
        val response = authorizedRawCall { api.printPaymentReceipt(body) }
        return FeatureJson.parsePdfBase64(response)
            ?: throw PortalException("Portal không trả về tệp PDF phiếu nộp tiền.")
    }

    // ------------------------- Gửi ý kiến -------------------------

    suspend fun getFeedbackCategories(): List<FeedbackCategory> {
        val body = jsonObject(
            "filter" to jsonObject("id" to null),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parseFeedbackCategories(
            authorizedRawCall { api.getFeedbackCategories(body) }
        )
    }

    suspend fun getFeedbackList(): List<FeedbackItem> {
        val body = jsonObject(
            "filter" to jsonObject(
                "id" to null,
                "is_noi_dung_tra_loi" to true,
                "id_phan_loai" to null,
                "is_tra_loi" to null
            ),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to "ngay_gui", "order_type" to 1))
                }
            )
        )
        return FeatureJson.parseFeedbackList(
            authorizedRawCall { api.getFeedbackList(body) }
        )
    }

    suspend fun submitFeedback(
        categoryId: String,
        chuDe: String,
        noiDung: String,
        maNguoiGui: String,
        tenNguoiGui: String,
        ngayGui: String
    ): List<FeedbackItem> {
        val body = jsonObject(
            "filter" to jsonObject(
                "id_phan_loai" to categoryId,
                "chu_de" to chuDe,
                "noi_dung" to noiDung,
                "ma_nguoi_gui" to maNguoiGui,
                "ten_nguoi_gui" to tenNguoiGui,
                "ngay_gui" to ngayGui,
                "is_noi_dung_tra_loi" to true,
                "is_danh_sach" to true
            ),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to "ngay_gui", "order_type" to 1))
                }
            )
        )
        return FeatureJson.parseFeedbackList(
            authorizedRawCall { api.submitFeedback(body) }
        )
    }

    // ------------------------- BHYT sinh viên -------------------------

    suspend fun getHealthInsurance(): HealthInsurancePage {
        val body = authorizedRawCall { api.getHealthInsurance(JsonPrimitive("")) }
        val categories = authorizedRawCall { api.getStudentProfileCategories(JsonPrimitive("")) }
        return FeatureJson.parseHealthInsurance(body, categories)
    }

    suspend fun saveHealthInsurance(form: HealthInsuranceForm): JsonElement =
        authorizedRawCall { api.saveHealthInsurance(FeatureJson.buildHealthInsuranceSaveBody(form)) }

    // ------------------------- Lý lịch sinh viên -------------------------

    suspend fun getStudentProfile(maSv: String): StudentProfile =
        FeatureJson.parseStudentProfile(
            authorizedRawCall {
                api.getStudentProfile(maSv, JsonPrimitive(""))
            }
        )

    suspend fun saveStudentProfile(body: JsonObject): JsonElement =
        authorizedRawCall { api.saveStudentProfile(body) }

    // ------------------------- Khảo sát đánh giá -------------------------

    suspend fun getSurveyForms(): List<SurveyForm> {
        val body = jsonObject(
            "filter" to jsonObject(
                "hoc_ky" to 0,
                "is_english" to false,
                "ma_form_danh_gia" to null,
                "ten_form_danh_gia" to null
            ),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 99999, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parseSurveyForms(authorizedRawCall { api.getSurveyForms(body) })
    }

    suspend fun getSurveyQuestions(
        formId: String,
        targetId: String,
        dapVienId: String?
    ): SurveyDetail? {
        val filter = JsonObject()
        filter.addProperty("is_english", true)
        filter.addProperty("id_form_danh_gia", formId)
        filter.addProperty("id_ds_doi_tuong", targetId)
        if (dapVienId != null) filter.addProperty("id_ds_dap_vien", dapVienId)
        else filter.add("id_ds_dap_vien", com.google.gson.JsonNull.INSTANCE)
        // Web dùng đúng key "pagin" (thiếu chữ g) ở endpoint này.
        val body = jsonObject(
            "filter" to filter,
            "additional" to jsonObject(
                "pagin" to jsonObject("limit" to 99999, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to "", "order_type" to 2))
                }
            )
        )
        return FeatureJson.parseSurveyDetail(authorizedRawCall { api.getSurveyQuestions(body) })
    }

    suspend fun saveSurveyAnswers(
        formId: String,
        targetId: String,
        dapVienId: String?,
        answers: List<Triple<String, String, String>>
    ): JsonElement {
        val body = FeatureJson.buildSurveySaveBody(formId, targetId, dapVienId, answers)
        return authorizedRawCall { api.saveSurveyAnswers(body) }
    }

    // ------------------------- Đăng ký cấp giấy chứng nhận -------------------------

    suspend fun checkCertificateCondition(): CertificateCondition =
        FeatureJson.parseCertificateCondition(
            authorizedRawCall(allowNon200 = true) {
                api.checkCertificateCondition(JsonPrimitive(""))
            }
        )

    suspend fun getCertificateTypes(loaiGcn: Int = -1): CertificateTypeList {
        val body = jsonObject(
            "filter" to jsonObject("loai_gcn" to loaiGcn),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parseCertificateTypes(
            authorizedRawCall { api.getCertificateTypes(body) }
        )
    }

    suspend fun getCertificateRegistrations(loaiGcn: Int = -1): CertificateRegistrations {
        val body = jsonObject(
            "filter" to jsonObject(
                "loai_gcn" to loaiGcn,
                "is_tat_ca_hk" to false
            ),
            "additional" to jsonObject(
                "paging" to jsonObject("limit" to 100, "page" to 1),
                "ordering" to JsonArray().apply {
                    add(jsonObject("name" to null, "order_type" to null))
                }
            )
        )
        return FeatureJson.parseCertificateRegistrations(
            authorizedRawCall { api.getCertificateRegistrations(body) }
        )
    }

    suspend fun saveCertificateRegistration(
        submission: CertificateSubmission
    ): CertificateSaveResult {
        val type = submission.type
        val extra = JsonArray().apply {
            submission.extraInfo.forEach { info ->
                val item = info.raw.deepCopy()
                item.addProperty("noi_dung_tra_loi", info.answer)
                if (!item.has("noi_dung_cau_hoi") && info.question != null) {
                    item.addProperty("noi_dung_cau_hoi", info.question)
                }
                add(item)
            }
        }
        val idGiayCn = type.idGiayCnRaw ?: type.idGiayCn?.let { JsonPrimitive(it) }
            ?: JsonPrimitive("")
        val idBoDem = type.idBodemGcnRaw ?: type.idBodemGcn?.let { JsonPrimitive(it) }
            ?: JsonPrimitive("")
        val filenameThongTinPdf = submission.filenameThongTin
            ?.takeIf { it.isNotBlank() }
            ?.replace(Regex("\\.docx?$", RegexOption.IGNORE_CASE), ".pdf")
        val body = jsonObject(
            "loai_gcn" to (submission.loaiGcn ?: type.loaiGcn ?: -1),
            "id_GiayCN" to idGiayCn,
            "id_GiayCN_SV" to (submission.idGiayCnSv ?: ""),
            "id_bodem_gcn" to idBoDem,
            "danh_gia_dich_vu" to 0,
            "y_kien_nhan_xet" to "",
            "dc_nhan_buudien" to "",
            "ds_UpLoadAnhFileMinhChung" to JsonArray(),
            "ds_thong_tin_bo_sung" to extra,
            "so_luong_dk" to 0,
            "so_luong_bang_diem" to (submission.soLuongBangDiem ?: 0),
            "ly_do_dk_gcn" to submission.reason,
            "filename_minh_chung" to nullableString(submission.filenameMinhChung),
            "file_minh_chung" to (submission.fileMinhChungBase64 ?: ""),
            "filename_thong_tin" to nullableString(submission.filenameThongTin),
            "file_thong_tin" to (submission.fileThongTinBase64 ?: ""),
            "filename_thong_tin_pdf" to nullableString(filenameThongTinPdf),
            "file_thong_tin_pdf" to null,
            "le_phi" to type.lePhi,
            "filename_thanh_toan" to nullableString(submission.filenameThanhToan),
            "file_thanh_toan" to (submission.fileThanhToanBase64 ?: ""),
            "so_tien_de_nghi" to (submission.soTienDeNghi ?: 0),
            "ngan_hang" to submission.nganHang,
            "chi_nhanh" to submission.chiNhanh,
            "so_tai_khoan" to submission.soTaiKhoan,
            "ten_chu_tai_khoan" to submission.tenChuTaiKhoan,
            "tu_hoc_ky" to (submission.tuHocKy?.hocKy ?: ""),
            "den_hoc_ky" to (submission.denHocKy?.hocKy ?: "")
        )
        return FeatureJson.parseCertificateSaveResult(
            authorizedRawCall(allowNon200 = true) { api.saveCertificateRegistration(body) }
        )
    }

    suspend fun deleteCertificateRegistration(idGiayCnSv: String): CertificateActionResult =
        FeatureJson.parseCertificateActionResult(
            authorizedRawCall(allowNon200 = true) {
                api.deleteCertificateRegistration(idGiayCnSv, JsonPrimitive(""))
            }
        )

    suspend fun getCertificateGuide(maGcn: String): CertificateGuide =
        FeatureJson.parseCertificateGuide(
            authorizedRawCall(allowNon200 = true) {
                api.getCertificateGuide(jsonObject("ma_gcn" to maGcn))
            }
        )

    // ------------------------- Ký túc xá -------------------------

    suspend fun checkKtxRegistration(maSv: String): KtxCheckRegistration =
        FeatureJson.parseKtxCheckRegistration(
            authorizedRawCall(allowNon200 = true) {
                api.checkKtxRegistration(maSv, JsonPrimitive(""))
            }
        )

    suspend fun getKtxRooms(
        idChatLuongPhong: String? = null,
        idUuTienKtx: String? = null,
        lyDoUuTien: String? = null,
        idDoiTuongLuuTru: String? = null,
        phai: String? = null,
        maSv: String,
        tuNgayLt: String? = null,
        denNgayLt: String? = null
    ): KtxRoomsResponse =
        FeatureJson.parseKtxRooms(
            authorizedRawCall(allowNon200 = true) {
                api.getKtxRooms(
                    jsonObject(
                        "id_chat_luong_phong" to nullableString(idChatLuongPhong),
                        "id_uu_tien_ktx" to nullableString(idUuTienKtx),
                        "ly_do_uu_tien" to nullableString(lyDoUuTien),
                        "id_doi_tuong_luu_tru" to nullableString(idDoiTuongLuuTru),
                        "phai" to nullableString(phai),
                        "ma_sv" to maSv,
                        "tu_ngay_lt" to nullableString(tuNgayLt),
                        "den_ngay_lt" to nullableString(denNgayLt)
                    )
                )
            }
        )

    suspend fun submitKtxRegistration(body: JsonObject): KtxSubmitResult =
        FeatureJson.parseKtxSubmitResult(
            authorizedRawCall(allowNon200 = true) {
                api.submitKtxRegistration(body)
            }
        )

    suspend fun getKtxRegisteredList(maSv: String): List<KtxRegistration> =
        FeatureJson.parseKtxRegisteredList(
            authorizedRawCall(allowNon200 = true) {
                // Portal nhận mã sinh viên qua query `MaDTKTX` và body là chuỗi rỗng `""`.
                api.getKtxRegisteredList(maSv, JsonPrimitive(""))
            }
        )

    private fun nullableString(value: String?): JsonElement? =
        value?.let { JsonPrimitive(it) }

    // ------------------------- Gọi API nghiệp vụ (JSON thô) -------------------------

    private fun semesterFilterBody(
        orderName: String?,
        limit: Int = 100,
        page: Int = 1,
        orderType: Any? = 1
    ): JsonObject = jsonObject(
        "filter" to jsonObject("is_tieng_anh" to null),
        "additional" to jsonObject(
            "paging" to jsonObject("limit" to limit, "page" to page),
            "ordering" to JsonArray().apply {
                add(jsonObject("name" to orderName, "order_type" to orderType))
            }
        )
    )

    private suspend fun authorizedRawCall(
        treatBodyCode401AsAuth: Boolean = true,
        allowNon200: Boolean = false,
        block: suspend () -> Response<JsonElement>
    ): JsonElement {
        val tokenUsed = session.accessToken
        var response = networkCall(block)

        if (isRawAuthError(response, treatBodyCode401AsAuth)) {
            ensureRefreshed(tokenUsed)
            response = networkCall(block)
            if (isRawAuthError(response, treatBodyCode401AsAuth)) {
                session.clearAuth()
                throw SessionExpiredException()
            }
        }
        if (response.code() == 412) throw OtpRequiredException()
        if (!response.isSuccessful) {
            throw PortalException(
                messageFromErrorBody(response)
                    ?: "Không tải được dữ liệu từ portal (${response.code()})."
            )
        }
        val body = response.body()
            ?: throw PortalException("Portal không trả về dữ liệu.")
        val obj = body.takeIf { it.isJsonObject }?.asJsonObject
        if (obj != null && !allowNon200) {
            val code = obj.get("code").lenientInt()
            if (code != null && code != 200) {
                if (code == 401 && !treatBodyCode401AsAuth) return body
                throw PortalException(
                    obj.get("message").primitiveText()?.takeIf { it.isNotBlank() }
                        ?: "Portal báo lỗi (code $code)."
                )
            }
        }
        return body
    }

    private fun isRawAuthError(response: Response<JsonElement>, treatBodyCode401AsAuth: Boolean): Boolean {
        if (response.code() == 401) return true
        val obj = response.body()?.takeIf { it.isJsonObject }?.asJsonObject ?: return false
        val code = obj.get("code").lenientInt()
        if (code == 401 && treatBodyCode401AsAuth) return true
        val message = obj.get("message").primitiveText()?.lowercase().orEmpty()
        return message.contains("expired") || message.contains("loggedoff")
    }

    private suspend fun authorizedTextCall(block: suspend () -> Response<ResponseBody>): String {
        val tokenUsed = session.accessToken
        var response = networkCall(block)

        if (response.code() == 401) {
            ensureRefreshed(tokenUsed)
            response = networkCall(block)
            if (response.code() == 401) {
                session.clearAuth()
                throw SessionExpiredException()
            }
        }
        if (response.code() == 412) throw OtpRequiredException()
        if (!response.isSuccessful) {
            val raw = withContext(Dispatchers.IO) {
                runCatching { response.errorBody()?.string() }.getOrNull()
            }
            throw PortalException(
                parseMessage(raw) ?: "Không tải được dữ liệu từ portal (${response.code()})."
            )
        }
        return withContext(Dispatchers.IO) {
            response.body()?.string()
        } ?: throw PortalException("Portal không trả về dữ liệu.")
    }

    private fun parseJsonOrNull(text: String): JsonElement? =
        runCatching { JsonParser.parseString(text) }.getOrNull()

    // ---------------------------------------------------------------------
    // Xác thực: tự refresh token 1 lần khi gặp lỗi 401
    // ---------------------------------------------------------------------

    private suspend fun <T> authorizedCall(
        block: suspend () -> Response<ApiResponse<T>>
    ): Response<ApiResponse<T>> {
        val tokenUsed = session.accessToken
        var response = networkCall(block)

        if (isAuthError(response)) {
            ensureRefreshed(tokenUsed)
            response = networkCall(block)
            if (isAuthError(response)) {
                session.clearAuth()
                throw SessionExpiredException()
            }
        }

        if (response.code() == 412) {
            throw OtpRequiredException()
        }
        return response
    }

    /**
     * Dùng Mutex + so sánh token đã dùng: nếu request khác vừa refresh xong thì không refresh lần nữa
     * (tránh làm hỏng refresh token khi nhiều request cùng nhận 401).
     */
    private suspend fun ensureRefreshed(failedToken: String?) {
        refreshMutex.withLock {
            val current = session.accessToken
            if (!current.isNullOrBlank() && current != failedToken) return

            val refresh = session.refreshToken
            if (refresh.isNullOrBlank()) {
                session.clearAuth()
                throw SessionExpiredException()
            }

            val response = networkCall { api.refresh("refresh_token", refresh) }
            val body = response.body()
            if (!response.isSuccessful || body == null || body.accessToken.isNullOrBlank()) {
                session.clearAuth()
                throw SessionExpiredException()
            }
            session.saveAuth(body)
        }
    }

    private fun <T> isAuthError(response: Response<ApiResponse<T>>): Boolean {
        if (response.code() == 401) return true
        val body = response.body() ?: return false
        if (body.code == 401) return true
        val message = body.message?.lowercase().orEmpty()
        return body.result == false &&
            (message.contains("expired") || message.contains("loggedoff"))
    }

    // ---------------------------------------------------------------------
    // Tiện ích
    // ---------------------------------------------------------------------

    private suspend fun <T> networkCall(block: suspend () -> Response<T>): Response<T> =
        try {
            block()
        } catch (e: IOException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "networkCall failed: ${e.javaClass.name}: ${e.message}", e)
            }
            throw PortalException("Không kết nối được tới portal. Kiểm tra mạng và thử lại.")
        } catch (e: JsonParseException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "networkCall JSON parse failed: ${e.message}", e)
            }
            throw PortalException("Phản hồi từ portal không đúng định dạng.")
        }

    private fun messageFromErrorBody(response: Response<*>): String? =
        parseMessage(runCatching { response.errorBody()?.string() }.getOrNull())

    private fun parseMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val element = JsonParser.parseString(raw)
            if (!element.isJsonObject) return@runCatching null
            val obj = element.asJsonObject
            listOf("message", "error_description", "error").firstNotNullOfOrNull { key ->
                obj.get(key)
                    ?.takeIf { it.isJsonPrimitive }
                    ?.asString
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            }
        }.getOrNull()
    }

    private fun defaultLoginError(httpCode: Int): String = when (httpCode) {
        400, 401, 403 -> "Tài khoản hoặc mật khẩu không đúng."
        412 -> "Tài khoản cần xác thực OTP."
        else -> "Đăng nhập thất bại (HTTP $httpCode). Vui lòng thử lại."
    }

    private companion object {
        const val TAG = "TnutPortal"
        const val MAX_CACHED_ITEMS = 100
        const val INVOICE_PAGE_SIZE = 10
        const val MASK = "-"
    }
}
