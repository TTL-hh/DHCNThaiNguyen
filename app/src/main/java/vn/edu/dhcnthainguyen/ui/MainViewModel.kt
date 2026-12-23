/**
 * ViewModel cho đăng nhập/OTP, danh sách thông báo (tải, lọc, phân trang, cache), đánh dấu đã đọc và đồng bộ nhắc lịch.
 */
package vn.edu.dhcnthainguyen.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.dhcnthainguyen.BuildConfig
import vn.edu.dhcnthainguyen.DhcnApp
import vn.edu.dhcnthainguyen.calendar.CalendarSyncResult
import vn.edu.dhcnthainguyen.data.NotificationItem
import vn.edu.dhcnthainguyen.data.OtpCheckResult
import vn.edu.dhcnthainguyen.data.OtpRequiredException
import vn.edu.dhcnthainguyen.data.PortalException
import vn.edu.dhcnthainguyen.data.SessionExpiredException
import vn.edu.dhcnthainguyen.data.TimetableWeekPolicy
import vn.edu.dhcnthainguyen.work.WorkScheduler
import java.time.LocalDate

enum class NotificationFilter { ALL, UNREAD }

data class OtpUiState(
    val email: String? = null,
    val message: String? = null,
    val submitting: Boolean = false,
    val error: String? = null
)

data class MainUiState(
    val loggedIn: Boolean = false,
    val loggingIn: Boolean = false,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val items: List<NotificationItem> = emptyList(),
    val totalItems: Int = 0,
    val filter: NotificationFilter = NotificationFilter.ALL,
    val error: String? = null,
    val otp: OtpUiState? = null,
    val selectedId: String? = null,
    val lastSyncAt: Long = 0L,
    val userName: String? = null,
    val displayName: String? = null,
    val calendarSyncEnabled: Boolean = false,
    val calendarPermissionGranted: Boolean = false,
    val calendarSyncedCount: Int = 0,
    val calendarNotice: String? = null
) {
    val unreadCount: Int
        get() = items.count { !it.isRead }

    val visibleItems: List<NotificationItem>
        get() = when (filter) {
            NotificationFilter.ALL -> items
            NotificationFilter.UNREAD -> items.filter { !it.isRead }
        }

    val selectedItem: NotificationItem?
        get() = selectedId?.let { id -> items.firstOrNull { it.id == id } }

    val canLoadMore: Boolean
        get() = items.isNotEmpty() && items.size < totalItems
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DhcnApp

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var calendarSyncJob: Job? = null
    private var timetableWeekJob: Job? = null
    private var pendingOpenId: String? = null
    private var loadedPage: Int = 1

    init {
        if (app.session.isLoggedIn) {
            val cached = app.repository.readCachedNotifications()
            _uiState.value = MainUiState(
                loggedIn = true,
                items = cached,
                totalItems = maxOf(app.session.cachedTotalItems, cached.size),
                lastSyncAt = app.session.lastSyncAt,
                userName = app.session.userName,
                displayName = app.session.displayName,
                calendarSyncEnabled = app.calendarReminders.isEnabled,
                calendarPermissionGranted = app.calendarReminders.hasPermission(),
                calendarSyncedCount = app.calendarReminders.syncedCount
            )
            refresh()
        }
    }

    // ---------------------------------------------------------------------
    // Đăng nhập + OTP
    // ---------------------------------------------------------------------

    fun login(username: String, password: String) {
        val user = username.trim()
        if (user.isEmpty() || password.isEmpty() || _uiState.value.loggingIn) return

        viewModelScope.launch {
            _uiState.update { it.copy(loggingIn = true, error = null, otp = null) }
            try {
                app.repository.login(user, password)
                when (val result = app.repository.checkOtpStatus()) {
                    OtpCheckResult.Verified -> finishLogin()
                    is OtpCheckResult.Challenge -> {
                        val email = result.email
                        _uiState.update {
                            it.copy(
                                loggingIn = false,
                                otp = OtpUiState(
                                    email = email,
                                    message = "Mã OTP gồm 6 chữ số đã được gửi tới email " +
                                        (email ?: "đăng ký của bạn") + "."
                                )
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure("login", e)
                // Không giữ lại token nếu chưa hoàn tất bước kiểm tra OTP.
                app.session.clearAuth()
                _uiState.update {
                    it.copy(loggingIn = false, error = e.userMessage())
                }
            }
        }
    }

    fun validateOtp(code: String) {
        val otp = _uiState.value.otp ?: return
        if (otp.submitting || code.length != OTP_LENGTH) return

        viewModelScope.launch {
            _uiState.update { it.copy(otp = it.otp?.copy(submitting = true, error = null)) }
            try {
                app.repository.validateOtp(code)
                // Người dùng có thể đã quay lại màn hình đăng nhập trong lúc chờ.
                if (_uiState.value.otp == null) return@launch
                finishLogin()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure("validateOtp", e)
                _uiState.update {
                    it.copy(otp = it.otp?.copy(submitting = false, error = e.userMessage()))
                }
            }
        }
    }

    fun resendOtp() {
        val otp = _uiState.value.otp ?: return
        if (otp.submitting) return

        viewModelScope.launch {
            _uiState.update { it.copy(otp = it.otp?.copy(submitting = true, error = null)) }
            try {
                when (val result = app.repository.sendOtp()) {
                    OtpCheckResult.Verified -> {
                        if (_uiState.value.otp == null) return@launch
                        finishLogin()
                    }
                    is OtpCheckResult.Challenge -> {
                        val email = result.email ?: otp.email
                        _uiState.update {
                            it.copy(
                                otp = it.otp?.copy(
                                    submitting = false,
                                    email = email,
                                    message = "Đã gửi lại mã OTP tới email " +
                                        (email ?: "đăng ký của bạn") + ".",
                                    error = null
                                )
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure("resendOtp", e)
                _uiState.update {
                    it.copy(otp = it.otp?.copy(submitting = false, error = e.userMessage()))
                }
            }
        }
    }

    fun cancelOtp() {
        app.session.clearAuth()
        _uiState.update { it.copy(otp = null, loggingIn = false, error = null) }
    }

    private fun finishLogin() {
        app.session.otpPending = false
        WorkScheduler.scheduleAll(app)
        loadedPage = 1
        _uiState.value = MainUiState(
            loggedIn = true,
            userName = app.session.userName,
            displayName = app.session.displayName,
            calendarSyncEnabled = app.calendarReminders.isEnabled,
            calendarPermissionGranted = app.calendarReminders.hasPermission(),
            calendarSyncedCount = app.calendarReminders.syncedCount
        )
        refresh()
    }

    // ---------------------------------------------------------------------
    // Danh sách thông báo
    // ---------------------------------------------------------------------

    fun refresh() {
        if (!app.session.isLoggedIn) return
        if (refreshJob?.isActive == true) return

        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(refreshing = true, error = null) }
            try {
                val data = app.repository.getNotifications(page = 1, limit = PAGE_SIZE)
                val items = data.items.distinctBy { it.id ?: System.identityHashCode(it) }
                val total = maxOf(data.totalItems, items.size)

                app.session.recordSeen(items.mapNotNull { it.id?.takeIf(String::isNotBlank) })
                app.repository.cacheNotifications(items, total)
                loadedPage = 1

                _uiState.update {
                    it.copy(
                        loggedIn = true,
                        refreshing = false,
                        loadingMore = false,
                        items = items,
                        totalItems = total,
                        lastSyncAt = app.session.lastSyncAt,
                        userName = app.session.userName,
                        displayName = app.session.displayName,
                        error = null
                    )
                }
                // Tự động thêm nhắc lịch cho thông báo có mốc ngày (nếu người dùng đã bật).
                syncCalendarNotifications()
                // Nếu người dùng bấm vào notification hệ thống thì mở đúng thông báo đó.
                if (!tryOpenPending()) {
                    pendingOpenId = null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SessionExpiredException) {
                logFailure("refresh", e)
                handleSessionExpired(e.message)
            } catch (e: OtpRequiredException) {
                logFailure("refresh", e)
                handleOtpRequired(e.message)
            } catch (e: Exception) {
                logFailure("refresh", e)
                _uiState.update {
                    it.copy(refreshing = false, error = e.userMessage())
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (!state.loggedIn || state.refreshing || state.loadingMore || !state.canLoadMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(loadingMore = true, error = null) }
            val nextPage = loadedPage + 1
            try {
                val data = app.repository.getNotifications(page = nextPage, limit = PAGE_SIZE)
                val current = _uiState.value.items
                val merged = (current + data.items)
                    .distinctBy { it.id ?: System.identityHashCode(it) }
                val total = maxOf(data.totalItems, merged.size)

                // Không gọi recordSeen cho các trang cũ: worker chỉ so id của trang 1 mới nhất,
                // và việc ghi id cũ vào đây có thể đẩy id trang 1 ra khỏi giới hạn seen_ids.
                app.repository.cacheNotifications(merged, total)
                loadedPage = nextPage

                _uiState.update {
                    it.copy(
                        loadingMore = false,
                        items = merged,
                        // Nếu server trả trang rỗng thì dừng nút "Tải thêm".
                        totalItems = if (data.items.isEmpty()) merged.size else total,
                        lastSyncAt = app.session.lastSyncAt,
                        error = null
                    )
                }
                syncCalendarNotifications()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SessionExpiredException) {
                logFailure("loadMore", e)
                handleSessionExpired(e.message)
            } catch (e: OtpRequiredException) {
                logFailure("loadMore", e)
                handleOtpRequired(e.message)
            } catch (e: Exception) {
                logFailure("loadMore", e)
                _uiState.update {
                    it.copy(loadingMore = false, error = e.userMessage())
                }
            }
        }
    }

    fun setFilter(filter: NotificationFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    // ---------------------------------------------------------------------
    // Nhắc lịch cho thông báo có mốc "từ ... đến ..."
    // ---------------------------------------------------------------------

    /** Cập nhật trạng thái quyền/đã bật (gọi khi Activity resume). */
    fun refreshCalendarState() {
        _uiState.update {
            it.copy(
                calendarSyncEnabled = app.calendarReminders.isEnabled,
                calendarPermissionGranted = app.calendarReminders.hasPermission(),
                calendarSyncedCount = app.calendarReminders.syncedCount
            )
        }
    }

    fun enableCalendarSync() {
        app.calendarReminders.isEnabled = true
        _uiState.update {
            it.copy(
                calendarSyncEnabled = true,
                calendarPermissionGranted = app.calendarReminders.hasPermission(),
                calendarNotice = null
            )
        }
        syncCalendarNotifications()
    }

    fun disableCalendarSync() {
        app.calendarReminders.isEnabled = false
        _uiState.update { it.copy(calendarSyncEnabled = false, calendarNotice = null) }
    }

    fun onCalendarPermissionResult(granted: Boolean) {
        if (granted) {
            app.calendarReminders.isEnabled = true
            _uiState.update {
                it.copy(
                    calendarSyncEnabled = true,
                    calendarPermissionGranted = true,
                    calendarNotice = null
                )
            }
            syncCalendarNotifications(showResult = true)
        } else {
            app.calendarReminders.isEnabled = false
            _uiState.update {
                it.copy(
                    calendarSyncEnabled = false,
                    calendarPermissionGranted = false,
                    calendarNotice = "Cần quyền lịch để thêm nhắc lịch. Bạn có thể cấp lại trong Cài đặt."
                )
            }
        }
    }

    fun syncCalendarNow() {
        syncCalendarNotifications(showResult = true)
    }

    fun dismissCalendarNotice() {
        _uiState.update { it.copy(calendarNotice = null) }
    }

    private fun syncCalendarNotifications(showResult: Boolean = false) {
        if (!app.calendarReminders.isEnabled) return
        if (!app.calendarReminders.hasPermission()) {
            if (showResult) {
                _uiState.update {
                    it.copy(calendarNotice = "Chưa được cấp quyền lịch.")
                }
            }
            return
        }
        val items = _uiState.value.items
        val hasCachedExams = app.repository.readCachedExams()?.data != null
        if (items.isEmpty() && !hasCachedExams) {
            if (showResult) {
                _uiState.update { it.copy(calendarNotice = "Chưa có thông báo hoặc lịch thi để đồng bộ.") }
            }
            return
        }
        if (calendarSyncJob?.isActive == true) return

        calendarSyncJob = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val notifyResult = app.calendarReminders.sync(items)
                val examData = app.repository.readCachedExams()?.data
                val examResult = if (examData != null) {
                    app.calendarReminders.syncExams(examData)
                } else {
                    CalendarSyncResult(0, notifyResult.totalSynced)
                }
                CalendarSyncResult(
                    added = notifyResult.added + examResult.added,
                    totalSynced = maxOf(notifyResult.totalSynced, examResult.totalSynced),
                    error = notifyResult.error ?: examResult.error
                )
            }
            _uiState.update { state ->
                state.copy(
                    calendarSyncedCount = result.totalSynced,
                    calendarPermissionGranted = app.calendarReminders.hasPermission(),
                    calendarNotice = when {
                        result.error != null -> result.error
                        result.added > 0 -> "Đã thêm ${result.added} nhắc lịch."
                        showResult -> "Không có mốc mới cần thêm."
                        else -> state.calendarNotice
                    }
                )
            }
        }
    }

    // ---------------------------------------------------------------------
    // Chi tiết + đánh dấu đã đọc
    // ---------------------------------------------------------------------

    fun openNotification(item: NotificationItem) {
        val id = item.id ?: return
        _uiState.update { it.copy(selectedId = id) }
        if (!item.isRead) {
            markRead(id)
        }
    }

    fun closeNotification() {
        _uiState.update { it.copy(selectedId = null) }
    }

    private fun markRead(id: String) {
        // Cập nhật lạc quan để UI phản hồi ngay.
        _uiState.update { state ->
            state.copy(items = state.items.map { if (it.id == id) it.copy(isRead = true) else it })
        }
        persistCache()

        viewModelScope.launch {
            try {
                val updated = app.repository.markRead(id)
                val serverItems = updated?.items.orEmpty()
                if (serverItems.isNotEmpty()) {
                    val serverById = serverItems.associateBy { it.id }
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.map { item ->
                                val server = serverById[item.id] ?: return@map item
                                item.copy(
                                    isRead = item.isRead || server.isRead,
                                    mustView = server.mustView,
                                    reply = server.reply ?: item.reply
                                )
                            }
                        )
                    }
                    persistCache()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SessionExpiredException) {
                handleSessionExpired(e.message)
            } catch (e: OtpRequiredException) {
                handleOtpRequired(e.message)
            } catch (_: Exception) {
                // Giữ trạng thái đã đọc tạm thời; lần làm mới sau sẽ đồng bộ lại với server.
            }
        }
    }

    private fun persistCache() {
        val state = _uiState.value
        if (!state.loggedIn) return
        app.repository.cacheNotifications(state.items, state.totalItems)
        _uiState.update { it.copy(lastSyncAt = app.session.lastSyncAt) }
    }

    // ---------------------------------------------------------------------
    // Mở từ notification hệ thống
    // ---------------------------------------------------------------------

    fun onOpenNotificationRequested(notificationId: String) {
        pendingOpenId = notificationId
        if (tryOpenPending()) return
        // Chưa có trong cache: làm mới để lấy danh sách mới nhất rồi mở.
        if (app.session.isLoggedIn) {
            refresh()
        }
    }

    private fun tryOpenPending(): Boolean {
        val id = pendingOpenId ?: return false
        val item = _uiState.value.items.firstOrNull { it.id == id } ?: return false
        pendingOpenId = null
        openNotification(item)
        return true
    }

    // ---------------------------------------------------------------------
    // Vòng đời / đăng xuất
    // ---------------------------------------------------------------------

    /** Gọi khi Activity resume: tự làm mới nếu dữ liệu đã cũ (tránh gọi trùng khi mới mở). */
    fun onAppResumed() {
        val state = _uiState.value
        if (!state.loggedIn) return
        // Worker chạy nền có thể đã xoá phiên (refresh token hết hạn / cần OTP).
        if (!app.session.isLoggedIn) {
            handleSessionExpired(null)
            return
        }
        if (state.refreshing) return
        // Sang tuần mới (thứ 2): xoá TKB tuần trước và tự cập nhật TKB tuần này.
        val cachedWeek = app.session.cachedTimetableWeekKey
        if (!cachedWeek.isNullOrBlank() &&
            TimetableWeekPolicy.isNewWeek(cachedWeek, LocalDate.now()) &&
            timetableWeekJob?.isActive != true
        ) {
            timetableWeekJob = viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    runCatching { app.repository.refreshTimetableForNewWeek() }
                }
            }
        }
        val now = System.currentTimeMillis()
        val stale = state.lastSyncAt == 0L || now - state.lastSyncAt > AUTO_REFRESH_INTERVAL_MS
        if (stale) refresh()
    }

    fun logout() {
        refreshJob?.cancel()
        refreshJob = null
        calendarSyncJob?.cancel()
        calendarSyncJob = null
        timetableWeekJob?.cancel()
        timetableWeekJob = null
        WorkScheduler.cancelAll(app)
        app.session.clearAll()
        pendingOpenId = null
        loadedPage = 1
        _uiState.value = MainUiState()
    }

    /** Phiên hết hạn hoặc cần OTP phát hiện từ các màn hình tính năng khác. */
    fun onSessionInvalidated(message: String?) {
        if (!_uiState.value.loggedIn) {
            app.session.clearAuth()
            _uiState.update { it.copy(otp = null) }
            return
        }
        handleSessionExpired(message)
    }

    private fun handleSessionExpired(message: String?) {
        if (!_uiState.value.loggedIn) return
        WorkScheduler.cancelAll(app)
        app.session.clearAuth()
        pendingOpenId = null
        loadedPage = 1
        _uiState.value = MainUiState(
            loggedIn = false,
            error = message ?: "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.",
            calendarSyncEnabled = app.calendarReminders.isEnabled,
            calendarPermissionGranted = app.calendarReminders.hasPermission(),
            calendarSyncedCount = app.calendarReminders.syncedCount
        )
    }

    private fun handleOtpRequired(message: String?) {
        if (!_uiState.value.loggedIn) return
        WorkScheduler.cancelAll(app)
        app.session.clearAuth()
        pendingOpenId = null
        loadedPage = 1
        _uiState.value = MainUiState(
            loggedIn = false,
            error = message ?: "Phiên đăng nhập cần xác thực OTP. Vui lòng đăng nhập lại.",
            calendarSyncEnabled = app.calendarReminders.isEnabled,
            calendarPermissionGranted = app.calendarReminders.hasPermission(),
            calendarSyncedCount = app.calendarReminders.syncedCount
        )
    }

    private fun logFailure(step: String, e: Exception) {
        if (BuildConfig.LOG_RAW_AUTH) {
            Log.d("TnutPortal", "$step failed: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun Exception.userMessage(): String = when (this) {
        is PortalException, is SessionExpiredException, is OtpRequiredException ->
            message?.takeIf { it.isNotBlank() } ?: "Đã có lỗi xảy ra. Vui lòng thử lại."
        else -> "Đã có lỗi xảy ra. Vui lòng kiểm tra kết nối và thử lại."
    }

    companion object {
        const val PAGE_SIZE = 50
        const val OTP_LENGTH = 6
        private const val AUTO_REFRESH_INTERVAL_MS = 30_000L
    }
}
