/**
 * Activity chỉ có ở bản debug: dựng từng màn hình (Trang chủ, TKB, lịch thi, học phí, thanh toán, hóa đơn, điểm, ĐKMH, GCN, Thêm) bằng dữ liệu mẫu để xem trước giao diện khi chưa đăng nhập.
 */
package vn.edu.dhcnthainguyen.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import vn.edu.dhcnthainguyen.data.BankOption
import vn.edu.dhcnthainguyen.data.CertificateGuide
import vn.edu.dhcnthainguyen.data.FeatureJson
import vn.edu.dhcnthainguyen.data.GradesResult
import vn.edu.dhcnthainguyen.data.NotificationItem
import vn.edu.dhcnthainguyen.data.Semester
import vn.edu.dhcnthainguyen.ui.AttendanceScreen
import vn.edu.dhcnthainguyen.ui.AttendanceUiState
import vn.edu.dhcnthainguyen.ui.CertificateScreen
import vn.edu.dhcnthainguyen.ui.CertificateUiState
import vn.edu.dhcnthainguyen.ui.ExamUiState
import vn.edu.dhcnthainguyen.ui.GradesScreen
import vn.edu.dhcnthainguyen.ui.GradesUiState
import vn.edu.dhcnthainguyen.ui.GraduationScreen
import vn.edu.dhcnthainguyen.ui.GraduationTab
import vn.edu.dhcnthainguyen.ui.GraduationUiState
import vn.edu.dhcnthainguyen.ui.HomeScreen
import vn.edu.dhcnthainguyen.ui.InvoicesUiState
import vn.edu.dhcnthainguyen.ui.ExamsScreen
import vn.edu.dhcnthainguyen.ui.InvoicesScreen
import vn.edu.dhcnthainguyen.ui.MainUiState
import vn.edu.dhcnthainguyen.ui.MoreScreen
import vn.edu.dhcnthainguyen.ui.RegistrationScreen
import vn.edu.dhcnthainguyen.ui.RegistrationUiState
import vn.edu.dhcnthainguyen.ui.TimetableMode
import vn.edu.dhcnthainguyen.ui.TimetableScreen
import vn.edu.dhcnthainguyen.ui.TimetableUiState
import vn.edu.dhcnthainguyen.ui.TrainingScreen
import vn.edu.dhcnthainguyen.ui.TrainingUiState
import vn.edu.dhcnthainguyen.ui.TuitionScreen
import vn.edu.dhcnthainguyen.ui.TuitionUiState
import vn.edu.dhcnthainguyen.ui.theme.DhcnTheme

/**
 * Activity CHỈ có trong bản debug: dựng từng màn hình tiện ích bằng dữ liệu mẫu để kiểm tra giao diện
 * khi chưa đăng nhập. Mở bằng:
 * `adb shell am start -n vn.edu.dhcnthainguyen/.debug.FeaturePreviewActivity --es route grades`
 */
class FeaturePreviewActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val route = intent.getStringExtra(EXTRA_ROUTE) ?: "timetable"
        setContent {
            DhcnTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    when (route) {
                        "home" -> HomeScreen(
                            state = previewHomeState(),
                            refreshing = false,
                            onRefresh = {},
                            onNavigate = {},
                            onOpenNotification = {},
                            onCloseNotification = {}
                        )

                        "exams" -> ExamsScreen(
                            state = previewExams(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectSemester = {},
                            onSelectMidterm = {}
                        )

                        "tuition" -> TuitionScreen(
                            state = previewTuitionSummary(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectSemester = {},
                            onOpenPaymentDialog = {},
                            onClosePaymentDialog = {},
                            onPayBill = { _, _, _ -> },
                            onDismissPaymentError = {},
                            onDismissBillsError = {},
                            onRetryBills = {},
                            onReportPaymentError = {}
                        )

                        "payment" -> TuitionScreen(
                            state = previewTuitionPayment(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectSemester = {},
                            onOpenPaymentDialog = {},
                            onClosePaymentDialog = {},
                            onPayBill = { _, _, _ -> },
                            onDismissPaymentError = {},
                            onDismissBillsError = {},
                            onRetryBills = {},
                            onReportPaymentError = {}
                        )

                        "invoices" -> InvoicesScreen(
                            state = previewInvoices(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectSemester = {},
                            onSearch = {},
                            onLoadMore = {},
                            onDownload = {},
                            onDismissMessage = {}
                        )

                        "grades" -> GradesScreen(
                            state = previewGrades(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {}
                        )

                        "registration" -> RegistrationScreen(
                            state = previewRegistration(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onRegister = {},
                            onCancelGroup = {},
                            onCancel = {},
                            onConfirmPending = {},
                            onDismissPending = {},
                            onDismissMessage = {}
                        )

                        "more" -> MoreScreen(
                            state = MainUiState(
                                loggedIn = true,
                                userName = "K235480106039",
                                displayName = STUDENT
                            ),
                            onOpenInvoices = {},
                            onOpenGrades = {},
                            onOpenRegistration = {},
                            onOpenCertificates = {},
                            onLogout = {}
                        )

                        "certificates" -> CertificateScreen(
                            state = previewCertificates(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectType = {},
                            onReasonChange = {},
                            onExtraAnswerChange = { _, _ -> },
                            onBangDiemCountChange = {},
                            onSelectTuHocKy = {},
                            onSelectDenHocKy = {},
                            onSoTienDeNghiChange = {},
                            onNganHangChange = {},
                            onChiNhanhChange = {},
                            onSoTaiKhoanChange = {},
                            onTenChuTaiKhoanChange = {},
                            onPaymentMethodChange = {},
                            onPickFile = { _, _, _ -> },
                            onClearFile = {},
                            onReportFormError = {},
                            onSubmit = {},
                            onRequestDelete = {},
                            onCancelDelete = {},
                            onConfirmDelete = {},
                            onDismissMessage = {}
                        )

                        "attendance" -> AttendanceScreen(
                            state = previewAttendance(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectSemester = {}
                        )

                        "training" -> TrainingScreen(
                            state = previewTraining(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectSemester = {},
                            onScoreChange = { _, _ -> },
                            onNoteChange = {},
                            onSave = {},
                            onDismissMessage = {}
                        )

                        "graduation" -> GraduationScreen(
                            state = previewGraduation(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectTab = {}
                        )

                        "timetable-semester" -> TimetableScreen(
                            state = previewTimetable(TimetableMode.SEMESTER),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectSemester = {},
                            onSelectWeek = {}
                        )

                        else -> TimetableScreen(
                            state = previewTimetable(),
                            displayName = STUDENT,
                            onLoad = {},
                            onRefresh = {},
                            onSelectSemester = {},
                            onSelectWeek = {}
                        )
                    }
                }
            }
        }
    }

    private fun semesters(): List<Semester> = listOf(
        Semester("20261", "Học kỳ 1 2026-2027", JsonPrimitive(20261)),
        Semester("20252", "Học kỳ 2 2025-2026", JsonPrimitive(20252))
    )

    private fun json(raw: String) = JsonParser.parseString(raw.trimIndent())

    private fun previewHomeState(): MainUiState = MainUiState(
        loggedIn = true,
        userName = "K235480106039",
        displayName = STUDENT,
        lastSyncAt = System.currentTimeMillis(),
        totalItems = 3,
        items = listOf(
            NotificationItem(
                id = "n1",
                title = "Thông báo đóng học phí học kỳ 1 2026-2027",
                content = "<p>Vui lòng đóng học phí từ 10/12/2026 đến 14/12/2026.</p>",
                sentAt = "2026-12-10T08:00:00",
                isRead = false,
                mustView = true
            ),
            NotificationItem(
                id = "n2",
                title = "Lịch thi cuối kỳ sẽ được cập nhật",
                content = "<p>Phòng Đào tạo sẽ công bố lịch thi chi tiết trong tuần tới.</p>",
                sentAt = "2026-12-09T10:30:00",
                isRead = false
            ),
            NotificationItem(
                id = "n3",
                title = "Nghỉ lễ Quốc khánh 02/09",
                content = "<p>Nhà trường nghỉ lễ vào ngày 02/09, sinh viên lưu ý lịch học.</p>",
                sentAt = "2026-09-01T07:00:00",
                isRead = true
            )
        )
    )

    private fun previewTimetable(mode: TimetableMode = TimetableMode.WEEK): TimetableUiState {
        val data = FeatureJson.parseTimetable(
            json(
                """
                {"result":true,"code":200,"data":{
                  "ten_hoc_ky":"Học kỳ 1 2026-2027","hoc_ky":"20261","is_show_tiet":true,
                  "ds_tuan_tkb":[
                    {"tuan_hoc_ky":"1","ngay_bat_dau":"2026-09-07","ngay_ket_thuc":"2026-09-13",
                     "ds_thoi_khoa_bieu":[
                       {"id_tkb":"t1","ma_mon":"CT101","ten_mon":"Lập trình hướng đối tượng","ma_nhom":"1",
                        "nhom_to":"1","thu_kieu_so":2,"tiet_bat_dau":1,"so_tiet":3,"gio_bat_dau":"07:00",
                        "gio_ket_thuc":"09:30","ma_phong":"P202","ten_giang_vien":"TS. Nguyễn Văn A",
                        "ngay_hoc":"2026-09-08","so_tin_chi":"3","gc_kqdk":"Mang laptop",
                        "dia_chi_co_so":"Cơ sở 1"},
                       {"id_tkb":"t2","ma_mon":"CT102","ten_mon":"Cơ sở dữ liệu","ma_nhom":"2",
                        "nhom_to":"2","thu_kieu_so":4,"tiet_bat_dau":4,"so_tiet":3,"gio_bat_dau":"09:45",
                        "gio_ket_thuc":"12:15","ma_phong":"P305","ten_giang_vien":"ThS. Trần Thị B",
                        "ngay_hoc":"2026-09-10","so_tin_chi":"3","dia_chi_co_so":"Cơ sở 1"}
                     ]},
                    {"tuan_hoc_ky":"2","ngay_bat_dau":"2026-09-14","ngay_ket_thuc":"2026-09-20",
                     "ds_thoi_khoa_bieu":[
                       {"id_tkb":"t3","ma_mon":"CT103","ten_mon":"Trí tuệ nhân tạo","ma_nhom":"1",
                        "nhom_to":"1","thu_kieu_so":3,"tiet_bat_dau":7,"so_tiet":3,"gio_bat_dau":"12:45",
                        "gio_ket_thuc":"15:15","ma_phong":"P401","ten_giang_vien":"TS. Lê Văn C",
                        "ngay_hoc":"2026-09-16","so_tin_chi":"3","dia_chi_co_so":"Cơ sở 2"}
                     ]}
                  ]
                }}
                """
            ),
            "Học kỳ 1 2026-2027"
        )
        return TimetableUiState(
            semesters = semesters(),
            selected = semesters().first(),
            data = data,
            selectedWeek = 0,
            viewMode = mode,
            semesterData = data,
            loaded = true
        )
    }

    private fun previewAttendance(): AttendanceUiState {
        val statuses = FeatureJson.parseAttendanceStatuses(
            json(
                """{"code":200,"data":{"ds_trang_thai_diem_danh":[
                    {"ma_trang_thai":0,"ten_trang_thai":"Có mặt"},
                    {"ma_trang_thai":1,"ten_trang_thai":"Vắng không phép"},
                    {"ma_trang_thai":2,"ten_trang_thai":"Vắng có phép"},
                    {"ma_trang_thai":3,"ten_trang_thai":"Vào trễ"},
                    {"ma_trang_thai":4,"ten_trang_thai":"Về sớm"},
                    {"ma_trang_thai":5,"ten_trang_thai":"Chưa điểm danh"}
                ]}}"""
            )
        )
        val data = FeatureJson.parseAttendance(
            json(
                """{"code":200,"is_show_ngay_diem_danh":true,
                    "ds_field_an":[],
                    "data":[
                      {"ngayHoc":"2026-09-08","maHocPhan":"CT101","tenHocPhan":"Lập trình hướng đối tượng",
                       "phong":"P202","tietBD":1,"soTiet":3,"trangThaiDiemDanh":0,
                       "tenGiangVien":"TS. Nguyễn Văn A","thoi_gian_diem_danh":"2026-09-08 07:02"},
                      {"ngayHoc":"2026-09-09","maHocPhan":"CT102","tenHocPhan":"Cơ sở dữ liệu",
                       "phong":"P305","tietBD":4,"soTiet":3,"trangThaiDiemDanh":2,
                       "tenGiangVien":"ThS. Trần Thị B","NoiDungGD":"Nghỉ có phép vì lý do cá nhân"},
                      {"ngayHoc":"2026-09-10","maHocPhan":"CT103","tenHocPhan":"Trí tuệ nhân tạo",
                       "phong":"P401","tietBD":7,"soTiet":3,"trangThaiDiemDanh":1,
                       "tenGiangVien":"TS. Lê Văn C"},
                      {"ngayHoc":"2026-09-15","maHocPhan":"CT104","tenHocPhan":"Mạng máy tính",
                       "phong":"P202","tietBD":1,"soTiet":2,"trangThaiDiemDanh":5}
                    ]}"""
            ),
            statuses
        )
        return AttendanceUiState(
            semesters = semesters(),
            selected = semesters().first(),
            data = data,
            loaded = true
        )
    }

    private fun previewTraining(): TrainingUiState {
        val evaluation = FeatureJson.parseTrainingEvaluation(
            json(
                """{"code":200,"data":{
                    "ds_nhom_cau_hoi":[
                      {"stt_group_nhom":"1","noi_dung":"Ý thức và kết quả học tập",
                       "tong_diem_toi_da":20,"tong_diem_tu_danh_gia":18,"tong_diem_cvht":18,
                       "ds_cau_hoi":[
                         {"id_cau_hoi":"ch1","so_thu_tu":"1","noi_dung":"Đi học đầy đủ, đúng giờ",
                          "diem_toi_da":10,"diem_tu_danh_gia":9,"diem_cvht":9,"diem_khoa":9,"diem_truong":9},
                         {"id_cau_hoi":"ch2","so_thu_tu":"2","noi_dung":"Hoàn thành bài tập và bài kiểm tra",
                          "diem_toi_da":10,"diem_tu_danh_gia":9,"diem_cvht":9,"diem_khoa":9,"diem_truong":9}
                       ]},
                      {"stt_group_nhom":"2","noi_dung":"Hoạt động ngoại khóa",
                       "tong_diem_toi_da":10,"tong_diem_tu_danh_gia":8,"tong_diem_cvht":8,
                       "ds_cau_hoi":[
                         {"id_cau_hoi":"ch3","so_thu_tu":"1","noi_dung":"Tham gia hoạt động Đoàn - Hội",
                          "diem_toi_da":10,"diem_tu_danh_gia":8,"diem_cvht":8,"diem_khoa":8,"diem_truong":8}
                       ]}
                    ],
                    "diem_ren_luyen":86,"xep_loai_ren_luyen":"Tốt",
                    "ghi_chu_sv":"Đã hoàn thành đầy đủ hoạt động học kỳ.",
                    "id_ket_qua_dgrl":"DGRL-20261-01","is_up_load_file_minh_chung":false,"is_ReadOnly":false
                  }}"""
            )
        )
        return TrainingUiState(
            semesters = semesters(),
            selected = semesters().first(),
            evaluation = evaluation,
            ghiChuSv = evaluation?.ghiChuSv.orEmpty(),
            loaded = true
        )
    }

    private fun previewGraduation(): GraduationUiState {
        val graduation = FeatureJson.parseGraduationResult(
            json(
                """{"code":200,"data":{
                    "thong_bao":"<p>Sinh viên đủ điều kiện xét tốt nghiệp.</p>",
                    "ds_mon_hoc_chua_dat":[],
                    "ds_ho_so_sinh_vien_con_thieu":[],"ds_ho_so_sinh_vien_da_nop":[
                      {"ten_ho_so":"Thẻ sinh viên"},{"ten_ho_so":"Bản sao bằng tốt nghiệp"}
                    ],
                    "ds_nhom_tu_chon":[],"diem_dieu_kien":"5.5","tin_chi_dieu_kien":"120",
                    "diem_trung_binh":"7.85","ket_qua":true,"xep_loai":"Khá",
                    "nganh":"Công nghệ thông tin","khoa_hoc":"K23","ma_he":"CQ","ten_he":"Chính quy",
                    "ma_lop":"CNTT-K23","ten_lop":"CNTT K23","ngay_xet":"2026-12-20",
                    "tin_chi_tong_cong":"132"
                  }}"""
            ),
            isGraduation = true
        )
        val preGraduation = FeatureJson.parseGraduationResult(
            json(
                """{"code":200,"data":{
                    "thong_bao":"<p>Kết quả xét tiền tốt nghiệp.</p>",
                    "ds_mon_hoc_chua_dat":[
                      {"ma_mon":"CT101","ten_mon":"Lập trình hướng đối tượng","so_tin_chi":"3",
                       "diem_thi":"3.5","hoc_ky":"20252","group_data":"Nhóm kiến thức cơ sở"}
                    ],
                    "ds_ho_so_sinh_vien_con_thieu":[{"ten_ho_so":"Giấy khai sinh"}],
                    "ds_ho_so_sinh_vien_da_nop":[{"ten_ho_so":"Thẻ sinh viên"}],
                    "ds_nhom_tu_chon":[],"diem_dieu_kien":"5.5","tin_chi_dieu_kien":"120",
                    "diem_trung_binh":"7.2","ket_qua":false,"xep_loai":"Trung bình",
                    "nganh":"Công nghệ thông tin","khoa_hoc":"K23","ten_he":"Chính quy",
                    "ten_lop":"CNTT K23","ngay_xet":"2026-12-15","tin_chi_tong_cong":"129"
                  }}"""
            ),
            isGraduation = false
        )
        return GraduationUiState(
            tab = GraduationTab.GRADUATION,
            results = mapOf(
                GraduationTab.GRADUATION to graduation,
                GraduationTab.PRE_GRADUATION to preGraduation
            )
        )
    }

    private fun previewExams(): ExamUiState {
        val data = FeatureJson.parseExams(
            json(
                """
                {"result":true,"code":200,"thong_bao_ghi_chu":"<p>Mang thẻ sinh viên và có mặt trước 15 phút.</p>",
                 "data":{
                   "ds_lich_thi":[
                     {"ma_mon":"CT101","ten_mon":"Lập trình hướng đối tượng","nhom_thi":"1","to_thi":"2",
                      "ngay_thi":"15/01/2027","gio_bat_dau":"08:00","so_phut":"90","ma_phong":"P101",
                      "dia_diem_thi":"Cơ sở 1 - Nhà A","ghi_chu_du_thi":"Có mặt sớm 15 phút",
                      "cam_thi":"Không sử dụng tài liệu","so_bao_danh":"SV001","hinh_thuc_thi":"Tự luận",
                      "si_so":"35","so_tin_chi":"3"},
                     {"ma_mon":"CT102","ten_mon":"Cơ sở dữ liệu","nhom_thi":"2","to_thi":"1",
                      "ngay_thi":"18/01/2027","gio_bat_dau":"13:30","so_phut":"75","ma_phong":"P305",
                      "dia_diem_thi":"Cơ sở 1 - Nhà B","hinh_thuc_thi":"Trắc nghiệm",
                      "so_bao_danh":"SV001","si_so":"40","so_tin_chi":"3"}
                   ],
                   "ds_lich_hoan_thi":[],"title_lich_hoan_thi":"Lịch hoàn thi",
                   "thong_bao_no_hoc_phi":""
                 }}
                """
            ),
            giuaKy = false
        )
        return ExamUiState(
            semesters = semesters(),
            selected = semesters().first(),
            data = data,
            loaded = true
        )
    }

    private val summaryJson = """
        {"result":true,"code":200,"data":{
          "ds_hoc_phi_hoc_ky":[
            {"ten_nhom_ct":"Học kỳ 2 2025-2026","hoc_phi":12000000,"mien_giam":500000,
             "duoc_ho_tro":0,"phai_thu":11500000,"tong_hoc_bong":1000000,"da_thu":5000000,
             "tong_da_phan_bo":0,"con_no":6500000},
            {"ten_nhom_ct":"Học kỳ 1 2026-2027","hoc_phi":14000000,"mien_giam":0,
             "phai_thu":14000000,"da_thu":0,"con_no":14000000}
          ],
          "is_tinh_tong":true,"is_show_hoc_bong":true,"is_show_phan_bo":false,
          "noi_dung_gia_han":"Gia hạn thanh toán đến 30/6/2027","ngay_gia_han":"2027-06-30"
        }}
    """

    private fun previewTuitionSummary(): TuitionUiState {
        val all = Semester(TuitionUiState.ALL_SEMESTERS_KEY, "Tất cả học kỳ", JsonPrimitive(0))
        return TuitionUiState(
            semesters = listOf(all) + semesters(),
            selected = all,
            summary = FeatureJson.parseTuitionSummary(json(summaryJson)),
            loaded = true
        )
    }

    private fun previewTuitionPayment(): TuitionUiState {
        val all = Semester(TuitionUiState.ALL_SEMESTERS_KEY, "Tất cả học kỳ", JsonPrimitive(0))
        val bills = FeatureJson.parseTuitionBills(
            json(
                """
                {"result":true,"code":200,"data":{
                  "ds_phieu_bao":[
                    {"so_phieu_bao":"PB-001","noi_dung":"Học phí học kỳ 1 2026-2027","phai_thu":14000000,
                     "ma_loai_thu":"HP","chi_tiet":"Thanh toán đợt 1","readonly":true,"state":false},
                    {"so_phieu_bao":"PB-002","noi_dung":"Học phí học kỳ 2 2025-2026","phai_thu":6500000,
                     "ma_loai_thu":"HP","chi_tiet":"Còn nợ","readonly":true,"state":false,
                     "is_cho_nhap_so_tien":true}
                  ],
                  "ds_phieu_bao_ktx":[
                    {"so_phieu_bao":"KTX-01","noi_dung":"Phí ký túc xá","phai_thu":900000}
                  ],
                  "is_thoi_gian_hp":true,"is_chon_mot_phieu":true,"is_cho_nhap_so_tien":true,
                  "thong_bao_hp":"","thong_bao_loi":"",
                  "tieu_de_button":"Thanh toán qua EduBill","URL_EduBill":"https://edubill.example/pay"
                }}
                """
            )
        )
        return TuitionUiState(
            semesters = listOf(all) + semesters(),
            selected = all,
            summary = FeatureJson.parseTuitionSummary(json(summaryJson)),
            banks = listOf(
                BankOption("BIDV", "Ngân hàng TMCP Đầu tư và Phát triển Việt Nam"),
                BankOption("VCB", "Ngân hàng TMCP Ngoại thương Việt Nam")
            ),
            paymentDialogVisible = true,
            bills = bills,
            loaded = true
        )
    }

    private fun previewInvoices(): InvoicesUiState {
        val all = Semester(TuitionUiState.ALL_SEMESTERS_KEY, "Tất cả học kỳ", JsonPrimitive(0))
        val page = FeatureJson.parseInvoices(
            json(
                """
                {"result":true,"code":200,"data":{
                  "ds_hoa_don_dien_tu":[
                    {"id_phieu_thu":"PT1","ghi_chu":"<p>Học phí học kỳ 2</p>","code_hoa_don":"C-001",
                     "so_hoa_don":"HD001","ngay_lap_hoa_don":"2026-06-15T10:00:00",
                     "ngay_thu_chi":"2026-06-15","nguoi_lap_hoa_don":"Phòng Kế toán",
                     "tien_phieu_thu":"5000000","ma_sinh_vien":"K235480106039",
                     "ten_day_du":"Trần Tùng Lâm","ma_lop":"CNTT-K23","hoc_ky":"20252"},
                    {"id_phieu_thu":"PT2","ghi_chu":"Học phí học kỳ 1","code_hoa_don":"C-002",
                     "so_hoa_don":"HD002","ngay_lap_hoa_don":"2026-09-20T09:15:00",
                     "tien_phieu_thu":"14000000","ma_sinh_vien":"K235480106039",
                     "ten_day_du":"Trần Tùng Lâm","hoc_ky":"20261"}
                  ],
                  "total_items":12,"is_viettel":true
                }}
                """
            )
        )
        return InvoicesUiState(
            semesters = listOf(all) + semesters(),
            selected = all,
            items = page.items,
            total = page.totalItems,
            provider = page.provider,
            loaded = true
        )
    }

    private fun previewGrades(): GradesUiState {
        val terms = FeatureJson.parseGrades(
            json(
                """
                {"result":true,"code":200,"data":{
                  "ghi_chu_xem_diem":"<p>Điểm có thể được cập nhật sau khi giảng viên hoàn tất nhập điểm.</p>",
                  "ds_diem_hocky":[
                    {"hoc_ky":"20252","ten_hoc_ky":"Học kỳ 2 2025-2026","dtb_hk_he4":"3.42",
                     "dtb_hk_he10":"8.5","so_tin_chi_dat_hk":"18","diemrl_hk":"92",
                     "phan_loai_rl_hk":"Xuất sắc","dtb_tich_luy_he_4":"3.35",
                     "dtb_tich_luy_he_10":"8.3","so_tin_chi_dat_tich_luy":"60",
                     "diemrl_hk_tl":"90","xep_loai_tkb_hk":"Giỏi",
                     "ds_diem_mon_hoc":[
                       {"ma_mon":"CT101","nhom_to":"1","ten_mon":"Lập trình hướng đối tượng",
                        "so_tin_chi":"3","diem_tk":"8.7","diem_tk_so":"3.7","diem_tk_chu":"A",
                        "diem_thi":"8.5","diem_k1":"8.5","ket_qua":1,"khong_tinh_diem_tbtl":false,
                        "ds_diem_thanh_phan":[
                          {"ten_thanh_phan":"Chuyên cần","trong_so":"10%","diem_thanh_phan":"9"},
                          {"ten_thanh_phan":"Bài tập lớn","trong_so":"30%","diem_thanh_phan":"8.5"},
                          {"ten_thanh_phan":"Thi cuối kỳ","trong_so":"60%","diem_thanh_phan":"8.5"}
                        ]},
                       {"ma_mon":"CT102","nhom_to":"2","ten_mon":"Cơ sở dữ liệu","so_tin_chi":"3",
                        "diem_tk":"7.2","diem_tk_so":"3.0","diem_tk_chu":"B","diem_thi":"7",
                        "ket_qua":1},
                       {"ma_mon":"CT103","nhom_to":"1","ten_mon":"Trí tuệ nhân tạo","so_tin_chi":"3",
                        "diem_tk":"5.8","diem_tk_so":"2.3","diem_tk_chu":"C","diem_thi":"5.5",
                        "ket_qua":1}
                     ]},
                    {"hoc_ky":"20251","ten_hoc_ky":"Học kỳ 1 2025-2026","dtb_hk_he4":"3.1",
                     "dtb_hk_he10":"7.8","so_tin_chi_dat_hk":"15",
                     "ds_diem_mon_hoc":[
                       {"ma_mon":"CT100","nhom_to":"1","ten_mon":"Nhập môn lập trình","so_tin_chi":"3",
                        "diem_tk":"8","diem_tk_so":"3.5","diem_tk_chu":"B+","diem_thi":"8","ket_qua":1}
                     ]}
                  ]
                }}
                """
            )
        )
        return GradesUiState(result = GradesResult(terms = terms), loaded = true)
    }

    private fun previewRegistration(): RegistrationUiState {
        val data = FeatureJson.parseRegistrationData(
            json(
                """
                {"result":true,"code":200,"data":{
                  "hoc_ky_dang_ky":"Học kỳ 1 2026-2027","ghi_chu_dkmh":"<p>Sinh viên kiểm tra kỹ nhóm tổ trước khi đăng ký.</p>",
                  "trong_thoi_gian_dang_ky":true,"so_tin_chi_min":14,
                  "ds_mon_hoc":[{"ma":"CT101","ten":"Lập trình hướng đối tượng"}],
                  "ds_nhom_to":[
                    {"id_to_hoc":101,"ma_mon":"CT101","ten_mon":"Lập trình hướng đối tượng","nhom_to":"1",
                     "so_tc":"3","is_dk":true,"enable":true,"sl_cl":"40","sl_con_lai":"5",
                     "ten_giang_vien":"TS. Nguyễn Văn A","ma_phong":"P202","lop":"CNTT-K23",
                     "tkb":"Thứ 2 tiết 1-3","lich_thi":"15/01/2027 08:00","so_tien_phai_dong":1500000},
                    {"id_to_hoc":102,"ma_mon":"CT102","ten_mon":"Cơ sở dữ liệu","nhom_to":"2",
                     "so_tc":"3","is_dk":false,"enable":true,"sl_cl":"40","sl_con_lai":"12",
                     "ten_giang_vien":"ThS. Trần Thị B","ma_phong":"P305","tkb":"Thứ 4 tiết 4-6"},
                    {"id_to_hoc":103,"ma_mon":"CT103","ten_mon":"Trí tuệ nhân tạo","nhom_to":"1",
                     "so_tc":"3","is_dk":false,"enable":false,"gc_enable":"Không đủ điều kiện tiên quyết",
                     "ten_giang_vien":"TS. Lê Văn C"}
                  ]
                }}
                """
            )
        )
        val registered = FeatureJson.parseRegisteredCourses(
            json(
                """
                {"result":true,"code":200,"data":{
                  "ds_mon_hoc":[{"ma":"CT101","ten":"Lập trình hướng đối tượng"}],
                  "ds_kqdkmh":[
                    {"id_kqdk":1,"ngay_dang_ky":"2026-08-20T08:00:00","enable_xoa":true,
                     "to_hoc":{"id_to_hoc":101,"ma_mon":"CT101","nhom_to":"1","so_tc":"3",
                               "ten_giang_vien":"TS. Nguyễn Văn A"}}
                  ]
                }}
                """
            )
        )
        return RegistrationUiState(data = data, registered = registered, loaded = true)
    }

    private fun previewCertificates(): CertificateUiState {
        val typeList = FeatureJson.parseCertificateTypes(
            json(
                """
                {"result":true,"code":200,"data":{
                  "is_show_ghi_chu_GCN":true,"is_thu_phi_vang_lai":true,
                  "ds_GiayCN":[
                    {"id_GiayCN":"1","ma_GiayCN":"GCN_BANGDIEM","ten_GiayCN":"Giấy chứng nhận bảng điểm",
                     "ten_nhom_GiayCN":"Giấy chứng nhận học vụ","loai_gcn":2,"le_phi":20000,
                     "id_bodem_gcn":"BD01","is_batbuoc_fileminhchung":true,"is_bang_diem":true,
                     "bang_diem_hoc_ky":true,"loai_vang_lai":{"don_gia":25000,"thue_vat":8,
                     "so_tien_thue":2000,"id_loai_thu":"LT01"},"don_gia":25000,"thue_vat":8,
                     "so_tien_thue":2000,"id_loai_thu":"LT01",
                     "ghi_chu_GiayCN":"<p>Hồ sơ hợp lệ được xử lý trong 5 ngày làm việc.</p>",
                     "noi_nhan_GiayCN":"Phòng Đào tạo","ghi_chu_loi_nhan_sv":"<p>Vui lòng kiểm tra kỹ thông tin trước khi gửi.</p>",
                     "ds_thong_tin_bo_sung":[
                       {"stt_gcnct":1,"noi_dung_cau_hoi":"Bạn cần ghi chú gì thêm?","noi_dung_tra_loi":"","is_bat_buoc":false}
                     ]},
                    {"id_GiayCN":"2","ma_GiayCN":"GCN_KHAC","ten_GiayCN":"Giấy xác nhận khác",
                     "ten_nhom_GiayCN":"Giấy chứng nhận học vụ","loai_gcn":1,"le_phi":10000,
                     "id_bodem_gcn":"BD02","is_batbuoc_fileminhchung":false,"is_bang_diem":false,
                     "bang_diem_hoc_ky":false,"ds_thong_tin_bo_sung":[]}
                  ]
                }}
                """
            )
        )
        val registrations = FeatureJson.parseCertificateRegistrations(
            json(
                """
                {"result":true,"code":200,"data":{
                  "ten_nhhk_gcn":"Học kỳ 1 2026-2027","show_don_vi_xu_ly":true,
                  "ds_XuLyCN":[
                    {"id_GiayCN":"1","id_GiayCN_SV":"100","ten_GiayCN":"Giấy chứng nhận bảng điểm",
                     "ly_do_dk_gcn":"Nộp hồ sơ xét tốt nghiệp","filename_minh_chung":"minhchung.pdf",
                     "filename_thanh_toan":"bienlai.pdf","ngaydk":"2026-12-10T08:30:00","trangthai":0,
                     "ds_tien_do":[
                       {"ten_don_vi":"Phòng Đào tạo","user_xu_ly":"Nguyễn Văn A",
                        "ngay_xu_ly":"2026-12-11T09:00:00","trang_thai_xu_ly":"Đã tiếp nhận hồ sơ",
                        "ma_trang_thai_xu_ly":1,"is_mute":false}
                     ]},
                    {"id_GiayCN":"1","id_GiayCN_SV":"99","ten_GiayCN":"Giấy chứng nhận bảng điểm",
                     "ly_do_dk_gcn":"Bổ sung bảng điểm","so_luong_bang_diem":2,"tu_hoc_ky":"20252",
                     "den_hoc_ky":"20261","le_phi":50000,"so_tien_de_nghi":50000,"ngan_hang":"BIDV",
                     "chi_nhanh":"Thái Nguyên","so_tai_khoan":"123456789","ten_chu_tai_khoan":"TRẦN TÙNG LÂM",
                     "ngaydk":"2026-12-01T10:00:00","ngay_cap":"2026-12-05T14:00:00","trangthai":3,
                     "so_gcn":"GCN-2026-001","trang_thai_xu_ly":"<p>Đã hoàn tất cấp giấy chứng nhận.</p>",
                     "phanhoi":"<p>Giấy chứng nhận đã được chuyển về văn phòng khoa.</p>",
                     "ds_phan_hoi":[{"ten_don_vi":"Phòng Đào tạo","ghi_chu":"Đã cấp GCN"}],
                     "ds_tien_do":[
                       {"ten_don_vi":"Phòng Đào tạo","user_xu_ly":"Nguyễn Văn A",
                        "ngay_xu_ly":"2026-12-02T08:00:00","trang_thai_xu_ly":"Đã tiếp nhận",
                        "ma_trang_thai_xu_ly":1,"is_mute":false},
                       {"ten_don_vi":"Ban Giám hiệu","ngay_xu_ly":"2026-12-05T14:00:00",
                        "trang_thai_xu_ly":"Đã ký cấp GCN","ma_trang_thai_xu_ly":3,"is_mute":false}
                     ],
                     "ds_thong_tin_bo_sung":[
                       {"noi_dung_cau_hoi":"Bạn cần ghi chú gì thêm?","noi_dung_tra_loi":"Gửi qua bưu điện"}
                     ]}
                  ]
                }}
                """
            )
        )
        val semesters = listOf(
            Semester("20252", "Học kỳ 2 2025-2026", JsonPrimitive(20252)),
            Semester("20261", "Học kỳ 1 2026-2027", JsonPrimitive(20261))
        )
        return CertificateUiState(
            loaded = true,
            allowed = true,
            types = typeList.types,
            isShowGhiChuGcn = typeList.isShowGhiChuGcn,
            isThuPhiVangLai = typeList.isThuPhiVangLai,
            registrations = registrations.items,
            showDonViXuLy = registrations.showDonViXuLy,
            tenNhhk = registrations.tenNhhk,
            semesters = semesters,
            selectedTypeId = "1",
            reason = "Nộp hồ sơ xét tốt nghiệp",
            extraAnswers = mapOf(0 to "Gửi qua bưu điện"),
            soLuongBangDiem = "2",
            tuHocKy = semesters[0],
            denHocKy = semesters[1],
            soTienDeNghi = "50000",
            nganHang = "BIDV",
            chiNhanh = "Thái Nguyên",
            soTaiKhoan = "123456789",
            tenChuTaiKhoan = "TRẦN TÙNG LÂM",
            paymentMethod = "online",
            filenameMinhChung = "minhchung.pdf",
            filenameThanhToan = "bienlai.pdf",
            filenameThongTin = "mau_don.pdf",
            guide = CertificateGuide(
                hasFile = true,
                url = "https://portal.tnut.edu.vn/huongdan-dkgcn.pdf",
                filename = "huongdan-dkgcn.pdf"
            )
        )
    }

    companion object {
        const val EXTRA_ROUTE = "route"
        private const val STUDENT = "Trần Tùng Lâm"
    }
}
