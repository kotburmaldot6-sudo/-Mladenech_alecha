package com.bdim.applelauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BasicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

private val Ink = Color(0xFF101A2D)
private val GlassWhite = Color.White.copy(alpha = 0.12f)
private val GlassBorder = Color.White.copy(alpha = 0.19f)
private val MutedWhite = Color.White.copy(alpha = 0.68f)

private data class LauncherApp(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(13, 22, 39)
        window.navigationBarColor = android.graphics.Color.rgb(13, 22, 39)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink,
                surface = Color(0xFF1C2940),
                primary = Color(0xFFB8D7FF),
                onPrimary = Ink,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                AppleLauncher()
            }
        }
    }
}

@Composable
private fun AppleLauncher() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("apple_launcher_preferences", android.content.Context.MODE_PRIVATE)
    }

    var apps by remember { mutableStateOf<List<LauncherApp>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var screen by rememberSaveable { mutableStateOf("home") }
    var searchText by rememberSaveable { mutableStateOf("") }
    var showLabels by remember { mutableStateOf(preferences.getBoolean("show_labels", true)) }
    var gridColumns by remember { mutableIntStateOf(preferences.getInt("grid_columns", 4).coerceIn(3, 5)) }
    var currentTime by remember { mutableStateOf(LocalTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1000)
        }
    }

    LaunchedEffect(Unit) {
        isLoading = true
        apps = loadLauncherApps(context.packageManager, context.packageName)
        isLoading = false
    }

    val dockApps = remember(apps) { chooseDockApps(apps) }
    val homeApps = remember(apps, dockApps) {
        val dockPackages = dockApps.map { it.packageName }.toSet()
        apps.filterNot { it.packageName in dockPackages }.take(gridColumns * 3)
    }
    val filteredApps = remember(apps, searchText) {
        if (searchText.isBlank()) apps
        else apps.filter {
            it.label.contains(searchText.trim(), ignoreCase = true) ||
                it.packageName.contains(searchText.trim(), ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0B1426), Color(0xFF1B3152), Color(0xFF111C31))
                )
            )
    ) {
        Box(
            Modifier
                .offset(x = (-110).dp, y = 110.dp)
                .size(300.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0x554E9BFF), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 120.dp, y = (-100).dp)
                .size(340.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0x444A6DCC), Color.Transparent)),
                    CircleShape
                )
        )

        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (screen) {
                    "apps" -> AppsScreen(
                        apps = filteredApps,
                        isLoading = isLoading,
                        query = searchText,
                        onQueryChange = { searchText = it },
                        columns = gridColumns,
                        showLabels = showLabels,
                        onLaunch = { launchApp(context, it) }
                    )
                    "search" -> SearchScreen(
                        apps = filteredApps,
                        isLoading = isLoading,
                        query = searchText,
                        onQueryChange = { searchText = it },
                        columns = gridColumns,
                        showLabels = showLabels,
                        onLaunch = { launchApp(context, it) },
                        onClear = { searchText = "" }
                    )
                    "settings" -> SettingsScreen(
                        showLabels = showLabels,
                        onShowLabelsChange = {
                            showLabels = it
                            preferences.edit().putBoolean("show_labels", it).apply()
                        },
                        gridColumns = gridColumns,
                        onGridColumnsChange = {
                            gridColumns = it
                            preferences.edit().putInt("grid_columns", it).apply()
                        }
                    )
                    else -> HomeScreen(
                        apps = homeApps,
                        dockApps = dockApps,
                        time = currentTime,
                        columns = gridColumns,
                        showLabels = showLabels,
                        isLoading = isLoading,
                        onLaunch = { launchApp(context, it) },
                        onOpenApps = { screen = "apps"; searchText = "" },
                        onOpenSearch = { screen = "search"; searchText = "" },
                        onOpenSettings = { screen = "settings" }
                    )
                }
            }

            LauncherNavigationBar(
                currentScreen = screen,
                onSelect = { destination ->
                    screen = destination
                    if (destination == "apps" || destination == "search") searchText = ""
                }
            )
        }
    }
}

@Suppress("DEPRECATION")
private fun loadLauncherApps(
    packageManager: PackageManager,
    ownPackage: String
): List<LauncherApp> {
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return packageManager.queryIntentActivities(launcherIntent, 0)
        .asSequence()
        .filter { it.activityInfo.packageName != ownPackage }
        .distinctBy { it.activityInfo.packageName }
        .mapNotNull { resolveInfo ->
            runCatching {
                LauncherApp(
                    label = resolveInfo.loadLabel(packageManager).toString(),
                    packageName = resolveInfo.activityInfo.packageName,
                    icon = resolveInfo.loadIcon(packageManager)
                )
            }.getOrNull()
        }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
        .toList()
}

private fun chooseDockApps(apps: List<LauncherApp>): List<LauncherApp> {
    val groups = listOf(
        listOf("phone", "dialer", "телефон", "звон"),
        listOf("message", "messaging", "sms", "сообщ", "чат"),
        listOf("chrome", "browser", "брауз"),
        listOf("camera", "камера")
    )
    val chosen = mutableListOf<LauncherApp>()
    groups.forEach { words ->
        apps.firstOrNull { app ->
            val haystack = (app.label + " " + app.packageName).lowercase(Locale.getDefault())
            words.any { haystack.contains(it) } && chosen.none { it.packageName == app.packageName }
        }?.let(chosen::add)
    }
    apps.forEach { app ->
        if (chosen.size < 4 && chosen.none { it.packageName == app.packageName }) chosen.add(app)
    }
    return chosen.take(4)
}

private fun launchApp(context: android.content.Context, app: LauncherApp) {
    runCatching {
        context.packageManager.getLaunchIntentForPackage(app.packageName)?.let { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}

@Composable
private fun HomeScreen(
    apps: List<LauncherApp>,
    dockApps: List<LauncherApp>,
    time: LocalTime,
    columns: Int,
    showLabels: Boolean,
    isLoading: Boolean,
    onLaunch: (LauncherApp) -> Unit,
    onOpenApps: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val today = LocalDate.now()
    val weekday = today.dayOfWeek.getDisplayName(DateTextStyle.FULL, Locale("ru"))
        .replaceFirstChar { it.titlecase(Locale("ru")) }
    val month = today.month.getDisplayName(DateTextStyle.FULL, Locale("ru"))
        .replaceFirstChar { it.titlecase(Locale("ru")) }
    val greeting = when (time.hour) {
        in 5..11 -> "Доброе утро"
        in 12..17 -> "Добрый день"
        in 18..22 -> "Добрый вечер"
        else -> "Доброй ночи"
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "APPLE LAUNCHER",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.4.sp
                )
                Text(
                    "Главный экран",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(GlassWhite)
                    .border(1.dp, GlassBorder, CircleShape)
            ) {
                Icon(Icons.Filled.Tune, contentDescription = "Настройки", tint = Color.White)
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0x663B6190), Color(0x332D4668), Color(0x554E6C94))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(30.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            Text(greeting, color = MutedWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    time.format(DateTimeFormatter.ofPattern("HH:mm")),
                    color = Color.White,
                    fontSize = 57.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "LOCAL",
                    modifier = Modifier.padding(bottom = 12.dp),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 9.sp,
                    letterSpacing = 1.8.sp
                )
            }
            Text(
                weekday + ", " + today.dayOfMonth + " " + month,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 14.sp
            )
        }

        SearchBar(
            value = "",
            placeholder = "Найти приложение",
            onValueChange = {},
            onClick = onOpenSearch,
            readOnly = true
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Приложения",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                "Все",
                color = Color(0xFFB8D7FF),
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenApps)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        if (isLoading) {
            Text("Загружаем приложения…", color = MutedWhite, fontSize = 13.sp)
        } else if (apps.isEmpty()) {
            Text("Пока не найдено приложений для главного экрана.", color = MutedWhite)
        } else {
            apps.chunked(columns).forEach { appRow ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    appRow.forEach { app ->
                        Box(Modifier.weight(1f)) {
                            AppTile(
                                app = app,
                                iconSize = 57.dp,
                                showLabel = showLabels,
                                onClick = { onLaunch(app) }
                            )
                        }
                    }
                    repeat((columns - appRow.size).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        if (dockApps.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(27.dp))
                    .background(Color.White.copy(alpha = 0.13f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(27.dp))
                    .padding(horizontal = 9.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEach { app ->
                    Box(Modifier.weight(1f)) {
                        AppTile(
                            app = app,
                            iconSize = 48.dp,
                            showLabel = false,
                            onClick = { onLaunch(app) }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun AppsScreen(
    apps: List<LauncherApp>,
    isLoading: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    columns: Int,
    showLabels: Boolean,
    onLaunch: (LauncherApp) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)
    ) {
        Text(
            "Библиотека",
            color = Color.White,
            fontSize = 29.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            apps.size.toString() + " приложений",
            color = MutedWhite,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 3.dp, bottom = 17.dp)
        )
        SearchBar(
            value = query,
            placeholder = "Поиск приложений",
            onValueChange = onQueryChange
        )
        Spacer(Modifier.height(15.dp))
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Загружаем приложения…", color = MutedWhite)
            }
        } else if (apps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Ничего не найдено", color = MutedWhite)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 5.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    AppTile(
                        app = app,
                        iconSize = 57.dp,
                        showLabel = showLabels,
                        onClick = { onLaunch(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(
    apps: List<LauncherApp>,
    isLoading: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    columns: Int,
    showLabels: Boolean,
    onLaunch: (LauncherApp) -> Unit,
    onClear: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)
    ) {
        Text(
            "Поиск",
            color = Color.White,
            fontSize = 29.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 17.dp)
        )
        SearchBar(
            value = query,
            placeholder = "Название или пакет приложения",
            onValueChange = onQueryChange,
            onClear = onClear
        )
        Spacer(Modifier.height(16.dp))
        Text(
            if (query.isBlank()) "Все приложения" else "Результаты поиска",
            color = MutedWhite,
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Загружаем приложения…", color = MutedWhite)
            }
        } else if (apps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Подходящих приложений нет", color = MutedWhite)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    AppTile(
                        app = app,
                        iconSize = 57.dp,
                        showLabel = showLabels,
                        onClick = { onLaunch(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    showLabels: Boolean,
    onShowLabelsChange: (Boolean) -> Unit,
    gridColumns: Int,
    onGridColumnsChange: (Int) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Text(
            "Настройки",
            color = Color.White,
            fontSize = 29.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Настрой внешний вид главного экрана",
            color = MutedWhite,
            fontSize = 13.sp
        )

        SettingsCard {
            SettingSwitchRow(
                title = "Подписи приложений",
                subtitle = "Показывать названия под иконками",
                checked = showLabels,
                onCheckedChange = onShowLabelsChange
            )
        }

        SettingsCard {
            Text(
                "Сетка приложений",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Количество значков в одном ряду",
                color = MutedWhite,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 15.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(3, 4, 5).forEach { value ->
                    val selected = gridColumns == value
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                if (selected) Color(0xFFB8D7FF).copy(alpha = 0.24f)
                                else Color.White.copy(alpha = 0.07f)
                            )
                            .border(
                                1.dp,
                                if (selected) Color(0xFFB8D7FF).copy(alpha = 0.65f) else GlassBorder,
                                RoundedCornerShape(15.dp)
                            )
                            .clickable { onGridColumnsChange(value) }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            value.toString(),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        SettingsCard {
            Text(
                "О лаунчере",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Apple Launcher",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                "Liquid Glass • Android 8.0+",
                color = MutedWhite,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                "Иконки загружаются непосредственно из установленных приложений.",
                color = MutedWhite,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(GlassWhite)
            .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
            .padding(18.dp),
        content = content
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                color = MutedWhite,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF16263D),
                checkedTrackColor = Color(0xFFB8D7FF),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color.White.copy(alpha = 0.22f)
            )
        )
    }
}

@Composable
private fun SearchBar(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onClick: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    readOnly: Boolean = false
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(55.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(Color.White.copy(alpha = 0.11f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(19.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, contentDescription = "Поиск", tint = Color.White.copy(alpha = 0.72f))
        Spacer(Modifier.width(11.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, color = Color.White.copy(alpha = 0.52f), fontSize = 14.sp)
            }
            if (readOnly) {
                Spacer(Modifier.fillMaxWidth())
            } else {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(Color.White)
                )
            }
        }
        if (value.isNotEmpty() && onClear != null) {
            IconButton(onClick = onClear, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Очистить", tint = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
private fun AppTile(
    app: LauncherApp,
    iconSize: Dp,
    showLabel: Boolean,
    onClick: () -> Unit
) {
    val iconBitmap = remember(app.packageName) {
        val bitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val drawable = app.icon.constantState?.newDrawable()?.mutate() ?: app.icon
        drawable.setBounds(0, 0, 144, 144)
        drawable.draw(canvas)
        bitmap.asImageBitmap()
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            bitmap = iconBitmap,
            contentDescription = app.label,
            modifier = Modifier
                .size(iconSize)
                .shadow(7.dp, RoundedCornerShape(16.dp), clip = false),
        )
        if (showLabel) {
            Text(
                app.label,
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 2.dp, end = 2.dp)
            )
        }
    }
}

@Composable
private fun LauncherNavigationBar(
    currentScreen: String,
    onSelect: (String) -> Unit
) {
    val entries = listOf(
        Triple("home", "Домой", Icons.Filled.Home),
        Triple("apps", "Приложения", Icons.Filled.Apps),
        Triple("search", "Поиск", Icons.Filled.Search),
        Triple("settings", "Настройки", Icons.Filled.Settings)
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 7.dp, bottom = 10.dp)
            .height(69.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(Color.White.copy(alpha = 0.13f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(25.dp))
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        entries.forEach { (key, label, icon) ->
            val selected = currentScreen == key
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(19.dp))
                    .background(if (selected) Color.White.copy(alpha = 0.15f) else Color.Transparent)
                    .clickable { onSelect(key) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) Color(0xFFB8D7FF) else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    label,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
                    fontSize = 9.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(top = 4.dp),
                    maxLines = 1
                )
            }
        }
    }
}
