/**
 * Màn hình Giấy chứng nhận: kiểm tra điều kiện, chọn loại GCN, nhập thông tin/ngân hàng, đính kèm tệp, gửi đăng ký và xem/xóa danh sách đã đăng ký.
 */
package vn.edu.dhcnthainguyen.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.dhcnthainguyen.data.CertificateRegistration
import vn.edu.dhcnthainguyen.data.CertificateType
import vn.edu.dhcnthainguyen.data.Semester
import java.io.ByteArrayOutputStream

private const val MAX_CERTIFICATE_FILE_BYTES = 5 * 1024 * 1024

private sealed interface PickedCertificateFile {
    data class Ok(val name: String, val base64: String) : PickedCertificateFile
    data class Error(val message: String) : PickedCertificateFile
}

@Composable
fun CertificateScreen(
    state: CertificateUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectType: (String) -> Unit,
    onReasonChange: (String) -> Unit,
    onExtraAnswerChange: (Int, String) -> Unit,
    onBangDiemCountChange: (String) -> Unit,
    onSelectTuHocKy: (Semester) -> Unit,
    onSelectDenHocKy: (Semester) -> Unit,
    onSoTienDeNghiChange: (String) -> Unit,
    onNganHangChange: (String) -> Unit,
    onChiNhanhChange: (String) -> Unit,
    onSoTaiKhoanChange: (String) -> Unit,
    onTenChuTaiKhoanChange: (String) -> Unit,
    onPaymentMethodChange: (String) -> Unit,
    onPickFile: (CertificateFileKind, String, String) -> Unit,
    onClearFile: (CertificateFileKind) -> Unit,
    onReportFormError: (String) -> Unit,
    onSubmit: () -> Unit,
    onRequestDelete: (CertificateRegistration) -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }
    var tab by rememberSaveable { mutableStateOf(0) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pickMinhChung = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = readPickedCertificateFile(context, uri)) {
                    is PickedCertificateFile.Ok ->
                        onPickFile(CertificateFileKind.MINH_CHUNG, result.name, result.base64)

                    is PickedCertificateFile.Error -> onReportFormError(result.message)
                }
            }
        }
    }
    val pickThanhToan = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = readPickedCertificateFile(context, uri)) {
                    is PickedCertificateFile.Ok ->
                        onPickFile(CertificateFileKind.THANH_TOAN, result.name, result.base64)

                    is PickedCertificateFile.Error -> onReportFormError(result.message)
                }
            }
        }
    }

    val selectedType = state.selectedType

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Giấy chứng nhận",
                subtitle = state.tenNhhk?.takeIf { it.isNotBlank() } ?: displayName,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing || state.submitting ||
                    state.deletingId != null
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            state.message?.let { message ->
                item(key = "message") {
                    NoticeBanner(
                        text = message,
                        isError = state.messageIsError,
                        onDismiss = onDismissMessage
                    )
                }
            }

            if (state.refreshing || (state.loading && state.allowed == true)) {
                item(key = "refreshing") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            if (state.error != null && state.allowed == true) {
                item(key = "refresh_error") {
                    ErrorBanner(message = state.error)
                }
            }

            when {
                state.allowed != true && state.loading -> {
                    item(key = "loading") { LoadingBox() }
                }

                state.allowed == false -> {
                    item(key = "blocked") {
                        MessageBox(
                            title = "Chưa đủ điều kiện đăng ký",
                            message = state.blockedMessage
                                ?: "Bạn chưa đủ điều kiện đăng ký giấy chứng nhận.",
                            icon = Icons.Default.Warning,
                            actionLabel = "Kiểm tra lại",
                            onAction = onRefresh
                        )
                    }
                }

                state.allowed != true -> {
                    item(key = "load_error") {
                        MessageBox(
                            title = "Không tải được dữ liệu giấy chứng nhận",
                            message = state.error ?: "Portal chưa trả về dữ liệu giấy chứng nhận.",
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                else -> {
                    item(key = "tabs") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = tab == 0,
                                    onClick = { tab = 0 },
                                    label = { Text("Đăng ký") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                                FilterChip(
                                    selected = tab == 1,
                                    onClick = { tab = 1 },
                                    label = {
                                        Text(
                                            if (state.registrations.isEmpty()) "Đã đăng ký"
                                            else "Đã đăng ký (${state.registrations.size})"
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }

                    if (tab == 0) {
                        if (state.types.isEmpty()) {
                            item(key = "no_types") {
                                MessageBox(
                                    title = "Chưa có loại giấy chứng nhận",
                                    message = "Portal chưa trả về danh mục loại giấy chứng nhận.",
                                    icon = Icons.Default.Info
                                )
                            }
                        } else {
                            val typeOptions = state.types.mapNotNull { type ->
                                type.idGiayCn?.takeIf { it.isNotBlank() }?.let { it to type.displayName }
                            }
                            item(key = "type_picker") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    tonalElevation = 1.dp
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        FieldLabel("Loại giấy chứng nhận")
                                        SimpleDropdown(
                                            label = "Chọn loại giấy chứng nhận",
                                            options = typeOptions,
                                            selectedId = state.selectedTypeId,
                                            modifier = Modifier.fillMaxWidth(),
                                            enabled = !state.submitting,
                                            onSelect = onSelectType
                                        )
                                    }
                                }
                            }

                            if (selectedType == null) {
                                item(key = "type_hint") {
                                    InfoNote(text = "Chọn loại giấy chứng nhận để xem lệ phí, hướng dẫn và mẫu đơn.")
                                }
                            } else {
                                item(key = "type_details") {
                                    CertificateTypeDetails(
                                        type = selectedType,
                                        state = state,
                                        context = context,
                                        onReportFormError = onReportFormError
                                    )
                                }

                                item(key = "reason") {
                                    OutlinedTextField(
                                        value = state.reason,
                                        onValueChange = onReasonChange,
                                        label = {
                                            Text(
                                                if (state.isShowGhiChuGcn) "Lý do đăng ký *"
                                                else "Lý do đăng ký"
                                            )
                                        },
                                        minLines = 2,
                                        maxLines = 4,
                                        enabled = !state.submitting,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                selectedType.dsThongTinBoSung.forEachIndexed { index, info ->
                                    item(key = "extra_$index") {
                                        OutlinedTextField(
                                            value = state.extraAnswers[index] ?: info.answer,
                                            onValueChange = { value -> onExtraAnswerChange(index, value) },
                                            label = {
                                                Text(
                                                    info.label + if (info.required) " *" else ""
                                                )
                                            },
                                            minLines = 1,
                                            maxLines = 3,
                                            enabled = !state.submitting,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                if (selectedType.isBangDiem) {
                                    item(key = "bang_diem") {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            tonalElevation = 1.dp
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                FieldLabel("Số lượng bảng điểm *")
                                                SimpleDropdown(
                                                    label = "Chọn số lượng bảng điểm",
                                                    options = (1..10).map { it.toString() to "$it bảng" },
                                                    selectedId = state.soLuongBangDiem.takeIf { it.isNotBlank() },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = !state.submitting,
                                                    onSelect = onBangDiemCountChange
                                                )
                                                if (state.estimatedFee > 0.0) {
                                                    Spacer(Modifier.height(8.dp))
                                                    KeyValueRow(
                                                        label = "Lệ phí dự kiến (${state.bangDiemQuantity} bảng điểm)",
                                                        value = formatMoney(state.estimatedFee),
                                                        emphasize = true
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (selectedType.bangDiemHocKy) {
                                    item(key = "semesters") {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            tonalElevation = 1.dp
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                FieldLabel("Khoảng học kỳ *")
                                                if (state.semesters.isEmpty()) {
                                                    InfoNote(text = "Chưa tải được danh sách học kỳ từ portal.")
                                                } else {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        SemesterSelector(
                                                            label = "Từ học kỳ",
                                                            semesters = state.semesters,
                                                            selected = state.tuHocKy,
                                                            modifier = Modifier.weight(1f),
                                                            enabled = !state.submitting,
                                                            onSelect = onSelectTuHocKy
                                                        )
                                                        SemesterSelector(
                                                            label = "Đến học kỳ",
                                                            semesters = state.semesters,
                                                            selected = state.denHocKy,
                                                            modifier = Modifier.weight(1f),
                                                            enabled = !state.submitting,
                                                            onSelect = onSelectDenHocKy
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (selectedType.requiresBankInfo) {
                                    item(key = "bank_info") {
                                        BankInfoSection(
                                            state = state,
                                            enabled = !state.submitting,
                                            onPaymentMethodChange = onPaymentMethodChange,
                                            onSoTienDeNghiChange = onSoTienDeNghiChange,
                                            onNganHangChange = onNganHangChange,
                                            onChiNhanhChange = onChiNhanhChange,
                                            onSoTaiKhoanChange = onSoTaiKhoanChange,
                                            onTenChuTaiKhoanChange = onTenChuTaiKhoanChange
                                        )
                                    }
                                }

                                item(key = "file_minh_chung") {
                                    CertificateFileRow(
                                        label = if (selectedType.isBatBuocFileMinhChung) {
                                            "File minh chứng *"
                                        } else {
                                            "File minh chứng"
                                        },
                                        filename = state.filenameMinhChung,
                                        enabled = !state.submitting,
                                        onPick = { pickMinhChung.launch(arrayOf("*/*")) },
                                        onClear = { onClearFile(CertificateFileKind.MINH_CHUNG) }
                                    )
                                }

                                if (selectedType.isBangDiem && state.estimatedFee > 0.0) {
                                    val vangLaiFlow = state.isThuPhiVangLai &&
                                        selectedType.loaiVangLai?.let { (it.donGia ?: 0.0) > 0.0 } == true
                                    item(key = "file_thanh_toan") {
                                        CertificateFileRow(
                                            label = if (vangLaiFlow) {
                                                "File thanh toán lệ phí"
                                            } else {
                                                "File thanh toán lệ phí *"
                                            },
                                            filename = state.filenameThanhToan,
                                            enabled = !state.submitting,
                                            onPick = { pickThanhToan.launch(arrayOf("*/*")) },
                                            onClear = { onClearFile(CertificateFileKind.THANH_TOAN) }
                                        )
                                    }
                                    if (state.isThuPhiVangLai) {
                                        item(key = "payment_note") {
                                            InfoNote(
                                                text = "Thanh toán trực tuyến qua EduBill chưa được hỗ trợ trong " +
                                                    "ứng dụng. Vui lòng tải lên chứng từ thanh toán nếu đã nộp lệ phí."
                                            )
                                        }
                                    }
                                }

                                state.formError?.let { error ->
                                    item(key = "form_error") {
                                        NoticeBanner(text = error, isError = true)
                                    }
                                }

                                item(key = "submit") {
                                    Button(
                                        onClick = onSubmit,
                                        enabled = !state.submitting,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                    ) {
                                        if (state.submitting) {
                                            InlineSpinner(color = MaterialTheme.colorScheme.onPrimary)
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(
                                            if (state.submitting) "Đang gửi đăng ký..."
                                            else "Gửi đăng ký"
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        if (state.registrations.isEmpty()) {
                            item(key = "registrations_empty") {
                                MessageBox(
                                    title = "Chưa có đăng ký",
                                    message = "Bạn chưa đăng ký giấy chứng nhận nào.",
                                    icon = Icons.Default.Info
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = state.registrations,
                                key = { index, item ->
                                    "certificate_${item.idGiayCnSv ?: index}_$index"
                                }
                            ) { _, item ->
                                CertificateRegistrationCard(
                                    item = item,
                                    showDonViXuLy = state.showDonViXuLy,
                                    deleting = state.deletingId == item.idGiayCnSv,
                                    anyDeleting = state.deletingId != null,
                                    onDelete = { onRequestDelete(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    state.pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text("Xoá đăng ký giấy chứng nhận") },
            text = {
                Text(
                    "Bạn có chắc muốn xoá đăng ký \"${target.displayName}\"? " +
                        "Hành động này không thể hoàn tác."
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text("Xoá", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelDelete) { Text("Huỷ") }
            }
        )
    }
}

@Composable
private fun CertificateTypeDetails(
    type: CertificateType,
    state: CertificateUiState,
    context: Context,
    onReportFormError: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = type.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            type.groupLabel?.let { group ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = group,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
            val unitFee = type.unitFee + type.taxAmount
            if (unitFee > 0.0) {
                Spacer(Modifier.height(6.dp))
                KeyValueRow(label = "Lệ phí", value = formatMoney(unitFee))
            }
            type.noiNhanGiayCn?.takeIf { it.isNotBlank() }?.let { value ->
                Spacer(Modifier.height(2.dp))
                CertificateDetailRow("Nơi nhận", plainText(value) ?: value)
            }
            plainText(type.ghiChuGiayCn)?.let { note ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            plainText(type.ghiChuLoiNhanSv)?.let { note ->
                Spacer(Modifier.height(8.dp))
                InfoNote(text = note)
            }
            if (state.guideLoading) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    InlineSpinner()
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Đang tải tài liệu hướng dẫn...",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            } else {
                val guide = state.guide
                if (guide != null && guide.hasFile) {
                    Spacer(Modifier.height(8.dp))
                    val guideName = guide.filename?.takeIf { it.isNotBlank() }
                    InfoNote(
                        text = if (guideName != null) {
                            "Có tài liệu hướng dẫn/mẫu đơn: $guideName"
                        } else {
                            "Có tài liệu hướng dẫn/mẫu đơn đính kèm."
                        }
                    )
                    val url = guide.url?.takeIf { it.isNotBlank() }
                    if (url != null) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure {
                                    onReportFormError("Không mở được tài liệu hướng dẫn.")
                                }
                            }
                        ) {
                            Text("Mở tài liệu hướng dẫn")
                        }
                    }
                }
            }
            state.filenameThongTin?.takeIf { it.isNotBlank() }?.let { filename ->
                Spacer(Modifier.height(8.dp))
                InfoNote(text = "Đã đính kèm mẫu đơn: $filename")
            }
        }
    }
}

@Composable
private fun BankInfoSection(
    state: CertificateUiState,
    enabled: Boolean,
    onPaymentMethodChange: (String) -> Unit,
    onSoTienDeNghiChange: (String) -> Unit,
    onNganHangChange: (String) -> Unit,
    onChiNhanhChange: (String) -> Unit,
    onSoTaiKhoanChange: (String) -> Unit,
    onTenChuTaiKhoanChange: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            FieldLabel("Hình thức nộp lệ phí")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.paymentMethod != "online",
                    onClick = { onPaymentMethodChange("direct") },
                    enabled = enabled,
                    label = { Text("Nộp trực tiếp") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                FilterChip(
                    selected = state.paymentMethod == "online",
                    onClick = { onPaymentMethodChange("online") },
                    enabled = enabled,
                    label = { Text("Chuyển khoản") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
            if (!state.isOnlinePayment) {
                Spacer(Modifier.height(8.dp))
                InfoNote(text = "Bạn sẽ nộp lệ phí trực tiếp tại đơn vị xử lý.")
                return@Column
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.soTienDeNghi,
                onValueChange = onSoTienDeNghiChange,
                label = { Text("Số tiền đề nghị") },
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.nganHang,
                onValueChange = onNganHangChange,
                label = { Text("Ngân hàng") },
                singleLine = true,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.chiNhanh,
                onValueChange = onChiNhanhChange,
                label = { Text("Chi nhánh") },
                singleLine = true,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.soTaiKhoan,
                onValueChange = onSoTaiKhoanChange,
                label = { Text("Số tài khoản") },
                singleLine = true,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.tenChuTaiKhoan,
                onValueChange = onTenChuTaiKhoanChange,
                label = { Text("Tên chủ tài khoản") },
                singleLine = true,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CertificateFileRow(
    label: String,
    filename: String?,
    enabled: Boolean,
    onPick: () -> Unit,
    onClear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLowest,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            FieldLabel(label)
            if (filename.isNullOrBlank()) {
                OutlinedButton(
                    onClick = onPick,
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Chọn tệp")
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = filename,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onClear,
                        enabled = enabled,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Bỏ tệp",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                TextButton(onClick = onPick, enabled = enabled) {
                    Text("Chọn tệp khác")
                }
            }
        }
    }
}

@Composable
private fun CertificateRegistrationCard(
    item: CertificateRegistration,
    showDonViXuLy: Boolean,
    deleting: Boolean,
    anyDeleting: Boolean,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val (statusContainer, statusContent) = when (item.trangThai) {
        0 -> colors.tertiaryContainer to colors.onTertiaryContainer
        1 -> colors.errorContainer to colors.onErrorContainer
        2 -> colors.secondaryContainer to colors.onSecondaryContainer
        3 -> colors.primaryContainer to colors.onPrimaryContainer
        else -> colors.surfaceContainerHigh to colors.onSurfaceVariant
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                InfoPill(
                    text = item.statusLabel,
                    containerColor = statusContainer,
                    contentColor = statusContent
                )
            }

            Spacer(Modifier.height(6.dp))
            formatPortalDate(item.ngayDk).takeIf { it.isNotBlank() }?.let {
                CertificateDetailRow("Ngày đăng ký", it)
            }
            item.ngayCap?.takeIf { it.isNotBlank() }?.let {
                CertificateDetailRow("Ngày cấp", formatPortalDate(it).ifBlank { it })
            }
            item.soGcn?.takeIf { it.isNotBlank() }?.let {
                CertificateDetailRow("Số GCN", it)
            }
            item.lyDo?.takeIf { it.isNotBlank() }?.let {
                CertificateDetailRow("Lý do", it)
            }
            item.soLuongBangDiem?.takeIf { it > 0 }?.let {
                CertificateDetailRow("Số lượng bảng điểm", it.toString())
            }
            val hocKyRange = listOfNotNull(
                item.tuHocKy?.takeIf { it.isNotBlank() },
                item.denHocKy?.takeIf { it.isNotBlank() }
            ).joinToString(" - ")
            if (hocKyRange.isNotBlank()) {
                CertificateDetailRow("Học kỳ", hocKyRange)
            }
            item.lePhi?.takeIf { it > 0 }?.let {
                CertificateDetailRow("Lệ phí", formatMoney(it))
            }
            item.soTienDeNghi?.takeIf { it > 0 }?.let {
                CertificateDetailRow("Số tiền đề nghị", formatMoney(it))
            }
            item.soTienThanhToan?.takeIf { it > 0 }?.let {
                CertificateDetailRow("Đã thanh toán", formatMoney(it))
            }
            val bankParts = listOfNotNull(
                item.nganHang?.takeIf { it.isNotBlank() },
                item.chiNhanh?.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            if (bankParts.isNotBlank()) {
                CertificateDetailRow("Ngân hàng", bankParts)
            }
            item.soTaiKhoan?.takeIf { it.isNotBlank() }?.let {
                CertificateDetailRow("Số tài khoản", it)
            }
            item.tenChuTaiKhoan?.takeIf { it.isNotBlank() }?.let {
                CertificateDetailRow("Chủ tài khoản", it)
            }
            item.dsThongTinBoSung.forEach { info ->
                val answer = info.answer.takeIf { it.isNotBlank() }
                if (answer != null) {
                    CertificateDetailRow(info.label, answer)
                }
            }
            item.filenameMinhChung?.takeIf { it.isNotBlank() }?.let {
                CertificateDetailRow("File minh chứng", it)
            }
            item.filenameThanhToan?.takeIf { it.isNotBlank() }?.let {
                CertificateDetailRow("File thanh toán", it)
            }
            plainText(item.trangThaiXuLy)?.let {
                CertificateDetailRow("Trạng thái xử lý", it)
            }
            plainText(item.phanHoi)?.let { feedback ->
                Spacer(Modifier.height(6.dp))
                InfoNote(text = "Phản hồi: $feedback")
            }
            if (item.dsPhanHoi.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Phản hồi từ đơn vị",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                item.dsPhanHoi.forEach { feedback ->
                    val ghiChu = plainText(feedback.ghiChu) ?: feedback.ghiChu.orEmpty()
                    if (ghiChu.isNotBlank()) {
                        val donVi = feedback.tenDonVi?.takeIf { it.isNotBlank() }
                        Text(
                            text = (if (donVi != null) "$donVi: " else "") + ghiChu,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
            val progress = item.dsTienDo.filterNot { it.isMute }
            if (progress.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tiến độ xử lý",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                progress.forEach { step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        BulletDot(
                            modifier = Modifier.padding(top = 5.dp),
                            color = colors.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = step.trangThaiXuLy?.takeIf { it.isNotBlank() }
                                    ?: step.maTrangThai?.toString()
                                    ?: "Cập nhật xử lý",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface
                            )
                            val meta = listOfNotNull(
                                if (showDonViXuLy) step.tenDonVi?.takeIf { it.isNotBlank() } else null,
                                step.userXuLy?.takeIf { it.isNotBlank() }?.let { "Xử lý: $it" },
                                step.ngayXuLy?.takeIf { it.isNotBlank() }?.let {
                                    formatPortalDate(it).ifBlank { it }
                                }
                            ).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (item.canDelete) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onDelete,
                    enabled = !anyDeleting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (deleting) {
                        InlineSpinner()
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (deleting) "Đang xoá..." else "Xoá đăng ký")
                }
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun CertificateDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

private suspend fun readPickedCertificateFile(
    context: Context,
    uri: Uri
): PickedCertificateFile = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val name = queryDisplayName(context, uri)
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "tep-dinh-kem"
        val knownSize = runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)
        if (knownSize > MAX_CERTIFICATE_FILE_BYTES) {
            return@withContext PickedCertificateFile.Error(
                "Tệp vượt quá dung lượng cho phép (tối đa 5 MB)."
            )
        }
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                out.write(buffer, 0, read)
                if (out.size() > MAX_CERTIFICATE_FILE_BYTES) {
                    return@withContext PickedCertificateFile.Error(
                        "Tệp vượt quá dung lượng cho phép (tối đa 5 MB)."
                    )
                }
            }
            out.toByteArray()
        } ?: return@withContext PickedCertificateFile.Error("Không đọc được tệp đã chọn.")
        if (bytes.isEmpty()) {
            return@withContext PickedCertificateFile.Error("Tệp đã chọn rỗng.")
        }
        PickedCertificateFile.Ok(name, Base64.encodeToString(bytes, Base64.NO_WRAP))
    } catch (_: Exception) {
        PickedCertificateFile.Error("Không đọc được tệp đã chọn.")
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index)?.takeIf { it.isNotBlank() } else null
            } else {
                null
            }
        }
}.getOrNull()
