/**
 * Bản SessionStore lưu trong bộ nhớ dùng cho unit test repository, không cần Android Keystore.
 */
package vn.edu.dhcnthainguyen.data

/** Bản lưu phiên trong bộ nhớ để test repository không cần Android Keystore. */
class InMemorySessionStore : SessionStore {
    override var accessToken: String? = null
    override var refreshToken: String? = null
    override var idpc: String? = null
    override var userName: String? = null
    override var displayName: String? = null
    override var otpPending: Boolean = false
    override var isSeeded: Boolean = false
    override var seenIds: Set<String> = emptySet()
    override var cachedItemsJson: String? = null
    override var cachedTotalItems: Int = 0
    override var lastSyncAt: Long = 0L
    override var cachedTimetableJson: String? = null
    override var cachedTimetableWeekKey: String? = null
    override var cachedExamJson: String? = null
    override var cachedProfileJson: String? = null
}
