/**
 * Khởi tạo Retrofit/OkHttp: AuthInterceptor gắn Bearer token + idpc, interceptor log raw cho bản debug và Gson dùng chung.
 */
package vn.edu.dhcnthainguyen.data

import android.util.Log
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Gắn Bearer token + idpc giống interceptor của web; bỏ qua auth/login (kể cả refresh). */
class AuthInterceptor(private val session: SessionStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val builder = request.newBuilder()
            .header("Accept", "application/json")

        if (!request.url.encodedPath.endsWith("/auth/login")) {
            session.accessToken?.takeIf { it.isNotBlank() }?.let {
                builder.header("Authorization", "Bearer $it")
            }
            builder.header("idpc", session.idpc?.takeIf { it.isNotBlank() } ?: "0")
        }
        return chain.proceed(builder.build())
    }
}

/**
 * CHỈ dùng cho bản debug: in phản hồi của các endpoint (login, OTP, thông báo) để chẩn đoán.
 * Không in request (tránh lộ mật khẩu/OTP); access_token / refresh_token trong phản hồi bị che;
 * mã OTP trên đường dẫn otp/validate/{code} không được ghi vào log.
 */
class PortalDebugLoggingInterceptor(
    private val logNotifications: Boolean,
    private val logAuth: Boolean,
    private val logFeatures: Boolean = false
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val isAuth = path.endsWith("/auth/login") ||
            path.contains("/otp/validate/") ||
            path.endsWith("/otp/setup") ||
            path.endsWith("/web/w-checkotp")
        val isNotifications = path.endsWith("/web/w-locdsthongbao")
        val shouldLog = (logAuth && isAuth) ||
            (logNotifications && isNotifications) ||
            (logFeatures && !isAuth && !isNotifications)
        if (!shouldLog) {
            return chain.proceed(request)
        }
        val response = chain.proceed(request)
        runCatching {
            val label = when {
                path.endsWith("/auth/login") -> "auth/login"
                path.contains("/otp/validate/") -> "otp/validate/***"
                else -> path.substringAfter("/api/", path)
            }
            val raw = response.peekBody(MAX_PEEK_BYTES).string()
            val safe = TOKEN_REGEX.replace(raw, "$1***$2").take(MAX_LOG_CHARS)
            Log.d(
                TAG,
                "$label HTTP ${response.code} ct=${response.header("Content-Type")} raw: $safe"
            )
        }
        return response
    }

    private companion object {
        const val TAG = "TnutPortal"
        const val MAX_PEEK_BYTES = 64L * 1024L
        const val MAX_LOG_CHARS = 2_000
        val TOKEN_REGEX = Regex("(\"(?:access_token|refresh_token)\"\\s*:\\s*\")[^\"]*(\")")
    }
}

object Network {
    const val BASE_URL = "https://portal.tnut.edu.vn/api/"
    const val PORTAL_HOME = "https://portal.tnut.edu.vn/#/home"
    const val LOGIN_URI = PORTAL_HOME

    /** serializeNulls để body giống web (id: null, phan_hoi: null); có deserializer chịu được kiểu field thay đổi. */
    val gson: Gson = PortalJson.gson

    fun createApi(
        session: SessionStore,
        logRawNotifications: Boolean,
        logRawAuth: Boolean = false,
        logRawFeatures: Boolean = false
    ): PortalApi {
        val clientBuilder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(session))

        if (logRawNotifications || logRawAuth || logRawFeatures) {
            clientBuilder.addInterceptor(
                PortalDebugLoggingInterceptor(logRawNotifications, logRawAuth, logRawFeatures)
            )
        }

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(clientBuilder.build())
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(PortalApi::class.java)
    }
}
