/**
 * Màn hình Xem điểm: chọn học kỳ, hiển thị điểm trung bình học kỳ/tích lũy, điểm rèn luyện, xếp loại và bảng điểm từng môn (kể cả trạng thái bị ẩn điểm).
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.GradeComponent
import vn.edu.dhcnthainguyen.data.GradeSubject
import vn.edu.dhcnthainguyen.data.GradeTerm

@Composable
fun GradesScreen(
    state: GradesUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }
    var selectedTermIndex by rememberSaveable { mutableStateOf(0) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Xem điểm",
                subtitle = displayName,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing
            )
        }
    ) { innerPadding ->
        val result = state.result
        val terms = result?.terms.orEmpty()
        val safeIndex = selectedTermIndex.coerceIn(0, (terms.size - 1).coerceAtLeast(0))
        val selectedTerm = terms.getOrNull(safeIndex)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.refreshing && result != null) {
                item(key = "refreshing") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            if (state.error != null && result != null) {
                item(key = "error") {
                    ErrorBanner(message = state.error)
                }
            }

            result?.note?.let { raw ->
                plainText(raw)?.let { note ->
                    item(key = "note") { InfoNote(text = note) }
                }
            }
            result?.ghiChuXemDiem?.let { raw ->
                plainText(raw)?.let { note ->
                    item(key = "ghi_chu_xem_diem") { InfoNote(text = note) }
                }
            }

            when {
                state.loading && result == null -> {
                    item(key = "loading") { LoadingBox() }
                }

                state.error != null && result == null -> {
                    item(key = "load_error") {
                        MessageBox(
                            title = "Không tải được bảng điểm",
                            message = state.error,
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                result == null -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Chưa có dữ liệu điểm",
                            message = "Portal chưa trả về dữ liệu điểm.",
                            icon = Icons.Default.Info
                        )
                    }
                }

                terms.isEmpty() -> {
                    item(key = "no_terms") {
                        MessageBox(
                            title = if (result.blocked) "Chưa thể xem điểm" else "Chưa có điểm",
                            message = plainText(result.note)
                                ?: "Chưa có dữ liệu điểm học kỳ nào được công bố.",
                            icon = if (result.blocked) Icons.Default.Warning else Icons.Default.Info
                        )
                    }
                }

                else -> {
                    item(key = "term_chips") {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(terms) { index, term ->
                                val selected = index == safeIndex
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedTermIndex = index },
                                    label = { Text(term.title) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }

                    selectedTerm?.let { term ->
                        item(key = "term_summary_${term.hocKy ?: safeIndex}") {
                            TermSummaryCard(term)
                        }
                        term.ghiChuHocKy?.let { raw ->
                            plainText(raw)?.let { note ->
                                item(key = "term_note_${term.hocKy ?: safeIndex}") {
                                    InfoNote(text = note)
                                }
                            }
                        }

                        val subjects = term.subjects
                        item(key = "subjects_title_${term.hocKy ?: safeIndex}") {
                            SectionTitle(
                                text = if (subjects.isEmpty()) {
                                    "Danh sách môn học"
                                } else {
                                    "Danh sách môn học (${subjects.size})"
                                },
                                modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                            )
                        }
                        if (subjects.isEmpty()) {
                            item(key = "subjects_empty_${term.hocKy ?: safeIndex}") {
                                InfoNote(text = "Học kỳ này chưa có môn học nào.")
                            }
                        } else {
                            itemsIndexed(
                                items = subjects,
                                key = { index, subject ->
                                    "subject_${term.hocKy.orEmpty()}_${subject.maMon.orEmpty()}_${subject.nhomTo.orEmpty()}_$index"
                                }
                            ) { _, subject ->
                                SubjectCard(subject)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun valueOrDash(raw: String?): String =
    raw?.takeIf { it.isNotBlank() } ?: "-"

@Composable
private fun TermSummaryCard(term: GradeTerm) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.primaryContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = term.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimaryContainer
            )
            Spacer(Modifier.height(6.dp))
            SummaryKeyValueRow("ĐTB học kỳ (hệ 10)", valueOrDash(term.dtbHkHe10), colors.onPrimaryContainer)
            SummaryKeyValueRow("ĐTB học kỳ (hệ 4)", valueOrDash(term.dtbHkHe4), colors.onPrimaryContainer)
            SummaryKeyValueRow("Số TC đạt HK", valueOrDash(term.soTinChiDatHk), colors.onPrimaryContainer)
            SummaryKeyValueRow("Điểm RL học kỳ", valueOrDash(term.diemRlHk), colors.onPrimaryContainer)
            val rlClass = term.phanLoaiRlHk?.takeIf { it.isNotBlank() } ?: term.phanLoaiRlHkEg
            SummaryKeyValueRow("Phân loại RL", valueOrDash(rlClass), colors.onPrimaryContainer)
            val tkbClass = term.xepLoaiTkbHk?.takeIf { it.isNotBlank() } ?: term.xepLoaiTkbHkEg
            SummaryKeyValueRow("Xếp loại TKB HK", valueOrDash(tkbClass), colors.onPrimaryContainer)

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = colors.onPrimaryContainer.copy(alpha = 0.18f))
            Spacer(Modifier.height(8.dp))

            SummaryKeyValueRow("ĐTB tích lũy (hệ 10)", valueOrDash(term.dtbTichLuyHe10), colors.onPrimaryContainer)
            SummaryKeyValueRow("ĐTB tích lũy (hệ 4)", valueOrDash(term.dtbTichLuyHe4), colors.onPrimaryContainer)
            SummaryKeyValueRow("Số TC đạt tích lũy", valueOrDash(term.soTinChiDatTichLuy), colors.onPrimaryContainer)
            SummaryKeyValueRow("Điểm RL tích lũy", valueOrDash(term.diemRlHkTl), colors.onPrimaryContainer)
        }
    }
}

@Composable
private fun SummaryKeyValueRow(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = color.copy(alpha = 0.82f),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun SubjectCard(subject: GradeSubject) {
    val colors = MaterialTheme.colorScheme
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
                        text = subject.subjectName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    val meta = buildList {
                        subject.maMon?.takeIf { it.isNotBlank() }?.let { add(it) }
                        subject.nhomTo?.takeIf { it.isNotBlank() }?.let { add("Nhóm $it") }
                        subject.soTinChi?.takeIf { it.isNotBlank() }?.let { add("$it TC") }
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
                val resultLabel = when (subject.passed) {
                    true -> "Đạt"
                    false -> "Không đạt"
                    null -> subject.hienThiKetQua?.takeIf { it.isNotBlank() }
                }
                if (resultLabel != null) {
                    Spacer(Modifier.width(8.dp))
                    val container = when (subject.passed) {
                        true -> colors.tertiaryContainer
                        false -> colors.errorContainer
                        null -> colors.surfaceContainerHigh
                    }
                    val content = when (subject.passed) {
                        true -> colors.onTertiaryContainer
                        false -> colors.onErrorContainer
                        null -> colors.onSurfaceVariant
                    }
                    InfoPill(text = resultLabel, containerColor = container, contentColor = content)
                }
            }

            if (subject.khongTinhDiemTbtl) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Không tính vào điểm trung bình tích lũy",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            subject.chuyenDiemVeHocKy?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = plainText(it) ?: it,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            KeyValueRow(label = "Điểm thi", value = valueOrDash(subject.diemThi))
            KeyValueRow(label = "Điểm tổng kết", value = valueOrDash(subject.diemTk))
            KeyValueRow(label = "Điểm tổng kết (hệ 4)", value = valueOrDash(subject.diemTkSo))
            KeyValueRow(label = "Điểm chữ", value = valueOrDash(subject.diemTkChu))
            subject.diemK1?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = "Điểm K1", value = it)
            }

            if (subject.components.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Điểm thành phần",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                subject.components.forEach { component ->
                    ComponentRow(component)
                }
            }
        }
    }
}

@Composable
private fun ComponentRow(component: GradeComponent) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = component.name?.takeIf { it.isNotBlank() } ?: "Thành phần",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            component.weight?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = "Trọng số: $it",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = valueOrDash(component.score),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary
        )
    }
}
