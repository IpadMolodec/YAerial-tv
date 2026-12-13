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
    val context = LocalContext.current
    val categories = listOf(
        Triple("Видео", "Приложения для просмотра", "Видеоприложения и онлайн-кинотеатры."),
        Triple("Музыка", "Аудиосервисы", "Музыкальные приложения и интернет-радио."),
        Triple("Инструменты", "Полезные утилиты", "Приложения для настройки и обслуживания телевизора."),
    )
    val catalog = listOf(
        listOf(
            StoreApp("SmartTube", "Видеоплеер для Android TV", "GitHub · разработчик", "https://github.com/yuliskov/SmartTube"),
            StoreApp("VLC", "Универсальный аудио- и видеоплеер", "VideoLAN · официальный сайт", "https://www.videolan.org/vlc/download-android.html"),
            StoreApp("Kodi", "Медиатека и центр мультимедиа", "Kodi · официальный сайт", "https://kodi.tv/download/android/"),
        ),
        listOf(
            StoreApp("VLC", "Музыка и локальная медиатека", "VideoLAN · официальный сайт", "https://www.videolan.org/vlc/download-android.html"),
            StoreApp("Kodi", "Музыкальная библиотека и плеер", "Kodi · официальный сайт", "https://kodi.tv/download/android/"),
            StoreApp("Spotify", "Музыкальный сервис", "Google Play", "https://play.google.com/store/apps/details?id=com.spotify.music"),
        ),
        listOf(
            StoreApp("TV Bro", "Браузер, созданный для телевизоров", "GitHub · разработчик", "https://github.com/truefedex/tv-bro"),
            StoreApp("Send Files to TV", "Передача файлов между устройствами", "Google Play", "https://play.google.com/store/apps/details?id=com.yablio.sendfilestotv"),
            StoreApp("F-Droid", "Каталог свободных Android-приложений", "F-Droid · официальный сайт", "https://f-droid.org/"),
        ),
    )
    Box(modifier.background(Color(0xE90A101B))) {
        Column(
            modifier = Modifier.align(Alignment.CenterStart)
                .padding(start = contentStartInset, end = 150.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            BasicText("Магазин приложений", style = Type.Title.copy(color = Color.White))
            BasicText(
                "Выберите категорию",
                style = Type.Headline.copy(color = Color.White.copy(alpha = 0.78f)),
            )
            Row(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                categories.forEachIndexed { index, category ->
                    StoreCategoryCard(
                        title = category.first,
                        subtitle = category.second,
                        selected = selectedCategory == index,
                        delayMillis = index * 65,
                        onClick = { selectedCategory = index },
                    )
                }
            }
            Column(
                modifier = Modifier.padding(top = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BasicText(
                    categories[selectedCategory].first,
                    style = Type.Headline.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                )
                BasicText(
                    categories[selectedCategory].third,
                    style = Type.Caption.copy(color = Color.White.copy(alpha = 0.72f)),
                )
                BasicText(
                    "Выберите приложение, чтобы открыть официальный источник загрузки.",
                    style = Type.Caption.copy(color = Color.White.copy(alpha = 0.66f)),
                )
            }
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                catalog[selectedCategory].forEach { app ->
                    StoreAppCard(app) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(app.url)))
                        }
                    }
                }
            }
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
private fun StoreAppCard(app: StoreApp, onOpen: () -> Unit) {
    Pressable(
        onClick = onOpen,
        focusedScale = 1.035f,
        label = "${app.name}. Открыть официальный источник",
        modifier = Modifier.width(224.dp).height(126.dp),
    ) { state ->
        val surface by animateColorAsState(
            targetValue = if (state.focused) Color(0xFF294B75) else Color.White.copy(alpha = 0.075f),
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "storeAppSurface",
        )
        Column(
            modifier = Modifier.fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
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
                app.source,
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
