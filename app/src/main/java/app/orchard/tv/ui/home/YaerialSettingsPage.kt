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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.orchard.tv.settings.AerialSettings
import app.orchard.tv.settings.AppTileShape
import app.orchard.tv.settings.AppNamesMode
import app.orchard.tv.settings.ClockHours
import app.orchard.tv.settings.ClockStyle
import app.orchard.tv.settings.Effects
import app.orchard.tv.settings.FocusStyle
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.theme.Glyph
import app.orchard.tv.ui.theme.GlyphIcon
import app.orchard.tv.ui.theme.Type

private val Panel = Color(0xE9162233)
private val Accent = Color(0xFF9FE8E2)

@Composable
/** Scrollable by design: the full personalization catalogue must remain reachable on short TV screens. */
internal fun YaerialSettingsPage(modifier: Modifier = Modifier, contentStartInset: Dp = 112.dp) {
    Column(
        modifier = modifier.background(Color(0xE908101C))
            .padding(start = contentStartInset, end = 72.dp, top = 38.dp, bottom = 28.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(15.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText("Персонализация", style = Type.LargeTitle.copy(color = Color.White, fontWeight = FontWeight.Bold))
                BasicText("Собери внешний вид главного экрана под себя", style = Type.Callout.copy(color = Color.White.copy(alpha = 0.62f)))
            }
            BasicText("ВНЕШНИЙ ВИД  /  YAERIAL", style = Type.Caption.copy(color = Accent.copy(alpha = 0.8f), letterSpacing = 1.2.sp))
        }

        SettingsSection("РАСПОЛОЖЕНИЕ", "Как приложения размещаются на главном экране") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceCard("Один ряд", if (AerialSettings.oneRowHome) "Выбрано" else "Компактная лента", Glyph.Bag,
                    AerialSettings.oneRowHome, { AerialSettings.chooseOneRowHome(true) }, Modifier.weight(1f))
                ChoiceCard("Два ряда", if (!AerialSettings.oneRowHome) "Выбрано" else "Больше места для обоев", Glyph.Bag,
                    !AerialSettings.oneRowHome, { AerialSettings.chooseOneRowHome(false) }, Modifier.weight(1f))
                ActionCard("Плиток в ряду", "${AerialSettings.homeColumns}", Glyph.Photo, Modifier.weight(1f)) {
                    AerialSettings.chooseHomeColumns(if (AerialSettings.homeColumns >= 14) 2 else AerialSettings.homeColumns + 1)
                }
            }
        }

        SettingsSection("ЧАСЫ И ИНФОРМАЦИЯ", "Положение, размер и оформление часов") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceCard("Слева", "Верхний левый угол", Glyph.Sun,
                    !AerialSettings.clockRight, { AerialSettings.chooseClockRight(false) }, Modifier.weight(1f))
                ChoiceCard("Справа", "Верхний правый угол", Glyph.Sun,
                    AerialSettings.clockRight, { AerialSettings.chooseClockRight(true) }, Modifier.weight(1f))
                ChoiceCard("Крупные часы", if (AerialSettings.largeClock) "Включены" else "Обычный размер", Glyph.Sun,
                    AerialSettings.largeClock, { AerialSettings.chooseLargeClock(!AerialSettings.largeClock) }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClockChoice("Классические", "12:45", ClockStyle.Classic, Modifier.weight(1f))
                ClockChoice("Pixel", "12 : 45", ClockStyle.Pixel, Modifier.weight(1f))
                ClockChoice("Циферблат", "◷", ClockStyle.Dial, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceCard("Автоформат", if (AerialSettings.clockHours == ClockHours.System) "Как в системе" else "Не выбран", Glyph.Info,
                    AerialSettings.clockHours == ClockHours.System, { AerialSettings.chooseClockHours(ClockHours.System) }, Modifier.weight(1f))
                ChoiceCard("24 часа", "18:45", Glyph.Info,
                    AerialSettings.clockHours == ClockHours.H24, { AerialSettings.chooseClockHours(ClockHours.H24) }, Modifier.weight(1f))
                ChoiceCard("12 часов", "6:45", Glyph.Info,
                    AerialSettings.clockHours == ClockHours.H12, { AerialSettings.chooseClockHours(ClockHours.H12) }, Modifier.weight(1f))
            }
        }

        SettingsSection("ВИД ПРИЛОЖЕНИЙ", "Форма, подписи и визуальный стиль") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionCard("Форма плиток", shapeName(AerialSettings.appShape), Glyph.Photo, Modifier.weight(1f)) {
                    val shapes = AppTileShape.entries
                    AerialSettings.chooseAppShape(shapes[(shapes.indexOf(AerialSettings.appShape) + 1) % shapes.size])
                }
                ActionCard("Названия", when (AerialSettings.appNamesMode) {
                    AppNamesMode.Focused -> "Только выбранное"
                    AppNamesMode.All -> "Все приложения"
                    AppNamesMode.None -> "Скрыты"
                }, Glyph.Info, Modifier.weight(1f)) {
                    AerialSettings.chooseAppNamesMode(when (AerialSettings.appNamesMode) {
                        AppNamesMode.Focused -> AppNamesMode.All
                        AppNamesMode.All -> AppNamesMode.None
                        AppNamesMode.None -> AppNamesMode.Focused
                    })
                }
                ChoiceCard("Стеклянная подложка", if (AerialSettings.homePlate) "Включена" else "Выключена", Glyph.Photo,
                    AerialSettings.homePlate, { AerialSettings.chooseHomePlate(!AerialSettings.homePlate) }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceCard("Liquid Glass", "Материалы панелей", Glyph.Photo,
                    AerialSettings.liquidGlassEnabled, { AerialSettings.chooseLiquidGlass(!AerialSettings.liquidGlassEnabled) }, Modifier.weight(1f))
                ActionCard("Анимации", when (AerialSettings.effects) {
                    Effects.Auto -> "Автоматически"
                    Effects.Full -> "Максимум"
                    Effects.Lite -> "Лёгкие"
                }, Glyph.Sun, Modifier.weight(1f)) {
                    AerialSettings.chooseEffects(when (AerialSettings.effects) {
                        Effects.Auto -> Effects.Full
                        Effects.Full -> Effects.Lite
                        Effects.Lite -> Effects.Auto
                    })
                }
                ChoiceCard("Фокус", if (AerialSettings.focusStyle == FocusStyle.HighContrast) "Контрастный" else "Стандартный", Glyph.Sun,
                    AerialSettings.focusStyle == FocusStyle.HighContrast, {
                        AerialSettings.chooseFocusStyle(if (AerialSettings.focusStyle == FocusStyle.HighContrast) FocusStyle.Standard else FocusStyle.HighContrast)
                    }, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun SettingsSection(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Panel).border(1.dp, Color.White.copy(alpha = 0.075f), RoundedCornerShape(22.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(title, style = Type.Caption.copy(color = Accent, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp))
            BasicText(subtitle, style = Type.Caption.copy(color = Color.White.copy(alpha = 0.58f)))
        }
        content()
    }
}

@Composable
private fun ClockChoice(title: String, preview: String, style: ClockStyle, modifier: Modifier) {
    val selected = AerialSettings.clockStyle == style
    Pressable(
        onClick = { AerialSettings.chooseClockStyle(style) },
        focusedScale = 1.025f,
        label = "Стиль часов: $title",
        modifier = modifier.height(72.dp),
    ) { state ->
        val shape = RoundedCornerShape(15.dp)
        val bg = animateFloatAsState(if (selected) 0.25f else if (state.focused) 0.18f else 0.07f,
            spring(stiffness = Spring.StiffnessMedium), label = "clockChoice").value
        Column(
            Modifier.fillMaxWidth().height(72.dp).clip(shape).background(Accent.copy(alpha = bg))
                .then(if (selected || state.focused) Modifier.border(if (selected) 2.dp else 1.dp, if (selected) Accent else Color.White.copy(alpha = 0.75f), shape) else Modifier)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(preview, style = Type.Title.copy(color = Color.White, fontWeight = FontWeight.Bold))
            BasicText(title + if (selected) "  ✓" else "", style = Type.Caption.copy(color = Color.White.copy(alpha = 0.75f)))
        }
    }
}

@Composable
private fun ChoiceCard(title: String, value: String, glyph: Glyph, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(15.dp)
    Pressable(onClick = onClick, focusedScale = 1.02f, label = "$title: $value", modifier = modifier.height(76.dp)) { state ->
        val alpha = animateFloatAsState(if (selected) 0.22f else if (state.focused) 0.17f else 0.065f,
            spring(stiffness = Spring.StiffnessMedium), label = "choiceCard").value
        Column(
            Modifier.fillMaxWidth().height(76.dp).clip(shape).background(Accent.copy(alpha = alpha))
                .then(if (selected || state.focused) Modifier.border(if (selected) 2.dp else 1.dp, if (selected) Accent else Color.White.copy(alpha = 0.7f), shape) else Modifier)
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                GlyphIcon(glyph, Color.White.copy(alpha = 0.78f), 15.dp)
                BasicText(title, style = Type.Caption.copy(color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp))
            }
            BasicText(value, style = Type.Callout.copy(color = Color.White, fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun ActionCard(title: String, value: String, glyph: Glyph, modifier: Modifier = Modifier, onClick: () -> Unit) {
    ChoiceCard(title, value, glyph, false, onClick, modifier)
}

private fun shapeName(shape: AppTileShape): String = when (shape) {
    AppTileShape.Rectangular -> "Прямоугольник"
    AppTileShape.Square -> "Квадрат"
    AppTileShape.Circle -> "Круг"
    AppTileShape.RoundedSquare -> "Скруглённый квадрат"
    AppTileShape.Triangle -> "Треугольник"
    AppTileShape.Diamond -> "Ромб"
    AppTileShape.Pentagon -> "Пятиугольник"
    AppTileShape.Hexagon -> "Шестиугольник"
    AppTileShape.Octagon -> "Восьмиугольник"
    AppTileShape.Capsule -> "Капсула"
    AppTileShape.DoubleBubble -> "Два шара"
}
