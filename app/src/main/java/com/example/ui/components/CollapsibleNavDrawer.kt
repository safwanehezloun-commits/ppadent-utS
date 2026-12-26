package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.AppRoute

data class DrawerItemSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val route: AppRoute?,
    val badgeText: String? = null,
    val onClick: () -> Unit
)

@Composable
fun BataqatiDrawerContent(
    currentRoute: AppRoute,
    themeTitle: String,
    powerSaverMode: Boolean,
    totalDue: Int,
    onNavigate: (AppRoute) -> Unit,
    onTriggerImport: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        modifier = modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            // Drawer Header
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(bottomEnd = 24.dp, bottomStart = 24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "بطاقاتي",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "المركز التعليمي الذكي المحلي",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = themeTitle,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (powerSaverMode) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = if (powerSaverMode) "توفير الطاقة" else "12GB RAM",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (powerSaverMode) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            DrawerSection(
                title = "الدراسة اليومية",
                items = listOf(
                    DrawerItemSpec("drawer_home", "الرئيسية", Icons.Outlined.Home, AppRoute.HOME) {
                        onNavigate(AppRoute.HOME); onCloseDrawer()
                    },
                    DrawerItemSpec("drawer_library", "مكتبتي وموادي", Icons.Outlined.LibraryBooks, AppRoute.LIBRARY) {
                        onNavigate(AppRoute.LIBRARY); onCloseDrawer()
                    },
                    DrawerItemSpec("drawer_import", "الاستيراد والإنشاء", Icons.Outlined.UploadFile, null) {
                        onCloseDrawer(); onTriggerImport()
                    },
                    DrawerItemSpec("drawer_tutor", "المدرس الذكي المحلي", Icons.Outlined.Psychology, AppRoute.TUTOR) {
                        onNavigate(AppRoute.TUTOR); onCloseDrawer()
                    }
                ),
                currentRoute = currentRoute
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))

            DrawerSection(
                title = "أدوات التعلم والإنتاج",
                items = listOf(
                    DrawerItemSpec("drawer_studio", "استوديو التعلم (8 مخرجات)", Icons.Outlined.AutoAwesome, AppRoute.LEARNING_STUDIO) {
                        onNavigate(AppRoute.LEARNING_STUDIO); onCloseDrawer()
                    },
                    DrawerItemSpec(
                        "drawer_review",
                        "البطاقات والمراجعة المتباعدة",
                        Icons.Outlined.School,
                        AppRoute.REVIEW,
                        badgeText = if (totalDue > 0) (if (totalDue > 99) "99+" else "$totalDue") else null
                    ) {
                        onNavigate(AppRoute.REVIEW); onCloseDrawer()
                    },
                    DrawerItemSpec("drawer_exam", "محاكي الامتحان وبنك الأسئلة", Icons.Outlined.Quiz, AppRoute.EXAM_SIMULATOR) {
                        onNavigate(AppRoute.EXAM_SIMULATOR); onCloseDrawer()
                    },
                    DrawerItemSpec("drawer_occlusion", "تغطية الصور (مخططات)", Icons.Outlined.ImageSearch, AppRoute.IMAGE_OCCLUSION) {
                        onNavigate(AppRoute.IMAGE_OCCLUSION); onCloseDrawer()
                    }
                ),
                currentRoute = currentRoute
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))

            DrawerSection(
                title = "التخطيط والمتابعة",
                items = listOf(
                    DrawerItemSpec("drawer_planner", "الخطة الدراسية والمهام", Icons.Outlined.CalendarMonth, AppRoute.PLANNER) {
                        onNavigate(AppRoute.PLANNER); onCloseDrawer()
                    },
                    DrawerItemSpec("drawer_analytics", "تحليلات الإتقان والتقدم", Icons.Outlined.Analytics, AppRoute.ANALYTICS) {
                        onNavigate(AppRoute.ANALYTICS); onCloseDrawer()
                    }
                ),
                currentRoute = currentRoute
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))

            DrawerSection(
                title = "النظام والخصوصية",
                items = listOf(
                    DrawerItemSpec("drawer_models", "إدارة النماذج ومراقب الذاكرة", Icons.Outlined.Memory, AppRoute.MODEL_SETUP) {
                        onNavigate(AppRoute.MODEL_SETUP); onCloseDrawer()
                    },
                    DrawerItemSpec("drawer_settings", "الإعدادات والنسخ المشفر", Icons.Outlined.Settings, AppRoute.SETTINGS) {
                        onNavigate(AppRoute.SETTINGS); onCloseDrawer()
                    }
                ),
                currentRoute = currentRoute
            )
        }
    }
}

@Composable
private fun DrawerSection(
    title: String,
    items: List<DrawerItemSpec>,
    currentRoute: AppRoute
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
    )
    items.forEach { item ->
        val selected = item.route != null && item.route == currentRoute
        NavigationDrawerItem(
            label = { Text(item.label, style = MaterialTheme.typography.labelLarge) },
            icon = { Icon(item.icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
            badge = item.badgeText?.let { b ->
                { Badge { Text(b) } }
            },
            selected = selected,
            onClick = item.onClick,
            modifier = Modifier
                .padding(NavigationDrawerItemDefaults.ItemPadding)
                .testTag(item.id)
        )
    }
}
