/**
 * Màn hình Lịch thi: chọn học kỳ, chuyển thi cuối kỳ/giữa kỳ, nhóm lịch theo ngày, hiển thị lịch hoàn thi, ghi chú và cảnh báo.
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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.ExamItem
import vn.edu.dhcnthainguyen.data.Semester

@Composable
fun ExamsScreen(
    state: ExamUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSemester: (Semester) -> Unit,
    onSelectMidterm: (Boolean) -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Lịch thi",
                subtitle = state.selected?.tenHocKy ?: displayName,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.loadingData
            )
        }
    ) { innerPadding ->
        val data = state.data
        val sortedItems = remember(data) { data?.items.orEmpty().sortedBy { it.sortKey } }
        val dateGroups = remember(sortedItems) {
            sortedItems.groupBy { it.ngayThi?.trim().orEmpty() }.toList()
        }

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
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !state.midterm,
                                onClick = { onSelectMidterm(false) },
                                enabled = !state.loadingData,
                                label = { Text("Thi cuối kỳ") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                            FilterChip(
                                selected = state.midterm,
                                onClick = { onSelectMidterm(true) },
                                enabled = !state.loadingData,
                                label = { Text("Thi giữa kỳ") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            if (state.loadingData) {
                item(key = "loading_data") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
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
                            title = "Không tải được lịch thi",
                            message = state.error,
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                data == null -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Chưa có lịch thi",
                            message = "Học kỳ này chưa có dữ liệu lịch thi.",
                            icon = Icons.Default.DateRange
                        )
                    }
                }

                else -> {
                    val note = plainText(data.note)
                    if (note != null) {
                        item(key = "note") { InfoNote(text = note) }
                    }
                    val noTuitionNote = plainText(data.noTuitionNote)
                    if (noTuitionNote != null) {
                        item(key = "no_tuition_note") { InfoNote(text = noTuitionNote) }
                    }

                    if (sortedItems.isEmpty() && data.makeUpItems.isEmpty()) {
                        item(key = "empty_list") {
                            MessageBox(
                                title = if (data.giuaKy) "Không có lịch thi giữa kỳ" else "Không có lịch thi",
                                message = "Chưa có lịch thi nào được công bố cho học kỳ này.",
                                icon = Icons.Default.DateRange
                            )
                        }
                    }

                    dateGroups.forEach { (date, items) ->
                        item(key = "date_$date") {
                            Text(
                                text = formatIsoDate(date).ifBlank { "Chưa xác định ngày" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                            )
                        }
                        itemsIndexed(
                            items = items,
                            key = { index, item ->
                                "exam-$date-${item.maMon}-${item.nhomThi}-${item.toThi}-${item.maPhong}-$index"
                            }
                        ) { _, item ->
                            ExamCard(item)
                        }
                    }

                    if (data.makeUpItems.isNotEmpty()) {
                        item(key = "makeup_title") {
                            Text(
                                text = data.makeUpTitle?.takeIf { it.isNotBlank() } ?: "Lịch thi hoàn thi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp, start = 2.dp)
                            )
                        }
                        itemsIndexed(
                            items = data.makeUpItems,
                            key = { index, item ->
                                "makeup-${item.maMon}-${item.ngayThi}-${item.maPhong}-$index"
                            }
                        ) { _, item ->
                            ExamCard(item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamCard(item: ExamItem) {
    val colors = MaterialTheme.colorScheme
    val roomText = listOfNotNull(
        item.maPhong?.takeIf { it.isNotBlank() }?.let { "Phòng $it" },
        item.diaDiemThi?.takeIf { it.isNotBlank() },
        item.maCoSo?.takeIf { it.isNotBlank() }?.let { "Cơ sở $it" }
    ).distinct().joinToString(" • ")

    val timeText = buildList {
        val date = formatIsoDate(item.ngayThi)
        if (date.isNotBlank()) add(date)
        item.gioBatDau?.takeIf { it.isNotBlank() }?.let { add(it) }
        item.soPhut?.takeIf { it.isNotBlank() }?.let { add("$it phút") }
    }.joinToString(" • ")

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
                        text = item.subjectName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    val meta = buildList {
                        item.maMon?.takeIf { it.isNotBlank() }?.let { add(it) }
                        item.nhomThi?.takeIf { it.isNotBlank() }?.let { add("Nhóm thi $it") }
                        item.toThi?.takeIf { it.isNotBlank() }?.let { add("Tổ $it") }
                        item.soTinChi?.takeIf { it.isNotBlank() }?.let { add("$it TC") }
                    }.joinToString(" • ")
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                item.soBaoDanh?.takeIf { it.isNotBlank() }?.let { sbd ->
                    Spacer(Modifier.width(8.dp))
                    InfoPill(
                        text = "SBD $sbd",
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer
                    )
                }
            }

            if (timeText.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface
                    )
                }
            }

            if (roomText.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = roomText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            val details = buildList {
                item.hinhThucThi?.takeIf { it.isNotBlank() }?.let { add("Hình thức: $it") }
                item.dotThi?.takeIf { it.isNotBlank() }?.let { add("Đợt thi: $it") }
                item.kyThi?.takeIf { it.isNotBlank() }?.let { add("Kỳ thi: $it") }
                item.ghepPhong?.takeIf { it.isNotBlank() }?.let { add("Ghép phòng: $it") }
                item.soThuTu?.takeIf { it.isNotBlank() }?.let { add("STT: $it") }
            }
            details.forEach { line ->
                Spacer(Modifier.height(3.dp))
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            val note = plainText(item.ghiChuDuThi)
            if (note != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Ghi chú dự thi: $note",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            val studentNote = plainText(item.ghiChuSv)
            if (studentNote != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Ghi chú: $studentNote",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.tertiary
                )
            }
            val banned = plainText(item.camThi)
            if (banned != null) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = colors.onErrorContainer,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = banned,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
