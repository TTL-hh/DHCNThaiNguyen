/**
 * State UI cho 6 tiện ích sinh viên bổ sung: nguyện vọng, phiếu nộp tiền,
 * gửi ý kiến, BHYT, lý lịch và khảo sát đánh giá.
 */
package vn.edu.dhcnthainguyen.ui

import vn.edu.dhcnthainguyen.data.FeedbackCategory
import vn.edu.dhcnthainguyen.data.FeedbackItem
import vn.edu.dhcnthainguyen.data.HealthInsuranceData
import vn.edu.dhcnthainguyen.data.HealthInsuranceForm
import vn.edu.dhcnthainguyen.data.PaymentReceipt
import vn.edu.dhcnthainguyen.data.StudentProfile
import vn.edu.dhcnthainguyen.data.SurveyDetail
import vn.edu.dhcnthainguyen.data.SurveyForm
import vn.edu.dhcnthainguyen.data.WishCatalog
import vn.edu.dhcnthainguyen.data.WishGroup
import vn.edu.dhcnthainguyen.data.WishRegisteredData
import vn.edu.dhcnthainguyen.data.WishSubject

data class WishRegistrationUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val catalog: WishCatalog = WishCatalog(),
    val registered: WishRegisteredData = WishRegisteredData(),
    val selectedMaMon: String? = null,
    val selectedGroupKey: String? = null,
    val lyDo: String = "",
    val thu: Int = 2,
    val tietBd: Int? = null,
    val submitting: Boolean = false,
    val deletingId: String? = null,
    val message: String? = null,
    val messageIsError: Boolean = false
) {
    val selectedSubject: WishSubject?
        get() = catalog.subjects.firstOrNull { it.maMon == selectedMaMon }

    val groupsForSelected: List<WishGroup>
        get() = catalog.groupsOf(selectedMaMon)

    val selectedGroup: WishGroup?
        get() = groupsForSelected.firstOrNull { it.key == selectedGroupKey }

    val isInRegistrationPeriod: Boolean
        get() = registered.isTrongThoiGianDangKy
}

enum class PaymentPdfMode(val sub: Int?, val label: String) {
    DETAIL(null, "Chi tiết"),
    BIDV(1, "BIDV"),
    DONG_A(2, "Đông Á"),
    NAM_A(3, "Nam Á"),
    AGRIBANK(4, "Nông nghiệp")
}

data class PaymentReceiptsUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val items: List<PaymentReceipt> = emptyList(),
    val downloadingKey: String? = null,
    val message: String? = null,
    val messageIsError: Boolean = false
)

data class FeedbackUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val categories: List<FeedbackCategory> = emptyList(),
    val items: List<FeedbackItem> = emptyList(),
    val selectedCategoryId: String? = null,
    val chuDe: String = "",
    val noiDung: String = "",
    val submitting: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false
) {
    val selectedCategoryName: String?
        get() = categories.firstOrNull { it.id == selectedCategoryId }?.name
}

data class HealthInsuranceUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val form: HealthInsuranceForm = HealthInsuranceForm(),
    val data: HealthInsuranceData = HealthInsuranceData(),
    val saving: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false
)

data class ProfileUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val profile: StudentProfile? = null,
    val values: Map<String, String> = emptyMap(),
    val saving: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false
) {
    val canEdit: Boolean
        get() = profile?.isInPeriod == true && !saving

    fun isFieldReadOnly(key: String): Boolean {
        val p = profile ?: return true
        if (!p.isInPeriod) return true
        if (key in p.readOnlyFields) return true
        if (key in p.lockedWhenFilledFields && (values[key] ?: p.fields[key]).orEmpty().isNotBlank()) return true
        return false
    }
}

data class SurveyUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val forms: List<SurveyForm> = emptyList(),
    val activeFormId: String? = null,
    val activeTargetId: String? = null,
    val activeDapVienId: String? = null,
    val detail: SurveyDetail? = null,
    val loadingDetail: Boolean = false,
    val detailError: String? = null,
    val answers: Map<String, String> = emptyMap(),
    val otherAnswers: Map<String, String> = emptyMap(),
    val submitting: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false
) {
    val activeForm: SurveyForm?
        get() = forms.firstOrNull { it.idFormDanhGia == activeFormId }

    val activeTarget: vn.edu.dhcnthainguyen.data.SurveyTarget?
        get() = activeForm?.targets?.firstOrNull { it.idDsDoiTuong == activeTargetId }
}
