package com.example.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.local.FolderEntity
import com.example.data.local.HomeItemEntity
import com.example.data.local.HomePageEntity
import com.example.data.model.BatteryTelemetry
import com.example.data.model.GestureTrigger
import com.example.data.model.HomeItemType
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettings
import com.example.data.model.PageTransitionType
import com.example.data.model.WeatherState
import com.example.system.WidgetHostManager
import com.example.ui.components.AppIconTile
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.WeatherWidgetCard
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    pages: List<HomePageEntity>,
    homeItems: List<HomeItemEntity>,
    folders: List<FolderEntity>,
    appMap: Map<String, InstalledApp>,
    settings: LauncherSettings,
    weather: WeatherState,
    battery: BatteryTelemetry,
    widgetHost: WidgetHostManager,
    onPageChanged: (Int) -> Unit,
    onGesture: (GestureTrigger) -> Unit,
    onOpenHomeQuickMenu: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp, HomeItemEntity?) -> Unit,
    onOpenFolder: (Long) -> Unit,
    onMoveItem: (HomeItemEntity, Float, Float, Int, Int) -> Unit,
    onResizeItem: (HomeItemEntity, Int, Int, Float) -> Unit,
    onRemoveItem: (HomeItemEntity) -> Unit,
    onRefreshWeather: () -> Unit,
    onConfigureWeather: () -> Unit,
    onExpandDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenPages: () -> Unit,
    onOpenProfiles: () -> Unit
) {
    val safePages = pages.ifEmpty {
        listOf(HomePageEntity(id = 1L, pageIndex = 0, isDefault = true))
    }
    val defaultIndex = remember(safePages) {
        safePages.indexOfFirst { it.isDefault }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = defaultIndex, pageCount = { safePages.size })

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
    }

    val lowPowerMode = settings.batterySaverAutoReduceEffects && battery.isPowerSaveMode
    val reduceMotion = settings.reduceMotion || lowPowerMode
    val dockItems = remember(homeItems) { homeItems.filter { it.isDockItem }.sortedBy { it.dockOrder } }
    val folderMap = remember(folders) { folders.associateBy { it.id } }

    var editingItemId by remember { mutableStateOf<Long?>(null) }

    val weatherGlowColor = remember(weather.weatherCode, settings.liveWeatherIconEffect) {
        if (!settings.liveWeatherIconEffect) null
        else when (weather.weatherCode) {
            0 -> Color(0xFFF59E0B)
            1, 2, 3 -> Color(0xFF38BDF8)
            in 51..82 -> Color(0xFF60A5FA)
            in 95..99 -> Color(0xFFA78BFA)
            else -> Color(0xFF22D3EE)
        }
    }

    Box(modifier = Modifier.fillMaxSize().testTag("home_screen_root")) {
        // Per-page animated wallpaper backdrop
        val activePage = safePages.getOrNull(pagerState.currentPage) ?: safePages.first()
        WallpaperBackdrop(
            page = activePage,
            animatedEnabled = settings.animatedWallpapersEnabled,
            pauseForBatterySaver = lowPowerMode
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Subtle top status & gesture bar on tablet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingItemId != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Edit mode — drag or resize",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { editingItemId = null }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (lowPowerMode) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Battery Saver • Effects Reduced",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFBBF24),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Main multi-page workspace canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        // Tap, Double Tap, Long-Press Empty Space
                        detectTapGestures(
                            onTap = {
                                if (editingItemId != null) {
                                    editingItemId = null
                                } else {
                                    onGesture(GestureTrigger.TAP_EMPTY)
                                }
                            },
                            onDoubleTap = { onGesture(GestureTrigger.DOUBLE_TAP) },
                            onLongPress = { onOpenHomeQuickMenu() }
                        )
                    }
                    .pointerInput(Unit) {
                        // Swipe Up / Swipe Down / Pinch / Two-Finger Swipe
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var maxPointers = 1
                            var totalDy = 0f
                            var totalDx = 0f
                            var zoomAccum = 1f
                            var triggered = false

                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount > maxPointers) maxPointers = pressedCount

                                val pan = event.calculatePan()
                                totalDx += pan.x
                                totalDy += pan.y

                                if (pressedCount >= 2) {
                                    val centroidSize = event.calculateCentroidSize(useCurrent = true)
                                    if (centroidSize > 0f) {
                                        zoomAccum *= event.calculateZoom()
                                    }
                                    if (!triggered && zoomAccum < 0.78f) {
                                        triggered = true
                                        onGesture(GestureTrigger.PINCH)
                                    } else if (!triggered && abs(totalDy) > 110f) {
                                        triggered = true
                                        onGesture(GestureTrigger.TWO_FINGER_SWIPE)
                                    }
                                }
                            } while (event.changes.any { it.pressed })

                            if (!triggered && maxPointers == 1 && abs(totalDy) > 95f && abs(totalDy) > abs(totalDx) * 1.4f) {
                                if (totalDy < 0f) {
                                    onGesture(GestureTrigger.SWIPE_UP)
                                } else {
                                    onGesture(GestureTrigger.SWIPE_DOWN)
                                }
                            }
                        }
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { pageIdx ->
                    val page = safePages[pageIdx]
                    val pageItems = homeItems.filter { it.pageId == page.id && !it.isDockItem }
                    val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction)

                    HomePageCanvas(
                        pageItems = pageItems,
                        folderMap = folderMap,
                        appMap = appMap,
                        settings = settings,
                        weather = weather,
                        battery = battery,
                        weatherGlowColor = weatherGlowColor,
                        lowPowerMode = lowPowerMode,
                        widgetHost = widgetHost,
                        editingItemId = editingItemId,
                        onSetEditingItem = { editingItemId = it },
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onOpenFolder = onOpenFolder,
                        onMoveItem = onMoveItem,
                        onResizeItem = onResizeItem,
                        onRemoveItem = onRemoveItem,
                        onRefreshWeather = onRefreshWeather,
                        onConfigureWeather = onConfigureWeather,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (reduceMotion || settings.pageTransition == PageTransitionType.NONE) return@graphicsLayer
                                val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                                when (settings.pageTransition) {
                                    PageTransitionType.SLIDE -> Unit
                                    PageTransitionType.FADE -> {
                                        alpha = 1f - absOffset * 0.65f
                                    }
                                    PageTransitionType.SCALE -> {
                                        val s = 1f - absOffset * 0.14f
                                        scaleX = s
                                        scaleY = s
                                        alpha = 1f - absOffset * 0.35f
                                    }
                                    PageTransitionType.DEPTH -> {
                                        val s = 1f - absOffset * 0.12f
                                        scaleX = s
                                        scaleY = s
                                        alpha = 1f - absOffset * 0.45f
                                        translationX = if (pageOffset < 0f) size.width * -pageOffset * 0.15f else 0f
                                    }
                                    PageTransitionType.CUBE -> {
                                        cameraDistance = 16f * density
                                        rotationY = pageOffset * -24f
                                        alpha = 1f - absOffset * 0.25f
                                    }
                                    PageTransitionType.NONE -> Unit
                                }
                            }
                    )
                }
            }

            // Page Indicator Dots (Long-press to open Page Manager!)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(16.dp))
                    .combinedClickable(
                        onClick = { onOpenPages() },
                        onLongClick = { onOpenPages() }
                    )
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("home_page_indicator")
            ) {
                safePages.forEachIndexed { idx, p ->
                    val selected = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = if (selected) 20.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    p.isDefault -> Color.White.copy(alpha = 0.72f)
                                    else -> Color.White.copy(alpha = 0.38f)
                                }
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Customizable Tablet Dock
            DockBar(
                dockItems = dockItems,
                appMap = appMap,
                settings = settings,
                battery = battery,
                lowPowerMode = lowPowerMode,
                onLaunchApp = onLaunchApp,
                onLongPressDockApp = { dockItem, app -> onLongPressApp(app, dockItem) },
                onExpandDrawer = onExpandDrawer,
                onOpenSettings = onOpenSettings,
                onOpenWidgets = onOpenWidgets,
                onOpenWallpapers = onOpenWallpapers,
                onOpenPages = onOpenPages,
                onOpenProfiles = onOpenProfiles,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        // Optional Floating Settings Shortcut (Settings entry point #3)
        if (settings.showFloatingSettingsShortcut) {
            FloatingActionButton(
                onClick = onOpenSettings,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 104.dp)
                    .testTag("floating_settings_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomePageCanvas(
    pageItems: List<HomeItemEntity>,
    folderMap: Map<Long, FolderEntity>,
    appMap: Map<String, InstalledApp>,
    settings: LauncherSettings,
    weather: WeatherState,
    battery: BatteryTelemetry,
    weatherGlowColor: Color?,
    lowPowerMode: Boolean,
    widgetHost: WidgetHostManager,
    editingItemId: Long?,
    onSetEditingItem: (Long?) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp, HomeItemEntity?) -> Unit,
    onOpenFolder: (Long) -> Unit,
    onMoveItem: (HomeItemEntity, Float, Float, Int, Int) -> Unit,
    onResizeItem: (HomeItemEntity, Int, Int, Float) -> Unit,
    onRemoveItem: (HomeItemEntity) -> Unit,
    onRefreshWeather: () -> Unit,
    onConfigureWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        val density = LocalDensity.current
        val isLandscape = maxWidth > maxHeight
        val gridCols = (if (isLandscape) settings.gridColumnsLandscape else settings.gridColumnsPortrait).coerceIn(4, 10)
        val gridRows = (if (isLandscape) settings.gridRowsLandscape else settings.gridRowsPortrait).coerceIn(4, 8)
        val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val cellW = maxWidth / gridCols
        val cellH = maxHeight / gridRows

        pageItems.forEach { item ->
            key(item.id) {
                val itemType = runCatching { HomeItemType.valueOf(item.itemType) }
                    .getOrDefault(HomeItemType.APP)

                val initialX = if (settings.freePlacementEnabled) {
                    item.freeXFraction * canvasWidthPx
                } else {
                    (item.gridCol.coerceIn(0, gridCols - 1).toFloat() / gridCols) * canvasWidthPx
                }
                val initialY = if (settings.freePlacementEnabled) {
                    item.freeYFraction * canvasHeightPx
                } else {
                    (item.gridRow.coerceIn(0, gridRows - 1).toFloat() / gridRows) * canvasHeightPx
                }

                var dragOffsetX by remember(item.id, item.freeXFraction, item.gridCol) { mutableFloatStateOf(0f) }
                var dragOffsetY by remember(item.id, item.freeYFraction, item.gridRow) { mutableFloatStateOf(0f) }
                var isDragging by remember(item.id) { mutableStateOf(false) }

                val posX = (initialX + dragOffsetX).coerceIn(0f, (canvasWidthPx - 80f).coerceAtLeast(0f))
                val posY = (initialY + dragOffsetY).coerceIn(0f, (canvasHeightPx - 80f).coerceAtLeast(0f))
                val isEditing = editingItemId == item.id

                val dragModifier = Modifier
                    .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                    .pointerInput(item.id, gridCols, gridRows, settings.freePlacementEnabled, settings.preciseOverlapMode) {
                        detectDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = {
                                isDragging = false
                                val finalXFrac = ((initialX + dragOffsetX) / canvasWidthPx).coerceIn(0.01f, 0.90f)
                                val finalYFrac = ((initialY + dragOffsetY) / canvasHeightPx).coerceIn(0.01f, 0.84f)
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                onMoveItem(item, finalXFrac, finalYFrac, gridCols, gridRows)
                            },
                            onDragCancel = {
                                isDragging = false
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetX += dragAmount.x
                                dragOffsetY += dragAmount.y
                            }
                        )
                    }
                    .graphicsLayer {
                        if (isDragging) {
                            scaleX = 1.06f
                            scaleY = 1.06f
                            alpha = 0.88f
                        }
                    }

                Box(modifier = dragModifier) {
                    when (itemType) {
                        HomeItemType.APP -> {
                            val app = appMap[item.packageName]
                            if (app != null && !app.isHidden) {
                                Box(modifier = Modifier.width(cellW.coerceAtLeast(80.dp))) {
                                    AppIconTile(
                                        app = app,
                                        iconShape = settings.iconShape,
                                        baseIconSize = 54.dp,
                                        globalScale = settings.globalIconScale * item.iconScale,
                                        showLabel = !settings.hideAppLabels,
                                        tintColor = if (settings.homeIconTintEnabled) Color(settings.homeIconTintArgb) else null,
                                        battery = battery,
                                        batteryBadgeStyle = settings.batteryBadgeStyle,
                                        liveBatteryEffect = settings.liveBatteryIconEffect,
                                        liveWeatherGlowColor = weatherGlowColor,
                                        lowPowerFallback = lowPowerMode,
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { onLongPressApp(app, item) }
                                    )
                                }
                            }
                        }

                        HomeItemType.FOLDER -> {
                            val folder = folderMap[item.folderId]
                            if (folder != null) {
                                FolderHomeTile(
                                    folder = folder,
                                    appMap = appMap,
                                    showLabel = !settings.hideAppLabels,
                                    modifier = Modifier.width(cellW.coerceAtLeast(84.dp)),
                                    onClick = { onOpenFolder(folder.id) },
                                    onLongClick = { onSetEditingItem(item.id) }
                                )
                            }
                        }

                        HomeItemType.WEATHER_WIDGET -> {
                            val w = (cellW * item.spanCols.coerceIn(2, 5)).coerceAtLeast(220.dp)
                            val h = (cellH * item.spanRows.coerceIn(1, 3)).coerceAtLeast(126.dp)
                            Box(
                                modifier = Modifier
                                    .size(w, h)
                                    .combinedClickable(
                                        onClick = onConfigureWeather,
                                        onLongClick = { onSetEditingItem(item.id) }
                                    )
                            ) {
                                WeatherWidgetCard(
                                    weather = weather,
                                    useCelsius = settings.weatherUseCelsius,
                                    modifier = Modifier.fillMaxSize(),
                                    onRefresh = onRefreshWeather,
                                    onConfigureLocation = onConfigureWeather
                                )
                            }
                        }

                        HomeItemType.WIDGET -> {
                            val w = (cellW * item.spanCols.coerceIn(2, 6)).coerceAtLeast(180.dp)
                            val h = (cellH * item.spanRows.coerceIn(1, 4)).coerceAtLeast(110.dp)
                            val widthDp = w.value.toInt()
                            val heightDp = h.value.toInt()
                            Box(
                                modifier = Modifier
                                    .size(w, h)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.Black.copy(alpha = 0.20f))
                                    .border(
                                        width = if (isEditing) 2.dp else 1.dp,
                                        color = if (isEditing) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(22.dp)
                                    )
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = { onSetEditingItem(item.id) }
                                    )
                            ) {
                                AndroidView(
                                    factory = {
                                        widgetHost.createHostView(item.appWidgetId, widthDp, heightDp)
                                            ?: android.widget.TextView(it).apply {
                                                text = "Widget unavailable"
                                                setTextColor(android.graphics.Color.WHITE)
                                                setPadding(24, 24, 24, 24)
                                            }
                                    },
                                    update = { view ->
                                        if (view is android.appwidget.AppWidgetHostView) {
                                            widgetHost.updateWidgetSize(view, widthDp, heightDp)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        HomeItemType.STICKER -> {
                            StickerHomeTile(
                                emoji = item.stickerEmoji.ifBlank { "✨" },
                                animated = item.stickerAnimated && !lowPowerMode && !settings.reduceMotion,
                                scale = item.iconScale,
                                isEditing = isEditing,
                                onLongClick = { onSetEditingItem(item.id) }
                            )
                        }
                    }

                    // Inline resize & remove controls when editing widget / sticker / folder
                    if (isEditing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(y = (-14).dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DragIndicator,
                                contentDescription = "Drag to reposition",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            IconButton(
                                onClick = {
                                    if (itemType == HomeItemType.STICKER) {
                                        onResizeItem(item, item.spanCols, item.spanRows, (item.iconScale - 0.2f).coerceAtLeast(0.7f))
                                    } else {
                                        onResizeItem(item, (item.spanCols - 1).coerceAtLeast(1), item.spanRows, item.iconScale)
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Shrink", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (itemType == HomeItemType.STICKER) {
                                        onResizeItem(item, item.spanCols, item.spanRows, (item.iconScale + 0.2f).coerceAtMost(2.2f))
                                    } else {
                                        onResizeItem(item, (item.spanCols + 1).coerceAtMost(6), item.spanRows, item.iconScale)
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Expand width", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    onSetEditingItem(null)
                                    onRemoveItem(item)
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove from home",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderHomeTile(
    folder: FolderEntity,
    appMap: Map<String, InstalledApp>,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val members = remember(folder.memberPackagesCsv, appMap) {
        folder.memberPackagesCsv.split(",").mapNotNull { appMap[it] }.take(4)
    }
    val bgColor = Color(folder.backgroundColorArgb).copy(alpha = folder.backgroundAlpha.coerceIn(0.2f, 0.95f))

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(4.dp)
            .testTag("folder_tile_${folder.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(bgColor)
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                .padding(6.dp)
        ) {
            if (members.isEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = folder.name,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        members.take(2).forEach { MiniDotIcon(it) }
                    }
                    if (members.size > 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            members.drop(2).take(2).forEach { MiniDotIcon(it) }
                        }
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniDotIcon(app: InstalledApp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(18.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Text(
            text = app.displayLabel.take(1).uppercase(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StickerHomeTile(
    emoji: String,
    animated: Boolean,
    scale: Float,
    isEditing: Boolean,
    onLongClick: () -> Unit
) {
    val floatOffset = if (animated) {
        val transition = rememberInfiniteTransition(label = "sticker_float")
        val y by transition.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "floatY"
        )
        y
    } else 0f

    val sizeDp = (64.dp * scale.coerceIn(0.7f, 2.2f))
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp)
            .graphicsLayer { translationY = floatOffset }
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (isEditing) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                } else Modifier
            )
            .combinedClickable(onClick = {}, onLongClick = onLongClick)
            .testTag("sticker_tile_$emoji")
    ) {
        Text(
            text = emoji,
            fontSize = (36 * scale.coerceIn(0.7f, 2.2f)).sp
        )
    }
}
