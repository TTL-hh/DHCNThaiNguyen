/**
 * Màn hình Đánh giá rèn luyện sinh viên: chọn học kỳ, xem/nhập điểm tự đánh giá theo nhóm câu hỏi,
 * ghi chú và lưu kết quả lên portal.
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.Semester
import vn.edu.dhcnthainguyen.data.TrainingEvaluation
import vn.edu.dhcnthainguyen.data.TrainingGroup
import vn.edu.dhcnthainguyen.data.TrainingQuestion

@Composable
fun TrainingScreen(
    state: TrainingUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSemester: (Semester) -> Unit,
    onScoreChange: (String, String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Rèn luyện sinh viên",
                subtitle = state.selected?.tenHocKy ?: displayName,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.loadingData || state.saving
            )
        }
    ) { innerPadding ->
        val evaluation = state.evaluation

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
                            enabled = !state.loading && !state.loadingData && !state.saving,
                            onSelect = onSelectSemester
                        )
                    }
                }
            }

            state.message?.let { message ->
                item(key = "message") {
                    NoticeBanner(
                        text = message,
                        isError = state.messageIsError,
                        onDismiss = onDismissMessage
                    )
                }
            }

            if (state.error != null && evaluation != null) {
                item(key = "error") {
                    ErrorBanner(message = state.error)
                }
            }

            when {
                state.loading && evaluation == null -> {
                    item(key = "loading") { LoadingBox() }
                }

                state.error != null && evaluation == null -> {
                    item(key = "load_error") {
                        MessageBox(
                            title = "Không tải được đánh giá rèn luyện",
                            message = state.error,
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                evaluation == null -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Chưa có kết quả rèn luyện",
                            message = "Học kỳ này chưa có phiếu đánh giá rèn luyện hoặc dữ liệu chưa được công bố.",
                            icon = Icons.Default.WorkspacePremium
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
                        TrainingSummaryCard(evaluation)
                    }
                    if (evaluation.isReadOnly) {
                        item(key = "readonly_note") {
                            InfoNote(
                                text = "Phiếu đánh giá rèn luyện đang ở chế độ chỉ xem, bạn không thể chỉnh sửa."
                            )
                        }
                    } else if (!evaluation.canEditTuDanhGia) {
                        item(key = "noedit_note") {
                            InfoNote(
                                text = "Bạn không có quyền nhập điểm tự đánh giá cho học kỳ này."
                            )
                        }
                    }
                    items(
                        items = evaluation.groups,
                        key = { group -> group.key.ifBlank { group.hashCode().toString() } }
                    ) { group ->
                        TrainingGroupCard(
                            group = group,
                            scoreInputs = state.scoreInputs,
                            canEdit = evaluation.canEditTuDanhGia && !state.saving,
                            onScoreChange = onScoreChange
                        )
                    }
                    item(key = "note") {
                        TrainingNoteCard(
                            ghiChuSv = state.ghiChuSv,
                            enabled = !evaluation.isReadOnly && !state.saving,
                            onNoteChange = onNoteChange
                        )
                    }
                    item(key = "save") {
                        Button(
                            onClick = onSave,
                            enabled = !evaluation.isReadOnly && !state.saving,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.saving) {
                                InlineSpinner(modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Đang lưu...")
                            } else {
                                Text("Lưu kết quả đánh giá")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainingSummaryCard(evaluation: TrainingEvaluation) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.primaryContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Điểm rèn luyện",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = evaluation.diemRenLuyen?.let { formatCredits(it) } ?: "--",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer
                )
                Spacer(Modifier.width(12.dp))
                evaluation.xepLoaiRenLuyen?.takeIf { it.isNotBlank() }?.let { xepLoai ->
                    InfoPill(
                        text = xepLoai,
                        containerColor = colors.surfaceContainerLowest,
                        contentColor = colors.onPrimaryContainer
                    )
                }
            }
            if (evaluation.groups.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${evaluation.groups.sumOf { it.questions.size }} câu hỏi đánh giá",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun TrainingGroupCard(
    group: TrainingGroup,
    scoreInputs: Map<String, String>,
    canEdit: Boolean,
    onScoreChange: (String, String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = group.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            val groupStats = buildList {
                group.tongDiemToiDa?.let { add("Tối đa: ${formatCredits(it)}") }
                group.tongDiemTuDanhGia?.let { add("Tự đánh giá: ${formatCredits(it)}") }
                group.tongDiemCvht?.let { add("CVHT: ${formatCredits(it)}") }
                group.tongDiemKhoa?.let { add("Khoa: ${formatCredits(it)}") }
                group.tongDiemTruong?.let { add("Trường: ${formatCredits(it)}") }
            }.joinToString(" • ")
            if (groupStats.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = groupStats,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
            group.questions.forEachIndexed { index, question ->
                Spacer(Modifier.height(10.dp))
                TrainingQuestionRow(
                    index = index,
                    question = question,
                    scoreText = scoreInputs[question.key]
                        ?: question.diemTuDanhGia?.let { formatCredits(it) }
                        ?: "",
                    canEdit = canEdit,
                    onScoreChange = { value -> onScoreChange(question.key, value) }
                )
            }
        }
    }
}

@Composable
private fun TrainingQuestionRow(
    index: Int,
    question: TrainingQuestion,
    scoreText: String,
    canEdit: Boolean,
    onScoreChange: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = "${question.soThuTu?.takeIf { it.isNotBlank() } ?: (index + 1)}. ${question.noiDung.orEmpty()}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tối đa: ${question.diemToiDa?.let { formatCredits(it) } ?: "--"}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (canEdit) {
                OutlinedTextField(
                    value = scoreText,
                    onValueChange = onScoreChange,
                    label = { Text("Tự đánh giá") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(132.dp)
                )
            } else {
                Text(
                    text = "Tự đánh giá: ${scoreText.ifBlank { "--" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        val otherScores = buildList {
            question.diemCvht?.let { add("CVHT: ${formatCredits(it)}") }
            question.diemKhoa?.let { add("Khoa: ${formatCredits(it)}") }
            question.diemTruong?.let { add("Trường: ${formatCredits(it)}") }
        }.joinToString(" • ")
        if (otherScores.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = otherScores,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
        if (question.dsDiemCong.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Điểm cộng: ${question.dsDiemCong.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.tertiary
            )
        }
        if (question.dsDiemTru.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Điểm trừ: ${question.dsDiemTru.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.error
            )
        }
    }
}

@Composable
private fun TrainingNoteCard(
    ghiChuSv: String,
    enabled: Boolean,
    onNoteChange: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Ghi chú của sinh viên",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = ghiChuSv,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                minLines = 3,
                placeholder = { Text("Nhập ghi chú (nếu có)") }
            )
        }
    }
}
