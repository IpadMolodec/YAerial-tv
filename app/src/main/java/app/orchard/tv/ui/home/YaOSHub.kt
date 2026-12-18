package app.orchard.tv.ui.home

import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.orchard.tv.R
import app.orchard.tv.apps.AppEntry
import app.orchard.tv.ui.components.Pressable
import kotlinx.coroutines.launch

private enum class HubPage(val titleRes: Int, val symbol: String) {
    Home(R.string.hub_home, "⌂"),
    Search(R.string.hub_search, "⌕"),
    Tv(R.string.hub_tv, "▣"),
    Catalog(R.string.hub_catalog, "▤"),
    Kids(R.string.hub_kids, "☆"),
    Music(R.string.hub_music, "♫"),
    Apps(R.string.hub_apps, "▦"),
}

@Composable
internal fun YaOSHub(
    apps: List<AppEntry>,
    homeApps: List<AppEntry>,
    tvInputs: List<AppEntry>,
    kidsApps: List<AppEntry>,
    kidsConfigured: Boolean,
    onLaunch: (AppEntry) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val focusScope = rememberCoroutineScope()
    var page by remember { mutableStateOf(HubPage.Home) }
    var query by remember { mutableStateOf("") }
    val navigationFocusRequesters = remember { HubPage.entries.associateWith { FocusRequester() } }
    val contentFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }
    val clearSearchFocusRequester = remember { FocusRequester() }
    var hasEnteredPage by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { navigationFocusRequesters.getValue(HubPage.Home).requestFocus() } }
    LaunchedEffect(page) {
        // Keep the initial focus on the navigation rail; only move focus after a page change.
        if (hasEnteredPage) {
            if (page == HubPage.Search) {
                runCatching { searchFocusRequester.requestFocus() }
            } else {
                runCatching { contentFocusRequester.requestFocus() }
            }
        }
        hasEnteredPage = true
    }
    val shape = RoundedCornerShape(18.dp)
    val white = Color(0xFFF5F6FA)
    val muted = Color(0xFF9BA3B4)
    val panel = Color(0xF20D111B)
    val available = when (page) {
        HubPage.Home -> homeApps.filter { it.folder == null }
        HubPage.Search -> apps.filter { it.folder == null && (query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true)) }
        HubPage.Tv -> tvInputs
        HubPage.Catalog -> apps.filter { entry ->
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && runCatching { context.packageManager.getApplicationInfo(entry.packageName, 0).category == ApplicationInfo.CATEGORY_VIDEO }.getOrDefault(false)
        }
        HubPage.Kids -> kidsApps.filter { it.folder == null }
        HubPage.Music -> apps.filter { entry ->
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && runCatching { context.packageManager.getApplicationInfo(entry.packageName, 0).category == ApplicationInfo.CATEGORY_AUDIO }.getOrDefault(false)
        }
        HubPage.Apps -> apps.filter { it.folder == null }
    }
    val cardFocusRequesters = remember(available) {
        List(available.size) { index -> if (index == 0) contentFocusRequester else FocusRequester() }
    }
    val gridScrollState = rememberScrollState()
    LaunchedEffect(page, query) { gridScrollState.scrollTo(0) }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color(0xD9000000)).zIndex(20f).padding(16.dp),
    ) {
        val compact = maxWidth < 1000.dp || maxHeight < 600.dp
        val panelPadding = if (compact) 14.dp else 22.dp
        val sidebarWidth = if (compact) 156.dp else 190.dp
        val cardHeight = if (compact) 124.dp else 140.dp
        val artworkHeight = if (compact) 44.dp else 54.dp
        val cardColumns = when {
            maxWidth >= 1500.dp -> 4
            maxWidth >= 1150.dp -> 3
            else -> 2
        }
        Row(
            Modifier.fillMaxSize().clip(shape).background(panel).border(1.dp, Color.White.copy(alpha = .12f), shape).padding(panelPadding),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 24.dp),
        ) {
            Column(
                Modifier.width(sidebarWidth).fillMaxHeight().focusGroup()
                    .background(Color.White.copy(alpha = .035f), RoundedCornerShape(14.dp))
                    .padding(if (compact) 9.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    BasicText("YAERIAL", style = TextStyle(color = white, fontSize = 17.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 16.dp))
                    HubPage.entries.forEach { destination ->
                        val navBringRequester = remember(destination) { BringIntoViewRequester() }
                        Pressable(
                            onClick = { page = destination },
                            focusedScale = 1.035f,
                            focusRequester = navigationFocusRequesters.getValue(destination),
                            modifier = Modifier.fillMaxWidth().height(43.dp)
                                .bringIntoViewRequester(navBringRequester)
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        focusScope.launch { navBringRequester.bringIntoView() }
                                    }
                                }
                                .focusProperties {
                                    if (destination == page) right = if (page == HubPage.Search) searchFocusRequester else contentFocusRequester
                                },
                            label = context.getString(destination.titleRes),
                        ) { state ->
                            Row(
                                Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                    .background(if (page == destination) Color(0xFF39445A) else if (state.focused) Color.White.copy(alpha = .13f) else Color.Transparent)
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                BasicText(destination.symbol, style = TextStyle(color = if (page == destination) white else muted, fontSize = 21.sp))
                                BasicText(context.getString(destination.titleRes), style = TextStyle(color = if (page == destination) white else muted, fontSize = 14.sp, fontWeight = if (page == destination) FontWeight.SemiBold else FontWeight.Normal))
                            }
                        }
                    }
                }
                Pressable(onClick = onClose, modifier = Modifier.fillMaxWidth().height(42.dp), label = context.getString(R.string.hub_close)) { state ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(if (state.focused) Color.White.copy(alpha = .13f) else Color.Transparent), contentAlignment = Alignment.CenterStart) {
                        BasicText(context.getString(R.string.hub_close_arrow), style = TextStyle(color = muted, fontSize = 14.sp), modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
            }

            Column(Modifier.weight(1f).fillMaxHeight().focusGroup().padding(top = 8.dp)) {
                BasicText(context.getString(page.titleRes), style = TextStyle(color = white, fontSize = 29.sp, fontWeight = FontWeight.Bold))
                BasicText(
                    when (page) {
                        HubPage.Home -> R.string.hub_desc_home
                        HubPage.Search -> R.string.hub_desc_search
                        HubPage.Tv -> R.string.hub_desc_tv
                        HubPage.Catalog -> R.string.hub_desc_catalog
                        HubPage.Kids -> R.string.hub_desc_kids
                        HubPage.Music -> R.string.hub_desc_music
                        HubPage.Apps -> R.string.hub_desc_apps
                    }.let { context.getString(it) },
                    style = TextStyle(color = muted, fontSize = 13.sp),
                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
                )
                if (page == HubPage.Search) {
                    val searchShape = RoundedCornerShape(11.dp)
                    Row(
                        Modifier.fillMaxWidth().clip(searchShape).background(Color.White.copy(alpha = .08f)).padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText("⌕", style = TextStyle(color = muted, fontSize = 20.sp))
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = white, fontSize = 16.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(white),
                            modifier = Modifier.weight(1f).focusRequester(searchFocusRequester)
                                .focusProperties {
                                    left = navigationFocusRequesters.getValue(HubPage.Search)
                                    down = cardFocusRequesters.firstOrNull() ?: contentFocusRequester
                                    if (query.isNotEmpty()) right = clearSearchFocusRequester
                                }
                                .padding(start = 10.dp),
                            decorationBox = { inner ->
                                Box {
                                    if (query.isEmpty()) BasicText(context.getString(R.string.hub_search_hint), style = TextStyle(color = muted, fontSize = 15.sp))
                                    inner()
                                }
                            },
                        )
                        if (query.isNotEmpty()) {
                            Pressable(
                                onClick = {
                                    query = ""
                                    runCatching { searchFocusRequester.requestFocus() }
                                },
                                focusRequester = clearSearchFocusRequester,
                                modifier = Modifier.width(34.dp).height(34.dp).focusProperties {
                                    left = searchFocusRequester
                                    down = cardFocusRequesters.firstOrNull() ?: contentFocusRequester
                                },
                                focusedScale = 1.08f,
                                label = context.getString(R.string.hub_clear_search),
                            ) { state ->
                                Box(
                                    Modifier.fillMaxSize()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (state.focused) Color.White.copy(alpha = .16f) else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("×", style = TextStyle(color = white, fontSize = 23.sp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                if (page == HubPage.Kids && !kidsConfigured) {
                    HubEmpty(
                        context.getString(R.string.hub_kids_unconfigured),
                        context.getString(R.string.hub_kids_unconfigured_detail),
                        Modifier.focusRequester(contentFocusRequester).focusProperties {
                            left = navigationFocusRequesters.getValue(page)
                        }.focusable(),
                    )
                } else if (available.isEmpty()) {
                    HubEmpty(
                        context.getString(when (page) {
                            HubPage.Tv -> R.string.hub_empty_tv
                            HubPage.Catalog -> R.string.hub_empty_catalog
                            HubPage.Music -> R.string.hub_empty_music
                            HubPage.Search -> R.string.hub_empty_search
                            else -> R.string.hub_empty_apps
                        }),
                        when (page) {
                            HubPage.Tv -> R.string.hub_empty_tv_detail
                            HubPage.Catalog, HubPage.Music -> R.string.hub_empty_media_detail
                            else -> R.string.hub_empty_apps_detail
                        }.let(context::getString),
                        Modifier.focusRequester(contentFocusRequester).focusProperties {
                            left = navigationFocusRequesters.getValue(page)
                            if (page == HubPage.Search) up = searchFocusRequester
                        }.focusable(),
                    )
                } else {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(gridScrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        available.chunked(cardColumns).forEachIndexed { rowIndex, rowEntries ->
                            Row(
                                Modifier.fillMaxWidth().focusGroup(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowEntries.forEachIndexed { columnIndex, entry ->
                                    val index = rowIndex * cardColumns + columnIndex
                                    val requester = cardFocusRequesters[index]
                                    val bringIntoViewRequester = remember(entry.packageName) { BringIntoViewRequester() }
                                    Pressable(
                                        onClick = { onLaunch(entry) },
                                        modifier = Modifier.weight(1f).height(cardHeight)
                                            .bringIntoViewRequester(bringIntoViewRequester)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    focusScope.launch { bringIntoViewRequester.bringIntoView() }
                                                }
                                            }
                                            .focusProperties {
                                                if (columnIndex > 0) left = cardFocusRequesters[index - 1]
                                                else left = navigationFocusRequesters.getValue(page)
                                                if (columnIndex < rowEntries.lastIndex) right = cardFocusRequesters[index + 1]
                                                else right = FocusRequester.Cancel
                                                if (rowIndex > 0) up = cardFocusRequesters[index - cardColumns]
                                                else up = if (page == HubPage.Search) searchFocusRequester else FocusRequester.Cancel
                                                if (rowIndex < available.lastIndex / cardColumns) {
                                                    down = cardFocusRequesters[minOf(index + cardColumns, available.lastIndex)]
                                                } else down = FocusRequester.Cancel
                                            },
                                        focusedScale = 1.035f,
                                        focusRequester = requester,
                                        label = context.getString(R.string.hub_open_app, entry.label),
                                    ) { state ->
                                        Column(
                                            Modifier.fillMaxSize().clip(RoundedCornerShape(15.dp))
                                                .background(if (state.focused) Color(0xFF39445A) else Color.White.copy(alpha = .065f))
                                                .border(1.dp, if (state.focused) Color.White.copy(alpha = .28f) else Color.White.copy(alpha = .07f), RoundedCornerShape(15.dp))
                                                .padding(15.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Image(
                                                bitmap = entry.art.back,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(artworkHeight).clip(RoundedCornerShape(10.dp)),
                                            )
                                            BasicText(
                                                entry.label,
                                                style = TextStyle(color = white, fontSize = 17.sp, fontWeight = if (state.focused) FontWeight.Bold else FontWeight.SemiBold),
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                BasicText(
                                                    entry.source?.let { source ->
                                                        val state = context.getString(if (source.connected) R.string.hub_source_connected else R.string.hub_source_disconnected)
                                                        source.deviceName?.takeIf { it.isNotBlank() }?.let { device ->
                                                            context.getString(R.string.hub_source_device, state, device)
                                                        } ?: state
                                                    } ?: entry.packageName,
                                                    style = TextStyle(color = muted, fontSize = 10.sp),
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                )
                                                BasicText(context.getString(R.string.hub_open), style = TextStyle(color = white.copy(alpha = .8f), fontSize = 12.sp))
                                            }
                                        }
                                    }
                                }
                                if (rowEntries.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubEmpty(title: String, detail: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(top = 70.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        BasicText(title, style = TextStyle(color = Color(0xFFF5F6FA), fontSize = 21.sp, fontWeight = FontWeight.SemiBold))
        BasicText(detail, style = TextStyle(color = Color(0xFF9BA3B4), fontSize = 14.sp))
    }
}
