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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.sin

private val Deep = Color(0xFF100B22)
private val Pink = Color(0xFFFF55B8)
private val Purple = Color(0xFF8C5CFF)
private val Aqua = Color(0xFF55E7F2)
private val Yellow = Color(0xFFFFD85B)
private val Mint = Color(0xFF6CE7B0)
private val TextureInk = Color(0xFF5C3678)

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
    val bg = Brush.verticalGradient(listOf(Color(0xFF281744), Color(0xFF171027), Deep))
    MaterialTheme(colorScheme = darkColorScheme(background = Deep, surface = Color(0xFF261B3D), primary = Pink)) {
        Box(Modifier.fillMaxSize().background(bg)) {
            CandyBackdrop(Modifier.matchParentSize())
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(24.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        GlossBadge("✦", listOf(Pink, Purple, Aqua), Modifier.size(48.dp), 17)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("CANDYTUNE", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
                            Text("LA CLAVE ARGENTINA · MÚSICA", color = Aqua, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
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
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(tracks) { track -> MixCard(track) { playing = !playing } } }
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

@Composable private fun CandyBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        // soft candy-colored glow pools
        drawCircle(Pink.copy(alpha = .055f), radius = size.width * .48f, center = Offset(size.width * .93f, size.height * .14f))
        drawCircle(Aqua.copy(alpha = .035f), radius = size.width * .42f, center = Offset(size.width * .02f, size.height * .64f))
        // faint, irregular sugar flecks across the complete background
        val step = 19.dp.toPx()
        var row = 0
        var y = 8.dp.toPx()
        while (y < size.height) {
            var x = (if (row % 2 == 0) 6.dp else 15.dp).toPx()
            while (x < size.width) {
                val seed = (row * 31 + (x / step).toInt() * 17) % 9
                val r = (0.45f + seed % 3 * .22f).dp.toPx()
                drawCircle(Color.White.copy(alpha = .055f + (seed % 3) * .012f), r, Offset(x, y))
                if (seed % 4 == 0) drawLine(TextureInk.copy(alpha = .18f), Offset(x + 4.dp.toPx(), y + 5.dp.toPx()), Offset(x + 6.dp.toPx(), y + 6.dp.toPx()), strokeWidth = 1.dp.toPx())
                x += step
            }
            y += step
            row++
        }
    }
}

@Composable private fun GlossBadge(text: String, colors: List<Color>, modifier: Modifier = Modifier, radius: Int = 16) {
    Box(modifier.shadow(12.dp, RoundedCornerShape(radius.dp)).clip(RoundedCornerShape(radius.dp)).background(Brush.linearGradient(colors)), contentAlignment = Alignment.Center) {
        SugarTexture(Modifier.matchParentSize(), seed = 3)
        Text(text, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
        Box(Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 5.dp).fillMaxWidth(.58f).height(5.dp).background(Color.White.copy(alpha = .34f), CircleShape))
    }
}

@Composable private fun SugarTexture(modifier: Modifier = Modifier, seed: Int = 0) {
    Canvas(modifier) {
        val step = 13.dp.toPx()
        var row = 0
        var y = 4.dp.toPx()
        while (y < size.height) {
            var x = (if (row % 2 == 0) 4.dp else 10.dp).toPx()
            while (x < size.width) {
                val n = (row * 13 + (x / step).toInt() * 7 + seed * 11) % 7
                val rad = (0.45f + (n % 3) * .28f).dp.toPx()
                drawCircle(Color.White.copy(alpha = .12f + (n % 3) * .025f), rad, Offset(x, y))
                if (n == 2 || n == 5) drawLine(Color.White.copy(alpha = .12f), Offset(x + 2.dp.toPx(), y + 2.dp.toPx()), Offset(x + 4.dp.toPx(), y + 3.dp.toPx()), strokeWidth = .8.dp.toPx())
                x += step
            }
            y += step
            row++
        }
        drawLine(Color.White.copy(alpha = .28f), Offset(10.dp.toPx(), 5.dp.toPx()), Offset(size.width * .58f, 5.dp.toPx()), strokeWidth = 2.dp.toPx())
    }
}

@Composable private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String) {
    Box(Modifier.size(39.dp).shadow(6.dp, CircleShape).background(Color(0xFF302344), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, desc, tint = Color.White, modifier = Modifier.size(19.dp)) }
}

@Composable private fun SearchPill() {
    Box(Modifier.fillMaxWidth().height(49.dp).shadow(6.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color(0xFF302344), RoundedCornerShape(18.dp))) {
        SugarTexture(Modifier.matchParentSize(), 2)
        Row(Modifier.fillMaxSize().padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, tint = Aqua, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text("Canción, artista o video...", color = Color(0xFFA99BBE), fontSize = 13.sp, modifier = Modifier.weight(1f)); Icon(Icons.Default.Mic, null, tint = Pink, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable private fun FeaturedCard(playing: Boolean, onPlay: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(184.dp).shadow(15.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFFFF69BC), Color(0xFF9C62FF), Color(0xFF39D9E9))))) {
        SugarTexture(Modifier.matchParentSize(), 4)
        Box(Modifier.offset(x = 245.dp, y = (-25).dp).size(165.dp).background(Color.White.copy(alpha = .12f), CircleShape))
        Box(Modifier.offset(x = 285.dp, y = 83.dp).size(94.dp).background(Yellow.copy(alpha = .23f), CircleShape))
        Column(Modifier.align(Alignment.CenterStart).padding(start = 20.dp, top = 16.dp, bottom = 16.dp)) {
            Text("✦  MIX DEL DÍA", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.4.sp)
            Spacer(Modifier.height(9.dp)); Text("Brillá a tu\nmanera", color = Color.White, fontSize = 25.sp, lineHeight = 27.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(7.dp)); Text("Tu soundtrack feliz te espera", color = Color.White.copy(alpha = .92f), fontSize = 11.sp)
            Spacer(Modifier.height(12.dp)); CandyButton(if (playing) "PAUSAR" else "REPRODUCIR", onPlay, color = Color.White, textColor = Purple)
        }
        Text("🎧", modifier = Modifier.align(Alignment.CenterEnd).padding(end = 22.dp).rotate(-12f), fontSize = 66.sp)
        Text("✦", modifier = Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 82.dp), color = Yellow, fontSize = 24.sp)
    }
}

@Composable private fun CandyButton(label: String, onClick: () -> Unit, color: Color = Pink, textColor: Color = Color.White) {
    Column(Modifier.shadow(8.dp, RoundedCornerShape(16.dp)).background(color.copy(alpha = .55f), RoundedCornerShape(16.dp)).padding(bottom = 3.dp)) {
        Box {
            Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(color, color.copy(red = (color.red * .80f).coerceIn(0f, 1f), green = (color.green * .78f).coerceIn(0f, 1f), blue = (color.blue * .8f).coerceIn(0f, 1f))))).clickable(onClick = onClick).padding(horizontal = 17.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("▶", color = textColor, fontSize = 10.sp); Spacer(Modifier.width(7.dp)); Text(label, color = textColor, fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = .5.sp)
            }
            Box(Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 3.dp).width(43.dp).height(3.dp).background(Color.White.copy(alpha = .42f), CircleShape))
        }
    }
}

@Composable private fun MixCard(track: Track, onClick: () -> Unit) {
    Column(Modifier.width(132.dp).clickable(onClick = onClick)) {
        Box(Modifier.size(132.dp).shadow(8.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(track.c1, track.c2))), contentAlignment = Alignment.Center) {
            SugarTexture(Modifier.matchParentSize(), 6)
            Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(31.dp).background(Color.White.copy(alpha = .2f), CircleShape))
            Text(track.emoji, fontSize = 51.sp)
            Box(Modifier.align(Alignment.BottomEnd).padding(9.dp).size(32.dp).shadow(5.dp, CircleShape).background(Color.White, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.PlayArrow, null, tint = Purple, modifier = Modifier.size(22.dp)) }
        }
        Spacer(Modifier.height(8.dp)); Text(track.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(track.artist, color = Color(0xFFBFB2D1), fontSize = 10.sp)
    }
}

@Composable private fun TrackRow(track: Track, index: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).shadow(4.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(track.c1, track.c2))), contentAlignment = Alignment.Center) { SugarTexture(Modifier.matchParentSize(), index); Text(track.emoji, fontSize = 25.sp) }
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(track.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold); Text(track.artist, color = Color(0xFFBFB2D1), fontSize = 11.sp) }; Text("3:${18 + index * 7}", color = Color(0xFFA99BBE), fontSize = 11.sp); Spacer(Modifier.width(12.dp)); Icon(Icons.Default.MoreHoriz, null, tint = Color(0xFFA99BBE))
    }
}

@Composable private fun MiniPlayer(playing: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).shadow(10.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Color(0xFF352548)).clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        GlossBadge("🍭", listOf(Pink, Purple), Modifier.size(39.dp), 12); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text("Dulce revolución", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp); Text("Luna Pop · ahora suena", color = Aqua, fontSize = 9.sp) }; Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp)); Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Pink, modifier = Modifier.size(27.dp)); Spacer(Modifier.width(5.dp)); Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}
