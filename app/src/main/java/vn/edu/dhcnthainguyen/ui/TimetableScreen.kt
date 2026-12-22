/**
 * Màn hình Thời khóa biểu: chọn học kỳ/tuần, điều hướng tuần và hiển thị buổi học theo thứ/tiết, tô sáng buổi học hôm nay.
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.Semester
import vn.edu.dhcnthainguyen.data.TimetableItem
import vn.edu.dhcnthainguyen.data.TimetableWeek
import java.time.LocalDate

enum class TimetableMode(val label: String) {
    WEEK("Theo tuần"),
    SEMESTER("Cả học kỳ")
}

@Composable
fun TimetableScreen(
    state: TimetableUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSemester: (Semester) -> Unit,
    onSelectWeek: (Int) -> Unit,
    onSelectMode: (TimetableMode) -> Unit = {},
    onReloadSemester: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Thời khóa biểu",
                subtitle = displayName ?: state.selected?.tenHocKy,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.loadingData || state.loadingSemester
            )
        }
    ) { innerPadding ->
        val weeks = state.data?.weeks.orEmpty()
        val week = state.week
        val weekIndex = state.selectedWeek.coerceIn(0, (weeks.size - 1).coerceAtLeast(0))
        val sessions = remember(week) {
            week?.items.orEmpty().sortedWith(
                compareBy<TimetableItem>(
                    { it.thu ?: 99 },
                    { it.tietBatDau ?: 99 },
                    { it.gioBatDau.orEmpty() },
                    { it.maMon.orEmpty() }
                )
            )
        }
        val isSemesterMode = state.viewMode == TimetableMode.SEMESTER
        val semesterData = state.semesterData
        val semesterItems = remember(semesterData) { semesterData?.allItems.orEmpty() }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "filter") {
                FilterCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimetableMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.viewMode == mode,
                                onClick = { onSelectMode(mode) },
                                label = { Text(mode.label) },
                                enabled = !state.loading && !state.loadingData,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            if (isSemesterMode) {
                if (state.semesterError != null && semesterData != null) {
                    item(key = "semester_error_banner") {
                        ErrorBanner(message = state.semesterError)
                    }
                }
                when {
                    (state.loadingSemester || state.loading) && semesterData == null -> {
                        item(key = "semester_loading") { LoadingBox() }
                    }

                    state.semesterError != null && semesterData == null -> {
                        item(key = "semester_error") {
                            MessageBox(
                                title = "Không tải được thời khóa biểu học kỳ",
                                message = state.semesterError,
                                icon = Icons.Default.Warning,
                                onAction = onReloadSemester
                            )
                        }
                    }

                    semesterData == null || semesterItems.isEmpty() -> {
                        item(key = "semester_empty") {
                            MessageBox(
                                title = "Chưa có thời khóa biểu",
                                message = "Học kỳ này chưa có lịch học hoặc dữ liệu chưa được công bố.",
                                icon = Icons.Default.DateRange,
                                onAction = onReloadSemester
                            )
                        }
                    }

                    else -> {
                        if (state.loadingSemester) {
                            item(key = "semester_refreshing") {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                        item(key = "semester_title") {
                            Text(
                                text = "${semesterItems.size} buổi học trong học kỳ",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        itemsIndexed(
                            items = semesterItems,
                            key = { index, item ->
                                "sem-${item.idTkb ?: item.idToHoc ?: item.maMon}-${item.ngayHoc}-${item.tietBatDau}-${index}"
                            }
                        ) { _, item ->
                            TimetableSessionCard(item)
                        }
                    }
                }
            } else if (state.error != null && state.data != null) {
                item(key = "error") {
                    ErrorBanner(message = state.error)
                }
            }

            if (isSemesterMode) {
                // Đã xử lý nhánh học kỳ ở trên.
            } else when {
                state.loading && state.data == null -> {
                    item(key = "loading") { LoadingBox() }
                }

                state.error != null && state.data == null -> {
                    item(key = "load_error") {
                        MessageBox(
                            title = "Không tải được thời khóa biểu",
                            message = state.error,
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                state.data == null || weeks.isEmpty() -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Chưa có thời khóa biểu",
                            message = "Học kỳ này chưa có lịch học hoặc dữ liệu chưa được công bố.",
                            icon = Icons.Default.DateRange
                        )
                    }
                }

                else -> {
                    item(key = "week_nav") {
                        WeekNavigator(
                            week = week,
                            index = weekIndex,
                            total = weeks.size,
                            onPrev = { onSelectWeek(weekIndex - 1) },
                            onNext = { onSelectWeek(weekIndex + 1) }
                        )
                    }

                    item(key = "week_chips") {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(weeks) { index, item ->
                                val selected = index == weekIndex
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectWeek(index) },
                                    label = {
                                        Text(
                                            text = item.tuanHocKy?.takeIf { it.isNotBlank() }?.let { "Tuần $it" }
                                                ?: "Tuần ${index + 1}"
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

                    if (state.loadingData) {
                        item(key = "loading_data") {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    if (sessions.isEmpty()) {
                        item(key = "week_empty") {
                            MessageBox(
                                title = "Không có lịch học",
                                message = "Tuần này không có buổi học nào được xếp lịch.",
                                icon = Icons.Default.DateRange
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = sessions,
                            key = { index, item ->
                                "${item.idTkb ?: item.idToHoc ?: item.maMon}-${item.ngayHoc}-${item.tietBatDau}-${item.maPhong}-$index"
                            }
                        ) { _, item ->
                            TimetableSessionCard(item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}

@Composable
private fun WeekNavigator(
    week: TimetableWeek?,
    index: Int,
    total: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val title = week?.tenTuan?.takeIf { it.isNotBlank() }
        ?: week?.tuanHocKy?.takeIf { it.isNotBlank() }?.let { "Tuần $it" }
        ?: "Tuần ${index + 1}"
    val range = listOfNotNull(
        week?.ngayBatDau?.takeIf { it.isNotBlank() }?.let(::formatIsoDate),
        week?.ngayKetThuc?.takeIf { it.isNotBlank() }?.let(::formatIsoDate)
    ).joinToString(" - ")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrev, enabled = index > 0) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Tuần trước",
                    tint = if (index > 0) colors.onPrimaryContainer else colors.onPrimaryContainer.copy(alpha = 0.35f)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer
                )
                if (range.isNotEmpty()) {
                    Text(
                        text = range,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
            IconButton(onClick = onNext, enabled = index < total - 1) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Tuần sau",
                    tint = if (index < total - 1) colors.onPrimaryContainer else colors.onPrimaryContainer.copy(alpha = 0.35f)
                )
            }
        }
    }
}

@Composable
private fun TimetableSessionCard(item: TimetableItem) {
    val colors = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    val sessionDate = isoDateToLocalDate(item.ngayHoc)
    val isToday = sessionDate != null && sessionDate == today

    val periodText = remember(item.tietBatDau, item.soTiet) {
        val start = item.tietBatDau
        val count = item.soTiet
        when {
            start != null && count != null && count > 1 -> "Tiết $start-${start + count - 1}"
            start != null -> "Tiết $start"
            else -> ""
        }
    }
    val timeRange = remember(item.gioBatDau, item.gioKetThuc) {
        listOfNotNull(
            item.gioBatDau?.takeIf { it.isNotBlank() },
            item.gioKetThuc?.takeIf { it.isNotBlank() }
        ).joinToString(" - ")
    }
    val meta = remember(item.maMon, item.maNhom, item.nhomTo, item.soTinChi) {
        buildList {
            item.maMon?.takeIf { it.isNotBlank() }?.let { add(it) }
            val group = item.nhomTo?.takeIf { it.isNotBlank() } ?: item.maNhom?.takeIf { it.isNotBlank() }
            group?.let { add("Nhóm $it") }
            item.soTinChi?.takeIf { it.isNotBlank() }?.let { add("$it TC") }
        }.joinToString(" • ")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isToday) colors.surfaceContainerLowest else colors.surfaceContainerLow
        ),
        border = BorderStroke(
            width = if (isToday) 1.5.dp else 1.dp,
            color = if (isToday) colors.primary else colors.outlineVariant.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isToday) 1.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.width(82.dp)) {
                Text(
                    text = dayOfWeekLabel(item.thu),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
                val dateText = formatIsoDate(item.ngayHoc)
                if (dateText.isNotEmpty()) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (periodText.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = periodText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                }
                if (timeRange.isNotEmpty()) {
                    Text(
                        text = timeRange,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = item.subjectName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (isToday) {
                        Spacer(Modifier.width(6.dp))
                        InfoPill(
                            text = "Hôm nay",
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        )
                    }
                }
                if (meta.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                val room = listOfNotNull(
                    item.maPhong?.takeIf { it.isNotBlank() }?.let { "Phòng $it" },
                    item.diaChiCoSo?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (room.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = room,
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
                val note = item.ghiChu?.takeIf { it.isNotBlank() }
                if (note != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = plainText(note) ?: note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.tertiary
                    )
                }
            }
        }
    }
}
