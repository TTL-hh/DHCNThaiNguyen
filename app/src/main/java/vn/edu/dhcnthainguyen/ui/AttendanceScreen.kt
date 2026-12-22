/**
 * Màn hình Điểm danh: chọn học kỳ và xem lịch sử điểm danh từng buổi học kèm trạng thái.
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.AttendanceItem
import vn.edu.dhcnthainguyen.data.Semester

@Composable
fun AttendanceScreen(
    state: AttendanceUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSemester: (Semester) -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Điểm danh",
                subtitle = state.selected?.tenHocKy ?: displayName,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.loadingData
            )
        }
    ) { innerPadding ->
        val data = state.data
        val items = data?.items.orEmpty()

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
                            enabled = !state.loading && !state.loadingData,
                            onSelect = onSelectSemester
                        )
                    }
                }
            }

            if (state.error != null && data != null) {
                item(key = "error") {
                    ErrorBanner(message = state.error)
                }
            }

            when {
                state.loading && data == null -> {
                    item(key = "loading") { LoadingBox() }
                }

                state.error != null && data == null -> {
                    item(key = "load_error") {
                        MessageBox(
                            title = "Không tải được điểm danh",
                            message = state.error,
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                data == null || items.isEmpty() -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Chưa có dữ liệu điểm danh",
                            message = "Học kỳ này chưa có buổi điểm danh nào hoặc dữ liệu chưa được cập nhật.",
                            icon = Icons.Default.CheckCircle
                        )
                    }
                }

                else -> {
                    if (state.loadingData) {
                        item(key = "refreshing") {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                    item(key = "summary") {
                        val present = items.count { it.trangThaiDiemDanh == 0 }
                        Text(
                            text = "${items.size} buổi điểm danh • Có mặt $present buổi",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    itemsIndexed(
                        items = items,
                        key = { index, item ->
                            "${item.maHocPhan}-${item.ngayHoc}-${item.tietBd}-${index}"
                        }
                    ) { _, item ->
                        AttendanceCard(
                            item = item,
                            isShowTime = data.isShowNgayDiemDanh &&
                                !data.hiddenFields.contains("thoi_gian_diem_danh")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceCard(item: AttendanceItem, isShowTime: Boolean) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = attendanceStatusColors(item.trangThaiDiemDanh)
    val period = item.periodText

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = item.subjectName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                InfoPill(
                    text = item.statusLabel,
                    containerColor = container,
                    contentColor = content
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = listOfNotNull(
                    formatIsoDate(item.ngayHoc).takeIf { it.isNotEmpty() },
                    period.takeIf { it.isNotEmpty() }
                ).joinToString(" • "),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
            val code = item.maHocPhan?.takeIf { it.isNotBlank() }
            if (code != null && code != item.subjectName) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Mã học phần: $code",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            val room = item.phong?.takeIf { it.isNotBlank() }
            if (room != null) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Phòng $room",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            val lecturer = item.tenGiangVien?.takeIf { it.isNotBlank() }
            if (lecturer != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Giảng viên: $lecturer",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            val note = item.noiDungGd?.takeIf { it.isNotBlank() }
            if (note != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.tertiary
                )
            }
            val time = item.thoiGianDiemDanh?.takeIf { it.isNotBlank() }
            if (isShowTime && time != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Thời gian điểm danh: $time",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun attendanceStatusColors(status: Int?): Pair<Color, Color> {
    val colors = MaterialTheme.colorScheme
    return when (status) {
        0 -> colors.tertiaryContainer to colors.onTertiaryContainer
        1 -> colors.errorContainer to colors.onErrorContainer
        2 -> colors.secondaryContainer to colors.onSecondaryContainer
        3, 4 -> colors.primaryContainer to colors.onPrimaryContainer
        else -> colors.surfaceContainerHigh to colors.onSurfaceVariant
    }
}
