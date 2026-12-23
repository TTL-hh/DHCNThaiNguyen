/**
 * Màn hình Đăng ký môn nguyện vọng và Các khoản đóng nộp (phiếu nộp tiền).
 */
package vn.edu.dhcnthainguyen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.PaymentReceipt
import vn.edu.dhcnthainguyen.data.WishRegisteredItem

@Composable
fun WishRegistrationScreen(
    state: WishRegistrationUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSubject: (String) -> Unit,
    onSelectGroup: (String) -> Unit,
    onLyDoChange: (String) -> Unit,
    onThuChange: (Int) -> Unit,
    onTietBdChange: (Int?) -> Unit,
    onSubmit: () -> Unit,
    onDelete: (WishRegisteredItem) -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Đăng ký môn nguyện vọng",
                subtitle = displayName,
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing || state.submitting,
                onBack = onBack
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
            if (state.loaded && state.error != null) {
                item(key = "refresh_error") {
                    ErrorBanner(message = state.error)
                }
            }

            when {
                state.loading && !state.loaded -> {
                    item(key = "loading") { LoadingBox() }
                }
                state.error != null && !state.loaded -> {
                    item(key = "error") {
                        MessageBox(
                            title = "Không tải được nguyện vọng",
                            message = state.error,
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                else -> {
                    if (state.refreshing) {
                        item(key = "refreshing") { LoadingBox() }
                    }
                    item(key = "period") {
                        InfoNote(
                            text = if (state.registered.isTrongThoiGianDangKy) {
                                "Đang trong thời gian đăng ký nguyện vọng."
                            } else {
                                "Hiện không trong thời gian đăng ký nguyện vọng; bạn chỉ có thể xem danh sách đã đăng ký."
                            }
                        )
                    }
                    item(key = "form") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Chọn môn và nhóm tổ",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(10.dp))
                                val subjectOptions = state.catalog.subjects.map {
                                    it.maMon.orEmpty() to it.optionLabel
                                }
                                SimpleDropdown(
                                    label = "Chọn môn học",
                                    options = subjectOptions,
                                    selectedId = state.selectedMaMon,
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = state.isInRegistrationPeriod && !state.submitting,
                                    onSelect = onSelectSubject
                                )
                                Spacer(Modifier.height(8.dp))
                                val groupOptions = state.groupsForSelected.map { it.key to it.label }
                                SimpleDropdown(
                                    label = "Chọn nhóm tổ",
                                    options = groupOptions,
                                    selectedId = state.selectedGroupKey,
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = state.isInRegistrationPeriod && !state.submitting && groupOptions.isNotEmpty(),
                                    onSelect = onSelectGroup
                                )
                                val group = state.selectedGroup
                                if (group != null && state.registered.isKiemTraCtdt && !group.isCtdt) {
                                    Spacer(Modifier.height(8.dp))
                                    ErrorBanner(message = "Nhóm tổ này ngoài chương trình đào tạo, không thể đăng ký.")
                                }
                                if (state.catalog.isShowTime || state.catalog.timeSlots.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Thời gian dự kiến",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    if (state.catalog.timeSlots.isNotEmpty()) {
                                        Text(
                                            text = "Tiết học: " + state.catalog.timeSlots.joinToString(", "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SimpleDropdown(
                                            label = "Thứ",
                                            options = (2..8).map { it.toString() to "Thứ $it" },
                                            selectedId = state.thu.toString(),
                                            modifier = Modifier.weight(1f),
                                            enabled = state.isInRegistrationPeriod && !state.submitting,
                                            onSelect = { value -> value.toIntOrNull()?.let(onThuChange) }
                                        )
                                        SimpleDropdown(
                                            label = "Tiết bắt đầu",
                                            options = listOf("" to "Không chọn") +
                                                (1..15).map { it.toString() to "Tiết $it" },
                                            selectedId = state.tietBd?.toString() ?: "",
                                            modifier = Modifier.weight(1f),
                                            enabled = state.isInRegistrationPeriod && !state.submitting,
                                            onSelect = { value -> onTietBdChange(value.toIntOrNull()) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = state.lyDo,
                                    onValueChange = onLyDoChange,
                                    label = { Text("Lý do (nếu có)") },
                                    enabled = state.isInRegistrationPeriod && !state.submitting,
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                val canSubmit = state.isInRegistrationPeriod &&
                                    !state.submitting &&
                                    state.selectedSubject != null &&
                                    state.selectedGroup != null &&
                                    !(state.registered.isKiemTraCtdt && state.selectedGroup?.isCtdt == false) &&
                                    !(state.catalog.isShowTime && state.tietBd == null)
                                Button(
                                    onClick = onSubmit,
                                    enabled = canSubmit,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (state.submitting) {
                                        InlineSpinner(modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Send,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(if (state.submitting) "Đang gửi..." else "Gửi đăng ký")
                                }
                            }
                        }
                    }

                    item(key = "registered_title") {
                        SectionTitle(
                            text = "Nguyện vọng đã đăng ký (${state.registered.items.size})"
                        )
                    }

                    if (state.registered.items.isEmpty()) {
                        item(key = "registered_empty") {
                            MessageBox(
                                title = "Chưa có nguyện vọng",
                                message = "Bạn chưa gửi đăng ký môn nguyện vọng nào.",
                                icon = Icons.Default.Info
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = state.registered.items,
                            key = { index, item ->
                                "wish-${item.idMonNguyenVong ?: index}-$index"
                            }
                        ) { _, item ->
                            WishRegisteredCard(
                                item = item,
                                deleting = state.deletingId != null && state.deletingId == item.idMonNguyenVong,
                                enabled = state.deletingId == null && state.isInRegistrationPeriod,
                                onDelete = { onDelete(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WishRegisteredCard(
    item: WishRegisteredItem,
    deleting: Boolean,
    enabled: Boolean,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val approved = item.trangThaiXl == 2
    val rejected = item.trangThaiXl == 3
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.subjectName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    item.maMon?.takeIf { it.isNotBlank() }?.let { code ->
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        approved -> colors.tertiaryContainer
                        rejected -> colors.errorContainer
                        else -> colors.secondaryContainer
                    }
                ) {
                    Text(
                        text = item.statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            approved -> colors.onTertiaryContainer
                            rejected -> colors.onErrorContainer
                            else -> colors.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            val details = buildList {
                item.maNhom?.takeIf { it.isNotBlank() }?.let { add("Nhóm: $it") }
                item.toTh?.takeIf { it.isNotBlank() }?.let { add("Tổ: $it") }
                item.hocKy?.takeIf { it.isNotBlank() }?.let { add("Học kỳ: $it") }
                if (item.thu != null) add("Thứ ${item.thu}${item.tietBd?.let { " - tiết $it" } ?: ""}")
                item.ngayYeuCau?.takeIf { it.isNotBlank() }?.let { add("Ngày gửi: $it") }
            }
            details.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            item.lyDo?.takeIf { it.isNotBlank() }?.let { reason ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Lý do: $reason",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (item.isChoPhepXoa) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onDelete,
                    enabled = enabled || deleting,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (deleting) {
                        InlineSpinner(modifier = Modifier.size(16.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (deleting) "Đang xoá..." else "Xoá nguyện vọng")
                }
            }
        }
    }
}

@Composable
fun PaymentReceiptsScreen(
    state: PaymentReceiptsUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onDownload: (PaymentReceipt, PaymentPdfMode) -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Các khoản đóng nộp",
                subtitle = displayName,
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing || state.downloadingKey != null,
                onBack = onBack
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
            if (state.loaded && state.error != null) {
                item(key = "refresh_error") {
                    ErrorBanner(message = state.error)
                }
            }

            when {
                state.loading && !state.loaded -> {
                    item(key = "loading") { LoadingBox() }
                }
                state.error != null && !state.loaded -> {
                    item(key = "error") {
                        MessageBox(
                            title = "Không tải được phiếu nộp tiền",
                            message = state.error,
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                state.loaded && state.items.isEmpty() -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Chưa có khoản đóng nộp",
                            message = "Portal chưa có phiếu nộp tiền nào cho tài khoản này.",
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                else -> {
                    if (state.refreshing) {
                        item(key = "refreshing") { LoadingBox() }
                    }
                    itemsIndexed(
                        items = state.items,
                        key = { index, item ->
                            "receipt-${item.idPhieuBao ?: item.soPhieuBao ?: index}-$index"
                        }
                    ) { _, item ->
                        PaymentReceiptCard(
                            item = item,
                            downloadingKey = state.downloadingKey,
                            onDownload = { mode -> onDownload(item, mode) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentReceiptCard(
    item: PaymentReceipt,
    downloadingKey: String?,
    onDownload: (PaymentPdfMode) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            KeyValueRow("Học kỳ", item.hocKy?.takeIf { it.isNotBlank() } ?: "--")
            KeyValueRow("Số chứng từ", item.soChungTu?.takeIf { it.isNotBlank() } ?: "--")
            KeyValueRow("Ngày thu chi", item.ngayThuChi?.takeIf { it.isNotBlank() } ?: "--")
            KeyValueRow("Phải thu", formatMoney(item.phaiThu))
            KeyValueRow("Tiền phiếu thu", formatMoney(item.tienPhieuThu), emphasize = true)
            Spacer(Modifier.height(8.dp))
            val busy = downloadingKey != null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentPdfMode.entries.forEach { mode ->
                    val key = "${item.idPhieuBao.orEmpty()}-${mode.name}"
                    val loading = downloadingKey == key
                    OutlinedButton(
                        onClick = { onDownload(mode) },
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        if (loading) {
                            InlineSpinner(modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Đang tạo...")
                        } else {
                            Text(if (mode == PaymentPdfMode.DETAIL) "Xem chi tiết" else "In ${mode.label}")
                        }
                    }
                }
            }
        }
    }
}
