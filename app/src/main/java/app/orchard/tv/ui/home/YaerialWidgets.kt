package app.orchard.tv.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.orchard.tv.settings.AerialSettings
import app.orchard.tv.settings.AppTileShape
import app.orchard.tv.settings.Effects
import app.orchard.tv.settings.FocusStyle
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.theme.Glyph
import app.orchard.tv.ui.theme.GlyphIcon
import app.orchard.tv.ui.theme.Type
import app.orchard.tv.weather.Weather
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun YaerialHomeWidgets(modifier: Modifier = Modifier, size: Int, now: LocalDateTime) {
    val width = when (size) { 0 -> 142.dp; 2 -> 204.dp; else -> 170.dp }
    val height = when (size) { 0 -> 76.dp; 2 -> 108.dp; else -> 90.dp }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeWidgetCard("ВРЕМЯ", Glyph.Sun, width, height, now.format(DateTimeFormatter.ofPattern("HH:mm"))) {
            now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
        }
        HomeWidgetCard("ПОГОДА", Glyph.CloudSun, width, height, Weather.now?.let { "${it.celsius}°" } ?: "Нет данных") {
            Weather.place ?: "Погода обновится при подключении"
        }
        HomeWidgetCard("КАЛЕНДАРЬ", Glyph.Calendar, width, height, now.format(DateTimeFormatter.ofPattern("d"))) {
            now.format(DateTimeFormatter.ofPattern("MMMM", Locale.getDefault()))
        }
    }
}

@Composable
private fun HomeWidgetCard(title: String, glyph: Glyph, width: Dp, height: Dp, value: String, detail: () -> String) {
    val shape = RoundedCornerShape(20.dp)
    Pressable(
        onClick = { AerialSettings.chooseWidgetSize((AerialSettings.widgetSize + 1) % 3) },
        focusedScale = 1.045f,
        label = "$title. Нажмите, чтобы изменить размер виджетов",
        modifier = Modifier.width(width).height(height),
    ) { state ->
        val scale = animateFloatAsState(if (state.focused) 1.025f else 1f,
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "widgetScale").value
        Column(
            Modifier.fillMaxWidth().height(height).graphicsLayerScale(scale).clip(shape)
                .background(if (state.focused) Color(0xE83A587C) else Color(0xB91B2432))
                .then(if (state.focused) Modifier.border(2.dp, Color.White.copy(alpha = 0.9f), shape) else Modifier)
                .padding(horizontal = 15.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                GlyphIcon(glyph, Color.White.copy(alpha = 0.8f), 16.dp)
                BasicText(title, style = Type.Caption.copy(color = Color.White.copy(alpha = 0.78f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold))
            }
            BasicText(value, style = Type.Title.copy(color = Color.White, fontSize = if (height < 85.dp) 23.sp else 28.sp))
            BasicText(detail(), style = Type.Caption.copy(color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp))
        }
    }
}

@Composable
internal fun YaerialSettingsPage(modifier: Modifier = Modifier, contentStartInset: Dp = 112.dp) {
    Column(
        modifier = modifier.background(Color(0xE90A101B))
            .padding(start = contentStartInset, end = 100.dp, top = 62.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BasicText("Настройки Yaerial", style = Type.LargeTitle.copy(color = Color.White))
        BasicText("Настрой внешний вид главного экрана", style = Type.Callout.copy(color = Color.White.copy(alpha = 0.7f)))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsAction("Виджеты", if (AerialSettings.homeWidgets) "Включены" else "Выключены", Glyph.Calendar,
                { AerialSettings.chooseHomeWidgets(!AerialSettings.homeWidgets) })
            SettingsAction("Размер виджетов", listOf("Компактный", "Средний", "Большой")[AerialSettings.widgetSize], Glyph.Move,
                { AerialSettings.chooseWidgetSize((AerialSettings.widgetSize + 1) % 3) })
            SettingsAction("Положение", listOf("Слева", "По центру", "Справа")[AerialSettings.widgetPosition], Glyph.Move,
                { AerialSettings.chooseWidgetPosition((AerialSettings.widgetPosition + 1) % 3) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsAction("Анимации", when (AerialSettings.effects) { Effects.Auto -> "Авто"; Effects.Full -> "Максимум"; Effects.Lite -> "Лёгкие" }, Glyph.Sun,
                { AerialSettings.chooseEffects(when (AerialSettings.effects) { Effects.Auto -> Effects.Full; Effects.Full -> Effects.Lite; Effects.Lite -> Effects.Auto }) })
            SettingsAction("Подсветка фокуса", if (AerialSettings.focusStyle == FocusStyle.HighContrast) "Контрастная" else "Стандартная", Glyph.Sun,
                { AerialSettings.chooseFocusStyle(if (AerialSettings.focusStyle == FocusStyle.HighContrast) FocusStyle.Standard else FocusStyle.HighContrast) })
            SettingsAction("Форма плиток", when (AerialSettings.appShape) { AppTileShape.Rectangular -> "Прямоугольник"; AppTileShape.Square -> "Квадрат"; AppTileShape.Circle -> "Круг" }, Glyph.Photo,
                { AerialSettings.chooseAppShape(when (AerialSettings.appShape) { AppTileShape.Rectangular -> AppTileShape.Square; AppTileShape.Square -> AppTileShape.Circle; AppTileShape.Circle -> AppTileShape.Rectangular }) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsAction("Приложений в ряду", AerialSettings.homeColumns.toString(), Glyph.Bag,
                { AerialSettings.chooseHomeColumns(if (AerialSettings.homeColumns >= 14) 2 else AerialSettings.homeColumns + 1) })
            SettingsAction("Стеклянная подложка", if (AerialSettings.homePlate) "Включена" else "Выключена", Glyph.Photo,
                { AerialSettings.chooseHomePlate(!AerialSettings.homePlate) })
            SettingsAction("Все названия", if (AerialSettings.showAllNames) "Показаны" else "Только выбранное", Glyph.Info,
                { AerialSettings.chooseShowAllNames(!AerialSettings.showAllNames) })
        }
        Spacer(Modifier.height(2.dp))
        BasicText("OK на виджете меняет его размер. Положение и остальные параметры доступны здесь.", style = Type.Caption.copy(color = Color.White.copy(alpha = 0.66f)))
    }
}

@Composable
private fun SettingsAction(title: String, value: String, glyph: Glyph, onClick: () -> Unit) {
    val shape = RoundedCornerShape(17.dp)
    Pressable(onClick = onClick, focusedScale = 1.035f, label = "$title: $value. Нажмите, чтобы изменить",
        modifier = Modifier.width(206.dp).height(104.dp)) { state ->
        val bg = animateFloatAsState(if (state.focused) 0.28f else 0.11f, spring(stiffness = Spring.StiffnessMedium), label = "settingBg").value
        Column(Modifier.fillMaxWidth().height(104.dp).clip(shape).background(Color.White.copy(alpha = bg))
            .then(if (state.focused) Modifier.border(2.dp, Color.White.copy(alpha = 0.9f), shape) else Modifier)
            .padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlyphIcon(glyph, Color.White.copy(alpha = 0.85f), 17.dp)
                BasicText(title, style = Type.Caption.copy(color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp))
            }
            BasicText(value, style = Type.Headline.copy(color = Color.White, fontWeight = FontWeight.SemiBold))
        }
    }
}

private fun Modifier.graphicsLayerScale(scale: Float): Modifier = graphicsLayer {
    scaleX = scale
    scaleY = scale
}
