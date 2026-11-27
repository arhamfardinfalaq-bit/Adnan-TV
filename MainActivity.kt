package com.adnantv.app

import android.os.Bundle
import android.content.Context
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

private val Bg = Color(0xFF080B16)
private val Panel = Color(0xFF151B2B)
private val Red = Color(0xFFFF1738)
private val Muted = Color(0xFF9BA5B8)

data class TvChannel(val name: String, val url: String, val logo: String = "", val group: String = "Other")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AdnanTvApp() }
    }
}

@Composable
fun AdnanTvApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("adnan_tv", Context.MODE_PRIVATE) }
    var playlistUrl by remember { mutableStateOf(prefs.getString("playlist", "") ?: "") }
    var channels by remember { mutableStateOf(emptyList<TvChannel>()) }
    var selected by remember { mutableStateOf<TvChannel?>(null) }
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var showSettings by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Add your M3U playlist link to start watching") }
    val scope = rememberCoroutineScope()
    val player = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(Unit) { onDispose { player.release() } }

    fun play(channel: TvChannel) {
        selected = channel
        player.setMediaItem(MediaItem.fromUri(channel.url))
        player.prepare()
        player.playWhenReady = true
    }

    fun loadPlaylist() {
        if (playlistUrl.isBlank()) { message = "Please enter an M3U URL"; return }
        loading = true
        scope.launch {
            try {
                val parsed = withContext(Dispatchers.IO) { parseM3u(playlistUrl.trim()) }
                channels = parsed
                prefs.edit().putString("playlist", playlistUrl.trim()).apply()
                message = if (parsed.isEmpty()) "No channels found. Check your playlist URL." else "${parsed.size} channels loaded"
                selected = null
            } catch (e: Exception) {
                message = "Could not load playlist: ${e.message ?: "network error"}"
            } finally { loading = false }
        }
    }

    val groups = listOf("All") + channels.map { it.group }.distinct().sorted()
    val visible = channels.filter {
        (category == "All" || it.group == category) && it.name.contains(search, true)
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Red, background = Bg, surface = Panel)) {
        Column(Modifier.fillMaxSize().background(Bg)) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF101525)).padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("ADNAN", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text(" TV", color = Red, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showSettings = !showSettings }) { Icon(Icons.Default.Settings, "Settings", tint = Color.White) }
            }
            if (showSettings || channels.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("M3U PLAYLIST", color = Red, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    OutlinedTextField(value = playlistUrl, onValueChange = { playlistUrl = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Paste M3U / M3U8 URL") }, placeholder = { Text("https://example.com/playlist.m3u") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Red, unfocusedBorderColor = Muted, focusedLabelColor = Red, unfocusedLabelColor = Muted))
                    Button(onClick = { loadPlaylist() }, enabled = !loading, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Red)) {
                        if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp) else Icon(Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(6.dp)); Text(if (loading) "Loading playlist..." else "LOAD CHANNELS")
                    }
                    Text(message, color = Muted, fontSize = 12.sp)
                }
            }
            selected?.let { channel ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    AndroidView(factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = true } }, update = { it.player = player }, modifier = Modifier.fillMaxWidth().height(215.dp).background(Color.Black, RoundedCornerShape(12.dp)))
                    Text(channel.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 8.dp))
                    Text(channel.group, color = Muted, fontSize = 12.sp)
                }
            }
            if (channels.isNotEmpty()) {
                OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), placeholder = { Text("Search channels") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Red, unfocusedBorderColor = Panel))
                androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(groups) { g -> FilterChip(selected = category == g, onClick = { category = g }, label = { Text(g) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Red, selectedLabelColor = Color.White)) }
                }
                Text("LIVE CHANNELS  •  ${visible.size}", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp))
                LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(visible) { ch ->
                        Row(Modifier.fillMaxWidth().background(if (selected == ch) Color(0xFF38202C) else Panel, RoundedCornerShape(10.dp)).clickable { play(ch) }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(38.dp).background(Color(0xFF263149), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.Tv, null, tint = Red) }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(ch.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1); Text(ch.group, color = Muted, fontSize = 11.sp) }
                            Icon(Icons.Default.PlayCircle, null, tint = Red)
                        }
                    }
                }
            } else if (!showSettings) {
                Spacer(Modifier.height(30.dp)); Text(message, color = Muted, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

private fun parseM3u(url: String): List<TvChannel> {
    val text = URL(url).openConnection().apply { connectTimeout = 15000; readTimeout = 20000; setRequestProperty("User-Agent", "AdnanTv/1.0") }.getInputStream().bufferedReader(Charsets.UTF_8).use { it.readText() }
    val lines = text.removePrefix("\uFEFF").lines()
    val result = mutableListOf<TvChannel>()
    var name = ""
    var logo = ""
    var group = "Other"
    for (line0 in lines) {
        val line = line0.trim()
        if (line.startsWith("#EXTINF", true)) {
            val attrs = Regex("([\\w-]+)=\"([^\"]*)\"").findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
            name = line.substringAfterLast(",", "Channel").trim().ifBlank { "Channel" }
            logo = attrs["tvg-logo"] ?: ""
            group = attrs["group-title"] ?: "Other"
        } else if (line.isNotBlank() && !line.startsWith("#") && name.isNotBlank()) {
            result.add(TvChannel(name, line, logo, group)); name = ""; logo = ""; group = "Other"
        }
    }
    return result
}
