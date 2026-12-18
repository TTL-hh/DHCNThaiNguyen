/**
 * Màn hình Hóa đơn điện tử: chọn học kỳ, tìm kiếm, phân trang và tải/mở hóa đơn theo nhà cung cấp.
 */
package vn.edu.dhcnthainguyen.ui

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.InvoiceItem
import vn.edu.dhcnthainguyen.data.InvoiceProvider
import vn.edu.dhcnthainguyen.data.Semester

@Composable
fun InvoicesScreen(
    state: InvoicesUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSemester: (Semester) -> Unit,
    onSearch: (String) -> Unit,
    onLoadMore: () -> Unit,
    onDownload: (InvoiceItem) -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }
    var queryInput by rememberSaveable { mutableStateOf(state.query) }
    LaunchedEffect(state.query) { queryInput = state.query }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Hóa đơn điện tử",
                subtitle = state.selected?.tenHocKy ?: displayName,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing || state.loadingMore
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
                            enabled = !state.loading && !state.refreshing && !state.loadingMore,
                            onSelect = onSelectSemester
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = queryInput,
                            onValueChange = { queryInput = it },
                            label = { Text("Tìm kiếm hóa đơn") },
                            placeholder = { Text("Số hóa đơn, mã tra cứu, ghi chú...") },
                            singleLine = true,
                            enabled = !state.loading && !state.refreshing,
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (queryInput.isNotEmpty()) {
                                        IconButton(onClick = { queryInput = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Xoá nội dung tìm kiếm")
                                        }
                                    }
                                    IconButton(
                                        onClick = { onSearch(queryInput) },
                                        enabled = !state.loading && !state.refreshing
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = "Tìm kiếm")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearch(queryInput) }),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (state.provider != InvoiceProvider.UNKNOWN) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Nhà cung cấp hóa đơn: ${invoiceProviderLabel(state.provider)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            state.message?.let { message ->
                item(key = "message") {
                    NoticeBanner(
                        text = message,
                        isError = true,
                        onDismiss = onDismissMessage
                    )
                }
            }

            if (state.refreshing && state.items.isNotEmpty()) {
                item(key = "refreshing") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            if (state.error != null && state.items.isNotEmpty()) {
                item(key = "error") {
                    ErrorBanner(message = state.error)
                }
            }

            when {
                state.loading && state.items.isEmpty() -> {
                    item(key = "loading") { LoadingBox() }
                }

                state.error != null && state.items.isEmpty() -> {
                    item(key = "load_error") {
                        MessageBox(
                            title = "Không tải được hóa đơn",
                            message = state.error,
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                state.items.isEmpty() -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Không có hóa đơn",
                            message = if (state.query.isNotBlank()) {
                                "Không tìm thấy hóa đơn nào khớp với \"${state.query}\"."
                            } else {
                                "Chưa có hóa đơn điện tử nào được phát hành."
                            },
                            icon = Icons.Default.Info
                        )
                    }
                }

                else -> {
                    item(key = "count") {
                        Text(
                            text = "Hiển thị ${state.items.size}/${state.total} hóa đơn",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                    itemsIndexed(
                        items = state.items,
                        key = { index, item -> "invoice_${invoiceKey(item)}_$index" }
                    ) { _, item ->
                        InvoiceCard(
                            item = item,
                            provider = state.provider,
                            downloading = state.downloadingId != null &&
                                state.downloadingId == invoiceKey(item),
                            enabled = state.downloadingId == null,
                            onDownload = { onDownload(item) }
                        )
                    }
                    if (state.canLoadMore) {
                        item(key = "load_more") {
                            OutlinedButton(
                                onClick = onLoadMore,
                                enabled = !state.loadingMore && !state.loading && !state.refreshing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                if (state.loadingMore) {
                                    InlineSpinner()
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(if (state.loadingMore) "Đang tải thêm..." else "Tải thêm")
                            }
                        }
                    } else if (state.items.size >= state.total && state.total > 0) {
                        item(key = "all_loaded") {
                            Text(
                                text = "Đã hiển thị tất cả hóa đơn.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun invoiceKey(item: InvoiceItem): String =
    item.idPhieuThu ?: item.soHoaDon ?: item.codeHoaDon ?: "hd"

@Composable
private fun InvoiceCard(
    item: InvoiceItem,
    provider: InvoiceProvider,
    downloading: Boolean,
    enabled: Boolean,
    onDownload: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val title = item.soHoaDon?.takeIf { it.isNotBlank() }?.let { "Hóa đơn số $it" }
        ?: item.codeHoaDon?.takeIf { it.isNotBlank() }?.let { "Hóa đơn $it" }
        ?: "Hóa đơn điện tử"
    val note = plainText(item.ghiChu)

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val providerLabel = invoiceProviderLabel(provider)
                    if (providerLabel.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Nhà cung cấp: $providerLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                if (item.tienPhieuThu != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatMoney(item.tienPhieuThu),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        textAlign = TextAlign.End
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            item.codeHoaDon?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Mã tra cứu", value = it)
            }
            item.ngayLapHoaDon?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Ngày lập", value = formatPortalDate(it).ifBlank { formatIsoDate(it) })
            }
            item.ngayThuChi?.takeIf { it.isNotBlank() && it != item.ngayLapHoaDon }?.let {
                KeyValueRow(label = "Ngày thu", value = formatPortalDate(it).ifBlank { formatIsoDate(it) })
            }
            item.nguoiLapHoaDon?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Người lập", value = it)
            }
            if (item.maSinhVien != null || item.tenDayDu != null) {
                val student = listOfNotNull(
                    item.tenDayDu?.takeIf { it.isNotBlank() },
                    item.maSinhVien?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                KeyValueRow(label = "Sinh viên", value = student)
            }
            item.maLop?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Lớp", value = it)
            }
            if (note != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            val buttonLabel = if (provider == InvoiceProvider.MISA || provider == InvoiceProvider.WINTECH) {
                "Mở hóa đơn"
            } else {
                "Tải hóa đơn PDF"
            }
            Button(
                onClick = onDownload,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (downloading) {
                    InlineSpinner(color = colors.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (downloading) "Đang tải hóa đơn..." else buttonLabel)
            }
        }
    }
}
