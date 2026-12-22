/**
 * Màn hình Kết quả tốt nghiệp: hai tab Kết quả tốt nghiệp và Xét tiền tốt nghiệp,
 * hiển thị thông tin tổng hợp, môn chưa đạt và danh sách hồ sơ/nhóm tự chọn.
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.GraduationResult
import vn.edu.dhcnthainguyen.data.GraduationSubject

enum class GraduationTab(val label: String, val isGraduation: Boolean) {
    GRADUATION("Kết quả tốt nghiệp", true),
    PRE_GRADUATION("Xét tiền tốt nghiệp", false)
}

@Composable
fun GraduationScreen(
    state: GraduationUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectTab: (GraduationTab) -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Kết quả tốt nghiệp",
                subtitle = displayName,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing
            )
        }
    ) { innerPadding ->
        val result = state.results[state.tab]

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "tabs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GraduationTab.entries.forEach { tab ->
                        FilterChip(
                            selected = state.tab == tab,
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

            if (state.error != null && result != null) {
                item(key = "error") {
                    ErrorBanner(message = state.error)
                }
            }

            when {
                state.loading && result == null -> {
                    item(key = "loading") { LoadingBox() }
                }

                state.error != null && result == null -> {
                    item(key = "load_error") {
                        MessageBox(
                            title = "Không tải được kết quả tốt nghiệp",
                            message = state.error,
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                result == null || (!result.hasSummary && result.thongBao.isNullOrBlank()) -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Chưa có dữ liệu",
                            message = state.tab.let {
                                if (it.isGraduation) {
                                    "Chưa có kết quả xét tốt nghiệp hoặc dữ liệu chưa được cập nhật."
                                } else {
                                    "Chưa có kết quả xét tiền tốt nghiệp hoặc dữ liệu chưa được cập nhật."
                                }
                            },
                            icon = Icons.Default.School
                        )
                    }
                }

                else -> {
                    if (state.refreshing) {
                        item(key = "refreshing") {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    val message = result.thongBao?.let { plainText(it) ?: it }?.takeIf { it.isNotBlank() }
                    if (message != null) {
                        item(key = "thong_bao") {
                            InfoNote(text = message)
                        }
                    }

                    val rows = graduationRows(result)
                    if (rows.isNotEmpty()) {
                        item(key = "summary") {
                            GraduationSummaryCard(result, rows)
                        }
                    }

                    if (result.monChuaDat.isNotEmpty()) {
                        item(key = "mon_title") {
                            SectionTitle(text = "Môn học chưa đạt (${result.monChuaDat.size})")
                        }
                        item(key = "mon_list") {
                            GraduationSubjectsCard(result.monChuaDat)
                        }
                    }

                    if (result.hoSoConThieu.isNotEmpty()) {
                        item(key = "hs_thieu") {
                            GraduationListCard("Hồ sơ còn thiếu", result.hoSoConThieu)
                        }
                    }

                    if (result.hoSoDaNop.isNotEmpty()) {
                        item(key = "hs_nop") {
                            GraduationListCard("Hồ sơ đã nộp", result.hoSoDaNop)
                        }
                    }

                    if (result.nhomTuChon.isNotEmpty()) {
                        item(key = "nhom_tc") {
                            GraduationListCard("Nhóm tự chọn", result.nhomTuChon)
                        }
                    }
                }
            }
        }
    }
}

private fun graduationRows(result: GraduationResult): List<Pair<String, String>> = buildList {
    result.ketQua?.takeIf { it.isNotBlank() }?.let { add("Kết quả" to it) }
    result.xepLoai?.takeIf { it.isNotBlank() }?.let { add("Xếp loại" to it) }
    result.diemDieuKien?.takeIf { it.isNotBlank() }?.let { add("Điểm điều kiện" to it) }
    result.tinChiDieuKien?.let { add("Tín chỉ điều kiện" to formatCredits(it)) }
    result.diemTrungBinh?.let { add("Điểm trung bình" to formatCredits(it)) }
    result.tinChiTongCong?.let { add("Tín chỉ tổng cộng" to formatCredits(it)) }
    result.nganh?.takeIf { it.isNotBlank() }?.let { add("Ngành" to it) }
    result.khoaHoc?.takeIf { it.isNotBlank() }?.let { add("Khóa học" to it) }
    result.tenHe?.takeIf { it.isNotBlank() }?.let { add("Hệ đào tạo" to it) }
    result.tenLop?.takeIf { it.isNotBlank() }?.let { add("Lớp" to it) }
    result.ngayXet?.takeIf { it.isNotBlank() }?.let { add("Ngày xét" to formatIsoDate(it)) }
}

@Composable
private fun GraduationSummaryCard(result: GraduationResult, rows: List<Pair<String, String>>) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            rows.forEach { (label, value) ->
                KeyValueRow(
                    label = label,
                    value = value,
                    emphasize = label == "Kết quả" || label == "Xếp loại"
                )
            }
        }
    }
}

@Composable
private fun GraduationSubjectsCard(subjects: List<GraduationSubject>) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            subjects.forEachIndexed { index, subject ->
                if (index > 0) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                    Spacer(Modifier.height(10.dp))
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = subject.subjectName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    val meta = listOfNotNull(
                        subject.maMon?.takeIf { it.isNotBlank() },
                        subject.soTinChi?.takeIf { it.isNotBlank() }?.let { "$it TC" },
                        subject.diemThi?.takeIf { it.isNotBlank() }?.let { "Điểm: $it" },
                        subject.hocKy?.takeIf { it.isNotBlank() }?.let { "Học kỳ $it" }
                    ).joinToString(" • ")
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GraduationListCard(title: String, items: List<String>) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Spacer(Modifier.height(6.dp))
            items.forEach { item ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    BulletDot(modifier = Modifier.padding(top = 6.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
