/**
 * Màn hình Học phí: tổng hợp/chi tiết theo học kỳ và hộp thoại thanh toán (chọn phiếu, ngân hàng, nhập số tiền, EduBill).
 */
package vn.edu.dhcnthainguyen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import vn.edu.dhcnthainguyen.data.Semester
import vn.edu.dhcnthainguyen.data.TuitionBill
import vn.edu.dhcnthainguyen.data.TuitionBills
import vn.edu.dhcnthainguyen.data.TuitionDetail
import vn.edu.dhcnthainguyen.data.TuitionLine
import vn.edu.dhcnthainguyen.data.TuitionSummary
import vn.edu.dhcnthainguyen.data.TuitionSummaryItem

@Composable
fun TuitionScreen(
    state: TuitionUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSemester: (Semester) -> Unit,
    onOpenPaymentDialog: () -> Unit,
    onClosePaymentDialog: () -> Unit,
    onPayBill: (TuitionBill, String, Double?) -> Unit,
    onDismissPaymentError: () -> Unit,
    onDismissBillsError: () -> Unit,
    onRetryBills: () -> Unit,
    onReportPaymentError: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Học phí",
                subtitle = state.selected?.tenHocKy ?: displayName,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.loadingDetail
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
            item(key = "filter") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Học kỳ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        SemesterSelector(
                            label = "Chọn học kỳ",
                            semesters = state.semesters,
                            selected = state.selected,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.loading && !state.loadingDetail,
                            onSelect = onSelectSemester
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onOpenPaymentDialog,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Thanh toán học phí")
                        }
                    }
                }
            }

            if (state.error != null && (state.summary != null || state.detail != null)) {
                item(key = "error") {
                    ErrorBanner(message = state.error)
                }
            }

            if (state.loadingDetail && !state.isAllSemesters) {
                item(key = "loading_detail") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            when {
                state.loading && state.summary == null && state.detail == null -> {
                    item(key = "loading") { LoadingBox() }
                }

                state.error != null && state.summary == null && state.detail == null -> {
                    item(key = "load_error") {
                        MessageBox(
                            title = "Không tải được học phí",
                            message = state.error,
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                state.selected == null && !state.loading -> {
                    item(key = "no_semester") {
                        MessageBox(
                            title = "Chưa có dữ liệu học phí",
                            message = "Chưa có học kỳ nào được công bố.",
                            icon = Icons.Default.Info
                        )
                    }
                }

                state.isAllSemesters -> {
                    val summary = state.summary
                    if (summary == null) {
                        if (!state.loadingDetail) {
                            item(key = "summary_empty") {
                                MessageBox(
                                    title = "Chưa có dữ liệu học phí",
                                    message = "Chưa có dữ liệu học phí cho các học kỳ.",
                                    icon = Icons.Default.Info
                                )
                            }
                        }
                    } else {
                        summaryContent(summary)
                    }
                }

                else -> {
                    val detail = state.detail
                    if (detail == null) {
                        if (!state.loadingDetail) {
                            item(key = "detail_empty") {
                                MessageBox(
                                    title = "Chưa có dữ liệu học phí",
                                    message = "Học kỳ này chưa có dữ liệu học phí.",
                                    icon = Icons.Default.Info
                                )
                            }
                        }
                    } else {
                        detailContent(detail)
                    }
                }
            }
        }
    }

    if (state.paymentDialogVisible) {
        PaymentDialog(
            state = state,
            onDismiss = onClosePaymentDialog,
            onPay = onPayBill,
            onDismissPaymentError = onDismissPaymentError,
            onDismissBillsError = onDismissBillsError,
            onRetryBills = onRetryBills,
            onReportPaymentError = onReportPaymentError
        )
    }
}

// ---------------------------------------------------------------------------
// Nội dung học phí
// ---------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.summaryContent(summary: TuitionSummary) {
    if (summary.items.isEmpty()) {
        item(key = "summary_empty") {
            MessageBox(
                title = "Chưa có dữ liệu học phí",
                message = "Chưa có dữ liệu học phí cho các học kỳ.",
                icon = Icons.Default.Info
            )
        }
        return
    }
    if (summary.isTinhTong || summary.items.size > 1) {
        item(key = "summary_total") {
            TuitionTotalCard(summary)
        }
    }
    val extraNotes = buildList {
        plainText(summary.noiDungGiaHan)?.let { add(it) }
        summary.ngayGiaHan?.takeIf { it.isNotBlank() }?.let { add("Ngày gia hạn: ${formatIsoDate(it)}") }
    }
    extraNotes.forEachIndexed { index, note ->
        item(key = "summary_note_$index") { InfoNote(text = note) }
    }
    itemsIndexed(
        items = summary.items,
        key = { index, item -> "summary_item_${item.hocKy ?: item.tenNhomCt ?: "x"}_$index" }
    ) { _, item ->
        SummaryItemCard(item, summary)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.detailContent(detail: TuitionDetail) {
    if (detail.isEmpty && detail.noCu == null && detail.daMienGiam == null) {
        item(key = "detail_empty") {
            MessageBox(
                title = "Chưa có dữ liệu học phí",
                message = "Học kỳ này chưa có dữ liệu học phí.",
                icon = Icons.Default.Info
            )
        }
        return
    }
    item(key = "detail_total") {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Tổng hợp học kỳ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(6.dp))
                KeyValueRow(
                    label = "Tổng phải thu",
                    value = formatMoney(detail.tongPhaiThu),
                    emphasize = true,
                    valueColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (detail.daThu.isNotEmpty()) {
                    KeyValueRow(
                        label = "Tổng đã thu",
                        value = formatMoney(detail.tongDaThu),
                        valueColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                detail.noCu?.let {
                    KeyValueRow(
                        label = "Nợ cũ",
                        value = formatMoney(it),
                        valueColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                detail.daMienGiam?.let {
                    KeyValueRow(
                        label = "Đã miễn giảm",
                        value = formatMoney(it),
                        valueColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
    lineSection("receivable", "Khoản phải thu", detail.phaiThu)
    lineSection("paid", "Đã thu", detail.daThu)
    lineSection("discount", "Miễn giảm", detail.mienGiam)
    lineSection("scholarship", "Học bổng", detail.hocBong)
}

private fun androidx.compose.foundation.lazy.LazyListScope.lineSection(
    keyPrefix: String,
    title: String,
    lines: List<TuitionLine>
) {
    if (lines.isEmpty()) return
    item(key = "${keyPrefix}_title") {
        SectionTitle(text = title, modifier = Modifier.padding(top = 6.dp, start = 2.dp))
    }
    itemsIndexed(
        items = lines,
        key = { index, _ -> "${keyPrefix}_$index" }
    ) { _, line ->
        TuitionLineCard(line)
    }
}

@Composable
private fun TuitionTotalCard(summary: TuitionSummary) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.primaryContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Tổng hợp học phí",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimaryContainer
            )
            Spacer(Modifier.height(6.dp))
            SummaryRow("Học phí", summary.hocPhi, null, colors.onPrimaryContainer)
            SummaryRow("Miễn giảm", summary.mienGiam, summary.mienGiam > 0, colors.onPrimaryContainer)
            SummaryRow("Được hỗ trợ", summary.duocHoTro, summary.duocHoTro > 0, colors.onPrimaryContainer)
            KeyValueRow(
                label = "Phải thu",
                value = formatMoney(summary.phaiThu),
                emphasize = true,
                valueColor = colors.onPrimaryContainer
            )
            SummaryRow("Học bổng", summary.tongHocBong, summary.isShowHocBong || summary.tongHocBong > 0, colors.onPrimaryContainer)
            SummaryRow("Đã thu", summary.daThu, true, colors.onPrimaryContainer)
            SummaryRow("Đã phân bổ", summary.tongDaPhanBo, summary.isShowPhanBo || summary.tongDaPhanBo > 0, colors.onPrimaryContainer)
            KeyValueRow(
                label = "Còn nợ",
                value = formatMoney(summary.conNo),
                emphasize = true,
                valueColor = if (summary.conNo > 0) colors.error else colors.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: Double?, show: Boolean?, color: androidx.compose.ui.graphics.Color) {
    if (show == false) return
    KeyValueRow(label = label, value = formatMoney(value), valueColor = color)
}

@Composable
private fun SummaryItemCard(item: TuitionSummaryItem, summary: TuitionSummary) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = item.groupName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            item.groupLabel?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            item.hocPhi?.let { KeyValueRow("Học phí", formatMoney(it)) }
            item.mienGiam?.takeIf { it > 0 }?.let { KeyValueRow("Miễn giảm", formatMoney(it)) }
            item.duocHoTro?.takeIf { it > 0 }?.let { KeyValueRow("Được hỗ trợ", formatMoney(it)) }
            item.phaiThu?.let { KeyValueRow("Phải thu", formatMoney(it), emphasize = true) }
            if (summary.isShowHocBong || (item.tongHocBong ?: 0.0) > 0) {
                item.tongHocBong?.let { KeyValueRow("Học bổng", formatMoney(it)) }
            }
            item.daThu?.let { KeyValueRow("Đã thu", formatMoney(it)) }
            if (summary.isShowPhanBo || (item.tongDaPhanBo ?: 0.0) > 0) {
                item.tongDaPhanBo?.let { KeyValueRow("Đã phân bổ", formatMoney(it)) }
            }
            item.conNo?.let {
                KeyValueRow(
                    label = "Còn nợ",
                    value = formatMoney(it),
                    emphasize = true,
                    valueColor = if (it > 0) colors.error else colors.tertiary
                )
            }
        }
    }
}

@Composable
private fun TuitionLineCard(line: TuitionLine) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = line.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                line.subtitle?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                line.extra?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = plainText(it) ?: it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = formatMoney(line.amount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                textAlign = TextAlign.End
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Hộp thoại thanh toán học phí
// ---------------------------------------------------------------------------

@Composable
private fun PaymentDialog(
    state: TuitionUiState,
    onDismiss: () -> Unit,
    onPay: (TuitionBill, String, Double?) -> Unit,
    onDismissPaymentError: () -> Unit,
    onDismissBillsError: () -> Unit,
    onRetryBills: () -> Unit,
    onReportPaymentError: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val bills: TuitionBills? = state.bills
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var selectedBankId by rememberSaveable { mutableStateOf<String?>(null) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.banks) {
        if (selectedBankId == null || state.banks.none { it.id == selectedBankId }) {
            selectedBankId = state.banks.firstOrNull()?.id
        }
    }

    val billItems = bills?.bills.orEmpty()
    val selectedIndex = billItems.indexOfFirst { billKey(it, billItems.indexOf(it)) == selectedKey }
    val selectedBill = billItems.getOrNull(selectedIndex)
    val paymentBlocked = bills == null ||
        !bills.isInPaymentPeriod ||
        !bills.message.isNullOrBlank()

    LaunchedEffect(selectedKey) {
        validationError = null
        if (selectedBill?.isChoNhapSoTien == true) {
            amountText = plainAmount(selectedBill.phaiThu)
        } else {
            amountText = ""
        }
    }

    Dialog(onDismissRequest = { if (!state.paying) onDismiss() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)
                ) {
                    Text(
                        text = "Thanh toán học phí",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Chọn phiếu báo học phí và ngân hàng thanh toán.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Phần nội dung cuộn được, phần nút hành động luôn cố định ở dưới.
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    if (state.loadingBills && bills == null) {
                    LoadingBox()
                } else if (state.billsError != null && bills == null) {
                    NoticeBanner(
                        text = state.billsError,
                        isError = true,
                        onDismiss = onDismissBillsError
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onRetryBills,
                        enabled = !state.loadingBills,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.loadingBills) {
                            InlineSpinner(color = colors.onPrimary)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Thử lại")
                    }
                } else if (bills == null) {
                    MessageBox(
                        title = "Chưa có dữ liệu thanh toán",
                        message = "Không tải được danh sách phiếu báo học phí.",
                        icon = Icons.Default.Info
                    )
                } else {
                    if (state.loadingBills) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                    }
                    if (state.billsError != null) {
                        NoticeBanner(
                            text = state.billsError,
                            isError = true,
                            onDismiss = onDismissBillsError
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    if (!bills.isInPaymentPeriod) {
                        NoticeBanner(
                            text = "Hiện không trong thời gian thanh toán học phí.",
                            isError = true
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    portalMessage(bills.message)?.let { msg ->
                        NoticeBanner(text = msg, isError = true)
                        Spacer(Modifier.height(8.dp))
                    }
                    portalMessage(bills.errorMessage)?.let { msg ->
                        NoticeBanner(text = msg, isError = true)
                        Spacer(Modifier.height(8.dp))
                    }

                    if (billItems.isEmpty() && bills.ktxBills.isEmpty()) {
                        InfoNote(text = "Không có phiếu báo học phí nào cần thanh toán.")
                        Spacer(Modifier.height(8.dp))
                    }

                    if (billItems.isNotEmpty()) {
                        SectionTitle(text = "Phiếu báo học phí")
                        billItems.forEachIndexed { index, bill ->
                            val key = billKey(bill, index)
                            val selected = selectedKey == key
                            BillRow(
                                bill = bill,
                                selected = selected,
                                enabled = !state.paying && !paymentBlocked,
                                onClick = {
                                    selectedKey = if (selected) null else key
                                    validationError = null
                                    onDismissPaymentError()
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }

                    if (selectedBill?.isChoNhapSoTien == true) {
                        Spacer(Modifier.height(2.dp))
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { value ->
                                amountText = value.filter { it.isDigit() || it == '.' || it == ',' }
                                validationError = null
                            },
                            label = { Text("Số tiền thanh toán (đ)") },
                            singleLine = true,
                            enabled = !state.paying,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    if (bills.ktxBills.isNotEmpty()) {
                        SectionTitle(text = "Phiếu báo KTX")
                        bills.ktxBills.forEach { bill ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceContainerLow
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = bill.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface
                                    )
                                    bill.chiTiet?.takeIf { it.isNotBlank() }?.let {
                                        Text(
                                            text = plainText(it) ?: it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    KeyValueRow(label = "Phải thu", value = formatMoney(bill.phaiThu))
                                }
                            }
                        }
                    }

                    if (state.banks.isNotEmpty()) {
                        SectionTitle(text = "Ngân hàng thanh toán")
                        SimpleDropdown(
                            label = "Chọn ngân hàng",
                            options = state.banks.map { it.id to it.name },
                            selectedId = selectedBankId,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.paying,
                            onSelect = {
                                selectedBankId = it
                                validationError = null
                                onDismissPaymentError()
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    validationError?.let {
                        NoticeBanner(text = it, isError = true)
                        Spacer(Modifier.height(8.dp))
                    }
                    state.paymentError?.let {
                        NoticeBanner(
                            text = it,
                            isError = true,
                            onDismiss = onDismissPaymentError
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Button(
                        onClick = {
                            validationError = null
                            onDismissPaymentError()
                            val bill = selectedBill
                            if (paymentBlocked) {
                                validationError = "Hiện không thể thanh toán học phí trực tuyến."
                                return@Button
                            }
                            if (bill == null) {
                                validationError = "Vui lòng chọn phiếu cần thanh toán."
                                return@Button
                            }
                            val bankId = selectedBankId.orEmpty()
                            if (state.banks.isNotEmpty() && bankId.isBlank()) {
                                validationError = "Vui lòng chọn ngân hàng thanh toán."
                                return@Button
                            }
                            var amountToSend: Double? = null
                            if (bill.isChoNhapSoTien) {
                                val parsed = parseAmountInput(amountText)
                                if (parsed == null || parsed <= 0.0) {
                                    validationError = "Vui lòng nhập số tiền thanh toán hợp lệ."
                                    return@Button
                                }
                                amountToSend = parsed
                            }
                            onPay(bill, bankId, amountToSend)
                        },
                        enabled = bills != null && !state.paying && !state.loadingBills,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (state.paying) {
                            InlineSpinner(color = colors.onPrimary)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (state.paying) "Đang tạo giao dịch..." else "Thanh toán")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val eduBillUrl = bills?.eduBillUrl?.takeIf { it.isNotBlank() }
                        if (eduBillUrl != null && bills?.isInPaymentPeriod == true) {
                            OutlinedButton(
                                onClick = {
                                    val valid = eduBillUrl.startsWith("http://", true) ||
                                        eduBillUrl.startsWith("https://", true)
                                    if (valid) {
                                        runCatching { uriHandler.openUri(eduBillUrl) }.onFailure {
                                            onReportPaymentError("Không mở được liên kết thanh toán EduBill.")
                                        }
                                    } else {
                                        onReportPaymentError("Liên kết thanh toán EduBill không hợp lệ.")
                                    }
                                },
                                enabled = !state.paying,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = bills?.buttonTitle?.takeIf { it.isNotBlank() }
                                        ?: "Thanh toán EduBill",
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(
                            onClick = onDismiss,
                            enabled = !state.paying
                        ) {
                            Text("Đóng")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillRow(
    bill: TuitionBill,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLowest,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                enabled = enabled
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) colors.onPrimaryContainer else colors.onSurface
                )
                val meta = buildList {
                    bill.soPhieuBao?.takeIf { it.isNotBlank() }?.let { add("Số phiếu: $it") }
                    bill.maLoaiThu?.takeIf { it.isNotBlank() }?.let { add("Loại thu: $it") }
                }.joinToString(" • ")
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant
                    )
                }
                bill.chiTiet?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = plainText(it) ?: it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.85f) else colors.onSurfaceVariant
                    )
                }
                if (bill.isChoNhapSoTien) {
                    Text(
                        text = "Có thể nhập số tiền cần thanh toán",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.onPrimaryContainer else colors.tertiary
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatMoney(bill.phaiThu),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) colors.onPrimaryContainer else colors.primary,
                textAlign = TextAlign.End
            )
        }
    }
}

private fun billKey(bill: TuitionBill, index: Int): String =
    bill.soPhieuBao?.takeIf { it.isNotBlank() }?.let { "$it#$index" } ?: "index#$index"

/** Portal đôi khi trả mã thông điệp dạng HẰNG_SỐ; đổi các mã đã biết sang câu tiếng Việt. */
private fun portalMessage(raw: String?): String? {
    val text = plainText(raw) ?: return null
    return PORTAL_MESSAGES[text] ?: text
}

private val PORTAL_MESSAGES = mapOf(
    "NGOAI_THOI_GIAN_CHO_PHEP_DONG_HP" to "Ngoài thời gian cho phép đóng học phí."
)

/** Chuyển số tiền sang chuỗi chỉ gồm chữ số để đưa vào ô nhập. */
private fun plainAmount(value: Double?): String {
    if (value == null) return ""
    return if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
}

/** Người dùng có thể nhập "1.500.000" hoặc "1500000"; bỏ mọi ký tự phân cách. */
private fun parseAmountInput(raw: String): Double? {
    val digits = raw.filter { it.isDigit() }
    if (digits.isEmpty()) return null
    return digits.toDoubleOrNull()
}
