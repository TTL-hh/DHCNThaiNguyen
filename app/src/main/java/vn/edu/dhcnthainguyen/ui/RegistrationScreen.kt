/**
 * Màn hình Đăng ký môn học: lọc nhóm tổ/môn đã đăng ký, đăng ký hoặc hủy môn và hộp thoại xác nhận is_choose.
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.RegisteredCourse
import vn.edu.dhcnthainguyen.data.RegistrationGroup

@Composable
fun RegistrationScreen(
    state: RegistrationUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onRegister: (RegistrationGroup) -> Unit,
    onCancelGroup: (RegistrationGroup) -> Unit,
    onCancel: (RegisteredCourse) -> Unit,
    onConfirmPending: () -> Unit,
    onDismissPending: () -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }
    var tab by rememberSaveable { mutableStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var hideRegistered by rememberSaveable { mutableStateOf(false) }

    val data = state.data
    val normalizedQuery = query.trim().lowercase()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Đăng ký môn học",
                subtitle = data?.hocKyTitle ?: displayName,
                onBack = onBack,
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing || state.submittingId != null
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = tab == 0,
                                onClick = { tab = 0 },
                                label = { Text("Nhóm tổ học phần") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                            FilterChip(
                                selected = tab == 1,
                                onClick = { tab = 1 },
                                label = {
                                    Text(
                                        if (state.registered.isEmpty()) "Đã đăng ký"
                                        else "Đã đăng ký (${state.registered.size})"
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Tìm môn học") },
                            placeholder = { Text("Mã môn, tên môn, giảng viên...") },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Xoá nội dung tìm kiếm")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (tab == 0 && data != null && data.groups.any { it.isRegistered }) {
                            Spacer(Modifier.height(8.dp))
                            FilterChip(
                                selected = hideRegistered,
                                onClick = { hideRegistered = !hideRegistered },
                                label = { Text("Chỉ hiện nhóm chưa đăng ký") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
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

            if (data != null && !data.inPeriod) {
                item(key = "out_of_period") {
                    InfoNote(text = "Hiện không trong thời gian đăng ký môn học.")
                }
            }
            data?.note?.let { raw ->
                plainText(raw)?.let { note ->
                    item(key = "note") { InfoNote(text = note) }
                }
            }
            data?.minCredits?.takeIf { it > 0 }?.let { minCredits ->
                item(key = "min_credits") {
                    InfoNote(text = "Số tín chỉ tối thiểu cần đăng ký: $minCredits TC.")
                }
            }

            if (state.error != null && data != null) {
                item(key = "error") {
                    ErrorBanner(message = state.error)
                }
            }

            if (state.refreshing) {
                item(key = "refreshing") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            when {
                state.loading && data == null -> {
                    item(key = "loading") { LoadingBox() }
                }

                state.error != null && data == null && !state.refreshing -> {
                    item(key = "load_error") {
                        MessageBox(
                            title = "Không tải được đăng ký môn học",
                            message = state.error,
                            icon = Icons.Default.Warning,
                            onAction = onRefresh
                        )
                    }
                }

                tab == 0 -> {
                    if (data == null) {
                        item(key = "no_data") {
                            MessageBox(
                                title = "Chưa có dữ liệu đăng ký",
                                message = "Portal chưa trả về danh sách nhóm tổ học phần.",
                                icon = Icons.Default.Info
                            )
                        }
                    } else {
                        val groups = data.groups.filter { group ->
                            (!hideRegistered || !group.isRegistered) && group.matches(normalizedQuery)
                        }
                        item(key = "groups_title") {
                            Text(
                                text = "Nhóm tổ học phần (${groups.size}/${data.groups.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 2.dp)
                            )
                        }
                        if (groups.isEmpty()) {
                            item(key = "groups_empty") {
                                MessageBox(
                                    title = "Không có nhóm tổ phù hợp",
                                    message = if (normalizedQuery.isNotEmpty()) {
                                        "Không tìm thấy nhóm tổ học phần nào khớp với \"${query.trim()}\"."
                                    } else {
                                        "Chưa có nhóm tổ học phần nào được mở trong học kỳ này."
                                    },
                                    icon = Icons.Default.Info
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = groups,
                                key = { index, group ->
                                    "group_${group.idToHoc}_${group.maMon}_${group.nhomTo}_$index"
                                }
                            ) { _, group ->
                                RegistrationGroupCard(
                                    group = group,
                                    submitting = state.submittingId == registrationGroupKey(group),
                                    anySubmitting = state.submittingId != null,
                                    onRegister = { onRegister(group) },
                                    onCancel = { onCancelGroup(group) }
                                )
                            }
                        }
                    }
                }

                else -> {
                    val courses = state.registered.filter { it.matches(normalizedQuery) }
                    val totalCredits = state.registered.sumOf { it.soTc?.replace(",", ".")?.toDoubleOrNull() ?: 0.0 }
                    item(key = "registered_title") {
                        Text(
                            text = "Đã đăng ký ${state.registered.size} môn • ${formatCredits(totalCredits)} TC",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                    if (courses.isEmpty()) {
                        item(key = "registered_empty") {
                            MessageBox(
                                title = if (normalizedQuery.isNotEmpty()) "Không tìm thấy môn đã đăng ký" else "Chưa đăng ký môn nào",
                                message = if (normalizedQuery.isNotEmpty()) {
                                    "Không có môn nào khớp với \"${query.trim()}\"."
                                } else {
                                    "Bạn chưa đăng ký học phần nào trong học kỳ này."
                                },
                                icon = Icons.Default.Info
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = courses,
                            key = { index, course ->
                                "course_${course.idKqdk}_${course.idToHoc}_${course.maMon}_$index"
                            }
                        ) { _, course ->
                            RegisteredCourseCard(
                                course = course,
                                submitting = state.submittingId == registeredCourseKey(course),
                                anySubmitting = state.submittingId != null,
                                onCancel = { onCancel(course) }
                            )
                        }
                    }
                }
            }
        }
    }

    state.pendingConfirm?.let { pending ->
        AlertDialog(
            onDismissRequest = onDismissPending,
            title = { Text("Xác nhận") },
            text = {
                Column {
                    Text(
                        text = pending.serverMessage?.takeIf { it.isNotBlank() }
                            ?: "Bạn có chắc chắn muốn thực hiện thay đổi này?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = pending.subjectLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmPending) { Text("Đồng ý") }
            },
            dismissButton = {
                TextButton(onClick = onDismissPending) { Text("Huỷ") }
            }
        )
    }
}

private fun RegistrationGroup.matches(query: String): Boolean {
    if (query.isEmpty()) return true
    return listOfNotNull(maMon, tenMon, tenMonEg, nhomTo, tenGiangVien, lop, maPhong)
        .any { it.lowercase().contains(query) }
}

private fun RegisteredCourse.matches(query: String): Boolean {
    if (query.isEmpty()) return true
    return listOfNotNull(maMon, tenMon, nhomTo, tenGiangVien)
        .any { it.lowercase().contains(query) }
}

@Composable
private fun RegistrationGroupCard(
    group: RegistrationGroup,
    submitting: Boolean,
    anySubmitting: Boolean,
    onRegister: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(
            width = if (group.isRegistered) 1.5.dp else 1.dp,
            color = if (group.isRegistered) colors.primary else colors.outlineVariant.copy(alpha = 0.55f)
        ),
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
                        text = group.subjectName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    val meta = buildList {
                        group.maMon?.takeIf { it.isNotBlank() }?.let { add(it) }
                        group.nhomTo?.takeIf { it.isNotBlank() }?.let { add("Nhóm $it") }
                        group.soTc?.takeIf { it.isNotBlank() }?.let { add("$it TC") }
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
                if (group.isRegistered) {
                    Spacer(Modifier.width(8.dp))
                    InfoPill(
                        text = "Đã đăng ký",
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            group.tenGiangVien?.takeIf { it.isNotBlank() }?.let {
                DetailLine("Giảng viên", it)
            }
            group.maPhong?.takeIf { it.isNotBlank() }?.let {
                DetailLine("Phòng", it)
            }
            group.lop?.takeIf { it.isNotBlank() }?.let {
                DetailLine("Lớp", it)
            }
            val schedule = plainText(group.tkb)
            if (!schedule.isNullOrBlank()) {
                DetailLine("Thời khóa biểu", schedule)
            }
            val exam = plainText(group.lichThi)
            if (!exam.isNullOrBlank()) {
                DetailLine("Lịch thi", exam)
            }
            val capacity = buildList {
                group.siSo?.takeIf { it.isNotBlank() }?.let { add("Sĩ số: $it") }
                group.conLai?.takeIf { it.isNotBlank() && it != group.siSo }?.let { add("Còn lại: $it") }
            }.joinToString(" • ")
            if (capacity.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = capacity,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            group.hocPhi?.takeIf { it > 0 }?.let {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Học phí dự kiến: ${formatMoney(it)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface
                )
            }
            val note = plainText(group.note)
            if (!note.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.tertiary
                )
            }
            if (!group.enabled) {
                val reason = plainText(group.disabledReason)
                if (!reason.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            if (group.isRegistered) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = group.enabled && !anySubmitting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (submitting) {
                        InlineSpinner()
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (submitting) "Đang xử lý..." else "Huỷ đăng ký")
                }
            } else {
                Button(
                    onClick = onRegister,
                    enabled = group.enabled && !anySubmitting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (submitting) {
                        InlineSpinner(color = colors.onPrimary)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (submitting) "Đang xử lý..." else "Đăng ký")
                }
            }
        }
    }
}

@Composable
private fun RegisteredCourseCard(
    course: RegisteredCourse,
    submitting: Boolean,
    anySubmitting: Boolean,
    onCancel: () -> Unit
) {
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
            Text(
                text = course.subjectName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            val meta = buildList {
                course.maMon?.takeIf { it.isNotBlank() }?.let { add(it) }
                course.nhomTo?.takeIf { it.isNotBlank() }?.let { add("Nhóm $it") }
                course.soTc?.takeIf { it.isNotBlank() }?.let { add("$it TC") }
            }.joinToString(" • ")
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            course.tenGiangVien?.takeIf { it.isNotBlank() }?.let {
                DetailLine("Giảng viên", it)
            }
            course.ngayDangKy?.takeIf { it.isNotBlank() }?.let {
                DetailLine("Ngày đăng ký", formatPortalDate(it).ifBlank { it })
            }
            val note = plainText(course.note)
            if (!note.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.tertiary
                )
            }
            if (!course.canCancel) {
                val reason = plainText(course.cancelDisabledReason)
                if (!reason.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onCancel,
                enabled = course.canCancel && !anySubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (submitting) {
                    InlineSpinner()
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (submitting) "Đang xử lý..." else "Huỷ đăng ký")
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}
