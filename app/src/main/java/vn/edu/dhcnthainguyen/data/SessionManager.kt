/**
 * Cài đặt SessionStore bằng EncryptedSharedPreferences (mã hóa token bằng Android Keystore) và lưu trạng thái đồng bộ/cache.
 */
package vn.edu.dhcnthainguyen.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Lưu token và trạng thái đồng bộ trong EncryptedSharedPreferences (mã hoá bằng Android Keystore).
 * Không lưu mật khẩu người dùng.
 *
 * Lưu ý: Jetpack Security Crypto đã bị đánh dấu deprecated từ bản 1.1.0 nhưng vẫn là cách gọn nhất
 * để mã hoá SharedPreferences bằng AES256_GCM/AES256_SIV; có thể thay bằng DataStore + Keystore
 * nếu cần.
 */
@Suppress("DEPRECATION")
class SessionManager(context: Context) : SessionStore {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context.applicationContext,
        PREFS_NAME,
        MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    override var accessToken: String?
        get() = prefs.getString(KEY_ACCESS_TOKEN, null)
        set(value) = prefs.edit { putString(KEY_ACCESS_TOKEN, value) }

    override var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH_TOKEN, null)
        set(value) = prefs.edit { putString(KEY_REFRESH_TOKEN, value) }

    override var idpc: String?
        get() = prefs.getString(KEY_IDPC, null)
        set(value) = prefs.edit { putString(KEY_IDPC, value) }

    override var userName: String?
        get() = prefs.getString(KEY_USER_NAME, null)
        set(value) = prefs.edit { putString(KEY_USER_NAME, value) }

    override var displayName: String?
        get() = prefs.getString(KEY_DISPLAY_NAME, null)
        set(value) = prefs.edit { putString(KEY_DISPLAY_NAME, value) }

    override var otpPending: Boolean
        get() = prefs.getBoolean(KEY_OTP_PENDING, false)
        set(value) = prefs.edit { putBoolean(KEY_OTP_PENDING, value) }

    override var isSeeded: Boolean
        get() = prefs.getBoolean(KEY_SEEDED, false)
        set(value) = prefs.edit { putBoolean(KEY_SEEDED, value) }

    override var seenIds: Set<String>
        get() = prefs.getStringSet(KEY_SEEN_IDS, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit(commit = true) { putStringSet(KEY_SEEN_IDS, HashSet(value)) }

    override var cachedItemsJson: String?
        get() = prefs.getString(KEY_CACHED_ITEMS, null)
        set(value) = prefs.edit { putString(KEY_CACHED_ITEMS, value) }

    override var cachedTotalItems: Int
        get() = prefs.getInt(KEY_CACHED_TOTAL, 0)
        set(value) = prefs.edit { putInt(KEY_CACHED_TOTAL, value) }

    override var lastSyncAt: Long
        get() = prefs.getLong(KEY_LAST_SYNC, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_SYNC, value) }

    override var cachedTimetableJson: String?
        get() = prefs.getString(KEY_CACHED_TIMETABLE, null)
        set(value) = prefs.edit { putString(KEY_CACHED_TIMETABLE, value) }

    override var cachedTimetableWeekKey: String?
        get() = prefs.getString(KEY_CACHED_TIMETABLE_WEEK, null)
        set(value) = prefs.edit { putString(KEY_CACHED_TIMETABLE_WEEK, value) }

    override var cachedExamJson: String?
        get() = prefs.getString(KEY_CACHED_EXAM, null)
        set(value) = prefs.edit { putString(KEY_CACHED_EXAM, value) }

    override var cachedProfileJson: String?
        get() = prefs.getString(KEY_CACHED_PROFILE, null)
        set(value) = prefs.edit { putString(KEY_CACHED_PROFILE, value) }

    private companion object {
        const val PREFS_NAME = "tnut_session"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_IDPC = "idpc"
        const val KEY_USER_NAME = "user_name"
        const val KEY_DISPLAY_NAME = "display_name"
        const val KEY_OTP_PENDING = "otp_pending"
        const val KEY_SEEDED = "seeded"
        const val KEY_SEEN_IDS = "seen_ids"
        const val KEY_CACHED_ITEMS = "cached_items"
        const val KEY_CACHED_TOTAL = "cached_total"
        const val KEY_LAST_SYNC = "last_sync"
        const val KEY_CACHED_TIMETABLE = "cached_timetable"
        const val KEY_CACHED_TIMETABLE_WEEK = "cached_timetable_week"
        const val KEY_CACHED_EXAM = "cached_exam"
        const val KEY_CACHED_PROFILE = "cached_profile"
    }
}
