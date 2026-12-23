/**
 * Màn hình Chương trình đào tạo và Môn học tiên quyết: chọn chương trình/loại điều kiện và xem danh sách.
 */
package vn.edu.dhcnthainguyen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.CurriculumOption
import vn.edu.dhcnthainguyen.data.CurriculumSubject

@Composable
private fun CurriculumOptionSelector(
    label: String,
    options: List<CurriculumOption>,
    selected: CurriculumOption?,
    enabled: Boolean,
    onSelect: (CurriculumOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { expanded = true },
                    enabled = enabled && options.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = selected?.label ?: "Chọn $label",
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                expanded = false
                                onSelect(option)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectTag(text: String, primary: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (primary) colors.primaryContainer else colors.secondaryContainer
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (primary) colors.onPrimaryContainer else colors.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun CurriculumScreen(
    state: CurriculumUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelect: (CurriculumOption) -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Chương trình đào tạo",
                subtitle = state.selected?.label ?: displayName,
                onRefresh = onRefresh,
                refreshing = state.loading || state.loadingData,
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
            if (state.data != null && state.error != null) {
                item(key = "refresh_error") {
                    ErrorBanner(message = state.error)
                }
            }
            item(key = "selector") {
                CurriculumOptionSelector(
                    label = "Chương trình",
                    options = state.options,
                    selected = state.selected,
                    enabled = !state.loading && !state.loadingData,
                    onSelect = onSelect
                )
            }

            when {
                (state.loading && state.options.isEmpty()) || state.loadingData -> {
                    item(key = "loading") { LoadingBox() }
                }
                state.error != null && state.data == null -> {
                    item(key = "error") {
                        MessageBox(
                            title = "Không tải được chương trình đào tạo",
                            message = state.error,
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                state.loaded && state.options.isEmpty() -> {
                    item(key = "empty_options") {
                        MessageBox(
                            title = "Chưa có chương trình đào tạo",
                            message = "Portal không trả về chương trình đào tạo nào cho tài khoản này.",
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                state.data != null && state.data.terms.isEmpty() -> {
                    item(key = "empty_terms") {
                        MessageBox(
                            title = "Chương trình chưa có dữ liệu",
                            message = "Chương trình đào tạo đã chọn chưa có học kỳ/môn học nào.",
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                state.data != null -> {
                    val data = state.data
                    item(key = "summary") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                KeyValueRow("Số học kỳ", data.terms.size.toString())
                                KeyValueRow("Tổng số môn", data.totalSubjects.toString())
                                KeyValueRow(
                                    "Tổng tín chỉ",
                                    formatCredits(data.totalCredits),
                                    emphasize = true
                                )
                                if (data.majors.isNotEmpty()) {
                                    KeyValueRow(
                                        "Ngành",
                                        data.majors.joinToString(", ") { it.label },
                                        emphasize = false
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(
                        items = data.terms,
                        key = { index, term -> "term-$index-${term.tenHocKy.orEmpty()}" }
                    ) { _, term ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            ),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = term.tenHocKy?.takeIf { it.isNotBlank() } ?: "Học kỳ",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${term.subjects.size} môn • ${formatCredits(term.totalCredits)} TC",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                if (term.subjects.isEmpty()) {
                                    Text(
                                        text = "Chưa có môn học",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                term.subjects.forEachIndexed { index, subject ->
                                    if (index > 0) Spacer(Modifier.height(8.dp))
                                    CurriculumSubjectRow(subject)
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }

            if (state.data == null && state.error == null && state.loaded && state.options.isNotEmpty()) {
                item(key = "empty_data") {
                    MessageBox(
                        title = "Chưa có dữ liệu",
                        message = "Không có chương trình đào tạo phù hợp.",
                        icon = Icons.Default.Info,
                        onAction = onRefresh
                    )
                }
            }
        }
    }
}

@Composable
private fun CurriculumSubjectRow(subject: CurriculumSubject) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subject.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                val code = subject.maMon?.takeIf { it.isNotBlank() }
                if (code != null) {
                    Text(
                        text = code,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = subject.soTinChi?.takeIf { it.isNotBlank() }?.let { "$it TC" } ?: "--",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        val tags = buildList {
            add(if (subject.isRequired) "Bắt buộc" else "Tự chọn")
            if (subject.monCotLoi?.isNotBlank() == true && subject.monCotLoi != "0") add("Cột lõi")
            if (subject.isStudied) add("Đã học")
            if (subject.maChuyenNganh?.isNotBlank() == true) add("Chuyên ngành ${subject.maChuyenNganh}")
        }
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tags.forEach { tag ->
                    SubjectTag(tag, primary = subject.isRequired)
                }
            }
        }
    }
}

@Composable
fun PrerequisiteScreen(
    state: PrerequisiteUiState,
    displayName: String?,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onSelectType: (CurriculumOption) -> Unit,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoad() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FeatureTopBar(
                title = "Môn học tiên quyết",
                subtitle = state.selected?.label ?: displayName,
                onRefresh = onRefresh,
                refreshing = state.loading || state.loadingData,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        val data = state.data
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (data != null && state.error != null) {
                item(key = "refresh_error") {
                    ErrorBanner(message = state.error)
                }
            }
            item(key = "selector") {
                CurriculumOptionSelector(
                    label = "Loại điều kiện",
                    options = state.types,
                    selected = state.selected,
                    enabled = !state.loading && !state.loadingData,
                    onSelect = onSelectType
                )
            }

            when {
                (state.loading && state.types.isEmpty()) || state.loadingData -> {
                    item(key = "loading") { LoadingBox() }
                }
                state.error != null && data == null -> {
                    item(key = "error") {
                        MessageBox(
                            title = "Không tải được môn tiên quyết",
                            message = state.error,
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                state.loaded && state.types.isEmpty() -> {
                    item(key = "empty_types") {
                        MessageBox(
                            title = "Chưa có danh mục",
                            message = "Portal không trả về loại điều kiện tiên quyết nào.",
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                data != null && data.subjects.isEmpty() -> {
                    item(key = "empty") {
                        MessageBox(
                            title = "Không có môn tiên quyết",
                            message = "Không tìm thấy dữ liệu môn học cho loại điều kiện đã chọn.",
                            icon = Icons.Default.Info,
                            onAction = onRefresh
                        )
                    }
                }
                data != null -> {
                    item(key = "total") {
                        InfoNote(
                            text = "Hiển thị ${data.subjects.size}${if (data.total > data.subjects.size) "/${data.total}" else ""} môn theo loại đã chọn."
                        )
                    }
                    itemsIndexed(
                        items = data.subjects,
                        key = { index, item -> "prereq-$index-${item.maMonDangKy}-${item.maMonYeuCau}" }
                    ) { _, item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            ),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Môn đăng ký",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = item.registeredSubject,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                item.maMonDangKy?.takeIf { it.isNotBlank() }?.let { code ->
                                    Text(
                                        text = code,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Yêu cầu",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = item.requiredSubject,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                item.maMonYeuCau?.takeIf { it.isNotBlank() }?.let { code ->
                                    Text(
                                        text = code,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val details = listOfNotNull(
                                    item.heDaoTao?.takeIf { it.isNotBlank() }?.let { "Hệ: $it" },
                                    item.nganh?.takeIf { it.isNotBlank() }?.let { "Ngành: $it" },
                                    item.khoi?.takeIf { it.isNotBlank() }?.let { "Khối: $it" }
                                )
                                if (details.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = details.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}
