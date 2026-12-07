package com.bdim.applelauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.pm.PackageManager
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class LaunchApp(val label: String, val packageName: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppleHome() }
    }
}

@Composable
fun AppleHome() {
    val context = LocalContext.current
    val pm = context.packageManager
    var apps by remember { mutableStateOf(emptyList<LaunchApp>()) }
    var query by remember { mutableStateOf("") }
    var drawer by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { LaunchApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    val shown = apps.filter { it.label.contains(query, true) }
    val today = LocalDate.now()
    Box(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color(0xFF142238), Color(0xFF526D91), Color(0xFFCAD6E5)))
        )
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Text(today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("ru")).uppercase(),
                color = Color.White.copy(alpha = .75f), fontSize = 12.sp, letterSpacing = 3.sp)
            Text(today.dayOfMonth.toString(), color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Light)
            Text(today.month.getDisplayName(TextStyle.FULL, Locale("ru")),
                color = Color.White, fontSize = 22.sp)
            Spacer(Modifier.weight(1f))
            Surface(
                color = Color.White.copy(alpha = .18f), shape = RoundedCornerShape(30.dp),
                modifier = Modifier.fillMaxWidth().clickable { drawer = true }
            ) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Text("Поиск приложений", color = Color.White.copy(alpha = .9f))
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(color = Color.White.copy(alpha = .22f), shape = RoundedCornerShape(30.dp),
                modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("Телефон", "Сообщения", "Браузер", "Камера").forEach { label ->
                        Box(Modifier.size(58.dp).background(Color.White.copy(alpha = .24f), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Text(label.take(1), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        if (drawer) {
            Surface(Modifier.fillMaxSize(), color = Color(0xEE182437)) {
                Column(Modifier.fillMaxSize().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Приложения", color = Color.White, fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { drawer = false }) { Text("Закрыть", color = Color.White) }
                    }
                    OutlinedTextField(value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(), placeholder = { Text("Поиск") }, singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    LazyVerticalGrid(columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(shown) { app ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    pm.getLaunchIntentForPackage(app.packageName)?.let(context::startActivity)
                                }.padding(4.dp)) {
                                Box(Modifier.size(54.dp).background(Color.White.copy(alpha = .16f),
                                    RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                                    Text(app.label.take(1).uppercase(), color = Color.White, fontSize = 23.sp)
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
