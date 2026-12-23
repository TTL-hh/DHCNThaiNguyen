/**
 * Màn hình Trang chủ: lời chào + thông tin sinh viên, lưới phím tắt tới các chức năng
 * và danh sách thông báo mới nhất (tái sử dụng dữ liệu và hộp thoại chi tiết của tab Thông báo).
 */
package vn.edu.dhcnthainguyen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.dhcnthainguyen.data.NotificationItem

/** Điểm đến mà các ô phím tắt trên Trang chủ có thể mở. */
enum class HomeTarget {
    NOTIFICATIONS,
    TIMETABLE,
    EXAMS,
    TUITION,
    INVOICES,
    GRADES,
    REGISTRATION,
    CERTIFICATES,
    KTX,
    ATTENDANCE,
    TRAINING,
    GRADUATION,
    CURRICULUM,
    PREREQUISITES,
    WISH_REGISTRATION,
    PAYMENT_RECEIPTS,
    FEEDBACK,
    HEALTH_INSURANCE,
    PROFILE,
    SURVEYS
}

private data class HomeTile(
    val target: HomeTarget,
    val label: String,
    val icon: ImageVector
)

private val HOME_SHORTCUTS = listOf(
    HomeTile(HomeTarget.NOTIFICATIONS, "Thông báo", Icons.Default.Notifications),
    HomeTile(HomeTarget.TIMETABLE, "Thời khóa biểu", Icons.Default.DateRange),
    HomeTile(HomeTarget.EXAMS, "Lịch thi", Icons.Default.Event),
    HomeTile(HomeTarget.TUITION, "Học phí", Icons.Default.ShoppingCart),
    HomeTile(HomeTarget.INVOICES, "Hóa đơn", Icons.Default.ReceiptLong),
    HomeTile(HomeTarget.GRADES, "Xem điểm", Icons.Default.Star),
    HomeTile(HomeTarget.REGISTRATION, "Đăng ký môn học", Icons.Default.Assignment),
    HomeTile(HomeTarget.CERTIFICATES, "Giấy chứng nhận", Icons.Default.WorkspacePremium),
    HomeTile(HomeTarget.KTX, "Ký túc xá", Icons.Default.MeetingRoom),
    HomeTile(HomeTarget.ATTENDANCE, "Điểm danh", Icons.Default.FactCheck),
    HomeTile(HomeTarget.TRAINING, "Rèn luyện", Icons.Default.EmojiEvents),
    HomeTile(HomeTarget.GRADUATION, "Tốt nghiệp", Icons.Default.School),
    HomeTile(HomeTarget.CURRICULUM, "Chương trình ĐT", Icons.Default.MenuBook),
    HomeTile(HomeTarget.PREREQUISITES, "Môn tiên quyết", Icons.Default.AccountTree),
    HomeTile(HomeTarget.WISH_REGISTRATION, "Môn nguyện vọng", Icons.Default.PlaylistAdd),
    HomeTile(HomeTarget.PAYMENT_RECEIPTS, "Các khoản nộp", Icons.Default.Payments),
    HomeTile(HomeTarget.FEEDBACK, "Gửi ý kiến", Icons.Default.RateReview),
    HomeTile(HomeTarget.HEALTH_INSURANCE, "BHYT sinh viên", Icons.Default.HealthAndSafety),
    HomeTile(HomeTarget.PROFILE, "Lý lịch sinh viên", Icons.Default.Badge),
    HomeTile(HomeTarget.SURVEYS, "Khảo sát đánh giá", Icons.Default.Quiz)
)

private const val HOME_RECENT_LIMIT = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: MainUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onNavigate: (HomeTarget) -> Unit,
    onOpenNotification: (NotificationItem) -> Unit,
    onCloseNotification: () -> Unit,
    onLogout: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Trang chủ",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onRefresh, enabled = !refreshing) {
                        Icon(Icons.Default.Refresh, contentDescription = "Làm mới")
                    }
                    if (onLogout != null) {
                        IconButton(onClick = onLogout) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "Đăng xuất")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface,
                    actionIconContentColor = colors.onSurfaceVariant
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "greeting") {
                GreetingCard(state)
            }

            item(key = "shortcuts_title") {
                SectionTitle(
                    text = "Tiện ích sinh viên",
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                )
            }

            item(key = "shortcuts") {
                ShortcutGrid(onNavigate = onNavigate)
            }

            item(key = "notifications_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle(
                        text = "Thông báo mới nhất",
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onNavigate(HomeTarget.NOTIFICATIONS) }) {
                        Text("Xem tất cả")
                    }
                }
            }

            if (state.items.isEmpty()) {
                item(key = "notifications_empty") {
                    HomeNotificationsEmpty(refreshing = refreshing, error = state.error)
                }
            } else {
                val recent = state.items.take(HOME_RECENT_LIMIT)
                itemsIndexed(
                    items = recent,
                    key = { index, item -> item.id ?: "home-$index-${item.hashCode()}" }
                ) { _, item ->
                    HomeNotificationRow(item = item, onClick = { onOpenNotification(item) })
                }
            }

            item(key = "footer") {
                Text(
                    text = "DHCN Thái Nguyên • portal.tnut.edu.vn",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    // Tái sử dụng hộp thoại chi tiết thông báo để người dùng ở lại màn Trang chủ.
    state.selectedItem?.let { item ->
        NotificationDetailDialog(item = item, onDismiss = onCloseNotification)
    }
}

@Composable
private fun GreetingCard(state: MainUiState) {
    val colors = MaterialTheme.colorScheme
    val unread = state.unreadCount
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandMark(size = 58.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Xin chào,",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.78f)
                )
                Text(
                    text = state.displayName ?: state.userName ?: "sinh viên",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                InfoPill(
                    text = if (unread > 0) "$unread thông báo chưa đọc" else "Đã xem hết thông báo",
                    containerColor = if (unread > 0) {
                        colors.secondaryContainer
                    } else {
                        colors.surfaceContainerLowest
                    },
                    contentColor = if (unread > 0) {
                        colors.onSecondaryContainer
                    } else {
                        colors.onPrimaryContainer
                    }
                )
            }
        }
    }
}

@Composable
private fun ShortcutGrid(onNavigate: (HomeTarget) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HOME_SHORTCUTS.chunked(4).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowTiles.forEach { tile ->
                    ShortcutTile(
                        tile = tile,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(tile.target) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    tile: HomeTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLowest,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = CircleShape,
                color = colors.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = tile.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeNotificationRow(
    item: NotificationItem,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val unread = !item.isRead
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (unread) colors.surfaceContainerLowest else colors.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (unread) {
                colors.primary.copy(alpha = 0.24f)
            } else {
                colors.outlineVariant.copy(alpha = 0.55f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (unread) colors.primary else colors.outlineVariant)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title?.trim()?.takeIf { it.isNotEmpty() } ?: "(Không có tiêu đề)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val date = formatPortalDate(item.sentAt)
                if (date.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (item.mustView && unread) {
                Spacer(Modifier.width(8.dp))
                InfoPill(
                    text = "Cần xem",
                    containerColor = colors.errorContainer,
                    contentColor = colors.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun HomeNotificationsEmpty(
    refreshing: Boolean,
    error: String?
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (refreshing) {
                InlineSpinner(color = colors.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Đang tải thông báo…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = error ?: "Chưa có thông báo nào. Kéo xuống tab Thông báo để làm mới.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
