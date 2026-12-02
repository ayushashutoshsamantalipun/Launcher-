package com.example.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.HomePageEntity
import com.example.data.model.CitySearchResult
import com.example.data.model.LauncherSettings
import com.example.data.model.WallpaperSourceType
import com.example.ui.components.WallpaperBackdrop

@Composable
fun WallpaperStudioDialog(
    pages: List<HomePageEntity>,
    currentPageIndex: Int,
    settings: LauncherSettings,
    onApplyWallpaper: (Long?, WallpaperSourceType, String, Boolean) -> Unit,
    onPickLocalPhoto: (Long?, Boolean) -> Unit,
    onAddDailyAlbumPhotos: () -> Unit,
    onAdvanceDailyNow: () -> Unit,
    onDismiss: () -> Unit
) {
    var applyToAllPages by remember { mutableStateOf(false) }
    var alsoSetSystem by remember { mutableStateOf(false) }
    val activePage = pages.getOrNull(currentPageIndex) ?: pages.firstOrNull()
    var previewType by remember(activePage) {
        mutableStateOf(
            runCatching { WallpaperSourceType.valueOf(activePage?.wallpaperType ?: "") }
                .getOrDefault(WallpaperSourceType.CURATED_AURORA)
        )
    }
    var previewRef by remember(activePage) { mutableStateOf(activePage?.wallpaperRef.orEmpty()) }

    val previewPage = HomePageEntity(
        id = activePage?.id ?: 0L,
        pageIndex = currentPageIndex,
        wallpaperType = previewType.name,
        wallpaperRef = previewRef
    )

    val nextDailyUri = remember(settings.dailyWallpaperAlbumUris, settings.dailyWallpaperCurrentIndex) {
        if (settings.dailyWallpaperAlbumUris.isEmpty()) null
        else settings.dailyWallpaperAlbumUris[(settings.dailyWallpaperCurrentIndex + 1) % settings.dailyWallpaperAlbumUris.size]
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wallpaper Studio") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 480.dp)
            ) {
                // Live preview window
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    WallpaperBackdrop(
                        page = previewPage,
                        animatedEnabled = previewType == WallpaperSourceType.ANIMATED_AMBIENT,
                        pauseForBatterySaver = false
                    )
                    Text(
                        text = if (applyToAllPages) "Preview • All Pages" else "Preview • Page ${currentPageIndex + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Curated & mode selector
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        WallpaperPresetChip(
                            label = "Aurora",
                            drawableRes = R.drawable.img_wallpaper_aurora_1796234659680,
                            selected = previewType == WallpaperSourceType.CURATED_AURORA
                        ) { previewType = WallpaperSourceType.CURATED_AURORA; previewRef = "" }
                    }
                    item {
                        WallpaperPresetChip(
                            label = "Dunes",
                            drawableRes = R.drawable.img_wallpaper_dunes_1796234660983,
                            selected = previewType == WallpaperSourceType.CURATED_DUNES
                        ) { previewType = WallpaperSourceType.CURATED_DUNES; previewRef = "" }
                    }
                    item {
                        WallpaperPresetChip(
                            label = "Obsidian",
                            drawableRes = R.drawable.img_wallpaper_obsidian_1796234661382,
                            selected = previewType == WallpaperSourceType.CURATED_OBSIDIAN
                        ) { previewType = WallpaperSourceType.CURATED_OBSIDIAN; previewRef = "" }
                    }
                    item {
                        FilterChip(
                            selected = previewType == WallpaperSourceType.ANIMATED_AMBIENT,
                            onClick = { previewType = WallpaperSourceType.ANIMATED_AMBIENT; previewRef = "" },
                            label = { Text("Ambient Motion") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = previewType == WallpaperSourceType.SYSTEM_LIVE,
                            onClick = { previewType = WallpaperSourceType.SYSTEM_LIVE; previewRef = "" },
                            label = { Text("System Live WP") }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onPickLocalPhoto(if (applyToAllPages) null else activePage?.id, alsoSetSystem)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Local Photo")
                    }
                    OutlinedButton(
                        onClick = onAddDailyAlbumPhotos,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Wallpaper, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Daily Album")
                    }
                }

                if (nextDailyUri != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(8.dp)
                    ) {
                        AsyncImage(
                            model = nextDailyUri,
                            contentDescription = "Next daily wallpaper preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp, 38.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Next Daily Wallpaper", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "${settings.dailyWallpaperAlbumUris.size} local photos in album",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = onAdvanceDailyNow) { Text("Use Next") }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = applyToAllPages, onCheckedChange = { applyToAllPages = it })
                    Text("Apply to all home pages")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = alsoSetSystem, onCheckedChange = { alsoSetSystem = it })
                    Text("Also set as Android system wallpaper")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApplyWallpaper(
                        if (applyToAllPages) null else activePage?.id,
                        previewType,
                        previewRef,
                        alsoSetSystem
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("apply_wallpaper_button")
            ) { Text("Apply Wallpaper") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun WallpaperPresetChip(
    label: String,
    drawableRes: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Image(
            painter = painterResource(drawableRes),
            contentDescription = label,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(72.dp, 44.dp).clip(RoundedCornerShape(8.dp))
        )
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun PageManagerDialog(
    pages: List<HomePageEntity>,
    onAddPage: () -> Unit,
    onDeletePage: (HomePageEntity) -> Unit,
    onSetDefault: (Long) -> Unit,
    onMovePage: (Long, Int) -> Unit,
    onEditPageWallpaper: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Manage Home Pages")
                OutlinedButton(onClick = onAddPage) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Page")
                }
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 380.dp)
            ) {
                itemsIndexed(pages, key = { _, p -> p.id }) { idx, page ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp, 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onEditPageWallpaper(idx) }
                        ) {
                            WallpaperBackdrop(
                                page = page,
                                animatedEnabled = false,
                                pauseForBatterySaver = true
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Page ${idx + 1}" + if (page.isDefault) " • Default" else "",
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tap preview to change wallpaper",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onMovePage(page.id, -1) }, enabled = idx > 0) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Move page left")
                        }
                        IconButton(onClick = { onMovePage(page.id, 1) }, enabled = idx < pages.lastIndex) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, "Move page right")
                        }
                        IconButton(onClick = { onSetDefault(page.id) }) {
                            Icon(
                                imageVector = if (page.isDefault) Icons.Filled.Star else Icons.Filled.Home,
                                contentDescription = "Set default home page",
                                tint = if (page.isDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeletePage(page) }, enabled = pages.size > 1) {
                            Icon(Icons.Filled.Delete, "Delete page")
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun WeatherLocationDialog(
    currentCity: String,
    cityResults: List<CitySearchResult>,
    onSearchCity: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onUseDeviceLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Weather & Solar Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Current: $currentCity. Powered by public Open-Meteo forecasts (no account or cloud sync).",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = onUseDeviceLocation,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Use Current Coarse Location")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Search city manually") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = { onSearchCity(query) }) {
                        Icon(Icons.Filled.Search, "Search city")
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                    items(cityResults) { city ->
                        ListItem(
                            headlineContent = { Text(city.name) },
                            supportingContent = { Text(city.country) },
                            modifier = Modifier.clickable {
                                onSelectCity(city)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
