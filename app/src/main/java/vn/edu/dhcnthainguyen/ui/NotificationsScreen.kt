/**
 * Màn hình Thông báo: danh sách, kéo làm mới, lọc chưa đọc, tải thêm, hộp thoại chi tiết, banner quyền thông báo và hộp thoại cấu hình nhắc lịch.
 */
package vn.edu.dhcnthainguyen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vn.edu.dhcnthainguyen.data.Network
import vn.edu.dhcnthainguyen.data.NotificationItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    state: MainUiState,
    notificationsEnabled: Boolean,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenNotification: (NotificationItem) -> Unit,
    onCloseNotification: () -> Unit,
    onSetFilter: (NotificationFilter) -> Unit,
    onDismissError: () -> Unit,
    onLogout: () -> Unit,
    onEnableNotifications: () -> Unit,
    onEnableCalendarSync: () -> Unit,
    onDisableCalendarSync: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onSyncCalendar: () -> Unit,
    onDismissCalendarNotice: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showCalendarDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Thông báo",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.displayName ?: state.userName ?: "DHCN Thái Nguyên",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại"
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showCalendarDialog = true }) {
                        Icon(Icons.Default.DateRange, contentDescription = "Nhắc lịch thông báo")
                    }
                    IconButton(onClick = onRefresh, enabled = !state.refreshing) {
                        Icon(Icons.Default.Refresh, contentDescription = "Làm mới")
                    }
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Đăng xuất")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.items.isEmpty() && state.refreshing) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                PullToRefreshBox(
                    isRefreshing = state.refreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    NotificationListContent(
                        state = state,
                        notificationsEnabled = notificationsEnabled,
                        onRefresh = onRefresh,
                        onLoadMore = onLoadMore,
                        onOpenNotification = onOpenNotification,
                        onSetFilter = onSetFilter,
                        onDismissError = onDismissError,
                        onEnableNotifications = onEnableNotifications,
                        onEnableCalendarSync = onEnableCalendarSync,
                        onRequestCalendarPermission = onRequestCalendarPermission
                    )
                }
            }
        }
    }

    state.selectedItem?.let { item ->
        NotificationDetailDialog(item = item, onDismiss = onCloseNotification)
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
            title = { Text("Đăng xuất?") },
            text = {
                Text(
                    "Bạn sẽ ngừng nhận thông báo mới cho đến khi đăng nhập lại. " +
                        "Token đã lưu trên thiết bị sẽ bị xoá."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text("Đăng xuất")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Huỷ")
                }
            }
        )
    }

    if (showCalendarDialog) {
        CalendarReminderDialog(
            state = state,
            onDismiss = { showCalendarDialog = false },
            onEnable = onEnableCalendarSync,
            onDisable = onDisableCalendarSync,
            onRequestPermission = onRequestCalendarPermission,
            onSyncNow = onSyncCalendar,
            onDismissNotice = onDismissCalendarNotice
        )
    }
}

@Composable
private fun NotificationListContent(
    state: MainUiState,
    notificationsEnabled: Boolean,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenNotification: (NotificationItem) -> Unit,
    onSetFilter: (NotificationFilter) -> Unit,
    onDismissError: () -> Unit,
    onEnableNotifications: () -> Unit,
    onEnableCalendarSync: () -> Unit,
    onRequestCalendarPermission: () -> Unit
) {
    val visibleItems = state.visibleItems

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "summary") {
            UnreadSummaryCard(
                unreadCount = state.unreadCount,
                lastSyncAt = state.lastSyncAt
            )
        }

        if (!notificationsEnabled) {
            item(key = "permission") {
                PermissionBanner(onEnableNotifications = onEnableNotifications)
            }
        }

        if (!state.calendarSyncEnabled || !state.calendarPermissionGranted) {
            item(key = "calendar") {
                CalendarReminderBanner(
                    enabled = state.calendarSyncEnabled,
                    onAction = if (state.calendarSyncEnabled) {
                        onRequestCalendarPermission
                    } else {
                        onEnableCalendarSync
                    }
                )
            }
        }

        // Khi chưa có dữ liệu, lỗi được hiển thị trong EmptyState kèm nút thử lại.
        if (state.error != null && state.items.isNotEmpty()) {
            item(key = "error") {
                ErrorBanner(message = state.error, onDismiss = onDismissError)
            }
        }

        if (state.items.isNotEmpty()) {
            item(key = "filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.filter == NotificationFilter.ALL,
                        onClick = { onSetFilter(NotificationFilter.ALL) },
                        label = { Text("Tất cả (${state.items.size})") },
                        leadingIcon = if (state.filter == NotificationFilter.ALL) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                                )
                            }
                        } else {
                            null
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    FilterChip(
                        selected = state.filter == NotificationFilter.UNREAD,
                        onClick = { onSetFilter(NotificationFilter.UNREAD) },
                        label = { Text("Chưa đọc (${state.unreadCount})") },
                        leadingIcon = if (state.filter == NotificationFilter.UNREAD) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                                )
                            }
                        } else {
                            null
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        when {
            state.items.isEmpty() -> {
                item(key = "empty") {
                    if (state.error != null) {
                        EmptyState(
                            title = "Không tải được thông báo",
                            message = "Kiểm tra kết nối mạng và thử lại.",
                            onRetry = onRefresh
                        )
                    } else {
                        EmptyState(
                            title = "Chưa có thông báo",
                            message = "Khi portal có thông báo mới, chúng sẽ xuất hiện tại đây.",
                            onRetry = null
                        )
                    }
                }
            }

            visibleItems.isEmpty() -> {
                item(key = "empty_filter") {
                    EmptyState(
                        title = "Đã xem hết thông báo",
                        message = "Hiện không còn thông báo chưa đọc trong danh sách đã tải.",
                        onRetry = null
                    )
                }
            }

            else -> {
                itemsIndexed(
                    items = visibleItems,
                    key = { index, item -> item.id ?: "item-$index-${item.hashCode()}" }
                ) { _, item ->
                    NotificationCard(
                        item = item,
                        onClick = { onOpenNotification(item) }
                    )
                }
            }
        }

        if (state.canLoadMore) {
            item(key = "load_more") {
                LoadMoreButton(loading = state.loadingMore, onLoadMore = onLoadMore)
            }
        } else if (visibleItems.isNotEmpty() && !state.refreshing) {
            item(key = "footer") {
                Text(
                    text = "Đã hiển thị tất cả thông báo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun UnreadSummaryCard(unreadCount: Int, lastSyncAt: Long) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (unreadCount > 0) {
                        "$unreadCount thông báo chưa đọc"
                    } else {
                        "Bạn đã xem hết thông báo"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${formatLastSync(lastSyncAt)} • Tự động kiểm tra mỗi 15 phút",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.78f)
                )
            }
        }
    }
}

@Composable
private fun PermissionBanner(onEnableNotifications: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.secondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Thông báo đẩy đang tắt",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSecondaryContainer
                )
                Text(
                    text = "Bật để nhận cảnh báo khi có thông báo mới.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSecondaryContainer.copy(alpha = 0.82f)
                )
            }
            TextButton(
                onClick = onEnableNotifications,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onSecondaryContainer)
            ) {
                Text("Bật", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CalendarReminderBanner(
    enabled: Boolean,
    onAction: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.tertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = null,
                tint = colors.onTertiaryContainer,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (enabled) "Cần quyền lịch" else "Nhắc lịch tự động",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onTertiaryContainer
                )
                Text(
                    text = if (enabled) {
                        "Cấp quyền để tự động thêm nhắc lịch."
                    } else {
                        "Thêm mốc \"từ ... đến ...\" vào lịch, nhắc trước 1 ngày."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onTertiaryContainer.copy(alpha = 0.82f)
                )
            }
            TextButton(
                onClick = onAction,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onTertiaryContainer)
            ) {
                Text(if (enabled) "Cấp quyền" else "Bật", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CalendarReminderDialog(
    state: MainUiState,
    onDismiss: () -> Unit,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    onRequestPermission: () -> Unit,
    onSyncNow: () -> Unit,
    onDismissNotice: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
        title = { Text("Nhắc lịch thông báo") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "Tự động thêm mốc \"từ ... đến ...\" trong thông báo vào lịch của máy, " +
                        "nhắc trước ngày kết thúc 1 ngày.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tự động nhắc lịch",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (state.calendarSyncEnabled) "Đang bật" else "Đang tắt",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.calendarSyncEnabled,
                        onCheckedChange = { checked ->
                            if (checked) onEnable() else onDisable()
                        }
                    )
                }
                if (state.calendarSyncEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Đã thêm ${state.calendarSyncedCount} nhắc lịch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    if (!state.calendarPermissionGranted) {
                        TextButton(onClick = onRequestPermission) {
                            Text("Cấp quyền lịch")
                        }
                    }
                }
                state.calendarNotice?.let { notice ->
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissNotice) {
                                Text("Ẩn")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (state.calendarSyncEnabled && state.calendarPermissionGranted) {
                TextButton(onClick = onSyncNow) {
                    Text("Đồng bộ ngay")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

@Composable
private fun NotificationCard(
    item: NotificationItem,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val unread = !item.isRead

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (unread) {
                colors.surfaceContainerLowest
            } else {
                colors.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (unread) {
                colors.primary.copy(alpha = 0.24f)
            } else {
                colors.outlineVariant.copy(alpha = 0.55f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (unread) 1.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (unread) colors.primary else colors.outlineVariant)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = item.title?.trim()?.takeIf { it.isNotEmpty() } ?: "(Không có tiêu đề)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.mustView && unread) {
                        Spacer(Modifier.width(8.dp))
                        InfoPill(
                            text = "Cần xem",
                            containerColor = colors.errorContainer,
                            contentColor = colors.onErrorContainer
                        )
                    }
                }

                val preview = previewText(item.content)
                if (preview != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val date = formatPortalDate(item.sentAt)
                    if (date.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = date,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (unread) "Chưa đọc" else "Đã đọc",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (unread) colors.primary else colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    title: String,
    message: String,
    onRetry: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(76.dp),
            shape = CircleShape,
            color = colors.surfaceContainerHigh
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (onRetry != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Thử lại")
            }
        }
    }
}

@Composable
private fun LoadMoreButton(loading: Boolean, onLoadMore: () -> Unit) {
    OutlinedButton(
        onClick = onLoadMore,
        enabled = !loading,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(if (loading) "Đang tải..." else "Tải thêm thông báo")
    }
}

@Composable
internal fun NotificationDetailDialog(
    item: NotificationItem,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val title = item.title?.trim()?.takeIf { it.isNotEmpty() } ?: "(Không có tiêu đề)"
    val date = formatPortalDate(item.sentAt)
    val body = remember(item.id, item.content) { plainText(item.content) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.surfaceContainerLowest,
            tonalElevation = 2.dp,
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (date.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = date,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            if (item.mustView) {
                                Spacer(Modifier.width(8.dp))
                                InfoPill(
                                    text = "Cần xem",
                                    containerColor = colors.errorContainer,
                                    contentColor = colors.onErrorContainer
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = colors.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = body ?: "Thông báo này không có nội dung.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (body != null) colors.onSurface else colors.onSurfaceVariant,
                        lineHeight = 22.sp
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            runCatching { uriHandler.openUri(Network.PORTAL_HOME) }
                        }
                    ) {
                        Text("Mở trên portal")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Đóng")
                    }
                }
            }
        }
    }
}
