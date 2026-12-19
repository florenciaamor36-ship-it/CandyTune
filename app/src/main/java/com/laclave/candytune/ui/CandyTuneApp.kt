package com.laclave.candytune.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.laclave.candytune.AudioTrack
import java.util.Locale

private val Deep = Color(0xFF100B22)
private val Pink = Color(0xFFFF55B8)
private val Purple = Color(0xFF8C5CFF)
private val Aqua = Color(0xFF55E7F2)
private val Yellow = Color(0xFFFFD85B)
private val Mint = Color(0xFF6CE7B0)
private val TextureInk = Color(0xFF5C3678)
private data class Mix(val title: String, val artist: String, val emoji: String, val a: Color, val b: Color)
private val demoMixes = listOf(Mix("Mix de muestra", "Luna Pop", "🍭", Pink, Purple), Mix("Neón de verano", "Los Cometas", "🌈", Aqua, Purple), Mix("Nubes de algodón", "Mila Sol", "☁️", Yellow, Pink))

@Composable
fun CandyTuneApp(
    audioTracks: List<AudioTrack> = emptyList(),
    hasAudioPermission: Boolean = false,
    onRequestAudioPermission: () -> Unit = {},
    playback: com.laclave.candytune.PlaybackSnapshot = com.laclave.candytune.PlaybackSnapshot(),
    onPlayTrack: (AudioTrack) -> Unit = {},
    onTogglePlayback: () -> Unit = {},
    onNextTrack: () -> Unit = {},
    onPreviousTrack: () -> Unit = {},
    onSeek: (Long) -> Unit = {},
    onRefreshPlayback: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf("Inicio") }
    LaunchedEffect(playback.track?.id, playback.playing) {
        while (playback.playing) { kotlinx.coroutines.delay(500); onRefreshPlayback() }
    }
    val background = Brush.verticalGradient(listOf(Color(0xFF281744), Color(0xFF171027), Deep))
    MaterialTheme(colorScheme = darkColorScheme(background = Deep, surface = Color(0xFF261B3D), primary = Pink)) {
        Box(Modifier.fillMaxSize().background(background)) {
            CandyBackdrop(Modifier.matchParentSize())
            Column(Modifier.fillMaxSize()) {
                when (selectedTab) {
                    "Biblioteca" -> LibraryScreen(audioTracks, hasAudioPermission, onRequestAudioPermission, onPlay = onPlayTrack)
                    "Videos" -> PlaceholderScreen("Videos", "Tus videos aparecerán acá cuando conectemos las fuentes compatibles.", Icons.Default.Videocam)
                    "Buscar" -> PlaceholderScreen("Buscar música", "La búsqueda por motores se incorpora después de validar sus APIs y condiciones.", Icons.Default.Search)
                    else -> HomeScreen(audioTracks, hasAudioPermission, onRequestAudioPermission, onPlay = onPlayTrack)
                }
                playback.track?.let { track -> MiniPlayer(track, playback, onTogglePlayback, onNextTrack, onPreviousTrack, onSeek) }
                NavigationBar(containerColor = Color(0xF2191128), tonalElevation = 0.dp) {
                    listOf(Triple("Inicio", Icons.Default.Home, "Inicio"), Triple("Buscar", Icons.Default.Search, "Buscar"), Triple("Biblioteca", Icons.Default.LibraryMusic, "Biblioteca"), Triple("Videos", Icons.Default.Videocam, "Videos")).forEach { (label, icon, title) ->
                        NavigationBarItem(selected = selectedTab == label, onClick = { selectedTab = label }, icon = { Icon(icon, title) }, label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Pink, selectedTextColor = Pink, unselectedIconColor = Color(0xFFA99BBE), unselectedTextColor = Color(0xFFA99BBE), indicatorColor = Color(0xFF4A285D)))
                    }
                }
            }
        }
    }
}

@Composable private fun HomeScreen(audioTracks: List<AudioTrack>, hasPermission: Boolean, requestPermission: () -> Unit, onPlay: (AudioTrack) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp)); BrandHeader(); Spacer(Modifier.height(23.dp))
        Text("¡Hola, estrella! ✨", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Text("¿Qué aventura escuchamos hoy?", color = Color(0xFFC5B8D9), fontSize = 14.sp)
        Spacer(Modifier.height(18.dp)); SearchPill(); Spacer(Modifier.height(20.dp))
        FeaturedCard(onPlay = { if (audioTracks.isNotEmpty()) onPlay(audioTracks.first()) else if (!hasPermission) requestPermission() })
        Spacer(Modifier.height(24.dp)); Text("Tu mezcla mágica", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(13.dp)); LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(demoMixes) { mix -> MixCard(mix) { if (audioTracks.isNotEmpty()) onPlay(audioTracks.first()) else if (!hasPermission) requestPermission() } } }
        Spacer(Modifier.height(22.dp)); Row(verticalAlignment = Alignment.CenterVertically) { Text("Música de tu teléfono", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Text("${audioTracks.size} pistas", color = Aqua, fontSize = 11.sp) }
        Spacer(Modifier.height(8.dp))
        when { !hasPermission -> PermissionCard(requestPermission); audioTracks.isEmpty() -> Text("Todavía no encontramos canciones en el dispositivo.", color = Color(0xFFBFB2D1), fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp)); else -> audioTracks.take(4).forEachIndexed { i, track -> TrackRow(track, i) { onPlay(track) } } }
        Spacer(Modifier.height(30.dp))
    }
}

@Composable private fun LibraryScreen(tracks: List<AudioTrack>, hasPermission: Boolean, requestPermission: () -> Unit, onPlay: (AudioTrack) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(26.dp)); BrandHeader(); Spacer(Modifier.height(24.dp))
        Text("Mi biblioteca", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
        Text("Música guardada en este dispositivo", color = Color(0xFFC5B8D9), fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        when { !hasPermission -> PermissionCard(requestPermission); tracks.isEmpty() -> Text("No encontramos pistas de audio todavía.", color = Color(0xFFBFB2D1), fontSize = 14.sp); else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) { items(tracks, key = { it.id }) { track -> TrackRow(track, 0) { onPlay(track) } } } }
    }
}

@Composable private fun PlaceholderScreen(title: String, text: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(26.dp)); BrandHeader(); Spacer(Modifier.height(36.dp))
        Text(title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black); Spacer(Modifier.height(18.dp))
        Box(Modifier.fillMaxWidth().height(230.dp).shadow(12.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Pink.copy(alpha = .72f), Purple.copy(alpha = .78f), Aqua.copy(alpha = .64f))))) {
            SugarTexture(Modifier.matchParentSize(), 8); Icon(icon, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(78.dp))
        }
        Spacer(Modifier.height(18.dp)); Text(text, color = Color(0xFFC5B8D9), fontSize = 14.sp, lineHeight = 20.sp)
    }
}

@Composable private fun PermissionCard(onRequest: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp).shadow(6.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color(0xFF302344)).clickable(onClick = onRequest).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.FolderOpen, null, tint = Aqua); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text("Abrir mi música", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp); Text("Dar permiso para leer audio local", color = Color(0xFFBFB2D1), fontSize = 10.sp) }; Icon(Icons.Default.ChevronRight, null, tint = Pink)
    }
}

@Composable private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        GlossBadge("✦", listOf(Pink, Purple, Aqua), Modifier.size(48.dp), 17); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text("CANDYTUNE", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp); Text("LA CLAVE ARGENTINA · MÚSICA", color = Aqua, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
        RoundIcon(Icons.Default.Notifications, "Avisos"); Spacer(Modifier.width(10.dp)); RoundIcon(Icons.Default.Settings, "Ajustes")
    }
}

@Composable private fun CandyBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawCircle(Pink.copy(alpha = .055f), radius = size.width * .48f, center = Offset(size.width * .93f, size.height * .14f))
        drawCircle(Aqua.copy(alpha = .035f), radius = size.width * .42f, center = Offset(size.width * .02f, size.height * .64f))
        val step = 19.dp.toPx(); var row = 0; var y = 8.dp.toPx()
        while (y < size.height) { var x = (if (row % 2 == 0) 6.dp else 15.dp).toPx(); while (x < size.width) { val seed = (row * 31 + (x / step).toInt() * 17) % 9; val r = (0.45f + seed % 3 * .22f).dp.toPx(); drawCircle(Color.White.copy(alpha = .055f + (seed % 3) * .012f), r, Offset(x, y)); if (seed % 4 == 0) drawLine(TextureInk.copy(alpha = .18f), Offset(x + 4.dp.toPx(), y + 5.dp.toPx()), Offset(x + 6.dp.toPx(), y + 6.dp.toPx()), strokeWidth = 1.dp.toPx()); x += step }; y += step; row++ }
    }
}

@Composable private fun SugarTexture(modifier: Modifier = Modifier, seed: Int = 0) {
    Canvas(modifier) {
        val step = 13.dp.toPx(); var row = 0; var y = 4.dp.toPx()
        while (y < size.height) { var x = (if (row % 2 == 0) 4.dp else 10.dp).toPx(); while (x < size.width) { val n = (row * 13 + (x / step).toInt() * 7 + seed * 11) % 7; val rad = (0.45f + (n % 3) * .28f).dp.toPx(); drawCircle(Color.White.copy(alpha = .12f + (n % 3) * .025f), rad, Offset(x, y)); if (n == 2 || n == 5) drawLine(Color.White.copy(alpha = .12f), Offset(x + 2.dp.toPx(), y + 2.dp.toPx()), Offset(x + 4.dp.toPx(), y + 3.dp.toPx()), strokeWidth = .8.dp.toPx()); x += step }; y += step; row++ }
        drawLine(Color.White.copy(alpha = .28f), Offset(10.dp.toPx(), 5.dp.toPx()), Offset(size.width * .58f, 5.dp.toPx()), strokeWidth = 2.dp.toPx())
    }
}

@Composable private fun GlossBadge(text: String, colors: List<Color>, modifier: Modifier = Modifier, radius: Int = 16) {
    Box(modifier.shadow(12.dp, RoundedCornerShape(radius.dp)).clip(RoundedCornerShape(radius.dp)).background(Brush.linearGradient(colors)), contentAlignment = Alignment.Center) { SugarTexture(Modifier.matchParentSize(), 3); Text(text, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black); Box(Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 5.dp).fillMaxWidth(.58f).height(5.dp).background(Color.White.copy(alpha = .34f), CircleShape)) }
}

@Composable private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String) {
    Box(Modifier.size(39.dp).shadow(6.dp, CircleShape).background(Color(0xFF302344), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, desc, tint = Color.White, modifier = Modifier.size(19.dp)) }
}

@Composable private fun SearchPill() {
    Box(Modifier.fillMaxWidth().height(49.dp).shadow(6.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color(0xFF302344))) { SugarTexture(Modifier.matchParentSize(), 2); Row(Modifier.fillMaxSize().padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Search, null, tint = Aqua, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text("Canción, artista o video...", color = Color(0xFFA99BBE), fontSize = 13.sp, modifier = Modifier.weight(1f)); Icon(Icons.Default.Mic, null, tint = Pink, modifier = Modifier.size(19.dp)) } }
}

@Composable private fun FeaturedCard(onPlay: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(184.dp).shadow(15.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFFFF69BC), Color(0xFF9C62FF), Color(0xFF39D9E9))))) {
        SugarTexture(Modifier.matchParentSize(), 4); Box(Modifier.offset(x = 245.dp, y = (-25).dp).size(165.dp).background(Color.White.copy(alpha = .12f), CircleShape)); Box(Modifier.offset(x = 285.dp, y = 83.dp).size(94.dp).background(Yellow.copy(alpha = .23f), CircleShape))
        Column(Modifier.align(Alignment.CenterStart).padding(start = 20.dp, top = 16.dp, bottom = 16.dp)) { Text("✦  MIX DEL DÍA", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.4.sp); Spacer(Modifier.height(9.dp)); Text("Brillá a tu\nmanera", color = Color.White, fontSize = 25.sp, lineHeight = 27.sp, fontWeight = FontWeight.Black); Spacer(Modifier.height(7.dp)); Text("Tu soundtrack feliz te espera", color = Color.White.copy(alpha = .92f), fontSize = 11.sp); Spacer(Modifier.height(12.dp)); CandyButton("ESCUCHAR", onPlay, Color.White, Purple) }
        Text("🎧", modifier = Modifier.align(Alignment.CenterEnd).padding(end = 22.dp).rotate(-12f), fontSize = 66.sp); Text("✦", modifier = Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 82.dp), color = Yellow, fontSize = 24.sp)
    }
}

@Composable private fun CandyButton(label: String, onClick: () -> Unit, color: Color, textColor: Color) {
    Column(Modifier.shadow(8.dp, RoundedCornerShape(16.dp)).background(color.copy(alpha = .55f), RoundedCornerShape(16.dp)).padding(bottom = 3.dp)) { Box { Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(color, color.copy(red = (color.red * .80f).coerceIn(0f, 1f), green = (color.green * .78f).coerceIn(0f, 1f), blue = (color.blue * .8f).coerceIn(0f, 1f))))).clickable(onClick = onClick).padding(horizontal = 17.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { Text("▶", color = textColor, fontSize = 10.sp); Spacer(Modifier.width(7.dp)); Text(label, color = textColor, fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = .5.sp) }; Box(Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 3.dp).width(43.dp).height(3.dp).background(Color.White.copy(alpha = .42f), CircleShape)) } }
}

@Composable private fun MixCard(mix: Mix, onClick: () -> Unit) {
    Column(Modifier.width(132.dp).clickable(onClick = onClick)) { Box(Modifier.size(132.dp).shadow(8.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(mix.a, mix.b))), contentAlignment = Alignment.Center) { SugarTexture(Modifier.matchParentSize(), 6); Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(31.dp).background(Color.White.copy(alpha = .2f), CircleShape)); Text(mix.emoji, fontSize = 51.sp); Box(Modifier.align(Alignment.BottomEnd).padding(9.dp).size(32.dp).shadow(5.dp, CircleShape).background(Color.White, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.PlayArrow, null, tint = Purple, modifier = Modifier.size(22.dp)) } }; Spacer(Modifier.height(8.dp)); Text(mix.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(mix.artist, color = Color(0xFFBFB2D1), fontSize = 10.sp) }
}

@Composable private fun TrackRow(track: AudioTrack, index: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).shadow(4.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(listOf(Pink, Aqua, Yellow, Mint)[index % 4], Purple))), contentAlignment = Alignment.Center) { SugarTexture(Modifier.matchParentSize(), index); Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(25.dp)) }
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(track.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(track.artist, color = Color(0xFFBFB2D1), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }; Text(formatDuration(track.durationMs), color = Color(0xFFA99BBE), fontSize = 11.sp); Spacer(Modifier.width(12.dp)); Icon(Icons.Default.PlayArrow, null, tint = Pink)
    }
}

private fun formatDuration(duration: Long): String { val total = duration / 1000; return String.format(Locale.getDefault(), "%d:%02d", total / 60, total % 60) }

@Composable private fun MiniPlayer(track: AudioTrack, playback: com.laclave.candytune.PlaybackSnapshot, onToggle: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit, onSeek: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).shadow(10.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Color(0xFF352548)).padding(horizontal = 11.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlossBadge("♪", listOf(Pink, Purple), Modifier.size(39.dp), 12); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text(track.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(track.artist, color = Aqua, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White) }
            IconButton(onClick = onToggle) { Icon(if (playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Pink) }
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White) }
        }
        Slider(value = playback.positionMs.toFloat().coerceIn(0f, playback.durationMs.coerceAtLeast(1L).toFloat()), onValueChange = { onSeek(it.toLong()) }, valueRange = 0f..playback.durationMs.coerceAtLeast(1L).toFloat(), modifier = Modifier.fillMaxWidth().height(22.dp), colors = SliderDefaults.colors(thumbColor = Pink, activeTrackColor = Aqua, inactiveTrackColor = Color(0xFF604C72)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(formatDuration(playback.positionMs), color = Color(0xFFBFB2D1), fontSize = 9.sp); Text(formatDuration(playback.durationMs), color = Color(0xFFBFB2D1), fontSize = 9.sp) }
    }
}
