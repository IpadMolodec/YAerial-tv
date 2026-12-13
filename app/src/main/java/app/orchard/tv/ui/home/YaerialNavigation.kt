package app.orchard.tv.ui.home

import android.content.Intent
import android.app.DownloadManager
import android.content.Context
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.theme.Glyph
import app.orchard.tv.ui.theme.GlyphIcon
import app.orchard.tv.ui.theme.Type

@Composable
internal fun YaerialNavigationRail(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    homeFocusRequester: FocusRequester? = null,
) {
    Column(
        modifier = modifier.width(78.dp).fillMaxHeight(0.64f),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        YaerialNavigationItem(
            label = "Главная",
            glyph = Glyph.Home,
            selected = selected == 0,
            onClick = { onSelect(0) },
            focusRequester = homeFocusRequester,
        )
        YaerialNavigationItem(
            label = "Магазин",
            glyph = Glyph.Bag,
            selected = selected == 1,
            onClick = { onSelect(1) },
        )
        YaerialNavigationItem(
            label = "Настройки",
            glyph = Glyph.Gear,
            selected = selected == 2,
            onClick = { onSelect(2) },
        )
        YaerialNavigationItem(
            label = "Обои",
            glyph = Glyph.Photo,
            selected = selected == 3,
            onClick = { onSelect(3) },
        )
    }
}

@Composable
private fun YaerialNavigationItem(
    label: String,
    glyph: Glyph,
    selected: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    Pressable(
        onClick = onClick,
        focusRequester = focusRequester,
        focusedScale = 1.06f,
        label = label,
        modifier = Modifier.fillMaxWidth().height(76.dp),
    ) { state ->
        val active = selected || state.focused
        val backgroundColor by animateColorAsState(
            targetValue = if (selected) Color.White.copy(alpha = 0.22f)
                else if (state.focused) Color.White.copy(alpha = 0.24f)
                else Color.Black.copy(alpha = 0.18f),
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "navigationBackground",
        )
        val iconScale by animateFloatAsState(
            targetValue = if (selected) 1.10f else if (state.focused) 1.05f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "navigationIconScale",
        )
        Column(
            modifier = Modifier.fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(backgroundColor)
                .then(if (state.focused) Modifier.border(2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(18.dp)) else Modifier)
                .padding(vertical = 9.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }) {
                GlyphIcon(glyph, Color.White.copy(alpha = if (active) 1f else 0.72f), 23.dp)
            }
            BasicText(
                label,
                style = Type.Caption.copy(
                    color = Color.White.copy(alpha = if (active) 1f else 0.76f),
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
            )
        }
    }
}

@Composable
internal fun YaerialStoreLanding(modifier: Modifier = Modifier, contentStartInset: androidx.compose.ui.unit.Dp = 72.dp) {
    var selectedCategory by remember { mutableIntStateOf(0) }
    var selectedAppIndex by remember { mutableIntStateOf(0) }
    var downloadId by remember { mutableStateOf<Long?>(null) }
    var downloadStatus by remember { mutableStateOf("") }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var downloadAppName by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val downloadManager = remember { context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager }
    val categories = listOf(
        Triple("Видео", "Кинотеатры и видеоплееры", "Приложения для фильмов, сериалов и локального видео."),
        Triple("Музыка", "Плееры и музыкальные сервисы", "Музыка и локальная медиатека."),
        Triple("Инструменты", "Полезные приложения для ТВ", "Браузеры и свободные каталоги приложений."),
    )
    val catalog = listOf(
        listOf(
            StoreApp("SmartTube", "YouTube-клиент для Android TV.", "GitHub · официальный проект", "https://github.com/yuliskov/SmartTube/releases/download/latest/smarttube_stable.apk", "smarttube.apk"),
            StoreApp("VLC", "Универсальный аудио- и видеоплеер. Поддерживает Android TV.", "VideoLAN · официальный сайт", "vlc-latest", "vlc.apk"),
        ),
        listOf(
            StoreApp("VLC", "Музыкальный и аудиоплеер с поддержкой множества форматов.", "VideoLAN · официальный сайт", "vlc-latest", "vlc.apk"),
            StoreApp("Spotify", "Музыка, альбомы, плейлисты и подкасты.", "Google Play · Spotify", "https://play.google.com/store/apps/details?id=com.spotify.music", "spotify.apk", true),
        ),
        listOf(
            StoreApp("TV Bro", "Браузер с интерфейсом для телевизора и управления пультом.", "GitHub · официальный проект", "tvbro-latest", "tvbro.apk"),
            StoreApp("F-Droid", "Каталог свободных приложений с открытым исходным кодом.", "F-Droid · официальный сайт", "https://f-droid.org/repo/org.fdroid.fdroid_2000053.apk", "fdroid.apk"),
        ),
    )
    val apps = catalog[selectedCategory]
    val selectedApp = apps[selectedAppIndex.coerceIn(apps.indices)]

    LaunchedEffect(downloadId) {
        val id = downloadId ?: return@LaunchedEffect
        while (true) {
            val cursor = downloadManager.query(DownloadManager.Query().setFilterById(id))
            var finished = false
            cursor?.use {
                if (it.moveToFirst()) {
                    val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val downloaded = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    if (total > 0L) downloadProgress = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                    when (status) {
                        DownloadManager.STATUS_PENDING -> downloadStatus = "Ожидание загрузки"
                        DownloadManager.STATUS_RUNNING -> downloadStatus = "Загрузка: $downloadProgress%"
                        DownloadManager.STATUS_PAUSED -> downloadStatus = "Загрузка приостановлена"
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            val apkUri = downloadManager.getUriForDownloadedFile(id)
                            downloadId = null
                            finished = true
                            if (apkUri != null) {
                                downloadStatus = "Загрузка завершена. Открываем установщик…"
                                runCatching {
                                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(apkUri, "application/vnd.android.package-archive")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(installIntent)
                                }.onFailure {
                                    downloadStatus = "APK скачан, откройте его через файловый менеджер"
                                }
                            } else {
                                downloadStatus = "Файл скачан, но Android не вернул путь к APK"
                            }
                        }
                        DownloadManager.STATUS_FAILED -> {
                            val reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                            downloadStatus = "Ошибка загрузки: $reason"
                            downloadId = null
                            finished = true
                        }
                    }
                }
            }
            if (finished) return@LaunchedEffect
            delay(450)
        }
    }

    Box(modifier.background(Color(0xE90A101B))) {
        Column(
            modifier = Modifier.align(Alignment.CenterStart)
                .padding(start = contentStartInset, end = 150.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BasicText("Магазин приложений", style = Type.Title.copy(color = Color.White))
                BasicText(
                    categories[selectedCategory].second,
                    style = Type.Caption.copy(color = Color.White.copy(alpha = 0.72f)),
                )
            }
            Row(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                categories.forEachIndexed { index, category ->
                    StoreCategoryCard(
                        title = category.first,
                        subtitle = category.second,
                        selected = selectedCategory == index,
                        delayMillis = index * 55,
                        onClick = {
                            selectedCategory = index
                            selectedAppIndex = 0
                        },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                apps.forEachIndexed { index, app ->
                    StoreAppCard(
                        app = app,
                        selected = selectedAppIndex == index,
                        onFocus = { selectedAppIndex = index },
                        onClick = { selectedAppIndex = index },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.075f))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText(
                        selectedApp.name,
                        style = Type.Headline.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                    )
                    BasicText(
                        selectedApp.description,
                        style = Type.Caption.copy(color = Color.White.copy(alpha = 0.78f)),
                    )
                    BasicText(
                        "Источник: ${selectedApp.source}",
                        style = Type.Caption.copy(color = Color(0xFF9FC7FF), fontSize = 10.sp),
                    )
                    if (downloadStatus.isNotBlank()) {
                        BasicText(
                            if (downloadAppName == selectedApp.name) downloadStatus else "Загружается: $downloadAppName",
                            style = Type.Caption.copy(color = Color(0xFFB7D6FF), fontSize = 10.sp),
                        )
                    }
                }
                Pressable(
                    onClick = {
                        if (selectedApp.externalStore) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selectedApp.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        } else if (downloadId == null) {
                            val appToDownload = selectedApp
                            downloadAppName = appToDownload.name
                            downloadProgress = 0
                            downloadStatus = "Подготовка загрузки…"
                            scope.launch {
                                runCatching {
                                    val resolvedUrl = withContext(Dispatchers.IO) {
                                        resolveStoreDownloadUrl(appToDownload.url)
                                    }
                                    val request = DownloadManager.Request(Uri.parse(resolvedUrl))
                                        .setTitle("${appToDownload.name}.apk")
                                        .setDescription("Загрузка из магазина Yaerial TV")
                                        .setMimeType("application/vnd.android.package-archive")
                                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                        .setAllowedOverMetered(true)
                                        .setAllowedOverRoaming(false)
                                        .setDestinationInExternalFilesDir(
                                            context,
                                            Environment.DIRECTORY_DOWNLOADS,
                                            appToDownload.fileName,
                                        )
                                    downloadId = downloadManager.enqueue(request)
                                    downloadStatus = "Загрузка началась"
                                }.onFailure {
                                    downloadStatus = "Не удалось начать загрузку: ${it.message ?: "ошибка сети"}"
                                }
                            }
                        }
                    },
                    enabled = downloadId == null,
                    focusedScale = 1.04f,
                    label = if (selectedApp.externalStore) "Открыть Google Play: ${selectedApp.name}" else if (downloadId == null) "Скачать APK: ${selectedApp.name}" else "Идёт загрузка",
                    modifier = Modifier.width(190.dp).height(58.dp),
                ) { state ->
                    Box(
                        Modifier.fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (state.focused) Color(0xFF477FC0) else Color(0xFF315D91)),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            if (selectedApp.externalStore) "Открыть Google Play" else if (downloadId == null) "Скачать APK" else "Загрузка…",
                            style = Type.Caption.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
            BasicText(
                "После скачивания откроется системный установщик Android. Установку нужно подтвердить на телевизоре.",
                style = Type.Caption.copy(color = Color.White.copy(alpha = 0.52f), fontSize = 10.sp),
            )
        }
    }
}

private fun resolveStoreDownloadUrl(url: String): String {
    if (url == "tvbro-latest") {
        val connection = URL("https://api.github.com/repos/truefedex/tv-bro/releases/latest")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 12000
        connection.readTimeout = 15000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val assets = json.getJSONArray("assets")
            for (index in 0 until assets.length()) {
                val asset = assets.getJSONObject(index)
                val name = asset.getString("name")
                if (name.endsWith("generic-geckoExcluded.apk")) {
                    return asset.getString("browser_download_url")
                }
            }
            error("В последнем релизе TV Bro не найден APK")
        } finally {
            connection.disconnect()
        }
    }
    if (url == "vlc-latest") {
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" || it == "armeabi-v7a" }
            ?: error("Архитектура телевизора не поддерживается")
        return "https://download.videolan.org/pub/videolan/vlc-android/last/VLC-Android-3.7.1-$abi.apk"
    }
    return url
}

private data class StoreApp(
    val name: String,
    val description: String,
    val source: String,
    val url: String,
    val fileName: String,
    val externalStore: Boolean = false,
)

@Composable
private fun StoreAppCard(app: StoreApp, selected: Boolean, onFocus: () -> Unit, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        focusedScale = 1.035f,
        label = "${app.name}. Выбрать приложение",
        modifier = Modifier.width(224.dp).height(126.dp),
    ) { state ->
        LaunchedEffect(state.focused) {
            if (state.focused) onFocus()
        }
        val surface by animateColorAsState(
            targetValue = when {
                state.focused -> Color(0xFF315D91)
                selected -> Color(0xFF24466D)
                else -> Color.White.copy(alpha = 0.075f)
            },
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "storeAppSurface",
        )
        Column(
            modifier = Modifier.fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .then(if (selected) Modifier.border(2.dp, Color(0xFF9FC7FF), RoundedCornerShape(16.dp)) else Modifier)
                .background(surface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(11.dp))
                    .background(when (app.name) {
                        "SmartTube" -> Color(0xFF9D2525)
                        "VLC" -> Color(0xFFB76A18)
                        "F-Droid" -> Color(0xFF2878A8)
                        "TV Bro" -> Color(0xFF276B59)
                        "Spotify" -> Color(0xFF176B43)
                        else -> Color(0xFF354D70)
                    }),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    when (app.name) {
                        "SmartTube" -> "▶"
                        "VLC" -> "◢"
                        "F-Droid" -> "F"
                        "TV Bro" -> "B"
                        "Spotify" -> "≋"
                        else -> app.name.take(1)
                    },
                    style = Type.Title.copy(color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold),
                )
            }
            BasicText(
                app.name,
                style = Type.Headline.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
            )
            BasicText(
                app.description,
                style = Type.Caption.copy(color = Color.White.copy(alpha = 0.78f)),
            )
            BasicText(
                if (selected) "Выбрано" else "Нажмите OK для выбора",
                style = Type.Caption.copy(color = Color(0xFF9FC7FF), fontSize = 10.sp),
            )
        }
    }
}
@Composable
private fun StoreCategoryCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    delayMillis: Int,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(durationMillis = 220, delayMillis = delayMillis)) +
            scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)),
    ) {
        Pressable(
            onClick = onClick,
            focusedScale = 1.045f,
            label = "$title, категория магазина",
            modifier = Modifier.width(176.dp).height(104.dp),
        ) { state ->
            val cardColor by animateColorAsState(
                targetValue = when {
                    selected -> Color(0xFF365D91).copy(alpha = 0.72f)
                    state.focused -> Color.White.copy(alpha = 0.16f)
                    else -> Color.White.copy(alpha = 0.09f)
                },
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "storeCategoryColor",
            )
            Column(
                modifier = Modifier.fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardColor)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText(title, style = Type.Headline.copy(color = Color.White, fontWeight = FontWeight.SemiBold))
                BasicText(subtitle, style = Type.Caption.copy(color = Color.White.copy(alpha = 0.76f)))
            }
        }
    }
}
