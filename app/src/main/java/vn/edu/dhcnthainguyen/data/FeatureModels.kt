/**
 * Model dữ liệu và bộ parse JSON chịu lỗi kiểu field (FeatureJson) cho TKB, lịch thi, học phí, hóa đơn, điểm, đăng ký môn học và giấy chứng nhận.
 */
package vn.edu.dhcnthainguyen.data

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.TemporalAdjusters
import java.util.Base64

// ---------------------------------------------------------------------------
// Tiện ích đọc JSON chịu được kiểu dữ liệu thay đổi của portal
// ---------------------------------------------------------------------------

internal fun JsonObject.obj(name: String): JsonObject? {
    val el = get(name) ?: return null
    return if (el.isJsonObject) el.asJsonObject else null
}

internal fun JsonObject.arr(name: String): List<JsonObject> {
    val el = get(name) ?: return emptyList()
    if (!el.isJsonArray) return emptyList()
    return el.asJsonArray.mapNotNull { if (it.isJsonObject) it.asJsonObject else null }
}

internal fun JsonObject.rawArr(name: String): List<JsonElement> {
    val el = get(name) ?: return emptyList()
    if (!el.isJsonArray) return emptyList()
    return el.asJsonArray.toList()
}

internal fun JsonObject.str(name: String): String? = get(name).primitiveText()?.trim()

internal fun JsonObject.firstStr(vararg names: String): String? {
    for (name in names) {
        val value = str(name)
        if (!value.isNullOrEmpty()) return value
    }
    return null
}

internal fun JsonObject.firstInt(vararg names: String): Int? {
    for (name in names) {
        val value = get(name).lenientInt()
        if (value != null) return value
    }
    return null
}

internal fun JsonElement?.lenientDouble(): Double? {
    if (this == null || isJsonNull || !isJsonPrimitive) return null
    val p = asJsonPrimitive
    return when {
        p.isNumber -> runCatching { p.asDouble }.getOrNull()
        p.isString -> p.asString.trim().replace(",", "").toDoubleOrNull()
        else -> null
    }
}

internal fun JsonObject.firstDouble(vararg names: String): Double? {
    for (name in names) {
        val value = get(name).lenientDouble()
        if (value != null) return value
    }
    return null
}

internal fun JsonObject.flag(name: String, default: Boolean = false): Boolean {
    val el = get(name) ?: return default
    if (el.isJsonNull || !el.isJsonPrimitive) return default
    val p = el.asJsonPrimitive
    return when {
        p.isBoolean -> p.asBoolean
        p.isNumber -> runCatching { p.asDouble != 0.0 }.getOrDefault(default)
        p.isString -> when (p.asString.trim().lowercase()) {
            "true", "1", "yes", "y", "co", "có" -> true
            "false", "0", "no", "n", "khong", "không", "" -> false
            else -> default
        }
        else -> default
    }
}

internal fun JsonObject.stringList(name: String): List<String> =
    rawArr(name).mapNotNull { el ->
        when {
            el.isJsonPrimitive -> el.primitiveText()?.trim()?.takeIf { it.isNotEmpty() && it != "-" }
            el.isJsonObject -> el.asJsonObject.firstStr("ten_diem_thanh_phan", "diem_thanh_phan", "ten", "value")
            else -> null
        }
    }

internal fun jsonObject(vararg pairs: Pair<String, Any?>): JsonObject {
    val obj = JsonObject()
    for ((key, value) in pairs) {
        when (value) {
            null -> obj.add(key, com.google.gson.JsonNull.INSTANCE)
            is String -> obj.addProperty(key, value)
            is Number -> obj.addProperty(key, value)
            is Boolean -> obj.addProperty(key, value)
            is JsonElement -> obj.add(key, value)
            else -> obj.addProperty(key, value.toString())
        }
    }
    return obj
}

internal fun emptyJsonObject(): JsonObject = JsonObject()

// ---------------------------------------------------------------------------
// Học kỳ (dùng chung cho TKB, lịch thi, học phí, hóa đơn)
// ---------------------------------------------------------------------------

data class Semester(
    val hocKy: String,
    val tenHocKy: String,
    val rawHocKy: JsonElement? = null
) {
    /** Giá trị gửi lên server, giữ đúng kiểu gốc (số hoặc chuỗi) như web đang gửi. */
    val requestValue: JsonElement
        get() {
            val raw = rawHocKy
            if (raw != null && raw.isJsonPrimitive && !raw.asJsonPrimitive.isBoolean) return raw
            val number = hocKy.toIntOrNull()
            return if (number != null) JsonPrimitive(number) else JsonPrimitive(hocKy)
        }
}

// ---------------------------------------------------------------------------
// Thời khóa biểu
// ---------------------------------------------------------------------------

data class TimetableItem(
    val idTkb: String? = null,
    val idToHoc: String? = null,
    val maMon: String? = null,
    val tenMon: String? = null,
    val tenMonEg: String? = null,
    val maNhom: String? = null,
    val nhomTo: String? = null,
    val soTinChi: String? = null,
    val thu: Int? = null,
    val tietBatDau: Int? = null,
    val soTiet: Int? = null,
    val maPhong: String? = null,
    val tenGiangVien: String? = null,
    val ngayHoc: String? = null,
    val gioBatDau: String? = null,
    val gioKetThuc: String? = null,
    val diaChiCoSo: String? = null,
    val ghiChu: String? = null,
    val loaiThoiGian: String? = null,
    val tuanHocKy: String? = null
) {
    val subjectName: String
        get() = tenMon?.takeIf { it.isNotBlank() } ?: maMon?.takeIf { it.isNotBlank() } ?: "Môn học"
}

data class TimetableWeek(
    val tuanHocKy: String? = null,
    val tenTuan: String? = null,
    val ngayBatDau: String? = null,
    val ngayKetThuc: String? = null,
    val items: List<TimetableItem> = emptyList()
) {
    val label: String
        get() {
            val week = tenTuan?.takeIf { it.isNotBlank() }
                ?: tuanHocKy?.takeIf { it.isNotBlank() }?.let { "Tuần $it" }
                ?: "Tuần"
            val range = listOfNotNull(
                ngayBatDau?.takeIf { it.isNotBlank() },
                ngayKetThuc?.takeIf { it.isNotBlank() }
            ).joinToString(" - ")
            return if (range.isEmpty()) week else "$week ($range)"
        }
}

data class TimetableData(
    val title: String? = null,
    val weeks: List<TimetableWeek> = emptyList(),
    val isShowTiet: Boolean = true,
    val hocKy: String? = null,
    /** Danh sách buổi học phẳng của cả học kỳ (chế độ xem học kỳ). */
    val semesterItems: List<TimetableItem> = emptyList()
) {
    /** Tất cả buổi học trong học kỳ, ưu tiên dữ liệu phẳng nếu có, sắp xếp theo ngày/thứ/tiết. */
    val allItems: List<TimetableItem>
        get() = (semesterItems.ifEmpty { weeks.flatMap { it.items } }).sortedWith(
            compareBy<TimetableItem>(
                { it.ngayHoc?.takeIf { d -> d.isNotBlank() }?.take(10) ?: "9999-99-99" },
                { it.thu ?: 99 },
                { it.tietBatDau ?: 99 },
                { it.gioBatDau.orEmpty() },
                { it.maMon.orEmpty() },
                { it.subjectName }
            )
        )
}

// ---------------------------------------------------------------------------
// Lịch thi
// ---------------------------------------------------------------------------

data class ExamItem(
    val maMon: String? = null,
    val tenMon: String? = null,
    val tenMonEg: String? = null,
    val nhomThi: String? = null,
    val toThi: String? = null,
    val ngayThi: String? = null,
    val gioBatDau: String? = null,
    val soPhut: String? = null,
    val maPhong: String? = null,
    val diaDiemThi: String? = null,
    val ghiChuDuThi: String? = null,
    val camThi: String? = null,
    val soBaoDanh: String? = null,
    val maCoSo: String? = null,
    val ghepPhong: String? = null,
    val tietBatDau: String? = null,
    val soTiet: String? = null,
    val hinhThucThi: String? = null,
    val ghiChuSv: String? = null,
    val dotThi: String? = null,
    val kyThi: String? = null,
    val soThuTu: String? = null,
    val siSo: String? = null,
    val soTinChi: String? = null
) {
    val subjectName: String
        get() = tenMon?.takeIf { it.isNotBlank() } ?: maMon?.takeIf { it.isNotBlank() } ?: "Môn thi"

    /** Chuỗi ngày + giờ dạng số để sắp xếp: yyyyMMddHHmm. */
    val sortKey: String
        get() {
            val date = ngayThi.orEmpty().trim()
            val parts = date.split("/")
            val ymd = if (parts.size == 3 && parts[2].length == 4) {
                parts[2] + parts[1].padStart(2, '0') + parts[0].padStart(2, '0')
            } else {
                date
            }
            val time = gioBatDau.orEmpty().trim().take(5).replace(":", "").padEnd(4, '0')
            return ymd + time
        }
}

data class ExamSchedule(
    val items: List<ExamItem> = emptyList(),
    val makeUpItems: List<ExamItem> = emptyList(),
    val makeUpTitle: String? = null,
    val note: String? = null,
    val noTuitionNote: String? = null,
    val giuaKy: Boolean = false
)

// ---------------------------------------------------------------------------
// Học phí
// ---------------------------------------------------------------------------

data class TuitionSummaryItem(
    val tenNhomCt: String? = null,
    val hocKy: String? = null,
    val tenHocKy: String? = null,
    val hocPhi: Double? = null,
    val mienGiam: Double? = null,
    val duocHoTro: Double? = null,
    val phaiThu: Double? = null,
    val tongHocBong: Double? = null,
    val daThu: Double? = null,
    val tongDaPhanBo: Double? = null,
    val conNo: Double? = null
) {
    val groupName: String
        get() = tenHocKy?.takeIf { it.isNotBlank() }
            ?: tenNhomCt?.takeIf { it.isNotBlank() }
            ?: hocKy?.takeIf { it.isNotBlank() }?.let { "Học kỳ $it" }
            ?: "Khác"

    /** Nhãn loại khoản thu (ví dụ "Thu Học Phí") khi khác tên học kỳ. */
    val groupLabel: String?
        get() = tenNhomCt?.takeIf { it.isNotBlank() && it != groupName }
}

data class TuitionSummary(
    val items: List<TuitionSummaryItem> = emptyList(),
    val isTinhTong: Boolean = false,
    val isShowHocBong: Boolean = false,
    val isHvsg: Boolean = false,
    val isShowDonGia: Boolean = false,
    val isShowPhanBo: Boolean = false,
    val noiDungGiaHan: String? = null,
    val ngayGiaHan: String? = null
) {
    val hocPhi: Double get() = items.sumOf { it.hocPhi ?: 0.0 }
    val mienGiam: Double get() = items.sumOf { it.mienGiam ?: 0.0 }
    val duocHoTro: Double get() = items.sumOf { it.duocHoTro ?: 0.0 }
    val phaiThu: Double get() = items.sumOf { it.phaiThu ?: 0.0 }
    val tongHocBong: Double get() = items.sumOf { it.tongHocBong ?: 0.0 }
    val daThu: Double get() = items.sumOf { it.daThu ?: 0.0 }
    val tongDaPhanBo: Double get() = items.sumOf { it.tongDaPhanBo ?: 0.0 }
    val conNo: Double get() = items.sumOf { it.conNo ?: 0.0 }
}

/** Một dòng tiền trong chi tiết học phí (phải thu / đã thu / miễn giảm / học bổng). */
data class TuitionLine(
    val title: String,
    val subtitle: String? = null,
    val amount: Double? = null,
    val extra: String? = null
)

data class TuitionDetail(
    val phaiThu: List<TuitionLine> = emptyList(),
    val daThu: List<TuitionLine> = emptyList(),
    val mienGiam: List<TuitionLine> = emptyList(),
    val hocBong: List<TuitionLine> = emptyList(),
    val noCu: Double? = null,
    val daMienGiam: Double? = null,
    val isHvsg: Boolean = false,
    val isShowDonGia: Boolean = false,
    val isShowPhiTaiLieu: Boolean = false,
    val isShowInXacNhan: Boolean = false
) {
    val tongPhaiThu: Double get() = phaiThu.sumOf { it.amount ?: 0.0 }
    val tongDaThu: Double get() = daThu.sumOf { it.amount ?: 0.0 }

    val isEmpty: Boolean
        get() = phaiThu.isEmpty() && daThu.isEmpty() && mienGiam.isEmpty() && hocBong.isEmpty()
}

/** Một phiếu báo học phí có thể thanh toán online; raw giữ nguyên object gốc để gửi lại server. */
data class TuitionBill(
    val raw: JsonObject,
    val soPhieuBao: String? = null,
    val noiDung: String? = null,
    val maLoaiThu: String? = null,
    val phaiThu: Double? = null,
    val chiTiet: String? = null,
    val isChoNhapSoTien: Boolean = false
) {
    val title: String
        get() = noiDung?.takeIf { it.isNotBlank() }
            ?: soPhieuBao?.takeIf { it.isNotBlank() }?.let { "Phiếu báo số $it" }
            ?: "Phiếu báo học phí"
}

data class BankOption(val id: String, val name: String)

data class TuitionBills(
    val bills: List<TuitionBill> = emptyList(),
    val ktxBills: List<TuitionBill> = emptyList(),
    val isInPaymentPeriod: Boolean = false,
    val isSingleBillOnly: Boolean = false,
    val isAllowCustomAmount: Boolean = false,
    val isEduBillEnabled: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null,
    val buttonTitle: String? = null,
    val eduBillUrl: String? = null
)

// ---------------------------------------------------------------------------
// Hóa đơn điện tử
// ---------------------------------------------------------------------------

enum class InvoiceProvider { VIETTEL, VNPT, MISA, WINTECH, DREAMSOFT, UNKNOWN }

data class InvoiceItem(
    val idPhieuThu: String? = null,
    val ghiChu: String? = null,
    val codeHoaDon: String? = null,
    val soHoaDon: String? = null,
    val ngayLapHoaDon: String? = null,
    val nguoiLapHoaDon: String? = null,
    val ngayThuChi: String? = null,
    val tienPhieuThu: Double? = null,
    val maSinhVien: String? = null,
    val tenDayDu: String? = null,
    val maLop: String? = null,
    val ngaySinh: String? = null,
    val hocKy: String? = null
)

data class InvoicePage(
    val items: List<InvoiceItem> = emptyList(),
    val totalItems: Int = 0,
    val provider: InvoiceProvider = InvoiceProvider.UNKNOWN
)

/** Kết quả tải hóa đơn: hoặc có sẵn nội dung PDF, hoặc cần mở link trên trình duyệt. */
sealed interface InvoiceDownload {
    data class Pdf(val fileName: String, val bytes: ByteArray) : InvoiceDownload
    data class OpenUrl(val url: String) : InvoiceDownload
}

internal fun decodeBase64Pdf(text: String): ByteArray? =
    runCatching { Base64.getMimeDecoder().decode(text.trim()) }.getOrNull()?.takeIf { it.isNotEmpty() }

// ---------------------------------------------------------------------------
// Điểm
// ---------------------------------------------------------------------------

data class GradeComponent(
    val name: String? = null,
    val weight: String? = null,
    val score: String? = null
)

data class GradeSubject(
    val maMon: String? = null,
    val nhomTo: String? = null,
    val tenMon: String? = null,
    val tenMonEg: String? = null,
    val soTinChi: String? = null,
    val diemTk: String? = null,
    val diemTkSo: String? = null,
    val diemTkChu: String? = null,
    val diemThi: String? = null,
    val diemK1: String? = null,
    val ketQua: Int? = null,
    val hienThiKetQua: String? = null,
    val khongTinhDiemTbtl: Boolean = false,
    val components: List<GradeComponent> = emptyList(),
    val chuyenDiemVeHocKy: String? = null,
    val loaiNganh: String? = null
) {
    val subjectName: String
        get() = tenMon?.takeIf { it.isNotBlank() } ?: maMon?.takeIf { it.isNotBlank() } ?: "Môn học"

    val passed: Boolean? = when (ketQua) {
        1 -> true
        0 -> false
        else -> null
    }
}

data class GradeTerm(
    val hocKy: String? = null,
    val tenHocKy: String? = null,
    val ghiChuHocKy: String? = null,
    val dtbHkHe4: String? = null,
    val dtbHkHe10: String? = null,
    val soTinChiDatHk: String? = null,
    val diemRlHk: String? = null,
    val phanLoaiRlHk: String? = null,
    val phanLoaiRlHkEg: String? = null,
    val dtbTichLuyHe4: String? = null,
    val dtbTichLuyHe10: String? = null,
    val soTinChiDatTichLuy: String? = null,
    val diemRlHkTl: String? = null,
    val xepLoaiTkbHk: String? = null,
    val xepLoaiTkbHkEg: String? = null,
    val subjects: List<GradeSubject> = emptyList()
) {
    val title: String
        get() = tenHocKy?.takeIf { it.isNotBlank() } ?: hocKy?.takeIf { it.isNotBlank() }?.let { "Học kỳ $it" } ?: "Học kỳ"
}

data class GradesResult(
    val terms: List<GradeTerm> = emptyList(),
    val note: String? = null,
    val blocked: Boolean = false,
    val ghiChuXemDiem: String? = null
)

// ---------------------------------------------------------------------------
// Đăng ký môn học
// ---------------------------------------------------------------------------

data class RegistrationGroup(
    val idToHoc: String? = null,
    val idToHocRaw: JsonElement? = null,
    val idMon: String? = null,
    val maMon: String? = null,
    val tenMon: String? = null,
    val tenMonEg: String? = null,
    val nhomTo: String? = null,
    val soTc: String? = null,
    val tenGiangVien: String? = null,
    val maPhong: String? = null,
    val lop: String? = null,
    val dsLop: List<String> = emptyList(),
    val dsKhoa: List<String> = emptyList(),
    val siSo: String? = null,
    val conLai: String? = null,
    val isRegistered: Boolean = false,
    val enabled: Boolean = true,
    val disabledReason: String? = null,
    val isRot: Boolean = false,
    val isCtdt: Boolean = false,
    val isChctdt: Boolean = false,
    val tkb: String? = null,
    val lichThi: String? = null,
    val note: String? = null,
    val hocPhi: Double? = null
) {
    val subjectName: String
        get() = tenMon?.takeIf { it.isNotBlank() } ?: maMon?.takeIf { it.isNotBlank() } ?: "Môn học"

    val requestId: JsonElement
        get() = idToHocRaw?.takeIf { it.isJsonPrimitive } ?: JsonPrimitive(idToHoc.orEmpty())
}

data class RegistrationData(
    val hocKyTitle: String? = null,
    val note: String? = null,
    val inPeriod: Boolean = false,
    val minCredits: Int? = null,
    val groups: List<RegistrationGroup> = emptyList(),
    val subjectNames: Map<String, String> = emptyMap()
)

data class RegisteredCourse(
    val idKqdk: String? = null,
    val idToHoc: String? = null,
    val idToHocRaw: JsonElement? = null,
    val idMon: String? = null,
    val maMon: String? = null,
    val tenMon: String? = null,
    val nhomTo: String? = null,
    val soTc: String? = null,
    val tenGiangVien: String? = null,
    val ngayDangKy: String? = null,
    val canCancel: Boolean = true,
    val cancelDisabledReason: String? = null,
    val note: String? = null
) {
    val subjectName: String
        get() = tenMon?.takeIf { it.isNotBlank() } ?: maMon?.takeIf { it.isNotBlank() } ?: "Môn học"

    val requestId: JsonElement
        get() = idToHocRaw?.takeIf { it.isJsonPrimitive } ?: JsonPrimitive(idToHoc.orEmpty())
}

data class RegistrationResult(
    val needsConfirm: Boolean = false,
    val success: Boolean = true,
    val message: String? = null,
    val error: String? = null,
    /** Cảnh báo / thông báo tiên quyết server trả kèm (thong_bao_tien_quyet). */
    val warning: String? = null,
    /** Các id_to_hoc bị server gỡ trong cùng giao dịch (id_to_hoc_xoa dạng "1,2,3"). */
    val removedIds: List<String> = emptyList()
)

// ---------------------------------------------------------------------------
// Đăng ký cấp giấy chứng nhận
// ---------------------------------------------------------------------------

// ---------------------------------------------------------------------------
// Chương trình đào tạo & môn học tiên quyết
// ---------------------------------------------------------------------------

data class CurriculumOption(
    val value: String,
    val label: String,
    val isDefault: Boolean = false,
    val rawValue: JsonElement? = null
) {
    val requestValue: JsonElement
        get() = rawValue ?: JsonPrimitive(value)
}

data class CurriculumSubject(
    val maMon: String? = null,
    val tenMon: String? = null,
    val tenMonEg: String? = null,
    val maChuyenNganh: String? = null,
    val monCotLoi: String? = null,
    val soTinChi: String? = null,
    val soTinChiHp: String? = null,
    val monBatBuoc: String? = null,
    val monDaHoc: String? = null,
    val raw: JsonObject? = null
) {
    val displayName: String
        get() = tenMon?.takeIf { it.isNotBlank() } ?: maMon?.takeIf { it.isNotBlank() } ?: "Môn học"

    val isRequired: Boolean
        get() = monBatBuoc?.isNotBlank() == true && monBatBuoc != "0"

    val isStudied: Boolean
        get() = monDaHoc?.isNotBlank() == true && monDaHoc != "0"
}

data class CurriculumTerm(
    val tenHocKy: String? = null,
    val subjects: List<CurriculumSubject> = emptyList()
) {
    val totalCredits: Double
        get() = subjects.sumOf { it.soTinChi?.toDoubleOrNull() ?: 0.0 }
}

data class CurriculumData(
    val title: String? = null,
    val terms: List<CurriculumTerm> = emptyList(),
    val majors: List<CurriculumOption> = emptyList()
) {
    val totalSubjects: Int get() = terms.sumOf { it.subjects.size }
    val totalCredits: Double get() = terms.sumOf { it.totalCredits }
}

data class PrerequisiteSubject(
    val maMonDangKy: String? = null,
    val tenMonDangKy: String? = null,
    val tenMonDangKyEg: String? = null,
    val maMonYeuCau: String? = null,
    val tenMonYeuCau: String? = null,
    val tenMonYeuCauEg: String? = null,
    val heDaoTao: String? = null,
    val nganh: String? = null,
    val khoi: String? = null
) {
    val registeredSubject: String
        get() = tenMonDangKy?.takeIf { it.isNotBlank() }
            ?: maMonDangKy?.takeIf { it.isNotBlank() }
            ?: "Môn đăng ký"

    val requiredSubject: String
        get() = tenMonYeuCau?.takeIf { it.isNotBlank() }
            ?: maMonYeuCau?.takeIf { it.isNotBlank() }
            ?: "Môn yêu cầu"
}

data class PrerequisiteData(
    val types: List<CurriculumOption> = emptyList(),
    val selectedType: CurriculumOption? = null,
    val subjects: List<PrerequisiteSubject> = emptyList(),
    val total: Int = 0
)

// ---------------------------------------------------------------------------
// Đăng ký môn nguyện vọng
// ---------------------------------------------------------------------------

data class WishSubject(
    val maMon: String? = null,
    val tenMon: String? = null,
    val tenMonEg: String? = null
) {
    val displayName: String
        get() = tenMon?.takeIf { it.isNotBlank() }
            ?: maMon?.takeIf { it.isNotBlank() }
            ?: "Môn học"

    val optionLabel: String
        get() = maMon?.takeIf { it.isNotBlank() }?.let { "$it - $displayName" } ?: displayName
}

data class WishGroup(
    val idToHoc: JsonElement? = null,
    val idToHocText: String = "",
    val nhomTo: String? = null,
    val maMon: String? = null,
    val isCtdt: Boolean = true
) {
    val key: String get() = "$idToHocText|${maMon.orEmpty()}|${nhomTo.orEmpty()}"

    val label: String
        get() = buildList {
            if (nhomTo?.isNotBlank() == true) add("Nhóm $nhomTo")
            if (idToHocText.isNotBlank()) add("Tổ $idToHocText")
            if (!isCtdt) add("Ngoài CTĐT")
        }.joinToString(" • ").ifBlank { "Nhóm tổ ${idToHocText.ifBlank { "?" }}" }
}

data class WishCatalog(
    val isShowTime: Boolean = false,
    val isBbChonNhomTo: Boolean = false,
    val timeSlots: List<String> = emptyList(),
    val subjects: List<WishSubject> = emptyList(),
    val groups: List<WishGroup> = emptyList()
) {
    fun groupsOf(maMon: String?): List<WishGroup> =
        if (maMon.isNullOrBlank()) emptyList() else groups.filter { it.maMon == maMon }
}

data class WishRegisteredItem(
    val idMonNguyenVong: String? = null,
    val maMon: String? = null,
    val tenMon: String? = null,
    val maNhom: String? = null,
    val toTh: String? = null,
    val lyDo: String? = null,
    val ngayYeuCau: String? = null,
    val trangThaiXl: Int? = null,
    val tenTrangThaiXl: String? = null,
    val thu: Int? = null,
    val tietBd: Int? = null,
    val hocKy: String? = null,
    val isChoPhepXoa: Boolean = true
) {
    val subjectName: String
        get() = tenMon?.takeIf { it.isNotBlank() } ?: maMon?.takeIf { it.isNotBlank() } ?: "Môn học"

    val statusLabel: String
        get() = tenTrangThaiXl?.takeIf { it.isNotBlank() } ?: when (trangThaiXl) {
            2 -> "Đã duyệt"
            3 -> "Bị từ chối"
            else -> "Đang xử lý"
        }
}

data class WishRegisteredData(
    val isTrongThoiGianDangKy: Boolean = false,
    val isChiDkMh: Boolean = false,
    val isKiemTraCtdt: Boolean = false,
    val items: List<WishRegisteredItem> = emptyList()
)

// ---------------------------------------------------------------------------
// Các khoản đóng nộp (phiếu nộp tiền)
// ---------------------------------------------------------------------------

data class PaymentReceipt(
    val idPhieuBao: String? = null,
    val hocKy: String? = null,
    val soChungTu: String? = null,
    val ngayThuChi: String? = null,
    val tienPhieuThu: Double? = null,
    val soPhieuBao: String? = null,
    val phaiThu: Double? = null
) {
    val title: String
        get() = soPhieuBao?.takeIf { it.isNotBlank() }?.let { "Phiếu báo số $it" }
            ?: soChungTu?.takeIf { it.isNotBlank() }?.let { "Chứng từ $it" }
            ?: "Phiếu nộp tiền"
}

// ---------------------------------------------------------------------------
// Gửi ý kiến
// ---------------------------------------------------------------------------

data class FeedbackCategory(
    val id: String,
    val name: String
)

data class FeedbackItem(
    val id: String? = null,
    val chuDe: String? = null,
    val noiDung: String? = null,
    val noiDungTraLoi: String? = null,
    val ngayGui: String? = null,
    val ngayTraLoi: String? = null,
    val tenNguoiGui: String? = null,
    val isDaDocUser: Boolean = false
) {
    val title: String get() = chuDe?.takeIf { it.isNotBlank() } ?: "Ý kiến"
}

// ---------------------------------------------------------------------------
// Bảo hiểm y tế sinh viên
// ---------------------------------------------------------------------------

data class InsuranceOption(
    val id: String,
    val name: String
)

data class InsuranceMember(
    val idThongTinGd: String? = null,
    val idRaw: JsonElement? = null,
    val soCmnd: String = "",
    val hoTen: String = "",
    val ngaySinh: String = "",
    val phai: Int? = null,
    val moiQuanHe: String = "",
    val soBhxh: String = ""
)

data class HealthInsuranceForm(
    val maBhyt: String = "",
    val idBenhVien: String = "",
    val maHoGd: String = "",
    val soHoKhau: String = "",
    val idMucBh: String = "",
    val members: List<InsuranceMember> = emptyList()
)

data class HealthInsuranceData(
    val hospitals: List<InsuranceOption> = emptyList(),
    val levels: List<InsuranceOption> = emptyList()
)

data class HealthInsurancePage(
    val form: HealthInsuranceForm = HealthInsuranceForm(),
    val hospitals: List<InsuranceOption> = emptyList(),
    val levels: List<InsuranceOption> = emptyList()
)

// ---------------------------------------------------------------------------
// Cập nhật lý lịch sinh viên
// ---------------------------------------------------------------------------

data class ProfileFieldSpec(
    val key: String,
    val label: String,
    val section: String,
    val multiline: Boolean = false
)

val PROFILE_SECTIONS: List<String> = listOf(
    "Thông tin cá nhân",
    "Liên lạc",
    "Gia đình",
    "Tuyển sinh"
)

val PROFILE_FIELDS: List<ProfileFieldSpec> = listOf(
    // Thông tin cá nhân
    ProfileFieldSpec("dienthoai", "Điện thoại", "Thông tin cá nhân"),
    ProfileFieldSpec("email_1", "Email 1", "Thông tin cá nhân"),
    ProfileFieldSpec("email_2", "Email 2", "Thông tin cá nhân"),
    ProfileFieldSpec("so_cmnd", "Số CMND", "Thông tin cá nhân"),
    ProfileFieldSpec("ngay_cap", "Ngày cấp CMND", "Thông tin cá nhân"),
    ProfileFieldSpec("noi_cap", "Nơi cấp CMND", "Thông tin cá nhân"),
    ProfileFieldSpec("so_cccd", "Số CCCD", "Thông tin cá nhân"),
    ProfileFieldSpec("ngay_cap_cccd", "Ngày cấp CCCD", "Thông tin cá nhân"),
    ProfileFieldSpec("noi_cap_cccd", "Nơi cấp CCCD", "Thông tin cá nhân"),
    ProfileFieldSpec("so_ho_chieu", "Số hộ chiếu", "Thông tin cá nhân"),
    ProfileFieldSpec("ngay_cap_hc", "Ngày cấp hộ chiếu", "Thông tin cá nhân"),
    ProfileFieldSpec("ngay_het_han_hc", "Ngày hết hạn hộ chiếu", "Thông tin cá nhân"),
    ProfileFieldSpec("noi_sinh", "Nơi sinh", "Thông tin cá nhân"),
    ProfileFieldSpec("que_quan", "Quê quán", "Thông tin cá nhân"),
    ProfileFieldSpec("id_quoc_tich", "Quốc tịch (mã)", "Thông tin cá nhân"),
    ProfileFieldSpec("id_dan_toc", "Dân tộc (mã)", "Thông tin cá nhân"),
    ProfileFieldSpec("id_ton_giao", "Tôn giáo (mã)", "Thông tin cá nhân"),
    ProfileFieldSpec("loai_khuyet_tat", "Loại khuyết tật", "Thông tin cá nhân"),
    ProfileFieldSpec("is_doan_vien", "Đoàn viên", "Thông tin cá nhân"),
    ProfileFieldSpec("ngay_vao_doan", "Ngày vào Đoàn", "Thông tin cá nhân"),
    ProfileFieldSpec("is_dang_vien", "Đảng viên", "Thông tin cá nhân"),
    ProfileFieldSpec("ngay_vao_dang", "Ngày vào Đảng", "Thông tin cá nhân"),
    ProfileFieldSpec("is_khac", "Thông tin khác", "Thông tin cá nhân"),
    ProfileFieldSpec("is_dt_dv_da_hoc", "Đã học đối tượng/dự vụ", "Thông tin cá nhân"),
    ProfileFieldSpec("id_ngan_hang", "Ngân hàng (mã)", "Thông tin cá nhân"),
    ProfileFieldSpec("so_tk", "Số tài khoản", "Thông tin cá nhân"),
    ProfileFieldSpec("chi_nhanh_nh", "Chi nhánh ngân hàng", "Thông tin cá nhân"),
    ProfileFieldSpec("so_bhyt", "Số BHYT", "Thông tin cá nhân"),
    ProfileFieldSpec("noi_dk_kcb", "Nơi đăng ký KCB", "Thông tin cá nhân"),
    ProfileFieldSpec("id_thanh_pho_kcb", "Tỉnh/thành KCB (mã)", "Thông tin cá nhân"),
    ProfileFieldSpec("id_quan_huyen_kcb", "Quận/huyện KCB (mã)", "Thông tin cá nhân"),
    ProfileFieldSpec("id_phuong_xa_kcb", "Phường/xã KCB (mã)", "Thông tin cá nhân"),
    ProfileFieldSpec("doi_tuong_dcs", "Đối tượng chính sách", "Thông tin cá nhân"),
    // Liên lạc
    ProfileFieldSpec("nguoi_lien_lac", "Người liên lạc", "Liên lạc"),
    ProfileFieldSpec("email_nguoi_ll", "Email người liên lạc", "Liên lạc"),
    ProfileFieldSpec("dia_chi_lien_lac", "Địa chỉ liên lạc", "Liên lạc", multiline = true),
    ProfileFieldSpec("id_thanh_pho_ll", "Tỉnh/thành liên lạc (mã)", "Liên lạc"),
    ProfileFieldSpec("id_quan_huyen_ll", "Quận/huyện liên lạc (mã)", "Liên lạc"),
    ProfileFieldSpec("id_phuong_xa_ll", "Phường/xã liên lạc (mã)", "Liên lạc"),
    ProfileFieldSpec("mobile_ll", "Điện thoại người liên lạc", "Liên lạc"),
    ProfileFieldSpec("loai_cu_tru", "Loại cư trú", "Liên lạc"),
    ProfileFieldSpec("ten_chu_ho", "Tên chủ hộ", "Liên lạc"),
    ProfileFieldSpec("dien_thoai_chu_ho", "Điện thoại chủ hộ", "Liên lạc"),
    ProfileFieldSpec("dia_chi_tam_tru", "Địa chỉ tạm trú", "Liên lạc", multiline = true),
    ProfileFieldSpec("id_thanh_pho_tt", "Tỉnh/thành tạm trú (mã)", "Liên lạc"),
    ProfileFieldSpec("id_quan_huyen_tt", "Quận/huyện tạm trú (mã)", "Liên lạc"),
    ProfileFieldSpec("id_phuong_xa_tt", "Phường/xã tạm trú (mã)", "Liên lạc"),
    ProfileFieldSpec("phong_ktx", "Phòng KTX", "Liên lạc"),
    ProfileFieldSpec("ngay_ngoai_tru", "Ngày ngoại trú", "Liên lạc"),
    // Gia đình
    ProfileFieldSpec("ho_khau_thuong_tru_gd", "Hộ khẩu thường trú gia đình", "Gia đình", multiline = true),
    ProfileFieldSpec("dien_thoai_gd", "Điện thoại gia đình", "Gia đình"),
    ProfileFieldSpec("id_thanh_pho_gd", "Tỉnh/thành gia đình (mã)", "Gia đình"),
    ProfileFieldSpec("id_quan_huyen_gd", "Quận/huyện gia đình (mã)", "Gia đình"),
    ProfileFieldSpec("id_phuong_xa_gd", "Phường/xã gia đình (mã)", "Gia đình"),
    ProfileFieldSpec("ten_giam_ho_gd", "Tên giám hộ", "Gia đình"),
    ProfileFieldSpec("nam_sinh_giam_ho_gd", "Năm sinh giám hộ", "Gia đình"),
    ProfileFieldSpec("nghe_giam_ho_gd", "Nghề nghiệp giám hộ", "Gia đình"),
    ProfileFieldSpec("quan_he_voi_sinh_vien", "Quan hệ với sinh viên", "Gia đình"),
    ProfileFieldSpec("sdt_lien_he", "Số điện thoại liên hệ", "Gia đình"),
    ProfileFieldSpec("email_lien_he", "Email liên hệ", "Gia đình"),
    ProfileFieldSpec("ten_cha", "Họ tên cha", "Gia đình"),
    ProfileFieldSpec("nam_sinh_cha", "Năm sinh cha", "Gia đình"),
    ProfileFieldSpec("is_mat_cha", "Cha đã mất", "Gia đình"),
    ProfileFieldSpec("dien_thoai_cha", "Điện thoại cha", "Gia đình"),
    ProfileFieldSpec("nghe_cha", "Nghề nghiệp cha", "Gia đình"),
    ProfileFieldSpec("ten_me", "Họ tên mẹ", "Gia đình"),
    ProfileFieldSpec("nam_sinh_me", "Năm sinh mẹ", "Gia đình"),
    ProfileFieldSpec("is_mat_me", "Mẹ đã mất", "Gia đình"),
    ProfileFieldSpec("dien_thoai_me", "Điện thoại mẹ", "Gia đình"),
    ProfileFieldSpec("nghe_me", "Nghề nghiệp mẹ", "Gia đình"),
    ProfileFieldSpec("so_anh_em", "Số anh chị em", "Gia đình"),
    ProfileFieldSpec("da_co_nghe", "Đã có nghề", "Gia đình"),
    ProfileFieldSpec("dang_hoc", "Đang học", "Gia đình"),
    ProfileFieldSpec("thanh_phan_gd", "Thành phần gia đình", "Gia đình"),
    ProfileFieldSpec("mo_ta_thanh_phan_gd", "Mô tả thành phần gia đình", "Gia đình", multiline = true),
    ProfileFieldSpec("ds_anh_chi_em", "Danh sách anh chị em", "Gia đình", multiline = true),
    ProfileFieldSpec("dieu_kien_kinh_te", "Điều kiện kinh tế", "Gia đình"),
    ProfileFieldSpec("dia_chi_cha", "Địa chỉ cha", "Gia đình", multiline = true),
    ProfileFieldSpec("email_cha", "Email cha", "Gia đình"),
    ProfileFieldSpec("dia_chi_me", "Địa chỉ mẹ", "Gia đình", multiline = true),
    ProfileFieldSpec("email_me", "Email mẹ", "Gia đình"),
    ProfileFieldSpec("ten_chu_ho_hk", "Tên chủ hộ hộ khẩu", "Gia đình"),
    // Tuyển sinh
    ProfileFieldSpec("nam_tot_nghiep", "Năm tốt nghiệp THPT", "Tuyển sinh"),
    ProfileFieldSpec("so_bao_danh", "Số báo danh", "Tuyển sinh"),
    ProfileFieldSpec("nganh_thi", "Ngành thi", "Tuyển sinh"),
    ProfileFieldSpec("ten_truong_12", "Trường THPT", "Tuyển sinh"),
    ProfileFieldSpec("ten_tinh_truong_12", "Tỉnh trường THPT", "Tuyển sinh"),
    ProfileFieldSpec("khoi_thi", "Khối thi", "Tuyển sinh"),
    ProfileFieldSpec("khu_vuc", "Khu vực", "Tuyển sinh"),
    ProfileFieldSpec("doi_tuong", "Đối tượng", "Tuyển sinh"),
    ProfileFieldSpec("gc_kt_kl", "Ghi chú kiểm tra/kết luận", "Tuyển sinh"),
    ProfileFieldSpec("TEN_PHUONG_THUC", "Tên phương thức", "Tuyển sinh"),
    ProfileFieldSpec("DOT_TS", "Đợt tuyển sinh", "Tuyển sinh"),
    ProfileFieldSpec("diem1", "Điểm 1", "Tuyển sinh"),
    ProfileFieldSpec("diem2", "Điểm 2", "Tuyển sinh"),
    ProfileFieldSpec("diem3", "Điểm 3", "Tuyển sinh"),
    ProfileFieldSpec("diem_tc", "Điểm trung bình chung", "Tuyển sinh"),
    ProfileFieldSpec("ngay_nhap_hoc", "Ngày nhập học", "Tuyển sinh")
)

data class StudentProfile(
    val maSinhVien: String? = null,
    val fields: Map<String, String> = emptyMap(),
    val rawFields: Map<String, JsonElement> = emptyMap(),
    val isInPeriod: Boolean = true,
    val notice: String? = null,
    val isNhapHoc: Boolean = false,
    val thongTinNhapHoc: JsonElement? = null,
    val image: String? = null,
    val imageCCCD: String? = null,
    val soTienChuyenKhoan: Double? = null,
    val readOnlyFields: Set<String> = emptySet(),
    val requiredFields: Set<String> = emptySet(),
    val hiddenFields: Set<String> = emptySet(),
    val lockedWhenFilledFields: Set<String> = emptySet(),
    val notes: Map<String, String> = emptyMap()
)

// ---------------------------------------------------------------------------
// Khảo sát đánh giá
// ---------------------------------------------------------------------------

data class SurveyTarget(
    val idDsDoiTuong: String? = null,
    val maDoiTuong: String? = null,
    val tenDoiTuong: String? = null,
    val tenBoSung: String? = null,
    val ngayBatDau: String? = null,
    val ngayKetThuc: String? = null,
    val isTraLoi: Boolean = false,
    val isTuChon: Boolean = false,
    val ghiChu: String? = null,
    val hocKy: String? = null
) {
    val displayName: String
        get() = listOfNotNull(
            tenDoiTuong?.takeIf { it.isNotBlank() },
            tenBoSung?.takeIf { it.isNotBlank() }
        ).joinToString(" - ").ifBlank { maDoiTuong?.takeIf { it.isNotBlank() } ?: "Đối tượng đánh giá" }
}

data class SurveyForm(
    val idFormDanhGia: String? = null,
    val maFormDanhGia: String? = null,
    val tenFormDanhGia: String? = null,
    val targets: List<SurveyTarget> = emptyList()
) {
    val title: String
        get() = tenFormDanhGia?.takeIf { it.isNotBlank() } ?: maFormDanhGia?.takeIf { it.isNotBlank() } ?: "Phiếu khảo sát"
}

data class SurveyChoice(
    val value: String,
    val label: String
)

data class SurveyQuestion(
    val thuTuCauHoi: String? = null,
    val thuTuForm: String? = null,
    val noiDung: String? = null,
    val noiDungEg: String? = null,
    val ghiChu: String? = null,
    val isHienThi: Boolean = true,
    val isBatBuoc: Boolean = false,
    val isYKienKhac: Boolean = false,
    val kieuTraLoi: Int? = null,
    val choices: List<SurveyChoice> = emptyList(),
    val answer: String = "",
    val answerOther: String = "",
    val hasTraLoi: Boolean = false,
    val rawIndex: Int = 0
) {
    val questionText: String
        get() = noiDung?.takeIf { it.isNotBlank() } ?: "Câu hỏi ${rawIndex + 1}"
}

data class SurveyGroup(
    val key: String = "",
    val tenNhom: String? = null,
    val noiDungNhom: String? = null,
    val ghiChu: String? = null,
    val kieuKiemTra: Int? = null,
    val allowOther: Boolean = false,
    val choices: List<SurveyChoice> = emptyList(),
    val questions: List<SurveyQuestion> = emptyList()
) {
    val title: String
        get() = tenNhom?.takeIf { it.isNotBlank() }
            ?: noiDungNhom?.takeIf { it.isNotBlank() }
            ?: "Nhóm câu hỏi"
}

data class SurveyDetail(
    val groups: List<SurveyGroup> = emptyList(),
    val isTraLoiHet: Boolean = false,
    val isDiemDanhGia: Boolean = false,
    val dapVienId: String? = null,
    val dapVienName: String? = null,
    val doiTuongName: String? = null
) {
    val questionCount: Int get() = groups.sumOf { it.questions.count { q -> q.isHienThi } }
}

data class CertificateCondition(
    val allowed: Boolean,
    val message: String? = null
)

data class CertificateFee(
    val donGia: Double? = null,
    val thueVat: Double? = null,
    val soTienThue: Double? = null,
    val idLoaiThu: String? = null
)

data class CertificateExtraInfo(
    val question: String? = null,
    val answer: String = "",
    val required: Boolean = false,
    val order: Int? = null,
    val raw: JsonObject = JsonObject()
) {
    val label: String
        get() = question?.takeIf { it.isNotBlank() } ?: "Thông tin bổ sung"
}

data class CertificateType(
    val idGiayCn: String? = null,
    val idGiayCnRaw: JsonElement? = null,
    val maGiayCn: String? = null,
    val tenGiayCn: String? = null,
    val tenNhomGiayCn: String? = null,
    val loaiGcn: Int? = null,
    val lePhi: Double = 0.0,
    val idBodemGcn: String? = null,
    val idBodemGcnRaw: JsonElement? = null,
    val dsThongTinBoSung: List<CertificateExtraInfo> = emptyList(),
    val ghiChuLoiNhanSv: String? = null,
    val ghiChuGiayCn: String? = null,
    val noiNhanGiayCn: String? = null,
    val isBatBuocFileMinhChung: Boolean = false,
    val isBangDiem: Boolean = false,
    val bangDiemHocKy: Boolean = false,
    val loaiVangLai: CertificateFee? = null,
    val donGia: Double? = null,
    val thueVat: Double? = null,
    val soTienThue: Double? = null,
    val idLoaiThu: String? = null
) {
    val displayName: String
        get() = tenGiayCn?.takeIf { it.isNotBlank() }
            ?: maGiayCn?.takeIf { it.isNotBlank() }
            ?: "Giấy chứng nhận"

    val groupLabel: String?
        get() = tenNhomGiayCn?.takeIf { it.isNotBlank() }

    /** Đơn giá một bảng điểm/lần (ưu tiên cấu hình loại vãng lai như web). */
    val unitFee: Double
        get() = loaiVangLai?.donGia ?: donGia ?: lePhi

    val taxAmount: Double
        get() = loaiVangLai?.soTienThue ?: soTienThue ?: 0.0

    /** Loại giấy chứng nhận cần thông tin ngân hàng khi chọn chuyển khoản. */
    val requiresBankInfo: Boolean
        get() = loaiGcn == 2
}

data class CertificateTypeList(
    val types: List<CertificateType> = emptyList(),
    val isShowGhiChuGcn: Boolean = false,
    val isThuPhiVangLai: Boolean = false
)

data class CertificateProgress(
    val tenDonVi: String? = null,
    val userXuLy: String? = null,
    val ngayXuLy: String? = null,
    val trangThaiXuLy: String? = null,
    val maTrangThai: Int? = null,
    val isMute: Boolean = false
)

data class CertificateFeedback(
    val tenDonVi: String? = null,
    val ghiChu: String? = null
)

data class CertificateRegistration(
    val idGiayCn: String? = null,
    val idGiayCnRaw: JsonElement? = null,
    val idGiayCnSv: String? = null,
    val tenGiayCn: String? = null,
    val lyDo: String? = null,
    val filename: String? = null,
    val filenameMinhChung: String? = null,
    val fileMinhChung: String? = null,
    val filenameThongTin: String? = null,
    val fileThongTin: String? = null,
    val filenameThanhToan: String? = null,
    val fileThanhToan: String? = null,
    val dsTienDo: List<CertificateProgress> = emptyList(),
    val ngayDk: String? = null,
    val ngayCap: String? = null,
    val trangThai: Int = 0,
    val soGcn: String? = null,
    val trangThaiXuLy: String? = null,
    val phanHoi: String? = null,
    val dsPhanHoi: List<CertificateFeedback> = emptyList(),
    val soTienDeNghi: Double? = null,
    val soTienThanhToan: Double? = null,
    val fileDuyet: String? = null,
    val filenameDuyet: String? = null,
    val dsThongTinBoSung: List<CertificateExtraInfo> = emptyList(),
    val tuHocKy: String? = null,
    val denHocKy: String? = null,
    val soLuongBangDiem: Int? = null,
    val loaiGcn: Int? = null,
    val nganHang: String? = null,
    val chiNhanh: String? = null,
    val soTaiKhoan: String? = null,
    val tenChuTaiKhoan: String? = null,
    val lePhi: Double? = null
) {
    val displayName: String
        get() = tenGiayCn?.takeIf { it.isNotBlank() } ?: "Giấy chứng nhận"

    val statusLabel: String
        get() = when (trangThai) {
            0 -> "Đang chờ xử lý"
            1 -> "Không duyệt"
            2 -> "Đang xử lý"
            3 -> "Đã xử lý"
            else -> "Không xác định"
        }

    val canDelete: Boolean
        get() = trangThai == 0 && !idGiayCnSv.isNullOrBlank() && idGiayCnSv != "0"
}

data class CertificateRegistrations(
    val items: List<CertificateRegistration> = emptyList(),
    val tenNhhk: String? = null,
    val nhhk: JsonElement? = null,
    val showDonViXuLy: Boolean = false
)

data class CertificateGuide(
    val hasFile: Boolean = false,
    val url: String? = null,
    val base64: String? = null,
    val filename: String? = null
)

data class CertificateSubmission(
    val loaiGcn: Int? = null,
    val type: CertificateType,
    val idGiayCnSv: String? = null,
    val reason: String = "",
    val soLuongBangDiem: Int? = null,
    val tuHocKy: Semester? = null,
    val denHocKy: Semester? = null,
    val soTienDeNghi: Double? = null,
    val nganHang: String = "",
    val chiNhanh: String = "",
    val soTaiKhoan: String = "",
    val tenChuTaiKhoan: String = "",
    val filenameMinhChung: String? = null,
    val fileMinhChungBase64: String? = null,
    val filenameThanhToan: String? = null,
    val fileThanhToanBase64: String? = null,
    val filenameThongTin: String? = null,
    val fileThongTinBase64: String? = null,
    val extraInfo: List<CertificateExtraInfo> = emptyList()
)

data class CertificateSaveResult(
    val success: Boolean,
    val message: String? = null,
    val error: String? = null,
    val items: List<CertificateRegistration>? = null
)

data class CertificateActionResult(
    val success: Boolean,
    val message: String? = null,
    val error: String? = null
)

// ---------------------------------------------------------------------------
// Ký túc xá
// ---------------------------------------------------------------------------

data class KtxCheckRegistration(
    val isRegistered: Boolean = false,
    val isOriginalRoom: Boolean = false,
    val canRegisterWithoutDate: Boolean = false,
    val errorMessage: String? = null
)

data class KtxRoom(
    val maPhong: String? = null,
    val tenChatLuong: String? = null,
    val soCho: Int? = null,
    val raw: JsonObject = JsonObject()
) {
    val displayName: String
        get() = maPhong?.takeIf { it.isNotBlank() } ?: "Phòng"
}

data class KtxRoomBlock(
    val maDay: String? = null,
    val tangPhong: String? = null,
    val rooms: List<KtxRoom> = emptyList()
)

data class KtxRoomsResponse(
    val isDhhn: Boolean = false,
    val rooms: List<KtxRoomBlock> = emptyList()
)

data class KtxRegistration(
    val maDon: String? = null,
    val maSv: String? = null,
    val hoTen: String? = null,
    val maDay: String? = null,
    val maPhong: String? = null,
    val tangPhong: String? = null,
    val tuNgay: String? = null,
    val denNgay: String? = null,
    val ngayDangKy: String? = null,
    val trangThai: Int? = null,
    val trangThaiDon: String? = null,
    val ghiChuHuyDon: String? = null,
    val isHieuChinh: Boolean = false,
    val raw: JsonObject = JsonObject()
)

data class KtxSubmitResult(
    val success: Boolean,
    val message: String? = null,
    val error: String? = null
)

// ---------------------------------------------------------------------------
// Điểm danh, rèn luyện sinh viên, kết quả tốt nghiệp
// ---------------------------------------------------------------------------

data class AttendanceItem(
    val ngayHoc: String? = null,
    val maHocPhan: String? = null,
    val tenHocPhan: String? = null,
    val phong: String? = null,
    val tietBd: Int? = null,
    val soTiet: Int? = null,
    val trangThaiDiemDanh: Int? = null,
    val tenTrangThai: String? = null,
    val tenGiangVien: String? = null,
    val soDienThoai: String? = null,
    val email: String? = null,
    val noiDungGd: String? = null,
    val thoiGianDiemDanh: String? = null
) {
    val subjectName: String
        get() = tenHocPhan?.takeIf { it.isNotBlank() } ?: maHocPhan?.takeIf { it.isNotBlank() } ?: "Học phần"

    val statusLabel: String
        get() = tenTrangThai?.takeIf { it.isNotBlank() } ?: when (trangThaiDiemDanh) {
            0 -> "Có mặt"
            1 -> "Vắng không phép"
            2 -> "Vắng có phép"
            3 -> "Vào trễ"
            4 -> "Về sớm"
            5 -> "Chưa điểm danh"
            else -> "Chưa có trạng thái"
        }

    val periodText: String
        get() {
            val start = tietBd ?: return ""
            val count = soTiet
            return if (count != null && count > 1) "Tiết $start-${start + count - 1}" else "Tiết $start"
        }
}

data class AttendanceData(
    val items: List<AttendanceItem> = emptyList(),
    val isShowNgayDiemDanh: Boolean = false,
    val hiddenFields: Set<String> = emptySet()
)

data class TrainingQuestion(
    val key: String = "",
    val idCauHoi: String? = null,
    val soThuTu: String? = null,
    val noiDung: String? = null,
    val diemToiDa: Double? = null,
    val diemTuDanhGia: Double? = null,
    val diemCvht: Double? = null,
    val diemKhoa: Double? = null,
    val diemTruong: Double? = null,
    val khongCanMinhChung: Boolean = false,
    val dsDiemCong: List<String> = emptyList(),
    val dsDiemTru: List<String> = emptyList()
)

data class TrainingGroup(
    val key: String = "",
    val sttGroup: String? = null,
    val soThuTu: String? = null,
    val noiDung: String? = null,
    val tongDiemToiDa: Double? = null,
    val tongDiemTuDanhGia: Double? = null,
    val tongDiemCvht: Double? = null,
    val tongDiemKhoa: Double? = null,
    val tongDiemTruong: Double? = null,
    val questions: List<TrainingQuestion> = emptyList()
) {
    val title: String
        get() = noiDung?.takeIf { it.isNotBlank() }
            ?: (soThuTu?.takeIf { it.isNotBlank() } ?: sttGroup?.takeIf { it.isNotBlank() })?.let { "Nhóm $it" }
            ?: "Nhóm câu hỏi"
}

data class TrainingEvaluation(
    val raw: JsonObject = JsonObject(),
    val groups: List<TrainingGroup> = emptyList(),
    val diemRenLuyen: Double? = null,
    val xepLoaiRenLuyen: String? = null,
    val ghiChuSv: String = "",
    val idKetQuaDgrl: String? = null,
    val isReadOnly: Boolean = false,
    val isUploadFileMinhChung: Boolean = false,
    val editableFields: Set<String> = setOf("diem_tu_danh_gia")
) {
    val canEditTuDanhGia: Boolean
        get() = !isReadOnly && editableFields.contains("diem_tu_danh_gia")
}

data class GraduationSubject(
    val maMon: String? = null,
    val tenMon: String? = null,
    val tenMonEg: String? = null,
    val soTinChi: String? = null,
    val diemThi: String? = null,
    val hocKy: String? = null,
    val groupData: String? = null,
    val raw: JsonObject = JsonObject()
) {
    val subjectName: String
        get() = tenMon?.takeIf { it.isNotBlank() } ?: maMon?.takeIf { it.isNotBlank() } ?: "Môn học"
}

data class GraduationResult(
    val isGraduation: Boolean = false,
    val thongBao: String? = null,
    val monChuaDat: List<GraduationSubject> = emptyList(),
    val hoSoConThieu: List<String> = emptyList(),
    val hoSoDaNop: List<String> = emptyList(),
    val nhomTuChon: List<String> = emptyList(),
    val diemDieuKien: String? = null,
    val tinChiDieuKien: Double? = null,
    val diemTrungBinh: Double? = null,
    val ketQua: String? = null,
    val xepLoai: String? = null,
    val nganh: String? = null,
    val khoaHoc: String? = null,
    val maHe: String? = null,
    val tenHe: String? = null,
    val maLop: String? = null,
    val tenLop: String? = null,
    val ngayXet: String? = null,
    val tinChiTongCong: Double? = null
) {
    val hasSummary: Boolean
        get() = listOfNotNull(
            diemDieuKien, ketQua, xepLoai, nganh, khoaHoc, tenHe, tenLop, ngayXet,
            diemTrungBinh?.toString(), tinChiDieuKien?.toString(),
            tinChiTongCong?.toString()
        ).isNotEmpty() || monChuaDat.isNotEmpty() || hoSoConThieu.isNotEmpty() || nhomTuChon.isNotEmpty()
}

// ---------------------------------------------------------------------------
// Bộ đọc phản hồi
// ---------------------------------------------------------------------------

object FeatureJson {

    fun parseSemesters(body: JsonElement?): List<Semester> {
        val data = body.asObjectOrNull()?.obj("data") ?: return emptyList()
        return data.arr("ds_hoc_ky").mapNotNull { item ->
            val hocKy = item.str("hoc_ky") ?: return@mapNotNull null
            val ten = item.str("ten_hoc_ky")?.takeIf { it.isNotBlank() } ?: "Học kỳ $hocKy"
            Semester(hocKy = hocKy, tenHocKy = ten, rawHocKy = item.get("hoc_ky"))
        }
    }

    fun parseTimetable(body: JsonElement?, fallbackTitle: String?): TimetableData {
        val root = body.asObjectOrNull() ?: return TimetableData(title = fallbackTitle)
        val dataEl = root.get("data")
        val data = if (dataEl != null && dataEl.isJsonObject) dataEl.asJsonObject else null
        val weeks = data?.arr("ds_tuan_tkb").orEmpty().map { week ->
            TimetableWeek(
                tuanHocKy = week.str("tuan_hoc_ky"),
                tenTuan = week.firstStr("ten_tuan", "ten_tuan_hoc_ky"),
                ngayBatDau = week.str("ngay_bat_dau"),
                ngayKetThuc = week.str("ngay_ket_thuc"),
                items = week.arr("ds_thoi_khoa_bieu").map(::parseTimetableItem)
            )
        }
        // Một số endpoint TKB học kỳ trả danh sách phẳng dưới data (mảng hoặc object bọc mảng).
        val flatItems: List<TimetableItem> = when {
            dataEl != null && dataEl.isJsonArray ->
                dataEl.asJsonArray.mapNotNull { el -> el.takeIf { it.isJsonObject }?.asJsonObject?.let(::parseTimetableItem) }
            data != null -> {
                val keys = listOf("ds_tkb_hoc_ky", "ds_thoi_khoa_bieu", "ds_tkb", "ds_to_hoc")
                keys.firstOrNull { data.has(it) }?.let { key -> data.arr(key).map(::parseTimetableItem) }.orEmpty()
            }
            else -> emptyList()
        }
        return TimetableData(
            title = data?.firstStr("ten_hoc_ky", "title") ?: fallbackTitle,
            weeks = weeks,
            isShowTiet = data?.flag("is_show_tiet", true) ?: true,
            hocKy = data?.str("hoc_ky"),
            semesterItems = flatItems
        )
    }

    private fun parseTimetableItem(item: JsonObject): TimetableItem = TimetableItem(
        idTkb = item.str("id_tkb"),
        idToHoc = item.str("id_to_hoc"),
        maMon = item.str("ma_mon"),
        tenMon = item.str("ten_mon"),
        tenMonEg = item.str("ten_mon_eg"),
        maNhom = item.firstStr("ma_nhom", "nhom_to"),
        nhomTo = item.str("nhom_to"),
        soTinChi = item.firstStr("so_tin_chi", "so_tc"),
        thu = item.firstInt("thu_kieu_so", "thu"),
        tietBatDau = item.firstInt("tiet_bat_dau"),
        soTiet = item.firstInt("so_tiet"),
        maPhong = item.firstStr("ma_phong", "ten_phong_hoc", "phong_hoc"),
        tenGiangVien = item.str("ten_giang_vien"),
        ngayHoc = item.str("ngay_hoc"),
        gioBatDau = item.str("gio_bat_dau"),
        gioKetThuc = item.str("gio_ket_thuc"),
        diaChiCoSo = item.str("dia_chi_co_so"),
        ghiChu = item.firstStr("gc_kqdk", "ghi_chu"),
        loaiThoiGian = item.str("loai_thoi_gian"),
        tuanHocKy = item.str("tuan_hoc_ky")
    )

    fun parseExams(body: JsonElement?, giuaKy: Boolean): ExamSchedule {
        val root = body.asObjectOrNull()
        val data = root?.obj("data")
        val items = data?.arr("ds_lich_thi").orEmpty().map(::parseExamItem)
        val makeUp = data?.arr("ds_lich_hoan_thi").orEmpty().map(::parseExamItem)
        return ExamSchedule(
            items = items,
            makeUpItems = makeUp,
            makeUpTitle = data?.firstStr("title_lich_hoan_thi"),
            note = root?.str("thong_bao_ghi_chu") ?: data?.str("thong_bao_ghi_chu"),
            noTuitionNote = data?.firstStr("thong_bao_no_hoc_phi", "thong_bao_sv"),
            giuaKy = giuaKy
        )
    }

    private fun parseExamItem(item: JsonObject): ExamItem = ExamItem(
        maMon = item.str("ma_mon"),
        tenMon = item.str("ten_mon"),
        tenMonEg = item.str("ten_mon_eg"),
        nhomThi = item.str("nhom_thi"),
        toThi = item.str("to_thi"),
        ngayThi = item.str("ngay_thi"),
        gioBatDau = item.str("gio_bat_dau"),
        soPhut = item.str("so_phut"),
        maPhong = item.str("ma_phong"),
        diaDiemThi = item.str("dia_diem_thi"),
        ghiChuDuThi = item.str("ghi_chu_du_thi"),
        camThi = item.firstStr("cam_thi", "ghi_chu_cam_thi"),
        soBaoDanh = item.str("so_bao_danh"),
        maCoSo = item.str("ma_co_so"),
        ghepPhong = item.str("ghep_phong"),
        tietBatDau = item.str("tiet_bat_dau"),
        soTiet = item.str("so_tiet"),
        hinhThucThi = item.firstStr("hinh_thuc_thi", "hinh_thuc_thi_eg"),
        ghiChuSv = item.str("ghi_chu_sv"),
        dotThi = item.str("dot_thi"),
        kyThi = item.str("ky_thi"),
        soThuTu = item.str("so_thu_tu"),
        siSo = item.str("si_so"),
        soTinChi = item.str("so_tin_chi")
    )

    // ------------------------- Học phí -------------------------

    fun parseTuitionSummary(body: JsonElement?): TuitionSummary {
        val data = body.asObjectOrNull()?.obj("data") ?: return TuitionSummary()
        val items = data.arr("ds_hoc_phi_hoc_ky").map { item ->
            TuitionSummaryItem(
                tenNhomCt = item.firstStr("ten_nhom_ct", "ten_nhom"),
                hocKy = item.firstStr("hoc_ky", "nhhk"),
                tenHocKy = item.str("ten_hoc_ky"),
                hocPhi = item.firstDouble("hoc_phi"),
                mienGiam = item.firstDouble("mien_giam"),
                duocHoTro = item.firstDouble("duoc_ho_tro"),
                phaiThu = item.firstDouble("phai_thu"),
                tongHocBong = item.firstDouble("tong_hoc_bong"),
                daThu = item.firstDouble("da_thu"),
                tongDaPhanBo = item.firstDouble("tong_da_phan_bo"),
                conNo = item.firstDouble("con_no")
            )
        }
        return TuitionSummary(
            items = items,
            isTinhTong = data.flag("is_tinh_tong"),
            isShowHocBong = data.flag("is_show_hoc_bong"),
            isHvsg = data.flag("is_hvsg"),
            isShowDonGia = data.flag("is_show_don_gia"),
            isShowPhanBo = data.flag("is_show_phan_bo"),
            noiDungGiaHan = data.str("noi_dung_gia_han"),
            ngayGiaHan = data.str("ngay_gia_han")
        )
    }

    fun parseTuitionDetail(body: JsonElement?): TuitionDetail {
        val data = body.asObjectOrNull()?.obj("data") ?: return TuitionDetail()
        return TuitionDetail(
            phaiThu = data.arr("ds_phai_thu").map(::parsePayableLine),
            daThu = data.arr("ds_da_thu").map { parseGenericMoneyLine(it, "Đã thu") },
            mienGiam = data.arr("ds_mien_giam").map { parseGenericMoneyLine(it, "Miễn giảm") },
            hocBong = data.arr("ds_hoc_bong_mg").map { parseGenericMoneyLine(it, "Học bổng") },
            noCu = data.firstDouble("no_cu"),
            daMienGiam = data.firstDouble("da_mien_giam"),
            isHvsg = data.flag("is_hvsg"),
            isShowDonGia = data.flag("is_show_don_gia"),
            isShowPhiTaiLieu = data.flag("is_show_phi_tai_lieu"),
            isShowInXacNhan = data.flag("is_show_in_xac_nhan_thanh_toan")
        )
    }

    private fun parsePayableLine(item: JsonObject): TuitionLine {
        val maMon = item.str("ma_mon")
        val dienGiai = item.firstStr("dien_giai", "ten_mon", "noi_dung_thu")
        val donGia = item.firstDouble("don_gia")
        val hocPhi = item.firstDouble("hoc_phi")
        val phaiThu = item.firstDouble("phai_thu")
        val soTinChi = item.firstStr("so_tin_chi_hp", "so_tin_chi")
        val parts = buildList {
            if (!maMon.isNullOrBlank() && maMon != dienGiai) add(maMon)
            if (!soTinChi.isNullOrBlank()) add("$soTinChi TC")
            if (donGia != null && donGia > 0) add("Đơn giá: ${formatMoneyShort(donGia)}")
            if (hocPhi != null && hocPhi > 0 && hocPhi != phaiThu) add("Học phí: ${formatMoneyShort(hocPhi)}")
            if (item.flag("is_hoc_lai")) add("Học lại")
        }
        val extra = item.firstStr("ghi_chu", "ten_nhom_phieu")
        return TuitionLine(
            title = dienGiai ?: phaiThu?.let { formatMoneyShort(it) } ?: "Khoản phải thu",
            subtitle = parts.takeIf { it.isNotEmpty() }?.joinToString(" • "),
            amount = phaiThu ?: hocPhi,
            extra = extra
        )
    }

    private fun parseGenericMoneyLine(item: JsonObject, fallbackTitle: String): TuitionLine {
        val title = item.firstStr(
            "dien_giai", "noi_dung_thu", "ten_nhom_ct", "ten_nhom_phieu",
            "ten_hoc_bong", "ma_mon", "ghi_chu"
        ) ?: fallbackTitle
        val amount = item.firstDouble(
            "phai_thu", "da_thu", "so_tien", "so_tien_thu", "hoc_phi",
            "mien_giam", "tien_hoc_bong", "tong_hoc_bong", "con_no"
        )
        val extras = buildList {
            item.firstStr("ma_mon")?.takeIf { it != title }?.let { add(it) }
            item.firstStr("ngay_thu", "ngay_thu_chi", "ngay")?.let { add("Ngày thu: $it") }
            item.firstStr("ghi_chu")?.takeIf { it != title }?.let { add(it) }
        }
        return TuitionLine(
            title = title,
            subtitle = extras.takeIf { it.isNotEmpty() }?.joinToString(" • "),
            amount = amount
        )
    }

    // ------------------------- Phiếu báo học phí -------------------------

    fun parseTuitionBills(body: JsonElement?): TuitionBills {
        val root = body.asObjectOrNull()
        val data = root?.obj("data") ?: return TuitionBills(
            errorMessage = root?.str("message")?.takeIf { it.isNotBlank() }
        )
        val allowCustom = data.flag("is_cho_nhap_so_tien")
        return TuitionBills(
            bills = data.arr("ds_phieu_bao").map(::parseTuitionBill),
            ktxBills = data.arr("ds_phieu_bao_ktx").map(::parseTuitionBill),
            isInPaymentPeriod = data.flag("is_thoi_gian_hp"),
            isSingleBillOnly = data.flag("is_chon_mot_phieu"),
            isAllowCustomAmount = allowCustom,
            isEduBillEnabled = data.flag("is_dong_hp_edubill"),
            message = data.str("thong_bao_hp")?.takeIf { it.isNotBlank() },
            errorMessage = data.str("thong_bao_loi")?.takeIf { it.isNotBlank() },
            buttonTitle = data.str("tieu_de_button"),
            eduBillUrl = data.firstStr("URL_EduBill", "url_edubill")
        )
    }

    private fun parseTuitionBill(item: JsonObject): TuitionBill = TuitionBill(
        raw = item,
        soPhieuBao = item.str("so_phieu_bao"),
        noiDung = item.firstStr("noi_dung", "ten_phieu_bao", "dien_giai"),
        maLoaiThu = item.str("ma_loai_thu"),
        phaiThu = item.firstDouble("phai_thu"),
        chiTiet = item.firstStr("chi_tiet", "ghi_chu"),
        isChoNhapSoTien = item.flag("is_cho_nhap_so_tien")
    )

    fun parseBanks(body: JsonElement?): List<BankOption> {
        val el = body.asObjectOrNull()?.get("data") ?: body
        if (el == null || !el.isJsonArray) return emptyList()
        return el.asJsonArray.mapNotNull { item ->
            if (!item.isJsonObject) return@mapNotNull null
            val obj = item.asJsonObject
            val id = obj.firstStr("idx_ngan_hang", "ma_ngan_hang", "id") ?: return@mapNotNull null
            val name = obj.firstStr("ten_ngan_hang", "ten", "name") ?: "Ngân hàng $id"
            BankOption(id, name)
        }
    }

    fun parsePaymentUrl(body: JsonElement?): String? {
        val root = body.asObjectOrNull() ?: return null
        return root.firstStr("url_bidv", "url", "payment_url")
            ?: root.obj("data")?.firstStr("url_bidv", "url", "payment_url")
    }

    // ------------------------- Hóa đơn điện tử -------------------------

    fun parseInvoices(body: JsonElement?): InvoicePage {
        val data = body.asObjectOrNull()?.obj("data") ?: return InvoicePage()
        val items = data.arr("ds_hoa_don_dien_tu").map { item ->
            InvoiceItem(
                idPhieuThu = item.firstStr("id_phieu_thu", "id"),
                ghiChu = item.str("ghi_chu"),
                codeHoaDon = item.str("code_hoa_don"),
                soHoaDon = item.str("so_hoa_don"),
                ngayLapHoaDon = item.str("ngay_lap_hoa_don"),
                nguoiLapHoaDon = item.str("nguoi_lap_hoa_don"),
                ngayThuChi = item.str("ngay_thu_chi"),
                tienPhieuThu = item.firstDouble("tien_phieu_thu"),
                maSinhVien = item.str("ma_sinh_vien"),
                tenDayDu = item.str("ten_day_du"),
                maLop = item.str("ma_lop"),
                ngaySinh = item.str("ngay_sinh"),
                hocKy = item.str("hoc_ky")
            )
        }
        val provider = when {
            data.flag("is_viettel") -> InvoiceProvider.VIETTEL
            data.flag("is_vnpt") -> InvoiceProvider.VNPT
            data.flag("is_misa") -> InvoiceProvider.MISA
            data.flag("is_wintech") -> InvoiceProvider.WINTECH
            data.flag("is_dreamsoft") -> InvoiceProvider.DREAMSOFT
            else -> InvoiceProvider.UNKNOWN
        }
        return InvoicePage(
            items = items,
            totalItems = data.firstInt("total_items") ?: items.size,
            provider = provider
        )
    }

    // ------------------------- Điểm -------------------------

    fun parseGradeSetting(body: JsonElement?): Int =
        body.asObjectOrNull()?.obj("data")?.obj("setting")?.firstInt("loai_setting") ?: 0

    fun parseEvaluationRestricted(body: JsonElement?): Boolean =
        body.asObjectOrNull()?.str("str_hoan_thanh_dgrl")?.isNotBlank() == true

    fun parseEvaluationSemester(body: JsonElement?): String? =
        body.asObjectOrNull()?.obj("data")?.obj("hoc_ky_dgrl")?.str("hoc_ky")

    /** data.ds_mon_hoc_chua_dgrl → tập khóa "hoc_ky|ma_mon|nhom_to" và "hoc_ky|ma_mon". */
    fun parseIncompleteEvaluationSubjects(body: JsonElement?): List<JsonObject> {
        val data = body.asObjectOrNull()?.obj("data") ?: return emptyList()
        return data.rawArr("ds_mon_hoc_chua_dgrl").mapNotNull { if (it.isJsonObject) it.asJsonObject else null }
    }

    fun parseGrades(body: JsonElement?): List<GradeTerm> {
        val data = body.asObjectOrNull()?.obj("data") ?: return emptyList()
        return data.arr("ds_diem_hocky").map { term ->
            GradeTerm(
                hocKy = term.str("hoc_ky"),
                tenHocKy = term.str("ten_hoc_ky"),
                ghiChuHocKy = term.str("ghi_chu_hoc_ky"),
                dtbHkHe4 = term.str("dtb_hk_he4"),
                dtbHkHe10 = term.str("dtb_hk_he10"),
                soTinChiDatHk = term.str("so_tin_chi_dat_hk"),
                diemRlHk = term.str("diemrl_hk"),
                phanLoaiRlHk = term.str("phan_loai_rl_hk"),
                phanLoaiRlHkEg = term.str("phan_loai_rl_hk_eg"),
                dtbTichLuyHe4 = term.str("dtb_tich_luy_he_4"),
                dtbTichLuyHe10 = term.str("dtb_tich_luy_he_10"),
                soTinChiDatTichLuy = term.str("so_tin_chi_dat_tich_luy"),
                diemRlHkTl = term.str("diemrl_hk_tl"),
                xepLoaiTkbHk = term.str("xep_loai_tkb_hk"),
                xepLoaiTkbHkEg = term.str("xep_loai_tkb_hk_eg"),
                subjects = term.arr("ds_diem_mon_hoc").map(::parseGradeSubject)
            )
        }
    }

    private fun parseGradeSubject(item: JsonObject): GradeSubject = GradeSubject(
        maMon = item.str("ma_mon"),
        nhomTo = item.str("nhom_to"),
        tenMon = item.str("ten_mon"),
        tenMonEg = item.str("ten_mon_eg"),
        soTinChi = item.str("so_tin_chi"),
        diemTk = item.str("diem_tk"),
        diemTkSo = item.str("diem_tk_so"),
        diemTkChu = item.str("diem_tk_chu"),
        diemThi = item.str("diem_thi"),
        diemK1 = item.str("diem_k1"),
        ketQua = item.firstInt("ket_qua"),
        hienThiKetQua = item.str("hien_thi_ket_qua"),
        khongTinhDiemTbtl = item.flag("khong_tinh_diem_tbtl"),
        components = item.arr("ds_diem_thanh_phan").map(::parseGradeComponent),
        chuyenDiemVeHocKy = item.str("chuyen_diem_ve_hoc_ky"),
        loaiNganh = item.str("loai_nganh")
    )

    private fun parseGradeComponent(item: JsonObject): GradeComponent = GradeComponent(
        name = item.firstStr("ten_thanh_phan", "ten_diem_thanh_phan", "ten"),
        weight = item.firstStr("trong_so"),
        score = item.firstStr("diem_thanh_phan", "diem", "value")
    )

    // ------------------------- Đăng ký môn học -------------------------

    fun parseRegistrationData(body: JsonElement?): RegistrationData {
        val data = body.asObjectOrNull()?.obj("data") ?: return RegistrationData()
        val subjects = data.arr("ds_mon_hoc").associateNotNull { it.str("ma") to it.str("ten") }
        val groups = data.arr("ds_nhom_to").map { item ->
            val maMon = item.str("ma_mon")
            RegistrationGroup(
                idToHoc = item.firstStr("id_to_hoc", "id"),
                idToHocRaw = item.get("id_to_hoc"),
                idMon = item.str("id_mon"),
                maMon = maMon,
                tenMon = item.firstStr("ten_mon") ?: maMon?.let { subjects[it] },
                tenMonEg = item.firstStr("ten_mon_eg", "ten_eg"),
                nhomTo = item.firstStr("nhom_to", "ma_nhom"),
                soTc = item.firstStr("so_tc", "so_tin_chi"),
                tenGiangVien = item.firstStr("ten_giang_vien", "giang_vien"),
                maPhong = item.firstStr("ma_phong", "ten_phong_hoc", "phong_hoc"),
                lop = item.str("lop"),
                dsLop = item.stringList("ds_lop"),
                dsKhoa = item.stringList("ds_khoa"),
                siSo = item.firstStr("si_so", "sl_cl"),
                conLai = item.firstStr("sl_con_lai", "con_lai", "sl_cl"),
                isRegistered = item.flag("is_dk"),
                enabled = item.flag("enable", true),
                disabledReason = item.firstStr("gc_enable", "ly_do_khong_the_dk"),
                isRot = item.flag("is_rot"),
                isCtdt = item.flag("is_ctdt"),
                isChctdt = item.flag("is_chctdt"),
                tkb = item.str("tkb"),
                lichThi = item.firstStr("lich_thi", "ten_dia_diem_thi"),
                note = item.firstStr("gc_to_hop", "ghi_chu"),
                hocPhi = item.firstDouble("so_tien_phai_dong", "hoc_phi")
            )
        }
        return RegistrationData(
            hocKyTitle = data.firstStr("hoc_ky_dang_ky", "title"),
            note = data.firstStr("ghi_chu_dkmh", "dien_giai_enable_chung"),
            inPeriod = data.flag("trong_thoi_gian_dang_ky"),
            minCredits = data.firstInt("so_tin_chi_min"),
            groups = groups,
            subjectNames = subjects
        )
    }

    fun parseRegisteredCourses(body: JsonElement?): List<RegisteredCourse> {
        val data = body.asObjectOrNull()?.obj("data") ?: return emptyList()
        val subjectNames = data.arr("ds_mon_hoc").associateNotNull { it.str("ma") to it.str("ten") }
        return data.arr("ds_kqdkmh").mapNotNull { item ->
            val toHoc = item.obj("to_hoc") ?: return@mapNotNull null
            val maMon = toHoc.str("ma_mon")
            RegisteredCourse(
                idKqdk = item.str("id_kqdk"),
                idToHoc = toHoc.firstStr("id_to_hoc", "id"),
                idToHocRaw = toHoc.get("id_to_hoc"),
                idMon = toHoc.str("id_mon"),
                maMon = maMon,
                tenMon = toHoc.firstStr("ten_mon") ?: maMon?.let { subjectNames[it] },
                nhomTo = toHoc.firstStr("nhom_to", "ma_nhom"),
                soTc = toHoc.firstStr("so_tc", "so_tin_chi", "so_tc_hp"),
                tenGiangVien = toHoc.firstStr("ten_giang_vien", "giang_vien"),
                ngayDangKy = item.str("ngay_dang_ky"),
                canCancel = item.flag("enable_xoa", true),
                cancelDisabledReason = item.str("dien_giai_enable_xoa"),
                note = item.firstStr("ghi_chu", "ghi_chu_kqdk")
            )
        }
    }

    fun parseRegistrationResult(body: JsonElement?): RegistrationResult {
        val root = body.asObjectOrNull()
            ?: return RegistrationResult(success = false, error = "Portal không trả về kết quả đăng ký.")
        val data = root.obj("data")
            ?: return RegistrationResult(
                success = false,
                error = root.str("message")?.takeIf { it.isNotBlank() } ?: "Không thực hiện được đăng ký môn học."
            )
        val message = root.str("message")?.takeIf { it.isNotBlank() }
        val errorNotice = data.str("thong_bao_loi")?.takeIf { it.isNotBlank() }
        val warning = data.str("thong_bao_tien_quyet")?.takeIf { it.isNotBlank() }
        val removedIds = parseIdList(data.get("id_to_hoc_xoa"))
        val needsConfirm = data.flag("is_choose")
        val success = if (data.has("is_thanh_cong")) {
            data.flag("is_thanh_cong")
        } else {
            errorNotice == null
        }
        if (needsConfirm) {
            // Web hiển thị hộp thoại xác nhận (message/notice); sau khi người dùng đồng ý thì áp dụng
            // luôn kết quả server đã trả về (không gọi lại API lần hai).
            return RegistrationResult(
                needsConfirm = true,
                success = success,
                message = message ?: warning ?: errorNotice ?: "Bạn có chắc chắn muốn thực hiện thay đổi này?",
                error = errorNotice ?: if (!success) message else null,
                warning = warning,
                removedIds = removedIds
            )
        }
        return if (success) {
            // Web hiển thị thông báo tiên quyết (nếu có) rồi thông báo kết quả (thong_bao_loi có thể
            // mang nội dung thông tin ngay cả khi thành công).
            val notice = listOfNotNull(warning, errorNotice)
                .distinct()
                .joinToString("\n")
                .takeIf { it.isNotBlank() }
            RegistrationResult(success = true, message = notice, warning = warning, removedIds = removedIds)
        } else {
            RegistrationResult(
                success = false,
                error = errorNotice ?: message ?: "Không thực hiện được đăng ký môn học.",
                warning = warning,
                removedIds = removedIds
            )
        }
    }

    /** `id_to_hoc_xoa` có thể là chuỗi "12,34" hoặc mảng; chuẩn hoá thành danh sách id. */
    fun parseIdList(el: JsonElement?): List<String> = when {
        el == null || el.isJsonNull -> emptyList()
        el.isJsonPrimitive -> el.asString.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        el.isJsonArray -> el.asJsonArray.mapNotNull { item ->
            if (!item.isJsonPrimitive) return@mapNotNull null
            item.asString.trim().takeIf { it.isNotEmpty() }
        }
        else -> emptyList()
    }

    // ------------------------- Đăng ký cấp giấy chứng nhận -------------------------

    /**
     * `sms/w-kiemtradkgcn`: `code 200` + `message` rỗng là đủ điều kiện; `code 200` + message khác
     * rỗng (hoặc `str_hoan_thanh_dgrl`) hoặc `code 500` + message là bị chặn kèm lý do.
     */
    fun parseCertificateCondition(body: JsonElement?): CertificateCondition {
        val root = body.asObjectOrNull()
            ?: return CertificateCondition(false, "Không kiểm tra được điều kiện đăng ký giấy chứng nhận.")
        val code = root.get("code").lenientInt()
        val message = root.str("message")
        val reason = root.str("str_hoan_thanh_dgrl")
        return when {
            code == 200 && message.isNullOrEmpty() -> CertificateCondition(allowed = true)
            code == 200 -> CertificateCondition(
                allowed = false,
                message = reason?.takeIf { it.isNotBlank() }
                    ?: message?.takeIf { it.isNotBlank() }
                    ?: "Bạn chưa đủ điều kiện đăng ký giấy chứng nhận."
            )
            code == 500 -> CertificateCondition(
                allowed = false,
                message = message?.takeIf { it.isNotBlank() }
                    ?: "Bạn chưa đủ điều kiện đăng ký giấy chứng nhận."
            )
            else -> CertificateCondition(
                allowed = false,
                message = message?.takeIf { it.isNotBlank() }
                    ?: "Không kiểm tra được điều kiện đăng ký giấy chứng nhận."
            )
        }
    }

    fun parseCertificateTypes(body: JsonElement?): CertificateTypeList {
        val data = body.asObjectOrNull()?.obj("data") ?: return CertificateTypeList()
        return CertificateTypeList(
            types = data.arr("ds_GiayCN").map(::parseCertificateType),
            isShowGhiChuGcn = data.flag("is_show_ghi_chu_GCN"),
            isThuPhiVangLai = data.flag("is_thu_phi_vang_lai")
        )
    }

    private fun parseCertificateType(item: JsonObject): CertificateType {
        val vangLai = item.obj("loai_vang_lai")?.let { fee ->
            CertificateFee(
                donGia = fee.firstDouble("don_gia"),
                thueVat = fee.firstDouble("thue_vat"),
                soTienThue = fee.firstDouble("so_tien_thue"),
                idLoaiThu = fee.firstStr("id_loai_thu")
            )
        }
        return CertificateType(
            idGiayCn = item.firstStr("id_GiayCN", "id"),
            idGiayCnRaw = item.get("id_GiayCN") ?: item.get("id"),
            maGiayCn = item.firstStr("ma_GiayCN", "ma_giay_cn"),
            tenGiayCn = item.firstStr("ten_GiayCN", "ten_giay_cn"),
            tenNhomGiayCn = item.firstStr("ten_nhom_GiayCN", "ten_nhom"),
            loaiGcn = item.firstInt("loai_gcn"),
            lePhi = item.firstDouble("le_phi") ?: 0.0,
            idBodemGcn = item.firstStr("id_bodem_gcn"),
            idBodemGcnRaw = item.get("id_bodem_gcn"),
            dsThongTinBoSung = item.arr("ds_thong_tin_bo_sung")
                .map(::parseCertificateExtraInfo)
                .sortedBy { it.order ?: Int.MAX_VALUE },
            ghiChuLoiNhanSv = item.firstStr("ghi_chu_loi_nhan_sv", "luu_y"),
            ghiChuGiayCn = item.str("ghi_chu_GiayCN"),
            noiNhanGiayCn = item.str("noi_nhan_GiayCN"),
            isBatBuocFileMinhChung = item.flag("is_batbuoc_fileminhchung"),
            isBangDiem = item.flag("is_bang_diem"),
            bangDiemHocKy = item.flag("bang_diem_hoc_ky"),
            loaiVangLai = vangLai,
            donGia = item.firstDouble("don_gia"),
            thueVat = item.firstDouble("thue_vat"),
            soTienThue = item.firstDouble("so_tien_thue"),
            idLoaiThu = item.firstStr("id_loai_thu")
        )
    }

    private fun parseCertificateExtraInfo(item: JsonObject): CertificateExtraInfo =
        CertificateExtraInfo(
            question = item.firstStr("noi_dung_cau_hoi", "cau_hoi", "ten", "noi_dung"),
            answer = item.str("noi_dung_tra_loi").orEmpty(),
            required = item.flag("is_bat_buoc") || item.flag("is_bat_buoc_ld"),
            order = item.firstInt("stt_gcnct"),
            raw = item
        )

    fun parseCertificateRegistrations(body: JsonElement?): CertificateRegistrations {
        val data = body.asObjectOrNull()?.obj("data") ?: return CertificateRegistrations()
        val items = data.arr("ds_XuLyCN")
            .map(::parseCertificateRegistration)
            .sortedWith(compareByDescending { it.ngayDk.orEmpty() })
        return CertificateRegistrations(
            items = items,
            tenNhhk = data.firstStr("ten_nhhk_gcn", "ten_NHHK"),
            nhhk = data.get("NHHK"),
            showDonViXuLy = data.flag("show_don_vi_xu_ly")
        )
    }

    private fun parseCertificateRegistration(item: JsonObject): CertificateRegistration =
        CertificateRegistration(
            idGiayCn = item.firstStr("id_GiayCN"),
            idGiayCnRaw = item.get("id_GiayCN"),
            idGiayCnSv = item.firstStr("id_GiayCN_SV", "id"),
            tenGiayCn = item.firstStr("ten_GiayCN", "ten"),
            lyDo = item.str("ly_do_dk_gcn"),
            filename = item.str("filename"),
            filenameMinhChung = item.str("filename_minh_chung"),
            fileMinhChung = item.str("file_minh_chung"),
            filenameThongTin = item.str("filename_thong_tin"),
            fileThongTin = item.str("file_thong_tin"),
            filenameThanhToan = item.str("filename_thanh_toan"),
            fileThanhToan = item.str("file_thanh_toan"),
            dsTienDo = item.arr("ds_tien_do").map(::parseCertificateProgress),
            ngayDk = item.str("ngaydk"),
            ngayCap = item.str("ngay_cap"),
            trangThai = item.firstInt("trangthai") ?: 0,
            soGcn = item.firstStr("so_gcn"),
            trangThaiXuLy = item.str("trang_thai_xu_ly"),
            phanHoi = item.str("phanhoi"),
            dsPhanHoi = item.arr("ds_phan_hoi").map(::parseCertificateFeedback),
            soTienDeNghi = item.firstDouble("so_tien_de_nghi"),
            soTienThanhToan = item.firstDouble("so_tien_thanh_toan"),
            fileDuyet = item.str("file_duyet"),
            filenameDuyet = item.str("filename_duyet"),
            dsThongTinBoSung = item.arr("ds_thong_tin_bo_sung")
                .map(::parseCertificateExtraInfo)
                .sortedBy { it.order ?: Int.MAX_VALUE },
            tuHocKy = item.str("tu_hoc_ky"),
            denHocKy = item.str("den_hoc_ky"),
            soLuongBangDiem = item.firstInt("so_luong_bang_diem"),
            loaiGcn = item.firstInt("loai_gcn"),
            nganHang = item.str("ngan_hang"),
            chiNhanh = item.str("chi_nhanh"),
            soTaiKhoan = item.str("so_tai_khoan"),
            tenChuTaiKhoan = item.str("ten_chu_tai_khoan"),
            lePhi = item.firstDouble("le_phi")
        )

    private fun parseCertificateProgress(item: JsonObject): CertificateProgress = CertificateProgress(
        tenDonVi = item.firstStr("ten_don_vi"),
        userXuLy = item.firstStr("user_xu_ly", "nguoi_xu_ly"),
        ngayXuLy = item.str("ngay_xu_ly"),
        trangThaiXuLy = item.str("trang_thai_xu_ly"),
        maTrangThai = item.firstInt("ma_trang_thai_xu_ly"),
        isMute = item.flag("is_mute")
    )

    private fun parseCertificateFeedback(item: JsonObject): CertificateFeedback = CertificateFeedback(
        tenDonVi = item.firstStr("ten_don_vi"),
        ghiChu = item.str("ghi_chu")
    )

    /**
     * `sms/w-savesvdkgcn`: thành công khi `code 200` và `data.ds_XuLyCN` là mảng; `code 500` trả
     * message lỗi; `code 200` thiếu danh sách coi như không lưu được (giống web không báo thành công).
     */
    fun parseCertificateSaveResult(body: JsonElement?): CertificateSaveResult {
        val root = body.asObjectOrNull()
            ?: return CertificateSaveResult(
                success = false,
                error = "Portal không trả về kết quả đăng ký giấy chứng nhận."
            )
        val code = root.get("code").lenientInt()
        val message = root.str("message")?.takeIf { it.isNotBlank() }
        val data = root.obj("data")
        val itemsEl = data?.get("ds_XuLyCN")?.takeIf { it.isJsonArray }
        val items = itemsEl?.asJsonArray?.mapNotNull { el ->
            if (el.isJsonObject) parseCertificateRegistration(el.asJsonObject) else null
        }?.sortedWith(compareByDescending { it.ngayDk.orEmpty() })
        return when {
            code == 200 && items != null -> CertificateSaveResult(
                success = true,
                message = message ?: "Đã lưu đăng ký giấy chứng nhận.",
                items = items
            )
            code == 500 -> CertificateSaveResult(
                success = false,
                error = message ?: "Không lưu được đăng ký giấy chứng nhận. Vui lòng kiểm tra lại thông tin."
            )
            code == 200 -> CertificateSaveResult(
                success = false,
                error = "Portal không trả về danh sách sau khi lưu. Vui lòng tải lại để kiểm tra."
            )
            else -> CertificateSaveResult(
                success = false,
                error = message ?: "Không lưu được đăng ký giấy chứng nhận."
            )
        }
    }

    fun parseCertificateActionResult(body: JsonElement?): CertificateActionResult {
        val root = body.asObjectOrNull()
            ?: return CertificateActionResult(false, error = "Portal không trả về kết quả xoá đăng ký.")
        val code = root.get("code").lenientInt()
        val message = root.str("message")?.takeIf { it.isNotBlank() }
        return if (code == 200) {
            CertificateActionResult(
                success = true,
                message = message ?: "Đã xoá đăng ký giấy chứng nhận."
            )
        } else {
            CertificateActionResult(
                success = false,
                error = message ?: "Không xoá được đăng ký. Vui lòng kiểm tra lại."
            )
        }
    }

    fun parseCertificateGuide(body: JsonElement?): CertificateGuide {
        val root = body.asObjectOrNull() ?: return CertificateGuide()
        val data = root.obj("data") ?: root
        val url = data.firstStr("URLFile", "url_file", "url") ?: root.firstStr("URLFile", "url_file")
        val base64 = data.firstStr("FileBase64", "file_base64") ?: root.firstStr("FileBase64", "file_base64")
        val filename = url?.substringAfterLast('/')?.substringBefore('?')?.takeIf { it.isNotBlank() }
        val hasFile = root.flag("isCoFile") || data.flag("isCoFile") ||
            !url.isNullOrBlank() || !base64.isNullOrBlank()
        return CertificateGuide(
            hasFile = hasFile,
            url = url?.takeIf { it.isNotBlank() },
            base64 = base64?.takeIf { it.isNotBlank() },
            filename = filename
        )
    }

    // ------------------------- Chương trình đào tạo -------------------------

    fun parseCurriculumOptions(body: JsonElement?): List<CurriculumOption> {
        val items = when {
            body?.isJsonArray == true -> body.asJsonArray.mapNotNull { it.asObjectOrNull() }
            else -> {
                val root = body.asObjectOrNull()
                root?.arr("data").orEmpty().ifEmpty { root?.arr("ds_chuong_trinh_dao_tao").orEmpty() }
            }
        }
        return items.mapNotNull { item ->
            val value = item.firstStr("gia_tri", "ma_chuong_trinh", "ma_ctdt", "id")
                ?: return@mapNotNull null
            CurriculumOption(
                value = value,
                label = item.firstStr("mieu_ta", "ten_chuong_trinh", "ten_ctdt", "ten")
                    ?: "Chương trình $value",
                isDefault = item.flag("is_mac_dinh"),
                rawValue = item.get("gia_tri")?.takeUnless { it.isJsonNull }
            )
        }
    }

    fun parseCurriculum(body: JsonElement?): CurriculumData {
        val data = body.asObjectOrNull()?.obj("data") ?: return CurriculumData()
        val termsRaw = data.arr("ds_CTDT_hocky").ifEmpty { data.arr("ds_CTDT_hocky_n2") }
        val terms = termsRaw.map { term ->
            CurriculumTerm(
                tenHocKy = term.firstStr("ten_hoc_ky", "ten_hk", "hoc_ky"),
                subjects = term.arr("ds_CTDT_mon_hoc").map { subject ->
                    CurriculumSubject(
                        maMon = subject.firstStr("ma_mon", "ma_mon_hoc"),
                        tenMon = subject.firstStr("ten_mon", "ten_mon_hoc"),
                        tenMonEg = subject.firstStr("ten_mon_eg", "ten_mon_hoc_eg"),
                        maChuyenNganh = subject.firstStr("ma_chnganh", "ma_chuyen_nganh"),
                        monCotLoi = subject.firstStr("mon_cot_loi"),
                        soTinChi = subject.firstStr("so_tin_chi", "so_tc"),
                        soTinChiHp = subject.firstStr("so_tin_chi_hp"),
                        monBatBuoc = subject.firstStr("mon_bat_buoc"),
                        monDaHoc = subject.firstStr("mon_da_hoc"),
                        raw = subject
                    )
                }
            )
        }
        val majors = data.arr("ds_nganh_sinh_vien").mapNotNull { item ->
            val value = item.firstStr("ma_nganh", "ma_chuyen_nganh") ?: return@mapNotNull null
            CurriculumOption(
                value = value,
                label = item.firstStr("ten_nganh", "ten_chuyen_nganh") ?: value
            )
        }
        return CurriculumData(
            title = data.firstStr("ten_chuong_trinh", "ten_ctdt", "ten_nganh"),
            terms = terms,
            majors = majors
        )
    }

    fun parsePrerequisiteTypes(body: JsonElement?): List<CurriculumOption> {
        val items = when {
            body?.isJsonArray == true -> body.asJsonArray.mapNotNull { it.asObjectOrNull() }
            else -> body.asObjectOrNull()?.arr("data").orEmpty()
        }
        return items.mapNotNull { item ->
            val value = item.firstStr("gia_tri", "ma_loai", "id") ?: return@mapNotNull null
            CurriculumOption(
                value = value,
                label = item.firstStr("mieu_ta", "ten_loai", "ten") ?: "Loại $value",
                isDefault = item.flag("is_mac_dinh"),
                rawValue = item.get("gia_tri")?.takeUnless { it.isJsonNull }
            )
        }
    }

    fun parsePrerequisites(body: JsonElement?): PrerequisiteData {
        val data = body.asObjectOrNull()?.obj("data") ?: return PrerequisiteData()
        val subjects = data.arr("ds_mon_tien_quyet").map { item ->
            PrerequisiteSubject(
                maMonDangKy = item.firstStr("ma_mon_dang_ky"),
                tenMonDangKy = item.firstStr("ten_mon_dang_ky"),
                tenMonDangKyEg = item.firstStr("ten_mon_dang_ky_eg"),
                maMonYeuCau = item.firstStr("ma_mon_yeu_cau"),
                tenMonYeuCau = item.firstStr("ten_mon_yeu_cau"),
                tenMonYeuCauEg = item.firstStr("ten_mon_yeu_cau_eg"),
                heDaoTao = item.firstStr("he_dao_tao"),
                nganh = item.firstStr("nganh"),
                khoi = item.firstStr("khoi")
            )
        }
        return PrerequisiteData(
            subjects = subjects,
            total = data.firstInt("total_items") ?: subjects.size
        )
    }

    // ------------------------- Ký túc xá -------------------------

    fun parseKtxCheckRegistration(body: JsonElement?): KtxCheckRegistration {
        val root = body.asObjectOrNull()
        val data = root?.obj("data")
        return KtxCheckRegistration(
            isRegistered = data?.flag("is_dang_luu_tru") ?: false,
            isOriginalRoom = data?.flag("is_dang_ky_nguyen_phong") ?: false,
            canRegisterWithoutDate = data?.flag("is_mo_dang_ky_khong_theo_ngay") ?: false,
            errorMessage = data?.str("mesError")?.takeIf { it.isNotBlank() }
        )
    }

    fun parseKtxRooms(body: JsonElement?): KtxRoomsResponse {
        val data = body.asObjectOrNull()?.obj("data") ?: return KtxRoomsResponse()
        val isDhhn = data.flag("is_DHHN")
        val roomsDhhn = if (isDhhn) {
            data.arr("ds_day_phong_ktx_DHHN").map(::parseKtxRoomBlock)
        } else {
            emptyList()
        }
        val roomsNormal = if (!isDhhn) {
            data.arr("ds_day_phong_ktx").map(::parseKtxRoomBlock)
        } else {
            emptyList()
        }
        return KtxRoomsResponse(
            isDhhn = isDhhn,
            rooms = if (isDhhn) roomsDhhn else roomsNormal
        )
    }

    private fun parseKtxRoomBlock(item: JsonObject): KtxRoomBlock = KtxRoomBlock(
        maDay = item.firstStr("ma_day_ktx", "ma_day"),
        tangPhong = item.firstStr("tang_phong"),
        rooms = item.arr("ds_phong").map { room ->
            KtxRoom(
                maPhong = room.firstStr("ma_phong_ktx", "ma_phong"),
                tenChatLuong = room.firstStr("ten_chat_luong_phong"),
                soCho = room.firstInt("so_cho"),
                raw = room
            )
        }
    )

    fun parseKtxRegisteredList(body: JsonElement?): List<KtxRegistration> {
        val data = body.asObjectOrNull()?.obj("data") ?: return emptyList()
        return data.arr("ds_don_dang_ky").map { item ->
            KtxRegistration(
                maDon = item.firstStr("id_don_ktx", "ma_don", "id"),
                maSv = item.firstStr("ma_sv", "ma_sv_dt"),
                hoTen = item.firstStr("ho_ten_dt", "ho_ten", "ten_sinh_vien"),
                maDay = item.firstStr("ma_day_ktx", "ma_day"),
                maPhong = item.firstStr("ma_phong_ktx", "ma_phong"),
                tangPhong = item.firstStr("tang_phong_ktx", "tang_phong"),
                tuNgay = item.firstStr("tu_ngay_lt", "tu_ngay"),
                denNgay = item.firstStr("den_ngay_lt", "den_ngay"),
                ngayDangKy = item.firstStr("ngay_don_ktx", "ngay_dang_ky"),
                trangThai = item.firstInt("trang_thai"),
                trangThaiDon = item.firstStr("trang_thai_don", "trang_thai_text"),
                ghiChuHuyDon = item.firstStr("ghi_chu_huy_don", "ly_do_huy"),
                isHieuChinh = item.flag("is_hieu_chinh"),
                raw = item
            )
        }
    }

    fun parseKtxSubmitResult(body: JsonElement?): KtxSubmitResult {
        val root = body.asObjectOrNull()
            ?: return KtxSubmitResult(success = false, error = "Portal không trả về kết quả.")
        val code = root.get("code").lenientInt()
        val message = root.str("message")?.takeIf { it.isNotBlank() }
        return if (code == 200) {
            KtxSubmitResult(success = true, message = message ?: "Đăng ký ký túc xá thành công.")
        } else {
            KtxSubmitResult(success = false, error = message ?: "Không đăng ký được ký túc xá.")
        }
    }

    // ------------------------- Hóa đơn: kết quả tải -------------------------

    fun parseViettelInvoice(body: JsonElement?): InvoiceDownload {
        val root = body.asObjectOrNull()
            ?: throw PortalException("Hóa đơn không có dữ liệu PDF.")
        val errorCode = root.str("errorCode")
        if (!errorCode.isNullOrBlank() && errorCode != "0") {
            val description = root.str("description").orEmpty()
            throw PortalException("Không tải được hóa đơn ($errorCode${if (description.isNotBlank()) ": $description" else ""}).")
        }
        val base64 = root.firstStr("fileToBytes")
            ?: root.obj("data")?.firstStr("fileToBytes", "file_to_bytes")
        val bytes = base64?.let(::decodeBase64Pdf)
            ?: throw PortalException("Hóa đơn không có dữ liệu PDF.")
        return InvoiceDownload.Pdf("hoa-don.pdf", bytes)
    }

    fun parseVnptInvoice(text: String): InvoiceDownload {
        val trimmed = text.trim()
        if (trimmed.startsWith("ERR:")) throw PortalException(trimmed.removePrefix("ERR:").trim().ifBlank { "Không tải được hóa đơn." })
        if (trimmed.startsWith("{")) {
            val message = runCatching { com.google.gson.JsonParser.parseString(trimmed) }.getOrNull()
                .asObjectOrNull()?.firstStr("message", "error", "description")
            throw PortalException(message ?: "Không tải được hóa đơn.")
        }
        val compact = trimmed.filterNot { it.isWhitespace() }.trim('"')
        val bytes = decodeBase64Pdf(compact) ?: throw PortalException("Hóa đơn không có dữ liệu PDF.")
        return InvoiceDownload.Pdf("hoa-don.pdf", bytes)
    }

    fun parseDreamsoftInvoice(body: JsonElement?): InvoiceDownload {
        val root = body.asObjectOrNull() ?: throw PortalException("Không tải được hóa đơn.")
        val status = root.firstInt("Status", "status")
        val message = root.firstStr("Message", "message").orEmpty()
        if (status != null && status != 200) {
            throw PortalException("Không tải được hóa đơn ($status${if (message.isNotBlank()) ": $message" else ""}).")
        }
        val dataObj = root.obj("Data") ?: root.obj("data")
        val base64 = dataObj?.firstStr("Html", "html")
            ?: root.firstStr("Data", "data")
        val bytes = base64?.let(::decodeBase64Pdf) ?: throw PortalException("Hóa đơn không có dữ liệu PDF.")
        return InvoiceDownload.Pdf("hoa-don.pdf", bytes)
    }

    fun parseWintechInvoice(body: JsonElement?): InvoiceDownload {
        val root = body.asObjectOrNull() ?: throw PortalException("Không tải được hóa đơn.")
        val errorCode = root.firstInt("ErrorCode", "errorCode")
        if (errorCode != null && errorCode != 0) {
            val message = root.firstStr("errorMessage", "ErrorMessage").orEmpty()
            throw PortalException("Không tải được hóa đơn ($errorCode${if (message.isNotBlank()) ": $message" else ""}).")
        }
        val url = root.obj("data")?.firstStr("link") ?: root.obj("Data")?.firstStr("link") ?: root.str("link")
        if (url.isNullOrBlank()) throw PortalException("Hóa đơn không có liên kết tải xuống.")
        return InvoiceDownload.OpenUrl(url)
    }

    // ------------------------- Điểm danh -------------------------

    fun parseAttendanceStatuses(body: JsonElement?): Map<Int, String> {
        val list = body.asObjectOrNull()?.obj("data")?.arr("ds_trang_thai_diem_danh").orEmpty()
        return list.mapNotNull { item ->
            val code = item.firstInt("ma_trang_thai") ?: return@mapNotNull null
            val name = item.firstStr("ten_trang_thai", "ten_trang_thai_eg") ?: return@mapNotNull null
            code to name
        }.toMap()
    }

    fun parseAttendance(body: JsonElement?, statuses: Map<Int, String> = emptyMap()): AttendanceData {
        val root = body.asObjectOrNull() ?: return AttendanceData()
        val dataEl = root.get("data")
        val items: List<AttendanceItem> = when {
            dataEl != null && dataEl.isJsonArray ->
                dataEl.asJsonArray.mapNotNull { el ->
                    el.takeIf { it.isJsonObject }?.asJsonObject?.let { parseAttendanceItem(it, statuses) }
                }
            dataEl != null && dataEl.isJsonObject -> {
                val data = dataEl.asJsonObject
                val list = data.arr("ds_diem_danh") + data.arr("ds_du_lieu_diem_danh") + data.arr("ds_lich_diem_danh")
                list.map { parseAttendanceItem(it, statuses) }
            }
            else -> emptyList()
        }
        val hidden = root.arr("ds_field_an")
            .filter { !it.flag("enable", true) }
            .mapNotNull { it.str("ten_field") }
            .toSet()
        return AttendanceData(
            items = items,
            isShowNgayDiemDanh = root.flag("is_show_ngay_diem_danh"),
            hiddenFields = hidden
        )
    }

    private fun parseAttendanceItem(item: JsonObject, statuses: Map<Int, String>): AttendanceItem {
        val status = item.firstInt("trangThaiDiemDanh", "trang_thai_diem_danh")
        return AttendanceItem(
            ngayHoc = item.firstStr("ngayHoc", "ngay_hoc"),
            maHocPhan = item.firstStr("maHocPhan", "ma_hoc_phan", "ma_mon"),
            tenHocPhan = item.firstStr("tenHocPhan", "ten_hoc_phan", "ten_mon"),
            phong = item.firstStr("phong", "ma_phong"),
            tietBd = item.firstInt("tietBD", "tiet_bd", "tiet_bat_dau"),
            soTiet = item.firstInt("soTiet", "so_tiet"),
            trangThaiDiemDanh = status,
            tenTrangThai = status?.let { statuses[it] },
            tenGiangVien = item.firstStr("tenGiangVien", "ten_giang_vien"),
            soDienThoai = item.firstStr("SDT", "sdt", "so_dien_thoai"),
            email = item.firstStr("email"),
            noiDungGd = item.firstStr("NoiDungGD", "noi_dung_gd", "noi_dung"),
            thoiGianDiemDanh = item.firstStr("thoi_gian_diem_danh", "thoiGianDiemDanh")
        )
    }

    // ------------------------- Rèn luyện sinh viên -------------------------

    fun parseTrainingSemesters(body: JsonElement?): List<Semester> {
        val data = body.asObjectOrNull()?.obj("data") ?: return emptyList()
        val list = listOf(
            "ds_hoc_ky", "ds_hoc_ki", "ds_hk", "ds_hoc_ky_dgrl", "ds_hoc_ky_danh_gia"
        ).firstOrNull { key -> data.has(key) && data.arr(key).isNotEmpty() }
            ?.let { data.arr(it) }
            .orEmpty()
        return list.mapNotNull { item ->
            val hocKy = item.firstStr("hoc_ky", "nhhk") ?: return@mapNotNull null
            val ten = item.firstStr("ten_hoc_ky", "ten_hk")?.takeIf { it.isNotBlank() } ?: "Học kỳ $hocKy"
            Semester(hocKy = hocKy, tenHocKy = ten, rawHocKy = item.get("hoc_ky") ?: item.get("nhhk"))
        }
    }

    fun parseTrainingEvaluation(body: JsonElement?): TrainingEvaluation? {
        val data = body.asObjectOrNull()?.obj("data") ?: return null
        if (!data.has("ds_nhom_cau_hoi") && !data.has("is_ReadOnly") && !data.has("is_read_only")) return null
        val groups = data.arr("ds_nhom_cau_hoi").mapIndexed { gIndex, group ->
            val questions = group.arr("ds_cau_hoi").mapIndexed { qIndex, q ->
                TrainingQuestion(
                    key = "g$gIndex-q$qIndex",
                    idCauHoi = q.firstStr("id_cau_hoi"),
                    soThuTu = q.firstStr("so_thu_tu"),
                    noiDung = q.firstStr("noi_dung"),
                    diemToiDa = q.firstDouble("diem_toi_da"),
                    diemTuDanhGia = q.firstDouble("diem_tu_danh_gia"),
                    diemCvht = q.firstDouble("diem_cvht"),
                    diemKhoa = q.firstDouble("diem_khoa"),
                    diemTruong = q.firstDouble("diem_truong"),
                    khongCanMinhChung = q.flag("khong_can_minh_chung"),
                    dsDiemCong = q.stringList("ds_diem_cong"),
                    dsDiemTru = q.stringList("ds_diem_tru")
                )
            }
            TrainingGroup(
                key = "g$gIndex",
                sttGroup = group.firstStr("stt_group_nhom", "stt_group"),
                soThuTu = group.firstStr("so_thu_tu"),
                noiDung = group.firstStr("noi_dung", "ten_nhom", "ten_nhom_cau_hoi"),
                tongDiemToiDa = group.firstDouble("tong_diem_toi_da"),
                tongDiemTuDanhGia = group.firstDouble("tong_diem_tu_danh_gia"),
                tongDiemCvht = group.firstDouble("tong_diem_cvht"),
                tongDiemKhoa = group.firstDouble("tong_diem_khoa"),
                tongDiemTruong = group.firstDouble("tong_diem_truong"),
                questions = questions
            )
        }
        val readOnly = data.flag("is_ReadOnly") || data.flag("is_read_only")
        val columns = data.arr("ds_cot_diem_khong_hieu_chinh")
        val editable = if (columns.isEmpty()) {
            setOf("diem_tu_danh_gia")
        } else {
            columns
                .filter { it.flag("visible", true) && it.flag("enable", false) }
                .mapNotNull { it.str("ten_field")?.lowercase() }
                .toSet()
        }
        return TrainingEvaluation(
            raw = data,
            groups = groups,
            diemRenLuyen = data.firstDouble("diem_ren_luyen"),
            xepLoaiRenLuyen = data.firstStr("xep_loai_ren_luyen"),
            ghiChuSv = data.str("ghi_chu_sv").orEmpty(),
            idKetQuaDgrl = data.firstStr("id_ket_qua_dgrl"),
            isReadOnly = readOnly,
            isUploadFileMinhChung = data.flag("is_up_load_file_minh_chung") || data.flag("is_upload_file_minh_chung"),
            editableFields = editable
        )
    }

    /** Dựng lại object gửi `sms/w-luuketquadgrl` từ bản gốc, cập nhật điểm tự đánh giá + ghi chú. */
    fun buildTrainingSaveBody(
        evaluation: TrainingEvaluation,
        scoreInputs: Map<String, String>,
        ghiChuSv: String
    ): JsonObject {
        val raw = evaluation.raw.deepCopy()
        raw.addProperty("ghi_chu_sv", ghiChuSv)
        val groupsEl = raw.get("ds_nhom_cau_hoi")
        if (groupsEl != null && groupsEl.isJsonArray) {
            groupsEl.asJsonArray.forEachIndexed { gIndex, groupEl ->
                if (!groupEl.isJsonObject) return@forEachIndexed
                val questionsEl = groupEl.asJsonObject.get("ds_cau_hoi")
                if (questionsEl == null || !questionsEl.isJsonArray) return@forEachIndexed
                questionsEl.asJsonArray.forEachIndexed { qIndex, questionEl ->
                    if (!questionEl.isJsonObject) return@forEachIndexed
                    val key = "g$gIndex-q$qIndex"
                    val model = evaluation.groups.getOrNull(gIndex)?.questions?.getOrNull(qIndex)
                    if (model == null || !scoreInputs.containsKey(key)) return@forEachIndexed
                    val text = scoreInputs[key].orEmpty().trim()
                    val value = text.toDoubleOrNull()
                    val qObj = questionEl.asJsonObject
                    if (value != null) {
                        qObj.addProperty("diem_tu_danh_gia", value)
                    } else if (text.isEmpty()) {
                        qObj.addProperty("diem_tu_danh_gia", 0)
                    }
                }
            }
        }
        return raw
    }

    // ------------------------- Kết quả tốt nghiệp -------------------------

    fun parseGraduationResult(body: JsonElement?, isGraduation: Boolean): GraduationResult {
        val root = body.asObjectOrNull() ?: return GraduationResult(isGraduation = isGraduation)
        val data = root.obj("data") ?: return GraduationResult(
            isGraduation = isGraduation,
            thongBao = root.str("thong_bao") ?: root.str("message")
        )
        val monChuaDat = data.arr("ds_mon_hoc_chua_dat").map { item ->
            GraduationSubject(
                maMon = item.firstStr("ma_mon", "ma_mon_hoc"),
                tenMon = item.firstStr("ten_mon", "ten_mon_hoc", "ten_mon_hoc_eg"),
                tenMonEg = item.firstStr("ten_mon_eg"),
                soTinChi = item.firstStr("so_tin_chi", "so_tc"),
                diemThi = jsonText(item.get("diem_thi") ?: item.get("diem")),
                hocKy = item.firstStr("hoc_ky"),
                groupData = item.firstStr("group_data"),
                raw = item
            )
        }
        return GraduationResult(
            isGraduation = isGraduation,
            thongBao = data.firstStr("thong_bao") ?: root.firstStr("thong_bao"),
            monChuaDat = monChuaDat,
            hoSoConThieu = itemNames(data.rawArr("ds_ho_so_sinh_vien_con_thieu")),
            hoSoDaNop = itemNames(data.rawArr("ds_ho_so_sinh_vien_da_nop")),
            nhomTuChon = itemNames(data.rawArr("ds_nhom_tu_chon")),
            diemDieuKien = jsonText(data.get("diem_dieu_kien")),
            tinChiDieuKien = data.firstDouble("tin_chi_dieu_kien"),
            diemTrungBinh = data.firstDouble("diem_trung_binh"),
            ketQua = jsonText(data.get("ket_qua")),
            xepLoai = jsonText(data.get("xep_loai")),
            nganh = data.firstStr("nganh", "ten_nganh"),
            khoaHoc = data.firstStr("khoa_hoc", "ten_khoa_hoc"),
            maHe = data.firstStr("ma_he"),
            tenHe = data.firstStr("ten_he", "ten_he_eg"),
            maLop = data.firstStr("ma_lop"),
            tenLop = data.firstStr("ten_lop", "ten_lop_eg"),
            ngayXet = data.firstStr("ngay_xet"),
            tinChiTongCong = data.firstDouble("tin_chi_tong_cong")
        )
    }

    // ------------------------- Đăng ký môn nguyện vọng -------------------------

    fun parseWishCatalog(body: JsonElement?): WishCatalog {
        val root = body.asObjectOrNull() ?: return WishCatalog()
        val data = root.obj("data")
        val subjects = data?.arr("ds_mon_hoc").orEmpty().mapNotNull { item ->
            val maMon = item.firstStr("ma_mon", "ma_mon_hoc", "ma") ?: return@mapNotNull null
            WishSubject(
                maMon = maMon,
                tenMon = item.firstStr("ten", "ten_mon", "ten_mon_hoc"),
                tenMonEg = item.firstStr("ten_eg", "ten_mon_eg")
            )
        }.sortedBy { it.tenMon.orEmpty().lowercase() }
        val groups = data?.arr("ds_nhom_to").orEmpty().mapNotNull { item ->
            val idEl = item.get("id_to_hoc")?.takeUnless { it.isJsonNull }
            val idText = idEl?.primitiveText()?.trim().orEmpty()
            val maMon = item.firstStr("ma_mon", "ma_mon_hoc")
            if (idText.isEmpty() && maMon == null) return@mapNotNull null
            WishGroup(
                idToHoc = idEl,
                idToHocText = idText,
                nhomTo = item.firstStr("nhom_to"),
                maMon = maMon,
                isCtdt = item.flag("is_ctdt", true)
            )
        }
        val timeSlots = root.rawArr("danh_sach_tiet_hoc").mapNotNull { el ->
            when {
                el.isJsonPrimitive -> el.asJsonPrimitive.asString.trim().takeIf { it.isNotEmpty() }
                el.isJsonObject -> {
                    val obj = el.asJsonObject
                    obj.firstStr("ten", "mo_ta", "ten_ca", "ca")
                        ?: listOfNotNull(
                            obj.firstStr("thu")?.let { "Thứ $it" },
                            obj.firstStr("tiet_bd", "tiet_bat_dau")?.let { "Tiết $it" }
                        ).takeIf { it.isNotEmpty() }?.joinToString(" - ")
                }
                else -> null
            }
        }
        return WishCatalog(
            isShowTime = root.flag("is_show_thoi_gian"),
            isBbChonNhomTo = root.flag("is_bb_chon_nhomto"),
            timeSlots = timeSlots,
            subjects = subjects,
            groups = groups
        )
    }

    fun parseWishRegistered(body: JsonElement?): WishRegisteredData {
        val root = body.asObjectOrNull() ?: return WishRegisteredData()
        val data = root.obj("data")
        val items = data?.arr("ds_mon_nguyen_vong_dk").orEmpty().map { item ->
            val hasDeleteFlag = item.has("is_cho_phep_xoa") && !item.get("is_cho_phep_xoa").isJsonNull
            WishRegisteredItem(
                idMonNguyenVong = item.firstStr("id_mon_nguyen_vong"),
                maMon = item.firstStr("ma_mon_hoc", "ma_mon"),
                tenMon = item.firstStr("ten_mon_hoc", "ten_mon"),
                maNhom = item.firstStr("ma_nhom"),
                toTh = item.firstStr("to_th"),
                lyDo = item.firstStr("ly_do"),
                ngayYeuCau = item.firstStr("ngay_yeu_cau"),
                trangThaiXl = item.firstInt("trang_thai_xl"),
                tenTrangThaiXl = item.firstStr("ten_trang_thai_xl"),
                thu = item.firstInt("thu"),
                tietBd = item.firstInt("tiet_bd"),
                hocKy = item.firstStr("hoc_ky"),
                isChoPhepXoa = if (hasDeleteFlag) item.flag("is_cho_phep_xoa") else true
            )
        }
        return WishRegisteredData(
            isTrongThoiGianDangKy = data?.flag("is_trong_thoi_gian_dang_ky") ?: false,
            isChiDkMh = data?.flag("is_chi_dk_mh") ?: false,
            isKiemTraCtdt = data?.flag("is_kiem_tra_ctdt") ?: false,
            items = items
        )
    }

    // ------------------------- Phiếu nộp tiền -------------------------

    fun parsePaymentReceipts(body: JsonElement?): List<PaymentReceipt> {
        val root = body.asObjectOrNull() ?: return emptyList()
        val items = root.obj("data")?.arr("ds_phieu_nop_tien")
            ?: root.arr("ds_phieu_nop_tien")
        return items.map { item ->
            PaymentReceipt(
                idPhieuBao = item.firstStr("id_phieu_bao", "id"),
                hocKy = item.firstStr("hoc_ky"),
                soChungTu = item.firstStr("so_chung_tu"),
                ngayThuChi = item.firstStr("ngay_thu_chi"),
                tienPhieuThu = item.firstDouble("tien_phieu_thu"),
                soPhieuBao = item.firstStr("so_phieu_bao"),
                phaiThu = item.firstDouble("phai_thu")
            )
        }
    }

    /** Lấy PDF base64 từ response in phiếu nộp tiền. */
    fun parsePdfBase64(body: JsonElement?): ByteArray? {
        val root = body.asObjectOrNull() ?: return null
        val data = root.get("data") ?: return null
        val text = when {
            data.isJsonPrimitive -> data.asJsonPrimitive.asString
            data.isJsonObject -> data.asJsonObject.firstStr("file", "base64", "data", "content")
            else -> null
        }?.trim().orEmpty()
        if (text.isEmpty()) return null
        return decodeBase64Pdf(stripBase64Prefix(text).orEmpty())
    }

    // ------------------------- Gửi ý kiến -------------------------

    fun parseFeedbackCategories(body: JsonElement?): List<FeedbackCategory> {
        val root = body.asObjectOrNull() ?: return emptyList()
        val items = root.obj("data")?.arr("ds_phan_loai") ?: root.arr("ds_phan_loai")
        return items.mapNotNull { item ->
            val id = item.firstStr("id") ?: return@mapNotNull null
            FeedbackCategory(
                id = id,
                name = item.firstStr("ten_phan_loai", "ten") ?: "Phân loại $id"
            )
        }
    }

    fun parseFeedbackList(body: JsonElement?): List<FeedbackItem> {
        val root = body.asObjectOrNull() ?: return emptyList()
        val items = root.obj("data")?.arr("ds_y_kien") ?: root.arr("ds_y_kien")
        return items.map { item ->
            FeedbackItem(
                id = item.firstStr("id"),
                chuDe = item.firstStr("chu_de"),
                noiDung = item.firstStr("noi_dung"),
                noiDungTraLoi = item.firstStr("noi_dung_tra_loi"),
                ngayGui = item.firstStr("ngay_gui"),
                ngayTraLoi = item.firstStr("ngay_tra_loi"),
                tenNguoiGui = item.firstStr("ten_nguoi_gui"),
                isDaDocUser = item.flag("is_da_doc_user")
            )
        }.sortedByDescending { it.ngayGui.orEmpty() }
    }

    // ------------------------- BHYT sinh viên -------------------------

    fun parseHealthInsurance(body: JsonElement?, categoriesBody: JsonElement?): HealthInsurancePage {
        val root = body.asObjectOrNull()
        val dataEl = root?.get("data")
        val data = when {
            dataEl == null || dataEl.isJsonNull -> null
            dataEl.isJsonObject -> dataEl.asJsonObject
            dataEl.isJsonArray -> dataEl.asJsonArray.firstOrNull { it.isJsonObject }?.asJsonObject
            else -> null
        }
        val form = if (data == null) {
            HealthInsuranceForm()
        } else {
            val members = data.arr("ds_thong_tin_gd").map { item ->
                InsuranceMember(
                    idThongTinGd = item.firstStr("id_thong_tin_gd"),
                    idRaw = item.get("id_thong_tin_gd")?.takeUnless { it.isJsonNull },
                    soCmnd = item.firstStr("so_cmnd").orEmpty(),
                    hoTen = item.firstStr("ho_ten").orEmpty(),
                    ngaySinh = item.firstStr("ngay_sinh").orEmpty(),
                    phai = item.firstInt("phai"),
                    moiQuanHe = item.firstStr("moi_quan_he").orEmpty(),
                    soBhxh = item.firstStr("so_bhxh").orEmpty()
                )
            }
            HealthInsuranceForm(
                maBhyt = data.firstStr("ma_bhyt").orEmpty(),
                idBenhVien = data.firstStr("id_benh_vien").orEmpty().let { if (it == "0") "" else it },
                maHoGd = data.firstStr("ma_ho_gd").orEmpty(),
                soHoKhau = data.firstStr("so_ho_khau").orEmpty(),
                idMucBh = data.firstStr("id_muc_bh").orEmpty().let { if (it == "0") "" else it },
                members = members
            )
        }
        val catRoot = categoriesBody.asObjectOrNull()
        val catData = catRoot?.obj("data")
        val hospitals = catData?.arr("ds_benh_vien").orEmpty().mapNotNull { item ->
            val id = item.firstStr("id_benh_vien", "id") ?: return@mapNotNull null
            InsuranceOption(id, item.firstStr("ten_benh_vien", "ten") ?: id)
        }
        val levels = catData?.arr("ds_muc_bh").orEmpty().mapNotNull { item ->
            val id = item.firstStr("id_muc_bh", "id") ?: return@mapNotNull null
            InsuranceOption(id, item.firstStr("ten_muc_bh", "ten") ?: id)
        }
        return HealthInsurancePage(form = form, hospitals = hospitals, levels = levels)
    }

    fun buildHealthInsuranceSaveBody(form: HealthInsuranceForm): JsonObject {
        val members = JsonArray()
        form.members.forEach { member ->
            val cmnd = member.soCmnd.trim()
            val hoTen = member.hoTen.trim()
            if (cmnd.isEmpty() || hoTen.isEmpty()) return@forEach
            val obj = JsonObject()
            val idEl = member.idRaw?.takeUnless { it.isJsonNull }
                ?: JsonPrimitive(member.idThongTinGd.orEmpty())
            obj.add("id_thong_tin_gd", idEl)
            obj.addProperty("so_cmnd", cmnd)
            obj.addProperty("ho_ten", hoTen)
            obj.addProperty("ngay_sinh", member.ngaySinh.trim())
            if (member.phai != null) obj.addProperty("phai", member.phai) else obj.add("phai", com.google.gson.JsonNull.INSTANCE)
            obj.addProperty("moi_quan_he", member.moiQuanHe.trim())
            obj.addProperty("so_bhxh", member.soBhxh.trim())
            members.add(obj)
        }
        return jsonObject(
            "ma_bhyt" to form.maBhyt.trim(),
            "id_benh_vien" to form.idBenhVien.trim(),
            "ma_ho_gd" to form.maHoGd.trim(),
            "so_ho_khau" to form.soHoKhau.trim(),
            "id_muc_bh" to form.idMucBh.trim(),
            "ds_thong_tin_gd" to members
        )
    }

    // ------------------------- Lý lịch sinh viên -------------------------

    fun parseStudentProfile(body: JsonElement?): StudentProfile {
        val root = body.asObjectOrNull()
        val data = root?.obj("data") ?: return StudentProfile()
        val sv = data.obj("thong_tin_sinh_vien") ?: return StudentProfile()

        val fields = LinkedHashMap<String, String>()
        val rawFields = LinkedHashMap<String, JsonElement>()
        for (spec in PROFILE_FIELDS) {
            val el = sv.get(spec.key)
            if (el != null && !el.isJsonNull) {
                rawFields[spec.key] = el.deepCopy()
                fields[spec.key] = jsonText(el).orEmpty()
            }
        }

        fun ruleSet(name: String): Set<String> {
            val result = LinkedHashSet<String>()
            data.arr(name).forEach { rule ->
                if (!rule.flag("enable")) {
                    rule.firstStr("ten_field")?.let { result += it }
                }
            }
            return result
        }

        val notes = LinkedHashMap<String, String>()
        data.arr("ds_field_ghi_chu").forEach { rule ->
            val field = rule.firstStr("ten_field") ?: return@forEach
            val note = rule.firstStr("GhiChu", "ghi_chu")
            if (!note.isNullOrBlank()) notes[field] = note
        }

        val outOfTime = data.flag("is_trong_thoi_gian_nhap_ly_lich", true).not()
        val notice = data.firstStr("thong_bao_ngoai_thoi_gian")
        return StudentProfile(
            maSinhVien = sv.firstStr("ma_sinh_vien", "ma_sv"),
            fields = fields,
            rawFields = rawFields,
            isInPeriod = !outOfTime && notice.isNullOrBlank(),
            notice = notice,
            isNhapHoc = data.flag("is_nhap_hoc"),
            thongTinNhapHoc = data.get("thong_tin_nhap_hoc")?.takeUnless { it.isJsonNull }?.deepCopy(),
            image = sv.firstStr("image"),
            imageCCCD = sv.firstStr("imageCCCD"),
            soTienChuyenKhoan = data.firstDouble("so_tien_da_thanh_toan", "so_tien_chuyen_khoan")
                ?: sv.firstDouble("so_tien_da_thanh_toan", "so_tien_chuyen_khoan"),
            readOnlyFields = ruleSet("ds_field_khong_hieu_chinh"),
            requiredFields = ruleSet("ds_field_bat_buoc"),
            hiddenFields = ruleSet("ds_field_khong_hien_thi"),
            lockedWhenFilledFields = ruleSet("ds_field_khong_hieu_chinh_khi_da_luu"),
            notes = notes
        )
    }

    fun buildProfileSaveBody(
        profile: StudentProfile,
        values: Map<String, String>,
        maSinhVien: String?
    ): JsonObject {
        val obj = JsonObject()
        obj.addProperty("is_save_all", true)
        obj.addProperty("ma_sinh_vien", maSinhVien?.takeIf { it.isNotBlank() } ?: profile.maSinhVien.orEmpty())
        obj.addProperty("image", stripBase64Prefix(profile.image).orEmpty())
        obj.addProperty("imageCCCD", stripBase64Prefix(profile.imageCCCD).orEmpty())
        obj.addProperty("so_tien_chuyen_khoan", profile.soTienChuyenKhoan ?: 0)
        if (profile.isNhapHoc && profile.thongTinNhapHoc != null) {
            obj.add("thong_tin_nhap_hoc", profile.thongTinNhapHoc.deepCopy())
        } else {
            obj.add("thong_tin_nhap_hoc", com.google.gson.JsonNull.INSTANCE)
        }

        val booleanKeys = setOf(
            "is_doan_vien", "is_dang_vien", "is_khac", "is_dt_dv_da_hoc",
            "is_mat_cha", "is_mat_me", "da_co_nghe", "dang_hoc"
        )
        val zeroAsNullKeys = setOf("id_quoc_tich", "id_dan_toc", "id_ton_giao")
        for (spec in PROFILE_FIELDS) {
            val key = spec.key
            // Không gửi mã tỉnh/thành, quận/huyện (chỉ gửi id_phuong_xa_*).
            if (key.startsWith("id_thanh_pho_") || key.startsWith("id_quan_huyen_")) continue
            val original = profile.fields[key].orEmpty()
            val current = values[key] ?: original
            val raw = profile.rawFields[key]
            if (key in zeroAsNullKeys && current.trim() in setOf("", "0")) {
                obj.add(key, com.google.gson.JsonNull.INSTANCE)
                continue
            }
            if (current == original && raw != null) {
                obj.add(key, raw.deepCopy())
                continue
            }
            var value = current
            if (key == "ngay_nhap_hoc") {
                value = formatProfileSubmitDate(value)
            }
            val rawPrimitive = raw?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
            val lowered = value.trim().lowercase()
            when {
                rawPrimitive?.isNumber == true -> {
                    val number = value.trim().toDoubleOrNull()
                    if (number != null) obj.addProperty(key, number) else obj.addProperty(key, value)
                }
                key in booleanKeys && (rawPrimitive?.isBoolean == true || lowered in setOf("", "true", "false")) -> {
                    val b = lowered in setOf("true", "1", "có", "co", "yes")
                    obj.addProperty(key, b)
                }
                else -> obj.addProperty(key, value)
            }
        }
        return obj
    }

    // ------------------------- Khảo sát đánh giá -------------------------

    fun parseSurveyForms(body: JsonElement?): List<SurveyForm> {
        val root = body.asObjectOrNull() ?: return emptyList()
        val data = root.obj("data") ?: return emptyList()
        val rawForms = data.arr("ds_form_danh_gia") + data.arr("ds_form_chon_doi_tuong")
        val forms = LinkedHashMap<String, SurveyForm>()
        for (formObj in rawForms) {
            val idForm = formObj.firstStr("id_form_danh_gia") ?: continue
            val targets = formObj.arr("ds_doi_tuong").mapNotNull { item ->
                val idTarget = item.firstStr("id_ds_doi_tuong") ?: return@mapNotNull null
                SurveyTarget(
                    idDsDoiTuong = idTarget,
                    maDoiTuong = item.firstStr("ma_doi_tuong"),
                    tenDoiTuong = item.firstStr("ten_doi_tuong"),
                    tenBoSung = item.firstStr("ten_bo_sung"),
                    ngayBatDau = item.firstStr("ngay_bat_dau"),
                    ngayKetThuc = item.firstStr("ngay_ket_thuc"),
                    isTraLoi = item.flag("is_tra_loi"),
                    isTuChon = item.flag("is_tu_chon"),
                    ghiChu = item.firstStr("ghi_chu"),
                    hocKy = item.firstStr("hoc_ky")
                )
            }
            val form = SurveyForm(
                idFormDanhGia = idForm,
                maFormDanhGia = formObj.firstStr("ma_form_danh_gia"),
                tenFormDanhGia = formObj.firstStr("ten_form_danh_gia"),
                targets = targets
            )
            val existing = forms[idForm]
            forms[idForm] = if (existing == null) {
                form
            } else {
                existing.copy(
                    targets = (existing.targets + targets).distinctBy { it.idDsDoiTuong to it.isTuChon }
                )
            }
        }
        return forms.values.toList()
    }

    fun parseSurveyDetail(body: JsonElement?): SurveyDetail? {
        val root = body.asObjectOrNull() ?: return null
        val data = root.obj("data") ?: return null
        val groups = data.arr("ds_nhom_cau_hoi").mapIndexed { gIndex, groupEl ->
            val nhom = groupEl.obj("nhom")
            val thangDo = groupEl.obj("thang_do")
            val allowOther = thangDo?.flag("is_y_kien_khac") ?: false
            val scaleChoices = thangDo?.arr("ds_thang_diem").orEmpty().mapNotNull { item ->
                val value = item.firstStr("gia_tri_thang_diem", "gia_tri") ?: return@mapNotNull null
                SurveyChoice(
                    value = value,
                    label = item.firstStr("mo_ta_thang_diem", "mo_ta_thang_diem_eg") ?: value
                )
            }
            val questions = groupEl.arr("ds_cau_hoi").mapIndexed { qIndex, q ->
                val mainChoices = q.arr("ds_nhanh_chinh").mapNotNull { item ->
                    val value = item.firstStr("gia_tri", "ky_hieu") ?: return@mapNotNull null
                    SurveyChoice(
                        value = value,
                        label = item.firstStr("ky_hieu", "gia_tri", "mo_ta") ?: value
                    )
                }
                val traLoi = q.obj("tra_loi")
                SurveyQuestion(
                    thuTuCauHoi = q.firstStr("thu_tu_cau_hoi", "thu_tu_cau_hoi_form") ?: (qIndex + 1).toString(),
                    thuTuForm = q.firstStr("thu_tu_cau_hoi_form"),
                    noiDung = q.firstStr("noi_dung_cau_hoi"),
                    noiDungEg = q.firstStr("noi_dung_cau_hoi_eg"),
                    ghiChu = q.firstStr("ghi_chu_cau_hoi"),
                    isHienThi = q.flag("is_hien_thi", true),
                    isBatBuoc = q.flag("is_bat_buoc_tra_loi"),
                    isYKienKhac = q.flag("is_y_kien_khac") || allowOther,
                    kieuTraLoi = q.firstInt("kieu_tra_loi"),
                    choices = mainChoices.ifEmpty { scaleChoices },
                    answer = traLoi?.str("tra_loi_danh_gia").orEmpty(),
                    answerOther = traLoi?.str("tra_loi_khac").orEmpty(),
                    hasTraLoi = traLoi != null,
                    rawIndex = qIndex
                )
            }
            SurveyGroup(
                key = "g$gIndex",
                tenNhom = nhom?.firstStr("ten_nhom"),
                noiDungNhom = nhom?.firstStr("noi_dung_nhom"),
                ghiChu = nhom?.firstStr("ghi_chu"),
                kieuKiemTra = nhom?.firstInt("kieu_kiem_tra"),
                allowOther = allowOther,
                choices = scaleChoices,
                questions = questions
            )
        }
        val ky = data.obj("ky_danh_gia")
        val dapVien = data.obj("thong_tin_dap_vien")
        val doiTuong = data.obj("thong_tin_doi_tuong")
        val dapVienId = dapVien?.firstStr("id_ds_dap_vien", "id_dap_vien")
            ?: data.firstStr("id_ds_dap_vien", "id_dap_vien")
        return SurveyDetail(
            groups = groups,
            isTraLoiHet = ky?.flag("is_tra_loi_het") ?: false,
            isDiemDanhGia = ky?.flag("is_diem_danh_gia") ?: false,
            dapVienId = dapVienId,
            dapVienName = dapVien?.firstStr("ten_dap_vien", "ma_dap_vien"),
            doiTuongName = doiTuong?.firstStr("ten_doi_tuong", "ma_doi_tuong")
        )
    }

    fun buildSurveySaveBody(
        formId: String?,
        targetId: String?,
        dapVienId: String?,
        answers: List<Triple<String, String, String>>
    ): JsonObject {
        val ds = JsonArray()
        ds.add(JsonObject())
        answers.forEach { (thuTu, traLoi, traLoiKhac) ->
            val item = JsonObject()
            val number = thuTu.toIntOrNull()
            if (number != null) item.addProperty("thu_tu_cau_hoi", number)
            else item.addProperty("thu_tu_cau_hoi", thuTu)
            item.addProperty("tra_loi_danh_gia", traLoi)
            item.addProperty("tra_loi_khac", traLoiKhac)
            ds.add(item)
        }
        return jsonObject(
            "filter" to jsonObject(
                "is_tieng_anh" to true,
                "id_form_danh_gia" to formId,
                "id_ds_doi_tuong" to targetId,
                "id_ds_dap_vien" to (dapVienId ?: "")
            ),
            "ds_tra_loi" to ds
        )
    }

    /** Trả về thông báo lỗi nếu response nghiệp vụ báo code khác 200 hoặc success=false. */
    fun businessError(body: JsonElement?, fallback: String): String? {
        val root = body.asObjectOrNull() ?: return null
        val code = root.firstInt("code")
        if (code != null && code != 200) {
            return root.firstStr("message", "msg", "error", "errors", "detail") ?: fallback
        }
        val success = root.get("success")
        if (success != null && success.isJsonPrimitive &&
            success.asJsonPrimitive.isBoolean && !success.asJsonPrimitive.asBoolean
        ) {
            return root.firstStr("message", "msg", "error", "errors", "detail") ?: fallback
        }
        return null
    }

    private fun stripBase64Prefix(text: String?): String? =
        text?.trim()?.takeIf { it.isNotEmpty() }?.let { value ->
            val index = value.indexOf(";base64,")
            if (index >= 0) value.substring(index + ";base64,".length) else value
        }

    private fun formatProfileSubmitDate(raw: String): String {
        val value = raw.trim()
        if (value.isEmpty()) return ""
        val parts = value.split("/")
        if (parts.size == 3) return "${parts[2]}-${parts[1].padStart(2, '0')}-${parts[0].padStart(2, '0')}"
        return value.take(10)
    }

    private fun jsonText(el: JsonElement?): String? {
        if (el == null || el.isJsonNull) return null
        return when {
            el.isJsonPrimitive -> el.asJsonPrimitive.asString.trim().takeIf { it.isNotEmpty() }
            el.isJsonArray -> el.asJsonArray.mapNotNull { jsonText(it) }.takeIf { it.isNotEmpty() }?.joinToString(", ")
            el.isJsonObject -> el.asJsonObject.entrySet()
                .mapNotNull { (k, v) -> jsonText(v)?.let { "$k: $it" } }
                .takeIf { it.isNotEmpty() }
                ?.joinToString("; ")
            else -> null
        }
    }

    private fun itemNames(items: List<JsonElement>): List<String> = items.mapNotNull { el ->
        when {
            el.isJsonPrimitive -> el.asJsonPrimitive.asString.trim().takeIf { it.isNotEmpty() }
            el.isJsonObject -> {
                val obj = el.asJsonObject
                obj.firstStr("ten_ho_so", "ten_giay_to", "ten_tai_lieu", "ten_loai_ho_so", "ten", "noi_dung", "ten_file")
                    ?: obj.entrySet().firstOrNull { it.value.isJsonPrimitive && it.value.asJsonPrimitive.isString }
                        ?.value?.asString?.trim()?.takeIf { it.isNotEmpty() }
            }
            else -> null
        }
    }

    fun parseErrorCode(body: JsonElement?): Int? = body.asObjectOrNull()?.get("code").lenientInt()
    fun parseErrorMessage(body: JsonElement?): String? = body.asObjectOrNull()?.str("message")

    private fun JsonElement?.asObjectOrNull(): JsonObject? =
        if (this != null && isJsonObject) asJsonObject else null

    private inline fun <K, V> List<JsonObject>.associateNotNull(transform: (JsonObject) -> Pair<K?, V?>): Map<K, V> {
        val result = LinkedHashMap<K, V>()
        for (item in this) {
            val (key, value) = transform(item)
            if (key != null && value != null) result[key] = value
        }
        return result
    }
}

// ---------------------------------------------------------------------------
// Cache offline: thời khóa biểu, lịch thi, lý lịch sinh viên
// ---------------------------------------------------------------------------

/** Cache TKB của một học kỳ, gắn với tuần hiện tại (weekKey = ngày thứ 2 đầu tuần). */
data class TimetableCache(
    val semesters: List<Semester> = emptyList(),
    val selected: Semester? = null,
    val weekKey: String? = null,
    val data: TimetableData? = null,
    val semesterData: TimetableData? = null
)

/** Cache lịch thi theo học kỳ và loại thi (giữa kỳ / cuối kỳ). */
data class ExamCache(
    val semesters: List<Semester> = emptyList(),
    val selected: Semester? = null,
    val midterm: Boolean = false,
    val data: ExamSchedule? = null
)

/**
 * Quy tắc tuần cho TKB offline: tuần bắt đầu từ thứ 2.
 * Sáng thứ 2, cache mang weekKey của tuần trước bị coi là cũ, bị xoá và tải lại tuần mới.
 */
object TimetableWeekPolicy {
    fun weekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun weekKey(date: LocalDate): String = weekStart(date).toString()

    fun isNewWeek(cachedWeekKey: String?, date: LocalDate): Boolean =
        cachedWeekKey != weekKey(date)

    /**
     * Bỏ dữ liệu tuần trước: chỉ giữ các tuần có ngày kết thúc từ thứ 2 tuần này trở đi
     * (tuần không rõ ngày được giữ lại để không mất dữ liệu lạ) và lọc buổi học cũ.
     */
    fun trimTimetableForWeek(data: TimetableData, date: LocalDate): TimetableData {
        val start = weekStart(date)
        val weeks = data.weeks
            .filter { week ->
                val end = parsePortalDate(week.ngayKetThuc) ?: parsePortalDate(week.ngayBatDau)
                end == null || !end.isBefore(start)
            }
            .map { week ->
                week.copy(
                    items = week.items.filter { item ->
                        val day = parsePortalDate(item.ngayHoc)
                        day == null || !day.isBefore(start)
                    }
                )
            }
        val semesterItems = data.semesterItems.filter { item ->
            val day = parsePortalDate(item.ngayHoc)
            day == null || !day.isBefore(start)
        }
        return data.copy(weeks = weeks, semesterItems = semesterItems)
    }

    fun parseDate(raw: String?): LocalDate? = parsePortalDate(raw)
}

private val DdMmYyyyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val DMYyyyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d/M/yyyy")

/** Đọc ngày từ chuỗi portal: yyyy-MM-dd[THH:mm:ss], dd/MM/yyyy hoặc d/M/yyyy. */
internal fun parsePortalDate(raw: String?): LocalDate? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    if (value.length >= 10 && value[4] == '-' && value[7] == '-') {
        try {
            return LocalDate.parse(value.take(10))
        } catch (_: DateTimeParseException) {
            // thử định dạng dd/MM/yyyy bên dưới
        }
    }
    for (formatter in listOf(DdMmYyyyFormatter, DMYyyyFormatter)) {
        try {
            return LocalDate.parse(value, formatter)
        } catch (_: DateTimeParseException) {
            // thử định dạng tiếp theo
        } catch (_: java.time.DateTimeException) {
            // thử định dạng tiếp theo
        }
    }
    return null
}

/** Định dạng tiền rút gọn dùng trong mô tả dòng học phí. */
internal fun formatMoneyShort(value: Double): String =
    if (value == value.toLong().toDouble()) "${value.toLong()} đ" else "%,.0f đ".format(value)
