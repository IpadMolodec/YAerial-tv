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
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import app.orchard.tv.R
import app.orchard.tv.settings.AerialSettings
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.components.liquidGlass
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
        modifier = modifier.width(116.dp).fillMaxHeight(0.64f),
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
            label = "Персонализация",
            glyph = Glyph.Sun,
            selected = selected == 2,
            onClick = { onSelect(2) },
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
    val categories = remember {
        listOf(
            Triple("Видео", "Плееры и видеоклиенты", "Клиенты видео и проигрыватели для телевизора."),
            Triple("Кино и ТВ", "Стриминговые сервисы", "Популярные сервисы фильмов, сериалов и трансляций."),
            Triple("Медиатека", "Домашняя коллекция", "Серверы, каталоги фильмов и сетевые библиотеки."),
            Triple("Музыка", "Музыка и радио", "Музыкальные сервисы и интернет-радио."),
            Triple("Браузеры", "Интернет на большом экране", "Браузеры для телевизора и Android."),
            Triple("Магазины", "Каталоги и обновления", "Свободные каталоги и обновление приложений."),
            Triple("Инструменты", "Передача файлов", "Передача файлов между устройствами и полезные утилиты."),
            Triple("Игры", "Игровые приложения", "Эмуляторы и игровые приложения для Android TV."),
            Triple("Модификации", "Неофициальные сборки", "Сторонние версии приложений от сообщества."),
        )
    }
    val catalog = remember {
        listOf(
            listOf(
                StoreApp("SmartTube", "YouTube-клиент для Android TV.", "GitHub · официальный проект", "https://github.com/yuliskov/SmartTube/releases/download/latest/smarttube_stable.apk", "smarttube.apk", R.drawable.store_smarttube, "SmartTube", Color(0xFFDB3434)),
                StoreApp("VLC", "Универсальный видеоплеер.", "VideoLAN · официальный сайт", "vlc-latest", "vlc.apk", R.drawable.store_vlc, "VLC", Color(0xFFFF7A22)),
                StoreApp("Just Player", "Лёгкий плеер для локального видео и потоков.", "GitHub · официальный проект", "justplayer-latest", "just-player.apk", 0, "JUST PLAYER", Color(0xFF405A78)),
                StoreApp("NewPipe", "Открытый видеоклиент. Управление пультом зависит от ТВ.", "GitHub · официальный проект", "newpipe-latest", "newpipe.apk", 0, "NewPipe", Color(0xFFFF7A32)),
                StoreApp("Kodi", "Медиаплеер и центр домашней медиатеки.", "Google Play · официальный каталог", "", "", 0, "KODI", Color(0xFF1687D9), "org.xbmc.kodi"),
                StoreApp("mpv-android", "Минималистичный плеер для видео и сетевых потоков.", "GitHub · официальный проект", "mpv-latest", "mpv-android.apk", 0, "mpv", Color(0xFF42A5F5)),
            ),
            listOf(
                StoreApp("Кинопоиск", "Официальный Android TV-клиент фильмов и сериалов.", "Google Play · официальный каталог", "", "", 0, "КИНОПОИСК", Color(0xFFF4C542), "ru.kinopoisk.tv"),
                StoreApp("VK Видео", "Видео, шоу, фильмы и трансляции для Android TV.", "Google Play · официальный каталог", "", "", 0, "VK ВИДЕО", Color(0xFF2787F5), "com.vk.tv"),
                StoreApp("RUTUBE", "Видео, фильмы, сериалы и прямые эфиры.", "Google Play · официальный каталог", "", "", 0, "RUTUBE", Color(0xFFEF3939), "rtb.mobile.android"),
                StoreApp("Wink", "Онлайн-кинотеатр и ТВ для Android TV.", "Google Play · официальный каталог", "", "", 0, "WINK", Color(0xFF7C4DFF), "ru.rt.video.app.tv"),
                StoreApp("Иви", "Фильмы, сериалы, мультфильмы и ТВ.", "Google Play · официальный каталог", "", "", 0, "ИВИ", Color(0xFF5D5FEF), "ru.ivi.client"),
                StoreApp("Netflix", "Фильмы и сериалы. Доступность зависит от региона и устройства.", "Google Play · официальный каталог", "", "", 0, "NETFLIX", Color(0xFFE50914), "com.netflix.ninja"),
                StoreApp("Disney+", "Фильмы и сериалы Disney, Pixar, Marvel и других студий.", "Google Play · официальный каталог", "", "", 0, "Disney+", Color(0xFF153A73), "com.disney.disneyplus"),
                StoreApp("Prime Video", "Фильмы, сериалы и оригинальные проекты Amazon.", "Google Play · официальный каталог", "", "", 0, "prime video", Color(0xFF176B9A), "com.amazon.amazonvideo.livingroom"),
                StoreApp("Crunchyroll", "Аниме и азиатские сериалы.", "Google Play · официальный каталог", "", "", 0, "crunchyroll", Color(0xFFF47521), "com.crunchyroll.crunchyroid"),
                StoreApp("Twitch", "Прямые трансляции и игровые сообщества.", "Google Play · официальный каталог", "", "", 0, "TWITCH", Color(0xFF9146FF), "tv.twitch.android.app"),
            ),
            listOf(
                StoreApp("Jellyfin", "Медиатека с собственным сервером.", "GitHub · официальный проект", "jellyfin-latest", "jellyfin.apk", 0, "Jellyfin", Color(0xFF6B4EFF)),
                StoreApp("Nova Video Player", "Плеер фильмов с постерами и каталогизацией.", "GitHub · официальный проект", "nova-latest", "nova.apk", 0, "NOVA", Color(0xFF2475C8)),
                StoreApp("Plex", "Домашняя медиатека и потоковое воспроизведение.", "Google Play · официальный каталог", "", "", 0, "PLEX", Color(0xFFE5A00D), "com.plexapp.android"),
                StoreApp("Emby", "Сервер личной медиатеки и клиент для ТВ.", "Google Play · официальный каталог", "", "", 0, "Emby", Color(0xFF52A4D8), "tv.emby.embyatv"),
            ),
            listOf(
                StoreApp("Spotify", "Музыка, плейлисты и подкасты на телевизоре.", "Google Play · официальный каталог", "", "", 0, "Spotify", Color(0xFF1DB954), "com.spotify.tv.android"),
                StoreApp("TuneIn Radio", "Радиостанции и аудиотрансляции.", "Google Play · официальный каталог", "", "", 0, "TuneIn", Color(0xFF2457A7), "tunein.player"),
                StoreApp("RadioDroid", "Открытый каталог интернет-радиостанций.", "Google Play · официальный каталог", "", "", 0, "RADIO", Color(0xFF38A169), "net.programmierecke.radiodroid2"),
            ),
            listOf(
                StoreApp("TV Bro", "Браузер с интерфейсом и управлением для телевизора.", "GitHub · официальный проект", "tvbro-latest", "tvbro.apk", R.drawable.store_tvbro, "TV Bro", Color(0xFF2869B2)),
                StoreApp("Firefox", "Браузер Firefox. На некоторых ТВ удобнее с аэромышью.", "Google Play · официальный каталог", "", "", 0, "FIREFOX", Color(0xFFFF7139), "org.mozilla.firefox"),
                StoreApp("Chrome", "Браузер Google Chrome. Совместимость зависит от модели ТВ.", "Google Play · официальный каталог", "", "", 0, "CHROME", Color(0xFF4285F4), "com.android.chrome"),
            ),
            listOf(
                StoreApp("F-Droid", "Каталог свободных приложений.", "F-Droid · официальный сайт", "https://f-droid.org/repo/org.fdroid.fdroid_2000053.apk", "fdroid.apk", R.drawable.store_fdroid, "F-Droid", Color(0xFF398B58)),
                StoreApp("Obtainium", "Обновление приложений напрямую от разработчиков.", "GitHub · официальный проект", "obtainium-latest", "obtainium.apk", 0, "OBTAINIUM", Color(0xFF315D91)),
                StoreApp("Droid-ify", "Удобный клиент каталогов F-Droid.", "GitHub · официальный проект", "droidify-latest", "droid-ify.apk", 0, "Droid-ify", Color(0xFF319B70)),
            ),
            listOf(
                StoreApp("LocalSend", "Передача файлов между устройствами по локальной сети.", "GitHub · официальный проект", "localsend-latest", "localsend.apk", 0, "LocalSend", Color(0xFF4B83D1)),
                StoreApp("KDE Connect", "Связь телевизора с телефоном и другими устройствами.", "Google Play · официальный каталог", "", "", 0, "KDE", Color(0xFF3B8FBD), "org.kde.kdeconnect_tp"),
                StoreApp("Send Files to TV", "Простая передача файлов между устройствами.", "Google Play · официальный каталог", "", "", 0, "Send Files", Color(0xFF6D5BC6), "com.yablio.sendfilestv"),
            ),
            listOf(
                StoreApp("PPSSPP", "Эмулятор PSP. Игры в комплект не входят.", "Google Play · официальный каталог", "", "", 0, "PPSSPP", Color(0xFF2F6FBB), "org.ppsspp.ppsspp"),
                StoreApp("Lemuroid", "Эмулятор классических игровых систем.", "Google Play · официальный каталог", "", "", 0, "Lemuroid", Color(0xFF55A66B), "com.swordfish.lemuroid"),
                StoreApp("RetroArch", "Мультисистемная игровая платформа.", "Google Play · официальный каталог", "", "", 0, "RetroArch", Color(0xFF354C6E), "com.retroarch"),
            ),
            listOf(
                StoreApp("Кинопоиск Mod", "Версия 2.277.3-4. Неофициальный APK из темы 4PDA.", "4PDA · прямая ссылка на APK", "https://4pda.to/forum/dl/post/36675844/Kinopoisk_TV_2.277.3-4_Mod.apk", "kinopoisk-tv-2.277.3-4-mod.apk", 0, "КИНОПОИСК MOD", Color(0xFFB58A32)),
                StoreApp("VK Видео Mod", "Версия 2.115.1.942. Требуется Android 9.0+. Управление с пульта, клавиатуры, мыши и сенсорного экрана. Неофициальная модификация.", "4PDA · Android 9.0+", "https://4pda.to/forum/dl/post/36757009/VKVideos_2.115.1.942_videos.ru.apk", "vk-videos-2.115.1.942.apk", 0, "VK VIDEO MOD", Color(0xFF2787F5)),
                StoreApp("Ру-тубыч", "SmartRuTube beta 1.0.1037. Неофициальный APK из сообщества.", "4PDA · прямая ссылка на APK", "https://4pda.to/forum/dl/post/36765353/SmartRuTube_beta_1.0.1037_universal.apk", "smart-rutube-beta-1.0.1037.apk", 0, "РУ-ТУБЫЧ", Color(0xFFEF3939)),
            ),
        )
    }
    val apps = catalog[selectedCategory]
    val selectedApp = apps[selectedAppIndex.coerceIn(apps.indices)]

    fun performStoreAction(appToDownload: StoreApp) {
        if (downloadId != null) return
        val communityUrl = appToDownload.communityUrl
        val playStoreId = appToDownload.playStoreId
        if (communityUrl != null) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(communityUrl))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.onFailure {
                downloadStatus = "Не удалось открыть страницу 4PDA"
            }
        } else if (playStoreId != null) {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$playStoreId"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(marketIntent) }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$playStoreId"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        } else if (appToDownload.url.isBlank()) {
            downloadStatus = "Для этой модификации пока нет прямой ссылки на APK"
        } else {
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
    }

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

    Box(modifier) {
        Column(
            modifier = Modifier.align(Alignment.CenterStart)
                .padding(start = contentStartInset, end = 150.dp)
                .fillMaxWidth()
                .liquidGlass(30.dp)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BasicText("Магазин приложений", style = Type.Title.copy(color = Color.White))
                BasicText(
                    categories[selectedCategory].second,
                    style = Type.Caption.copy(color = Color.White.copy(alpha = 0.72f)),
                )
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth().height(108.dp).padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(categories, key = { index, category -> "store-category:$index:" + category.first }) { index, category ->
                    StoreCategoryCard(
                        title = category.first,
                        subtitle = category.second,
                        selected = selectedCategory == index,
                        delayMillis = index * 35,
                        onClick = {
                            selectedCategory = index
                            selectedAppIndex = 0
                        },
                    )
                }
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth().height(188.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(apps, key = { _, app -> app.name }) { index, app ->
                    StoreAppCard(
                        app = app,
                        selected = selectedAppIndex == index,
                        onFocus = { selectedAppIndex = index },
                        onClick = {
                            selectedAppIndex = index
                            if (selectedCategory == categories.lastIndex) performStoreAction(app)
                        },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .liquidGlass(20.dp)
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
                    onClick = { performStoreAction(selectedApp) },
                    enabled = downloadId == null,
                    focusedScale = 1.04f,
                    label = when {
                        selectedApp.communityUrl != null -> "Открыть пост 4PDA: ${selectedApp.name}"
                        selectedApp.playStoreId != null -> "Открыть в Google Play: ${selectedApp.name}"
                        downloadId == null -> "Скачать APK: ${selectedApp.name}"
                        else -> "Идёт загрузка"
                    },
                    modifier = Modifier.width(190.dp).height(58.dp),
                ) { state ->
                    Box(
                        Modifier.fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (state.focused) if (AerialSettings.liquidGlassEnabled) Color(0xFFF5F5F7) else Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            when {
                                selectedApp.communityUrl != null -> "Открыть пост 4PDA"
                                selectedApp.playStoreId != null -> "Открыть Google Play"
                                downloadId == null -> "Скачать APK"
                                else -> "Загрузка…"
                            },
                            style = Type.Caption.copy(
                                color = if (state.focused && AerialSettings.liquidGlassEnabled) Color(0xFF1D1D1F) else Color.White,
                                fontWeight = FontWeight.SemiBold,
                            ),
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
    if (url == "mpv-latest") {
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" || it == "armeabi-v7a" }
            ?: error("Архитектура телевизора не поддерживается")
        return githubLatestAsset("mpv-android/mpv-android") { it == "app-default-$abi-release.apk" }
    }
    if (url == "localsend-latest") {
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" || it == "armeabi-v7a" }
            ?: error("Архитектура телевизора не поддерживается")
        val suffix = if (abi == "arm64-v8a") "android-arm64v8.apk" else "android-arm32v7.apk"
        return githubLatestAsset("localsend/localsend") { it.endsWith(suffix) }
    }
    if (url == "jellyfin-latest") {
        return githubLatestAsset("jellyfin/jellyfin-androidtv") { it.endsWith("-release.apk") }
    }
    if (url == "justplayer-latest") {
        return githubLatestAsset("moneytoo/Player") { it.startsWith("Just.Player.") && it.endsWith(".apk") && !it.contains("legacy") }
    }
    if (url == "newpipe-latest") {
        return githubLatestAsset("TeamNewPipe/NewPipe") { it.endsWith(".apk") && !it.contains("apksigner31") }
    }
    if (url == "droidify-latest") {
        return githubLatestAsset("Droid-ify/client") { it == "app-release.apk" }
    }
    if (url == "obtainium-latest") {
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" || it == "armeabi-v7a" }
            ?: error("Архитектура телевизора не поддерживается")
        return githubLatestAsset("ImranR98/Obtainium") { it == "app-$abi-release.apk" }
    }
    if (url == "nova-latest") {
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" || it == "armeabi-v7a" }
            ?: error("Архитектура телевизора не поддерживается")
        return githubLatestAsset("nova-video-player/aos-AVP") { it.contains("-$abi-release.apk") }
    }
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

private fun githubLatestAsset(repository: String, matches: (String) -> Boolean): String {
    val connection = URL("https://api.github.com/repos/$repository/releases/latest")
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
            if (matches(name)) return asset.getString("browser_download_url")
        }
        error("В последнем релизе $repository не найден подходящий APK")
    } finally {
        connection.disconnect()
    }
}

private data class StoreApp(
    val name: String,
    val description: String,
    val source: String,
    val url: String,
    val fileName: String,
    val iconRes: Int,
    val logoText: String = "",
    val logoColor: Color = Color(0xFF315D91),
    val playStoreId: String? = null,
    val communityUrl: String? = null,
)

@Composable
private fun StoreAppCard(app: StoreApp, selected: Boolean, onFocus: () -> Unit, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        focusedScale = 1.045f,
        label = "${app.name}. ${app.description} Выбрать приложение",
        modifier = Modifier.width(174.dp).height(174.dp),
    ) { state ->
        LaunchedEffect(state.focused) {
            if (state.focused) onFocus()
        }
        val surface by animateColorAsState(
            targetValue = when {
                state.focused -> if (AerialSettings.liquidGlassEnabled) Color(0xFFF5F5F7) else Color(0xFF35465C)
                selected -> Color.White.copy(alpha = if (AerialSettings.liquidGlassEnabled) 0.18f else 0.12f)
                else -> Color.White.copy(alpha = if (AerialSettings.liquidGlassEnabled) 0.075f else 0.045f)
            },
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "storeAppSurface",
        )
        val cardShape = RoundedCornerShape(20.dp)
        Column(
            modifier = Modifier.fillMaxSize()
                .clip(cardShape)
                .then(if (selected || state.focused) Modifier.border(2.dp, Color(0xFF9FC7FF), cardShape) else Modifier)
                .background(surface)
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Wide, app-specific artwork gives every listing a proper TV-style cover.
            Box(
                Modifier.fillMaxWidth().height(88.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(app.logoColor, app.logoColor.copy(alpha = 0.72f), Color(0xFF101827)),
                        ),
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    app.logoText.ifBlank { app.name },
                    style = Type.Title.copy(
                        color = Color.White.copy(alpha = if (app.iconRes != 0) 0.24f else 0.94f),
                        fontWeight = FontWeight.Bold,
                        fontSize = if (app.logoText.length > 8) 19.sp else 26.sp,
                    ),
                    maxLines = 1,
                )
                if (app.iconRes != 0) {
                    Image(
                        painter = painterResource(app.iconRes),
                        contentDescription = "${app.name}, обложка",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.width(54.dp).height(54.dp),
                    )
                }
            }
            BasicText(
                app.name,
                style = Type.Headline.copy(
                    color = if (state.focused && AerialSettings.liquidGlassEnabled) Color(0xFF1D1D1F) else Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                ),
            )
            AnimatedVisibility(visible = state.focused) {
                BasicText(
                    app.description,
                    style = Type.Caption.copy(
                        color = if (state.focused && AerialSettings.liquidGlassEnabled) Color(0xFF48484A) else Color.White.copy(alpha = 0.84f),
                        fontSize = 9.sp,
                    ),
                )
            }
            if (!state.focused) {
                BasicText(
                    if (selected) "Выбрано" else "Наведите для описания",
                    style = Type.Caption.copy(color = Color(0xFF9FC7FF), fontSize = 9.sp),
                )
            }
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
                    state.focused -> if (AerialSettings.liquidGlassEnabled) Color(0xFFF5F5F7) else Color(0xFF35465C)
                    selected -> Color.White.copy(alpha = if (AerialSettings.liquidGlassEnabled) 0.20f else 0.12f)
                    else -> Color.White.copy(alpha = if (AerialSettings.liquidGlassEnabled) 0.09f else 0.045f)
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
                BasicText(
                    title,
                    style = Type.Headline.copy(
                        color = if (state.focused) Color(0xFF1D1D1F) else Color.White,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                BasicText(
                    subtitle,
                    style = Type.Caption.copy(
                        color = if (state.focused && AerialSettings.liquidGlassEnabled) Color(0xFF48484A) else Color.White.copy(alpha = 0.76f),
                    ),
                )
            }
        }
    }
}
