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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.laclave.candytune.AudioTrack
import com.laclave.candytune.SearchKind
import com.laclave.candytune.SearchEngines
import com.laclave.candytune.OnlineCatalogRules
import java.util.Locale
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

private val Deep = Color(0xFF100B22)
private val Pink = Color(0xFFFF55B8)
private val Purple = Color(0xFF8C5CFF)
private val Aqua = Color(0xFF55E7F2)
private val Yellow = Color(0xFFFFD85B)
private val Mint = Color(0xFF6CE7B0)
private val TextureInk = Color(0xFF5C3678)

@Composable
fun CandyTuneApp(
    audioTracks: List<AudioTrack> = emptyList(),
    onlineTracks: List<AudioTrack> = emptyList(),
    onlineLoading: Boolean = false,
    onlineError: String? = null,
    selectedEngine: String = "Todos",
    selectedSearchKind: SearchKind = SearchKind.TRACK,
    onSelectSearchKind: (SearchKind) -> Unit = {},
    onSelectEngine: (String) -> Unit = {},
    playbackError: String? = null,
    onSearchOnline: (String) -> Unit = {},
    onLoadMoreOnline: () -> Unit = {},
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
    val appContext = androidx.compose.ui.platform.LocalContext.current
    val favoritePrefs = remember(appContext) { appContext.getSharedPreferences("candytune_favorites", android.content.Context.MODE_PRIVATE) }
    var favoriteTracks by remember {
        mutableStateOf(readFavoriteTracks(favoritePrefs.getString("tracks", "[]").orEmpty()))
    }
    val favoriteKeys = remember(favoriteTracks) { favoriteTracks.map { "${it.source}:${it.id}" }.toSet() }
    fun toggleFavorite(track: AudioTrack) {
        val key = "${track.source}:${track.id}"
        val isFavoriteNow = favoriteTracks.any { "${it.source}:${it.id}" == key }
        val next = favoriteTracks.filterNot { "${it.source}:${it.id}" == key } + if (isFavoriteNow) emptyList() else listOf(track)
        favoriteTracks = next
        favoritePrefs.edit().putString("tracks", writeFavoriteTracks(next)).apply()
    }
    var selectedTab by rememberSaveable { mutableStateOf("Inicio") }
    var playerExpanded by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    LaunchedEffect(playback.track?.id) { if (playback.track != null) playerExpanded = true }
    LaunchedEffect(playback.track?.id, playback.playing) {
        while (playback.playing) { kotlinx.coroutines.delay(500); onRefreshPlayback() }
    }
    val background = Brush.verticalGradient(listOf(Color(0xFF281744), Color(0xFF171027), Deep))
    MaterialTheme(colorScheme = darkColorScheme(background = Deep, surface = Color(0xFF261B3D), primary = Pink)) {
        Box(Modifier.fillMaxSize().background(background)) {
            CandyBackdrop(Modifier.matchParentSize())
            Column(Modifier.fillMaxSize()) {
                val currentTrack = playback.track
                if (playerExpanded && currentTrack != null) {
                    FullPlayer(
                        track = currentTrack,
                        playback = playback,
                        error = playbackError,
                        favorite = "${currentTrack.source}:${currentTrack.id}" in favoriteKeys,
                        onToggleFavorite = { toggleFavorite(currentTrack) },
                        onToggle = onTogglePlayback,
                        onNext = onNextTrack,
                        onPrevious = onPreviousTrack,
                        onSeek = onSeek,
                        onClose = { playerExpanded = false },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    when (selectedTab) {
                        "Tu música" -> LibraryScreen(audioTracks, favoriteTracks, favoriteKeys, ::toggleFavorite, hasAudioPermission, onRequestAudioPermission, onPlay = onPlayTrack, onSettings = { showSettings = true })
                        "Videos" -> OnlineScreen(onlineTracks, onlineLoading, onlineError, selectedEngine, SearchKind.VIDEO, onSelectSearchKind, onSelectEngine, onSearchOnline, onLoadMoreOnline, onPlayTrack, favoriteKeys, ::toggleFavorite, onSettings = { showSettings = true })
                        "Buscar" -> OnlineScreen(onlineTracks, onlineLoading, onlineError, selectedEngine, selectedSearchKind, onSelectSearchKind, onSelectEngine, onSearchOnline, onLoadMoreOnline, onPlayTrack, favoriteKeys, ::toggleFavorite, onSettings = { showSettings = true })
                        else -> HomeScreen(onlineTracks, onlineLoading, onlineError, selectedEngine, selectedSearchKind, onSelectSearchKind, onSelectEngine, onSearchOnline, onLoadMoreOnline, audioTracks, hasAudioPermission, onRequestAudioPermission, onPlay = onPlayTrack, favoriteKeys = favoriteKeys, onToggleFavorite = ::toggleFavorite, onSettings = { showSettings = true })
                    }
                    playbackError?.let { message -> Text("No se pudo reproducir: $message", color = Yellow, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) }
                    playback.track?.let { track -> MiniPlayer(track, playback, onTogglePlayback, onNextTrack, onPreviousTrack, onSeek, onExpand = { playerExpanded = true }) }
                    NavigationBar(containerColor = Color(0xF2191128), tonalElevation = 0.dp) {
                        listOf(Triple("Inicio", Icons.Default.Home, "Inicio"), Triple("Buscar", Icons.Default.Search, "Buscar"), Triple("Tu música", Icons.Default.LibraryMusic, "Biblioteca"), Triple("Videos", Icons.Default.Videocam, "Videos")).forEach { (label, icon, title) ->
                            NavigationBarItem(selected = selectedTab == label, onClick = { selectedTab = label; if (label == "Videos") onSelectSearchKind(SearchKind.VIDEO) }, icon = { Icon(icon, title) }, label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Pink, selectedTextColor = Pink, unselectedIconColor = Color(0xFFA99BBE), unselectedTextColor = Color(0xFFA99BBE), indicatorColor = Color(0xFF4A285D)))
                        }
                    }
                }
            }
        }
        if (showSettings) SettingsSheet(onDismiss = { showSettings = false })
    }
}

@Composable private fun HomeScreen(onlineTracks: List<AudioTrack>, onlineLoading: Boolean, onlineError: String?, selectedEngine: String, selectedKind: SearchKind, onSelectKind: (SearchKind) -> Unit, onSelectEngine: (String) -> Unit, onSearchOnline: (String) -> Unit, onLoadMore: () -> Unit, audioTracks: List<AudioTrack>, hasPermission: Boolean, requestPermission: () -> Unit, onPlay: (AudioTrack) -> Unit, favoriteKeys: Set<String>, onToggleFavorite: (AudioTrack) -> Unit, onSettings: () -> Unit) {
    val playableOnline = onlineTracks.filter { it.kind == SearchKind.TRACK }
    val searchShortcuts = listOf(
        Triple("Cumbia", "cumbia", listOf(Pink, Color(0xFFB52E82))),
        Triple("Rock", "rock", listOf(Purple, Color(0xFF452B77))),
        Triple("Pop", "pop", listOf(Aqua, Color(0xFF16768A))),
        Triple("Electrónica", "electrónica", listOf(Yellow, Color(0xFFB96724)))
    )
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF42265B), Color(0xFF26183A), Color.Transparent))).padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(22.dp)); BrandHeader(onSettings = onSettings); Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Buenas, estrella", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                    GlossBadge("✦", listOf(Pink, Purple, Aqua), Modifier.size(40.dp), 14)
                }
                Text("¿Qué tenés ganas de escuchar?", color = Color(0xFFD6C8E8), fontSize = 13.sp)
                Spacer(Modifier.height(18.dp)); OnlineSearchField { query -> onSelectKind(SearchKind.TRACK); onSearchOnline(query) }
                Spacer(Modifier.height(16.dp))
            }
            if (playableOnline.isNotEmpty()) {
                HomeSectionHeader("Resultados por motor", "Buscar") { onSelectKind(SearchKind.TRACK); onSearchOnline("") }
                SearchEngines.all.forEach { source ->
                    val sourceTracks = playableOnline.filter { it.source == source }
                    if (sourceTracks.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(source, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("${sourceTracks.size} temas", color = Aqua, fontSize = 9.sp)
                        }
                        LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(sourceTracks.take(12), key = { "home:${it.source}:${it.id}" }) { track -> AlbumStyleCard(track, favorite = "${track.source}:${track.id}" in favoriteKeys, onFavorite = { onToggleFavorite(track) }) { onPlay(track) } }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            } else {
                HomeSectionHeader("Explorá tu sonido", "Buscar") { onSelectKind(SearchKind.TRACK); onSearchOnline("") }
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(searchShortcuts) { (label, query, colors) ->
                        Box(Modifier.width(156.dp).height(76.dp).shadow(8.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(colors)).clickable { onSelectKind(SearchKind.TRACK); onSearchOnline(query) }) {
                            SugarTexture(Modifier.matchParentSize(), query.hashCode())
                            Text(label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.CenterStart).padding(start = 15.dp))
                            Icon(Icons.Default.MusicNote, null, tint = Color.White.copy(alpha = .75f), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 13.dp).size(30.dp))
                        }
                    }
                }
                if (onlineLoading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 14.dp), color = Pink, trackColor = Color(0xFF4A355E))
                onlineError?.let { Text("Algunos motores no respondieron: $it", color = Yellow, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) }
                if (playableOnline.isEmpty() && !onlineLoading) {
                    Text("Buscá un tema arriba y tus resultados aparecerán acá.", color = Color(0xFFBFB2D1), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                }
                Spacer(Modifier.height(20.dp))
            }
            if (audioTracks.isNotEmpty()) {
                HomeSectionHeader("De tu biblioteca", "Abrir") { }
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(audioTracks.take(12), key = { "local:${it.id}" }) { track -> AlbumStyleCard(track, favorite = "${track.source}:${track.id}" in favoriteKeys, onFavorite = { onToggleFavorite(track) }) { onPlay(track) } }
                }
            } else if (!hasPermission) {
                Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().shadow(6.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color(0xFF302344)).clickable(onClick = requestPermission).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LibraryMusic, null, tint = Aqua); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text("Tu música del teléfono", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp); Text("Importá tu biblioteca local", color = Color(0xFFBFB2D1), fontSize = 10.sp) }; Icon(Icons.Default.ChevronRight, null, tint = Pink)
                }
            }
            Spacer(Modifier.height(22.dp)); HomeSectionHeader("Encontrá algo nuevo", "Todos los géneros") { onSelectKind(SearchKind.TRACK); onSearchOnline("") }
            LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(searchShortcuts) { (label, query, colors) -> GenrePill(label, colors) { onSelectKind(SearchKind.TRACK); onSearchOnline(query) } }
            }
            if (selectedEngine != "Todos") Text("Motor seleccionado: $selectedEngine", color = Color(0xFF9586A9), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp))
            Spacer(Modifier.height(22.dp))
        }
        if (!hasPermission && audioTracks.isEmpty()) { /* local library stays optional on Home */ }
    }
}

@Composable private fun HomeSectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) { Text(action, color = Aqua, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable private fun AlbumStyleCard(track: AudioTrack, favorite: Boolean = false, onFavorite: (() -> Unit)? = null, onClick: () -> Unit) {
    Column(Modifier.width(148.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(4.dp)) {
        Box(Modifier.size(140.dp).shadow(8.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Pink, Purple, Aqua))), contentAlignment = Alignment.Center) {
            track.imageUrl?.let { image -> AsyncImage(model = image, contentDescription = "Portada de ${track.title}", contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
            if (track.imageUrl == null) { SugarTexture(Modifier.matchParentSize(), track.title.hashCode()); Icon(Icons.Default.Album, null, tint = Color.White.copy(alpha = .94f), modifier = Modifier.size(58.dp)) }
            Box(Modifier.align(Alignment.TopStart).padding(9.dp).clip(RoundedCornerShape(9.dp)).background(Color.Black.copy(alpha = .24f)).padding(horizontal = 8.dp, vertical = 4.dp)) { Text(track.source.uppercase(), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1) }
            onFavorite?.let { action -> Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = .3f)).clickable(onClick = action), contentAlignment = Alignment.Center) { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (favorite) Pink else Color.White, modifier = Modifier.size(17.dp)) } }
            Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).size(38.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(Brush.linearGradient(listOf(Mint, Aqua))), contentAlignment = Alignment.Center) { Icon(Icons.Default.PlayArrow, null, tint = Deep, modifier = Modifier.size(25.dp)) }
        }
        Spacer(Modifier.height(8.dp)); Text(track.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(track.artist, color = Color(0xFFBFB2D1), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable private fun GenrePill(label: String, colors: List<Color>, onClick: () -> Unit) {
    Box(Modifier.shadow(5.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Brush.horizontalGradient(colors)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp)) {
        SugarTexture(Modifier.matchParentSize(), label.hashCode()); Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable private fun LibraryScreen(tracks: List<AudioTrack>, favoriteTracks: List<AudioTrack>, favoriteKeys: Set<String>, onToggleFavorite: (AudioTrack) -> Unit, hasPermission: Boolean, requestPermission: () -> Unit, onPlay: (AudioTrack) -> Unit, onSettings: () -> Unit) {
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var onlyLong by rememberSaveable { mutableStateOf(false) }
    var filterMenu by remember { mutableStateOf(false) }
    val favorites = favoriteTracks
    val collection = if (favoritesOnly) favorites else tracks
    val visible = remember(collection, query, onlyLong) {
        collection.filter { track ->
            (query.isBlank() || track.title.contains(query, true) || track.artist.contains(query, true)) &&
                (!onlyLong || track.durationMs >= 180_000L)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("TU COLECCIÓN", color = Aqua, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
                Text("Biblioteca", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                Text("${tracks.size} locales · ${favorites.size} favoritos guardados", color = Color(0xFFC5B8D9), fontSize = 11.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) { GlossBadge("♫", listOf(Pink, Purple, Aqua), Modifier.size(46.dp), 15); Spacer(Modifier.width(8.dp)); Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF302344)).clickable(onClick = onSettings), contentAlignment = Alignment.Center) { Icon(Icons.Default.Settings, "Ajustes", tint = Color.White) } }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to "Todo", true to "Favoritos · ${favorites.size}").forEach { (isFavorites, label) ->
                val selected = favoritesOnly == isFavorites
                Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) Brush.horizontalGradient(listOf(Pink, Purple)) else Brush.horizontalGradient(listOf(Color(0xFF302344), Color(0xFF302344)))).clickable { favoritesOnly = isFavorites }.padding(horizontal = 14.dp, vertical = 9.dp)) { Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            }
        }
        if (!hasPermission && !favoritesOnly) PermissionCard(requestPermission)
        else if (tracks.isEmpty() && !favoritesOnly) {
            Box(Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF302344)).padding(18.dp)) {
                Column { Text("Tu colección empieza acá", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold); Text("No encontramos pistas de audio todavía. Revisá el permiso de música del teléfono.", color = Color(0xFFBFB2D1), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp)) }
            }
        } else {
            Row(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF302344)).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, null, tint = Aqua, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(9.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text("Buscar en tu colección", color = Color(0xFFA99BBE), fontSize = 12.sp)
                        }
                        inner()
                    }
                )
                Box { IconButton(onClick = { filterMenu = true }) { Icon(Icons.Default.FilterList, "Filtrar", tint = if (onlyLong) Pink else Aqua) }; DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) { DropdownMenuItem(text = { Text(if (onlyLong) "Mostrar todas" else "Duración: 3 min o más") }, onClick = { onlyLong = !onlyLong; filterMenu = false }) } }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${visible.size} pistas", color = Aqua, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Orden alfabético", color = Color(0xFFBFB2D1), fontSize = 10.sp)
            }
            if (visible.isEmpty()) Text("No hay coincidencias con ese filtro.", color = Color(0xFFBFB2D1), fontSize = 12.sp, modifier = Modifier.padding(vertical = 16.dp))
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) { items(visible.sortedBy { it.title.lowercase(Locale.ROOT) }, key = { "${it.source}:${it.id}" }) { track ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { TrackRow(track, 0) { onPlay(track) } }
                    IconButton(onClick = { onToggleFavorite(track) }) { Icon(if ("${track.source}:${track.id}" in favoriteKeys) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Quitar de favoritos", tint = Pink) }
                }
            } }
        }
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

@Composable private fun BrandHeader(onSettings: () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        GlossBadge("✦", listOf(Pink, Purple, Aqua), Modifier.size(48.dp), 17); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text("CANDYTUNE", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp); Text("LA CLAVE ARGENTINA · MÚSICA", color = Aqua, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
        Box(Modifier.size(39.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(Color(0xFF302344)).clickable(onClick = onSettings), contentAlignment = Alignment.Center) { Icon(Icons.Default.Settings, "Ajustes", tint = Color.White, modifier = Modifier.size(19.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun SettingsSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF211731), contentColor = Color.White) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("CONFIGURACIÓN", color = Aqua, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
            Text("CandyTune", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text("Preferencias y fuentes", color = Color(0xFFBFB2D1), fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp, bottom = 18.dp))
            Text("MOTORES ACTIVOS", color = Aqua, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            SearchEngines.all.forEachIndexed { index, engine ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF302344)).padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlossBadge("♪", listOf(listOf(Pink, Purple), listOf(Purple, Aqua), listOf(Aqua, Mint), listOf(Yellow, Pink))[index], Modifier.size(34.dp), 11)
                    Spacer(Modifier.width(11.dp)); Text(engine, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("ACTIVO", color = Mint, fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
            }
            Text("Audius, media.ccc.de y Bandcamp están excluidos.", color = Color(0xFFBFB2D1), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
            HorizontalDivider(color = Color(0xFF4A355E))
            Text("PRIVACIDAD Y CRÉDITOS", color = Aqua, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, modifier = Modifier.padding(top = 15.dp, bottom = 6.dp))
            Text("CandyTune usa NewPipe Extractor v0.27.1 bajo GPL-3.0-or-later. Si falla el DNS del dispositivo, la app puede resolver el host consultado con Cloudflare DNS-over-HTTPS. Los resultados y la reproducción dependen de cada fuente; no se presentan como garantía de disponibilidad.", color = Color(0xFFC5B8D9), fontSize = 11.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(16.dp)); Text("La apariencia candy mejorada y los controles de búsqueda son propios de CandyTune.", color = Color(0xFF9586A9), fontSize = 10.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(12.dp)); TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Listo", color = Aqua, fontWeight = FontWeight.Bold) }
        }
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

private val availableEngines = listOf("Todos") + SearchEngines.all

@Composable private fun EngineSelector(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Aqua)) {
            Icon(Icons.Default.Tune, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Motor: $selected", modifier = Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            availableEngines.forEach { engine -> DropdownMenuItem(text = { Text(engine) }, onClick = { expanded = false; onSelect(engine) }) }
        }
    }
}

@Composable private fun GenreChip(label: String, onClick: () -> Unit) {
    Box(Modifier.shadow(4.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Brush.verticalGradient(listOf(Purple, Color(0xFF452B77)))).clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 8.dp)) {
        SugarTexture(Modifier.matchParentSize(), label.hashCode())
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable private fun OnlineSearchField(onSearch: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    Row(Modifier.fillMaxWidth().height(54.dp).shadow(8.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color(0xFF302344)).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Search, null, tint = Aqua, modifier = Modifier.size(21.dp)); Spacer(Modifier.width(10.dp))
        BasicTextField(value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f), singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onSearch(query); keyboard?.hide() }), decorationBox = { inner -> if (query.isEmpty()) Text("Buscar canciones online…", color = Color(0xFFA99BBE), fontSize = 13.sp); inner() })
        Spacer(Modifier.width(8.dp)); IconButton(onClick = { onSearch(query); keyboard?.hide() }) { Icon(Icons.Default.ArrowForward, "Buscar", tint = Pink) }
    }
}

@Composable private fun OnlineScreen(tracks: List<AudioTrack>, loading: Boolean, error: String?, selectedEngine: String, selectedKind: SearchKind, onSelectKind: (SearchKind) -> Unit, onSelectEngine: (String) -> Unit, onSearch: (String) -> Unit, onLoadMore: () -> Unit, onOpen: (AudioTrack) -> Unit, favoriteKeys: Set<String> = emptySet(), onToggleFavorite: (AudioTrack) -> Unit = {}, onSettings: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }
    var onlyWithDuration by rememberSaveable { mutableStateOf(false) }
    var sortBy by rememberSaveable { mutableStateOf("Relevancia") }
    var sortMenu by remember { mutableStateOf(false) }
    val kindOptions = listOf(SearchKind.TRACK, SearchKind.ARTIST, SearchKind.ALBUM, SearchKind.VIDEO, SearchKind.PLAYLIST)
    val displayed = remember(tracks, onlyWithDuration, sortBy) {
        val filtered = if (onlyWithDuration) tracks.filter { it.durationMs > 0L } else tracks
        when (sortBy) {
            "Título A–Z" -> filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
            "Mayor duración" -> filtered.sortedByDescending { it.durationMs }
            "Menor duración" -> filtered.filter { it.durationMs > 0L }.sortedBy { it.durationMs }
            else -> filtered
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("DESCUBRIR", color = Aqua, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
                Text("Buscá tu próximo tema", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
            }
            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(42.dp).shadow(7.dp, CircleShape).clip(CircleShape).background(Brush.linearGradient(listOf(Pink, Purple, Aqua))), contentAlignment = Alignment.Center) { Icon(Icons.Default.GraphicEq, null, tint = Color.White) }; Spacer(Modifier.width(8.dp)); Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF302344)).clickable(onClick = onSettings), contentAlignment = Alignment.Center) { Icon(Icons.Default.Settings, "Ajustes", tint = Color.White) } }
        }
        Text("Explorá por tipo y compará cada fuente por separado.", color = Color(0xFFC5B8D9), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 3.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kindOptions.forEach { kind ->
                val picked = selectedKind == kind
                Box(Modifier.shadow(if (picked) 6.dp else 1.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(if (picked) Brush.horizontalGradient(listOf(Pink, Purple)) else Brush.horizontalGradient(listOf(Color(0xFF352547), Color(0xFF352547)))).clickable { onSelectKind(kind) }.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(kind.label, color = if (picked) Color.White else Color(0xFFD2C6E1), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { EngineSelector(selectedEngine, onSelectEngine) }
            OutlinedButton(onClick = { showFilters = true }, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Aqua)) {
                Icon(Icons.Default.FilterList, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(5.dp)); Text("Filtros", fontSize = 10.sp)
                if (onlyWithDuration) { Spacer(Modifier.width(3.dp)); Text("•", color = Pink) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp).height(52.dp).shadow(8.dp, RoundedCornerShape(17.dp)).clip(RoundedCornerShape(17.dp)).background(Color(0xFF302344)).padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, tint = Aqua); Spacer(Modifier.width(10.dp))
            BasicTextField(value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f), singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onSearch(query) }), decorationBox = { inner -> if (query.isEmpty()) Text(when (selectedKind) { SearchKind.TRACK -> "Canción o artista…"; SearchKind.ARTIST -> "Nombre del artista…"; SearchKind.ALBUM -> "Nombre del álbum…"; SearchKind.VIDEO -> "Tema o título del video…"; SearchKind.PLAYLIST -> "Nombre de playlist…" }, color = Color(0xFFA99BBE), fontSize = 12.sp); inner() })
            IconButton(onClick = { onSearch(query) }, enabled = query.isNotBlank() && !loading) { Icon(Icons.Default.ArrowForward, "Buscar", tint = Pink) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${displayed.size} resultados", color = Aqua, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box {
                TextButton(onClick = { sortMenu = true }, contentPadding = PaddingValues(horizontal = 4.dp)) { Icon(Icons.Default.Sort, null, tint = Color(0xFFC5B8D9), modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(sortBy, color = Color(0xFFC5B8D9), fontSize = 10.sp) }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    listOf("Relevancia", "Título A–Z", "Mayor duración", "Menor duración").forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { sortBy = option; sortMenu = false }) }
                }
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 18.dp), color = Pink, trackColor = Color(0xFF4A355E))
        if (error != null) Text("Motores con error: $error", color = Yellow, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).padding(horizontal = 14.dp).padding(top = 6.dp)) {
            val enginesToShow = if (selectedEngine == "Todos") SearchEngines.all else listOf(selectedEngine)
            items(enginesToShow) { source ->
                val sourceTracks = displayed.filter { it.source == source }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(Brush.horizontalGradient(listOf(Color(0xD92A1C3B), Color(0xD91F1730)))).padding(horizontal = 11.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Brush.linearGradient(listOf(Pink.copy(alpha = .75f), Purple.copy(alpha = .8f)))), contentAlignment = Alignment.Center) { Icon(Icons.Default.GraphicEq, null, tint = Color.White, modifier = Modifier.size(17.dp)) }
                        Spacer(Modifier.width(9.dp)); Text(source, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        Text("${sourceTracks.size}", color = Aqua, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(7.dp))
                    if (sourceTracks.isEmpty()) {
                        Text(when {
                            !OnlineCatalogRules.supportsSearchKind(source, selectedKind) -> "Este motor no ofrece búsqueda por ${selectedKind.label.lowercase()}."
                            loading -> "Buscando en este motor…"
                            onlyWithDuration && tracks.any { it.source == source } -> "No hay coincidencias con duración disponible."
                            else -> "No hubo coincidencias o el motor no respondió."
                        }, color = Color(0xFFBFB2D1), fontSize = 10.sp, modifier = Modifier.padding(vertical = 5.dp))
                    } else sourceTracks.forEach { track -> SearchResultCard(track, favorite = "${track.source}:${track.id}" in favoriteKeys, onFavorite = { onToggleFavorite(track) }, onClick = { onOpen(track) }) }
                }
            }
            item { if (tracks.isNotEmpty()) TextButton(onClick = onLoadMore, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Cargando…" else "Ver más resultados", color = Aqua) } }
        }
    }
    if (showFilters) AlertDialog(
        onDismissRequest = { showFilters = false },
        title = { Text("Filtros y preferencias", color = Color.White, fontWeight = FontWeight.Black) },
        text = { Column {
            Text("Tipo de búsqueda: ${selectedKind.label}", color = Aqua, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Motor: $selectedEngine", color = Color(0xFFC5B8D9), fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp, bottom = 10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Solo con duración", color = Color.White, fontSize = 12.sp); Text("Oculta resultados sin duración", color = Color(0xFFBFB2D1), fontSize = 10.sp) }
                Switch(checked = onlyWithDuration, onCheckedChange = { onlyWithDuration = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Pink))
            }
            Text("Orden: $sortBy", color = Color(0xFFC5B8D9), fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
        } },
        confirmButton = { TextButton(onClick = { showFilters = false }) { Text("Listo", color = Aqua) } },
        containerColor = Color(0xFF302344), titleContentColor = Color.White, textContentColor = Color(0xFFC5B8D9)
    )
}

@Composable private fun SearchResultCard(track: AudioTrack, favorite: Boolean = false, onFavorite: (() -> Unit)? = null, onClick: () -> Unit) {
    val tint = when (track.kind) { SearchKind.TRACK -> Pink; SearchKind.ARTIST -> Aqua; SearchKind.ALBUM -> Yellow; SearchKind.VIDEO -> Purple; SearchKind.PLAYLIST -> Mint }
    Row(Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color(0xFF2D203F)).clickable(onClick = onClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp).shadow(4.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(tint, Purple))), contentAlignment = Alignment.Center) {
            SugarTexture(Modifier.matchParentSize(), track.title.hashCode())
            Icon(when (track.kind) { SearchKind.TRACK -> Icons.Default.MusicNote; SearchKind.ARTIST -> Icons.Default.Person; SearchKind.ALBUM -> Icons.Default.Album; SearchKind.VIDEO -> Icons.Default.PlayCircle; SearchKind.PLAYLIST -> Icons.Default.QueueMusic }, null, tint = Color.White, modifier = Modifier.size(27.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (track.kind == SearchKind.TRACK || track.kind == SearchKind.VIDEO) track.artist else "${track.artist} · ${track.kind.label}", color = Color(0xFFC5B8D9), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.source}${track.licenseUrl?.let { " · ${licenseLabel(it)}" } ?: ""}", color = Aqua.copy(alpha = .88f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (track.kind == SearchKind.TRACK) Text(formatDuration(track.durationMs), color = Color(0xFFA99BBE), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 5.dp))
        if (track.kind == SearchKind.TRACK && onFavorite != null) IconButton(onClick = onFavorite, modifier = Modifier.size(34.dp)) { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorito", tint = if (favorite) Pink else Color(0xFFBFB2D1), modifier = Modifier.size(18.dp)) }
        Icon(if (track.kind == SearchKind.TRACK) Icons.Default.PlayArrow else Icons.Default.OpenInNew, null, tint = Pink)
    }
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

@Composable private fun TrackRow(track: AudioTrack, index: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).shadow(4.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(listOf(Pink, Aqua, Yellow, Mint)[index % 4], Purple))), contentAlignment = Alignment.Center) { SugarTexture(Modifier.matchParentSize(), index); Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(25.dp)) }
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(track.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(track.artist, color = Color(0xFFBFB2D1), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("Fuente: ${track.source}" + (track.licenseUrl?.let { " · ${licenseLabel(it)}" } ?: ""), color = Aqua.copy(alpha = .85f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }; Text(formatDuration(track.durationMs), color = Color(0xFFA99BBE), fontSize = 11.sp); Spacer(Modifier.width(12.dp)); Icon(Icons.Default.PlayArrow, null, tint = Pink)
    }
}

private fun readFavoriteTracks(serialized: String): List<AudioTrack> = runCatching {
    val array = org.json.JSONArray(serialized)
    (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val kind = runCatching { SearchKind.valueOf(item.optString("kind", SearchKind.TRACK.name)) }.getOrDefault(SearchKind.TRACK)
        AudioTrack(
            item.optLong("id"), item.optString("title"), item.optString("artist"), item.optLong("durationMs"),
            android.net.Uri.parse(item.optString("uri")), item.optString("source"),
            item.optString("licenseUrl").takeIf { it.isNotBlank() }, item.optString("sourceUrl").takeIf { it.isNotBlank() }, kind,
            item.optString("imageUrl").takeIf { it.isNotBlank() }
        )
    }
}.getOrDefault(emptyList())

private fun writeFavoriteTracks(tracks: List<AudioTrack>): String = org.json.JSONArray().apply {
    tracks.forEach { track ->
        put(org.json.JSONObject().apply {
            put("id", track.id); put("title", track.title); put("artist", track.artist); put("durationMs", track.durationMs)
            put("uri", track.uri.toString()); put("source", track.source); put("licenseUrl", track.licenseUrl ?: "")
            put("sourceUrl", track.sourceUrl ?: ""); put("kind", track.kind.name); put("imageUrl", track.imageUrl ?: "")
        })
    }
}.toString()

private fun formatDuration(duration: Long): String { val total = duration / 1000; return String.format(Locale.getDefault(), "%d:%02d", total / 60, total % 60) }
private fun licenseLabel(url: String?): String = when {
    url == null -> "licencia no disponible"
    "publicdomain/zero" in url.lowercase() -> "CC0 declarada"
    "by-sa" in url.lowercase() -> "CC BY-SA declarada"
    "by/" in url.lowercase() -> "CC BY declarada"
    else -> "licencia declarada"
}

@Composable private fun MiniPlayer(track: AudioTrack, playback: com.laclave.candytune.PlaybackSnapshot, onToggle: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit, onSeek: (Long) -> Unit, onExpand: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).shadow(10.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Color(0xFF352548)).clickable(onClick = onExpand).padding(horizontal = 11.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlossBadge("♪", listOf(Pink, Purple), Modifier.size(39.dp), 12); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text(track.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${track.artist} · ${track.source}", color = Aqua, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White) }
            IconButton(onClick = onToggle) { Icon(if (playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Pink) }
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White) }
        }
        Slider(value = playback.positionMs.toFloat().coerceIn(0f, playback.durationMs.coerceAtLeast(1L).toFloat()), onValueChange = { onSeek(it.toLong()) }, valueRange = 0f..playback.durationMs.coerceAtLeast(1L).toFloat(), modifier = Modifier.fillMaxWidth().height(22.dp), colors = SliderDefaults.colors(thumbColor = Pink, activeTrackColor = Aqua, inactiveTrackColor = Color(0xFF604C72)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(formatDuration(playback.positionMs), color = Color(0xFFBFB2D1), fontSize = 9.sp); Text("Tocá para abrir el reproductor", color = Aqua, fontSize = 9.sp); Text(formatDuration(playback.durationMs), color = Color(0xFFBFB2D1), fontSize = 9.sp) }
    }
}

@Composable private fun FullPlayer(track: AudioTrack, playback: com.laclave.candytune.PlaybackSnapshot, error: String?, favorite: Boolean, onToggleFavorite: () -> Unit, onToggle: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit, onSeek: (Long) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.background(Brush.verticalGradient(listOf(Color(0xFF392154), Color(0xFF171027)))).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(18.dp)); Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = onClose) { Icon(Icons.Default.ExpandMore, null, tint = Color.White); Text("Minimizar", color = Color.White) }; Spacer(Modifier.weight(1f)); Text("REPRODUCTOR", color = Aqua, fontSize = 11.sp, fontWeight = FontWeight.Black) }
        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth().aspectRatio(1f).shadow(18.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Pink, Purple, Aqua))), contentAlignment = Alignment.Center) {
            track.imageUrl?.let { AsyncImage(model = it, contentDescription = "Portada de ${track.title}", contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
            if (track.imageUrl == null) { SugarTexture(Modifier.matchParentSize(), track.title.hashCode()); Icon(Icons.Default.Album, null, tint = Color.White, modifier = Modifier.size(96.dp)) }
            Box(Modifier.align(Alignment.TopEnd).padding(12.dp).size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = .35f)).clickable(onClick = onToggleFavorite), contentAlignment = Alignment.Center) { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorito", tint = if (favorite) Pink else Color.White) }
        }
        Spacer(Modifier.height(22.dp)); Text(track.title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp)); Text(track.artist, color = Aqua, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("Fuente: ${track.source}", color = Color(0xFFC5B8D9), fontSize = 12.sp)
        track.sourceUrl?.let { Text("Registro original disponible", color = Aqua.copy(alpha = .85f), fontSize = 10.sp) }
        error?.let { Text("No se pudo reproducir: $it", color = Yellow, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp)) }
        Spacer(Modifier.height(22.dp)); Slider(value = playback.positionMs.toFloat().coerceIn(0f, playback.durationMs.coerceAtLeast(1L).toFloat()), onValueChange = { onSeek(it.toLong()) }, valueRange = 0f..playback.durationMs.coerceAtLeast(1L).toFloat(), colors = SliderDefaults.colors(thumbColor = Pink, activeTrackColor = Aqua, inactiveTrackColor = Color(0xFF604C72)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(formatDuration(playback.positionMs), color = Color(0xFFBFB2D1), fontSize = 11.sp); Text(formatDuration(playback.durationMs), color = Color(0xFFBFB2D1), fontSize = 11.sp) }
        Spacer(Modifier.height(16.dp)); Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) { IconButton(onClick = onPrevious, modifier = Modifier.size(58.dp)) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(34.dp)) }; Spacer(Modifier.width(22.dp)); Box(Modifier.size(76.dp).shadow(12.dp, CircleShape).clip(CircleShape).background(Brush.linearGradient(listOf(Pink, Purple))).clickable(onClick = onToggle), contentAlignment = Alignment.Center) { Icon(if (playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Reproducir o pausar", tint = Color.White, modifier = Modifier.size(40.dp)) }; Spacer(Modifier.width(22.dp)); IconButton(onClick = onNext, modifier = Modifier.size(58.dp)) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(34.dp)) } }
        Spacer(Modifier.height(28.dp))
    }
}
