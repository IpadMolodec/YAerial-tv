package app.orchard.tv.ui.home

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.getSystemService
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.theme.Type
import app.orchard.tv.weather.Weather
import app.orchard.tv.weather.WeatherKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private data class HomeWidgetSpec(val id: String, val title: String, val hint: String)

private val homeWidgetCatalog = listOf(
    HomeWidgetSpec("clock", "Часы", "Текущее время"),
    HomeWidgetSpec("date", "Дата", "День недели и календарная дата"),
    HomeWidgetSpec("weather", "Погода", "Температура и состояние погоды"),
    HomeWidgetSpec("network", "Сеть", "Состояние подключения"),
    HomeWidgetSpec("memory", "Память", "Использование оперативной памяти"),
    HomeWidgetSpec("storage", "Хранилище", "Свободное место устройства"),
    HomeWidgetSpec("apps", "Приложения", "Количество установленных приложений"),
)

private object HomeWidgetStore {
    private const val PREFS = "home_widgets"
    private var initialized = false
    private var prefs: android.content.SharedPreferences? = null

    var selected by mutableStateOf(listOf("clock", "weather", "date"))
        private set
    var wide by mutableStateOf(setOf("clock", "weather"))
        private set

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val valid = homeWidgetCatalog.map { it.id }.toSet()
        selected = (prefs?.getString("selected", null)?.split(',') ?: selected)
            .filter { it in valid }.distinct()
        wide = (prefs?.getString("wide", null)?.split(',') ?: wide.toList())
            .filter { it in selected }.toSet()
    }

    private fun save() {
        prefs?.edit()
            ?.putString("selected", selected.joinToString(","))
            ?.putString("wide", wide.joinToString(","))
            ?.apply()
    }

    fun add(id: String) {
        if (id !in selected && homeWidgetCatalog.any { it.id == id }) {
            selected = selected + id
            save()
        }
    }

    fun remove(id: String) {
        selected = selected - id
        wide = wide - id
        save()
    }

    fun move(id: String, delta: Int) {
        val from = selected.indexOf(id)
        val to = from + delta
        if (from < 0 || to !in selected.indices) return
        selected = selected.toMutableList().apply {
            add(to, removeAt(from))
        }
        save()
    }

    fun toggleSize(id: String) {
        wide = if (id in wide) wide - id else wide + id
        save()
    }
}

@Composable
internal fun WidgetsPage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LaunchedEffect(context) { HomeWidgetStore.init(context) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var adding by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val chosen = HomeWidgetStore.selected
    val available = homeWidgetCatalog.filter { it.id !in chosen }

    Box(modifier.background(Color(0xF008101A))) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 148.dp, end = 76.dp, top = 38.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText("Виджеты", style = Type.LargeTitle.copy(color = Color.White, fontWeight = FontWeight.Bold))
                    BasicText("Настрой главную панель: добавляй, переставляй и меняй размер блоков",
                        style = Type.Callout.copy(color = Color.White.copy(alpha = 0.62f)))
                }
                WidgetAction("Добавить", enabled = available.isNotEmpty()) { adding = !adding }
            }

            if (adding) {
                WidgetSection("ДОСТУПНЫЕ ВИДЖЕТЫ", "Выбери блок, который появится на панели") {
                    if (available.isEmpty()) {
                        BasicText("Все доступные виджеты уже добавлены", style = Type.Caption.copy(color = Color.White.copy(alpha = 0.65f)))
                    } else {
                        available.chunked(2).forEach { pair ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                pair.forEach { spec ->
                                    WidgetAction(spec.title + "  +", true, Modifier.weight(1f)) {
                                        HomeWidgetStore.add(spec.id)
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            WidgetSection("МОЯ ПАНЕЛЬ", "Изменения сохраняются автоматически на этом устройстве") {
                if (chosen.isEmpty()) {
                    BasicText("Пока нет виджетов. Нажми «Добавить», чтобы собрать свою панель.",
                        style = Type.Callout.copy(color = Color.White.copy(alpha = 0.7f)))
                } else {
                    var index = 0
                    while (index < chosen.size) {
                        val id = chosen[index]
                        val wide = id in HomeWidgetStore.wide
                        val nextId = chosen.getOrNull(index + 1)?.takeUnless { it in HomeWidgetStore.wide }
                        if (wide) {
                            WidgetCard(
                                spec = homeWidgetCatalog.first { it.id == id },
                                value = widgetValue(id, context, now),
                                wide = true,
                                first = index == 0,
                                last = index == chosen.lastIndex,
                                modifier = Modifier.fillMaxWidth(),
                                onMoveUp = { HomeWidgetStore.move(id, -1) },
                                onMoveDown = { HomeWidgetStore.move(id, 1) },
                                onSize = { HomeWidgetStore.toggleSize(id) },
                                onRemove = { HomeWidgetStore.remove(id) },
                            )
                            index++
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                listOfNotNull(id, nextId).forEach { itemId ->
                                    WidgetCard(
                                        spec = homeWidgetCatalog.first { it.id == itemId },
                                        value = widgetValue(itemId, context, now),
                                        wide = false,
                                        first = index == 0 && itemId == id,
                                        last = chosen.lastOrNull() == itemId,
                                        modifier = Modifier.weight(1f),
                                        onMoveUp = { HomeWidgetStore.move(itemId, -1) },
                                        onMoveDown = { HomeWidgetStore.move(itemId, 1) },
                                        onSize = { HomeWidgetStore.toggleSize(itemId) },
                                        onRemove = { HomeWidgetStore.remove(itemId) },
                                    )
                                }
                                if (nextId == null) Spacer(Modifier.weight(1f))
                            }
                            index += if (nextId == null) 1 else 2
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetSection(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Color(0xD91B293A)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(title, style = Type.Caption.copy(color = Color(0xFF9FE8E2), fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp))
            BasicText(subtitle, style = Type.Caption.copy(color = Color.White.copy(alpha = 0.58f)))
        }
        content()
    }
}

@Composable
private fun WidgetAction(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Pressable(
        onClick = onClick,
        enabled = enabled,
        focusedScale = 1.025f,
        label = label,
        modifier = modifier.height(44.dp),
    ) { state ->
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp))
                .background(Color.White.copy(alpha = if (state.focused) 0.19f else 0.09f))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(label, style = Type.Callout.copy(color = Color.White, fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun WidgetCard(
    spec: HomeWidgetSpec,
    value: String,
    wide: Boolean,
    first: Boolean,
    last: Boolean,
    modifier: Modifier,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSize: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF243448))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(spec.title.uppercase(), style = Type.Caption.copy(color = Color(0xFF9FE8E2), fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp))
            Spacer(Modifier.weight(1f))
            BasicText(if (wide) "ШИРОКИЙ" else "КОМПАКТНЫЙ",
                style = Type.Caption.copy(color = Color.White.copy(alpha = 0.48f), fontSize = 9.sp))
        }
        BasicText(value, style = Type.Title.copy(color = Color.White, fontWeight = FontWeight.SemiBold), maxLines = 2)
        BasicText(spec.hint, style = Type.Caption.copy(color = Color.White.copy(alpha = 0.58f)), maxLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WidgetAction("↑", !first, Modifier.width(42.dp)) { onMoveUp() }
            WidgetAction("↓", !last, Modifier.width(42.dp)) { onMoveDown() }
            WidgetAction(if (wide) "−" else "+", true, Modifier.width(42.dp)) { onSize() }
            WidgetAction("Убрать", true, Modifier.weight(1f)) { onRemove() }
        }
    }
}

private fun widgetValue(id: String, context: Context, now: Long): String = when (id) {
    "clock" -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
    "date" -> SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(now))
    "weather" -> Weather.shown(now)?.let { reading ->
        val kind = when (reading.kind) {
            WeatherKind.Clear -> "Ясно"
            WeatherKind.PartlyCloudy -> "Переменная облачность"
            WeatherKind.Cloudy -> "Облачно"
            WeatherKind.Fog -> "Туман"
            WeatherKind.Rain -> "Дождь"
            WeatherKind.Snow -> "Снег"
            WeatherKind.Thunder -> "Гроза"
        }
        "${reading.celsius}°  ·  $kind"
    } ?: "Нет свежих данных"
    "network" -> {
        val cm = context.getSystemService<ConnectivityManager>()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            if (cm?.activeNetworkInfo?.isConnected == true) "Подключено" else "Нет подключения"
        } else {
            val network = cm?.activeNetwork
            val caps = network?.let { cm.getNetworkCapabilities(it) }
            when {
                caps == null -> "Нет подключения"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi подключён"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet подключён"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Мобильная сеть"
                else -> "Подключено"
            }
        }
    }
    "memory" -> {
        val info = ActivityManager.MemoryInfo()
        context.getSystemService<ActivityManager>()?.getMemoryInfo(info)
        val total = info.totalMem / (1024 * 1024)
        val free = info.availMem / (1024 * 1024)
        "${(total - free).coerceAtLeast(0)} / ${total} МБ занято"
    }
    "storage" -> runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        val free = stat.availableBytes / (1024 * 1024 * 1024)
        val total = stat.totalBytes / (1024 * 1024 * 1024)
        "$free / $total ГБ свободно"
    }.getOrDefault("Нет данных")
    "apps" -> runCatching {
        "${context.packageManager.getInstalledApplications(0).size} приложений установлено"
    }.getOrDefault("Нет данных")
    else -> "Нет данных"
}
