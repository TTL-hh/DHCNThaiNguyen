/**
 * Unit test cho parser và luồng gọi API của các tiện ích sinh viên (TKB, lịch thi, học phí, hóa đơn, điểm, ĐKMH, GCN, refresh token).
 */
package vn.edu.dhcnthainguyen.data

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.time.LocalDate
import java.util.Base64

class FeatureRepositoryTest {

    private lateinit var api: FakePortalApi
    private lateinit var session: InMemorySessionStore
    private lateinit var repository: PortalRepository

    @Before
    fun setUp() {
        api = FakePortalApi()
        session = InMemorySessionStore()
        repository = PortalRepository(api, session, GsonBuilder().serializeNulls().create())
    }

    private fun json(raw: String): JsonElement = JsonParser.parseString(raw)

    private fun loginResponse(
        access: String = "access-1",
        refresh: String? = "refresh-1",
        userName: String = "sv01"
    ) = LoginResponse(
        accessToken = access,
        refreshToken = refresh,
        idpc = "idpc-9",
        userName = userName,
        fullName = "Nguyễn Văn A"
    )

    private fun seedLoggedIn() {
        session.saveAuth(loginResponse())
        session.otpPending = false
        session.isSeeded = true
    }

    private fun ok(data: String): Response<JsonElement> =
        jsonSuccess("""{"result":true,"code":200,"message":"ok","data":$data}""")

    private fun inlineOk(payload: String): Response<JsonElement> = jsonSuccess(payload)

    // ------------------------------------------------------------------
    // Fixtures
    // ------------------------------------------------------------------

    private val timetableJson = """
        {"result":true,"code":200,"data":{
          "ten_hoc_ky":"Học kỳ 1 2026-2027","hoc_ky":"20261","is_show_tiet":true,
          "ds_tuan_tkb":[{
            "tuan_hoc_ky":"1","ngay_bat_dau":"2026-09-07","ngay_ket_thuc":"2026-09-13",
            "ds_thoi_khoa_bieu":[{
              "id_tkb":"tkb1","id_to_hoc":"123","ma_mon":"CT101","ten_mon":"Lập trình",
              "ma_nhom":"1","nhom_to":"1","thu_kieu_so":2,"tiet_bat_dau":1,"so_tiet":3,
              "gio_bat_dau":"07:00","gio_ket_thuc":"09:30","ma_phong":"P202",
              "ten_giang_vien":"GV A","ngay_hoc":"2026-09-08","so_tin_chi":"3",
              "gc_kqdk":"Mang laptop","dia_chi_co_so":"Cơ sở 2"
            }]
          }]
        }}
    """.trimIndent()

    private val examsJson = """
        {"result":true,"code":200,"ds_field_an":[],"thong_bao_ghi_chu":"<p>Mang thẻ SV</p>",
         "data":{
           "ds_lich_thi":[{
             "ma_mon":"CT101","ten_mon":"Lập trình","nhom_thi":"1","to_thi":"2",
             "ngay_thi":"15/01/2026","gio_bat_dau":"08:00","so_phut":"90","ma_phong":"P101",
             "dia_diem_thi":"Cơ sở 1","ghi_chu_du_thi":"Có mặt sớm","cam_thi":"Không dùng tài liệu",
             "so_bao_danh":"SV001","ma_co_so":"CS1","ghep_phong":"","tiet_bat_dau":"","so_tiet":"",
             "hinh_thuc_thi":"Tự luận","ghi_chu_sv":"","dot_thi":"1","ky_thi":"Chính",
             "so_thu_tu":"1","si_so":"30","so_tin_chi":"3"
           }],
           "ds_lich_hoan_thi":[{"ma_mon":"CT102","ten_mon":"Mạng","ngay_thi":"20/01/2026"}],
           "title_lich_hoan_thi":"Lịch hoàn thi",
           "thong_bao_no_hoc_phi":"<p>Nộp học phí</p>"
         }}
    """.trimIndent()

    private val tuitionSummaryJson = """
        {"result":true,"code":200,"data":{
          "ds_hoc_phi_hoc_ky":[
            {"ten_nhom_ct":"Học kỳ 1","hoc_phi":"12000000","mien_giam":"0","duoc_ho_tro":"0",
             "phai_thu":"12000000","da_thu":"5000000","tong_da_phan_bo":"0","con_no":"7000000",
             "tong_hoc_bong":"1000000"},
            {"ten_nhom_ct":"Học kỳ 2","hoc_phi":"10000000","mien_giam":"500000","phai_thu":"9500000",
             "da_thu":"0","con_no":"9500000"}
          ],
          "is_tinh_tong":true,"is_show_hoc_bong":true,"is_show_phan_bo":false,
          "noi_dung_gia_han":"Gia hạn đến 30/6","ngay_gia_han":"2026-06-30"
        }}
    """.trimIndent()

    private val tuitionDetailJson = """
        {"result":true,"code":200,"data":{
          "ds_phai_thu":[{
            "ma_mon":"CT101","dien_giai":"Học phí môn Lập trình","so_tin_chi_hp":"3",
            "don_gia":400000,"hoc_phi":1200000,"phai_thu":1200000,"is_hoc_lai":true,"ghi_chu":"HP"
          }],
          "ds_da_thu":[{"noi_dung_thu":"Thu học phí","da_thu":500000,"ngay_thu":"2026-01-10"}],
          "ds_mien_giam":[],
          "ds_hoc_bong_mg":[{"ten_hoc_bong":"Khuyến khích","tien_hoc_bong":200000}],
          "no_cu":100000,"da_mien_giam":50000,"is_hvsg":true,"is_show_don_gia":true,
          "is_show_phi_tai_lieu":false,"is_show_in_xac_nhan_thanh_toan":true
        }}
    """.trimIndent()

    private val tuitionBillsJson = """
        {"result":true,"code":200,"data":{
          "ds_phieu_bao":[{
            "so_phieu_bao":"PB1","noi_dung":"Học phí HK1","phai_thu":1500000,
            "ma_loai_thu":"HP","state":false,"readonly":true,"thanh_toan":1500000
          }],
          "ds_phieu_bao_ktx":[{"so_phieu_bao":"KTX1","phai_thu":300000}],
          "is_thoi_gian_hp":true,"is_chon_mot_phieu":true,"is_cho_nhap_so_tien":false,
          "is_dong_hp_edubill":false,"thong_bao_hp":"","thong_bao_loi":"",
          "tieu_de_button":"Thanh toán EduBill","URL_EduBill":"https://edubill.example/pay"
        }}
    """.trimIndent()

    private val invoicesJson = """
        {"result":true,"code":200,"data":{
          "ds_hoa_don_dien_tu":[{
            "id_phieu_thu":"PT1","ghi_chu":"<p>HK1</p>","code_hoa_don":"C-001","so_hoa_don":"HD001",
            "ngay_lap_hoa_don":"2026-01-15T10:00:00","ngay_thu_chi":"2026-01-15",
            "tien_phieu_thu":"1500000","ma_sinh_vien":"SV01","ten_day_du":"Nguyễn Văn A",
            "ma_lop":"CNTT1","ngay_sinh":"2004-05-01","hoc_ky":"20251"
          }],
          "total_items":25,"is_viettel":true
        }}
    """.trimIndent()

    private fun gradesJson(): String = """
        {"result":true,"code":200,"data":{
          "ghi_chu_xem_diem":"<p>Ghi chú xem điểm</p>",
          "ds_diem_hocky":[
            {"hoc_ky":"20252","ten_hoc_ky":"Học kỳ 2 2025-2026",
             "dtb_hk_he4":"3.2","dtb_hk_he10":"8.1","so_tin_chi_dat_hk":"18","diemrl_hk":"90",
             "phan_loai_rl_hk":"Xuất sắc","phan_loai_rl_hk_eg":"Excellent",
             "dtb_tich_luy_he_4":"3.1","dtb_tich_luy_he_10":"7.9",
             "so_tin_chi_dat_tich_luy":"60","diemrl_hk_tl":"88",
             "xep_loai_tkb_hk":"Giỏi","xep_loai_tkb_hk_eg":"Good",
             "ds_diem_mon_hoc":[
               {"ma_mon":"CT101","nhom_to":"1","ten_mon":"Lập trình","ten_mon_eg":"Programming",
                "so_tin_chi":"3","diem_tk":"8.5","diem_tk_so":"3.5","diem_tk_chu":"B+",
                "diem_thi":"8","diem_k1":"8","ket_qua":1,"hien_thi_ket_qua":"Đạt",
                "khong_tinh_diem_tbtl":true,"chuyen_diem_ve_hoc_ky":"20251",
                "ds_diem_thanh_phan":[{"ten_thanh_phan":"Chuyên cần","trong_so":"10%","diem_thanh_phan":"9"}]},
               {"ma_mon":"CT102","nhom_to":"2","ten_mon":"Mạng","so_tin_chi":"3",
                "diem_tk":"4","diem_tk_so":"1","diem_tk_chu":"D","diem_thi":"3","ket_qua":0}
             ]},
            {"hoc_ky":"20251","ten_hoc_ky":"Học kỳ 1 2025-2026",
             "dtb_hk_he4":"3.0","dtb_hk_he10":"7.5","so_tin_chi_dat_hk":"15",
             "ds_diem_mon_hoc":[
               {"ma_mon":"CT101","nhom_to":"1","ten_mon":"Lập trình","so_tin_chi":"3",
                "diem_tk":"9.0","diem_tk_so":"4.0","diem_tk_chu":"A","diem_thi":"9","ket_qua":1},
               {"ma_mon":"CT103","nhom_to":"1","ten_mon":"Trí tuệ nhân tạo","so_tin_chi":"3",
                "diem_tk":"8.0","diem_tk_so":"3.5","diem_tk_chu":"B+","diem_thi":"8","ket_qua":1}
             ]}
          ]
        }}
    """.trimIndent()

    private fun pdfBase64(content: String = "%PDF-1.4-test"): String =
        Base64.getEncoder().encodeToString(content.toByteArray())

    private fun invoiceItem(
        id: String = "PT1",
        ghiChu: String = "HK1",
        code: String = "C-001",
        soHoaDon: String = "SO 1/26"
    ) = InvoiceItem(
        idPhieuThu = id,
        ghiChu = ghiChu,
        codeHoaDon = code,
        soHoaDon = soHoaDon
    )

    // ------------------------------------------------------------------
    // Parse model
    // ------------------------------------------------------------------

    @Test
    fun `parseSemesters keeps numeric and string hoc_ky types`() {
        val result = FeatureJson.parseSemesters(
            json(
                """{"data":{"ds_hoc_ky":[
                    {"hoc_ky":20261,"ten_hoc_ky":"Học kỳ 1 2026-2027"},
                    {"hoc_ky":"20252","ten_hoc_ky":""}
                ]}}"""
            )
        )

        assertEquals(2, result.size)
        assertEquals("20261", result[0].hocKy)
        assertEquals("Học kỳ 1 2026-2027", result[0].tenHocKy)
        assertTrue(result[0].requestValue.isJsonPrimitive)
        assertEquals(20261, result[0].requestValue.asInt)
        assertEquals("20252", result[1].hocKy)
        assertEquals("Học kỳ 20252", result[1].tenHocKy)
        assertEquals("20252", result[1].requestValue.asString)
    }

    @Test
    fun `parseTimetable maps weeks and sessions`() {
        val data = FeatureJson.parseTimetable(json(timetableJson), fallbackTitle = "Fallback")

        assertEquals("Học kỳ 1 2026-2027", data.title)
        assertEquals("20261", data.hocKy)
        assertTrue(data.isShowTiet)
        val week = data.weeks.single()
        assertEquals("1", week.tuanHocKy)
        assertEquals("2026-09-07", week.ngayBatDau)
        assertEquals("2026-09-13", week.ngayKetThuc)
        assertEquals("Tuần 1 (2026-09-07 - 2026-09-13)", week.label)
        val item = week.items.single()
        assertEquals("tkb1", item.idTkb)
        assertEquals("CT101", item.maMon)
        assertEquals("Lập trình", item.subjectName)
        assertEquals(2, item.thu)
        assertEquals(1, item.tietBatDau)
        assertEquals(3, item.soTiet)
        assertEquals("P202", item.maPhong)
        assertEquals("GV A", item.tenGiangVien)
        assertEquals("2026-09-08", item.ngayHoc)
        assertEquals("07:00", item.gioBatDau)
        assertEquals("09:30", item.gioKetThuc)
        assertEquals("Mang laptop", item.ghiChu)
        assertEquals("Cơ sở 2", item.diaChiCoSo)
        assertEquals("3", item.soTinChi)
    }

    @Test
    fun `parseExams maps main, make-up items and notes`() {
        val schedule = FeatureJson.parseExams(json(examsJson), giuaKy = true)

        assertTrue(schedule.giuaKy)
        assertEquals("<p>Mang thẻ SV</p>", schedule.note)
        assertEquals("<p>Nộp học phí</p>", schedule.noTuitionNote)
        assertEquals("Lịch hoàn thi", schedule.makeUpTitle)

        val exam = schedule.items.single()
        assertEquals("Lập trình", exam.subjectName)
        assertEquals("CT101", exam.maMon)
        assertEquals("1", exam.nhomThi)
        assertEquals("2", exam.toThi)
        assertEquals("15/01/2026", exam.ngayThi)
        assertEquals("08:00", exam.gioBatDau)
        assertEquals("90", exam.soPhut)
        assertEquals("P101", exam.maPhong)
        assertEquals("Cơ sở 1", exam.diaDiemThi)
        assertEquals("Có mặt sớm", exam.ghiChuDuThi)
        assertEquals("Không dùng tài liệu", exam.camThi)
        assertEquals("SV001", exam.soBaoDanh)
        assertEquals("CS1", exam.maCoSo)
        assertEquals("Tự luận", exam.hinhThucThi)
        assertEquals("1", exam.dotThi)
        assertEquals("Chính", exam.kyThi)
        assertEquals("30", exam.siSo)
        assertEquals("3", exam.soTinChi)
        assertEquals("202601150800", exam.sortKey)

        assertEquals("Mạng", schedule.makeUpItems.single().subjectName)
    }

    @Test
    fun `parseTuitionSummary aggregates totals and flags`() {
        val summary = FeatureJson.parseTuitionSummary(json(tuitionSummaryJson))

        assertEquals(2, summary.items.size)
        assertEquals("Học kỳ 1", summary.items[0].groupName)
        assertTrue(summary.isTinhTong)
        assertTrue(summary.isShowHocBong)
        assertFalse(summary.isShowPhanBo)
        assertEquals(22_000_000.0, summary.hocPhi, 0.001)
        assertEquals(500_000.0, summary.mienGiam, 0.001)
        assertEquals(21_500_000.0, summary.phaiThu, 0.001)
        assertEquals(5_000_000.0, summary.daThu, 0.001)
        assertEquals(1_000_000.0, summary.tongHocBong, 0.001)
        assertEquals(16_500_000.0, summary.conNo, 0.001)
        assertEquals("Gia hạn đến 30/6", summary.noiDungGiaHan)
        assertEquals("2026-06-30", summary.ngayGiaHan)
    }

    @Test
    fun `parseTuitionSummary prefers semester name and keeps fee label`() {
        val summary = FeatureJson.parseTuitionSummary(
            json(
                """
                {"result":true,"code":200,"data":{"ds_hoc_phi_hoc_ky":[
                  {"nhhk":20231,"ten_nhom_ct":"Thu Học Phí",
                   "ten_hoc_ky":"Học kỳ 1 - Năm học 2023 - 2024","hoc_phi":"4620000",
                   "phai_thu":"4620000","da_thu":"4249500","con_no":"370500"}
                ]}}
                """
            )
        )

        val item = summary.items.single()
        assertEquals("Học kỳ 1 - Năm học 2023 - 2024", item.groupName)
        assertEquals("Thu Học Phí", item.groupLabel)
        assertEquals("20231", item.hocKy)
        assertEquals(4_620_000.0, item.phaiThu)
    }

    @Test
    fun `parseTuitionDetail maps lines and totals`() {
        val detail = FeatureJson.parseTuitionDetail(json(tuitionDetailJson))

        assertEquals(120_0000.0, detail.tongPhaiThu, 0.001)
        assertEquals(500_000.0, detail.tongDaThu, 0.001)
        assertEquals(100_000.0, detail.noCu)
        assertEquals(50_000.0, detail.daMienGiam)
        assertTrue(detail.isHvsg)
        assertTrue(detail.isShowDonGia)
        assertFalse(detail.isShowPhiTaiLieu)
        assertTrue(detail.isShowInXacNhan)
        assertFalse(detail.isEmpty)

        val line = detail.phaiThu.single()
        assertEquals("Học phí môn Lập trình", line.title)
        assertEquals(120_0000.0, line.amount)
        assertEquals("HP", line.extra)
        assertTrue(line.subtitle!!.contains("CT101"))
        assertTrue(line.subtitle.contains("3 TC"))
        assertTrue(line.subtitle.contains("Học lại"))

        assertEquals("Thu học phí", detail.daThu.single().title)
        assertEquals(500_000.0, detail.daThu.single().amount)
        assertEquals("Khuyến khích", detail.hocBong.single().title)
        assertEquals(200_000.0, detail.hocBong.single().amount)
    }

    @Test
    fun `parseTuitionBills maps bills, ktx bills and edubill flags`() {
        val bills = FeatureJson.parseTuitionBills(json(tuitionBillsJson))

        assertTrue(bills.isInPaymentPeriod)
        assertTrue(bills.isSingleBillOnly)
        assertFalse(bills.isAllowCustomAmount)
        assertFalse(bills.isEduBillEnabled)
        assertNull(bills.message)
        assertNull(bills.errorMessage)
        assertEquals("Thanh toán EduBill", bills.buttonTitle)
        assertEquals("https://edubill.example/pay", bills.eduBillUrl)

        val bill = bills.bills.single()
        assertEquals("PB1", bill.soPhieuBao)
        assertEquals("Học phí HK1", bill.title)
        assertEquals("HP", bill.maLoaiThu)
        assertEquals(1_500_000.0, bill.phaiThu)
        assertFalse(bill.isChoNhapSoTien)
        assertEquals("KTX1", bills.ktxBills.single().soPhieuBao)
        assertEquals(300_000.0, bills.ktxBills.single().phaiThu)

        val withCustom = FeatureJson.parseTuitionBills(
            json(
                """{"data":{"is_cho_nhap_so_tien":true,
                    "ds_phieu_bao":[{"so_phieu_bao":"PB2","noi_dung":"Học phí","phai_thu":"2000000",
                    "is_cho_nhap_so_tien":true,"readonly":true,"state":false}],
                    "thong_bao_hp":"Hết hạn thanh toán","thong_bao_loi":"Lỗi phiếu báo"}}"""
            )
        )
        assertTrue(withCustom.isAllowCustomAmount)
        assertTrue(withCustom.bills.single().isChoNhapSoTien)
        assertEquals(2_000_000.0, withCustom.bills.single().phaiThu)
        assertEquals("Hết hạn thanh toán", withCustom.message)
        assertEquals("Lỗi phiếu báo", withCustom.errorMessage)
    }

    @Test
    fun `parseInvoices maps items, total and provider flags`() {
        val page = FeatureJson.parseInvoices(json(invoicesJson))

        assertEquals(25, page.totalItems)
        assertEquals(InvoiceProvider.VIETTEL, page.provider)
        val item = page.items.single()
        assertEquals("PT1", item.idPhieuThu)
        assertEquals("C-001", item.codeHoaDon)
        assertEquals("HD001", item.soHoaDon)
        assertEquals("<p>HK1</p>", item.ghiChu)
        assertEquals("2026-01-15T10:00:00", item.ngayLapHoaDon)
        assertEquals(1_500_000.0, item.tienPhieuThu)
        assertEquals("SV01", item.maSinhVien)
        assertEquals("Nguyễn Văn A", item.tenDayDu)
        assertEquals("CNTT1", item.maLop)
        assertEquals("20251", item.hocKy)

        fun providerFor(flag: String) = FeatureJson.parseInvoices(
            json("""{"data":{"ds_hoa_don_dien_tu":[],"total_items":0,"$flag":true}}""")
        ).provider
        assertEquals(InvoiceProvider.VNPT, providerFor("is_vnpt"))
        assertEquals(InvoiceProvider.MISA, providerFor("is_misa"))
        assertEquals(InvoiceProvider.WINTECH, providerFor("is_wintech"))
        assertEquals(InvoiceProvider.DREAMSOFT, providerFor("is_dreamsoft"))
        assertEquals(InvoiceProvider.UNKNOWN, FeatureJson.parseInvoices(json("""{"data":{}}""")).provider)
    }

    @Test
    fun `parseRegistrationData maps groups, fallbacks and flags`() {
        val data = FeatureJson.parseRegistrationData(
            json(
                """{"result":true,"code":200,"data":{
                  "hoc_ky_dang_ky":"Học kỳ 2 2025-2026","ghi_chu_dkmh":"<p>Ghi chú ĐKMH</p>",
                  "trong_thoi_gian_dang_ky":true,"so_tin_chi_min":14,
                  "ds_mon_hoc":[{"ma":"CT101","ten":"Lập trình"}],
                  "ds_nhom_to":[
                    {"id_to_hoc":123,"id_mon":"M1","ma_mon":"CT101","nhom_to":"1","so_tc":"3",
                     "is_dk":true,"enable":true,"sl_cl":"40","sl_con_lai":"5","ten_giang_vien":"GV A",
                     "is_ctdt":true,"tkb":"Thứ 2","so_tien_phai_dong":1500000},
                    {"id_to_hoc":124,"ma_mon":"CT102","ten_mon":"Mạng","nhom_to":"2",
                     "is_dk":false,"enable":false,"gc_enable":"Không đủ điều kiện"}
                  ]
                }}"""
            )
        )

        assertEquals("Học kỳ 2 2025-2026", data.hocKyTitle)
        assertEquals("<p>Ghi chú ĐKMH</p>", data.note)
        assertTrue(data.inPeriod)
        assertEquals(14, data.minCredits)
        assertEquals("Lập trình", data.subjectNames["CT101"])
        assertEquals(2, data.groups.size)

        val first = data.groups[0]
        assertEquals("123", first.idToHoc)
        assertEquals("Lập trình", first.tenMon)
        assertEquals("3", first.soTc)
        assertEquals("GV A", first.tenGiangVien)
        assertEquals("40", first.siSo)
        assertEquals("5", first.conLai)
        assertTrue(first.isRegistered)
        assertTrue(first.enabled)
        assertTrue(first.isCtdt)
        assertEquals("Thứ 2", first.tkb)
        assertEquals(1_500_000.0, first.hocPhi)
        assertEquals("123", first.requestId.asString)

        val second = data.groups[1]
        assertEquals("Mạng", second.tenMon)
        assertFalse(second.isRegistered)
        assertFalse(second.enabled)
        assertEquals("Không đủ điều kiện", second.disabledReason)
    }

    @Test
    fun `parseRegisteredCourses maps to_hoc and cancellation flags`() {
        val courses = FeatureJson.parseRegisteredCourses(
            json(
                """{"result":true,"code":200,"data":{
                  "ds_mon_hoc":[{"ma":"CT101","ten":"Lập trình"}],
                  "ds_kqdkmh":[
                    {"id_kqdk":1,"ngay_dang_ky":"2026-01-05T08:00:00","enable_xoa":true,
                     "to_hoc":{"id_to_hoc":123,"id_mon":"M1","ma_mon":"CT101","nhom_to":"1",
                               "so_tc":"3","ten_giang_vien":"GV A"}},
                    {"id_kqdk":2,"enable_xoa":false,"dien_giai_enable_xoa":"Không thể huỷ",
                     "to_hoc":{"id_to_hoc":125,"ma_mon":"CT103","nhom_to":"1","ten_mon":"Trí tuệ nhân tạo"}}
                  ]
                }}"""
            )
        )

        assertEquals(2, courses.size)
        val first = courses[0]
        assertEquals("1", first.idKqdk)
        assertEquals("123", first.idToHoc)
        assertEquals("Lập trình", first.tenMon)
        assertEquals("1", first.nhomTo)
        assertEquals("3", first.soTc)
        assertEquals("GV A", first.tenGiangVien)
        assertEquals("2026-01-05T08:00:00", first.ngayDangKy)
        assertTrue(first.canCancel)
        assertEquals("123", first.requestId.asString)

        val second = courses[1]
        assertEquals("Trí tuệ nhân tạo", second.tenMon)
        assertFalse(second.canCancel)
        assertEquals("Không thể huỷ", second.cancelDisabledReason)
    }

    @Test
    fun `parseRegistrationResult handles success, warning and removed ids`() {
        val success = FeatureJson.parseRegistrationResult(
            json(
                """{"result":true,"code":200,"message":"","data":{
                  "is_thanh_cong":true,"thong_bao_loi":"Đăng ký thành công",
                  "thong_bao_tien_quyet":"Học lại môn tiên quyết","id_to_hoc_xoa":"12, 34"
                }}"""
            )
        )
        assertFalse(success.needsConfirm)
        assertTrue(success.success)
        assertEquals("Học lại môn tiên quyết\nĐăng ký thành công", success.message)
        assertEquals("Học lại môn tiên quyết", success.warning)
        assertEquals(listOf("12", "34"), success.removedIds)
        assertNull(success.error)

        val confirm = FeatureJson.parseRegistrationResult(
            json(
                """{"result":true,"code":200,"message":"Bạn đã đăng ký môn học khác. Tiếp tục?",
                  "data":{"is_choose":true,"is_thanh_cong":true,"id_to_hoc_xoa":"12"}}"""
            )
        )
        assertTrue(confirm.needsConfirm)
        assertTrue(confirm.success)
        assertEquals("Bạn đã đăng ký môn học khác. Tiếp tục?", confirm.message)
        assertEquals(listOf("12"), confirm.removedIds)
        assertNull(confirm.error)

        val confirmFailure = FeatureJson.parseRegistrationResult(
            json(
                """{"result":true,"code":200,"message":"Xác nhận thay đổi?",
                  "data":{"is_choose":true,"is_thanh_cong":false,"thong_bao_loi":"Lỗi ràng buộc",
                  "id_to_hoc_xoa":[12,34]}}"""
            )
        )
        assertTrue(confirmFailure.needsConfirm)
        assertFalse(confirmFailure.success)
        assertEquals("Xác nhận thay đổi?", confirmFailure.message)
        assertEquals("Lỗi ràng buộc", confirmFailure.error)
        assertEquals(listOf("12", "34"), confirmFailure.removedIds)
    }

    @Test
    fun `parseRegistrationResult handles failure and missing data`() {
        val failure = FeatureJson.parseRegistrationResult(
            json("""{"result":false,"code":200,"message":"Lỗi chung","data":{"is_thanh_cong":false,"thong_bao_loi":"Lớp đã đầy"}}""")
        )
        assertFalse(failure.success)
        assertFalse(failure.needsConfirm)
        assertEquals("Lớp đã đầy", failure.error)

        val noData = FeatureJson.parseRegistrationResult(
            json("""{"result":false,"code":500,"message":"Hệ thống bận"}""")
        )
        assertFalse(noData.success)
        assertEquals("Hệ thống bận", noData.error)

        val noErrorNotice = FeatureJson.parseRegistrationResult(
            json("""{"result":true,"code":200,"data":{"is_thanh_cong":true}}""")
        )
        assertTrue(noErrorNotice.success)
        assertNull(noErrorNotice.message)
        assertTrue(FeatureJson.parseIdList(null).isEmpty())
    }

    // ------------------------------------------------------------------
    // Repository: request bodies + auth
    // ------------------------------------------------------------------

    @Test
    fun `getTimetable sends numeric semester filter and parses weeks`() = runTest {
        seedLoggedIn()
        api.timetableWeeksHandler = { jsonSuccess(timetableJson) }
        val semester = Semester("20261", "Học kỳ 1 2026-2027", JsonPrimitive(20261))

        val data = repository.getTimetable(semester)

        assertEquals("Lập trình", data.weeks.single().items.single().subjectName)
        val body = api.timetableWeekRequests.single().asJsonObject
        val filter = body.getAsJsonObject("filter")
        assertEquals(20261, filter.get("hoc_ky").asInt)
        assertEquals("", filter.get("ten_hoc_ky").asString)
        val additional = body.getAsJsonObject("additional")
        val paging = additional.getAsJsonObject("paging")
        assertEquals(100, paging.get("limit").asInt)
        assertEquals(1, paging.get("page").asInt)
        val ordering = additional.getAsJsonArray("ordering").single().asJsonObject
        assertTrue(ordering.get("name").isJsonNull)
        assertTrue(ordering.get("order_type").isJsonNull)
    }

    @Test
    fun `feature call refreshes token on http 401 and retries once`() = runTest {
        seedLoggedIn()
        var calls = 0
        api.timetableSemestersHandler = {
            calls++
            if (calls == 1) {
                errorResponse(401, """{"message":"Token expired"}""")
            } else {
                ok("""{"ds_hoc_ky":[{"hoc_ky":20261,"ten_hoc_ky":"HK1"}]}""")
            }
        }
        api.refreshHandler = { _, _ -> Response.success(loginResponse(access = "new-access", refresh = "refresh-2")) }

        val semesters = repository.getTimetableSemesters()

        assertEquals(2, calls)
        assertEquals(1, api.refreshCalls.size)
        assertEquals("new-access", session.accessToken)
        assertEquals("20261", semesters.single().hocKy)
    }

    @Test
    fun `feature call with body code 401 refreshes and retries`() = runTest {
        seedLoggedIn()
        var calls = 0
        api.examSemestersHandler = {
            calls++
            if (calls == 1) {
                jsonSuccess("""{"result":false,"code":401,"message":"Phiên hết hạn"}""")
            } else {
                ok("""{"ds_hoc_ky":[{"hoc_ky":20252,"ten_hoc_ky":"HK2"}]}""")
            }
        }
        api.refreshHandler = { _, _ -> Response.success(loginResponse(access = "new-access")) }

        val semesters = repository.getExamSemesters()

        assertEquals(2, calls)
        assertEquals(1, api.refreshCalls.size)
        assertEquals("20252", semesters.single().hocKy)
    }

    @Test
    fun `feature call with http 412 requests OTP and keeps token`() = runTest {
        seedLoggedIn()
        api.examScheduleHandler = { errorResponse(412, """{"message":"OTP required"}""") }

        expectThrowsFeature<OtpRequiredException> {
            repository.getExamSchedule(Semester("20261", "HK1"), midterm = false)
        }
        assertTrue(api.refreshCalls.isEmpty())
        assertEquals("access-1", session.accessToken)
    }

    @Test
    fun `feature call business error code surfaces message`() = runTest {
        seedLoggedIn()
        api.timetableSemestersHandler = {
            jsonSuccess("""{"result":false,"code":500,"message":"Không có dữ liệu học kỳ"}""")
        }

        val error = expectThrowsFeature<PortalException> { repository.getTimetableSemesters() }
        assertEquals("Không có dữ liệu học kỳ", error.message)
    }

    @Test
    fun `getExamSchedule sends midterm flag and parses response`() = runTest {
        seedLoggedIn()
        api.examScheduleHandler = { jsonSuccess(examsJson) }

        val schedule = repository.getExamSchedule(
            Semester("20261", "HK1", JsonPrimitive(20261)),
            midterm = true
        )

        val filter = api.examScheduleRequests.single().asJsonObject.getAsJsonObject("filter")
        assertEquals(20261, filter.get("hoc_ky").asInt)
        assertTrue(filter.get("is_giua_ky").asBoolean)
        assertEquals("Lập trình", schedule.items.single().subjectName)
    }

    // ------------------------------------------------------------------
    // Repository: học phí + thanh toán
    // ------------------------------------------------------------------

    @Test
    fun `getTuitionSummary and detail call correct endpoints`() = runTest {
        seedLoggedIn()
        api.tuitionSummaryHandler = { jsonSuccess(tuitionSummaryJson) }
        api.tuitionDetailHandler = { jsonSuccess(tuitionDetailJson) }

        val summary = repository.getTuitionSummary()
        val detail = repository.getTuitionDetail(Semester("20252", "HK2", JsonPrimitive(20252)))

        assertEquals(21_500_000.0, summary.phaiThu, 0.001)
        assertEquals(120_0000.0, detail.tongPhaiThu, 0.001)
        val filter = api.tuitionDetailRequests.single().asJsonObject.getAsJsonObject("filter")
        assertEquals(20252, filter.get("hoc_ky").asInt)
    }

    @Test
    fun `createTuitionPayment sends single bill with bank and returns url`() = runTest {
        seedLoggedIn()
        val bills = FeatureJson.parseTuitionBills(json(tuitionBillsJson))
        api.createPaymentHandler = {
            jsonSuccess("""{"result":true,"code":200,"data":{"url_bidv":"https://pay.example/abc"}}""")
        }

        val url = repository.createTuitionPayment(bills.bills.single(), bankId = "BIDV")

        assertEquals("https://pay.example/abc", url)
        val array = api.createPaymentRequests.single().asJsonArray
        assertEquals(1, array.size())
        val payload = array.single().asJsonObject
        assertEquals("BIDV", payload.get("idx_ngan_hang").asString)
        assertTrue(payload.get("state").asBoolean)
        assertFalse(payload.get("readonly").asBoolean)
        assertEquals(1_500_000.0, payload.get("thanh_toan").asDouble, 0.001)
        assertEquals(1_500_000.0, payload.get("phai_thu").asDouble, 0.001)
        assertEquals("PB1", payload.get("so_phieu_bao").asString)
        assertEquals("Học phí HK1", payload.get("noi_dung").asString)
    }

    @Test
    fun `createTuitionPayment overrides phai_thu when custom amount is given`() = runTest {
        seedLoggedIn()
        val bill = FeatureJson.parseTuitionBills(json(tuitionBillsJson)).bills.single()
        api.createPaymentHandler = {
            jsonSuccess("""{"result":true,"code":200,"url_bidv":"https://pay.example/custom"}""")
        }

        val url = repository.createTuitionPayment(bill, bankId = "VCB", amount = 500_000.0)

        assertEquals("https://pay.example/custom", url)
        val payload = api.createPaymentRequests.single().asJsonArray.single().asJsonObject
        assertEquals("VCB", payload.get("idx_ngan_hang").asString)
        assertEquals(500_000.0, payload.get("thanh_toan").asDouble, 0.001)
        assertEquals(500_000.0, payload.get("phai_thu").asDouble, 0.001)
    }

    @Test
    fun `createTuitionPayment surfaces http business error message`() = runTest {
        seedLoggedIn()
        val bill = FeatureJson.parseTuitionBills(json(tuitionBillsJson)).bills.single()
        api.createPaymentHandler = {
            errorResponse(500, """{"result":false,"code":500,"message":"Hết thời gian thanh toán"}""")
        }

        val error = expectThrowsFeature<PortalException> {
            repository.createTuitionPayment(bill, bankId = "BIDV")
        }
        assertEquals("Hết thời gian thanh toán", error.message)
    }

    @Test
    fun `createTuitionPayment with result false and no url reports server message`() = runTest {
        seedLoggedIn()
        val bill = FeatureJson.parseTuitionBills(json(tuitionBillsJson)).bills.single()
        api.createPaymentHandler = {
            jsonSuccess("""{"result":false,"code":200,"message":"Không tạo được giao dịch"}""")
        }

        val error = expectThrowsFeature<PortalException> {
            repository.createTuitionPayment(bill, bankId = "BIDV")
        }
        assertEquals("Không tạo được giao dịch", error.message)
    }

    @Test
    fun `getBanks parses bank options from data array`() = runTest {
        seedLoggedIn()
        api.banksHandler = {
            ok("""[{"idx_ngan_hang":"BIDV","ten_ngan_hang":"Ngân hàng BIDV"},{"idx_ngan_hang":970436,"ten_ngan_hang":"Vietcombank"}]""")
        }

        val banks = repository.getBanks()

        assertEquals(2, banks.size)
        assertEquals(BankOption("BIDV", "Ngân hàng BIDV"), banks[0])
        assertEquals(BankOption("970436", "Vietcombank"), banks[1])
    }

    // ------------------------------------------------------------------
    // Repository: hóa đơn điện tử
    // ------------------------------------------------------------------

    @Test
    fun `getInvoiceSemesters body code 401 returns empty list without refreshing session`() = runTest {
        seedLoggedIn()
        api.invoiceSemestersHandler = {
            jsonSuccess("""{"result":false,"code":401,"message":"Chưa có học kỳ"}""")
        }

        val semesters = repository.getInvoiceSemesters()

        assertTrue(semesters.isEmpty())
        assertTrue(api.refreshCalls.isEmpty())
        assertEquals("access-1", session.accessToken)
    }

    @Test
    fun `getInvoices sends filter, paging and ordering and parses provider`() = runTest {
        seedLoggedIn()
        api.invoicesHandler = { jsonSuccess(invoicesJson) }
        val semester = Semester("0", "Tất cả học kỳ", JsonPrimitive(0))

        val page = repository.getInvoices(semester, "hóa đơn 1", page = 2)

        assertEquals(25, page.totalItems)
        assertEquals(InvoiceProvider.VIETTEL, page.provider)
        assertEquals("HD001", page.items.single().soHoaDon)

        val body = api.invoiceRequests.single().asJsonObject
        val filter = body.getAsJsonObject("filter")
        assertEquals(0, filter.get("hoc_ky").asInt)
        assertEquals("hóa đơn 1", filter.get("tim_kiem").asString)
        val additional = body.getAsJsonObject("additional")
        val paging = additional.getAsJsonObject("paging")
        assertEquals(10, paging.get("limit").asInt)
        assertEquals(2, paging.get("page").asInt)
        val ordering = additional.getAsJsonArray("ordering")
        assertEquals(2, ordering.size())
        assertEquals("hoc_ky", ordering[0].asJsonObject.get("name").asString)
        assertEquals(1, ordering[0].asJsonObject.get("order_type").asInt)
        assertEquals("so_hoa_don", ordering[1].asJsonObject.get("name").asString)
        assertEquals(0, ordering[1].asJsonObject.get("order_type").asInt)
    }

    @Test
    fun `downloadInvoice viettel returns pdf bytes with sanitized file name`() = runTest {
        seedLoggedIn()
        api.viettelInvoiceHandler = { _, _ ->
            textSuccess("""{"errorCode":"0","description":"","fileToBytes":"${pdfBase64()}"}""")
        }

        val result = repository.downloadInvoice(invoiceItem(id = "PT1", ghiChu = "HK1"), InvoiceProvider.VIETTEL)

        assertTrue(result is InvoiceDownload.Pdf)
        result as InvoiceDownload.Pdf
        assertEquals("hoa-don-SO_1_26.pdf", result.fileName)
        assertEquals("%PDF-1.4-test", String(result.bytes))
        assertEquals("viettel:PT1:HK1", api.invoiceDownloadRequests.single())
    }

    @Test
    fun `downloadInvoice viettel raises server description on error code`() = runTest {
        seedLoggedIn()
        api.viettelInvoiceHandler = { _, _ ->
            textSuccess("""{"errorCode":"2","description":"Không tìm thấy hóa đơn"}""")
        }

        val error = expectThrowsFeature<PortalException> {
            repository.downloadInvoice(invoiceItem(), InvoiceProvider.VIETTEL)
        }
        assertTrue(error.message!!.contains("Không tìm thấy hóa đơn"))
    }

    @Test
    fun `downloadInvoice vnpt decodes raw base64 and reports ERR text`() = runTest {
        seedLoggedIn()
        api.vnptInvoiceHandler = { _, _ -> textSuccess(pdfBase64()) }
        val result = repository.downloadInvoice(invoiceItem(soHoaDon = "HD-VNPT"), InvoiceProvider.VNPT)
        assertTrue(result is InvoiceDownload.Pdf)
        result as InvoiceDownload.Pdf
        assertEquals("hoa-don-HD-VNPT.pdf", result.fileName)
        assertEquals("%PDF-1.4-test", String(result.bytes))

        api.vnptInvoiceHandler = { _, _ -> textSuccess("ERR:Không có hóa đơn VNPT") }
        val error = expectThrowsFeature<PortalException> {
            repository.downloadInvoice(invoiceItem(), InvoiceProvider.VNPT)
        }
        assertEquals("Không có hóa đơn VNPT", error.message)
    }

    @Test
    fun `downloadInvoice wintech opens link or reports error code`() = runTest {
        seedLoggedIn()
        api.wintechInvoiceHandler = { _, _ ->
            textSuccess("""{"ErrorCode":0,"errorMessage":"","data":{"link":"https://wintech.example/invoice.pdf"}}""")
        }
        val result = repository.downloadInvoice(invoiceItem(), InvoiceProvider.WINTECH)
        assertEquals(InvoiceDownload.OpenUrl("https://wintech.example/invoice.pdf"), result)

        api.wintechInvoiceHandler = { _, _ ->
            textSuccess("""{"ErrorCode":3,"errorMessage":"Lỗi nhà cung cấp Wintech"}""")
        }
        val error = expectThrowsFeature<PortalException> {
            repository.downloadInvoice(invoiceItem(), InvoiceProvider.WINTECH)
        }
        assertTrue(error.message!!.contains("Lỗi nhà cung cấp Wintech"))
    }

    @Test
    fun `downloadInvoice dreamsoft decodes Data Html and checks Status`() = runTest {
        seedLoggedIn()
        api.dreamsoftInvoiceHandler = { _, _ ->
            textSuccess("""{"Status":200,"Message":"","Data":{"Html":"${pdfBase64()}"}}""")
        }
        val result = repository.downloadInvoice(invoiceItem(), InvoiceProvider.DREAMSOFT)
        assertTrue(result is InvoiceDownload.Pdf)
        result as InvoiceDownload.Pdf
        assertEquals("%PDF-1.4-test", String(result.bytes))

        api.dreamsoftInvoiceHandler = { _, _ ->
            textSuccess("""{"Status":500,"Message":"Lỗi DreamSoft","Data":null}""")
        }
        val error = expectThrowsFeature<PortalException> {
            repository.downloadInvoice(invoiceItem(), InvoiceProvider.DREAMSOFT)
        }
        assertTrue(error.message!!.contains("Lỗi DreamSoft"))
    }

    @Test
    fun `downloadInvoice misa opens meinvoice lookup url without api call`() = runTest {
        seedLoggedIn()
        val result = repository.downloadInvoice(
            invoiceItem(code = "AB C/1", soHoaDon = "HD1"),
            InvoiceProvider.MISA
        )

        assertEquals(
            InvoiceDownload.OpenUrl("https://www.meinvoice.vn/tra-cuu/downloadhandler.ashx?type=pdf&code=AB+C%2F1"),
            result
        )
        assertTrue(api.invoiceDownloadRequests.isEmpty())
    }

    // ------------------------------------------------------------------
    // Repository: điểm
    // ------------------------------------------------------------------

    @Test
    fun `getGrades setting 0 loads grades without evaluation checks`() = runTest {
        seedLoggedIn()
        api.gradeSettingsHandler = { ok("""{"setting":{"loai_setting":0}}""") }
        api.gradesHandler = { _, _ -> jsonSuccess(gradesJson()) }

        val result = repository.getGrades()

        assertFalse(result.blocked)
        assertNull(result.note)
        assertEquals(2, result.terms.size)
        assertEquals(1, api.gradesRequests.single().first)
        assertTrue(api.evaluationDoneRequests.isEmpty())
        assertTrue(api.evaluationSemesterRequests.isEmpty())
        assertTrue(api.incompleteEvaluationRequests.isEmpty())
        val firstSubject = result.terms[0].subjects[0]
        assertEquals("8.5", firstSubject.diemTk)
        assertEquals("3.5", firstSubject.diemTkSo)
        assertEquals("B+", firstSubject.diemTkChu)
        assertEquals("8", firstSubject.diemThi)
        assertEquals("8", firstSubject.diemK1)
        assertEquals(1, firstSubject.ketQua)
        assertTrue(firstSubject.khongTinhDiemTbtl)
        assertEquals("20251", firstSubject.chuyenDiemVeHocKy)
        assertEquals("Chuyên cần", firstSubject.components.single().name)
        assertEquals("10%", firstSubject.components.single().weight)
        assertEquals("9", firstSubject.components.single().score)
        assertEquals("<p>Ghi chú xem điểm</p>", result.ghiChuXemDiem)
    }

    @Test
    fun `getGrades setting 1 restricted blocks without loading grades`() = runTest {
        seedLoggedIn()
        api.gradeSettingsHandler = { ok("""{"setting":{"loai_setting":1}}""") }
        api.evaluationDoneHandler = { jsonSuccess("""{"result":true,"code":200,"str_hoan_thanh_dgrl":"2026-01-01"}""") }

        val result = repository.getGrades()

        assertTrue(result.blocked)
        assertTrue(result.terms.isEmpty())
        assertTrue(result.note!!.contains("chưa hoàn thành đánh giá"))
        assertTrue(api.gradesRequests.isEmpty())
        val body = api.evaluationDoneRequests.single().asJsonObject
        assertEquals("sv01", body.get("ma_sinh_vien").asString)
    }

    @Test
    fun `getGrades setting 1 unrestricted loads normal grades`() = runTest {
        seedLoggedIn()
        api.gradeSettingsHandler = { ok("""{"setting":{"loai_setting":1}}""") }
        api.evaluationDoneHandler = { jsonSuccess("""{"result":true,"code":200,"str_hoan_thanh_dgrl":""}""") }
        api.gradesHandler = { _, _ -> jsonSuccess(gradesJson()) }

        val result = repository.getGrades()

        assertFalse(result.blocked)
        assertEquals(2, result.terms.size)
        assertEquals("8.5", result.terms[0].subjects[0].diemTk)
        assertNull(result.note)
        assertTrue(api.evaluationSemesterRequests.isEmpty())
        assertTrue(api.incompleteEvaluationRequests.isEmpty())
    }

    @Test
    fun `getGrades setting 2 masks only subjects of evaluating semester`() = runTest {
        seedLoggedIn()
        api.gradeSettingsHandler = { ok("""{"setting":{"loai_setting":2}}""") }
        api.evaluationDoneHandler = { jsonSuccess("""{"result":true,"code":200,"str_hoan_thanh_dgrl":"2026-01-01"}""") }
        api.evaluationSemesterHandler = { ok("""{"hoc_ky_dgrl":{"hoc_ky":"20252"}}""") }
        api.gradesHandler = { _, _ -> jsonSuccess(gradesJson()) }

        val result = repository.getGrades()

        assertFalse(result.blocked)
        assertTrue(result.note!!.isNotBlank())
        val maskedTerm = result.terms[0]
        assertEquals("20252", maskedTerm.hocKy)
        // Chỉ tiêu tổng kết kỳ KHÔNG bị che ở chế độ 2.
        assertEquals("8.1", maskedTerm.dtbHkHe10)
        assertEquals("18", maskedTerm.soTinChiDatHk)
        assertEquals("Giỏi", maskedTerm.xepLoaiTkbHk)

        val masked = maskedTerm.subjects[0]
        assertEquals("-", masked.diemTk)
        assertEquals("-", masked.diemTkSo)
        assertEquals("-", masked.diemTkChu)
        assertEquals("-", masked.diemThi)
        assertEquals("-", masked.diemK1)
        assertNull(masked.ketQua)
        assertTrue(masked.components.isEmpty())
        // Môn thứ hai trong cùng kỳ đang đánh giá cũng bị che.
        assertEquals("-", maskedTerm.subjects[1].diemTk)
        assertNull(maskedTerm.subjects[1].ketQua)

        val otherTerm = result.terms[1]
        assertEquals("20251", otherTerm.hocKy)
        assertEquals("9.0", otherTerm.subjects[0].diemTk)
        assertEquals(1, otherTerm.subjects[0].ketQua)
    }

    @Test
    fun `getGrades setting 2 masks all subjects when evaluating semester is unknown`() = runTest {
        seedLoggedIn()
        api.gradeSettingsHandler = { ok("""{"setting":{"loai_setting":2}}""") }
        api.evaluationDoneHandler = { jsonSuccess("""{"result":true,"code":200,"str_hoan_thanh_dgrl":"2026-01-01"}""") }
        api.evaluationSemesterHandler = { ok("""{}""") }
        api.gradesHandler = { _, _ -> jsonSuccess(gradesJson()) }

        val result = repository.getGrades()

        assertTrue(result.note!!.isNotBlank())
        result.terms.forEach { term ->
            term.subjects.forEach { subject ->
                assertEquals("-", subject.diemTk)
                assertNull(subject.ketQua)
                assertTrue(subject.components.isEmpty())
            }
        }
        // Điểm trung bình kỳ vẫn hiển thị ở chế độ 2.
        assertEquals("8.1", result.terms[0].dtbHkHe10)
        assertEquals("7.5", result.terms[1].dtbHkHe10)
    }

    @Test
    fun `getGrades setting 3 masks only incomplete evaluation subjects by semester and code`() = runTest {
        seedLoggedIn()
        api.gradeSettingsHandler = { ok("""{"setting":{"loai_setting":3}}""") }
        api.evaluationDoneHandler = { jsonSuccess("""{"result":true,"code":200,"str_hoan_thanh_dgrl":"2026-01-01"}""") }
        api.incompleteEvaluationHandler = {
            ok("""{"ds_mon_hoc_chua_dgrl":[{"hoc_ky":"20252","ma_mon_hoc":"ct101","nhom_to":"999"}]}""")
        }
        api.gradesHandler = { _, _ -> jsonSuccess(gradesJson()) }

        val result = repository.getGrades()

        assertTrue(result.note!!.isNotBlank())
        val term = result.terms[0]
        assertEquals("-", term.subjects[0].diemTk) // CT101 khớp (bỏ qua nhom_to)
        assertNull(term.subjects[0].ketQua)
        assertTrue(term.subjects[0].components.isEmpty())
        assertEquals("4", term.subjects[1].diemTk) // CT102 không nằm trong danh sách
        assertEquals(0, term.subjects[1].ketQua)
        // CT101 ở học kỳ khác không bị che.
        assertEquals("9.0", result.terms[1].subjects[0].diemTk)
        assertEquals(1, result.terms[1].subjects[0].ketQua)
    }

    @Test
    fun `getGrades setting 4 masks all subjects and all term summary fields`() = runTest {
        seedLoggedIn()
        api.gradeSettingsHandler = { ok("""{"setting":{"loai_setting":4}}""") }
        api.evaluationDoneHandler = { jsonSuccess("""{"result":true,"code":200,"str_hoan_thanh_dgrl":"2026-01-01"}""") }
        api.gradesHandler = { _, _ -> jsonSuccess(gradesJson()) }

        val result = repository.getGrades()

        result.terms.forEach { term ->
            assertEquals("-", term.dtbHkHe4)
            assertEquals("-", term.dtbHkHe10)
            assertEquals("-", term.soTinChiDatHk)
            assertEquals("-", term.diemRlHk)
            assertEquals("-", term.phanLoaiRlHk)
            assertEquals("-", term.phanLoaiRlHkEg)
            assertEquals("-", term.dtbTichLuyHe4)
            assertEquals("-", term.dtbTichLuyHe10)
            assertEquals("-", term.soTinChiDatTichLuy)
            assertEquals("-", term.diemRlHkTl)
            assertEquals("-", term.xepLoaiTkbHk)
            assertEquals("-", term.xepLoaiTkbHkEg)
            term.subjects.forEach { subject ->
                assertEquals("-", subject.diemTk)
                assertEquals("-", subject.diemTkSo)
                assertEquals("-", subject.diemTkChu)
                assertEquals("-", subject.diemThi)
                assertEquals("-", subject.diemK1)
                assertNull(subject.ketQua)
                assertTrue(subject.components.isEmpty())
            }
        }
    }

    // ------------------------------------------------------------------
    // Repository: đăng ký môn học
    // ------------------------------------------------------------------

    @Test
    fun `getRegistrationData and registered courses parse lists`() = runTest {
        seedLoggedIn()
        api.registrationGroupsHandler = {
            ok(
                """{"hoc_ky_dang_ky":"Học kỳ 2 2025-2026","trong_thoi_gian_dang_ky":true,
                    "ds_mon_hoc":[{"ma":"CT101","ten":"Lập trình"}],
                    "ds_nhom_to":[{"id_to_hoc":123,"ma_mon":"CT101","nhom_to":"1","so_tc":"3","is_dk":false,"enable":true}]}"""
            )
        }
        api.registeredCoursesHandler = {
            ok(
                """{"ds_mon_hoc":[{"ma":"CT101","ten":"Lập trình"}],
                    "ds_kqdkmh":[{"id_kqdk":1,"enable_xoa":true,
                    "to_hoc":{"id_to_hoc":123,"ma_mon":"CT101","nhom_to":"1"}}]}"""
            )
        }

        val data = repository.getRegistrationData()
        val courses = repository.getRegisteredCourses()

        assertEquals("Học kỳ 2 2025-2026", data.hocKyTitle)
        assertEquals("Lập trình", data.groups.single().tenMon)
        assertTrue(data.inPeriod)
        assertEquals(1, courses.size)
        assertEquals("CT101", courses.single().maMon)

        val groupsBody = api.registrationGroupRequests.single().asJsonObject
        assertEquals(99999, groupsBody.getAsJsonObject("additional").getAsJsonObject("paging").get("limit").asInt)
        val coursesBody = api.registeredCourseRequests.single().asJsonObject
        assertFalse(coursesBody.get("is_CVHT").asBoolean)
        assertFalse(coursesBody.get("is_Clear").asBoolean)
    }

    @Test
    fun `submitRegistration sends is_checked flag and parses confirm result`() = runTest {
        seedLoggedIn()
        api.submitRegistrationHandler = { body ->
            val checked = body.asJsonObject.getAsJsonObject("filter").get("is_checked").asBoolean
            if (checked) {
                jsonSuccess(
                    """{"result":true,"code":200,"message":"Bạn đã đăng ký môn khác. Tiếp tục?",
                        "data":{"is_choose":true,"is_thanh_cong":true,"id_to_hoc_xoa":"7"}}"""
                )
            } else {
                ok("""{"is_thanh_cong":true,"thong_bao_loi":"Đã huỷ đăng ký"}""")
            }
        }

        val registerResult = repository.submitRegistration(JsonPrimitive(123), register = true)
        val cancelResult = repository.submitRegistration(JsonPrimitive(123), register = false)

        assertTrue(registerResult.needsConfirm)
        assertTrue(registerResult.success)
        assertEquals("Bạn đã đăng ký môn khác. Tiếp tục?", registerResult.message)
        assertEquals(listOf("7"), registerResult.removedIds)

        assertFalse(cancelResult.needsConfirm)
        assertTrue(cancelResult.success)
        assertEquals("Đã huỷ đăng ký", cancelResult.message)

        val firstFilter = api.submitRegistrationRequests[0].asJsonObject.getAsJsonObject("filter")
        assertEquals(123, firstFilter.get("id_to_hoc").asInt)
        assertTrue(firstFilter.get("is_checked").asBoolean)
        assertEquals(1, firstFilter.get("sv_nganh").asInt)
        val secondFilter = api.submitRegistrationRequests[1].asJsonObject.getAsJsonObject("filter")
        assertFalse(secondFilter.get("is_checked").asBoolean)
    }

    @Test
    fun `submitRegistration business failure exposes server message`() = runTest {
        seedLoggedIn()
        api.submitRegistrationHandler = {
            jsonSuccess("""{"result":false,"code":500,"message":"Lớp đã đầy sĩ số"}""")
        }

        val error = expectThrowsFeature<PortalException> {
            repository.submitRegistration(JsonPrimitive(123), register = true)
        }
        assertEquals("Lớp đã đầy sĩ số", error.message)
    }

    // ------------------------------------------------------------------
    // Đăng ký cấp giấy chứng nhận
    // ------------------------------------------------------------------

    @Test
    fun `checkCertificateCondition accepts empty message and reports blocked code 500`() = runTest {
        seedLoggedIn()
        api.certificateConditionHandler = {
            jsonSuccess("""{"code":200,"message":""}""")
        }
        val allowed = repository.checkCertificateCondition()
        assertTrue(allowed.allowed)
        assertNull(allowed.message)

        api.certificateConditionHandler = {
            jsonSuccess(
                """{"code":200,"message":"Bạn chưa hoàn thành đánh giá rèn luyện",
                    "str_hoan_thanh_dgrl":"Chưa hoàn thành đánh giá rèn luyện"}"""
            )
        }
        val blocked = repository.checkCertificateCondition()
        assertFalse(blocked.allowed)
        assertEquals("Chưa hoàn thành đánh giá rèn luyện", blocked.message)

        api.certificateConditionHandler = {
            jsonSuccess("""{"code":500,"message":"Ngoài thời gian đăng ký"}""")
        }
        val blockedByCode = repository.checkCertificateCondition()
        assertFalse(blockedByCode.allowed)
        assertEquals("Ngoài thời gian đăng ký", blockedByCode.message)

        assertEquals(3, api.certificateConditionRequests.size)
        assertTrue(api.certificateConditionRequests.all { it.isJsonPrimitive && it.asString == "" })
    }

    @Test
    fun `getCertificateTypes sends filter and parses flags, fee and sorted extra questions`() = runTest {
        seedLoggedIn()
        api.certificateTypesHandler = {
            ok(
                """{"is_show_ghi_chu_GCN":true,"is_thu_phi_vang_lai":true,
                    "ds_GiayCN":[
                      {"id_GiayCN":"GCN-01","ma_GiayCN":"MA01","ten_GiayCN":"Bảng điểm",
                       "ten_nhom_GiayCN":"Học vụ","loai_gcn":2,"le_phi":20000,"id_bodem_gcn":"BD-9",
                       "is_batbuoc_fileminhchung":true,"is_bang_diem":true,"bang_diem_hoc_ky":true,
                       "loai_vang_lai":{"don_gia":25000,"thue_vat":8,"so_tien_thue":2000,"id_loai_thu":"LT01"},
                       "ghi_chu_GiayCN":"<p>Ghi chú</p>","noi_nhan_GiayCN":"Phòng Đào tạo",
                       "ghi_chu_loi_nhan_sv":"<p>Lưu ý</p>",
                       "ds_thong_tin_bo_sung":[
                         {"stt_gcnct":2,"noi_dung_cau_hoi":"Câu 2","is_bat_buoc_ld":true},
                         {"stt_gcnct":1,"noi_dung_cau_hoi":"Câu 1","is_bat_buoc":true,"extra_field":"x"}
                       ]},
                      {"id_GiayCN":"GCN-02","ma_GiayCN":"MA02","ten_GiayCN":"Xác nhận",
                       "loai_gcn":1,"le_phi":"10000","is_bang_diem":false}
                    ]}"""
            )
        }

        val result = repository.getCertificateTypes()

        assertTrue(result.isShowGhiChuGcn)
        assertTrue(result.isThuPhiVangLai)
        assertEquals(2, result.types.size)
        val first = result.types.first()
        assertEquals("GCN-01", first.idGiayCn)
        assertEquals("Bảng điểm", first.displayName)
        assertEquals("Học vụ", first.groupLabel)
        assertEquals(2, first.loaiGcn)
        assertEquals(25000.0, first.unitFee, 0.0)
        assertEquals(2000.0, first.taxAmount, 0.0)
        assertTrue(first.requiresBankInfo)
        assertTrue(first.isBatBuocFileMinhChung)
        assertTrue(first.isBangDiem)
        assertTrue(first.bangDiemHocKy)
        assertEquals("LT01", first.loaiVangLai?.idLoaiThu)
        assertEquals(listOf("Câu 1", "Câu 2"), first.dsThongTinBoSung.map { it.question })
        assertTrue(first.dsThongTinBoSung.all { it.required })
        assertFalse(result.types[1].requiresBankInfo)

        val request = api.certificateTypeRequests.single().asJsonObject
        assertEquals(-1, request.getAsJsonObject("filter").get("loai_gcn").asInt)
        val additional = request.getAsJsonObject("additional")
        assertEquals(100, additional.getAsJsonObject("paging").get("limit").asInt)
        assertEquals(1, additional.getAsJsonObject("paging").get("page").asInt)
        val ordering = additional.getAsJsonArray("ordering")[0].asJsonObject
        assertTrue(ordering.get("name").isJsonNull)
        assertTrue(ordering.get("order_type").isJsonNull)
    }

    @Test
    fun `getCertificateRegistrations sends filter and parses sorted list with status labels`() = runTest {
        seedLoggedIn()
        api.certificateRegistrationsHandler = {
            ok(
                """{"ten_nhhk_gcn":"Học kỳ 1 2026-2027","NHHK":{"hoc_ky":"20261"},
                    "show_don_vi_xu_ly":true,
                    "ds_XuLyCN":[
                      {"id_GiayCN":"GCN-01","id_GiayCN_SV":"100","ten_GiayCN":"Bảng điểm",
                       "ly_do_dk_gcn":"Xét tốt nghiệp","ngaydk":"2026-12-01T10:00:00",
                       "trangthai":3,"so_gcn":"GCN-2026-001",
                       "trang_thai_xu_ly":"<p>Đã cấp</p>","phanhoi":"<p>Nhận tại khoa</p>",
                       "ds_phan_hoi":[{"ten_don_vi":"Phòng Đào tạo","ghi_chu":"Đã cấp"}],
                       "ds_tien_do":[
                         {"ten_don_vi":"Phòng Đào tạo","user_xu_ly":"Nguyễn Văn A",
                          "ngay_xu_ly":"2026-12-02T08:00:00","trang_thai_xu_ly":"Tiếp nhận",
                          "ma_trang_thai_xu_ly":1,"is_mute":false},
                         {"ten_don_vi":"Ẩn","trang_thai_xu_ly":"Bỏ qua","is_mute":true}
                       ],
                       "ds_thong_tin_bo_sung":[
                         {"stt_gcnct":2,"noi_dung_cau_hoi":"Câu 2","noi_dung_tra_loi":"Đáp án 2"},
                         {"stt_gcnct":1,"noi_dung_cau_hoi":"Câu 1","noi_dung_tra_loi":"Đáp án 1"}
                       ],
                       "so_luong_bang_diem":2,"tu_hoc_ky":"20252","den_hoc_ky":"20261",
                       "le_phi":50000,"so_tien_de_nghi":50000,"so_tien_thanh_toan":40000,
                       "ngan_hang":"BIDV","chi_nhanh":"Thái Nguyên",
                       "so_tai_khoan":"123456","ten_chu_tai_khoan":"Nguyễn Văn A"},
                      {"id_GiayCN":"GCN-01","id_GiayCN_SV":"0","ten_GiayCN":"Bảng điểm",
                       "ngaydk":"2026-12-10T08:30:00","trangthai":0}
                    ]}"""
            )
        }

        val result = repository.getCertificateRegistrations()

        assertEquals("Học kỳ 1 2026-2027", result.tenNhhk)
        assertTrue(result.showDonViXuLy)
        assertEquals(2, result.items.size)
        val newest = result.items.first()
        assertEquals("0", newest.idGiayCnSv)
        assertEquals("Đang chờ xử lý", newest.statusLabel)
        assertFalse(newest.canDelete)
        val processed = result.items.last()
        assertEquals("100", processed.idGiayCnSv)
        assertEquals("Đã xử lý", processed.statusLabel)
        assertFalse(processed.canDelete)
        assertEquals("GCN-2026-001", processed.soGcn)
        assertEquals("<p>Đã cấp</p>", processed.trangThaiXuLy)
        assertEquals("<p>Nhận tại khoa</p>", processed.phanHoi)
        assertEquals("Phòng Đào tạo", processed.dsPhanHoi.single().tenDonVi)
        assertEquals(listOf("Tiếp nhận", "Bỏ qua"), processed.dsTienDo.map { it.trangThaiXuLy })
        assertEquals(listOf("Câu 1", "Câu 2"), processed.dsThongTinBoSung.map { it.question })
        assertEquals("Đáp án 1", processed.dsThongTinBoSung.first().answer)
        assertEquals(2, processed.soLuongBangDiem)
        assertEquals("BIDV", processed.nganHang)

        val request = api.certificateRegistrationRequests.single().asJsonObject
        val filter = request.getAsJsonObject("filter")
        assertEquals(-1, filter.get("loai_gcn").asInt)
        assertFalse(filter.get("is_tat_ca_hk").asBoolean)
        val additional = request.getAsJsonObject("additional")
        assertEquals(100, additional.getAsJsonObject("paging").get("limit").asInt)
        assertEquals(1, additional.getAsJsonObject("paging").get("page").asInt)
    }

    @Test
    fun `delete conditions allow only pending registration with positive id`() {
        val pending = CertificateRegistration(idGiayCnSv = "88", trangThai = 0)
        val pendingZero = CertificateRegistration(idGiayCnSv = "0", trangThai = 0)
        val handled = CertificateRegistration(idGiayCnSv = "89", trangThai = 3)

        assertTrue(pending.canDelete)
        assertFalse(pendingZero.canDelete)
        assertFalse(handled.canDelete)
        assertEquals("Không duyệt", CertificateRegistration(trangThai = 1).statusLabel)
        assertEquals("Đang xử lý", CertificateRegistration(trangThai = 2).statusLabel)
    }

    @Test
    fun `saveCertificateRegistration builds web payload and parses success list`() = runTest {
        seedLoggedIn()
        val type = FeatureJson.parseCertificateTypes(
            json(
                """{"data":{"ds_GiayCN":[{
                    "id_GiayCN":"GCN-01","ma_GiayCN":"MA01","ten_GiayCN":"Bảng điểm",
                    "loai_gcn":2,"le_phi":20000,"id_bodem_gcn":"BD-9",
                    "ds_thong_tin_bo_sung":[
                      {"stt_gcnct":1,"noi_dung_cau_hoi":"Ghi chú thêm","noi_dung_tra_loi":"",
                       "is_bat_buoc":true,"id_cau_hoi":77}
                    ]}]}}"""
            )
        ).types.single()
        api.saveCertificateHandler = {
            jsonSuccess(
                """{"code":200,"message":"Đã lưu đăng ký",
                    "data":{"ds_XuLyCN":[
                      {"id_GiayCN_SV":"55","ten_GiayCN":"Bảng điểm",
                       "ngaydk":"2026-12-15T10:00:00","trangthai":0}
                    ]}}"""
            )
        }
        val submission = CertificateSubmission(
            loaiGcn = type.loaiGcn,
            type = type,
            reason = "Xét tốt nghiệp",
            soLuongBangDiem = 3,
            tuHocKy = Semester("20252", "Học kỳ 2 2025-2026", JsonPrimitive(20252)),
            denHocKy = Semester("20261", "Học kỳ 1 2026-2027", JsonPrimitive(20261)),
            soTienDeNghi = 60000.0,
            nganHang = "BIDV",
            chiNhanh = "Thái Nguyên",
            soTaiKhoan = "123456",
            tenChuTaiKhoan = "Nguyễn Văn A",
            filenameMinhChung = "minhchung.pdf",
            fileMinhChungBase64 = "MINHCHUNG64",
            filenameThanhToan = "thanhtoan.pdf",
            fileThanhToanBase64 = "THANHTOAN64",
            filenameThongTin = "MauDon.docx",
            fileThongTinBase64 = "MAUDON64",
            extraInfo = type.dsThongTinBoSung.map { it.copy(answer = "Gửi bưu điện") }
        )

        val result = repository.saveCertificateRegistration(submission)

        assertTrue(result.success)
        assertEquals("Đã lưu đăng ký", result.message)
        assertEquals("55", result.items?.single()?.idGiayCnSv)

        val body = api.saveCertificateRequests.single().asJsonObject
        assertEquals(2, body.get("loai_gcn").asInt)
        assertEquals("GCN-01", body.get("id_GiayCN").asString)
        assertEquals("", body.get("id_GiayCN_SV").asString)
        assertEquals("BD-9", body.get("id_bodem_gcn").asString)
        assertEquals(0, body.get("danh_gia_dich_vu").asInt)
        assertEquals("", body.get("y_kien_nhan_xet").asString)
        assertEquals("", body.get("dc_nhan_buudien").asString)
        assertEquals(0, body.getAsJsonArray("ds_UpLoadAnhFileMinhChung").size())
        val extra = body.getAsJsonArray("ds_thong_tin_bo_sung")[0].asJsonObject
        assertEquals("Gửi bưu điện", extra.get("noi_dung_tra_loi").asString)
        assertEquals(77, extra.get("id_cau_hoi").asInt)
        assertEquals(3, body.get("so_luong_bang_diem").asInt)
        assertEquals("Xét tốt nghiệp", body.get("ly_do_dk_gcn").asString)
        assertEquals("minhchung.pdf", body.get("filename_minh_chung").asString)
        assertEquals("MINHCHUNG64", body.get("file_minh_chung").asString)
        assertEquals("MauDon.docx", body.get("filename_thong_tin").asString)
        assertEquals("MAUDON64", body.get("file_thong_tin").asString)
        assertEquals("MauDon.pdf", body.get("filename_thong_tin_pdf").asString)
        assertTrue(body.get("file_thong_tin_pdf").isJsonNull)
        assertEquals(20000.0, body.get("le_phi").asDouble, 0.0)
        assertEquals("thanhtoan.pdf", body.get("filename_thanh_toan").asString)
        assertEquals("THANHTOAN64", body.get("file_thanh_toan").asString)
        assertEquals(60000.0, body.get("so_tien_de_nghi").asDouble, 0.0)
        assertEquals("BIDV", body.get("ngan_hang").asString)
        assertEquals("Thái Nguyên", body.get("chi_nhanh").asString)
        assertEquals("123456", body.get("so_tai_khoan").asString)
        assertEquals("Nguyễn Văn A", body.get("ten_chu_tai_khoan").asString)
        assertEquals("20252", body.get("tu_hoc_ky").asString)
        assertEquals("20261", body.get("den_hoc_ky").asString)
    }

    @Test
    fun `saveCertificateRegistration reports code 500 and missing list without throwing`() = runTest {
        seedLoggedIn()
        val type = CertificateType(idGiayCn = "GCN-01", loaiGcn = 1)
        val submission = CertificateSubmission(type = type, reason = "Lý do")

        api.saveCertificateHandler = {
            jsonSuccess("""{"code":500,"message":"Hết hạn đăng ký"}""")
        }
        val errorResult = repository.saveCertificateRegistration(submission)
        assertFalse(errorResult.success)
        assertEquals("Hết hạn đăng ký", errorResult.error)

        api.saveCertificateHandler = {
            jsonSuccess("""{"code":200,"message":"ok","data":{}}""")
        }
        val missingList = repository.saveCertificateRegistration(submission)
        assertFalse(missingList.success)
        assertTrue(missingList.error?.isNotBlank() == true)

        val body = api.saveCertificateRequests.last().asJsonObject
        assertEquals("GCN-01", body.get("id_GiayCN").asString)
        assertEquals(0, body.getAsJsonArray("ds_thong_tin_bo_sung").size())
    }

    @Test
    fun `deleteCertificateRegistration sends id and empty body and parses result`() = runTest {
        seedLoggedIn()
        api.deleteCertificateHandler = { _, _ ->
            jsonSuccess("""{"code":200,"message":"Xoá thành công"}""")
        }
        val success = repository.deleteCertificateRegistration("232")
        assertTrue(success.success)
        assertEquals("Xoá thành công", success.message)
        val (id, body) = api.deleteCertificateRequests.single()
        assertEquals("232", id)
        assertTrue(body.isJsonPrimitive && body.asString == "")

        api.deleteCertificateHandler = { _, _ ->
            jsonSuccess("""{"code":500,"message":"Không thể xoá"}""")
        }
        val failure = repository.deleteCertificateRegistration("232")
        assertFalse(failure.success)
        assertEquals("Không thể xoá", failure.error)
    }

    @Test
    fun `getCertificateGuide sends ma_gcn and parses file info`() = runTest {
        seedLoggedIn()
        api.certificateGuideHandler = {
            jsonSuccess(
                """{"code":200,"isCoFile":true,
                    "URLFile":"https://portal.tnut.edu.vn/files/huongdan-dkgcn.pdf",
                    "FileBase64":"JVBERi0="}"""
            )
        }
        val guide = repository.getCertificateGuide("GCN-01")
        assertTrue(guide.hasFile)
        assertEquals("https://portal.tnut.edu.vn/files/huongdan-dkgcn.pdf", guide.url)
        assertEquals("JVBERi0=", guide.base64)
        assertEquals("huongdan-dkgcn.pdf", guide.filename)
        val request = api.certificateGuideRequests.single().asJsonObject
        assertEquals("GCN-01", request.get("ma_gcn").asString)

        api.certificateGuideHandler = {
            jsonSuccess("""{"code":200,"isCoFile":false}""")
        }
        val empty = repository.getCertificateGuide("GCN-02")
        assertFalse(empty.hasFile)
        assertNull(empty.url)
        assertNull(empty.base64)
    }

    @Test
    fun `getTimetableSemester parses flat semester list and keeps weekly compatibility`() = runTest {
        seedLoggedIn()
        api.timetableSemesterHandler = { body ->
            val filter = body.asJsonObject.getAsJsonObject("filter")
            assertEquals("20261", filter.get("hoc_ky").asString)
            assertEquals(1000, body.asJsonObject.getAsJsonObject("additional")
                .getAsJsonObject("paging").get("limit").asInt)
            ok(
                """[
                    {"id_tkb":"s3","ma_mon":"CT103","ten_mon":"Trí tuệ nhân tạo","thu_kieu_so":4,
                     "tiet_bat_dau":7,"so_tiet":3,"ngay_hoc":"2026-09-17","ma_phong":"P401"},
                    {"id_tkb":"s1","ma_mon":"CT101","ten_mon":"Lập trình hướng đối tượng","thu_kieu_so":2,
                     "tiet_bat_dau":1,"so_tiet":3,"ngay_hoc":"2026-09-08","ma_phong":"P202"}
                ]"""
            )
        }
        val semester = Semester("20261", "Học kỳ 1 2026-2027", JsonPrimitive(20261))
        val data = repository.getTimetableSemester(semester)

        assertEquals(2, data.semesterItems.size)
        assertEquals(listOf("CT101", "CT103"), data.allItems.map { it.maMon })
        assertEquals("Lập trình hướng đối tượng", data.allItems.first().subjectName)
        assertEquals(1, api.timetableSemesterApiRequests.size)

        // Endpoint thật có thể bọc danh sách phẳng trong object khác tên khóa.
        api.timetableSemesterHandler = {
            ok("""{"ds_tkb_hoc_ky":[{"ma_mon":"CT104","ten_mon":"Mạng máy tính",
                "thu_kieu_so":3,"tiet_bat_dau":1,"so_tiet":2,"ngay_hoc":"2026-09-09"}]}""")
        }
        val wrapped = repository.getTimetableSemester(semester)
        assertEquals(listOf("Mạng máy tính"), wrapped.allItems.map { it.subjectName })

        // TKB dạng tuần vẫn đọc được weeks và allItems như trước.
        val weekly = FeatureJson.parseTimetable(json(timetableJson), "Học kỳ 1")
        assertEquals(1, weekly.weeks.size)
        assertEquals(listOf("CT101"), weekly.allItems.map { it.maMon })
    }

    @Test
    fun `getAttendance parses statuses, items, hidden fields and sends nhhk`() = runTest {
        seedLoggedIn()
        api.attendanceStatusesHandler = {
            ok(
                """{"ds_trang_thai_diem_danh":[
                    {"ma_trang_thai":0,"ten_trang_thai":"Có mặt"},
                    {"ma_trang_thai":2,"ten_trang_thai":"Vắng có phép"}
                ]}"""
            )
        }
        api.attendanceHandler = { nhhk, body ->
            assertEquals("20261", nhhk)
            assertEquals("20261", body.asJsonObject.get("nhhk").asString)
            jsonSuccess(
                """{"result":true,"code":200,"is_show_ngay_diem_danh":true,
                    "ds_field_an":[{"ten_field":"thoi_gian_diem_danh","enable":false}],
                    "data":[
                      {"ngayHoc":"2026-09-08","maHocPhan":"CT101","tenHocPhan":"Lập trình hướng đối tượng",
                       "phong":"P202","tietBD":1,"soTiet":3,"trangThaiDiemDanh":2,"tenGiangVien":"GV A",
                       "NoiDungGD":"Học online","thoi_gian_diem_danh":"2026-09-08 07:05"},
                      {"ngayHoc":"2026-09-09","maHocPhan":"CT102","tenHocPhan":"Cơ sở dữ liệu",
                       "tietBD":4,"soTiet":2,"trangThaiDiemDanh":5}
                    ]}"""
            )
        }
        val semester = Semester("20261", "Học kỳ 1 2026-2027", JsonPrimitive(20261))
        val data = repository.getAttendance(semester)

        assertEquals(2, data.items.size)
        assertTrue(data.isShowNgayDiemDanh)
        assertTrue("thoi_gian_diem_danh" in data.hiddenFields)
        val first = data.items.first()
        assertEquals("Vắng có phép", first.statusLabel)
        assertEquals("Tiết 1-3", first.periodText)
        assertEquals("P202", first.phong)
        assertEquals("Học online", first.noiDungGd)
        assertEquals("Chưa điểm danh", data.items.last().statusLabel)
        assertEquals("Tiết 4-5", data.items.last().periodText)
        assertEquals(1, api.attendanceStatusRequests.size)
        assertEquals("", api.attendanceStatusRequests.single().asString)
        assertEquals("20261", api.attendanceRequests.single().first)

        // Nếu API trạng thái lỗi, điểm danh vẫn tải với tên mặc định.
        api.attendanceStatusesHandler = { error("statuses unavailable") }
        api.attendanceHandler = { _, _ ->
            ok(
                """{"ds_diem_danh":[{"ngayHoc":"2026-09-10","maHocPhan":"CT103",
                    "tenHocPhan":"Trí tuệ nhân tạo","tietBD":7,"soTiet":1,"trangThaiDiemDanh":1}]}"""
            )
        }
        val fallback = repository.getAttendance(semester)
        assertEquals("Vắng không phép", fallback.items.single().statusLabel)
        assertEquals("Tiết 7", fallback.items.single().periodText)
    }

    @Test
    fun `training evaluation parses groups and save keeps raw payload with updated values`() = runTest {
        seedLoggedIn()
        val evaluationJson = """{
            "ds_nhom_cau_hoi":[
              {"stt_group_nhom":"1","noi_dung":"Ý thức học tập","tong_diem_toi_da":20,
               "tong_diem_tu_danh_gia":18,"ds_cau_hoi":[
                 {"id_cau_hoi":"ch1","so_thu_tu":"1","noi_dung":"Đi học đầy đủ",
                  "diem_toi_da":10,"diem_tu_danh_gia":9,"diem_cvht":9,"diem_khoa":8,"diem_truong":8,
                  "ds_diem_cong":["1"],"ds_diem_tru":[]},
                 {"id_cau_hoi":"ch2","so_thu_tu":"2","noi_dung":"Tham gia hoạt động",
                  "diem_toi_da":10,"diem_tu_danh_gia":9}
               ]},
              {"stt_group_nhom":"2","tong_diem_toi_da":10,"ds_cau_hoi":[
                 {"id_cau_hoi":"ch3","so_thu_tu":"1","noi_dung":"Kỹ năng mềm",
                  "diem_toi_da":10,"diem_tu_danh_gia":8}
              ]}
            ],
            "diem_ren_luyen":85,
            "xep_loai_ren_luyen":"Tốt",
            "ghi_chu_sv":"Ghi chú cũ",
            "id_ket_qua_dgrl":"KQ-77",
            "is_up_load_file_minh_chung":true,
            "is_ReadOnly":false
        }"""
        api.trainingEvaluationHandler = { body ->
            val req = body.asJsonObject
            assertEquals("20252", req.get("nhhk").asString)
            assertEquals("sv01", req.get("ma_sinh_vien").asString)
            assertTrue(req.get("is_sinh_vien").asBoolean)
            assertFalse(req.get("is_cvht").asBoolean)
            assertFalse(req.get("is_can_bo_khoa").asBoolean)
            ok(evaluationJson)
        }
        val semester = Semester("20252", "Học kỳ 2 2025-2026", JsonPrimitive(20252))
        val evaluation = repository.getTrainingEvaluation(semester, "sv01")!!

        assertEquals(2, evaluation.groups.size)
        assertEquals("Ý thức học tập", evaluation.groups.first().title)
        assertEquals("Nhóm 2", evaluation.groups.last().title)
        assertEquals(85.0, evaluation.diemRenLuyen!!, 0.0)
        assertEquals("Tốt", evaluation.xepLoaiRenLuyen)
        assertEquals("Ghi chú cũ", evaluation.ghiChuSv)
        assertEquals("KQ-77", evaluation.idKetQuaDgrl)
        assertTrue(evaluation.isUploadFileMinhChung)
        assertTrue(evaluation.canEditTuDanhGia)
        assertEquals(9.0, evaluation.groups[0].questions[0].diemTuDanhGia!!, 0.0)
        assertEquals(listOf("1"), evaluation.groups[0].questions[0].dsDiemCong)

        val saveBody = FeatureJson.buildTrainingSaveBody(
            evaluation,
            mapOf("g0-q0" to "7.5", "g0-q1" to "10", "g1-q0" to ""),
            "Ghi chú mới"
        )
        assertEquals("Ghi chú mới", saveBody.get("ghi_chu_sv").asString)
        assertEquals(85.0, saveBody.get("diem_ren_luyen").asDouble, 0.0)
        assertEquals("KQ-77", saveBody.get("id_ket_qua_dgrl").asString)
        val groups = saveBody.getAsJsonArray("ds_nhom_cau_hoi")
        assertEquals(7.5, groups[0].asJsonObject.getAsJsonArray("ds_cau_hoi")[0]
            .asJsonObject.get("diem_tu_danh_gia").asDouble, 0.0)
        assertEquals(10.0, groups[0].asJsonObject.getAsJsonArray("ds_cau_hoi")[1]
            .asJsonObject.get("diem_tu_danh_gia").asDouble, 0.0)
        assertEquals(0.0, groups[1].asJsonObject.getAsJsonArray("ds_cau_hoi")[0]
            .asJsonObject.get("diem_tu_danh_gia").asDouble, 0.0)
        // Không làm mất các field gốc khác của phiếu.
        assertEquals("Đi học đầy đủ", groups[0].asJsonObject.getAsJsonArray("ds_cau_hoi")[0]
            .asJsonObject.get("noi_dung").asString)
        // Dữ liệu gốc không bị đột biến khi dựng body.
        assertEquals("Ghi chú cũ", evaluation.ghiChuSv)
        assertEquals(9.0, evaluation.groups[0].questions[0].diemTuDanhGia!!, 0.0)

        api.saveTrainingEvaluationHandler = { body ->
            val req = body.asJsonObject
            assertEquals("Ghi chú mới", req.get("ghi_chu_sv").asString)
            val updated = JsonParser.parseString(evaluationJson).asJsonObject
            updated.add("ghi_chu_sv", JsonPrimitive("Ghi chú mới"))
            jsonSuccess("""{"code":200,"message":"ok","data":$updated}""")
        }
        val response = repository.saveTrainingEvaluation(saveBody)
        assertEquals(200, response.asJsonObject.get("code").asInt)
        val updated = FeatureJson.parseTrainingEvaluation(response)!!
        assertEquals("Ghi chú mới", updated.ghiChuSv)
        assertEquals(1, api.saveTrainingEvaluationRequests.size)

        // Phiếu chỉ xem hoặc ẩn cột điểm tự đánh giá thì không cho sửa.
        api.trainingEvaluationHandler = {
            ok("""{"ds_nhom_cau_hoi":[],"is_ReadOnly":true}""")
        }
        assertFalse(repository.getTrainingEvaluation(semester, "sv01")!!.canEditTuDanhGia)
        api.trainingEvaluationHandler = {
            ok("""{"ds_nhom_cau_hoi":[],"is_ReadOnly":false,
                "ds_cot_diem_khong_hieu_chinh":[
                  {"ten_field":"diem_tu_danh_gia","visible":true,"enable":false}
                ]}""")
        }
        assertFalse(repository.getTrainingEvaluation(semester, "sv01")!!.canEditTuDanhGia)
    }

    @Test
    fun `getTrainingSemesters accepts flexible list keys and graduation parses both kinds`() = runTest {
        seedLoggedIn()
        api.trainingSemestersHandler = { body ->
            assertEquals("hoc_ky", body.asJsonObject.getAsJsonObject("additional")
                .getAsJsonArray("ordering")[0].asJsonObject.get("name").asString)
            ok("""{"ds_hoc_ky":[{"hoc_ky":"20252","ten_hoc_ky":"Học kỳ 2 2025-2026"}]}""")
        }
        val trainingSemesters = repository.getTrainingSemesters()
        assertEquals(listOf("20252"), trainingSemesters.map { it.hocKy })
        assertEquals("Học kỳ 2 2025-2026", trainingSemesters.single().tenHocKy)

        api.trainingSemestersHandler = {
            ok("""{"ds_hoc_ky_dgrl":[{"hoc_ky":20261,"ten_hk":"Học kỳ 1 2026-2027"}]}""")
        }
        assertEquals(listOf("20261"), repository.getTrainingSemesters().map { it.hocKy })

        api.graduationResultHandler = { body ->
            val req = body.asJsonObject
            if (req.get("is_tot_nghiep").asBoolean) {
                ok(
                    """{"thong_bao":"<p>Đủ điều kiện</p>","ds_mon_hoc_chua_dat":[
                         {"ma_mon":"CT101","ten_mon":"Lập trình","so_tin_chi":"3","diem_thi":"3.5",
                          "hoc_ky":"20252","group_data":"Nhóm A"}],
                        "ds_ho_so_sinh_vien_con_thieu":[{"ten_ho_so":"Bản sao bằng"},"Giấy khai sinh"],
                        "ds_ho_so_sinh_vien_da_nop":[{"ten_ho_so":"Thẻ sinh viên"}],
                        "ds_nhom_tu_chon":[{"ten_nhom":"Tự chọn 1"}],
                        "diem_dieu_kien":5.5,"tin_chi_dieu_kien":"120","diem_trung_binh":"7.85",
                        "ket_qua":true,"xep_loai":"Khá","nganh":"Công nghệ thông tin",
                        "khoa_hoc":"K23","ma_he":"CQ","ten_he":"Chính quy",
                        "ma_lop":"CNTT-K23","ten_lop":"CNTT K23","ngay_xet":"2026-12-20",
                        "tin_chi_tong_cong":"132"}"""
                )
            } else {
                ok("""{"thong_bao":"<p>Chưa xét</p>","ds_mon_hoc_chua_dat":[]}""")
            }
        }
        val semester = Semester("20261", "Học kỳ 1 2026-2027", JsonPrimitive(20261))
        val graduation = repository.getGraduationResult(true)
        assertTrue(graduation.hasSummary)
        assertEquals("<p>Đủ điều kiện</p>", graduation.thongBao)
        assertEquals(1, graduation.monChuaDat.size)
        val subject = graduation.monChuaDat.single()
        assertEquals("Lập trình", subject.subjectName)
        assertEquals("CT101", subject.maMon)
        assertEquals("3", subject.soTinChi)
        assertEquals("3.5", subject.diemThi)
        assertEquals("Nhóm A", subject.groupData)
        assertEquals(listOf("Bản sao bằng", "Giấy khai sinh"), graduation.hoSoConThieu)
        assertEquals(listOf("Thẻ sinh viên"), graduation.hoSoDaNop)
        assertEquals(listOf("Tự chọn 1"), graduation.nhomTuChon)
        assertEquals(5.5, graduation.diemDieuKien?.toDouble()!!, 0.0)
        assertEquals(120.0, graduation.tinChiDieuKien!!, 0.0)
        assertEquals(7.85, graduation.diemTrungBinh!!, 0.0)
        assertEquals("true", graduation.ketQua)
        assertEquals("Khá", graduation.xepLoai)
        assertEquals("Công nghệ thông tin", graduation.nganh)
        assertEquals("K23", graduation.khoaHoc)
        assertEquals("Chính quy", graduation.tenHe)
        assertEquals("CNTT K23", graduation.tenLop)
        assertEquals("2026-12-20", graduation.ngayXet)
        assertEquals(132.0, graduation.tinChiTongCong!!, 0.0)

        val pre = repository.getGraduationResult(false)
        assertFalse(pre.isGraduation)
        assertFalse(pre.hasSummary)
        assertEquals("<p>Chưa xét</p>", pre.thongBao)
        assertEquals(2, api.graduationResultRequests.size)
        assertFalse(api.graduationResultRequests.last().asJsonObject.get("is_tot_nghiep").asBoolean)

        // code 500 kèm message vẫn đọc được thông báo thay vì ném lỗi.
        api.graduationResultHandler = {
            jsonSuccess("""{"code":500,"message":"Chưa có đợt xét tốt nghiệp"}""")
        }
        val error = repository.getGraduationResult(true)
        assertEquals("Chưa có đợt xét tốt nghiệp", error.thongBao)
        assertFalse(error.hasSummary)
    }

    @Test
    fun `ktx registered list sends MaDTKTX query with empty body and maps portal fields`() = runTest {
        seedLoggedIn()
        api.getKtxRegisteredListHandler = { maSv, body ->
            assertEquals("K235480106039", maSv)
            assertTrue(body.isJsonPrimitive && body.asJsonPrimitive.isString && body.asString.isEmpty())
            ok(
                """{"ds_don_dang_ky":[{
                    "id_don_ktx":"15","ma_sv":"K235480106039","ho_ten_dt":"Trần Tùng Lâm",
                    "ngay_don_ktx":"2026-12-20T09:15:00","tu_ngay_lt":"2026-12-25T00:00:00",
                    "den_ngay_lt":"2027-06-30T00:00:00","ma_day_ktx":"A","ma_phong_ktx":"A-101",
                    "tang_phong_ktx":"1","trang_thai_don":"Đã duyệt","ghi_chu_huy_don":null,
                    "is_hieu_chinh":true}],
                    "ds_phieu_thu_ktx":[]}"""
            )
        }
        val list = repository.getKtxRegisteredList("K235480106039")
        val call = api.ktxRegisteredListRequests.single()
        assertEquals("K235480106039", call.first)
        assertTrue(call.second.isJsonPrimitive && call.second.asJsonPrimitive.isString)
        assertEquals("", call.second.asString)
        val single = list.single()
        assertEquals("15", single.maDon)
        assertEquals("K235480106039", single.maSv)
        assertEquals("Trần Tùng Lâm", single.hoTen)
        assertEquals("A", single.maDay)
        assertEquals("A-101", single.maPhong)
        assertEquals("1", single.tangPhong)
        assertEquals("2026-12-25T00:00:00", single.tuNgay)
        assertEquals("2027-06-30T00:00:00", single.denNgay)
        assertEquals("2026-12-20T09:15:00", single.ngayDangKy)
        assertEquals("Đã duyệt", single.trangThaiDon)
        assertNull(single.trangThai)
        assertTrue(single.isHieuChinh)
    }

    // ------------------------------------------------------------------
    // Chương trình đào tạo & môn học tiên quyết
    // ------------------------------------------------------------------

    @Test
    fun `curriculum options and detail parse terms subjects majors and keep raw request value`() = runTest {
        seedLoggedIn()
        api.curriculumOptionsHandler = { body ->
            assertTrue(body.isJsonPrimitive && body.asJsonPrimitive.asString.isEmpty())
            ok("""[{"gia_tri":12,"mieu_ta":"CTĐT 2023","is_mac_dinh":true},
                   {"ma_chuong_trinh":"13","ten_chuong_trinh":"CTĐT 2024"}]""")
        }
        val options = repository.getCurriculumOptions()
        assertEquals(2, options.size)
        assertEquals("12", options[0].value)
        assertEquals("CTĐT 2023", options[0].label)
        assertTrue(options[0].isDefault)
        assertEquals("CTĐT 2024", options[1].label)
        assertTrue(options[0].requestValue.asJsonPrimitive.isNumber)

        api.curriculumHandler = { body ->
            val request = body.asJsonObject
            val filter = request.getAsJsonObject("filter")
            assertEquals(12, filter.get("loai_chuong_trinh_dao_tao").asInt)
            assertEquals(500, request.getAsJsonObject("additional").getAsJsonObject("paging").get("limit").asInt)
            ok(
                """{"ten_chuong_trinh":"CTĐT 2023",
                    "ds_CTDT_hocky":[{
                      "ten_hoc_ky":"Học kỳ 1",
                      "ds_CTDT_mon_hoc":[
                        {"ma_mon":"CT101","ten_mon":"Lập trình","so_tin_chi":"3","mon_bat_buoc":"1","mon_da_hoc":"1"},
                        {"ma_mon_hoc":"CT102","ten_mon_hoc":"Mạng","so_tc":"2","mon_bat_buoc":"0"}
                      ]
                    }],
                    "ds_nganh_sinh_vien":[{"ma_nganh":"CNTT","ten_nganh":"Công nghệ thông tin"}]}"""
            )
        }
        val data = repository.getCurriculum(options[0])
        assertEquals("CTĐT 2023", data.title)
        assertEquals(1, data.terms.size)
        assertEquals("Học kỳ 1", data.terms[0].tenHocKy)
        assertEquals(2, data.totalSubjects)
        assertEquals(5.0, data.totalCredits, 0.0)
        assertEquals(1, data.majors.size)
        assertEquals("Công nghệ thông tin", data.majors[0].label)
        val first = data.terms[0].subjects[0]
        assertEquals("Lập trình", first.displayName)
        assertTrue(first.isRequired)
        assertTrue(first.isStudied)
        assertFalse(data.terms[0].subjects[1].isRequired)
    }

    @Test
    fun `prerequisite types and subjects parse and send selected type`() = runTest {
        seedLoggedIn()
        api.prerequisiteTypesHandler = {
            ok("""[{"gia_tri":1,"mieu_ta":"Tiên quyết","is_mac_dinh":true},
                   {"ma_loai":2,"ten_loai":"Song hành"}]""")
        }
        val types = repository.getPrerequisiteTypes()
        assertEquals(2, types.size)
        assertEquals("Tiên quyết", types[0].label)
        assertEquals("Song hành", types[1].label)
        assertTrue(types[0].isDefault)

        api.prerequisitesHandler = { body ->
            val request = body.asJsonObject
            assertEquals(1, request.get("loai_tien_quyet").asInt)
            assertEquals(40, request.getAsJsonObject("additional").getAsJsonObject("paging").get("limit").asInt)
            ok(
                """{"ds_mon_tien_quyet":[{
                      "ma_mon_dang_ky":"CT201","ten_mon_dang_ky":"Học máy",
                      "ma_mon_yeu_cau":"CT101","ten_mon_yeu_cau":"Lập trình",
                      "he_dao_tao":"Chính quy","nganh":"CNTT","khoi":"A"}],
                    "total_items":45}"""
            )
        }
        val data = repository.getPrerequisites(types[0])
        assertEquals(45, data.total)
        val subject = data.subjects.single()
        assertEquals("Học máy", subject.registeredSubject)
        assertEquals("Lập trình", subject.requiredSubject)
        assertEquals("Chính quy", subject.heDaoTao)
    }

    // ------------------------------------------------------------------
    // Đăng ký môn nguyện vọng
    // ------------------------------------------------------------------

    @Test
    fun `wish catalog registered save and delete map portal fields and requests`() = runTest {
        seedLoggedIn()
        api.wishCatalogHandler = { body ->
            val request = body.asJsonObject
            assertFalse(request.get("is_CVHT").asBoolean)
            assertEquals(500, request.getAsJsonObject("additional").getAsJsonObject("paging").get("limit").asInt)
            inlineOk(
                """{"result":true,"code":200,"is_show_thoi_gian":true,"is_bb_chon_nhomto":true,
                    "danh_sach_tiet_hoc":["Tiết 1-3",{"thu":"2","tiet_bd":1}],
                    "data":{
                      "ds_mon_hoc":[{"ma":"CT102","ten":"Mạng","ten_eg":"Network"},
                                    {"ma":"CT101","ten":"Lập trình","ten_eg":"Programming"}],
                      "ds_nhom_to":[{"id_to_hoc":123,"nhom_to":"1","ma_mon":"CT101","is_ctdt":true},
                                    {"id_to_hoc":"124","nhom_to":"2","ma_mon":"CT101","is_ctdt":false},
                                    {"id_to_hoc":125,"nhom_to":"1","ma_mon":"CT102"}]
                    }}"""
            )
        }
        api.wishRegisteredHandler = { body ->
            assertTrue(body.isJsonPrimitive && body.asJsonPrimitive.asString.isEmpty())
            ok(
                """{"is_trong_thoi_gian_dang_ky":true,"is_chi_dk_mh":false,"is_kiem_tra_ctdt":true,
                    "ds_mon_nguyen_vong_dk":[
                      {"id_mon_nguyen_vong":11,"ma_mon_hoc":"CT101","ten_mon_hoc":"Lập trình",
                       "ma_nhom":"1","to_th":"1","ly_do":"Trùng lịch","ngay_yeu_cau":"2026-12-20",
                       "trang_thai_xl":2,"ten_trang_thai_xl":"Đã duyệt","thu":2,"tiet_bd":1,"hoc_ky":"20261"},
                      {"id_mon_nguyen_vong":"12","ma_mon_hoc":"CT102","ten_mon_hoc":"Mạng",
                       "trang_thai_xl":3,"is_cho_phep_xoa":false}
                    ]}"""
            )
        }
        val catalog = repository.getWishCatalog()
        assertTrue(catalog.isShowTime)
        assertTrue(catalog.isBbChonNhomTo)
        assertEquals(2, catalog.timeSlots.size)
        assertEquals("CT101", catalog.subjects[0].maMon)
        assertEquals(2, catalog.groupsOf("CT101").size)
        assertFalse(catalog.groupsOf("CT101")[1].isCtdt)
        assertTrue(catalog.groupsOf("CT102").single().isCtdt)

        val registered = repository.getWishRegistered()
        assertTrue(registered.isTrongThoiGianDangKy)
        assertTrue(registered.isKiemTraCtdt)
        assertEquals(2, registered.items.size)
        val item0 = registered.items[0]
        assertEquals("11", item0.idMonNguyenVong)
        assertEquals("Lập trình", item0.subjectName)
        assertEquals("Đã duyệt", item0.statusLabel)
        assertEquals(2, item0.thu)
        assertTrue(item0.isChoPhepXoa)
        val item1 = registered.items[1]
        assertFalse(item1.isChoPhepXoa)
        assertEquals("Bị từ chối", item1.statusLabel)

        api.saveWishHandler = { body ->
            val request = body.asJsonObject
            assertEquals("CT101", request.get("ma_mon_hoc").asString)
            assertTrue(request.get("id_to_hoc").asJsonPrimitive.isNumber)
            assertEquals(123, request.get("id_to_hoc").asInt)
            assertEquals("Trùng lịch", request.get("ly_do").asString)
            val slot = request.getAsJsonArray("ds_thu_tiet").single().asJsonObject
            assertEquals(2, slot.get("thu").asInt)
            assertEquals(1, slot.get("tiet_bd").asInt)
            inlineOk("""{"code":200,"message":"ok"}""")
        }
        repository.saveWish("CT101", JsonPrimitive(123), "Trùng lịch", listOf(2 to 1))

        api.deleteWishHandler = { id, body ->
            assertEquals("11", id)
            assertTrue(body.isJsonPrimitive && body.asJsonPrimitive.asString.isEmpty())
            inlineOk("""{"code":200,"message":"ok"}""")
        }
        repository.deleteWish("11")
        assertEquals("11", api.deleteWishRequests.single().first)
    }

    // ------------------------------------------------------------------
    // Các khoản đóng nộp
    // ------------------------------------------------------------------

    @Test
    fun `payment receipts parse list and decode base64 pdf for detail and bank print`() = runTest {
        seedLoggedIn()
        api.paymentReceiptsHandler = { body ->
            val request = body.asJsonObject
            assertEquals(100, request.getAsJsonObject("additional").getAsJsonObject("paging").get("limit").asInt)
            ok(
                """{"ds_phieu_nop_tien":[
                      {"id_phieu_bao":"P1","hoc_ky":"20261","so_chung_tu":"CT1","ngay_thu_chi":"2026-12-10",
                       "tien_phieu_thu":5000000,"so_phieu_bao":"SP1","phai_thu":"6000000"},
                      {"id_phieu_bao":"P2","hoc_ky":"20261","so_phieu_bao":"SP2","phai_thu":100000}
                    ]}"""
            )
        }
        val items = repository.getPaymentReceipts()
        assertEquals(2, items.size)
        assertEquals("P1", items[0].idPhieuBao)
        assertEquals("Phiếu báo số SP1", items[0].title)
        assertEquals(5000000.0, items[0].tienPhieuThu!!, 0.0)
        assertEquals(6000000.0, items[0].phaiThu!!, 0.0)
        assertEquals("Phiếu báo số SP2", items[1].title)

        val pdfB64 = Base64.getEncoder().encodeToString("PDF-DATA".toByteArray())
        api.paymentReceiptDetailHandler = { body ->
            val request = body.asJsonObject
            assertEquals("P1", request.get("id_phieu_bao").asString)
            assertEquals("", request.get("sub").asString)
            ok("\"data:application/pdf;base64,$pdfB64\"")
        }
        assertEquals("PDF-DATA", String(repository.getPaymentReceiptDetailPdf("P1")))

        api.printPaymentReceiptHandler = { body ->
            val request = body.asJsonObject
            val filter = request.getAsJsonObject("filter")
            assertEquals("P1", filter.get("id_phieu_bao").asString)
            assertEquals(4, filter.get("sub").asInt)
            ok("\"$pdfB64\"")
        }
        assertEquals("PDF-DATA", String(repository.printPaymentReceiptPdf("P1", 4)))
        assertEquals(1, api.paymentReceiptDetailRequests.size)
        assertEquals(1, api.printPaymentReceiptRequests.size)
    }

    // ------------------------------------------------------------------
    // Gửi ý kiến
    // ------------------------------------------------------------------

    @Test
    fun `feedback categories list sorted by sent date and submit payload`() = runTest {
        seedLoggedIn()
        api.feedbackCategoriesHandler = { body ->
            assertTrue(body.asJsonObject.getAsJsonObject("filter").get("id").isJsonNull)
            ok("""{"ds_phan_loai":[{"id":1,"ten_phan_loai":"Học vụ"},{"id":"2","ten_phan_loai":"KTX"}]}""")
        }
        val categories = repository.getFeedbackCategories()
        assertEquals(2, categories.size)
        assertEquals("Học vụ", categories[0].name)
        assertEquals("2", categories[1].id)

        api.feedbackListHandler = { body ->
            val filter = body.asJsonObject.getAsJsonObject("filter")
            assertTrue(filter.get("is_noi_dung_tra_loi").asBoolean)
            ok(
                """{"ds_y_kien":[
                      {"id":1,"chu_de":"Cũ","noi_dung":"Nội dung cũ","ngay_gui":"2026-12-01T08:00:00","ten_nguoi_gui":"SV A"},
                      {"id":2,"chu_de":"Mới","noi_dung":"Nội dung mới","noi_dung_tra_loi":"Đã xử lý",
                       "ngay_gui":"2026-12-20T09:00:00","ngay_tra_loi":"2026-12-21T10:00:00",
                       "ten_nguoi_gui":"SV A","is_da_doc_user":true}
                    ]}"""
            )
        }
        val items = repository.getFeedbackList()
        assertEquals(2, items.size)
        assertEquals("Mới", items[0].title)
        assertEquals("Đã xử lý", items[0].noiDungTraLoi)
        assertTrue(items[0].isDaDocUser)
        assertEquals("Cũ", items[1].title)

        api.submitFeedbackHandler = { body ->
            val filter = body.asJsonObject.getAsJsonObject("filter")
            assertEquals("1", filter.get("id_phan_loai").asString)
            assertEquals("Đề xuất", filter.get("chu_de").asString)
            assertEquals("Nội dung góp ý", filter.get("noi_dung").asString)
            assertEquals("sv01", filter.get("ma_nguoi_gui").asString)
            assertEquals("Nguyễn Văn A", filter.get("ten_nguoi_gui").asString)
            assertEquals("2026-12-23T10:00:00", filter.get("ngay_gui").asString)
            assertTrue(filter.get("is_noi_dung_tra_loi").asBoolean)
            assertTrue(filter.get("is_danh_sach").asBoolean)
            val ordering = body.asJsonObject.getAsJsonObject("additional").getAsJsonArray("ordering")
            assertEquals("ngay_gui", ordering.single().asJsonObject.get("name").asString)
            ok("""{"ds_y_kien":[{"id":9,"chu_de":"Đề xuất","ngay_gui":"2026-12-23T10:00:00"}]}""")
        }
        val submitted = repository.submitFeedback(
            categoryId = "1",
            chuDe = "Đề xuất",
            noiDung = "Nội dung góp ý",
            maNguoiGui = "sv01",
            tenNguoiGui = "Nguyễn Văn A",
            ngayGui = "2026-12-23T10:00:00"
        )
        assertEquals("Đề xuất", submitted.single().title)
    }

    // ------------------------------------------------------------------
    // BHYT sinh viên
    // ------------------------------------------------------------------

    @Test
    fun `health insurance parses form catalog and builds save body`() = runTest {
        seedLoggedIn()
        api.healthInsuranceHandler = {
            ok(
                """{"ma_bhyt":"HS123","id_benh_vien":"0","ma_ho_gd":"HG1","so_ho_khau":"HK1","id_muc_bh":"2",
                    "ds_thong_tin_gd":[
                      {"id_thong_tin_gd":5,"so_cmnd":"001","ho_ten":"Nguyễn Văn A","ngay_sinh":"01/02/1980",
                       "phai":0,"moi_quan_he":"Chủ hộ","so_bhxh":"BH1"},
                      {"id_thong_tin_gd":"6","so_cmnd":"002","ho_ten":"Trần Thị B","ngay_sinh":"2000-03-04",
                       "phai":1,"moi_quan_he":"Con","so_bhxh":""}
                    ]}"""
            )
        }
        api.profileCategoriesHandler = {
            ok(
                """{"ds_benh_vien":[{"id_benh_vien":101,"ten_benh_vien":"Bệnh viện A"}],
                    "ds_muc_bh":[{"id_muc_bh":2,"ten_muc_bh":"Mức 2"}]}"""
            )
        }
        val page = repository.getHealthInsurance()
        assertEquals("HS123", page.form.maBhyt)
        assertEquals("", page.form.idBenhVien)
        assertEquals("2", page.form.idMucBh)
        assertEquals(2, page.form.members.size)
        val member = page.form.members[0]
        assertEquals("5", member.idThongTinGd)
        assertTrue(member.idRaw!!.asJsonPrimitive.isNumber)
        assertEquals(0, member.phai ?: -1)
        assertEquals("Bệnh viện A", page.hospitals.single().name)
        assertEquals("Mức 2", page.levels.single().name)

        api.saveHealthInsuranceHandler = { body ->
            val request = body.asJsonObject
            assertEquals("HS123", request.get("ma_bhyt").asString)
            assertEquals("101", request.get("id_benh_vien").asString)
            val members = request.getAsJsonArray("ds_thong_tin_gd")
            assertEquals(1, members.size())
            val saved = members.single().asJsonObject
            assertTrue(saved.get("id_thong_tin_gd").asJsonPrimitive.isNumber)
            assertEquals(5, saved.get("id_thong_tin_gd").asInt)
            assertEquals("001", saved.get("so_cmnd").asString)
            assertEquals("Nguyễn Văn A", saved.get("ho_ten").asString)
            assertEquals("01/02/1980", saved.get("ngay_sinh").asString)
            assertEquals(0, saved.get("phai").asInt)
            assertEquals("BH1", saved.get("so_bhxh").asString)
            inlineOk("""{"code":200,"message":"ok"}""")
        }
        val form = page.form.copy(
            idBenhVien = "101",
            members = listOf(
                member,
                member.copy(idThongTinGd = "", idRaw = null, soCmnd = "", hoTen = "Chỉ có tên")
            )
        )
        val saveResponse = repository.saveHealthInsurance(form)
        assertNull(FeatureJson.businessError(saveResponse, "lỗi"))
    }

    // ------------------------------------------------------------------
    // Lý lịch sinh viên
    // ------------------------------------------------------------------

    @Test
    fun `student profile parses rules and save body strips excluded fields and keeps raw types`() = runTest {
        seedLoggedIn()
        api.studentProfileHandler = { maSv, body ->
            assertEquals("K235480106039", maSv)
            assertTrue(body.isJsonPrimitive && body.asJsonPrimitive.asString.isEmpty())
            ok(
                """{"thong_tin_sinh_vien":{
                      "ma_sinh_vien":"K235480106039","dienthoai":"0912345678",
                      "ngay_cap":"2000-01-02T00:00:00","id_quoc_tich":0,
                      "id_thanh_pho_kcb":19,"id_quan_huyen_kcb":7,"id_phuong_xa_kcb":123,
                      "is_doan_vien":true,"so_anh_em":2,
                      "image":"data:image/png;base64,QUJD","imageCCCD":"data:image/jpeg;base64,REVG"},
                    "is_trong_thoi_gian_nhap_ly_lich":true,"is_nhap_hoc":false,
                    "ds_field_khong_hieu_chinh":[{"ten_field":"dienthoai","enable":false}],
                    "ds_field_bat_buoc":[{"ten_field":"email_1","enable":false}],
                    "ds_field_khong_hien_thi":[{"ten_field":"email_2","enable":false}],
                    "ds_field_ghi_chu":[{"ten_field":"dienthoai","GhiChu":"Số liên hệ"}],
                    "ds_field_khong_hieu_chinh_khi_da_luu":[{"ten_field":"so_cccd","enable":false}],
                    "so_tien_da_thanh_toan":1500000}"""
            )
        }
        val profile = repository.getStudentProfile("K235480106039")
        assertTrue(profile.isInPeriod)
        assertFalse(profile.isNhapHoc)
        assertTrue("dienthoai" in profile.readOnlyFields)
        assertTrue("email_1" in profile.requiredFields)
        assertTrue("email_2" in profile.hiddenFields)
        assertTrue("so_cccd" in profile.lockedWhenFilledFields)
        assertEquals("Số liên hệ", profile.notes["dienthoai"])
        assertEquals("2000-01-02T00:00:00", profile.fields["ngay_cap"])
        assertEquals("2", profile.fields["so_anh_em"])
        assertEquals(1500000.0, profile.soTienChuyenKhoan!!, 0.0)

        api.saveStudentProfileHandler = { body ->
            val request = body.asJsonObject
            assertTrue(request.get("is_save_all").asBoolean)
            assertEquals("K235480106039", request.get("ma_sinh_vien").asString)
            assertEquals("QUJD", request.get("image").asString)
            assertEquals("REVG", request.get("imageCCCD").asString)
            assertEquals(1500000.0, request.get("so_tien_chuyen_khoan").asDouble, 0.0)
            assertTrue(request.get("thong_tin_nhap_hoc").isJsonNull)
            assertEquals("05/03/2020", request.get("ngay_cap").asString)
            assertTrue(request.get("id_quoc_tich").isJsonNull)
            assertTrue(request.get("is_doan_vien").asJsonPrimitive.isBoolean)
            assertFalse(request.get("is_doan_vien").asBoolean)
            assertEquals(2, request.get("so_anh_em").asInt)
            assertFalse(request.has("id_thanh_pho_kcb"))
            assertFalse(request.has("id_quan_huyen_kcb"))
            assertEquals(123, request.get("id_phuong_xa_kcb").asInt)
            assertEquals("0999", request.get("dienthoai").asString)
            inlineOk("""{"code":200,"message":"ok"}""")
        }
        val values = profile.fields + mapOf(
            "ngay_cap" to "05/03/2020",
            "id_quoc_tich" to "0",
            "is_doan_vien" to "false",
            "dienthoai" to "0999"
        )
        val response = repository.saveStudentProfile(
            FeatureJson.buildProfileSaveBody(profile, values, "K235480106039")
        )
        assertNull(FeatureJson.businessError(response, "lỗi"))
    }

    // ------------------------------------------------------------------
    // Khảo sát đánh giá
    // ------------------------------------------------------------------

    @Test
    fun `survey forms merge targets questions use pagin key and save body starts with empty object`() = runTest {
        seedLoggedIn()
        api.surveyFormsHandler = { body ->
            val filter = body.asJsonObject.getAsJsonObject("filter")
            assertEquals(0, filter.get("hoc_ky").asInt)
            assertFalse(filter.get("is_english").asBoolean)
            ok(
                """{"ds_form_danh_gia":[
                      {"id_form_danh_gia":10,"ma_form_danh_gia":"F1","ten_form_danh_gia":"Phiếu giảng viên",
                       "ds_doi_tuong":[
                         {"id_ds_doi_tuong":101,"ma_doi_tuong":"GV1","ten_doi_tuong":"Nguyễn Văn A",
                          "ten_bo_sung":"Lập trình","ngay_bat_dau":"2026-12-01","ngay_ket_thuc":"2026-12-31",
                          "is_tra_loi":false,"is_tu_chon":false,"ghi_chu":"","hoc_ky":"20261"}]}],
                    "ds_form_chon_doi_tuong":[
                      {"id_form_danh_gia":10,"ma_form_danh_gia":"F1","ten_form_danh_gia":"Phiếu giảng viên",
                       "ds_doi_tuong":[
                         {"id_ds_doi_tuong":102,"ma_doi_tuong":"GV2","ten_doi_tuong":"Trần Thị B",
                          "is_tra_loi":true,"is_tu_chon":true}]}]}"""
            )
        }
        val forms = repository.getSurveyForms()
        assertEquals(1, forms.size)
        assertEquals("Phiếu giảng viên", forms.single().title)
        assertEquals(2, forms.single().targets.size)
        assertEquals("Nguyễn Văn A - Lập trình", forms.single().targets[0].displayName)
        assertTrue(forms.single().targets[1].isTraLoi)
        assertTrue(forms.single().targets[1].isTuChon)

        api.surveyQuestionsHandler = { body ->
            val request = body.asJsonObject
            val filter = request.getAsJsonObject("filter")
            assertTrue(filter.get("is_english").asBoolean)
            assertEquals("10", filter.get("id_form_danh_gia").asString)
            assertEquals("101", filter.get("id_ds_doi_tuong").asString)
            assertTrue(filter.get("id_ds_dap_vien").isJsonNull)
            val additional = request.getAsJsonObject("additional")
            assertEquals(99999, additional.getAsJsonObject("pagin").get("limit").asInt)
            assertFalse(additional.has("paging"))
            ok(
                """{"ds_nhom_cau_hoi":[
                      {"nhom":{"ten_nhom":"Nội dung","kieu_kiem_tra":2,"ghi_chu":"Chú thích"},
                       "thang_do":{"is_y_kien_khac":true,
                         "ds_thang_diem":[{"gia_tri_thang_diem":"5","mo_ta_thang_diem":"Rất tốt"},
                                          {"gia_tri_thang_diem":4,"mo_ta_thang_diem":"Tốt"}]},
                       "ds_cau_hoi":[
                         {"thu_tu_cau_hoi":"1","thu_tu_cau_hoi_form":"1","noi_dung_cau_hoi":"Giảng viên nhiệt tình",
                          "is_hien_thi":true,"is_bat_buoc_tra_loi":true,"kieu_tra_loi":1,
                          "ds_nhanh_chinh":[],"tra_loi":{"tra_loi_danh_gia":"5","tra_loi_khac":"Ghi chú"}}]},
                      {"nhom":{"ten_nhom":"Tự luận","kieu_kiem_tra":0},
                       "thang_do":{"ds_thang_diem":[]},
                       "ds_cau_hoi":[
                         {"thu_tu_cau_hoi":"2","noi_dung_cau_hoi":"Email liên hệ","is_hien_thi":false,
                          "is_bat_buoc_tra_loi":false,"kieu_tra_loi":8,"ds_nhanh_chinh":[]}]}],
                    "ky_danh_gia":{"is_tra_loi_het":true,"is_diem_danh_gia":true},
                    "thong_tin_dap_vien":{"id_ds_dap_vien":77,"ten_dap_vien":"GV A"},
                    "thong_tin_doi_tuong":{"ten_doi_tuong":"Lớp X"}}"""
            )
        }
        val detail = repository.getSurveyQuestions("10", "101", null)!!
        assertEquals(2, detail.groups.size)
        assertEquals(1, detail.questionCount)
        assertTrue(detail.isTraLoiHet)
        assertTrue(detail.isDiemDanhGia)
        assertEquals("77", detail.dapVienId)
        assertEquals("GV A", detail.dapVienName)
        val group0 = detail.groups[0]
        assertTrue(group0.allowOther)
        assertEquals(2, group0.choices.size)
        assertEquals("5", group0.choices[0].value)
        assertEquals("Rất tốt", group0.choices[0].label)
        val q0 = group0.questions.single()
        assertEquals("5", q0.answer)
        assertEquals("Ghi chú", q0.answerOther)
        assertEquals("5", q0.choices[0].value)
        assertEquals("4", q0.choices[1].value)
        val q1 = detail.groups[1].questions.single()
        assertFalse(q1.isHienThi)
        assertEquals(8, q1.kieuTraLoi)

        api.saveSurveyAnswersHandler = { body ->
            val request = body.asJsonObject
            val filter = request.getAsJsonObject("filter")
            assertTrue(filter.get("is_tieng_anh").asBoolean)
            assertEquals("10", filter.get("id_form_danh_gia").asString)
            assertEquals("101", filter.get("id_ds_doi_tuong").asString)
            assertEquals("77", filter.get("id_ds_dap_vien").asString)
            val answers = request.getAsJsonArray("ds_tra_loi")
            assertEquals(2, answers.size())
            val first = answers[0].asJsonObject
            assertTrue(first.entrySet().isEmpty())
            val second = answers[1].asJsonObject
            assertEquals(1, second.get("thu_tu_cau_hoi").asInt)
            assertEquals("5", second.get("tra_loi_danh_gia").asString)
            assertEquals("Ghi chú", second.get("tra_loi_khac").asString)
            inlineOk("""{"result":true,"code":200,"message":"ok"}""")
        }
        val response = repository.saveSurveyAnswers(
            "10", "101", "77", listOf(Triple("1", "5", "Ghi chú"))
        )
        assertNull(FeatureJson.businessError(response, "lỗi"))
    }

    // ------------------------------------------------------------------
    // Cache offline: TKB, lịch thi, lý lịch sinh viên
    // ------------------------------------------------------------------

    @Test
    fun `timetable cache keeps current week trims old week and expires on monday`() {
        val monday = LocalDate.of(2026, 9, 7)
        val oldWeek = TimetableWeek(
            tuanHocKy = "0",
            ngayBatDau = "2026-08-31",
            ngayKetThuc = "2026-09-06",
            items = listOf(TimetableItem(maMon = "OLD", ngayHoc = "2026-09-01"))
        )
        val currentWeek = TimetableWeek(
            tuanHocKy = "1",
            ngayBatDau = "2026-09-07",
            ngayKetThuc = "2026-09-13",
            items = listOf(TimetableItem(maMon = "CT101", ngayHoc = "2026-09-08"))
        )
        val data = TimetableData(title = "HK1", weeks = listOf(oldWeek, currentWeek))
        val semester = Semester("20261", "HK1")

        repository.cacheTimetable(listOf(semester), semester, data, today = monday)

        val cached = repository.readCachedTimetable(monday)!!
        assertEquals("2026-09-07", cached.weekKey)
        assertEquals("20261", cached.selected?.hocKy)
        assertEquals(1, cached.data!!.weeks.size)
        assertEquals("CT101", cached.data!!.weeks.single().items.single().maMon)
        assertFalse(repository.invalidateTimetableCacheIfNewWeek(monday))
        assertTrue(repository.invalidateTimetableCacheIfNewWeek(monday.plusDays(7)))
        assertNull(session.cachedTimetableJson)
        assertNull(session.cachedTimetableWeekKey)
        assertNull(repository.readCachedTimetable(monday))
    }

    @Test
    fun `readCachedTimetable clears cache from previous week`() {
        val oldMonday = LocalDate.of(2026, 8, 31)
        val newMonday = LocalDate.of(2026, 9, 7)
        val semester = Semester("20261", "HK1")
        val data = TimetableData(
            title = "HK1",
            weeks = listOf(
                TimetableWeek(
                    tuanHocKy = "1",
                    ngayBatDau = "2026-09-07",
                    ngayKetThuc = "2026-09-13",
                    items = listOf(TimetableItem(maMon = "CT101", ngayHoc = "2026-09-08"))
                )
            )
        )
        repository.cacheTimetable(listOf(semester), semester, data, today = oldMonday)
        assertEquals("2026-08-31", session.cachedTimetableWeekKey)

        assertNull(repository.readCachedTimetable(newMonday))
        assertNull(session.cachedTimetableJson)
        assertNull(session.cachedTimetableWeekKey)
    }

    @Test
    fun `refreshTimetableForNewWeek replaces previous week cache on monday`() = runTest {
        seedLoggedIn()
        val oldMonday = LocalDate.of(2026, 8, 31)
        val newMonday = LocalDate.of(2026, 9, 7)
        val semester = Semester("20261", "HK1")
        val oldData = TimetableData(
            title = "HK1",
            weeks = listOf(
                TimetableWeek(
                    tuanHocKy = "0",
                    ngayBatDau = "2026-08-31",
                    ngayKetThuc = "2026-09-06",
                    items = listOf(TimetableItem(maMon = "OLD", ngayHoc = "2026-09-01"))
                )
            )
        )
        repository.cacheTimetable(listOf(semester), semester, oldData, today = oldMonday)
        assertEquals("2026-08-31", session.cachedTimetableWeekKey)

        var semesterCalls = 0
        api.timetableSemestersHandler = {
            semesterCalls++
            ok("""{"ds_hoc_ky":[{"hoc_ky":"20261","ten_hoc_ky":"HK1"}]}""")
        }
        api.timetableWeeksHandler = { jsonSuccess(timetableJson) }

        assertTrue(repository.refreshTimetableForNewWeek(newMonday))
        assertEquals(1, semesterCalls)
        assertEquals("2026-09-07", session.cachedTimetableWeekKey)
        val cached = repository.readCachedTimetable(newMonday)!!
        assertEquals("20261", cached.selected?.hocKy)
        assertEquals("Lập trình", cached.data!!.weeks.single().items.single().subjectName)

        // Trong cùng tuần thì không gọi mạng thêm lần nữa.
        assertFalse(repository.refreshTimetableForNewWeek(newMonday))
        assertEquals(1, semesterCalls)
    }

    @Test
    fun `exam and profile caches round trip through session store`() {
        val semester = Semester("20261", "HK1")
        val schedule = FeatureJson.parseExams(json(examsJson), giuaKy = false)
        repository.cacheExams(listOf(semester), semester, midterm = false, data = schedule)

        val cachedExams = repository.readCachedExams()!!
        assertEquals("20261", cachedExams.selected?.hocKy)
        assertFalse(cachedExams.midterm)
        assertEquals("Lập trình", cachedExams.data!!.items.single().subjectName)
        assertEquals("Mạng", cachedExams.data!!.makeUpItems.single().subjectName)

        val profile = StudentProfile(
            maSinhVien = "SV001",
            fields = mapOf("dienthoai" to "0999", "email_1" to "a@example.com"),
            rawFields = mapOf("so_anh_em" to JsonPrimitive(2)),
            isInPeriod = true,
            requiredFields = setOf("email_1"),
            notes = mapOf("dienthoai" to "Số liên hệ")
        )
        repository.cacheProfile(profile)
        val cachedProfile = repository.readCachedProfile()!!
        assertEquals("SV001", cachedProfile.maSinhVien)
        assertEquals("0999", cachedProfile.fields["dienthoai"])
        assertEquals("2", cachedProfile.rawFields["so_anh_em"]?.asString)
        assertTrue(cachedProfile.isInPeriod)
        assertTrue("email_1" in cachedProfile.requiredFields)
        assertEquals("Số liên hệ", cachedProfile.notes["dienthoai"])
    }

    @Test
    fun `corrupted cache json returns null instead of throwing`() {
        session.cachedTimetableJson = "{not-json"
        session.cachedTimetableWeekKey = TimetableWeekPolicy.weekKey(LocalDate.of(2026, 9, 7))
        session.cachedExamJson = "[]"
        session.cachedProfileJson = "{broken"

        assertNull(repository.readCachedTimetable(LocalDate.of(2026, 9, 7)))
        assertNull(repository.readCachedExams())
        assertNull(repository.readCachedProfile())
    }

    @Test
    fun `fetchExamSchedulesForReminders caches midterm then final schedule`() = runTest {
        seedLoggedIn()
        api.examSemestersHandler = {
            ok("""{"ds_hoc_ky":[{"hoc_ky":20261,"ten_hoc_ky":"HK1"}]}""")
        }
        api.examScheduleHandler = { body ->
            val midterm = body.asJsonObject.getAsJsonObject("filter").get("is_giua_ky").asBoolean
            if (midterm) {
                ok("""{"data":{"ds_lich_thi":[{"ma_mon":"CT101","ten_mon":"Lập trình","ngay_thi":"10/01/2026"}]}}""")
            } else {
                jsonSuccess(examsJson)
            }
        }

        val schedules = repository.fetchExamSchedulesForReminders()

        assertEquals(2, schedules.size)
        assertEquals("20261", repository.readCachedExams()?.selected?.hocKy)
        assertFalse(repository.readCachedExams()!!.midterm)
        assertEquals("Lập trình", repository.readCachedExams()!!.data!!.items.single().subjectName)
    }

    // ------------------------------------------------------------------
    // Tiện ích dùng chung
    // ------------------------------------------------------------------

    @Test
    fun `businessError reads code and success flag and normalizeDdMmYyyy validates dates`() {
        assertNull(FeatureJson.businessError(json("""{"code":200,"message":"ok"}"""), "lỗi"))
        assertEquals("Thất bại", FeatureJson.businessError(json("""{"code":500,"message":"Thất bại"}"""), "lỗi"))
        assertEquals("lỗi", FeatureJson.businessError(json("""{"code":500}"""), "lỗi"))
        assertEquals("Sai dữ liệu", FeatureJson.businessError(json("""{"success":false,"message":"Sai dữ liệu"}"""), "lỗi"))
        assertEquals("01/02/2000", vn.edu.dhcnthainguyen.ui.normalizeDdMmYyyy("1/2/2000"))
        assertEquals("04/03/2000", vn.edu.dhcnthainguyen.ui.normalizeDdMmYyyy("2000-03-04"))
        assertNull(vn.edu.dhcnthainguyen.ui.normalizeDdMmYyyy("31/02/2000"))
        assertNull(vn.edu.dhcnthainguyen.ui.normalizeDdMmYyyy("không phải ngày"))
    }
}

private suspend inline fun <reified T : Throwable> expectThrowsFeature(block: suspend () -> Unit): T {
    try {
        block()
    } catch (e: Throwable) {
        if (e is T) return e
        throw e
    }
    throw AssertionError("Mong đợi ngoại lệ ${T::class.java.name} nhưng không có ngoại lệ nào được ném ra.")
}
