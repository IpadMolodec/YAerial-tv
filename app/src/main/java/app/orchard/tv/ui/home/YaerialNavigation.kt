package app.orchard.tv.ui.home

import android.content.Intent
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
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
    val context = LocalContext.current
    val categories = listOf(
        Triple("Видео", "Кинотеатры и видеоплееры", "Приложения для фильмов, сериалов и локального видео."),
        Triple("Музыка", "Плееры и музыкальные сервисы", "Музыка, интернет-радио и локальная медиатека."),
        Triple("Инструменты", "Полезные приложения для ТВ", "Браузеры, передача файлов и свободные каталоги."),
    )
    val catalog = listOf(
        listOf(
            StoreApp("SmartTube", "YouTube-клиент для Android TV с управлением пультом.", "GitHub · официальный проект", "https://github.com/yuliskov/SmartTube"),
            StoreApp("VLC", "Универсальный плеер для видео и аудио из локальных файлов и сети.", "VideoLAN · официальный сайт", "https://www.videolan.org/vlc/download-android.html"),
            StoreApp("Kodi", "Медиацентр с библиотекой фильмов, сериалов и дополнениями.", "Kodi · официальный сайт", "https://kodi.tv/download/android/"),
        ),
        listOf(
            StoreApp("VLC", "Музыкальный и аудиоплеер с поддержкой множества форматов.", "VideoLAN · официальный сайт", "https://www.videolan.org/vlc/download-android.html"),
            StoreApp("Kodi", "Музыкальная библиотека, плейлисты и воспроизведение из сети.", "Kodi · официальный сайт", "https://kodi.tv/download/android/"),
            StoreApp("Spotify", "Музыкальный стриминг. Совместимость с конкретной ТВ-приставкой зависит от версии приложения.", "Google Play", "https://play.google.com/store/apps/details?id=com.spotify.music"),
        ),
        listOf(
            StoreApp("TV Bro", "Браузер, интерфейс которого рассчитан на управление пультом.", "GitHub · официальный проект", "https://github.com/truefedex/tv-bro"),
            StoreApp("Send Files to TV", "Передача файлов между телевизором, телефоном и другими устройствами.", "Google Play", "https://play.google.com/store/apps/details?id=com.yablio.sendfilestotv"),
            StoreApp("F-Droid", "Каталог свободных приложений с открытым исходным кодом.", "F-Droid · официальный сайт", "https://f-droid.org/"),
        ),
    )
    val apps = catalog[selectedCategory]
    val selectedApp = apps[selectedAppIndex.coerceIn(apps.indices)]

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
                }
                Pressable(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selectedApp.url)))
                        }
                    },
                    focusedScale = 1.04f,
                    label = "Открыть официальный источник приложения ${selectedApp.name}",
                    modifier = Modifier.width(190.dp).height(58.dp),
                ) { state ->
                    Box(
                        Modifier.fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (state.focused) Color(0xFF477FC0) else Color(0xFF315D91)),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            "Открыть источник",
                            style = Type.Caption.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
            BasicText(
                "Выберите карточку кнопкой OK, затем откройте официальный источник загрузки.",
                style = Type.Caption.copy(color = Color.White.copy(alpha = 0.52f), fontSize = 10.sp),
            )
        }
    }
}

private data class StoreApp(
    val name: String,
    val description: String,
    val source: String,
    val url: String,
)

@Composable
private fun StoreAppCard(app: StoreApp, selected: Boolean, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        focusedScale = 1.035f,
        label = "${app.name}. Выбрать приложение",
        modifier = Modifier.width(224.dp).height(126.dp),
    ) { state ->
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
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
