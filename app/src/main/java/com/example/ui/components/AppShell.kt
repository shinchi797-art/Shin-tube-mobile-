package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.NotificationItem
import com.example.data.model.UserProfile
import com.example.ui.navigation.*
import com.example.ui.theme.*
import com.example.util.timeAgo
import kotlinx.coroutines.launch

data class DrawerNavEntry(
    val label: String,
    val icon: ImageVector,
    val route: Any,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShinAppShell(
    widthSizeClass: WindowWidthSizeClass,
    currentRouteName: String,
    currentUser: UserProfile?,
    notifications: List<NotificationItem>,
    snackbarHostState: SnackbarHostState,
    onNavigate: (Any) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onMarkNotificationsRead: () -> Unit,
    onSignOut: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var searchExpanded by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showUserMenu by remember { mutableStateOf(false) }

    val primaryTabs = remember {
        listOf(
            DrawerNavEntry("الرئيسية", Icons.Filled.Home, HomeRoute),
            DrawerNavEntry("الأكثر رواجاً", Icons.Filled.LocalFireDepartment, TrendingRoute),
            DrawerNavEntry("شورتس", Icons.Filled.Movie, ShortsRoute),
            DrawerNavEntry("الاشتراكات", Icons.Filled.People, SubscriptionsRoute),
            DrawerNavEntry("المكتبة", Icons.Filled.VideoLibrary, LibraryRoute),
        )
    }

    val allDrawerItems = remember(currentUser?.isSuperAdmin) {
        buildList {
            addAll(primaryTabs)
            add(DrawerNavEntry("السجل", Icons.Filled.History, HistoryRoute))
            add(DrawerNavEntry("أعجبني", Icons.Filled.ThumbUp, LikedRoute))
            add(DrawerNavEntry("المشاهدة لاحقاً", Icons.Filled.Schedule, WatchLaterRoute))
            add(DrawerNavEntry("الرسائل", Icons.Filled.ChatBubble, MessagesRoute()))
            add(DrawerNavEntry("البث المباشر", Icons.Filled.Radio, LiveRoute()))
            add(DrawerNavEntry("ملصقات قناتي", Icons.Filled.EmojiEmotions, StickersRoute))
            add(DrawerNavEntry("استوديو المحتوى", Icons.Filled.Upload, StudioRoute))
            add(DrawerNavEntry("الإعدادات", Icons.Filled.Settings, SettingsRoute))
            if (currentUser?.isSuperAdmin == true) {
                add(DrawerNavEntry("الإشراف الخارق", Icons.Filled.Shield, AdminRoute))
            }
        }
    }

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = ShinBackground,
                drawerContentColor = ShinForeground,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_shin_logo),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                    Text(
                        text = buildAnnotatedString {
                            append("Shin")
                            withStyle(SpanStyle(color = ShinBrand)) { append("Tube") }
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
                HorizontalDivider(color = ShinBorder)
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(allDrawerItems) { item ->
                        val selected = currentRouteName == item.route::class.simpleName
                        NavigationDrawerItem(
                            label = { Text(item.label) },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (selected) ShinBrand else ShinForeground,
                                )
                            },
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onNavigate(item.route)
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = ShinSurface,
                                unselectedContainerColor = ShinBackground,
                            ),
                        )
                    }
                }
            }
        },
    ) {
        Scaffold(
            containerColor = ShinBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ShinBackground,
                        titleContentColor = ShinForeground,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("drawer_menu_button"),
                        ) {
                            Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.cd_menu))
                        }
                    },
                    title = {
                        if (searchExpanded) {
                            OutlinedTextField(
                                value = searchText,
                                onValueChange = { searchText = it },
                                placeholder = { Text("ابحث في يوتيوب و Shin Tube...", maxLines = 1) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        if (searchText.isNotBlank()) {
                                            searchExpanded = false
                                            onSearchSubmit(searchText.trim())
                                        }
                                    }
                                ),
                                trailingIcon = {
                                    IconButton(onClick = { searchExpanded = false }) {
                                        Icon(Icons.Filled.Close, contentDescription = "إغلاق البحث")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("top_search_input"),
                                shape = CircleShape,
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.clickable { onNavigate(HomeRoute) },
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_shin_logo),
                                    contentDescription = stringResource(R.string.cd_app_logo),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                )
                                Text(
                                    text = buildAnnotatedString {
                                        append("Shin")
                                        withStyle(SpanStyle(color = ShinBrand)) { append("Tube") }
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }
                        }
                    },
                    actions = {
                        if (!searchExpanded) {
                            IconButton(
                                onClick = { searchExpanded = true },
                                modifier = Modifier.testTag("open_search_button"),
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search))
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    if (searchText.isNotBlank()) {
                                        searchExpanded = false
                                        onSearchSubmit(searchText.trim())
                                    }
                                },
                                modifier = Modifier.testTag("submit_search_button"),
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search))
                            }
                        }

                        if (currentUser != null) {
                            IconButton(
                                onClick = { onNavigate(StudioRoute) },
                                modifier = Modifier.testTag("top_upload_button"),
                            ) {
                                Icon(Icons.Outlined.VideoCall, contentDescription = stringResource(R.string.upload_video))
                            }

                            IconButton(
                                onClick = {
                                    showNotificationsSheet = true
                                    onMarkNotificationsRead()
                                },
                                modifier = Modifier.testTag("notifications_bell_button"),
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(containerColor = ShinBrand) {
                                                Text(unreadCount.toString(), color = ShinBrandForeground)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = stringResource(R.string.cd_notifications))
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { showUserMenu = true },
                                    modifier = Modifier.testTag("user_avatar_button"),
                                ) {
                                    ChannelAvatar(
                                        url = currentUser.avatarUrl,
                                        name = currentUser.displayName,
                                        size = 32.dp,
                                    )
                                }
                                DropdownMenu(
                                    expanded = showUserMenu,
                                    onDismissRequest = { showUserMenu = false },
                                    containerColor = ShinSurface,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("قناتي (@${currentUser.username})") },
                                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                        onClick = {
                                            showUserMenu = false
                                            onNavigate(ChannelRoute(currentUser.username))
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("استوديو المحتوى") },
                                        leadingIcon = { Icon(Icons.Outlined.Upload, contentDescription = null) },
                                        onClick = {
                                            showUserMenu = false
                                            onNavigate(StudioRoute)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("الإعدادات") },
                                        leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                                        onClick = {
                                            showUserMenu = false
                                            onNavigate(SettingsRoute)
                                        },
                                    )
                                    if (currentUser.isSuperAdmin) {
                                        DropdownMenuItem(
                                            text = { Text("لوحة الإشراف الخارق", color = ShinBrand) },
                                            leadingIcon = { Icon(Icons.Outlined.Shield, contentDescription = null, tint = ShinBrand) },
                                            onClick = {
                                                showUserMenu = false
                                                onNavigate(AdminRoute)
                                            },
                                        )
                                    }
                                    HorizontalDivider(color = ShinBorder)
                                    DropdownMenuItem(
                                        text = { Text("تسجيل الخروج") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                                        onClick = {
                                            showUserMenu = false
                                            onSignOut()
                                        },
                                    )
                                }
                            }
                        } else {
                            TextButton(
                                onClick = { onNavigate(AuthRoute) },
                                modifier = Modifier.testTag("top_login_button"),
                            ) {
                                Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("دخول")
                            }
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ShinBackground,
                        tonalElevation = 0.dp,
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRouteName == tab.route::class.simpleName
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onNavigate(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ShinBrand,
                                    selectedTextColor = ShinForeground,
                                    indicatorColor = ShinSurface,
                                    unselectedIconColor = ShinMutedForeground,
                                    unselectedTextColor = ShinMutedForeground,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ShinBackground,
                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRouteName == tab.route::class.simpleName
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onNavigate(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, fontSize = 10.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ShinBrand,
                                    indicatorColor = ShinSurface,
                                    unselectedIconColor = ShinMutedForeground,
                                ),
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    content(innerPadding)
                }
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = ShinCard,
            contentColor = ShinForeground,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = "الإشعارات",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (notifications.isEmpty()) {
                    Text(
                        text = "لا توجد إشعارات",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShinMutedForeground,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(max = 360.dp),
                    ) {
                        items(notifications, key = { it.id }) { n ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ShinSurface)
                                    .padding(12.dp),
                            ) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall)
                                if (!n.body.isNullOrBlank()) {
                                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = ShinMutedForeground)
                                }
                                Text(
                                    text = timeAgo(n.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ShinMutedForeground,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
