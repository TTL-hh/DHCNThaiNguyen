/**
 * ViewModel quản lý state (StateFlow) và nghiệp vụ cho 7 tính năng sinh viên: TKB, lịch thi, học phí/thanh toán, hóa đơn, điểm, ĐKMH, GCN.
 */
package vn.edu.dhcnthainguyen.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.dhcnthainguyen.BuildConfig
import vn.edu.dhcnthainguyen.DhcnApp
import vn.edu.dhcnthainguyen.data.AttendanceData
import vn.edu.dhcnthainguyen.data.BankOption
import vn.edu.dhcnthainguyen.data.CertificateGuide
import vn.edu.dhcnthainguyen.data.CertificateRegistration
import vn.edu.dhcnthainguyen.data.KtxCheckRegistration
import vn.edu.dhcnthainguyen.data.KtxRegistration
import vn.edu.dhcnthainguyen.data.KtxRoom
import vn.edu.dhcnthainguyen.data.KtxRoomBlock
import vn.edu.dhcnthainguyen.data.jsonObject
import vn.edu.dhcnthainguyen.data.CertificateSubmission
import vn.edu.dhcnthainguyen.data.CertificateType
import vn.edu.dhcnthainguyen.data.CurriculumData
import vn.edu.dhcnthainguyen.data.CurriculumOption
import vn.edu.dhcnthainguyen.data.PrerequisiteData
import vn.edu.dhcnthainguyen.data.ExamSchedule
import vn.edu.dhcnthainguyen.data.FeatureJson
import vn.edu.dhcnthainguyen.data.GradesResult
import vn.edu.dhcnthainguyen.data.GraduationResult
import vn.edu.dhcnthainguyen.data.HealthInsuranceData
import vn.edu.dhcnthainguyen.data.HealthInsuranceForm
import vn.edu.dhcnthainguyen.data.InsuranceMember
import vn.edu.dhcnthainguyen.data.InvoiceDownload
import vn.edu.dhcnthainguyen.data.InvoiceItem
import vn.edu.dhcnthainguyen.data.InvoicePage
import vn.edu.dhcnthainguyen.data.InvoiceProvider
import vn.edu.dhcnthainguyen.data.OtpRequiredException
import vn.edu.dhcnthainguyen.data.PROFILE_FIELDS
import vn.edu.dhcnthainguyen.data.PaymentReceipt
import vn.edu.dhcnthainguyen.data.RegisteredCourse
import vn.edu.dhcnthainguyen.data.RegistrationData
import vn.edu.dhcnthainguyen.data.RegistrationGroup
import vn.edu.dhcnthainguyen.data.RegistrationResult
import vn.edu.dhcnthainguyen.data.Semester
import vn.edu.dhcnthainguyen.data.SessionExpiredException
import vn.edu.dhcnthainguyen.data.SurveyGroup
import vn.edu.dhcnthainguyen.data.SurveyQuestion
import vn.edu.dhcnthainguyen.data.TimetableData
import vn.edu.dhcnthainguyen.data.TimetableWeek
import vn.edu.dhcnthainguyen.data.TimetableWeekPolicy
import vn.edu.dhcnthainguyen.data.TrainingEvaluation
import vn.edu.dhcnthainguyen.data.TuitionBills
import vn.edu.dhcnthainguyen.data.TuitionDetail
import vn.edu.dhcnthainguyen.data.TuitionBill
import vn.edu.dhcnthainguyen.data.TuitionSummary
import vn.edu.dhcnthainguyen.data.WishRegisteredItem
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

// ---------------------------------------------------------------------------
// State
// ---------------------------------------------------------------------------

data class TimetableUiState(
    val semesters: List<Semester> = emptyList(),
    val selected: Semester? = null,
    val data: TimetableData? = null,
    val selectedWeek: Int = 0,
    val viewMode: TimetableMode = TimetableMode.WEEK,
    /** Ngày thứ 2 của tuần mà dữ liệu TKB đang hiển thị thuộc về. */
    val cacheWeekKey: String? = null,
    val semesterData: TimetableData? = null,
    val loadingSemester: Boolean = false,
    val semesterError: String? = null,
    val loading: Boolean = false,
    val loadingData: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false
) {
    val week: TimetableWeek?
        get() = data?.weeks?.getOrNull(selectedWeek)
}

data class ExamUiState(
    val semesters: List<Semester> = emptyList(),
    val selected: Semester? = null,
    val midterm: Boolean = false,
    val data: ExamSchedule? = null,
    val loading: Boolean = false,
    val loadingData: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false
)

data class TuitionUiState(
    val semesters: List<Semester> = emptyList(),
    val selected: Semester? = null,
    val summary: TuitionSummary? = null,
    val detail: TuitionDetail? = null,
    val loading: Boolean = false,
    val loadingDetail: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
    // Thanh toán
    val paymentDialogVisible: Boolean = false,
    val loadingBills: Boolean = false,
    val bills: TuitionBills? = null,
    val banks: List<BankOption> = emptyList(),
    val billsError: String? = null,
    val paying: Boolean = false,
    val paymentError: String? = null,
    val paymentUrl: String? = null
) {
    val isAllSemesters: Boolean get() = selected?.hocKy == ALL_SEMESTERS_KEY

    companion object {
        const val ALL_SEMESTERS_KEY = "0"
    }
}

sealed interface InvoiceEvent {
    data class OpenPdf(val file: File) : InvoiceEvent
    data class OpenUrl(val url: String) : InvoiceEvent
}

data class InvoicesUiState(
    val semesters: List<Semester> = emptyList(),
    val selected: Semester? = null,
    val query: String = "",
    val items: List<InvoiceItem> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val provider: InvoiceProvider = InvoiceProvider.UNKNOWN,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val downloadingId: String? = null,
    val message: String? = null,
    val event: InvoiceEvent? = null
) {
    val canLoadMore: Boolean get() = items.isNotEmpty() && items.size < total
}

data class GradesUiState(
    val result: GradesResult? = null,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false
)

data class PendingRegistration(
    val idToHoc: JsonElement,
    val register: Boolean,
    val subjectLabel: String,
    val serverMessage: String?,
    val success: Boolean = true,
    val errorMessage: String? = null
)

data class RegistrationUiState(
    val data: RegistrationData? = null,
    val registered: List<RegisteredCourse> = emptyList(),
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
    val submittingId: String? = null,
    val pendingConfirm: PendingRegistration? = null,
    val message: String? = null,
    val messageIsError: Boolean = false
)

enum class CertificateFileKind { MINH_CHUNG, THANH_TOAN }

data class CertificateUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    /** null = chưa kiểm tra, true = đủ điều kiện, false = bị chặn. */
    val allowed: Boolean? = null,
    val blockedMessage: String? = null,
    val error: String? = null,
    val types: List<CertificateType> = emptyList(),
    val isShowGhiChuGcn: Boolean = false,
    val isThuPhiVangLai: Boolean = false,
    val registrations: List<CertificateRegistration> = emptyList(),
    val showDonViXuLy: Boolean = false,
    val tenNhhk: String? = null,
    val semesters: List<Semester> = emptyList(),
    // Form đăng ký mới
    val selectedTypeId: String? = null,
    val reason: String = "",
    val extraAnswers: Map<Int, String> = emptyMap(),
    val soLuongBangDiem: String = "",
    val tuHocKy: Semester? = null,
    val denHocKy: Semester? = null,
    val soTienDeNghi: String = "",
    val nganHang: String = "",
    val chiNhanh: String = "",
    val soTaiKhoan: String = "",
    val tenChuTaiKhoan: String = "",
    val paymentMethod: String = "direct",
    val filenameMinhChung: String? = null,
    val fileMinhChungBase64: String? = null,
    val filenameThanhToan: String? = null,
    val fileThanhToanBase64: String? = null,
    val filenameThongTin: String? = null,
    val fileThongTinBase64: String? = null,
    val guideLoading: Boolean = false,
    val guide: CertificateGuide? = null,
    val formError: String? = null,
    val submitting: Boolean = false,
    val deletingId: String? = null,
    val pendingDelete: CertificateRegistration? = null,
    val message: String? = null,
    val messageIsError: Boolean = false
) {
    val selectedType: CertificateType?
        get() = selectedTypeId?.let { id -> types.firstOrNull { it.idGiayCn == id } }

    val bangDiemQuantity: Int
        get() = soLuongBangDiem.toIntOrNull()?.coerceIn(1, 10) ?: 1

    /** Lệ phí dự kiến theo công thức web: (đơn giá + tiền thuế) × số lượng bảng điểm. */
    val estimatedFee: Double
        get() {
            val type = selectedType ?: return 0.0
            val quantity = if (type.isBangDiem) bangDiemQuantity else 1
            return (type.unitFee + type.taxAmount) * quantity
        }

    val isOnlinePayment: Boolean
        get() = selectedType?.requiresBankInfo == true && paymentMethod == "online"
}

data class KtxUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val selectedTab: KtxTab = KtxTab.STATUS,
    val checkResult: vn.edu.dhcnthainguyen.data.KtxCheckRegistration? = null,
    val rooms: List<vn.edu.dhcnthainguyen.data.KtxRoomBlock> = emptyList(),
    val selectedRoom: vn.edu.dhcnthainguyen.data.KtxRoom? = null,
    val registered: List<vn.edu.dhcnthainguyen.data.KtxRegistration> = emptyList(),
    val submitting: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false
)

data class AttendanceUiState(
    val semesters: List<Semester> = emptyList(),
    val selected: Semester? = null,
    val data: AttendanceData? = null,
    val loading: Boolean = false,
    val loadingData: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false
)

data class TrainingUiState(
    val semesters: List<Semester> = emptyList(),
    val selected: Semester? = null,
    val evaluation: TrainingEvaluation? = null,
    val scoreInputs: Map<String, String> = emptyMap(),
    val ghiChuSv: String = "",
    val loading: Boolean = false,
    val loadingData: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false
)

data class GraduationUiState(
    val tab: GraduationTab = GraduationTab.GRADUATION,
    val results: Map<GraduationTab, GraduationResult> = emptyMap(),
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null
)

// ---------------------------------------------------------------------------
// ViewModel
// ---------------------------------------------------------------------------

data class CurriculumUiState(
    val loading: Boolean = false,
    val loadingData: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val options: List<CurriculumOption> = emptyList(),
    val selected: CurriculumOption? = null,
    val data: CurriculumData? = null
)

data class PrerequisiteUiState(
    val loading: Boolean = false,
    val loadingData: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val types: List<CurriculumOption> = emptyList(),
    val selected: CurriculumOption? = null,
    val data: PrerequisiteData? = null
)

class FeaturesViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DhcnApp
    private val repository get() = app.repository

    private val _timetable = MutableStateFlow(TimetableUiState())
    val timetable: StateFlow<TimetableUiState> = _timetable.asStateFlow()

    private val _exams = MutableStateFlow(ExamUiState())
    val exams: StateFlow<ExamUiState> = _exams.asStateFlow()

    private val _tuition = MutableStateFlow(TuitionUiState())
    val tuition: StateFlow<TuitionUiState> = _tuition.asStateFlow()

    private val _invoices = MutableStateFlow(InvoicesUiState())
    val invoices: StateFlow<InvoicesUiState> = _invoices.asStateFlow()

    private val _grades = MutableStateFlow(GradesUiState())
    val grades: StateFlow<GradesUiState> = _grades.asStateFlow()

    private val _registration = MutableStateFlow(RegistrationUiState())
    val registration: StateFlow<RegistrationUiState> = _registration.asStateFlow()

    private val _certificates = MutableStateFlow(CertificateUiState())
    val certificates: StateFlow<CertificateUiState> = _certificates.asStateFlow()

    private val _ktx = MutableStateFlow(KtxUiState())
    val ktx: StateFlow<KtxUiState> = _ktx.asStateFlow()

    private val _attendance = MutableStateFlow(AttendanceUiState())
    val attendance: StateFlow<AttendanceUiState> = _attendance.asStateFlow()

    private val _training = MutableStateFlow(TrainingUiState())
    val training: StateFlow<TrainingUiState> = _training.asStateFlow()

    private val _graduation = MutableStateFlow(GraduationUiState())
    val graduation: StateFlow<GraduationUiState> = _graduation.asStateFlow()

    private val _curriculum = MutableStateFlow(CurriculumUiState())
    val curriculum: StateFlow<CurriculumUiState> = _curriculum.asStateFlow()

    private val _prerequisites = MutableStateFlow(PrerequisiteUiState())
    val prerequisites: StateFlow<PrerequisiteUiState> = _prerequisites.asStateFlow()

    private val _wish = MutableStateFlow(WishRegistrationUiState())
    val wish: StateFlow<WishRegistrationUiState> = _wish.asStateFlow()

    private val _paymentReceipts = MutableStateFlow(PaymentReceiptsUiState())
    val paymentReceipts: StateFlow<PaymentReceiptsUiState> = _paymentReceipts.asStateFlow()

    private val _feedback = MutableStateFlow(FeedbackUiState())
    val feedback: StateFlow<FeedbackUiState> = _feedback.asStateFlow()

    private val _healthInsurance = MutableStateFlow(HealthInsuranceUiState())
    val healthInsurance: StateFlow<HealthInsuranceUiState> = _healthInsurance.asStateFlow()

    private val _profile = MutableStateFlow(ProfileUiState())
    val profile: StateFlow<ProfileUiState> = _profile.asStateFlow()

    private val _survey = MutableStateFlow(SurveyUiState())
    val survey: StateFlow<SurveyUiState> = _survey.asStateFlow()

    /** Tệp PDF cần mở từ các màn hình khác (phiếu nộp tiền...), MainActivity sẽ xử lý. */
    private val _externalPdf = MutableStateFlow<File?>(null)
    val externalPdf: StateFlow<File?> = _externalPdf.asStateFlow()

    /** Thông báo phiên hết hạn / cần OTP để MainActivity đưa người dùng về màn đăng nhập. */
    private val _sessionLost = MutableStateFlow<String?>(null)
    val sessionLost: StateFlow<String?> = _sessionLost.asStateFlow()

    fun clearSessionLost() {
        _sessionLost.value = null
    }

    fun resetAll() {
        _timetable.value = TimetableUiState()
        _exams.value = ExamUiState()
        _tuition.value = TuitionUiState()
        _invoices.value = InvoicesUiState()
        _grades.value = GradesUiState()
        _registration.value = RegistrationUiState()
        _certificates.value = CertificateUiState()
        _ktx.value = KtxUiState()
        _attendance.value = AttendanceUiState()
        _training.value = TrainingUiState()
        _graduation.value = GraduationUiState()
        _curriculum.value = CurriculumUiState()
        _prerequisites.value = PrerequisiteUiState()
        _wish.value = WishRegistrationUiState()
        _paymentReceipts.value = PaymentReceiptsUiState()
        _feedback.value = FeedbackUiState()
        _healthInsurance.value = HealthInsuranceUiState()
        _profile.value = ProfileUiState()
        _survey.value = SurveyUiState()
        _externalPdf.value = null
        _sessionLost.value = null
    }

    fun consumeExternalPdf() {
        _externalPdf.value = null
    }

    // ---------------------------------------------------------------------
    // Thời khóa biểu
    // ---------------------------------------------------------------------

    fun loadTimetableIfNeeded() {
        val state = _timetable.value
        if (state.loading || state.loadingData) return
        if (state.loaded) {
            val currentWeek = TimetableWeekPolicy.weekKey(LocalDate.now())
            if (state.cacheWeekKey == null || state.cacheWeekKey == currentWeek) return
            // Sang tuần mới (thứ 2): bỏ dữ liệu tuần trước rồi nạp/tải lại tuần này.
            val mode = state.viewMode
            _timetable.value = TimetableUiState(viewMode = mode)
            restoreTimetableCache()
            reloadTimetable()
            return
        }
        restoreTimetableCache()
        reloadTimetable()
    }

    /** Nạp TKB tuần hiện tại đã cache để hiển thị ngay / xem khi không có mạng. */
    private fun restoreTimetableCache(): Boolean {
        val cache = repository.readCachedTimetable() ?: return false
        val data = cache.data ?: return false
        val semester = cache.selected ?: return false
        _timetable.update { state ->
            if (state.data != null) return@update state
            state.copy(
                semesters = cache.semesters.ifEmpty { state.semesters },
                selected = semester,
                data = data,
                selectedWeek = pickCurrentWeek(data.weeks),
                cacheWeekKey = cache.weekKey,
                semesterData = cache.semesterData,
                loading = false,
                loadingData = false,
                loadingSemester = false,
                semesterError = null,
                loaded = true,
                error = null
            )
        }
        return _timetable.value.data != null
    }

    fun reloadTimetable() {
        val state = _timetable.value
        if (state.loading || state.loadingData) return
        val hasCache = state.data != null
        _timetable.update {
            if (hasCache) it.copy(loading = false, loadingData = true, error = null)
            else it.copy(loading = true, loadingData = false, error = null)
        }
        launchCatching("timetableSemesters", onError = { msg ->
            _timetable.update { it.copy(loading = false, loadingData = false, error = msg) }
        }) {
            val semesters = repository.getTimetableSemesters()
            val selected = _timetable.value.selected?.takeIf { old -> semesters.any { it.hocKy == old.hocKy } }
                ?: semesters.firstOrNull()
            if (selected == null) {
                repository.clearCachedTimetable()
                _timetable.update {
                    it.copy(
                        semesters = emptyList(),
                        selected = null,
                        data = null,
                        semesterData = null,
                        loading = false,
                        loadingData = false,
                        loadingSemester = false,
                        loaded = true,
                        error = null,
                        semesterError = null
                    )
                }
                return@launchCatching
            }
            val sameSemester = _timetable.value.selected?.hocKy == selected.hocKy
            _timetable.update {
                it.copy(
                    semesters = semesters,
                    selected = selected,
                    loading = false,
                    loadingData = true,
                    // Giữ dữ liệu cache nếu vẫn cùng học kỳ; khác kỳ thì xoá để không hiển thị sai.
                    data = if (sameSemester) it.data else null,
                    semesterData = if (sameSemester) it.semesterData else null,
                    loadingSemester = false,
                    semesterError = null
                )
            }
            fetchTimetable(selected)
        }
    }

    fun selectTimetableSemester(semester: Semester) {
        val state = _timetable.value
        if (state.selected?.hocKy == semester.hocKy && state.data != null) return
        if (state.loadingData) return
        val sameSemester = state.selected?.hocKy == semester.hocKy
        _timetable.update {
            it.copy(
                selected = semester,
                loadingData = true,
                error = null,
                selectedWeek = 0,
                data = if (sameSemester) it.data else null,
                semesterData = if (sameSemester) it.semesterData else null,
                loadingSemester = false,
                semesterError = null
            )
        }
        launchCatching("timetable", onError = { msg ->
            _timetable.update { it.copy(loadingData = false, error = msg) }
        }) {
            fetchTimetable(semester)
        }
    }

    fun refreshTimetable() {
        val state = _timetable.value
        val semester = state.selected ?: return reloadTimetable()
        if (state.loadingData) return
        _timetable.update { it.copy(loadingData = true, error = null) }
        launchCatching("timetable", onError = { msg ->
            _timetable.update { it.copy(loadingData = false, error = msg) }
        }) {
            fetchTimetable(semester)
        }
    }

    private suspend fun fetchTimetable(semester: Semester) {
        val data = repository.getTimetable(semester)
        val weekKey = TimetableWeekPolicy.weekKey(LocalDate.now())
        _timetable.update { state ->
            if (state.selected?.hocKy != semester.hocKy) return@update state
            state.copy(
                data = data,
                selectedWeek = pickCurrentWeek(data.weeks),
                cacheWeekKey = weekKey,
                loading = false,
                loadingData = false,
                loaded = true,
                error = null
            )
        }
        val current = _timetable.value
        if (current.selected?.hocKy == semester.hocKy && current.data != null) {
            repository.cacheTimetable(
                semesters = current.semesters,
                semester = semester,
                data = current.data,
                semesterData = current.semesterData
            )
        }
        if (current.viewMode == TimetableMode.SEMESTER) {
            loadTimetableSemester(semester)
        }
    }

    fun selectTimetableMode(mode: TimetableMode) {
        _timetable.update { it.copy(viewMode = mode) }
        if (mode == TimetableMode.SEMESTER) {
            val semester = _timetable.value.selected ?: return
            if (_timetable.value.semesterData == null && !_timetable.value.loadingSemester) {
                loadTimetableSemester(semester)
            }
        }
    }

    fun reloadTimetableSemester() {
        val semester = _timetable.value.selected ?: return
        if (_timetable.value.loadingSemester) return
        loadTimetableSemester(semester)
    }

    private fun loadTimetableSemester(semester: Semester) {
        if (_timetable.value.loadingSemester) return
        _timetable.update { it.copy(loadingSemester = true, semesterError = null) }
        launchCatching("timetableSemester", onError = { msg ->
            _timetable.update {
                if (it.selected?.hocKy != semester.hocKy) it
                else it.copy(loadingSemester = false, semesterError = msg)
            }
        }) {
            val data = repository.getTimetableSemester(semester)
            _timetable.update { state ->
                if (state.selected?.hocKy != semester.hocKy) state
                else state.copy(
                    semesterData = data,
                    loadingSemester = false,
                    semesterError = null
                )
            }
            val current = _timetable.value
            if (current.selected?.hocKy == semester.hocKy && current.data != null) {
                repository.cacheTimetable(
                    semesters = current.semesters,
                    semester = semester,
                    data = current.data,
                    semesterData = current.semesterData
                )
            }
        }
    }

    fun selectTimetableWeek(index: Int) {
        _timetable.update { state ->
            if (index !in state.data?.weeks.orEmpty().indices) state else state.copy(selectedWeek = index)
        }
    }

    private fun pickCurrentWeek(weeks: List<TimetableWeek>): Int {
        if (weeks.isEmpty()) return 0
        val today = LocalDate.now()
        val current = weeks.indexOfFirst { week ->
            val start = parseDate(week.ngayBatDau)
            val end = parseDate(week.ngayKetThuc)
            start != null && end != null && !today.isBefore(start) && !today.isAfter(end)
        }
        if (current >= 0) return current
        val withItems = weeks.indexOfFirst { it.items.isNotEmpty() }
        return if (withItems >= 0) withItems else 0
    }

    // ---------------------------------------------------------------------
    // Lịch thi
    // ---------------------------------------------------------------------

    fun loadExamsIfNeeded() {
        val state = _exams.value
        if (state.loaded || state.loading || state.loadingData) return
        restoreExamsCache()
        reloadExams()
    }

    /** Nạp lịch thi đã cache để hiển thị ngay / xem khi không có mạng. */
    private fun restoreExamsCache(): Boolean {
        val cache = repository.readCachedExams() ?: return false
        val data = cache.data ?: return false
        val semester = cache.selected ?: return false
        _exams.update { state ->
            if (state.data != null) return@update state
            state.copy(
                semesters = cache.semesters.ifEmpty { state.semesters },
                selected = semester,
                midterm = cache.midterm,
                data = data,
                loading = false,
                loadingData = false,
                loaded = true,
                error = null
            )
        }
        return _exams.value.data != null
    }

    fun reloadExams() {
        val state = _exams.value
        if (state.loading || state.loadingData) return
        val hasData = state.data != null
        _exams.update {
            if (hasData) it.copy(loading = false, loadingData = true, error = null)
            else it.copy(loading = true, loadingData = false, error = null)
        }
        launchCatching("examSemesters", onError = { msg ->
            _exams.update { it.copy(loading = false, loadingData = false, error = msg) }
        }) {
            val semesters = repository.getExamSemesters()
            val selected = _exams.value.selected?.takeIf { old -> semesters.any { it.hocKy == old.hocKy } }
                ?: semesters.firstOrNull()
            if (selected == null) {
                _exams.update {
                    it.copy(
                        semesters = emptyList(),
                        selected = null,
                        data = null,
                        loading = false,
                        loadingData = false,
                        loaded = true,
                        error = null
                    )
                }
                return@launchCatching
            }
            val sameSelection = _exams.value.selected?.hocKy == selected.hocKy
            _exams.update {
                it.copy(
                    semesters = semesters,
                    selected = selected,
                    loading = false,
                    loadingData = true,
                    // Giữ dữ liệu cache nếu vẫn cùng học kỳ và loại thi.
                    data = if (sameSelection) it.data else null
                )
            }
            fetchExams(selected, _exams.value.midterm)
        }
    }

    fun selectExamSemester(semester: Semester) {
        val state = _exams.value
        if (state.selected?.hocKy == semester.hocKy && state.data != null) return
        if (state.loadingData) return
        val sameSemester = state.selected?.hocKy == semester.hocKy
        _exams.update {
            it.copy(
                selected = semester,
                data = if (sameSemester) it.data else null,
                loadingData = true,
                error = null
            )
        }
        launchCatching("exams", onError = { msg ->
            _exams.update { it.copy(loadingData = false, error = msg) }
        }) {
            fetchExams(semester, _exams.value.midterm)
        }
    }

    fun setExamMidterm(midterm: Boolean) {
        val state = _exams.value
        if (state.midterm == midterm) return
        val semester = state.selected
        _exams.update { it.copy(midterm = midterm, data = null) }
        if (semester == null) return
        if (state.loadingData) return
        _exams.update { it.copy(loadingData = true, error = null) }
        launchCatching("exams", onError = { msg ->
            _exams.update { it.copy(loadingData = false, error = msg) }
        }) {
            fetchExams(semester, midterm)
        }
    }

    fun refreshExams() {
        val state = _exams.value
        val semester = state.selected ?: return reloadExams()
        if (state.loadingData) return
        _exams.update { it.copy(loadingData = true, error = null) }
        launchCatching("exams", onError = { msg ->
            _exams.update { it.copy(loadingData = false, error = msg) }
        }) {
            fetchExams(semester, _exams.value.midterm)
        }
    }

    private suspend fun fetchExams(semester: Semester, midterm: Boolean) {
        val data = repository.getExamSchedule(semester, midterm)
        _exams.update { state ->
            if (state.selected?.hocKy != semester.hocKy || state.midterm != midterm) return@update state
            state.copy(
                data = data,
                loading = false,
                loadingData = false,
                loaded = true,
                error = null
            )
        }
        val current = _exams.value
        if (current.selected?.hocKy == semester.hocKy && current.midterm == midterm) {
            repository.cacheExams(
                semesters = current.semesters,
                selected = semester,
                midterm = midterm,
                data = data
            )
            // Tự thêm nhắc lịch thi trước 1 ngày nếu người dùng đã bật đồng bộ lịch.
            withContext(Dispatchers.IO) {
                runCatching { app.calendarReminders.syncExams(data) }
            }
        }
    }

    // ---------------------------------------------------------------------
    // Học phí
    // ---------------------------------------------------------------------

    fun loadTuitionIfNeeded() {
        val state = _tuition.value
        if (state.loaded || state.loading || state.loadingDetail) return
        reloadTuition()
    }

    fun reloadTuition() {
        if (_tuition.value.loading || _tuition.value.loadingDetail) return
        _tuition.update { it.copy(loading = true, error = null) }
        launchCatching("tuition", onError = { msg ->
            _tuition.update { it.copy(loading = false, loadingDetail = false, error = msg) }
        }) {
            val apiSemesters = repository.getTuitionSemesters()
            val allSemester = Semester(
                hocKy = TuitionUiState.ALL_SEMESTERS_KEY,
                tenHocKy = "Tất cả học kỳ",
                rawHocKy = JsonPrimitive(0)
            )
            val semesters = listOf(allSemester) + apiSemesters
            val previous = _tuition.value.selected
            val selected = semesters.firstOrNull { it.hocKy == previous?.hocKy } ?: allSemester
            _tuition.update { it.copy(semesters = semesters, selected = selected) }
            if (selected.hocKy == TuitionUiState.ALL_SEMESTERS_KEY) {
                val summary = repository.getTuitionSummary()
                _tuition.update {
                    it.copy(
                        summary = summary,
                        detail = null,
                        loading = false,
                        loadingDetail = false,
                        loaded = true,
                        error = null
                    )
                }
            } else {
                val detail = repository.getTuitionDetail(selected)
                _tuition.update {
                    it.copy(
                        summary = null,
                        detail = detail,
                        loading = false,
                        loadingDetail = false,
                        loaded = true,
                        error = null
                    )
                }
            }
        }
    }

    fun selectTuitionSemester(semester: Semester) {
        val state = _tuition.value
        if (state.selected?.hocKy == semester.hocKy) return
        if (state.loading || state.loadingDetail) return
        _tuition.update { it.copy(selected = semester, error = null) }
        if (semester.hocKy == TuitionUiState.ALL_SEMESTERS_KEY) {
            if (state.summary != null) {
                _tuition.update { it.copy(detail = null) }
                return
            }
            _tuition.update { it.copy(loadingDetail = true, detail = null) }
            launchCatching("tuitionSummary", onError = { msg ->
                _tuition.update { it.copy(loadingDetail = false, error = msg) }
            }) {
                val summary = repository.getTuitionSummary()
                _tuition.update { st ->
                    if (st.selected?.hocKy != TuitionUiState.ALL_SEMESTERS_KEY) return@update st
                    st.copy(summary = summary, detail = null, loadingDetail = false, loaded = true, error = null)
                }
            }
            return
        }
        _tuition.update { it.copy(loadingDetail = true, detail = null) }
        launchCatching("tuitionDetail", onError = { msg ->
            _tuition.update { it.copy(loadingDetail = false, error = msg) }
        }) {
            val detail = repository.getTuitionDetail(semester)
            _tuition.update { st ->
                if (st.selected?.hocKy != semester.hocKy) return@update st
                st.copy(detail = detail, loadingDetail = false, loaded = true, error = null)
            }
        }
    }

    fun refreshTuition() {
        val state = _tuition.value
        if (state.loading || state.loadingDetail) return
        val selected = state.selected ?: return reloadTuition()
        _tuition.update { it.copy(loadingDetail = true, error = null) }
        launchCatching("tuition", onError = { msg ->
            _tuition.update { it.copy(loadingDetail = false, error = msg) }
        }) {
            if (selected.hocKy == TuitionUiState.ALL_SEMESTERS_KEY) {
                val summary = repository.getTuitionSummary()
                _tuition.update { st ->
                    st.copy(
                        summary = summary,
                        detail = null,
                        loading = false,
                        loadingDetail = false,
                        loaded = true,
                        error = null
                    )
                }
            } else {
                val detail = repository.getTuitionDetail(selected)
                _tuition.update { st ->
                    st.copy(
                        detail = detail,
                        loading = false,
                        loadingDetail = false,
                        loaded = true,
                        error = null
                    )
                }
            }
        }
    }

    fun openPaymentDialog() {
        if (_tuition.value.paymentDialogVisible) return
        _tuition.update {
            it.copy(
                paymentDialogVisible = true,
                loadingBills = true,
                billsError = null,
                paymentError = null
            )
        }
        launchCatching("tuitionBills", onError = { msg ->
            _tuition.update { it.copy(loadingBills = false, billsError = msg) }
        }) {
            val bills = repository.getTuitionBills()
            val banks = runCatching { repository.getBanks() }.getOrDefault(emptyList())
            _tuition.update {
                it.copy(
                    bills = bills,
                    banks = banks,
                    loadingBills = false,
                    billsError = null
                )
            }
        }
    }

    fun closePaymentDialog() {
        if (_tuition.value.paying) return
        _tuition.update {
            it.copy(
                paymentDialogVisible = false,
                paymentError = null,
                billsError = null,
                bills = null,
                banks = emptyList()
            )
        }
    }

    fun payBill(bill: TuitionBill, bankId: String, amount: Double? = null) {
        val state = _tuition.value
        if (state.paying) return
        if (bankId.isBlank() && state.banks.isNotEmpty()) {
            _tuition.update { it.copy(paymentError = "Vui lòng chọn ngân hàng thanh toán.") }
            return
        }
        _tuition.update { it.copy(paying = true, paymentError = null) }
        launchCatching("createPayment", onError = { msg ->
            _tuition.update { it.copy(paying = false, paymentError = msg) }
        }) {
            val url = repository.createTuitionPayment(bill, bankId, amount)
            _tuition.update {
                it.copy(
                    paying = false,
                    paymentUrl = url,
                    paymentDialogVisible = false
                )
            }
        }
    }

    fun consumePaymentUrl() {
        _tuition.update { it.copy(paymentUrl = null) }
    }

    fun dismissPaymentError() {
        _tuition.update { it.copy(paymentError = null) }
    }

    fun reportPaymentError(message: String) {
        _tuition.update { it.copy(paymentError = message) }
    }

    fun retryTuitionBills() {
        val state = _tuition.value
        if (state.loadingBills || !state.paymentDialogVisible) return
        _tuition.update { it.copy(loadingBills = true, billsError = null, paymentError = null) }
        launchCatching("tuitionBills", onError = { msg ->
            _tuition.update { it.copy(loadingBills = false, billsError = msg) }
        }) {
            val bills = repository.getTuitionBills()
            val banks = runCatching { repository.getBanks() }.getOrDefault(emptyList())
            _tuition.update {
                it.copy(bills = bills, banks = banks, loadingBills = false, billsError = null)
            }
        }
    }

    fun dismissBillsError() {
        _tuition.update { it.copy(billsError = null) }
    }

    // ---------------------------------------------------------------------
    // Hóa đơn điện tử
    // ---------------------------------------------------------------------

    fun loadInvoicesIfNeeded() {
        val state = _invoices.value
        if (state.loaded || state.loading || state.refreshing) return
        reloadInvoices()
    }

    fun reloadInvoices() {
        val state = _invoices.value
        if (state.loading || state.refreshing) return
        _invoices.update { it.copy(loading = true, error = null, message = null) }
        launchCatching("invoiceSemesters", onError = { msg ->
            _invoices.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val apiSemesters = repository.getInvoiceSemesters()
            val allSemester = Semester(
                hocKy = TuitionUiState.ALL_SEMESTERS_KEY,
                tenHocKy = "Tất cả học kỳ",
                rawHocKy = JsonPrimitive(0)
            )
            val semesters = if (apiSemesters.isEmpty()) listOf(allSemester) else apiSemesters
            val previous = _invoices.value.selected
            val selected = semesters.firstOrNull { it.hocKy == previous?.hocKy }
                ?: semesters.firstOrNull { it.hocKy == TuitionUiState.ALL_SEMESTERS_KEY }
                ?: semesters.first()
            _invoices.update {
                it.copy(semesters = semesters, selected = selected, page = 1)
            }
            fetchInvoicePage(selected, _invoices.value.query, page = 1, append = false)
        }
    }

    fun selectInvoiceSemester(semester: Semester) {
        val state = _invoices.value
        if (state.selected?.hocKy == semester.hocKy) return
        if (state.loading || state.refreshing || state.loadingMore) return
        _invoices.update {
            it.copy(selected = semester, loading = true, error = null, message = null, page = 1)
        }
        launchCatching("invoices", onError = { msg ->
            _invoices.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            fetchInvoicePage(semester, _invoices.value.query, page = 1, append = false)
        }
    }

    fun searchInvoices(query: String) {
        val state = _invoices.value
        if (state.loading || state.refreshing) return
        val semester = state.selected ?: return reloadInvoices()
        _invoices.update {
            it.copy(query = query.trim(), loading = true, error = null, message = null, page = 1)
        }
        launchCatching("invoices", onError = { msg ->
            _invoices.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            fetchInvoicePage(semester, _invoices.value.query, page = 1, append = false)
        }
        return
    }

    fun refreshInvoices() {
        val state = _invoices.value
        if (state.loading || state.refreshing) return
        val semester = state.selected ?: return reloadInvoices()
        if (state.items.isEmpty()) {
            _invoices.update { it.copy(loading = true, error = null, message = null) }
        } else {
            _invoices.update { it.copy(refreshing = true, error = null, message = null) }
        }
        launchCatching("invoices", onError = { msg ->
            _invoices.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            fetchInvoicePage(semester, state.query, page = 1, append = false)
        }
    }

    fun loadMoreInvoices() {
        val state = _invoices.value
        if (state.loading || state.refreshing || state.loadingMore || !state.canLoadMore) return
        val semester = state.selected ?: return
        val nextPage = state.page + 1
        _invoices.update { it.copy(loadingMore = true, error = null) }
        launchCatching("invoices", onError = { msg ->
            _invoices.update { it.copy(loadingMore = false, error = msg) }
        }) {
            fetchInvoicePage(semester, state.query, page = nextPage, append = true)
        }
    }

    private suspend fun fetchInvoicePage(
        semester: Semester,
        query: String,
        page: Int,
        append: Boolean
    ) {
        val result: InvoicePage = repository.getInvoices(semester, query, page)
        _invoices.update { state ->
            if (state.selected?.hocKy != semester.hocKy && !append) return@update state
            val merged = if (append) {
                (state.items + result.items).distinctBy { it.idPhieuThu ?: "${it.soHoaDon}-${it.codeHoaDon}" }
            } else {
                result.items
            }
            state.copy(
                items = merged,
                total = maxOf(result.totalItems, merged.size),
                provider = if (result.provider != InvoiceProvider.UNKNOWN) result.provider else state.provider,
                page = page,
                loading = false,
                refreshing = false,
                loadingMore = false,
                loaded = true,
                error = null
            )
        }
    }

    fun downloadInvoice(item: InvoiceItem) {
        val state = _invoices.value
        if (state.downloadingId != null) return
        val key = item.idPhieuThu ?: item.soHoaDon ?: item.codeHoaDon ?: "hd"
        _invoices.update { it.copy(downloadingId = key, message = null) }
        launchCatching("downloadInvoice", onError = { msg ->
            _invoices.update { it.copy(downloadingId = null, message = msg) }
        }) {
            val download = repository.downloadInvoice(item, _invoices.value.provider)
            when (download) {
                is InvoiceDownload.OpenUrl -> {
                    _invoices.update { it.copy(downloadingId = null, event = InvoiceEvent.OpenUrl(download.url)) }
                }
                is InvoiceDownload.Pdf -> {
                    val file = withContext(Dispatchers.IO) {
                        val dir = File(app.cacheDir, "invoices").apply { mkdirs() }
                        val target = File(dir, download.fileName)
                        target.writeBytes(download.bytes)
                        target
                    }
                    _invoices.update { it.copy(downloadingId = null, event = InvoiceEvent.OpenPdf(file)) }
                }
            }
        }
    }

    fun consumeInvoiceEvent() {
        _invoices.update { it.copy(event = null) }
    }

    fun dismissInvoiceMessage() {
        _invoices.update { it.copy(message = null) }
    }

    fun reportInvoiceMessage(message: String) {
        _invoices.update { it.copy(message = message) }
    }

    // ---------------------------------------------------------------------
    // Điểm
    // ---------------------------------------------------------------------

    fun loadGradesIfNeeded() {
        val state = _grades.value
        if (state.loaded || state.loading || state.refreshing) return
        reloadGrades()
    }

    fun reloadGrades() {
        val state = _grades.value
        if (state.loading || state.refreshing) return
        _grades.update { it.copy(loading = state.result == null, refreshing = state.result != null, error = null) }
        launchCatching("grades", onError = { msg ->
            _grades.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val result = repository.getGrades()
            _grades.update {
                it.copy(
                    result = result,
                    loading = false,
                    refreshing = false,
                    loaded = true,
                    error = null
                )
            }
        }
    }

    fun refreshGrades() = reloadGrades()

    // ---------------------------------------------------------------------
    // Đăng ký môn học
    // ---------------------------------------------------------------------

    fun loadRegistrationIfNeeded() {
        val state = _registration.value
        if (state.loaded || state.loading || state.refreshing) return
        reloadRegistration()
    }

    fun reloadRegistration() {
        val state = _registration.value
        if (state.loading || state.refreshing) return
        _registration.update {
            it.copy(
                loading = it.data == null,
                refreshing = it.data != null,
                error = null
            )
        }
        launchCatching("registration", onError = { msg ->
            _registration.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            fetchRegistration()
        }
    }

    private suspend fun fetchRegistration(silent: Boolean = false) {
        val data = repository.getRegistrationData()
        val registered = repository.getRegisteredCourses()
        _registration.update { state ->
            state.copy(
                data = data,
                registered = registered,
                loading = false,
                refreshing = false,
                loaded = true,
                error = null
            )
        }
    }

    /** Đăng ký một nhóm tổ học phần. */
    fun register(group: RegistrationGroup) {
        if (_registration.value.submittingId != null) return
        val id = group.requestId
        submitRegistration(
            id = id,
            register = true,
            submittingKey = registrationGroupKey(group),
            label = "${group.subjectName}${group.nhomTo?.let { " - nhóm $it" }.orEmpty()}"
        )
    }

    /** Huỷ một nhóm tổ đang ở trạng thái đã đăng ký (trong danh sách nhóm tổ). */
    fun cancelGroup(group: RegistrationGroup) {
        if (_registration.value.submittingId != null) return
        submitRegistration(
            id = group.requestId,
            register = false,
            submittingKey = registrationGroupKey(group),
            label = "${group.subjectName}${group.nhomTo?.let { " - nhóm $it" }.orEmpty()}"
        )
    }

    /** Huỷ đăng ký một môn đã đăng ký. */
    fun cancel(course: RegisteredCourse) {
        if (_registration.value.submittingId != null) return
        submitRegistration(
            id = course.requestId,
            register = false,
            submittingKey = registeredCourseKey(course),
            label = "${course.subjectName}${course.nhomTo?.let { " - nhóm $it" }.orEmpty()}"
        )
    }

    private fun submitRegistration(
        id: JsonElement,
        register: Boolean,
        submittingKey: String,
        label: String
    ) {
        _registration.update {
            it.copy(submittingId = submittingKey, message = null, pendingConfirm = null)
        }
        launchCatching("submitRegistration", onError = { msg ->
            _registration.update {
                it.copy(submittingId = null, message = msg, messageIsError = true)
            }
        }) {
            val result: RegistrationResult = repository.submitRegistration(id, register)
            if (result.needsConfirm) {
                _registration.update {
                    it.copy(
                        submittingId = null,
                        pendingConfirm = PendingRegistration(
                            idToHoc = id,
                            register = register,
                            subjectLabel = label,
                            serverMessage = result.message,
                            success = result.success,
                            errorMessage = result.error
                        )
                    )
                }
                return@launchCatching
            }
            handleRegistrationResult(result, register, label)
        }
    }

    private suspend fun handleRegistrationResult(
        result: RegistrationResult,
        register: Boolean,
        label: String
    ) {
        if (!result.success) {
            _registration.update {
                it.copy(submittingId = null, message = result.error, messageIsError = true)
            }
            return
        }
        val action = if (register) "Đăng ký" else "Huỷ đăng ký"
        val notice = result.message?.takeIf { it.isNotBlank() }
            ?: "$action thành công: $label."
        _registration.update { it.copy(submittingId = null, message = notice, messageIsError = false) }
        // Tải lại danh sách để đồng bộ trạng thái is_dk / môn đã đăng ký.
        launchCatching("refreshRegistration", onError = { msg ->
            _registration.update { it.copy(message = msg, messageIsError = true) }
        }) {
            fetchRegistration(silent = true)
        }
    }

    /**
     * Người dùng xác nhận tiếp tục sau khi server trả `is_choose` (cần xác nhận).
     * Web không gọi lại API: kết quả đã nằm trong response đầu tiên, chỉ cần áp dụng và đồng bộ lại.
     */
    fun confirmPendingRegistration() {
        val pending = _registration.value.pendingConfirm ?: return
        val submittingKey = "${pending.idToHoc}-${pending.subjectLabel}"
        val action = if (pending.register) "Đăng ký" else "Huỷ đăng ký"
        _registration.update {
            it.copy(
                pendingConfirm = null,
                submittingId = submittingKey,
                message = if (pending.success) {
                    "$action thành công: ${pending.subjectLabel}."
                } else {
                    pending.errorMessage ?: pending.serverMessage ?: "Không thực hiện được đăng ký môn học."
                },
                messageIsError = !pending.success
            )
        }
        launchCatching("refreshRegistration", onError = { msg ->
            _registration.update { it.copy(submittingId = null, message = msg, messageIsError = true) }
        }) {
            fetchRegistration(silent = true)
            _registration.update { it.copy(submittingId = null) }
        }
    }

    fun dismissPendingRegistration() {
        // Server đã áp dụng thay đổi ngay trong response kèm is_choose. Nếu người dùng không đồng ý,
        // web gọi lại API với is_checked=false để hoàn tác; ở đây hoàn tác theo chiều ngược lại
        // (đang đăng ký thì huỷ, đang huỷ thì đăng ký lại) rồi đồng bộ lại danh sách.
        val pending = _registration.value.pendingConfirm ?: return
        val submittingKey = "${pending.idToHoc}-${pending.subjectLabel}"
        _registration.update {
            it.copy(
                pendingConfirm = null,
                submittingId = submittingKey,
                message = null,
                messageIsError = false
            )
        }
        launchCatching("rollbackRegistration", onError = { msg ->
            _registration.update { it.copy(submittingId = null, message = msg, messageIsError = true) }
        }) {
            val rollback = repository.submitRegistration(pending.idToHoc, register = !pending.register)
            val error = if (!rollback.success) {
                rollback.error ?: rollback.message ?: "Không hoàn tác được thay đổi đăng ký."
            } else {
                null
            }
            fetchRegistration(silent = true)
            _registration.update {
                it.copy(
                    submittingId = null,
                    message = error ?: "Đã huỷ thay đổi.",
                    messageIsError = error != null
                )
            }
        }
    }

    fun dismissRegistrationMessage() {
        _registration.update { it.copy(message = null, messageIsError = false) }
    }

    // ---------------------------------------------------------------------
    // Đăng ký cấp giấy chứng nhận
    // ---------------------------------------------------------------------

    fun loadCertificatesIfNeeded() {
        val state = _certificates.value
        if (state.loaded || state.loading || state.refreshing) return
        reloadCertificates()
    }

    fun reloadCertificates() {
        val state = _certificates.value
        if (state.loading || state.refreshing) return
        val hasAccess = state.allowed == true
        _certificates.update {
            it.copy(
                loading = !hasAccess,
                refreshing = hasAccess,
                error = null,
                formError = null
            )
        }
        launchCatching("certificates", onError = { msg ->
            _certificates.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val condition = repository.checkCertificateCondition()
            if (!condition.allowed) {
                _certificates.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        loaded = true,
                        allowed = false,
                        blockedMessage = condition.message
                            ?: "Bạn chưa đủ điều kiện đăng ký giấy chứng nhận.",
                        error = null
                    )
                }
                return@launchCatching
            }
            val typeList = repository.getCertificateTypes(-1)
            val registrations = repository.getCertificateRegistrations(-1)
            val semesters = runCatching { repository.getTimetableSemesters() }.getOrDefault(emptyList())
            _certificates.update { current ->
                val updated = current.copy(
                    loading = false,
                    refreshing = false,
                    loaded = true,
                    allowed = true,
                    blockedMessage = null,
                    error = null,
                    types = typeList.types,
                    isShowGhiChuGcn = typeList.isShowGhiChuGcn,
                    isThuPhiVangLai = typeList.isThuPhiVangLai,
                    registrations = registrations.items,
                    showDonViXuLy = registrations.showDonViXuLy,
                    tenNhhk = registrations.tenNhhk,
                    semesters = semesters
                )
                val stillSelected = current.selectedTypeId == null ||
                    updated.types.any { it.idGiayCn == current.selectedTypeId }
                if (stillSelected) updated else updated.withResetCertificateForm()
            }
        }
    }

    fun selectCertificateType(typeId: String) {
        val state = _certificates.value
        if (state.submitting) return
        if (state.selectedTypeId == typeId) return
        val type = state.types.firstOrNull { it.idGiayCn == typeId } ?: return
        _certificates.value = state
            .withResetCertificateForm()
            .copy(
                selectedTypeId = typeId,
                soLuongBangDiem = if (type.isBangDiem) "1" else "",
                guideLoading = !type.maGiayCn.isNullOrBlank()
            )
        val maGcn = type.maGiayCn?.takeIf { it.isNotBlank() } ?: return
        launchCatching("certificateGuide", onError = { _ ->
            _certificates.update { current ->
                if (current.selectedTypeId == typeId) current.copy(guideLoading = false) else current
            }
        }) {
            val guide = repository.getCertificateGuide(maGcn)
            _certificates.update { current ->
                if (current.selectedTypeId != typeId) return@update current
                current.copy(
                    guideLoading = false,
                    guide = guide,
                    filenameThongTin = guide.filename?.takeIf { it.isNotBlank() }
                        ?: current.filenameThongTin,
                    fileThongTinBase64 = guide.base64?.takeIf { it.isNotBlank() }
                        ?: current.fileThongTinBase64
                )
            }
        }
    }

    fun updateCertificateReason(value: String) {
        _certificates.update { it.copy(reason = value, formError = null) }
    }

    fun updateCertificateExtraAnswer(index: Int, value: String) {
        _certificates.update {
            it.copy(extraAnswers = it.extraAnswers + (index to value), formError = null)
        }
    }

    fun updateCertificateBangDiemCount(value: String) {
        val digits = value.filter { it.isDigit() }.take(2)
        _certificates.update { it.copy(soLuongBangDiem = digits, formError = null) }
    }

    fun selectCertificateTuHocKy(semester: Semester) {
        _certificates.update { it.copy(tuHocKy = semester, formError = null) }
    }

    fun selectCertificateDenHocKy(semester: Semester) {
        _certificates.update { it.copy(denHocKy = semester, formError = null) }
    }

    fun updateCertificateSoTienDeNghi(value: String) {
        _certificates.update { it.copy(soTienDeNghi = value, formError = null) }
    }

    fun updateCertificateNganHang(value: String) {
        _certificates.update { it.copy(nganHang = value, formError = null) }
    }

    fun updateCertificateChiNhanh(value: String) {
        _certificates.update { it.copy(chiNhanh = value, formError = null) }
    }

    fun updateCertificateSoTaiKhoan(value: String) {
        _certificates.update { it.copy(soTaiKhoan = value, formError = null) }
    }

    fun updateCertificateTenChuTaiKhoan(value: String) {
        _certificates.update { it.copy(tenChuTaiKhoan = value, formError = null) }
    }

    fun setCertificatePaymentMethod(method: String) {
        if (method != "direct" && method != "online") return
        _certificates.update { state ->
            if (method == "direct") {
                state.copy(
                    paymentMethod = method,
                    soTienDeNghi = "",
                    nganHang = "",
                    chiNhanh = "",
                    soTaiKhoan = "",
                    tenChuTaiKhoan = "",
                    formError = null
                )
            } else {
                state.copy(paymentMethod = method, formError = null)
            }
        }
    }

    fun setCertificateFile(kind: CertificateFileKind, filename: String, base64: String) {
        if (filename.isBlank() || base64.isBlank()) return
        _certificates.update {
            when (kind) {
                CertificateFileKind.MINH_CHUNG -> it.copy(
                    filenameMinhChung = filename,
                    fileMinhChungBase64 = base64,
                    formError = null
                )

                CertificateFileKind.THANH_TOAN -> it.copy(
                    filenameThanhToan = filename,
                    fileThanhToanBase64 = base64,
                    formError = null
                )
            }
        }
    }

    fun clearCertificateFile(kind: CertificateFileKind) {
        _certificates.update {
            when (kind) {
                CertificateFileKind.MINH_CHUNG -> it.copy(
                    filenameMinhChung = null,
                    fileMinhChungBase64 = null,
                    formError = null
                )

                CertificateFileKind.THANH_TOAN -> it.copy(
                    filenameThanhToan = null,
                    fileThanhToanBase64 = null,
                    formError = null
                )
            }
        }
    }

    fun reportCertificateFormError(message: String) {
        _certificates.update { it.copy(formError = message) }
    }

    fun submitCertificate() {
        val state = _certificates.value
        if (state.submitting) return
        val type = state.selectedType
        val validationError = validateCertificateForm(state, type)
        if (validationError != null) {
            _certificates.update { it.copy(formError = validationError) }
            return
        }
        type ?: return
        val quantity = if (type.isBangDiem) state.bangDiemQuantity else 1
        val amountText = state.soTienDeNghi.trim()
        val amount = if (amountText.isEmpty()) null else {
            amountText.replace(".", "").replace(",", "").replace(" ", "").toDoubleOrNull()
        }
        val extras = type.dsThongTinBoSung.mapIndexed { index, info ->
            val answer = state.extraAnswers[index] ?: info.answer
            info.copy(answer = answer.trim())
        }
        val bankAllowed = type.requiresBankInfo
        val submission = CertificateSubmission(
            loaiGcn = type.loaiGcn,
            type = type,
            idGiayCnSv = null,
            reason = state.reason.trim(),
            soLuongBangDiem = if (type.isBangDiem) quantity else null,
            tuHocKy = if (type.bangDiemHocKy) state.tuHocKy else null,
            denHocKy = if (type.bangDiemHocKy) state.denHocKy else null,
            soTienDeNghi = if (bankAllowed) amount else null,
            nganHang = if (bankAllowed) state.nganHang.trim() else "",
            chiNhanh = if (bankAllowed) state.chiNhanh.trim() else "",
            soTaiKhoan = if (bankAllowed) state.soTaiKhoan.trim() else "",
            tenChuTaiKhoan = if (bankAllowed) state.tenChuTaiKhoan.trim() else "",
            filenameMinhChung = state.filenameMinhChung,
            fileMinhChungBase64 = state.fileMinhChungBase64,
            filenameThanhToan = state.filenameThanhToan,
            fileThanhToanBase64 = state.fileThanhToanBase64,
            filenameThongTin = state.filenameThongTin,
            fileThongTinBase64 = state.fileThongTinBase64,
            extraInfo = extras
        )
        _certificates.update {
            it.copy(submitting = true, formError = null, message = null, messageIsError = false)
        }
        launchCatching("saveCertificate", onError = { msg ->
            _certificates.update {
                it.copy(submitting = false, message = msg, messageIsError = true)
            }
        }) {
            val result = repository.saveCertificateRegistration(submission)
            if (result.success) {
                _certificates.update { current ->
                    current.withResetCertificateForm().copy(
                        submitting = false,
                        registrations = result.items ?: current.registrations,
                        message = result.message ?: "Đã lưu đăng ký giấy chứng nhận.",
                        messageIsError = false,
                        formError = null
                    )
                }
            } else {
                _certificates.update {
                    it.copy(
                        submitting = false,
                        message = result.error
                            ?: "Không lưu được đăng ký giấy chứng nhận. Vui lòng kiểm tra lại.",
                        messageIsError = true
                    )
                }
            }
        }
    }

    private fun validateCertificateForm(
        state: CertificateUiState,
        type: CertificateType?
    ): String? {
        if (type == null) return "Vui lòng chọn loại giấy chứng nhận cần đăng ký."
        if (state.isShowGhiChuGcn && state.reason.isBlank()) {
            return "Vui lòng nhập lý do đăng ký giấy chứng nhận."
        }
        type.dsThongTinBoSung.forEachIndexed { index, info ->
            if (info.required) {
                val answer = (state.extraAnswers[index] ?: info.answer).trim()
                if (answer.isEmpty()) {
                    return info.question?.takeIf { it.isNotBlank() }?.let {
                        "Vui lòng trả lời câu hỏi bổ sung: $it"
                    } ?: "Vui lòng nhập đầy đủ thông tin bổ sung."
                }
            }
        }
        if (type.isBangDiem) {
            val quantity = state.soLuongBangDiem.toIntOrNull()
            if (quantity == null || quantity !in 1..10) {
                return "Số lượng bảng điểm phải từ 1 đến 10."
            }
        }
        if (type.bangDiemHocKy) {
            val tu = state.tuHocKy ?: return "Vui lòng chọn học kỳ từ."
            val den = state.denHocKy ?: return "Vui lòng chọn học kỳ đến."
            val tuValue = tu.hocKy.toIntOrNull()
            val denValue = den.hocKy.toIntOrNull()
            val invalidRange = if (tuValue != null && denValue != null) {
                tuValue > denValue
            } else {
                tu.hocKy > den.hocKy
            }
            if (invalidRange) return "Học kỳ từ không được lớn hơn học kỳ đến."
        }
        if (type.requiresBankInfo) {
            val amountText = state.soTienDeNghi.trim()
            if (amountText.isNotEmpty()) {
                val parsed = amountText.replace(".", "").replace(",", "")
                    .replace(" ", "").toDoubleOrNull()
                if (parsed == null || parsed < 0) return "Số tiền đề nghị không hợp lệ."
            }
        }
        if (type.isBatBuocFileMinhChung && state.fileMinhChungBase64.isNullOrBlank()) {
            return "Vui lòng tải lên file minh chứng."
        }
        val vangLaiFlow = state.isThuPhiVangLai &&
            type.loaiVangLai?.let { (it.donGia ?: 0.0) > 0.0 } == true
        if (type.isBangDiem && state.estimatedFee > 0.0 && !vangLaiFlow &&
            state.fileThanhToanBase64.isNullOrBlank()
        ) {
            return "Vui lòng tải lên file thanh toán lệ phí."
        }
        return null
    }

    fun requestDeleteCertificate(item: CertificateRegistration) {
        if (!item.canDelete) return
        if (_certificates.value.deletingId != null) return
        _certificates.update { it.copy(pendingDelete = item) }
    }

    fun cancelDeleteCertificate() {
        if (_certificates.value.deletingId != null) return
        _certificates.update { it.copy(pendingDelete = null) }
    }

    fun confirmDeleteCertificate() {
        val target = _certificates.value.pendingDelete ?: return
        val id = target.idGiayCnSv?.takeIf { it.isNotBlank() } ?: return
        if (_certificates.value.deletingId != null) return
        _certificates.update {
            it.copy(
                pendingDelete = null,
                deletingId = id,
                message = null,
                messageIsError = false
            )
        }
        launchCatching("deleteCertificate", onError = { msg ->
            _certificates.update {
                it.copy(deletingId = null, message = msg, messageIsError = true)
            }
        }) {
            val result = repository.deleteCertificateRegistration(id)
            if (!result.success) {
                _certificates.update {
                    it.copy(
                        deletingId = null,
                        message = result.error
                            ?: "Không xoá được đăng ký giấy chứng nhận. Vui lòng kiểm tra lại.",
                        messageIsError = true
                    )
                }
                return@launchCatching
            }
            val registrations = repository.getCertificateRegistrations(-1)
            val typeList = runCatching { repository.getCertificateTypes(-1) }.getOrNull()
            _certificates.update { current ->
                val updated = current.copy(
                    deletingId = null,
                    registrations = registrations.items,
                    showDonViXuLy = registrations.showDonViXuLy,
                    tenNhhk = registrations.tenNhhk,
                    message = result.message ?: "Đã xoá đăng ký giấy chứng nhận.",
                    messageIsError = false
                )
                val withTypes = if (typeList != null) {
                    updated.copy(
                        types = typeList.types,
                        isShowGhiChuGcn = typeList.isShowGhiChuGcn,
                        isThuPhiVangLai = typeList.isThuPhiVangLai
                    )
                } else {
                    updated
                }
                val stillSelected = current.selectedTypeId == null ||
                    withTypes.types.any { it.idGiayCn == current.selectedTypeId }
                if (stillSelected) withTypes else withTypes.withResetCertificateForm()
            }
        }
    }

    fun dismissCertificateMessage() {
        _certificates.update { it.copy(message = null, messageIsError = false) }
    }

    // ---------------------------------------------------------------------
    // Tiện ích
    // ---------------------------------------------------------------------

    private fun launchCatching(
        step: String,
        onError: (String) -> Unit,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(step, e)
                if (!isAuthFailure(e)) onError(e.userMessage())
            }
        }
    }

    private fun isAuthFailure(e: Exception): Boolean {
        if (e is SessionExpiredException || e is OtpRequiredException) {
            _sessionLost.value = e.message?.takeIf { it.isNotBlank() }
                ?: "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
            return true
        }
        return false
    }

    private fun logFailure(step: String, e: Exception) {
        if (BuildConfig.LOG_RAW_AUTH) {
            Log.d("TnutPortal", "$step failed: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun Exception.userMessage(): String = when (this) {
        is vn.edu.dhcnthainguyen.data.PortalException -> message?.takeIf { it.isNotBlank() }
            ?: "Đã có lỗi xảy ra. Vui lòng thử lại."
        else -> "Không kết nối được tới portal. Kiểm tra mạng và thử lại."
    }

    // ------------------------- Ký túc xá -------------------------

    fun loadKtxIfNeeded() {
        if (_ktx.value.loaded || _ktx.value.loading) return
        refreshKtx()
    }

    fun refreshKtx() {
        if (_ktx.value.loading) return
        _ktx.update { it.copy(loading = true, refreshing = true, error = null) }
        launchCatching("refreshKtx", onError = { msg ->
            _ktx.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val maSv = app.session.userName.orEmpty()
            val check = repository.checkKtxRegistration(maSv)
            _ktx.update { it.copy(checkResult = check, loading = false, refreshing = false, loaded = true) }
        }
    }

    fun selectKtxTab(tab: KtxTab) {
        _ktx.update { it.copy(selectedTab = tab) }
        when (tab) {
            KtxTab.ROOMS -> if (_ktx.value.rooms.isEmpty()) loadKtxRooms()
            KtxTab.REGISTERED -> if (_ktx.value.registered.isEmpty()) loadKtxRegisteredList()
            else -> {}
        }
    }

    private fun loadKtxRooms() {
        if (_ktx.value.loading) return
        _ktx.update { it.copy(loading = true, error = null) }
        launchCatching("loadKtxRooms", onError = { msg ->
            _ktx.update { it.copy(loading = false, error = msg) }
        }) {
            val maSv = app.session.userName.orEmpty()
            val rooms = repository.getKtxRooms(maSv = maSv)
            _ktx.update { it.copy(rooms = rooms.rooms, loading = false) }
        }
    }

    fun selectKtxRoom(room: vn.edu.dhcnthainguyen.data.KtxRoom) {
        _ktx.update { it.copy(selectedRoom = room) }
    }

    fun submitKtxRegistration() {
        val state = _ktx.value
        val room = state.selectedRoom ?: return
        if (state.submitting) return
        _ktx.update { it.copy(submitting = true, message = null, messageIsError = false) }
        launchCatching("submitKtx", onError = { msg ->
            _ktx.update { it.copy(submitting = false, message = msg, messageIsError = true) }
        }) {
            val maSv = app.session.userName.orEmpty()
            val maDay = room.raw.get("ma_day_ktx")?.asString ?: ""
            val body = jsonObject(
                "ma_sv" to maSv,
                "ds_don_dang_ky" to com.google.gson.JsonArray().apply {
                    add(
                        jsonObject(
                            "ma_phong_ktx" to room.maPhong,
                            "ma_day_ktx" to maDay
                        )
                    )
                }
            )
            val result = repository.submitKtxRegistration(body)
            if (result.success) {
                _ktx.update {
                    it.copy(
                        submitting = false,
                        message = result.message ?: "Đăng ký thành công.",
                        messageIsError = false,
                        selectedRoom = null
                    )
                }
                loadKtxRegisteredList()
            } else {
                _ktx.update {
                    it.copy(
                        submitting = false,
                        message = result.error ?: "Không đăng ký được.",
                        messageIsError = true
                    )
                }
            }
        }
    }

    private fun loadKtxRegisteredList() {
        if (_ktx.value.loading) return
        _ktx.update { it.copy(loading = true, error = null) }
        launchCatching("loadKtxRegisteredList", onError = { msg ->
            _ktx.update { it.copy(loading = false, error = msg) }
        }) {
            val maSv = app.session.userName.orEmpty()
            val list = repository.getKtxRegisteredList(maSv)
            _ktx.update { it.copy(registered = list, loading = false) }
        }
    }

    fun refreshKtxRegisteredList() {
        loadKtxRegisteredList()
    }

    // ------------------------- Điểm danh -------------------------

    fun loadAttendanceIfNeeded() {
        val state = _attendance.value
        if (state.loaded || state.loading || state.loadingData) return
        reloadAttendance()
    }

    fun reloadAttendance() {
        if (_attendance.value.loading || _attendance.value.loadingData) return
        _attendance.update { it.copy(loading = true, error = null) }
        launchCatching("attendanceSemesters", onError = { msg ->
            _attendance.update { it.copy(loading = false, error = msg) }
        }) {
            val semesters = repository.getTimetableSemesters()
            val selected = _attendance.value.selected?.takeIf { old -> semesters.any { it.hocKy == old.hocKy } }
                ?: semesters.firstOrNull()
            if (selected == null) {
                _attendance.update {
                    it.copy(
                        semesters = emptyList(),
                        selected = null,
                        data = null,
                        loading = false,
                        loadingData = false,
                        loaded = true,
                        error = null
                    )
                }
                return@launchCatching
            }
            _attendance.update {
                it.copy(semesters = semesters, selected = selected, loading = false, loadingData = true)
            }
            fetchAttendance(selected)
        }
    }

    fun selectAttendanceSemester(semester: Semester) {
        val state = _attendance.value
        if (state.selected?.hocKy == semester.hocKy && state.data != null) return
        if (state.loadingData) return
        _attendance.update { it.copy(selected = semester, loadingData = true, error = null) }
        launchCatching("attendance", onError = { msg ->
            _attendance.update { it.copy(loadingData = false, error = msg) }
        }) {
            fetchAttendance(semester)
        }
    }

    fun refreshAttendance() {
        val state = _attendance.value
        if (state.loading || state.loadingData) return
        val semester = state.selected ?: return reloadAttendance()
        _attendance.update { it.copy(loadingData = true, error = null) }
        launchCatching("attendance", onError = { msg ->
            _attendance.update { it.copy(loadingData = false, error = msg) }
        }) {
            fetchAttendance(semester)
        }
    }

    private suspend fun fetchAttendance(semester: Semester) {
        val data = repository.getAttendance(semester)
        _attendance.update { state ->
            if (state.selected?.hocKy != semester.hocKy) return@update state
            state.copy(
                data = data,
                loading = false,
                loadingData = false,
                loaded = true,
                error = null
            )
        }
    }

    // ------------------------- Rèn luyện sinh viên -------------------------

    fun loadTrainingIfNeeded() {
        val state = _training.value
        if (state.loaded || state.loading || state.loadingData) return
        reloadTraining()
    }

    fun reloadTraining() {
        if (_training.value.loading || _training.value.loadingData) return
        _training.update { it.copy(loading = true, error = null, message = null) }
        launchCatching("trainingSemesters", onError = { msg ->
            _training.update { it.copy(loading = false, error = msg) }
        }) {
            val semesters = repository.getTrainingSemesters()
            val selected = _training.value.selected?.takeIf { old -> semesters.any { it.hocKy == old.hocKy } }
                ?: semesters.firstOrNull()
            if (selected == null) {
                _training.update {
                    it.copy(
                        semesters = emptyList(),
                        selected = null,
                        evaluation = null,
                        loading = false,
                        loadingData = false,
                        loaded = true,
                        error = null
                    )
                }
                return@launchCatching
            }
            _training.update {
                it.copy(semesters = semesters, selected = selected, loading = false, loadingData = true)
            }
            fetchTraining(selected)
        }
    }

    fun selectTrainingSemester(semester: Semester) {
        val state = _training.value
        if (state.selected?.hocKy == semester.hocKy && state.evaluation != null) return
        if (state.loadingData || state.saving) return
        _training.update {
            it.copy(
                selected = semester,
                loadingData = true,
                error = null,
                message = null,
                evaluation = null,
                scoreInputs = emptyMap(),
                ghiChuSv = ""
            )
        }
        launchCatching("training", onError = { msg ->
            _training.update { it.copy(loadingData = false, error = msg) }
        }) {
            fetchTraining(semester)
        }
    }

    fun refreshTraining() {
        val state = _training.value
        if (state.loading || state.loadingData || state.saving) return
        val semester = state.selected ?: return reloadTraining()
        _training.update { it.copy(loadingData = true, error = null, message = null) }
        launchCatching("training", onError = { msg ->
            _training.update { it.copy(loadingData = false, error = msg) }
        }) {
            fetchTraining(semester)
        }
    }

    private suspend fun fetchTraining(semester: Semester) {
        val maSv = app.session.userName.orEmpty()
        val evaluation = repository.getTrainingEvaluation(semester, maSv)
        _training.update { state ->
            if (state.selected?.hocKy != semester.hocKy) return@update state
            state.copy(
                evaluation = evaluation,
                scoreInputs = emptyMap(),
                ghiChuSv = evaluation?.ghiChuSv.orEmpty(),
                loading = false,
                loadingData = false,
                loaded = true,
                error = null
            )
        }
    }

    fun updateTrainingScore(key: String, value: String) {
        val state = _training.value
        if (state.evaluation?.canEditTuDanhGia != true || state.saving) return
        _training.update { it.copy(scoreInputs = it.scoreInputs + (key to value)) }
    }

    fun updateTrainingNote(value: String) {
        val state = _training.value
        if (state.evaluation?.isReadOnly == true || state.saving) return
        _training.update { it.copy(ghiChuSv = value) }
    }

    fun saveTraining() {
        val state = _training.value
        val evaluation = state.evaluation ?: return
        if (evaluation.isReadOnly || state.saving) return
        val groups = evaluation.groups
        for ((gIndex, group) in groups.withIndex()) {
            for ((qIndex, question) in group.questions.withIndex()) {
                val key = "g$gIndex-q$qIndex"
                val text = state.scoreInputs[key]?.trim().orEmpty()
                if (text.isEmpty()) continue
                val value = text.toDoubleOrNull()
                if (value == null || value < 0.0) {
                    _training.update {
                        it.copy(
                            message = "Điểm tự đánh giá phải là số không âm (câu ${question.soThuTu ?: (qIndex + 1)}).",
                            messageIsError = true
                        )
                    }
                    return
                }
                val max = question.diemToiDa
                if (max != null && value > max) {
                    _training.update {
                        it.copy(
                            message = "Điểm tự đánh giá câu ${question.soThuTu ?: (qIndex + 1)} không được vượt quá điểm tối đa ($max).",
                            messageIsError = true
                        )
                    }
                    return
                }
            }
        }
        val body = FeatureJson.buildTrainingSaveBody(evaluation, state.scoreInputs, state.ghiChuSv)
        _training.update { it.copy(saving = true, message = null, messageIsError = false) }
        launchCatching("saveTraining", onError = { msg ->
            _training.update { it.copy(saving = false, message = msg, messageIsError = true) }
        }) {
            val response = repository.saveTrainingEvaluation(body)
            val updated = FeatureJson.parseTrainingEvaluation(response)
            _training.update { current ->
                if (updated != null) {
                    current.copy(
                        evaluation = updated,
                        scoreInputs = emptyMap(),
                        ghiChuSv = updated.ghiChuSv,
                        saving = false,
                        message = "Đã lưu kết quả đánh giá rèn luyện.",
                        messageIsError = false
                    )
                } else {
                    current.copy(
                        saving = false,
                        message = "Đã lưu kết quả đánh giá rèn luyện.",
                        messageIsError = false
                    )
                }
            }
        }
    }

    fun dismissTrainingMessage() {
        _training.update { it.copy(message = null, messageIsError = false) }
    }

    // ------------------------- Kết quả tốt nghiệp -------------------------

    fun loadGraduationIfNeeded() {
        val state = _graduation.value
        if (state.results.containsKey(state.tab) || state.loading || state.refreshing) return
        fetchGraduation(state.tab, refreshing = false)
    }

    fun selectGraduationTab(tab: GraduationTab) {
        val state = _graduation.value
        if (state.tab == tab && state.results.containsKey(tab)) return
        _graduation.update { it.copy(tab = tab, error = null) }
        if (!_graduation.value.results.containsKey(tab) && !_graduation.value.loading && !_graduation.value.refreshing) {
            fetchGraduation(tab, refreshing = false)
        }
    }

    fun refreshGraduation() {
        val state = _graduation.value
        if (state.loading || state.refreshing) return
        fetchGraduation(state.tab, refreshing = true)
    }

    private fun fetchGraduation(tab: GraduationTab, refreshing: Boolean) {
        _graduation.update {
            if (refreshing) it.copy(refreshing = true, error = null)
            else it.copy(loading = true, error = null)
        }
        launchCatching("graduation", onError = { msg ->
            _graduation.update {
                if (it.tab != tab) it.copy(loading = false, refreshing = false)
                else it.copy(loading = false, refreshing = false, error = msg)
            }
        }) {
            val result = repository.getGraduationResult(tab.isGraduation)
            _graduation.update { state ->
                state.copy(
                    results = state.results + (tab to result),
                    loading = false,
                    refreshing = false,
                    error = if (state.tab == tab) null else state.error
                )
            }
        }
    }
    // ------------------------- Chương trình đào tạo -------------------------

    fun loadCurriculumIfNeeded() {
        val state = _curriculum.value
        if (state.loaded || state.loading || state.loadingData) return
        reloadCurriculum()
    }

    fun reloadCurriculum() {
        if (_curriculum.value.loading || _curriculum.value.loadingData) return
        _curriculum.update { it.copy(loading = true, error = null) }
        launchCatching("curriculum", onError = { msg ->
            _curriculum.update { it.copy(loading = false, loadingData = false, error = msg) }
        }) {
            val options = repository.getCurriculumOptions()
            val previous = _curriculum.value.selected
            val selected = options.firstOrNull { previous != null && it.value == previous.value }
                ?: options.firstOrNull { it.isDefault }
                ?: options.firstOrNull()
            if (selected == null) {
                _curriculum.update {
                    it.copy(
                        loading = false,
                        loadingData = false,
                        loaded = true,
                        error = null,
                        options = emptyList(),
                        selected = null,
                        data = null
                    )
                }
                return@launchCatching
            }
            _curriculum.update {
                it.copy(options = options, selected = selected, loadingData = true, error = null)
            }
            val data = repository.getCurriculum(selected)
            _curriculum.update {
                it.copy(data = data, loading = false, loadingData = false, loaded = true, error = null)
            }
        }
    }

    fun selectCurriculum(option: CurriculumOption) {
        val state = _curriculum.value
        if (state.selected?.value == option.value || state.loadingData) return
        _curriculum.update {
            it.copy(selected = option, loadingData = true, error = null, data = null)
        }
        launchCatching("curriculumDetail", onError = { msg ->
            _curriculum.update { it.copy(loadingData = false, error = msg) }
        }) {
            val data = repository.getCurriculum(option)
            _curriculum.update { state ->
                if (state.selected?.value != option.value) state.copy(loadingData = false)
                else state.copy(data = data, loadingData = false, error = null)
            }
        }
    }

    // ------------------------- Môn học tiên quyết -------------------------

    fun loadPrerequisitesIfNeeded() {
        val state = _prerequisites.value
        if (state.loaded || state.loading || state.loadingData) return
        reloadPrerequisites()
    }

    fun reloadPrerequisites() {
        if (_prerequisites.value.loading || _prerequisites.value.loadingData) return
        _prerequisites.update { it.copy(loading = true, error = null) }
        launchCatching("prerequisites", onError = { msg ->
            _prerequisites.update { it.copy(loading = false, loadingData = false, error = msg) }
        }) {
            val types = repository.getPrerequisiteTypes()
            val previous = _prerequisites.value.selected
            val selected = types.firstOrNull { previous != null && it.value == previous.value }
                ?: types.firstOrNull { it.isDefault }
                ?: types.firstOrNull()
            if (selected == null) {
                _prerequisites.update {
                    it.copy(
                        loading = false,
                        loadingData = false,
                        loaded = true,
                        error = null,
                        types = emptyList(),
                        selected = null,
                        data = null
                    )
                }
                return@launchCatching
            }
            _prerequisites.update {
                it.copy(types = types, selected = selected, loadingData = true, error = null)
            }
            val data = repository.getPrerequisites(selected)
            _prerequisites.update {
                it.copy(data = data, loading = false, loadingData = false, loaded = true, error = null)
            }
        }
    }

    fun selectPrerequisiteType(type: CurriculumOption) {
        val state = _prerequisites.value
        if (state.selected?.value == type.value || state.loadingData) return
        _prerequisites.update {
            it.copy(selected = type, loadingData = true, error = null, data = null)
        }
        launchCatching("prerequisiteDetail", onError = { msg ->
            _prerequisites.update { it.copy(loadingData = false, error = msg) }
        }) {
            val data = repository.getPrerequisites(type)
            _prerequisites.update { state ->
                if (state.selected?.value != type.value) state.copy(loadingData = false)
                else state.copy(data = data, loadingData = false, error = null)
            }
        }
    }

    // ------------------------- Đăng ký môn nguyện vọng -------------------------

    fun loadWishIfNeeded() {
        val state = _wish.value
        if (state.loaded || state.loading || state.refreshing) return
        reloadWish()
    }

    fun reloadWish() {
        val state = _wish.value
        if (state.loading || state.refreshing) return
        _wish.update {
            if (state.loaded) it.copy(refreshing = true, error = null)
            else it.copy(loading = true, error = null)
        }
        launchCatching("wish", onError = { msg ->
            _wish.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val catalog = repository.getWishCatalog()
            val registered = repository.getWishRegistered()
            _wish.update { current ->
                val selectedMaMon = current.selectedMaMon
                    ?.takeIf { m -> catalog.subjects.any { it.maMon == m } }
                    ?: catalog.subjects.firstOrNull()?.maMon
                val groups = catalog.groupsOf(selectedMaMon)
                val selectedGroupKey = current.selectedGroupKey
                    ?.takeIf { key -> groups.any { it.key == key } }
                    ?: groups.firstOrNull()?.key
                current.copy(
                    catalog = catalog,
                    registered = registered,
                    selectedMaMon = selectedMaMon,
                    selectedGroupKey = selectedGroupKey,
                    loading = false,
                    refreshing = false,
                    loaded = true,
                    error = null
                )
            }
        }
    }

    fun selectWishSubject(maMon: String) {
        _wish.update { state ->
            val groups = state.catalog.groupsOf(maMon)
            state.copy(
                selectedMaMon = maMon,
                selectedGroupKey = groups.firstOrNull()?.key,
                message = null
            )
        }
    }

    fun selectWishGroup(key: String) {
        _wish.update { it.copy(selectedGroupKey = key, message = null) }
    }

    fun updateWishLyDo(value: String) {
        _wish.update { it.copy(lyDo = value) }
    }

    fun setWishThu(thu: Int) {
        _wish.update { it.copy(thu = thu.coerceIn(2, 8), message = null) }
    }

    fun setWishTietBd(tiet: Int?) {
        _wish.update { it.copy(tietBd = tiet, message = null) }
    }

    fun submitWish() {
        val state = _wish.value
        if (state.submitting) return
        val subject = state.selectedSubject
        val group = state.selectedGroup
        val idToHoc = group?.idToHoc
        val maMon = subject?.maMon ?: group?.maMon
        val error = when {
            !state.loaded -> "Chưa tải được danh sách môn học."
            !state.registered.isTrongThoiGianDangKy -> "Hiện không trong thời gian đăng ký nguyện vọng."
            maMon.isNullOrBlank() -> "Hãy chọn môn học."
            group == null || idToHoc == null -> "Hãy chọn nhóm tổ."
            state.registered.isKiemTraCtdt && !group.isCtdt ->
                "Nhóm tổ này ngoài chương trình đào tạo, không thể đăng ký."
            state.catalog.isShowTime && state.tietBd == null -> "Hãy chọn tiết bắt đầu."
            else -> null
        }
        if (error != null) {
            _wish.update { it.copy(message = error, messageIsError = true) }
            return
        }
        if (maMon == null || group == null || idToHoc == null) return
        val slots = state.tietBd?.let { listOf(state.thu to it) } ?: emptyList()
        _wish.update { it.copy(submitting = true, message = null) }
        launchCatching("wishSubmit", onError = { msg ->
            _wish.update { it.copy(submitting = false, message = msg, messageIsError = true) }
        }) {
            val response = repository.saveWish(maMon, idToHoc, state.lyDo.trim(), slots)
            FeatureJson.businessError(response, "Gửi đăng ký nguyện vọng không thành công.")
                ?.let { throw vn.edu.dhcnthainguyen.data.PortalException(it) }
            val registered = repository.getWishRegistered()
            _wish.update {
                it.copy(
                    registered = registered,
                    submitting = false,
                    lyDo = "",
                    tietBd = null,
                    message = "Đã gửi đăng ký nguyện vọng môn ${subject?.displayName ?: maMon}.",
                    messageIsError = false
                )
            }
        }
    }

    fun deleteWish(item: WishRegisteredItem) {
        val id = item.idMonNguyenVong
        val state = _wish.value
        if (state.deletingId != null) return
        if (id.isNullOrBlank()) {
            _wish.update { it.copy(message = "Không xác định được mã nguyện vọng để xoá.", messageIsError = true) }
            return
        }
        if (!item.isChoPhepXoa) {
            _wish.update { it.copy(message = "Nguyện vọng này không được phép xoá.", messageIsError = true) }
            return
        }
        _wish.update { it.copy(deletingId = id, message = null) }
        launchCatching("wishDelete", onError = { msg ->
            _wish.update { it.copy(deletingId = null, message = msg, messageIsError = true) }
        }) {
            val response = repository.deleteWish(id)
            FeatureJson.businessError(response, "Xoá nguyện vọng không thành công.")
                ?.let { throw vn.edu.dhcnthainguyen.data.PortalException(it) }
            val registered = repository.getWishRegistered()
            _wish.update {
                it.copy(
                    registered = registered,
                    deletingId = null,
                    message = "Đã xoá nguyện vọng ${item.subjectName}.",
                    messageIsError = false
                )
            }
        }
    }

    fun dismissWishMessage() {
        _wish.update { it.copy(message = null, messageIsError = false) }
    }

    // ------------------------- Các khoản đóng nộp -------------------------

    fun loadPaymentReceiptsIfNeeded() {
        val state = _paymentReceipts.value
        if (state.loaded || state.loading || state.refreshing) return
        reloadPaymentReceipts()
    }

    fun reloadPaymentReceipts() {
        val state = _paymentReceipts.value
        if (state.loading || state.refreshing) return
        _paymentReceipts.update {
            if (state.loaded) it.copy(refreshing = true, error = null)
            else it.copy(loading = true, error = null)
        }
        launchCatching("paymentReceipts", onError = { msg ->
            _paymentReceipts.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val items = repository.getPaymentReceipts()
            _paymentReceipts.update {
                it.copy(
                    items = items,
                    loading = false,
                    refreshing = false,
                    loaded = true,
                    error = null
                )
            }
        }
    }

    fun downloadPaymentReceiptPdf(item: PaymentReceipt, mode: PaymentPdfMode) {
        val state = _paymentReceipts.value
        if (state.downloadingKey != null) return
        val id = item.idPhieuBao
        if (id.isNullOrBlank()) {
            _paymentReceipts.update {
                it.copy(message = "Phiếu này không có mã để in.", messageIsError = true)
            }
            return
        }
        val key = "$id-${mode.name}"
        _paymentReceipts.update { it.copy(downloadingKey = key, message = null) }
        launchCatching("paymentReceiptPdf", onError = { msg ->
            _paymentReceipts.update { it.copy(downloadingKey = null, message = msg, messageIsError = true) }
        }) {
            val bytes = if (mode.sub != null) {
                repository.printPaymentReceiptPdf(id, mode.sub)
            } else {
                repository.getPaymentReceiptDetailPdf(id)
            }
            val safeId = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val fileName = if (mode == PaymentPdfMode.DETAIL) {
                "chi-tiet-phieu-$safeId.pdf"
            } else {
                "phieu-nop-tien-$safeId-${mode.name.lowercase()}.pdf"
            }
            val file = withContext(Dispatchers.IO) {
                val dir = File(app.cacheDir, "payments").apply { mkdirs() }
                File(dir, fileName).apply { writeBytes(bytes) }
            }
            _paymentReceipts.update {
                it.copy(
                    downloadingKey = null,
                    message = "Đã tạo tệp PDF ${item.title} (${mode.label}).",
                    messageIsError = false
                )
            }
            _externalPdf.value = file
        }
    }

    fun dismissPaymentReceiptsMessage() {
        _paymentReceipts.update { it.copy(message = null, messageIsError = false) }
    }

    // ------------------------- Gửi ý kiến -------------------------

    fun loadFeedbackIfNeeded() {
        val state = _feedback.value
        if (state.loaded || state.loading || state.refreshing) return
        reloadFeedback()
    }

    fun reloadFeedback() {
        val state = _feedback.value
        if (state.loading || state.refreshing) return
        _feedback.update {
            if (state.loaded) it.copy(refreshing = true, error = null)
            else it.copy(loading = true, error = null)
        }
        launchCatching("feedback", onError = { msg ->
            _feedback.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val categories = runCatching { repository.getFeedbackCategories() }.getOrDefault(emptyList())
            val items = repository.getFeedbackList()
            _feedback.update { current ->
                current.copy(
                    categories = categories,
                    items = items,
                    selectedCategoryId = current.selectedCategoryId
                        ?.takeIf { id -> categories.any { it.id == id } }
                        ?: categories.firstOrNull()?.id,
                    loading = false,
                    refreshing = false,
                    loaded = true,
                    error = null
                )
            }
        }
    }

    fun selectFeedbackCategory(id: String) {
        _feedback.update { it.copy(selectedCategoryId = id.ifBlank { null }) }
    }

    fun updateFeedbackSubject(value: String) {
        _feedback.update { it.copy(chuDe = value) }
    }

    fun updateFeedbackContent(value: String) {
        _feedback.update { it.copy(noiDung = value) }
    }

    fun submitFeedback() {
        val state = _feedback.value
        if (state.submitting) return
        val chuDe = state.chuDe.trim()
        val noiDung = state.noiDung.trim()
        val error = when {
            state.selectedCategoryId.isNullOrBlank() -> "Hãy chọn phân loại ý kiến."
            chuDe.isEmpty() -> "Hãy nhập chủ đề ý kiến."
            noiDung.isEmpty() -> "Hãy nhập nội dung ý kiến."
            else -> null
        }
        if (error != null) {
            _feedback.update { it.copy(message = error, messageIsError = true) }
            return
        }
        val maNguoiGui = app.session.userName.orEmpty()
        val tenNguoiGui = app.session.displayName?.takeIf { it.isNotBlank() }
            ?: app.session.userName.orEmpty()
        val ngayGui = LocalDateTime.now().format(FeedbackTimeFormat)
        _feedback.update { it.copy(submitting = true, message = null) }
        launchCatching("feedbackSubmit", onError = { msg ->
            _feedback.update { it.copy(submitting = false, message = msg, messageIsError = true) }
        }) {
            val response = repository.submitFeedback(
                categoryId = state.selectedCategoryId.orEmpty(),
                chuDe = chuDe,
                noiDung = noiDung,
                maNguoiGui = maNguoiGui,
                tenNguoiGui = tenNguoiGui,
                ngayGui = ngayGui
            )
            val items = runCatching { repository.getFeedbackList() }.getOrNull() ?: response
            _feedback.update {
                it.copy(
                    items = items,
                    submitting = false,
                    chuDe = "",
                    noiDung = "",
                    selectedCategoryId = it.categories.firstOrNull()?.id,
                    message = "Đã gửi ý kiến đến nhà trường.",
                    messageIsError = false
                )
            }
        }
    }

    fun dismissFeedbackMessage() {
        _feedback.update { it.copy(message = null, messageIsError = false) }
    }

    // ------------------------- BHYT sinh viên -------------------------

    fun loadHealthInsuranceIfNeeded() {
        val state = _healthInsurance.value
        if (state.loaded || state.loading || state.refreshing) return
        reloadHealthInsurance()
    }

    fun reloadHealthInsurance() {
        val state = _healthInsurance.value
        if (state.loading || state.refreshing) return
        _healthInsurance.update {
            if (state.loaded) it.copy(refreshing = true, error = null)
            else it.copy(loading = true, error = null)
        }
        launchCatching("healthInsurance", onError = { msg ->
            _healthInsurance.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val page = repository.getHealthInsurance()
            _healthInsurance.update {
                it.copy(
                    form = page.form,
                    data = HealthInsuranceData(page.hospitals, page.levels),
                    loading = false,
                    refreshing = false,
                    loaded = true,
                    error = null
                )
            }
        }
    }

    fun updateHealthInsuranceForm(transform: (HealthInsuranceForm) -> HealthInsuranceForm) {
        _healthInsurance.update { state ->
            state.copy(form = transform(state.form), message = null, messageIsError = false)
        }
    }

    fun addInsuranceMember() {
        updateHealthInsuranceForm { form ->
            form.copy(members = form.members + InsuranceMember())
        }
    }

    fun removeInsuranceMember(index: Int) {
        updateHealthInsuranceForm { form ->
            if (index !in form.members.indices) return@updateHealthInsuranceForm form
            form.copy(members = form.members.filterIndexed { i, _ -> i != index })
        }
    }

    fun saveHealthInsurance() {
        val state = _healthInsurance.value
        if (state.saving) return
        val form = state.form
        val maBhyt = form.maBhyt.trim()
        if (maBhyt.isEmpty()) {
            _healthInsurance.update {
                it.copy(message = "Hãy nhập mã BHYT.", messageIsError = true)
            }
            return
        }
        if (form.idBenhVien.isBlank()) {
            _healthInsurance.update {
                it.copy(message = "Hãy chọn bệnh viện đăng ký khám chữa bệnh.", messageIsError = true)
            }
            return
        }
        val normalizedMembers = mutableListOf<InsuranceMember>()
        form.members.forEachIndexed { index, member ->
            val soCmnd = member.soCmnd.trim()
            val hoTen = member.hoTen.trim()
            val ngaySinhRaw = member.ngaySinh.trim()
            val hasAnyData = soCmnd.isNotEmpty() || hoTen.isNotEmpty() || ngaySinhRaw.isNotEmpty() ||
                member.phai != null || member.moiQuanHe.isNotBlank() || member.soBhxh.isNotBlank()
            if (!hasAnyData) return@forEachIndexed
            if (soCmnd.isEmpty() || hoTen.isEmpty()) {
                _healthInsurance.update {
                    it.copy(
                        message = "Thành viên thứ ${index + 1}: cần nhập đủ số CMND và họ tên.",
                        messageIsError = true
                    )
                }
                return
            }
            val ngaySinh = if (ngaySinhRaw.isEmpty()) {
                ""
            } else {
                normalizeDdMmYyyy(ngaySinhRaw) ?: run {
                    _healthInsurance.update {
                        it.copy(
                            message = "Thành viên thứ ${index + 1}: ngày sinh không hợp lệ (nhập dd/MM/yyyy).",
                            messageIsError = true
                        )
                    }
                    return
                }
            }
            normalizedMembers += member.copy(
                soCmnd = soCmnd,
                hoTen = hoTen,
                ngaySinh = ngaySinh,
                moiQuanHe = member.moiQuanHe.trim(),
                soBhxh = member.soBhxh.trim()
            )
        }
        val normalizedForm = form.copy(
            maBhyt = maBhyt,
            maHoGd = form.maHoGd.trim(),
            soHoKhau = form.soHoKhau.trim(),
            members = normalizedMembers
        )
        _healthInsurance.update { it.copy(saving = true, message = null) }
        launchCatching("healthInsuranceSave", onError = { msg ->
            _healthInsurance.update { it.copy(saving = false, message = msg, messageIsError = true) }
        }) {
            val response = repository.saveHealthInsurance(normalizedForm)
            FeatureJson.businessError(response, "Cập nhật thông tin BHYT không thành công.")
                ?.let { throw vn.edu.dhcnthainguyen.data.PortalException(it) }
            val refreshed = runCatching { repository.getHealthInsurance() }.getOrNull()
            _healthInsurance.update { current ->
                current.copy(
                    form = refreshed?.form ?: normalizedForm,
                    data = refreshed?.let { HealthInsuranceData(it.hospitals, it.levels) } ?: current.data,
                    saving = false,
                    message = "Đã cập nhật thông tin BHYT.",
                    messageIsError = false
                )
            }
        }
    }

    fun dismissHealthInsuranceMessage() {
        _healthInsurance.update { it.copy(message = null, messageIsError = false) }
    }

    // ------------------------- Lý lịch sinh viên -------------------------

    fun loadProfileIfNeeded() {
        val state = _profile.value
        if (state.loaded || state.loading || state.refreshing) return
        restoreProfileCache()
        reloadProfile()
    }

    /** Nạp thông tin sinh viên đã lưu trên máy để xem ngay cả khi không có mạng. */
    private fun restoreProfileCache(): Boolean {
        val cached = repository.readCachedProfile() ?: return false
        _profile.update { state ->
            if (state.profile != null) return@update state
            state.copy(
                profile = cached,
                values = cached.fields,
                loading = false,
                refreshing = false,
                loaded = true,
                error = null
            )
        }
        return _profile.value.profile != null
    }

    fun reloadProfile() {
        val state = _profile.value
        if (state.loading || state.refreshing) return
        val maSv = app.session.userName.orEmpty()
        if (maSv.isBlank()) {
            _profile.update { it.copy(error = "Không xác định được mã sinh viên.") }
            return
        }
        _profile.update {
            if (state.loaded) it.copy(refreshing = true, error = null)
            else it.copy(loading = true, error = null)
        }
        launchCatching("profile", onError = { msg ->
            _profile.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val profile = repository.getStudentProfile(maSv)
            repository.cacheProfile(profile)
            _profile.update {
                it.copy(
                    profile = profile,
                    values = profile.fields,
                    loading = false,
                    refreshing = false,
                    loaded = true,
                    error = null
                )
            }
        }
    }

    fun updateProfileField(key: String, value: String) {
        _profile.update { state ->
            if (!state.canEdit || state.isFieldReadOnly(key)) return@update state
            state.copy(values = state.values + (key to value))
        }
    }

    fun saveProfile() {
        val state = _profile.value
        val profile = state.profile
        if (state.saving) return
        if (profile == null) {
            _profile.update { it.copy(message = "Chưa tải được thông tin lý lịch.", messageIsError = true) }
            return
        }
        if (!profile.isInPeriod) {
            _profile.update {
                it.copy(
                    message = profile.notice?.takeIf { n -> n.isNotBlank() }
                        ?: "Hiện không trong thời gian cập nhật lý lịch.",
                    messageIsError = true
                )
            }
            return
        }
        val normalized = state.values.toMutableMap()
        val dateKeys = setOf(
            "ngay_cap", "ngay_cap_cccd", "ngay_cap_hc", "ngay_het_han_hc",
            "ngay_vao_doan", "ngay_vao_dang", "ngay_ngoai_tru"
        )
        for (spec in PROFILE_FIELDS) {
            if (spec.key !in dateKeys) continue
            val raw = (state.values[spec.key] ?: profile.fields[spec.key]).orEmpty().trim()
            if (raw.isEmpty()) continue
            val parsed = normalizeDdMmYyyy(raw)
            if (parsed == null) {
                _profile.update {
                    it.copy(
                        message = "${spec.label} không hợp lệ (nhập theo dạng dd/MM/yyyy).",
                        messageIsError = true
                    )
                }
                return
            }
            normalized[spec.key] = parsed
        }
        val missing = profile.requiredFields.firstOrNull { key ->
            key !in profile.hiddenFields &&
                (normalized[key] ?: profile.fields[key]).orEmpty().trim().isEmpty()
        }
        if (missing != null) {
            val label = PROFILE_FIELDS.firstOrNull { it.key == missing }?.label ?: missing
            _profile.update {
                it.copy(message = "Vui lòng nhập đầy đủ thông tin bắt buộc: $label.", messageIsError = true)
            }
            return
        }
        val maSv = app.session.userName.orEmpty()
        _profile.update { it.copy(saving = true, message = null) }
        launchCatching("profileSave", onError = { msg ->
            _profile.update { it.copy(saving = false, message = msg, messageIsError = true) }
        }) {
            val body = FeatureJson.buildProfileSaveBody(profile, normalized, maSv)
            val response = repository.saveStudentProfile(body)
            FeatureJson.businessError(response, "Cập nhật lý lịch không thành công.")
                ?.let { throw vn.edu.dhcnthainguyen.data.PortalException(it) }
            val refreshed = if (maSv.isNotBlank()) {
                runCatching { repository.getStudentProfile(maSv) }.getOrNull()
            } else {
                null
            }
            if (refreshed != null) repository.cacheProfile(refreshed)
            _profile.update { current ->
                if (refreshed != null) {
                    current.copy(
                        profile = refreshed,
                        values = refreshed.fields,
                        saving = false,
                        message = "Đã lưu thông tin lý lịch.",
                        messageIsError = false
                    )
                } else {
                    current.copy(
                        values = normalized,
                        saving = false,
                        message = "Đã lưu thông tin lý lịch.",
                        messageIsError = false
                    )
                }
            }
        }
    }

    fun dismissProfileMessage() {
        _profile.update { it.copy(message = null, messageIsError = false) }
    }

    // ------------------------- Khảo sát đánh giá -------------------------

    fun loadSurveyIfNeeded() {
        val state = _survey.value
        if (state.loaded || state.loading || state.refreshing) return
        reloadSurvey()
    }

    fun reloadSurvey() {
        val state = _survey.value
        if (state.loading || state.refreshing) return
        _survey.update {
            if (state.loaded) it.copy(refreshing = true, error = null)
            else it.copy(loading = true, error = null)
        }
        launchCatching("survey", onError = { msg ->
            _survey.update { it.copy(loading = false, refreshing = false, error = msg) }
        }) {
            val forms = repository.getSurveyForms()
            _survey.update {
                it.copy(forms = forms, loading = false, refreshing = false, loaded = true, error = null)
            }
        }
    }

    fun openSurvey(formId: String, targetId: String) {
        val state = _survey.value
        val form = state.forms.firstOrNull { it.idFormDanhGia == formId } ?: return
        val target = form.targets.firstOrNull { it.idDsDoiTuong == targetId } ?: return
        if (target.isTraLoi) {
            _survey.update { it.copy(message = "Đối tượng này đã được đánh giá.", messageIsError = false) }
            return
        }
        if (state.loadingDetail) return
        _survey.update {
            it.copy(
                activeFormId = formId,
                activeTargetId = targetId,
                activeDapVienId = null,
                detail = null,
                loadingDetail = true,
                detailError = null,
                answers = emptyMap(),
                otherAnswers = emptyMap(),
                message = null,
                messageIsError = false
            )
        }
        launchCatching("surveyDetail", onError = { msg ->
            _survey.update { current ->
                if (current.activeFormId != formId || current.activeTargetId != targetId) {
                    current.copy(loadingDetail = false)
                } else {
                    current.copy(loadingDetail = false, detailError = msg)
                }
            }
        }) {
            val detail = repository.getSurveyQuestions(formId, targetId, null)
            _survey.update { current ->
                if (current.activeFormId != formId || current.activeTargetId != targetId) {
                    current.copy(loadingDetail = false)
                } else if (detail == null) {
                    current.copy(loadingDetail = false, detailError = "Portal không trả về câu hỏi đánh giá.")
                } else {
                    val answers = LinkedHashMap<String, String>()
                    val others = LinkedHashMap<String, String>()
                    detail.groups.forEach { group ->
                        group.questions.forEach { question ->
                            val key = surveyKey(group, question)
                            if (question.answer.isNotBlank()) answers[key] = question.answer
                            if (question.answerOther.isNotBlank()) others[key] = question.answerOther
                        }
                    }
                    current.copy(
                        detail = detail,
                        activeDapVienId = detail.dapVienId,
                        loadingDetail = false,
                        detailError = null,
                        answers = answers,
                        otherAnswers = others
                    )
                }
            }
        }
    }

    fun closeSurveyDetail() {
        _survey.update {
            it.copy(
                activeFormId = null,
                activeTargetId = null,
                activeDapVienId = null,
                detail = null,
                loadingDetail = false,
                detailError = null,
                answers = emptyMap(),
                otherAnswers = emptyMap(),
                message = null,
                messageIsError = false
            )
        }
    }

    fun updateSurveyAnswer(groupKey: String, questionRawIndex: Int, value: String) {
        val key = "$groupKey:q$questionRawIndex"
        _survey.update { it.copy(answers = it.answers + (key to value)) }
    }

    fun updateSurveyOtherAnswer(groupKey: String, questionRawIndex: Int, value: String) {
        val key = "$groupKey:q$questionRawIndex"
        _survey.update { it.copy(otherAnswers = it.otherAnswers + (key to value)) }
    }

    fun submitSurvey() {
        val state = _survey.value
        val detail = state.detail
        val formId = state.activeFormId
        val targetId = state.activeTargetId
        if (state.submitting) return
        if (detail == null || formId == null || targetId == null) return
        val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        val answersList = mutableListOf<Triple<String, String, String>>()
        for (group in detail.groups) {
            val visible = group.questions.filter { it.isHienThi }
            if (visible.isEmpty()) continue
            val answersInGroup = visible.map { q -> state.answers[surveyKey(group, q)].orEmpty().trim() }
            val anyAnswered = answersInGroup.any { it.isNotEmpty() }
            val allAnswered = answersInGroup.all { it.isNotEmpty() }
            val groupError = when {
                detail.isTraLoiHet && !allAnswered ->
                    "Vui lòng trả lời đầy đủ các câu hỏi."
                group.kieuKiemTra == 2 && !allAnswered ->
                    "Vui lòng trả lời đầy đủ các câu hỏi trong nhóm \"${group.title}\"."
                group.kieuKiemTra == 1 && !anyAnswered ->
                    "Vui lòng trả lời ít nhất một câu trong nhóm \"${group.title}\"."
                else -> null
            }
            if (groupError != null) {
                _survey.update { it.copy(message = groupError, messageIsError = true) }
                return
            }
            for (question in visible) {
                val key = surveyKey(group, question)
                val answer = state.answers[key].orEmpty().trim()
                if (question.isBatBuoc && answer.isEmpty()) {
                    _survey.update {
                        it.copy(
                            message = "Câu hỏi \"${question.questionText}\" là câu bắt buộc.",
                            messageIsError = true
                        )
                    }
                    return
                }
                if (question.kieuTraLoi == 8 && answer.isNotEmpty() && !emailRegex.matches(answer)) {
                    _survey.update {
                        it.copy(
                            message = "Câu hỏi \"${question.questionText}\" cần nhập địa chỉ email hợp lệ.",
                            messageIsError = true
                        )
                    }
                    return
                }
            }
            for (question in visible) {
                val key = surveyKey(group, question)
                val thuTu = question.thuTuCauHoi?.takeIf { it.isNotBlank() }
                    ?: (question.rawIndex + 1).toString()
                answersList += Triple(
                    thuTu,
                    state.answers[key].orEmpty().trim(),
                    state.otherAnswers[key].orEmpty().trim()
                )
            }
        }
        if (answersList.isEmpty()) {
            _survey.update {
                it.copy(message = "Phiếu đánh giá không có câu hỏi nào để trả lời.", messageIsError = true)
            }
            return
        }
        val dapVienId = state.activeDapVienId ?: detail.dapVienId
        _survey.update { it.copy(submitting = true, message = null) }
        launchCatching("surveySubmit", onError = { msg ->
            _survey.update { it.copy(submitting = false, message = msg, messageIsError = true) }
        }) {
            val response = repository.saveSurveyAnswers(formId, targetId, dapVienId, answersList)
            FeatureJson.businessError(response, "Gửi khảo sát đánh giá không thành công.")
                ?.let { throw vn.edu.dhcnthainguyen.data.PortalException(it) }
            if (response.isJsonPrimitive) {
                val p = response.asJsonPrimitive
                val failed = (p.isBoolean && !p.asBoolean) ||
                    (p.isString && p.asString.trim().lowercase() in setOf("", "false", "0")) ||
                    (p.isNumber && p.asString.trim() == "0")
                if (failed) throw vn.edu.dhcnthainguyen.data.PortalException("Gửi khảo sát đánh giá không thành công.")
            }
            val forms = runCatching { repository.getSurveyForms() }.getOrNull() ?: state.forms
            _survey.update {
                it.copy(
                    forms = forms,
                    submitting = false,
                    activeFormId = null,
                    activeTargetId = null,
                    activeDapVienId = null,
                    detail = null,
                    loadingDetail = false,
                    detailError = null,
                    answers = emptyMap(),
                    otherAnswers = emptyMap(),
                    message = "Đã gửi khảo sát đánh giá.",
                    messageIsError = false
                )
            }
        }
    }

    fun dismissSurveyMessage() {
        _survey.update { it.copy(message = null, messageIsError = false) }
    }

    private fun surveyKey(group: SurveyGroup, question: SurveyQuestion): String =
        "${group.key}:q${question.rawIndex}"
}

internal fun registrationGroupKey(group: RegistrationGroup): String =
    "g:${group.idToHoc}:${group.maMon}:${group.nhomTo}"

internal fun registeredCourseKey(course: RegisteredCourse): String =
    "c:${course.idToHoc}:${course.maMon}:${course.nhomTo}"

private fun CertificateUiState.withResetCertificateForm(): CertificateUiState = copy(
    selectedTypeId = null,
    reason = "",
    extraAnswers = emptyMap(),
    soLuongBangDiem = "",
    tuHocKy = null,
    denHocKy = null,
    soTienDeNghi = "",
    nganHang = "",
    chiNhanh = "",
    soTaiKhoan = "",
    tenChuTaiKhoan = "",
    paymentMethod = "direct",
    filenameMinhChung = null,
    fileMinhChungBase64 = null,
    filenameThanhToan = null,
    fileThanhToanBase64 = null,
    filenameThongTin = null,
    fileThongTinBase64 = null,
    guideLoading = false,
    guide = null,
    formError = null
)

private val DdMmYyyy: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private val StrictDdMmYyyy: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT)

private val FeedbackTimeFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

/** Chuẩn hoá chuỗi ngày về dd/MM/yyyy; trả null nếu không hợp lệ. */
internal fun normalizeDdMmYyyy(raw: String): String? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    val date = runCatching { LocalDate.parse(value, StrictDdMmYyyy) }.getOrNull()
        ?: runCatching { LocalDate.parse(value.take(10)) }.getOrNull()
        ?: return null
    return date.format(DdMmYyyy)
}

private fun parseDate(raw: String?): LocalDate? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    runCatching { return LocalDate.parse(value.take(10), DdMmYyyy) }
    runCatching { return LocalDate.parse(value.take(10)) }
    return null
}
