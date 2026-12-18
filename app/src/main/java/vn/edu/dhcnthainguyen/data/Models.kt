/**
 * Model request/response của luồng đăng nhập, OTP và danh sách/đánh dấu đã đọc thông báo.
 */
package vn.edu.dhcnthainguyen.data

import com.google.gson.annotations.SerializedName

/**
 * Phản hồi của POST /api/auth/login (cả đăng nhập lẫn refresh token).
 * Tất cả trường đều có giá trị mặc định để Gson khởi tạo an toàn khi server trả thiếu field.
 */
data class LoginResponse(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("idpc") val idpc: String? = null,
    val roles: String? = null,
    val userName: String? = null,
    @SerializedName(value = "FullName", alternate = ["fullName", "full_name", "name", "ho_ten"])
    val fullName: String? = null,
    val email: String? = null,
    val code: Int? = null,
    val message: String? = null,
    val error: String? = null,
    @SerializedName("error_description") val errorDescription: String? = null
) {
    val displayName: String?
        get() = fullName?.takeIf { it.isNotBlank() } ?: userName?.takeIf { it.isNotBlank() }
}

/** Vỏ JSON chuẩn của các API nghiệp vụ portal: { result, code, message, data }. */
data class ApiResponse<T>(
    val result: Boolean? = null,
    val code: Int? = null,
    val message: String? = null,
    val data: T? = null
)

/** data của web/w-locdsthongbao và web/w-luudadocthongbao. */
data class NotificationData(
    @SerializedName("ds_thong_bao") val rawItems: List<NotificationItem>? = null,
    @SerializedName("total_items") val totalItems: Int = 0,
    val notification: Int = 0
) {
    val items: List<NotificationItem>
        get() = rawItems.orEmpty()
}

/**
 * Một thông báo trên portal.
 * Các field tieu_de / noi_dung / ngay_gui / id / is_da_doc / phan_hoi đã đối chiếu từ bundle web.
 */
data class NotificationItem(
    val id: String? = null,
    @SerializedName("tieu_de") val title: String? = null,
    @SerializedName("noi_dung") val content: String? = null,
    @SerializedName("ngay_gui") val sentAt: String? = null,
    @SerializedName("is_da_doc") val isRead: Boolean = false,
    @SerializedName("is_phai_xem") val mustView: Boolean = false,
    @SerializedName("phan_hoi") val reply: String? = null
)

/** Body của POST /api/web/w-locdsthongbao, giữ đúng cấu trúc web đang gửi. */
data class NotificationRequest(
    val filter: Filter = Filter(),
    val additional: Additional = Additional()
) {
    data class Filter(
        val id: String? = null,
        @SerializedName("is_noi_dung") val isNoiDung: Boolean = true,
        @SerializedName("is_web") val isWeb: Boolean = true
    )

    data class Additional(
        val paging: Paging = Paging(),
        val ordering: List<Ordering> = listOf(Ordering())
    )

    data class Paging(val limit: Int = 50, val page: Int = 1)

    data class Ordering(
        val name: String = "ngay_gui",
        @SerializedName("order_type") val orderType: Int = 1
    )
}

/** Body của POST /api/web/w-luudadocthongbao. */
data class MarkReadRequest(
    val filter: MarkReadFilter,
    val additional: NotificationRequest.Additional = NotificationRequest.Additional(
        paging = NotificationRequest.Paging(limit = 100, page = 1)
    )
) {
    data class MarkReadFilter(
        val id: String,
        @SerializedName("is_noi_dung") val isNoiDung: Boolean = true,
        @SerializedName("is_danh_sach") val isDanhSach: Boolean = true,
        @SerializedName("phan_hoi") val phanHoi: String? = null,
        @SerializedName("is_xem_phan_hoi") val isXemPhanHoi: Boolean = true
    )
}
