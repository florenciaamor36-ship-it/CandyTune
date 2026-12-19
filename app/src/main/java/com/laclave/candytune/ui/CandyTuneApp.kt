package com.laclave.candytune.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

private val Ink = Color(0xFF211638)
private val Deep = Color(0xFF100B22)
private val Pink = Color(0xFFFF55B8)
private val Purple = Color(0xFF8C5CFF)
private val Aqua = Color(0xFF55E7F2)
private val Yellow = Color(0xFFFFD85B)
private val Mint = Color(0xFF6CE7B0)

private data class Track(val title: String, val artist: String, val emoji: String, val c1: Color, val c2: Color)
private val tracks = listOf(
    Track("Dulce revolución", "Luna Pop", "🍭", Pink, Purple),
    Track("Neón de verano", "Los Cometas", "🌈", Aqua, Purple),
    Track("Nubes de algodón", "Mila Sol", "☁️", Yellow, Pink),
    Track("Planeta brillante", "Ritmo Lunar", "🪐", Mint, Aqua)
)

@Composable
fun CandyTuneApp() {
    var selected by remember { mutableStateOf("Inicio") }
    var playing by remember { mutableStateOf(false) }
    val bg = Brush.verticalGradient(listOf(Color(0xFF21143C), Deep, Color(0xFF0C0917)))
    MaterialTheme(colorScheme = darkColorScheme(background = Deep, surface = Color(0xFF261B3D), primary = Pink)) {
        Box(Modifier.fillMaxSize().background(bg)) {
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(24.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.size(48.dp).shadow(12.dp, RoundedCornerShape(17.dp)).background(Brush.linearGradient(listOf(Pink, Purple, Aqua)), RoundedCornerShape(17.dp)), contentAlignment = Alignment.Center) {
                            Text("✦", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("CANDYTUNE", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
                            Text("TU UNIVERSO MUSICAL", color = Aqua, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        }
                        RoundIcon(Icons.Default.Notifications, "Avisos")
                        Spacer(Modifier.width(10.dp))
                        RoundIcon(Icons.Default.Settings, "Ajustes")
                    }
                    Spacer(Modifier.height(23.dp))
                    Text("¡Hola, estrella! ✨", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text("¿Qué aventura escuchamos hoy?", color = Color(0xFFC5B8D9), fontSize = 14.sp)
                    Spacer(Modifier.height(18.dp))
                    SearchPill()
                    Spacer(Modifier.height(20.dp))
                    FeaturedCard(playing) { playing = !playing }
                    Spacer(Modifier.height(24.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Tu mezcla mágica", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("VER TODO  ›", color = Aqua, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.height(13.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(tracks) { track -> MixCard(track) { playing = !playing } }
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Reproducido recientemente", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("⋯", color = Color.White, fontSize = 22.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    tracks.take(3).forEachIndexed { i, track -> TrackRow(track, i + 1) { playing = !playing } }
                    Spacer(Modifier.height(100.dp))
                }
                MiniPlayer(playing) { playing = !playing }
                NavigationBar(containerColor = Color(0xF2191128), tonalElevation = 0.dp) {
                    listOf(Triple("Inicio", Icons.Default.Home, "Inicio"), Triple("Buscar", Icons.Default.Search, "Buscar"), Triple("Biblioteca", Icons.Default.LibraryMusic, "Biblioteca"), Triple("Videos", Icons.Default.Videocam, "Videos")).forEach { (label, icon, title) ->
                        NavigationBarItem(selected = selected == label, onClick = { selected = label }, icon = { Icon(icon, contentDescription = title) }, label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Pink, selectedTextColor = Pink, unselectedIconColor = Color(0xFFA99BBE), unselectedTextColor = Color(0xFFA99BBE), indicatorColor = Color(0xFF4A285D)))
                    }
                }
            }
        }
    }
}

@Composable private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String) {
    Box(Modifier.size(39.dp).shadow(6.dp, CircleShape).background(Color(0xFF302344), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, desc, tint = Color.White, modifier = Modifier.size(19.dp)) }
}

@Composable private fun SearchPill() {
    Row(Modifier.fillMaxWidth().height(49.dp).shadow(6.dp, RoundedCornerShape(18.dp)).background(Color(0xFF302344), RoundedCornerShape(18.dp)).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Search, null, tint = Aqua, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text("Canción, artista o video...", color = Color(0xFFA99BBE), fontSize = 13.sp, modifier = Modifier.weight(1f)); Icon(Icons.Default.Mic, null, tint = Pink, modifier = Modifier.size(19.dp))
    }
}

@Composable private fun FeaturedCard(playing: Boolean, onPlay: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(184.dp).shadow(15.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFFFF69BC), Color(0xFF9C62FF), Color(0xFF39D9E9))))) {
        Box(Modifier.offset(x = 245.dp, y = (-25).dp).size(165.dp).background(Color.White.copy(alpha = .12f), CircleShape))
        Box(Modifier.offset(x = 285.dp, y = 83.dp).size(94.dp).background(Yellow.copy(alpha = .23f), CircleShape))
        Column(Modifier.align(Alignment.CenterStart).padding(start = 20.dp, top = 16.dp, bottom = 16.dp)) {
            Text("✦  MIX DEL DÍA", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.4.sp)
            Spacer(Modifier.height(9.dp))
            Text("Brillá a tu\nmanera", color = Color.White, fontSize = 25.sp, lineHeight = 27.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(7.dp))
            Text("Tu soundtrack feliz te espera", color = Color.White.copy(alpha = .92f), fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            CandyButton(if (playing) "PAUSAR" else "REPRODUCIR", onPlay, color = Color.White, textColor = Purple)
        }
        Text("🎧", modifier = Modifier.align(Alignment.CenterEnd).padding(end = 22.dp).rotate(-12f), fontSize = 66.sp)
        Text("✦", modifier = Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 82.dp), color = Yellow, fontSize = 24.sp)
    }
}

@Composable private fun CandyButton(label: String, onClick: () -> Unit, color: Color = Pink, textColor: Color = Color.White) {
    Column(Modifier.shadow(8.dp, RoundedCornerShape(16.dp)).background(color.copy(alpha = .55f), RoundedCornerShape(16.dp)).padding(bottom = 3.dp)) {
        Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(color, color.copy(red = (color.red * .80f).coerceIn(0f, 1f), green = (color.green * .78f).coerceIn(0f, 1f), blue = (color.blue * .8f).coerceIn(0f, 1f))))).clickable(onClick = onClick).padding(horizontal = 17.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("▶", color = textColor, fontSize = 10.sp); Spacer(Modifier.width(7.dp)); Text(label, color = textColor, fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = .5.sp)
        }
    }
}

@Composable private fun MixCard(track: Track, onClick: () -> Unit) {
    Column(Modifier.width(132.dp).clickable(onClick = onClick)) {
        Box(Modifier.size(132.dp).shadow(8.dp, RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(track.c1, track.c2)), RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
            Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(31.dp).background(Color.White.copy(alpha = .2f), CircleShape))
            Text(track.emoji, fontSize = 51.sp)
            Box(Modifier.align(Alignment.BottomEnd).padding(9.dp).size(32.dp).shadow(5.dp, CircleShape).background(Color.White, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.PlayArrow, null, tint = Purple, modifier = Modifier.size(22.dp)) }
        }
        Spacer(Modifier.height(8.dp)); Text(track.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(track.artist, color = Color(0xFFBFB2D1), fontSize = 10.sp)
    }
}

@Composable private fun TrackRow(track: Track, index: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(track.c1, track.c2)), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Text(track.emoji, fontSize = 25.sp) }
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(track.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold); Text(track.artist, color = Color(0xFFBFB2D1), fontSize = 11.sp) }; Text("3:${18 + index * 7}", color = Color(0xFFA99BBE), fontSize = 11.sp); Spacer(Modifier.width(12.dp)); Icon(Icons.Default.MoreHoriz, null, tint = Color(0xFFA99BBE))
    }
}

@Composable private fun MiniPlayer(playing: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).shadow(10.dp, RoundedCornerShape(20.dp)).background(Color(0xFF352548), RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).background(Brush.linearGradient(listOf(Pink, Purple)), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text("🍭", fontSize = 21.sp) }; Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text("Dulce revolución", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp); Text("Luna Pop · ahora suena", color = Aqua, fontSize = 9.sp) }; Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp)); Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Pink, modifier = Modifier.size(27.dp)); Spacer(Modifier.width(5.dp)); Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}
