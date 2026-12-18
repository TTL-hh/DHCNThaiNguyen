/**
 * Unit test cho logic seed/recordSeen, giới hạn 1000 id, giữ field khi refresh và reset khi clearAuth.
 */
package vn.edu.dhcnthainguyen.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStoreTest {

    @Test
    fun `isLoggedIn requires token and finished otp`() {
        val session = InMemorySessionStore()
        assertFalse(session.isLoggedIn)

        session.accessToken = "token"
        assertTrue(session.isLoggedIn)

        session.otpPending = true
        assertFalse(session.isLoggedIn)

        session.accessToken = "  "
        session.otpPending = false
        assertFalse(session.isLoggedIn)
    }

    @Test
    fun `first recordSeen only seeds and does not report old notifications`() {
        val session = InMemorySessionStore()

        session.recordSeen(listOf("1", "2"))

        assertTrue(session.isSeeded)
        assertEquals(setOf("1", "2"), session.seenIds)
    }

    @Test
    fun `recordSeen after seeding merges new ids`() {
        val session = InMemorySessionStore()
        session.recordSeen(listOf("1", "2"))

        session.recordSeen(listOf("2", "3", " "))

        assertEquals(setOf("1", "2", "3"), session.seenIds)
    }

    @Test
    fun `recordSeen caps stored ids at MAX_SEEN_IDS and always keeps current ids`() {
        val session = InMemorySessionStore()
        session.recordSeen((1..SessionStore.MAX_SEEN_IDS).map(Int::toString))

        val currentIds = (SessionStore.MAX_SEEN_IDS + 1..SessionStore.MAX_SEEN_IDS + 5).map(Int::toString)
        session.recordSeen(currentIds)

        assertEquals(SessionStore.MAX_SEEN_IDS, session.seenIds.size)
        // Toàn bộ id của lần ghi nhận mới nhất phải còn trong tập, nếu không worker sẽ báo trùng.
        assertTrue(session.seenIds.containsAll(currentIds))
        // Đúng 5 id mới được thêm và 995 id cũ được giữ lại; 5 id cũ bất kỳ bị loại bớt.
        val oldKept = (1..SessionStore.MAX_SEEN_IDS).count { it.toString() in session.seenIds }
        assertEquals(SessionStore.MAX_SEEN_IDS - currentIds.size, oldKept)

        // Ghi nhận lặp lại cùng trang 1 không làm mất id nào và không tăng kích thước tập.
        session.recordSeen(currentIds.reversed())
        assertEquals(SessionStore.MAX_SEEN_IDS, session.seenIds.size)
        assertTrue(session.seenIds.containsAll(currentIds))
    }

    @Test
    fun `saveAuth keeps existing values when refresh returns only access token`() {
        val session = InMemorySessionStore()
        session.saveAuth(
            LoginResponse(
                accessToken = "a1",
                refreshToken = "r1",
                idpc = "id1",
                userName = "sv01",
                fullName = "Nguyễn Văn A"
            )
        )

        session.saveAuth(LoginResponse(accessToken = "a2"))

        assertEquals("a2", session.accessToken)
        assertEquals("r1", session.refreshToken)
        assertEquals("id1", session.idpc)
        assertEquals("sv01", session.userName)
        assertEquals("Nguyễn Văn A", session.displayName)
    }

    @Test
    fun `clearAuth resets sync state so next login does not alert old items`() {
        val session = InMemorySessionStore()
        session.saveAuth(LoginResponse(accessToken = "a1", refreshToken = "r1"))
        session.recordSeen(listOf("1", "2"))
        session.cachedItemsJson = "[]"
        session.cachedTotalItems = 2
        session.lastSyncAt = 123L

        session.clearAll()

        assertFalse(session.isLoggedIn)
        assertFalse(session.isSeeded)
        assertTrue(session.seenIds.isEmpty())
        assertEquals(null, session.cachedItemsJson)
        assertEquals(0, session.cachedTotalItems)
        assertEquals(0L, session.lastSyncAt)
    }
}
