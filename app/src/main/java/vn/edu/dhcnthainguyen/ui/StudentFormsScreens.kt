/**
 * Màn hình Gửi ý kiến, Cập nhật thông tin BHYT, Cập nhật lý lịch sinh viên và Khảo sát đánh giá.
 */
package vn.edu.dhcnthainguyen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import vn.edu.dhcnthainguyen.data.FeedbackItem
import vn.edu.dhcnthainguyen.data.HealthInsuranceForm
import vn.edu.dhcnthainguyen.data.InsuranceMember
import vn.edu.dhcnthainguyen.data.PROFILE_FIELDS
import vn.edu.dhcnthainguyen.data.PROFILE_SECTIONS
import vn.edu.dhcnthainguyen.data.ProfileFieldSpec
import vn.edu.dhcnthainguyen.data.StudentProfile
import vn.edu.dhcnthainguyen.data.SurveyChoice
import vn.edu.dhcnthainguyen.data.SurveyDetail
import vn.edu.dhcnthainguyen.data.SurveyGroup
import vn.edu.dhcnthainguyen.data.SurveyQuestion
import vn.edu.dhcnthainguyen.data.SurveyTarget

// ---------------------------------------------------------------------------
// Gửi ý kiến
// ---------------------------------------------------------------------------

@Composable
fun FeedbackScreen(
    state: FeedbackUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSubjectChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Gửi ý kiến",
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
                            text = "Gửi ý kiến mới",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        val categoryOptions = state.categories.map { it.id to it.name }
                        SimpleDropdown(
                            label = "Chọn phân loại",
                            options = categoryOptions,
                            selectedId = state.selectedCategoryId,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.submitting && categoryOptions.isNotEmpty(),
                            onSelect = onSelectCategory
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.chuDe,
                            onValueChange = onSubjectChange,
                            label = { Text("Chủ đề *") },
                            enabled = !state.submitting,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.noiDung,
                            onValueChange = onContentChange,
                            label = { Text("Nội dung *") },
                            enabled = !state.submitting,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onSubmit,
                            enabled = !state.submitting && !state.selectedCategoryId.isNullOrBlank() &&
                                state.chuDe.isNotBlank() && state.noiDung.isNotBlank(),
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
                            Text(if (state.submitting) "Đang gửi..." else "Gửi ý kiến")
                        }
                    }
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
                            title = "Không tải được ý kiến",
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
                    item(key = "history_title") {
                        SectionTitle(text = "Ý kiến đã gửi (${state.items.size})")
                    }
                    if (state.items.isEmpty()) {
                        item(key = "history_empty") {
                            MessageBox(
                                title = "Chưa có ý kiến",
                                message = "Bạn chưa gửi ý kiến nào đến nhà trường.",
                                icon = Icons.Default.Info
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = state.items,
                            key = { index, item -> "feedback-${item.id ?: index}-$index" }
                        ) { _, item ->
                            FeedbackItemCard(item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedbackItemCard(item: FeedbackItem) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                val replied = !item.noiDungTraLoi.isNullOrBlank()
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (replied) colors.tertiaryContainer else colors.secondaryContainer
                ) {
                    Text(
                        text = if (replied) "Đã trả lời" else "Đang xử lý",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (replied) colors.onTertiaryContainer else colors.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            val meta = buildList {
                item.tenNguoiGui?.takeIf { it.isNotBlank() }?.let { add("Người gửi: $it") }
                item.ngayGui?.takeIf { it.isNotBlank() }?.let { add("Ngày gửi: ${formatIsoDate(it)}") }
            }
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = meta.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            item.noiDung?.takeIf { it.isNotBlank() }?.let { content ->
                Spacer(Modifier.height(8.dp))
                Text(text = content, style = MaterialTheme.typography.bodyMedium)
            }
            item.noiDungTraLoi?.takeIf { it.isNotBlank() }?.let { reply ->
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Phản hồi của nhà trường",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(text = reply, style = MaterialTheme.typography.bodySmall)
                        item.ngayTraLoi?.takeIf { it.isNotBlank() }?.let { date ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Ngày trả lời: ${formatIsoDate(date)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// BHYT sinh viên
// ---------------------------------------------------------------------------

@Composable
fun HealthInsuranceScreen(
    state: HealthInsuranceUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onUpdateForm: ((HealthInsuranceForm) -> HealthInsuranceForm) -> Unit,
    onAddMember: () -> Unit,
    onRemoveMember: (Int) -> Unit,
    onSave: () -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Thông tin BHYT",
                subtitle = displayName,
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing || state.saving,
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
                            title = "Không tải được thông tin BHYT",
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
                    val form = state.form
                    val enabled = !state.saving
                    item(key = "main_form") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Thông tin bảo hiểm",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = form.maBhyt,
                                    onValueChange = { value ->
                                        onUpdateForm { it.copy(maBhyt = value) }
                                    },
                                    label = { Text("Mã BHYT *") },
                                    enabled = enabled,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Bệnh viện đăng ký khám chữa bệnh *",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                val hospitalOptions = state.data.hospitals.map { it.id to it.name }
                                SimpleDropdown(
                                    label = "Chọn bệnh viện",
                                    options = hospitalOptions,
                                    selectedId = form.idBenhVien.ifBlank { null },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = enabled,
                                    onSelect = { value ->
                                        onUpdateForm { it.copy(idBenhVien = value) }
                                    }
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = form.maHoGd,
                                    onValueChange = { value ->
                                        onUpdateForm { it.copy(maHoGd = value) }
                                    },
                                    label = { Text("Mã hộ gia đình") },
                                    enabled = enabled,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = form.soHoKhau,
                                    onValueChange = { value ->
                                        onUpdateForm { it.copy(soHoKhau = value) }
                                    },
                                    label = { Text("Số hộ khẩu") },
                                    enabled = enabled,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Mức hưởng",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                val levelOptions = listOf("" to "-- Không chọn --") +
                                    state.data.levels.map { it.id to it.name }
                                SimpleDropdown(
                                    label = "Chọn mức hưởng",
                                    options = levelOptions,
                                    selectedId = form.idMucBh.ifBlank { "" },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = enabled,
                                    onSelect = { value ->
                                        onUpdateForm { it.copy(idMucBh = value) }
                                    }
                                )
                            }
                        }
                    }

                    item(key = "members_title") {
                        SectionTitle(text = "Thành viên gia đình (${form.members.size})")
                    }
                    itemsIndexed(
                        items = form.members,
                        key = { index, _ -> "member-$index" }
                    ) { index, member ->
                        InsuranceMemberCard(
                            index = index,
                            member = member,
                            enabled = enabled,
                            onChange = { updated ->
                                onUpdateForm { current ->
                                    current.copy(
                                        members = current.members.mapIndexed { i, m ->
                                            if (i == index) updated else m
                                        }
                                    )
                                }
                            },
                            onRemove = { onRemoveMember(index) }
                        )
                    }
                    item(key = "add_member") {
                        OutlinedButton(
                            onClick = onAddMember,
                            enabled = enabled,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("+ Thêm thành viên")
                        }
                    }
                    item(key = "save") {
                        Button(
                            onClick = onSave,
                            enabled = enabled,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.saving) {
                                InlineSpinner(modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (state.saving) "Đang lưu..." else "Lưu thông tin BHYT")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsuranceMemberCard(
    index: Int,
    member: InsuranceMember,
    enabled: Boolean,
    onChange: (InsuranceMember) -> Unit,
    onRemove: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Thành viên ${index + 1}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onRemove,
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Xoá")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = member.soCmnd,
                onValueChange = { onChange(member.copy(soCmnd = it)) },
                label = { Text("Số CMND/CCCD") },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = member.hoTen,
                onValueChange = { onChange(member.copy(hoTen = it)) },
                label = { Text("Họ tên") },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = member.ngaySinh,
                onValueChange = { onChange(member.copy(ngaySinh = it)) },
                label = { Text("Ngày sinh (dd/MM/yyyy)") },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Giới tính",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            SimpleDropdown(
                label = "Chọn giới tính",
                options = listOf("" to "-- Không chọn --", "0" to "Nam", "1" to "Nữ"),
                selectedId = member.phai?.toString() ?: "",
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                onSelect = { value ->
                    onChange(member.copy(phai = value.toIntOrNull()))
                }
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = member.moiQuanHe,
                onValueChange = { onChange(member.copy(moiQuanHe = it)) },
                label = { Text("Mối quan hệ") },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = member.soBhxh,
                onValueChange = { onChange(member.copy(soBhxh = it)) },
                label = { Text("Số BHXH") },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Lý lịch sinh viên
// ---------------------------------------------------------------------------

private val PROFILE_BOOLEAN_KEYS = setOf(
    "is_doan_vien", "is_dang_vien", "is_khac", "is_dt_dv_da_hoc",
    "is_mat_cha", "is_mat_me", "da_co_nghe", "dang_hoc"
)

private val PROFILE_DATE_KEYS = setOf(
    "ngay_cap", "ngay_cap_cccd", "ngay_cap_hc", "ngay_het_han_hc",
    "ngay_vao_doan", "ngay_vao_dang", "ngay_ngoai_tru", "ngay_nhap_hoc"
)

@Composable
fun StudentProfileScreen(
    state: ProfileUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onFieldChange: (String, String) -> Unit,
    onSave: () -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Cập nhật lý lịch",
                subtitle = displayName,
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing || state.saving,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        val profile = state.profile
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
            if (profile != null && state.error != null) {
                item(key = "refresh_error") {
                    ErrorBanner(message = state.error)
                }
            }

            when {
                state.loading && profile == null -> {
                    item(key = "loading") { LoadingBox() }
                }
                state.error != null && profile == null -> {
                    item(key = "error") {
                        MessageBox(
                            title = "Không tải được lý lịch",
                            message = state.error,
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                profile == null -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Chưa có thông tin lý lịch",
                            message = "Portal không trả về thông tin lý lịch sinh viên.",
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                else -> {
                    if (profile.maSinhVien?.isNotBlank() == true) {
                        item(key = "masv") {
                            InfoNote(text = "Mã sinh viên: ${profile.maSinhVien}")
                        }
                    }
                    if (!profile.isInPeriod) {
                        item(key = "locked") {
                            ErrorBanner(
                                message = profile.notice?.takeIf { it.isNotBlank() }
                                    ?: "Hiện không trong thời gian cập nhật lý lịch."
                            )
                        }
                    }
                    if (state.refreshing || state.loading) {
                        item(key = "refreshing") { LoadingBox() }
                    }

                    val visibleFields = PROFILE_FIELDS.filter { it.key !in profile.hiddenFields }
                    itemsIndexed(
                        items = visibleFields,
                        key = { _, spec -> "field-${spec.key}" }
                    ) { index, spec ->
                        val previousSection = visibleFields.getOrNull(index - 1)?.section
                        if (index == 0 || previousSection != spec.section) {
                            SectionTitle(text = spec.section)
                        }
                        ProfileFieldInput(
                            spec = spec,
                            profile = profile,
                            state = state,
                            onFieldChange = onFieldChange
                        )
                    }
                    item(key = "save") {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onSave,
                            enabled = state.canEdit,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.saving) {
                                InlineSpinner(modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (state.saving) "Đang lưu..." else "Lưu lý lịch")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileFieldInput(
    spec: ProfileFieldSpec,
    profile: StudentProfile,
    state: ProfileUiState,
    onFieldChange: (String, String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val enabled = state.canEdit && !state.isFieldReadOnly(spec.key)
    val rawValue = state.values[spec.key] ?: profile.fields[spec.key].orEmpty()
    val displayValue = if (spec.key in PROFILE_DATE_KEYS) formatIsoDate(rawValue) else rawValue
    val required = spec.key in profile.requiredFields
    val label = spec.label + if (required) " *" else ""
    Column(modifier = Modifier.fillMaxWidth()) {
        if (spec.key in PROFILE_BOOLEAN_KEYS) {
            val checked = rawValue.trim().lowercase() in setOf("true", "1", "có", "co", "yes")
            val rawIsNumber = profile.rawFields[spec.key]
                ?.takeIf { it.isJsonPrimitive }
                ?.asJsonPrimitive
                ?.isNumber == true
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled) {
                        val next = !checked
                        val newValue = when {
                            rawIsNumber -> if (next) "1" else "0"
                            else -> next.toString()
                        }
                        onFieldChange(spec.key, newValue)
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { next ->
                        val newValue = when {
                            rawIsNumber -> if (next) "1" else "0"
                            else -> next.toString()
                        }
                        onFieldChange(spec.key, newValue)
                    },
                    enabled = enabled
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) colors.onSurface else colors.onSurfaceVariant
                )
            }
        } else {
            OutlinedTextField(
                value = displayValue,
                onValueChange = { onFieldChange(spec.key, it) },
                label = { Text(label) },
                enabled = enabled,
                singleLine = !spec.multiline,
                minLines = if (spec.multiline) 2 else 1,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }
        val note = profile.notes[spec.key]
        if (!note.isNullOrBlank()) {
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Khảo sát đánh giá
// ---------------------------------------------------------------------------

@Composable
fun SurveyScreen(
    state: SurveyUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSurvey: (String, String) -> Unit,
    onCloseDetail: () -> Unit,
    onAnswerChange: (String, Int, String) -> Unit,
    onOtherChange: (String, Int, String) -> Unit,
    onSubmit: () -> Unit,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    val inDetail = state.activeFormId != null && state.activeTargetId != null
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = if (inDetail) {
                    state.activeForm?.title ?: "Khảo sát đánh giá"
                } else {
                    "Khảo sát đánh giá"
                },
                subtitle = if (inDetail) {
                    state.activeTarget?.displayName ?: displayName
                } else {
                    displayName
                },
                onRefresh = onRefresh,
                refreshing = state.loading || state.refreshing || state.loadingDetail || state.submitting,
                onBack = if (inDetail) onCloseDetail else onBack
            )
        }
    ) { innerPadding ->
        if (inDetail) {
            SurveyDetailContent(
                state = state,
                innerPadding = innerPadding,
                onAnswerChange = onAnswerChange,
                onOtherChange = onOtherChange,
                onSubmit = onSubmit,
                onDismissMessage = onDismissMessage,
                onCloseDetail = onCloseDetail
            )
        } else {
            SurveyFormsContent(
                state = state,
                innerPadding = innerPadding,
                onRefresh = onRefresh,
                onOpenSurvey = onOpenSurvey,
                onDismissMessage = onDismissMessage
            )
        }
    }
}

@Composable
private fun SurveyFormsContent(
    state: SurveyUiState,
    innerPadding: PaddingValues,
    onRefresh: () -> Unit,
    onOpenSurvey: (String, String) -> Unit,
    onDismissMessage: () -> Unit
) {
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
                        title = "Không tải được khảo sát",
                        message = state.error,
                        icon = Icons.Default.Info,
                        onAction = onRefresh
                    )
                }
            }
            state.loaded && state.forms.isEmpty() -> {
                item(key = "empty") {
                    MessageBox(
                        title = "Chưa có phiếu khảo sát",
                        message = "Hiện chưa có phiếu khảo sát đánh giá nào được mở.",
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
                    items = state.forms,
                    key = { index, form -> "survey-form-${form.idFormDanhGia ?: index}-$index" }
                ) { _, form ->
                    SurveyFormCard(
                        title = form.title,
                        targets = form.targets,
                        busy = state.loadingDetail || state.submitting,
                        onOpen = onOpenSurvey,
                        formId = form.idFormDanhGia.orEmpty()
                    )
                }
            }
        }
    }
}

@Composable
private fun SurveyFormCard(
    title: String,
    targets: List<SurveyTarget>,
    busy: Boolean,
    formId: String,
    onOpen: (String, String) -> Unit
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
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (targets.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Chưa có đối tượng đánh giá.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            targets.forEachIndexed { index, target ->
                if (index > 0) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp),
                        color = colors.outlineVariant.copy(alpha = 0.5f)
                    ) {}
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = target.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val time = buildList {
                            target.ngayBatDau?.takeIf { it.isNotBlank() }?.let { add("Bắt đầu: ${formatIsoDate(it)}") }
                            target.ngayKetThuc?.takeIf { it.isNotBlank() }?.let { add("Kết thúc: ${formatIsoDate(it)}") }
                        }
                        if (time.isNotEmpty()) {
                            Text(
                                text = time.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        target.ghiChu?.takeIf { it.isNotBlank() }?.let { note ->
                            Text(
                                text = note,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        if (target.isTuChon) {
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.secondaryContainer
                            ) {
                                Text(
                                    text = "Tự chọn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (target.isTraLoi) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.tertiaryContainer
                        ) {
                            Text(
                                text = "Đã đánh giá",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                val targetId = target.idDsDoiTuong.orEmpty()
                                if (targetId.isNotBlank()) onOpen(formId, targetId)
                            },
                            enabled = !busy && target.idDsDoiTuong?.isNotBlank() == true,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Đánh giá")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyDetailContent(
    state: SurveyUiState,
    innerPadding: PaddingValues,
    onAnswerChange: (String, Int, String) -> Unit,
    onOtherChange: (String, Int, String) -> Unit,
    onSubmit: () -> Unit,
    onDismissMessage: () -> Unit,
    onCloseDetail: () -> Unit
) {
    val detail = state.detail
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
        if (detail != null && state.error != null) {
            item(key = "refresh_error") {
                ErrorBanner(message = state.error)
            }
        }
        when {
            state.loadingDetail && detail == null -> {
                item(key = "loading") { LoadingBox() }
            }
            state.detailError != null && detail == null -> {
                item(key = "detail_error") {
                    MessageBox(
                        title = "Không tải được phiếu khảo sát",
                        message = state.detailError,
                        icon = Icons.Default.Info,
                        actionLabel = "Quay lại",
                        onAction = onCloseDetail
                    )
                }
            }
            detail == null -> {
                item(key = "no_detail") {
                    MessageBox(
                        title = "Chưa có dữ liệu",
                        message = "Không có câu hỏi đánh giá cho đối tượng này.",
                        icon = Icons.Default.Info,
                        actionLabel = "Quay lại",
                        onAction = onCloseDetail
                    )
                }
            }
            else -> {
                item(key = "survey_info") {
                    val info = buildList {
                        detail.dapVienName?.takeIf { it.isNotBlank() }?.let { add("Giảng viên/đáp viên: $it") }
                        state.activeTarget?.displayName?.takeIf { it.isNotBlank() }?.let { add("Đối tượng: $it") }
                        add("Tổng số câu: ${detail.questionCount}")
                        if (detail.isTraLoiHet) add("Yêu cầu trả lời tất cả câu hỏi")
                    }
                    InfoNote(text = info.joinToString("\n"))
                }
                detail.groups.forEachIndexed { groupIndex, group ->
                    item(key = "group-$groupIndex-${group.key}") {
                        SurveyGroupCard(
                            group = group,
                            answers = state.answers,
                            otherAnswers = state.otherAnswers,
                            enabled = !state.submitting,
                            onAnswerChange = onAnswerChange,
                            onOtherChange = onOtherChange
                        )
                    }
                }
                item(key = "submit") {
                    Button(
                        onClick = onSubmit,
                        enabled = !state.submitting,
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
                        Text(if (state.submitting) "Đang gửi..." else "Gửi đánh giá")
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyGroupCard(
    group: SurveyGroup,
    answers: Map<String, String>,
    otherAnswers: Map<String, String>,
    enabled: Boolean,
    onAnswerChange: (String, Int, String) -> Unit,
    onOtherChange: (String, Int, String) -> Unit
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
                text = group.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            group.ghiChu?.takeIf { it.isNotBlank() }?.let { note ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            group.questions.filter { it.isHienThi }.forEachIndexed { index, question ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                SurveyQuestionInput(
                    group = group,
                    question = question,
                    answers = answers,
                    otherAnswers = otherAnswers,
                    enabled = enabled,
                    onAnswerChange = onAnswerChange,
                    onOtherChange = onOtherChange
                )
            }
        }
    }
}

@Composable
private fun SurveyQuestionInput(
    group: SurveyGroup,
    question: SurveyQuestion,
    answers: Map<String, String>,
    otherAnswers: Map<String, String>,
    enabled: Boolean,
    onAnswerChange: (String, Int, String) -> Unit,
    onOtherChange: (String, Int, String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val key = "${group.key}:q${question.rawIndex}"
    val answer = answers[key].orEmpty()
    val other = otherAnswers[key].orEmpty()
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = question.questionText + if (question.isBatBuoc) " *" else "",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        question.ghiChu?.takeIf { it.isNotBlank() }?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(6.dp))
        if (question.choices.isNotEmpty()) {
            question.choices.forEach { choice: SurveyChoice ->
                val selected = answer == choice.value
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = enabled) {
                            onAnswerChange(group.key, question.rawIndex, choice.value)
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = null,
                        enabled = enabled
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = choice.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = answer,
                onValueChange = { onAnswerChange(group.key, question.rawIndex, it) },
                label = { Text(if (question.kieuTraLoi == 8) "Email" else "Trả lời") },
                enabled = enabled,
                singleLine = question.kieuTraLoi == 8,
                minLines = if (question.kieuTraLoi == 8) 1 else 2,
                keyboardOptions = if (question.kieuTraLoi == 8) {
                    KeyboardOptions(keyboardType = KeyboardType.Email)
                } else {
                    KeyboardOptions.Default
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }
        if (question.isYKienKhac || group.allowOther) {
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = other,
                onValueChange = { onOtherChange(group.key, question.rawIndex, it) },
                label = { Text("Ý kiến khác (nếu có)") },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}
