/**
 * Unit test cho PortalRepository: login/OTP, refresh token khi 401, lỗi phiên, markRead, cache và refresh khi gọi API.
 */
package vn.edu.dhcnthainguyen.data

import com.google.gson.GsonBuilder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class PortalRepositoryTest {

    private lateinit var api: FakePortalApi
    private lateinit var session: InMemorySessionStore
    private lateinit var repository: PortalRepository

    @Before
    fun setUp() {
        api = FakePortalApi()
        session = InMemorySessionStore()
        repository = PortalRepository(api, session, GsonBuilder().serializeNulls().create())
    }

    private fun loginResponse(
        access: String? = "access-1",
        refresh: String? = "refresh-1",
        fullName: String? = "Nguyễn Văn A"
    ) = LoginResponse(
        accessToken = access,
        refreshToken = refresh,
        idpc = "idpc-9",
        userName = "sv01",
        fullName = fullName,
        email = "sv01@student.tnut.edu.vn"
    )

    private fun seedLoggedIn(access: String = "access-1", refresh: String? = "refresh-1") {
        session.saveAuth(loginResponse(access = access, refresh = refresh))
        session.otpPending = false
        session.isSeeded = true
    }

    // ------------------------------------------------------------------
    // Đăng nhập / OTP
    // ------------------------------------------------------------------

    @Test
    fun `login sends portal fields and keeps session pending OTP`() = runTest {
        api.loginHandler = { _, _, _, _, _, _ -> Response.success(loginResponse()) }

        val result = repository.login("sv01", "secret")

        assertEquals("sv01", result.userName)
        val call = api.loginCalls.single()
        assertEquals("password", call[0])
        assertEquals("sv01", call[1])
        assertEquals("secret", call[2])
        assertEquals("https://portal.tnut.edu.vn/#/home", call[3])
        assertEquals("", call[4])
        assertEquals(1, call[5])

        assertEquals("access-1", session.accessToken)
        assertEquals("refresh-1", session.refreshToken)
        assertEquals("idpc-9", session.idpc)
        assertEquals("Nguyễn Văn A", session.displayName)
        assertTrue(session.otpPending)
        // Chưa xác thực OTP xong thì chưa coi là đã đăng nhập.
        assertFalse(session.isLoggedIn)
    }

    @Test
    fun `login failure surfaces server message from error body`() = runTest {
        api.loginHandler = { _, _, _, _, _, _ ->
            errorResponse(400, """{"error":"invalid_grant","error_description":"Tài khoản hoặc mật khẩu không đúng"}""")
        }

        val error = expectThrows<PortalException> { repository.login("sv01", "wrong") }
        assertEquals("Tài khoản hoặc mật khẩu không đúng", error.message)
        assertNull(session.accessToken)
    }

    @Test
    fun `login failure with empty body falls back to friendly default`() = runTest {
        api.loginHandler = { _, _, _, _, _, _ -> Response.error(401, jsonBody("")) }

        val error = expectThrows<PortalException> { repository.login("sv01", "wrong") }
        assertEquals("Tài khoản hoặc mật khẩu không đúng.", error.message)
    }

    @Test
    fun `login clears previous account before authenticating`() = runTest {
        seedLoggedIn(access = "old-access", refresh = "old-refresh")
        session.seenIds = setOf("old-1")
        api.loginHandler = { _, _, _, _, _, _ -> errorResponse(401, """{"message":"Sai thông tin"}""") }

        expectThrows<PortalException> { repository.login("sv02", "wrong") }
        assertNull(session.accessToken)
        assertNull(session.refreshToken)
        assertFalse(session.isSeeded)
        assertTrue(session.seenIds.isEmpty())
    }

    @Test
    fun `checkOtp verified clears pending flag`() = runTest {
        session.accessToken = "access-1"
        session.otpPending = true
        api.checkOtpHandler = { checkOtpObject(code = 200, message = "ok") }

        val result = repository.checkOtpStatus()

        assertEquals(OtpCheckResult.Verified, result)
        assertFalse(session.otpPending)
        assertTrue(session.isLoggedIn)
    }

    @Test
    fun `checkOtp raw otp string response counts as verified`() = runTest {
        // Portal thật trả HTTP 200, body `"otp"` (chuỗi JSON) khi không cần OTP.
        session.accessToken = "access-1"
        session.otpPending = true
        api.checkOtpHandler = { checkOtpRawOtp() }

        val result = repository.checkOtpStatus()

        assertEquals(OtpCheckResult.Verified, result)
        assertFalse(session.otpPending)
        assertTrue(session.isLoggedIn)
    }

    @Test
    fun `checkOtp object code 412 requests otp`() = runTest {
        session.accessToken = "access-1"
        session.otpPending = true
        api.checkOtpHandler = { checkOtpObject(code = 412, result = false) }
        api.setupOtpHandler = { otpCode(200, "ok", emailData("sv01@student.tnut.edu.vn")) }

        val result = repository.checkOtpStatus()

        assertEquals(OtpCheckResult.Challenge("sv01@student.tnut.edu.vn"), result)
        assertEquals(1, api.setupOtpCalls)
    }

    @Test
    fun `checkOtp object code 401 clears session`() = runTest {
        session.accessToken = "access-1"
        session.refreshToken = "refresh-1"
        api.checkOtpHandler = { checkOtpObject(code = 401, message = "expired") }

        expectThrows<SessionExpiredException> { repository.checkOtpStatus() }
        assertNull(session.accessToken)
    }

    @Test
    fun `checkOtp object error code reports server message`() = runTest {
        session.accessToken = "access-1"
        api.checkOtpHandler = { checkOtpObject(code = 500, message = "Lỗi kiểm tra OTP") }

        val error = expectThrows<PortalException> { repository.checkOtpStatus() }
        assertEquals("Lỗi kiểm tra OTP", error.message)
    }

    @Test
    fun `checkOtp 412 requests otp and returns email challenge`() = runTest {
        session.accessToken = "access-1"
        session.otpPending = true
        api.checkOtpHandler = { errorResponse(412, "") }
        api.setupOtpHandler = { otpCode(200, "ok", emailData("sv01@student.tnut.edu.vn")) }

        val result = repository.checkOtpStatus()

        assertEquals(OtpCheckResult.Challenge("sv01@student.tnut.edu.vn"), result)
        assertTrue(session.otpPending)
        assertEquals(1, api.setupOtpCalls)
    }

    @Test
    fun `setupOtp 499 means already verified`() = runTest {
        api.setupOtpHandler = { otpCode(499, "already verified") }

        val result = repository.sendOtp()

        assertEquals(OtpCheckResult.Verified, result)
        assertFalse(session.otpPending)
    }

    @Test
    fun `setupOtp 401 No Email explains missing email`() = runTest {
        api.setupOtpHandler = { otpCode(401, "No Email") }

        val error = expectThrows<PortalException> { repository.sendOtp() }
        assertTrue(error.message!!.contains("chưa có email"))
    }

    @Test
    fun `validateOtp success clears pending and wrong code keeps it`() = runTest {
        session.accessToken = "access-1"
        session.otpPending = true
        api.validateOtpHandler = { _, _ -> otpCode(400, "Mã OTP không đúng") }

        val wrong = expectThrows<PortalException> { repository.validateOtp("000000") }
        assertEquals("Mã OTP không đúng", wrong.message)
        assertTrue(session.otpPending)
        assertEquals(listOf("000000"), api.validateCodes)

        api.validateOtpHandler = { _, _ -> otpVerified() }
        repository.validateOtp("123456")

        assertFalse(session.otpPending)
        assertTrue(session.isLoggedIn)
        assertEquals(listOf("000000", "123456"), api.validateCodes)
    }

    @Test
    fun `checkOtp unauthorized clears session`() = runTest {
        session.accessToken = "access-1"
        session.refreshToken = "refresh-1"
        api.checkOtpHandler = { errorResponse(401, """{"message":"expired"}""") }

        expectThrows<SessionExpiredException> { repository.checkOtpStatus() }
        assertNull(session.accessToken)
        assertNull(session.refreshToken)
    }

    // ------------------------------------------------------------------
    // Danh sách thông báo + refresh token
    // ------------------------------------------------------------------

    @Test
    fun `getNotifications sends paging and ordering and returns data`() = runTest {
        seedLoggedIn()
        val items = listOf(sampleItem("1"), sampleItem("2", read = true))
        api.getNotificationsHandler = { notificationSuccess(items, total = 25) }

        val data = repository.getNotifications(page = 2, limit = 20)

        assertEquals(2, data.items.size)
        assertEquals(25, data.totalItems)
        val request = api.notificationRequests.single()
        assertEquals(20, request.additional.paging.limit)
        assertEquals(2, request.additional.paging.page)
        assertEquals("ngay_gui", request.additional.ordering.single().name)
        assertEquals(1, request.additional.ordering.single().orderType)
        assertNull(request.filter.id)
        assertTrue(request.filter.isNoiDung)
        assertTrue(request.filter.isWeb)
    }

    @Test
    fun `body code 401 triggers one refresh then retries with new token`() = runTest {
        seedLoggedIn(access = "old-access", refresh = "refresh-1")
        var calls = 0
        api.getNotificationsHandler = {
            calls++
            if (calls == 1) authErrorBody() else notificationSuccess(listOf(sampleItem("1")))
        }
        api.refreshHandler = { grantType, _ ->
            assertEquals("refresh_token", grantType)
            Response.success(LoginResponse(accessToken = "new-access", refreshToken = "refresh-2"))
        }

        val data = repository.getNotifications()

        assertEquals(1, data.items.size)
        assertEquals(2, calls)
        assertEquals(listOf("refresh-1"), api.refreshCalls)
        assertEquals("new-access", session.accessToken)
        assertEquals("refresh-2", session.refreshToken)
        // Thông tin người dùng cũ vẫn được giữ khi server chỉ trả token.
        assertEquals("sv01", session.userName)
        assertEquals("idpc-9", session.idpc)
    }

    @Test
    fun `message loggedoff with result false also triggers refresh`() = runTest {
        seedLoggedIn()
        var calls = 0
        api.getNotificationsHandler = {
            calls++
            if (calls == 1) {
                Response.success(ApiResponse(result = false, code = 500, message = "User loggedoff", data = null))
            } else {
                notificationSuccess(listOf(sampleItem("1")))
            }
        }
        api.refreshHandler = { _, _ -> Response.success(LoginResponse(accessToken = "new-access")) }

        val data = repository.getNotifications()

        assertEquals(1, data.items.size)
        assertEquals(1, api.refreshCalls.size)
        assertEquals("refresh-1", session.refreshToken)
    }

    @Test
    fun `refresh failure clears auth and throws session expired`() = runTest {
        seedLoggedIn(access = "old-access", refresh = "refresh-1")
        api.getNotificationsHandler = { authErrorBody() }
        api.refreshHandler = { _, _ -> errorResponse(401, """{"message":"refresh token expired"}""") }

        expectThrows<SessionExpiredException> { repository.getNotifications() }
        assertNull(session.accessToken)
        assertNull(session.refreshToken)
        assertFalse(session.isLoggedIn)
    }

    @Test
    fun `auth error after refresh retry clears auth`() = runTest {
        seedLoggedIn(access = "old-access", refresh = "refresh-1")
        api.getNotificationsHandler = { authErrorBody() }
        api.refreshHandler = { _, _ -> Response.success(LoginResponse(accessToken = "new-access")) }

        expectThrows<SessionExpiredException> { repository.getNotifications() }
        assertEquals(2, api.notificationRequests.size)
        assertEquals(1, api.refreshCalls.size)
        assertNull(session.accessToken)
    }

    @Test
    fun `missing refresh token clears auth without calling refresh`() = runTest {
        seedLoggedIn(access = "old-access", refresh = null)
        api.getNotificationsHandler = { authErrorBody() }

        expectThrows<SessionExpiredException> { repository.getNotifications() }
        assertTrue(api.refreshCalls.isEmpty())
        assertNull(session.accessToken)
    }

    @Test
    fun `http 412 on notifications throws OtpRequiredException and keeps token`() = runTest {
        seedLoggedIn()
        api.getNotificationsHandler = { errorResponse(412, """{"message":"OTP required"}""") }

        expectThrows<OtpRequiredException> { repository.getNotifications() }
        assertTrue(api.refreshCalls.isEmpty())
        assertEquals("access-1", session.accessToken)
    }

    @Test
    fun `business error with result false is reported`() = runTest {
        seedLoggedIn()
        api.getNotificationsHandler = {
            Response.success(ApiResponse(result = false, code = 500, message = "Lỗi hệ thống", data = null))
        }

        val error = expectThrows<PortalException> { repository.getNotifications() }
        assertEquals("Lỗi hệ thống", error.message)
    }

    @Test
    fun `successful response without data is reported`() = runTest {
        seedLoggedIn()
        api.getNotificationsHandler = {
            Response.success(ApiResponse(result = true, code = 200, message = "ok", data = null))
        }

        val error = expectThrows<PortalException> { repository.getNotifications() }
        assertTrue(error.message!!.contains("không trả về dữ liệu"))
    }

    // ------------------------------------------------------------------
    // Đánh dấu đã đọc + cache
    // ------------------------------------------------------------------

    @Test
    fun `markRead sends portal filter and returns updated data`() = runTest {
        seedLoggedIn()
        val updated = listOf(sampleItem("1", read = true))
        api.markReadHandler = { Response.success(ApiResponse(result = true, code = 200, data = NotificationData(updated, 1))) }

        val data = repository.markRead("1")

        assertEquals(true, data!!.items.single().isRead)
        val filter = api.markReadRequests.single().filter
        assertEquals("1", filter.id)
        assertTrue(filter.isNoiDung)
        assertTrue(filter.isDanhSach)
        assertNull(filter.phanHoi)
        assertTrue(filter.isXemPhanHoi)
    }

    @Test
    fun `markRead triggers refresh on 401`() = runTest {
        seedLoggedIn()
        var calls = 0
        api.markReadHandler = {
            calls++
            if (calls == 1) {
                Response.success(ApiResponse<NotificationData>(result = false, code = 401, message = "expired"))
            } else {
                Response.success(ApiResponse(result = true, code = 200, data = NotificationData(emptyList(), 0)))
            }
        }
        api.refreshHandler = { _, _ -> Response.success(LoginResponse(accessToken = "new-access")) }

        repository.markRead("1")

        assertEquals(2, calls)
        assertEquals(1, api.refreshCalls.size)
    }

    @Test
    fun `cache roundtrip keeps items and sync timestamp`() = runTest {
        val items = listOf(sampleItem("1"), sampleItem("2", read = true))
        repository.cacheNotifications(items, totalItems = 42)

        val cached = repository.readCachedNotifications()

        assertEquals(items, cached)
        assertEquals(42, session.cachedTotalItems)
        assertTrue(session.lastSyncAt > 0L)
    }

    @Test
    fun `cache handles corrupted json gracefully`() {
        session.cachedItemsJson = "{not-json"
        assertTrue(repository.readCachedNotifications().isEmpty())
    }
}

private suspend inline fun <reified T : Throwable> expectThrows(block: suspend () -> Unit): T {
    try {
        block()
    } catch (e: Throwable) {
        if (e is T) return e
        throw e
    }
    throw AssertionError("Mong đợi ngoại lệ ${T::class.java.name} nhưng không có ngoại lệ nào được ném ra.")
}