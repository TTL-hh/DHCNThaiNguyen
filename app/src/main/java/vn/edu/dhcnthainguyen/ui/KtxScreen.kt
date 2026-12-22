/**
 * Màn hình Ký túc xá: xem trạng thái đăng ký, danh sách phòng trống, form đăng ký và danh sách đã đăng ký.
 */
package vn.edu.dhcnthainguyen.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.KtxRegistration
import vn.edu.dhcnthainguyen.data.KtxRoom
import vn.edu.dhcnthainguyen.data.KtxRoomBlock

enum class KtxTab(val label: String) {
    STATUS("Trạng thái"),
    ROOMS("Phòng trống"),
    REGISTER("Đăng ký"),
    REGISTERED("Đã đăng ký")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KtxScreen(
    state: KtxUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectTab: (KtxTab) -> Unit,
    onSelectRoom: (KtxRoom) -> Unit,
    onSubmitRegistration: () -> Unit,
    onRefreshRegisteredList: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Ký túc xá",
                subtitle = displayName,
                onRefresh = onRefresh,
                refreshing = state.loading,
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
            item(key = "tabs") {
                // FlowRow để chip tự xuống dòng thay vì bị ép hẹp gây chữ dọc trên màn hình nhỏ.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KtxTab.entries.forEach { tab ->
                        FilterChip(
                            selected = state.selectedTab == tab,
                            onClick = { onSelectTab(tab) },
                            label = { Text(tab.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            when (state.selectedTab) {
                KtxTab.STATUS -> {
                    item(key = "status") {
                        KtxStatusCard(state)
                    }
                }

                KtxTab.ROOMS -> {
                    if (state.rooms.isEmpty()) {
                        item(key = "rooms_empty") {
                            MessageBox(
                                title = "Chưa có phòng trống",
                                message = "Không có dãy phòng nào được mở đăng ký hoặc dữ liệu chưa được cập nhật.",
                                icon = Icons.Default.Info
                            )
                        }
                    } else {
                        items(state.rooms, key = { it.maDay ?: it.hashCode().toString() }) { block ->
                            KtxRoomBlockCard(
                                block = block,
                                onSelectRoom = onSelectRoom,
                                selectedRoom = state.selectedRoom
                            )
                        }
                    }
                }

                KtxTab.REGISTER -> {
                    item(key = "register_form") {
                        KtxRegisterFormCard(
                            selectedRoom = state.selectedRoom,
                            onSubmit = onSubmitRegistration,
                            submitting = state.submitting,
                            message = state.message,
                            isError = state.messageIsError
                        )
                    }
                }

                KtxTab.REGISTERED -> {
                    if (state.registered.isEmpty()) {
                        item(key = "registered_empty") {
                            MessageBox(
                                title = "Chưa có đăng ký",
                                message = "Bạn chưa đăng ký ký túc xá nào hoặc portal chưa trả về dữ liệu.",
                                icon = Icons.Default.Info
                            )
                        }
                    } else {
                        items(state.registered, key = { it.maDon ?: it.hashCode().toString() }) { reg ->
                            KtxRegistrationCard(reg)
                        }
                    }
                    item(key = "refresh_registered") {
                        OutlinedButton(
                            onClick = onRefreshRegisteredList,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tải lại danh sách")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KtxStatusCard(state: KtxUiState) {
    val colors = MaterialTheme.colorScheme
    val check = state.checkResult
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (check?.isRegistered == true) colors.tertiaryContainer else colors.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (check?.isRegistered == true) Icons.Default.CheckCircle else Icons.Default.Info,
                    contentDescription = null,
                    tint = if (check?.isRegistered == true) colors.onTertiaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (check?.isRegistered == true) "Đã đăng ký lưu trú" else "Chưa đăng ký lưu trú",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (check?.isRegistered == true) colors.onTertiaryContainer else colors.onSurface
                )
            }
            if (!check?.errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = check?.errorMessage ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.error
                )
            }
            if (check?.canRegisterWithoutDate == true) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Có thể đăng ký không theo ngày (liên hệ quản lý KTX để biết thêm chi tiết).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun KtxRoomBlockCard(
    block: KtxRoomBlock,
    onSelectRoom: (KtxRoom) -> Unit,
    selectedRoom: KtxRoom?
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Dãy ${block.maDay ?: "?"} • Tầng ${block.tangPhong ?: "?"}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Spacer(Modifier.height(10.dp))
            block.rooms.forEach { room ->
                val isSelected = room.maPhong == selectedRoom?.maPhong
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow,
                    onClick = { onSelectRoom(room) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = room.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) colors.onPrimaryContainer else colors.onSurface
                            )
                            if (!room.tenChatLuong.isNullOrBlank()) {
                                Text(
                                    text = room.tenChatLuong,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant
                                )
                            }
                        }
                        if (room.soCho != null) {
                            Text(
                                text = "${room.soCho} chỗ",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KtxRegisterFormCard(
    selectedRoom: KtxRoom?,
    onSubmit: () -> Unit,
    submitting: Boolean,
    message: String?,
    isError: Boolean
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Đăng ký ký túc xá",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Spacer(Modifier.height(12.dp))
            if (selectedRoom == null) {
                Text(
                    text = "Vui lòng chọn phòng ở tab \"Phòng trống\" trước khi đăng ký.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Phòng đã chọn: ${selectedRoom.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface
                )
                if (!selectedRoom.tenChatLuong.isNullOrBlank()) {
                    Text(
                        text = selectedRoom.tenChatLuong,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onSubmit,
                enabled = selectedRoom != null && !submitting,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (submitting) "Đang gửi..." else "Gửi đăng ký")
            }
            if (!message.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                NoticeBanner(
                    text = message,
                    isError = isError
                )
            }
        }
    }
}

@Composable
private fun KtxRegistrationCard(reg: KtxRegistration) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = reg.maDon?.takeIf { it.isNotBlank() }?.let { "Đơn $it" } ?: "Đơn đăng ký",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Spacer(Modifier.height(8.dp))
            reg.hoTen?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Sinh viên", value = it)
            }
            reg.maSv?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Mã sinh viên", value = it)
            }
            KeyValueRow(
                label = "Dãy phòng",
                value = reg.maDay?.takeIf { it.isNotBlank() } ?: "--"
            )
            KeyValueRow(
                label = "Phòng",
                value = reg.maPhong?.takeIf { it.isNotBlank() } ?: "--"
            )
            reg.tangPhong?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Tầng", value = it)
            }
            if (!reg.tuNgay.isNullOrBlank() || !reg.denNgay.isNullOrBlank()) {
                val tuNgay = formatIsoDate(reg.tuNgay).ifBlank { "?" }
                val denNgay = formatIsoDate(reg.denNgay).ifBlank { "?" }
                KeyValueRow(label = "Thời gian ở", value = "$tuNgay → $denNgay")
            }
            reg.ngayDangKy?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Ngày đăng ký", value = formatIsoDate(it))
            }
            val statusLabel = reg.trangThaiDon?.takeIf { it.isNotBlank() } ?: when (reg.trangThai) {
                0 -> "Chờ duyệt"
                1 -> "Đã duyệt"
                2 -> "Từ chối"
                else -> null
            }
            if (statusLabel != null) {
                KeyValueRow(label = "Trạng thái", value = statusLabel)
            }
            reg.ghiChuHuyDon?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Lý do hủy", value = it)
            }
        }
    }
}
