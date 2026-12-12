package app.orchard.tv.ui.home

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
import androidx.compose.foundation.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.theme.Glyph
import app.orchard.tv.ui.theme.GlyphIcon
import app.orchard.tv.ui.theme.Type

@Composable
internal fun YaerialNavigationRail(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.width(78.dp).fillMaxHeight(0.48f),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        YaerialNavigationItem(
            label = "Главная",
            glyph = Glyph.Home,
            selected = selected == 0,
            onClick = { onSelect(0) },
        )
        YaerialNavigationItem(
            label = "Магазин",
            glyph = Glyph.Bag,
            selected = selected == 1,
            onClick = { onSelect(1) },
        )
    }
}

@Composable
private fun YaerialNavigationItem(
    label: String,
    glyph: Glyph,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Pressable(
        onClick = onClick,
        focusedScale = 1.06f,
        label = label,
        modifier = Modifier.fillMaxWidth().height(76.dp),
    ) { state ->
        val active = selected || state.focused
        Column(
            modifier = Modifier.fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(if (active) Color.White.copy(alpha = if (selected) 0.18f else 0.12f) else Color.Black.copy(alpha = 0.18f))
                .padding(vertical = 9.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            GlyphIcon(glyph, Color.White.copy(alpha = if (active) 1f else 0.72f), 23.dp)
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
internal fun YaerialStoreLanding(modifier: Modifier = Modifier) {
    Box(modifier.background(Color(0xE90A101B))) {
        Column(
            modifier = Modifier.align(Alignment.CenterStart)
                .padding(start = 72.dp, end = 150.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            BasicText("Магазин приложений", style = Type.Title.copy(color = Color.White))
            BasicText(
                "Единый каталог приложений для телевизора.",
                style = Type.Headline.copy(color = Color.White.copy(alpha = 0.78f)),
            )
            Row(
                modifier = Modifier.padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StoreCategoryCard("Видео", "Приложения для просмотра")
                StoreCategoryCard("Музыка", "Аудиосервисы")
                StoreCategoryCard("Инструменты", "Полезные утилиты")
            }
            BasicText(
                "Каталог пока разрабатывается. Установка будет запускаться только через системное подтверждение Android.",
                style = Type.Caption.copy(color = Color.White.copy(alpha = 0.62f)),
            )
        }
    }
}

@Composable
private fun StoreCategoryCard(title: String, subtitle: String) {
    Column(
        modifier = Modifier.width(176.dp).height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BasicText(title, style = Type.Headline.copy(color = Color.White, fontWeight = FontWeight.SemiBold))
        BasicText(subtitle, style = Type.Caption.copy(color = Color.White.copy(alpha = 0.68f)))
    }
}
