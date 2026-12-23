/**
 * Interface lưu phiên đăng nhập, token, idpc, cache thông báo và tập id đã thấy; chứa logic seed/giới hạn 1000 id để test được không cần Android.
 */
package vn.edu.dhcnthainguyen.data

/**
 * Hợp đồng lưu trữ phiên đăng nhập + trạng thái đồng bộ thông báo.
 * Tách interface để repository có thể test bằng bộ nhớ (không cần Android Keystore).
 */
interface SessionStore {
    var accessToken: String?
    var refreshToken: String?
    var idpc: String?
    var userName: String?
    var displayName: String?
    var otpPending: Boolean
    var isSeeded: Boolean
    var seenIds: Set<String>
    var cachedItemsJson: String?
    var cachedTotalItems: Int
    var lastSyncAt: Long
    /** Cache TKB tuần hiện tại (JSON) kèm mốc thứ 2 đầu tuần để tự xoá khi sang tuần mới. */
    var cachedTimetableJson: String?
    var cachedTimetableWeekKey: String?
    /** Cache lịch thi theo học kỳ/giữa kỳ cuối kỳ (JSON). */
    var cachedExamJson: String?
    /** Cache lý lịch sinh viên (JSON) để xem khi không có mạng. */
    var cachedProfileJson: String?

    /** Chỉ coi là đã đăng nhập khi có token và không còn chờ xác thực OTP. */
    val isLoggedIn: Boolean
        get() = !accessToken.isNullOrBlank() && !otpPending

    /** Lưu/cập nhật token. Khi refresh, các field server không trả lại sẽ giữ giá trị cũ. */
    fun saveAuth(login: LoginResponse) {
        accessToken = login.accessToken ?: accessToken
        refreshToken = login.refreshToken ?: refreshToken
        idpc = login.idpc ?: idpc
        userName = login.userName ?: userName
        displayName = login.displayName ?: displayName
    }

    /** Xoá trạng thái đồng bộ để lần đăng nhập sau không bắn loạt thông báo cũ. */
    fun resetSyncState() {
        isSeeded = false
        seenIds = emptySet()
        cachedItemsJson = null
        cachedTotalItems = 0
        lastSyncAt = 0L
        cachedTimetableJson = null
        cachedTimetableWeekKey = null
        cachedExamJson = null
        cachedProfileJson = null
    }

    fun clearAuth() {
        accessToken = null
        refreshToken = null
        idpc = null
        userName = null
        displayName = null
        otpPending = false
        resetSyncState()
    }

    fun clearAll() = clearAuth()

    /**
     * Ghi nhận các id đã thấy. Lần đầu (chưa seed) chỉ ghi nhận để không báo thông báo cũ.
     *
     * Giới hạn MAX_SEEN_IDS để prefs không phình vô hạn. Khi vượt giới hạn, các id của lần ghi
     * nhận hiện tại (thường là trang 1 mới nhất) luôn được giữ lại trước, id cũ bị loại bớt;
     * nhờ vậy một thông báo vẫn còn trên trang 1 không bị báo trùng ở lần poll sau.
     */
    fun recordSeen(ids: Collection<String>) {
        val clean = ids.filter { it.isNotBlank() }.distinct()
        if (!isSeeded) {
            seenIds = clean.toSet()
            isSeeded = true
            return
        }
        if (clean.isEmpty()) return
        val merged = LinkedHashSet<String>(clean.size + seenIds.size)
        merged.addAll(clean)
        merged.addAll(seenIds)
        seenIds = if (merged.size > MAX_SEEN_IDS) {
            merged.take(MAX_SEEN_IDS).toSet()
        } else {
            merged
        }
    }

    companion object {
        const val MAX_SEEN_IDS = 1000
    }
}
