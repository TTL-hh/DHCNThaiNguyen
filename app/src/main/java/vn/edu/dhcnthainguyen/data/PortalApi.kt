/**
 * Interface Retrofit khai báo toàn bộ endpoint của portal TNUT: đăng nhập, OTP, thông báo và các tiện ích sinh viên.
 */
package vn.edu.dhcnthainguyen.data

import com.google.gson.JsonElement
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Các endpoint thật của portal.tnut.edu.vn (đối chiếu từ bundle JS của web).
 * Dùng Response<T> để chủ động xử lý cả HTTP lỗi lẫn JSON code 401 trả trong HTTP 200.
 *
 * Các endpoint nghiệp vụ sinh viên trả về Response<JsonElement> và được đọc thủ công bằng
 * FeatureJson vì portal trả field không ổn định kiểu (số/chuỗi/boolean thay đổi tuỳ cấu hình).
 */
interface PortalApi {

    @FormUrlEncoded
    @POST("auth/login")
    suspend fun login(
        @Field("grant_type") grantType: String,
        @Field("username") username: String,
        @Field("password") password: String,
        @Field("uri") uri: String,
        @Field("vaitro") vaitro: String,
        @Field("mgr") mgr: Int
    ): Response<LoginResponse>

    @FormUrlEncoded
    @POST("auth/login")
    suspend fun refresh(
        @Field("grant_type") grantType: String,
        @Field("refresh_token") refreshToken: String
    ): Response<LoginResponse>

    @POST("web/w-locdsthongbao")
    suspend fun getNotifications(
        @Body body: NotificationRequest
    ): Response<ApiResponse<NotificationData>>

    @POST("web/w-luudadocthongbao")
    suspend fun markRead(
        @Body body: MarkReadRequest
    ): Response<ApiResponse<NotificationData>>

    /**
     * Trả HTTP 412 nếu tài khoản đang bị yêu cầu xác thực OTP. Khi không cần OTP, portal trả
     * HTTP 200 với body là chuỗi JSON `"otp"` thay vì object `{code, data...}` nên kiểu trả về
     * là JsonElement để đọc được mọi dạng JSON.
     */
    @POST("web/w-checkotp")
    suspend fun checkOtp(
        @Body body: Map<String, String>
    ): Response<JsonElement>

    /** Gửi mã OTP tới email đã đăng ký; data là email (dạng chuỗi) hoặc rỗng. */
    @POST("otp/setup")
    suspend fun setupOtp(
        @Body body: Map<String, String>
    ): Response<ApiResponse<JsonElement>>

    @POST("otp/validate/{code}")
    suspend fun validateOtp(
        @Path("code") code: String,
        @Body body: Map<String, String>
    ): Response<ApiResponse<JsonElement>>

    // ---------------------------------------------------------------------
    // Thời khóa biểu
    // ---------------------------------------------------------------------

    @POST("sch/w-locdshockytkbuser")
    suspend fun getTimetableSemesters(@Body body: JsonElement): Response<JsonElement>

    @POST("sch/w-locdstkbtuanusertheohocky")
    suspend fun getTimetableWeeks(@Body body: JsonElement): Response<JsonElement>

    /** Thời khóa biểu toàn học kỳ (dạng danh sách, không chia tuần). */
    @POST("sch/w-locdstkbusertheohocky")
    suspend fun getTimetableSemester(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Điểm danh
    // ---------------------------------------------------------------------

    /** Danh mục trạng thái điểm danh (mã → tên). */
    @POST("sch/w-locthongtintrangthaidiemdanh")
    suspend fun getAttendanceStatuses(@Body body: JsonElement): Response<JsonElement>

    /** Lịch sử điểm danh của sinh viên theo học kỳ; query và body đều nhận `nhhk`. */
    @POST("schPlus/w-LocDuLieuSinhVienDiemDanh")
    suspend fun getAttendance(
        @Query("nhhk") semesterId: String,
        @Body body: JsonElement
    ): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Rèn luyện sinh viên
    // ---------------------------------------------------------------------

    @POST("report/w-locdanhsachhockydgrl")
    suspend fun getTrainingSemesters(@Body body: JsonElement): Response<JsonElement>

    @POST("sms/w-locdanhsachcauhoidgrl")
    suspend fun getTrainingEvaluation(@Body body: JsonElement): Response<JsonElement>

    @POST("sms/w-luuketquadgrl")
    suspend fun saveTrainingEvaluation(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Kết quả xét tốt nghiệp
    // ---------------------------------------------------------------------

    /** `is_tot_nghiep = true` (kết quả tốt nghiệp) hoặc `false` (kết quả xét tiền tốt nghiệp). */
    @POST("srm/w-xemkqtotnghiepsinhvien")
    suspend fun getGraduationResult(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Lịch thi
    // ---------------------------------------------------------------------

    @POST("report/w-locdshockylichthisinhvien")
    suspend fun getExamSemesters(@Body body: JsonElement): Response<JsonElement>

    @POST("epm/w-locdslichthisvtheohocky")
    suspend fun getExamSchedule(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Học phí
    // ---------------------------------------------------------------------

    @POST("report/w-locdshockyhocphisinhvien")
    suspend fun getTuitionSemesters(@Body body: JsonElement): Response<JsonElement>

    @POST("rms/w-locdstonghophocphisv")
    suspend fun getTuitionSummary(@Body body: JsonElement): Response<JsonElement>

    @POST("rms/w-locdschitiethocphisvtheohocky")
    suspend fun getTuitionDetail(@Body body: JsonElement): Response<JsonElement>

    @POST("merchant/w-locdsphieubaohocphisinhvien")
    suspend fun getTuitionBills(@Body body: JsonElement): Response<JsonElement>

    @POST("merchant/w-locdsnganhang")
    suspend fun getBanks(@Body body: JsonElement): Response<JsonElement>

    @POST("merchant/w-khoitaothanhtoanhocphi")
    suspend fun createTuitionPayment(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Hóa đơn điện tử
    // ---------------------------------------------------------------------

    @POST("rms/w-locdshockyhoadondientu")
    suspend fun getInvoiceSemesters(@Body body: JsonElement): Response<JsonElement>

    @POST("rms/w-locdshoadondientu")
    suspend fun getInvoices(@Body body: JsonElement): Response<JsonElement>

    /** Các endpoint tải hóa đơn trả về base64 hoặc text thuần nên đọc dạng ResponseBody. */
    @POST("rms/w-taihoadondientuviettel")
    suspend fun downloadViettelInvoice(
        @Query("id_phieu_thu") idPhieuThu: String,
        @Query("ghi_chu") ghiChu: String
    ): Response<ResponseBody>

    @POST("rms/w-taihoadondientuvnpt")
    suspend fun downloadVnptInvoice(
        @Query("id_phieu_thu") idPhieuThu: String,
        @Query("ghi_chu") ghiChu: String
    ): Response<ResponseBody>

    @POST("rms/w-taihoadondientuwintech")
    suspend fun downloadWintechInvoice(
        @Query("id_phieu_thu") idPhieuThu: String,
        @Query("ghi_chu") ghiChu: String
    ): Response<ResponseBody>

    @POST("rms/w-taihoadondientudreamsoft")
    suspend fun downloadDreamsoftInvoice(
        @Query("id_phieu_thu") idPhieuThu: String,
        @Query("ghi_chu") ghiChu: String
    ): Response<ResponseBody>

    // ---------------------------------------------------------------------
    // Điểm
    // ---------------------------------------------------------------------

    @POST("srm/w-locsettingxemdiemdg")
    suspend fun getGradeSettings(@Body body: JsonElement): Response<JsonElement>

    @POST("srm/w-kiemtrahoanthanhdg")
    suspend fun checkEvaluationDone(@Body body: JsonElement): Response<JsonElement>

    @POST("srm/w-lochockydanhgia")
    suspend fun getEvaluationSemester(@Body body: JsonElement): Response<JsonElement>

    @POST("srm/w-locdsmonhocchuadg")
    suspend fun getIncompleteEvaluationSubjects(@Body body: JsonElement): Response<JsonElement>

    @POST("srm/w-locdsdiemsinhvien")
    suspend fun getGrades(
        @Query("hien_thi_mon_theo_hkdk") showByRegistration: Int,
        @Body body: JsonElement
    ): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Chương trình đào tạo & môn học tiên quyết
    // ---------------------------------------------------------------------

    /** Danh mục chương trình đào tạo của sinh viên; body rỗng `""` giống web. */
    @POST("sch/w-locdschuongtrinhdaotao")
    suspend fun getCurriculumOptions(@Body body: JsonElement): Response<JsonElement>

    /** Chi tiết chương trình đào tạo theo loại chương trình đã chọn. */
    @POST("sch/w-locdsctdtsinhvien")
    suspend fun getCurriculum(@Body body: JsonElement): Response<JsonElement>

    /** Danh mục loại điều kiện tiên quyết (môn tiên quyết, học trước, song hành...). */
    @POST("rms/w-locdsloaitienquyet")
    suspend fun getPrerequisiteTypes(@Body body: JsonElement): Response<JsonElement>

    /** Danh sách môn học theo loại điều kiện tiên quyết. */
    @POST("rms/w-locdsmontienquyet")
    suspend fun getPrerequisites(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Đăng ký môn học
    // ---------------------------------------------------------------------

    @POST("dkmh/w-locdsnhomto")
    suspend fun getRegistrationGroups(@Body body: JsonElement): Response<JsonElement>

    @POST("dkmh/w-locdskqdkmhsinhvien")
    suspend fun getRegisteredCourses(@Body body: JsonElement): Response<JsonElement>

    @POST("dkmh/w-xulydkmhsinhvien")
    suspend fun submitRegistration(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Đăng ký cấp giấy chứng nhận
    // ---------------------------------------------------------------------

    /** Body là chuỗi rỗng `""` giống web; `code 200` + message rỗng = đủ điều kiện. */
    @POST("sms/w-kiemtradkgcn")
    suspend fun checkCertificateCondition(@Body body: JsonElement): Response<JsonElement>

    @POST("sms/w-locdsdanhmucgcn")
    suspend fun getCertificateTypes(@Body body: JsonElement): Response<JsonElement>

    @POST("sms/w-locdssvdkgcn")
    suspend fun getCertificateRegistrations(@Body body: JsonElement): Response<JsonElement>

    @POST("sms/w-savesvdkgcn")
    suspend fun saveCertificateRegistration(@Body body: JsonElement): Response<JsonElement>

    @POST("sms/w-xoagiaycn")
    suspend fun deleteCertificateRegistration(
        @Query("IDGiayCN_SV") idGiayCnSv: String,
        @Body body: JsonElement
    ): Response<JsonElement>

    /** File hướng dẫn/biểu mẫu của loại giấy chứng nhận (base64 hoặc URL). */
    @POST("sms/w-filehuongdangcn")
    suspend fun getCertificateGuide(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Ký túc xá
    // ---------------------------------------------------------------------

    /** Kiểm tra sinh viên đã đăng ký lưu trú chưa; query `MaSV`. */
    @POST("mds/w-kiemtrasinhviendangluutru")
    suspend fun checkKtxRegistration(
        @Query("MaSV") maSv: String,
        @Body body: JsonElement
    ): Response<JsonElement>

    /** Danh mục thông tin KTX (đối tượng lưu trú, ưu tiên, chất lượng phòng...). */
    @POST("mds/w-locthongtindanhmucktx")
    suspend fun getKtxCategories(@Body body: JsonElement): Response<JsonElement>

    /** Thông tin dãy phòng theo điều kiện lọc. */
    @POST("mds/w-locthongtinphongdayphong")
    suspend fun getKtxRooms(@Body body: JsonElement): Response<JsonElement>

    /** Lưu đơn đăng ký KTX. */
    @POST("mds/w-themdondangkyluutru")
    suspend fun submitKtxRegistration(@Body body: JsonElement): Response<JsonElement>

    /** Danh sách đơn đã đăng ký theo mã đối tượng (sinh viên): query `MaDTKTX`, body rỗng `""` giống web. */
    @POST("mds/w-locdsdondangkytheomadoituong")
    suspend fun getKtxRegisteredList(
        @Query("MaDTKTX") maDtKtx: String,
        @Body body: JsonElement
    ): Response<JsonElement>

    /** Gia hạn KTX. */
    @POST("mds/w-giahanktx")
    suspend fun extendKtx(@Body body: JsonElement): Response<JsonElement>

    /** Xóa đơn đăng ký KTX. */
    @POST("mds/w-xoadonktx")
    suspend fun deleteKtxRegistration(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Đăng ký môn nguyện vọng
    // ---------------------------------------------------------------------

    /** Danh sách môn học và nhóm tổ có thể đăng ký nguyện vọng. */
    @POST("dkmh/w-locdsmonnguyenvong")
    suspend fun getWishCatalog(@Body body: JsonElement): Response<JsonElement>

    /** Danh sách nguyện vọng sinh viên đã đăng ký. */
    @POST("dkmh/w-locdsmonnguyenvongdadangky")
    suspend fun getWishRegistered(@Body body: JsonElement): Response<JsonElement>

    /** Gửi đơn đăng ký môn nguyện vọng. */
    @POST("dkmh/w-luumonnguyenvong")
    suspend fun saveWish(@Body body: JsonElement): Response<JsonElement>

    /** Xoá đơn nguyện vọng theo IDMonNguyenVong (query), body rỗng. */
    @POST("dkmh/w-xoamonnguyenvong")
    suspend fun deleteWish(
        @Query("IDMonNguyenVong") idMonNguyenVong: String,
        @Body body: JsonElement
    ): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Các khoản đóng nộp (phiếu nộp tiền)
    // ---------------------------------------------------------------------

    @POST("rms/w-locdsphieunoptien")
    suspend fun getPaymentReceipts(@Body body: JsonElement): Response<JsonElement>

    /** In chi tiết một phiếu nộp tiền (data là PDF base64). */
    @POST("rms/w-inchitietphieunoptien")
    suspend fun getPaymentReceiptDetail(@Body body: JsonElement): Response<JsonElement>

    /** In phiếu nộp tiền theo ngân hàng (data là PDF base64). */
    @POST("rms/w-inphieunoptien")
    suspend fun printPaymentReceipt(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Gửi ý kiến
    // ---------------------------------------------------------------------

    @POST("web/w-locdsphanloaiykien")
    suspend fun getFeedbackCategories(@Body body: JsonElement): Response<JsonElement>

    @POST("web/w-locdsykien")
    suspend fun getFeedbackList(@Body body: JsonElement): Response<JsonElement>

    @POST("web/w-luuykien")
    suspend fun submitFeedback(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Bảo hiểm y tế sinh viên
    // ---------------------------------------------------------------------

    @POST("sms/w-locthongtinbhytsinhvien")
    suspend fun getHealthInsurance(@Body body: JsonElement): Response<JsonElement>

    @POST("sms/w-locdanhmuchososinhvien")
    suspend fun getStudentProfileCategories(@Body body: JsonElement): Response<JsonElement>

    @POST("sms/w-capnhatbhytsinhvien")
    suspend fun saveHealthInsurance(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Cập nhật lý lịch sinh viên
    // ---------------------------------------------------------------------

    /** Thông tin hồ sơ lý lịch của sinh viên theo query MaSV, body rỗng. */
    @POST("sms/w-locthongtinhososinhvien")
    suspend fun getStudentProfile(
        @Query("MaSV") maSv: String,
        @Body body: JsonElement
    ): Response<JsonElement>

    @POST("sms/w-luuthongtinhososinhvien")
    suspend fun saveStudentProfile(@Body body: JsonElement): Response<JsonElement>

    // ---------------------------------------------------------------------
    // Khảo sát đánh giá
    // ---------------------------------------------------------------------

    @POST("zms/w-locdsformdanhgia")
    suspend fun getSurveyForms(@Body body: JsonElement): Response<JsonElement>

    @POST("zms/w-locdscauhoidanhgia")
    suspend fun getSurveyQuestions(@Body body: JsonElement): Response<JsonElement>

    @POST("zms/w-luutraloidanhgia")
    suspend fun saveSurveyAnswers(@Body body: JsonElement): Response<JsonElement>
}
