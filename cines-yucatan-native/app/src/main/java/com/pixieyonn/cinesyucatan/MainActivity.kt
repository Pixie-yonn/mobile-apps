package com.pixieyonn.cinesyucatan

import androidx.compose.ui.draw.clip
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat
import android.os.Handler
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import com.pixieyonn.cinesyucatan.data.CinesData
import com.pixieyonn.cinesyucatan.data.Cinema
import com.pixieyonn.cinesyucatan.data.MovieEntry
import com.pixieyonn.cinesyucatan.data.loadMovies
import com.pixieyonn.cinesyucatan.data.saveMovies
import com.pixieyonn.cinesyucatan.ui.CinesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CinesTheme {
                CinesApp()
            }
        }
    }
}

fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: Exception) {
        // No browser available, ignore
    }
}

fun directionsUrl(c: Cinema): String {
    return "https://www.google.com/maps/dir/?api=1&destination=${c.lat},${c.lon}"
}

// Paleta v1.1: Black Metal #0A050C + Prestige Mauve #FBAEE9, con #ADDFF1 y #003152 de la imagen
val PinkMauve = Color(0xFFFBAEE9)
val BlackMetal = Color(0xFF0A050C)
val PaleBlue = Color(0xFFADDFF1)
val DeepNavy = Color(0xFF003152)

fun chainColor(chain: String): Color {
    return when (chain) {
        "Cinépolis" -> PaleBlue
        "Cinemex" -> PinkMauve
        else -> Color(0xFF00FF9D)
    }
}

fun distanceKm(from: GeoPoint, c: Cinema): Double {
    val out = FloatArray(1)
    Location.distanceBetween(from.latitude, from.longitude, c.lat, c.lon, out)
    return (out[0] / 1000.0)
}

fun userDotDrawable(context: Context): BitmapDrawable {
    val bitmap = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply { isAntiAlias = true }
    paint.color = android.graphics.Color.parseColor("#1E88E5")
    canvas.drawCircle(36f, 36f, 30f, paint)
    paint.color = android.graphics.Color.WHITE
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 6f
    canvas.drawCircle(36f, 36f, 30f, paint)
    return BitmapDrawable(context.resources, bitmap)
}


fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    try { context.startActivity(intent) } catch (e: Exception) { }
}

fun fetchUserLocation(context: Context, onResult: (GeoPoint?) -> Unit) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    if (providers.none { try { lm.isProviderEnabled(it) } catch (e: Exception) { false } }) {
        onResult(null)
        return
    }
    var best: Location? = null
    for (pr in providers) {
        try {
            val last = lm.getLastKnownLocation(pr)
            if (last != null && (best == null || last.time > best.time)) best = last
        } catch (e: SecurityException) { }
    }
    if (best != null) {
        onResult(GeoPoint(best.latitude, best.longitude))
        return
    }
    var done = false
    val handler = Handler(Looper.getMainLooper())
    val timeout = Runnable {
        if (done) return@Runnable
        done = true
        try { listenerRef?.let { lm.removeUpdates(it) } } catch (e: Exception) { }
        onResult(null)
    }
    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (done) return
            done = true
            handler.removeCallbacks(timeout)
            try { lm.removeUpdates(this) } catch (e: Exception) { }
            onResult(GeoPoint(location.latitude, location.longitude))
        }
    }
    listenerRef = listener
    handler.postDelayed(timeout, 15000)
    for (pr in providers) {
        try { lm.requestSingleUpdate(pr, listener, Looper.getMainLooper()) } catch (e: Exception) { }
    }
}
private var listenerRef: LocationListener? = null

@Composable
fun CinesApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<Cinema?>(null) }
    var offerChain by remember { mutableStateOf("Todos") }
    var userLocation by remember { mutableStateOf<GeoPoint?>(null) }
    var locationStatus by remember { mutableStateOf("") }
    // Cines favoritos, guardados en el teléfono para que no se pierdan al cerrar la app
    val prefs = context.getSharedPreferences("cines_prefs", Context.MODE_PRIVATE)
    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
    fun toggleFavorite(id: String) {
        favorites = if (favorites.contains(id)) favorites - id else favorites + id
        prefs.edit().putStringSet("favorites", favorites).apply()
    }
    // Diario de películas: se guarda en el teléfono (movies.json + fotos en posters/)
    var movies by remember { mutableStateOf(loadMovies(context)) }
    fun updateMovies(list: List<MovieEntry>) {
        movies = list
        saveMovies(context, list)
    }
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            locationStatus = "Buscando tu ubicación…"
            fetchUserLocation(context) { loc ->
                if (loc != null) {
                    userLocation = loc
                    locationStatus = ""
                } else {
                    locationStatus = "No se pudo obtener tu ubicación. Prende el GPS e inténtalo de nuevo."
                }
            }
        } else {
            locationStatus = "Sin permiso de ubicación. Actívalo en Ajustes > Cines Yucatán > Permisos > Ubicación."
        }
    }
    fun requestLocation() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            locationStatus = "Buscando tu ubicación…"
            fetchUserLocation(context) { loc ->
                if (loc != null) {
                    userLocation = loc
                    locationStatus = ""
                } else {
                    locationStatus = "No se pudo obtener tu ubicación. Prende el GPS e inténtalo de nuevo."
                }
            }
        } else {
            locationLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }
    val tabs = listOf("Mapa", "Cines", "Ofertas", "Estrenos", "Mis películas")
    val tabIcons = listOf(Icons.Filled.Place, Icons.Filled.Movie, Icons.Filled.LocalOffer, Icons.Filled.NewReleases, Icons.Filled.Collections)

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A050C))) {
        Row(modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.app_logo),
                contentDescription = "Logo de Cines Yucatán",
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Cines Yucatán", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFF5F5FF))
                Text("Mérida · 15 cines", fontSize = 14.sp, color = Color(0xFFC2A6B8))
            }
        }
        HorizontalDivider(color = Color(0xFF2A1A24), thickness = 1.dp)
        // La pestaña ocupa solo el espacio que queda bajo el encabezado;
        // sin este peso la lista crecía más que la pantalla y los últimos
        // cines quedaban fuera de alcance del scroll.
        AnimatedContent(
            targetState = tab,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (fadeIn(animationSpec = tween(250)) + slideInHorizontally(animationSpec = tween(250)) { it / 4 * direction }) togetherWith
                    (fadeOut(animationSpec = tween(250)) + slideOutHorizontally(animationSpec = tween(250)) { -it / 4 * direction })
            },
            label = "tabContent"
        ) { currentTab ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (currentTab) {
                    0 -> MapTab(onCinemaClick = { selected = it }, userLocation = userLocation, onShowAll = { tab = 1 }, favorites = favorites, onToggleFavorite = { toggleFavorite(it) })
                    1 -> CinesTab(onCinemaClick = { selected = it }, userLocation = userLocation, locationStatus = locationStatus, onRequestLocation = { requestLocation() }, onOpenSettings = { openAppSettings(context) }, favorites = favorites, onToggleFavorite = { toggleFavorite(it) })
                    2 -> OfertasTab(chainFilter = offerChain, onChainChange = { offerChain = it })
                    3 -> EstrenosTab()
                    4 -> PeliculasTab(movies = movies, onMoviesChange = { updateMovies(it) })
                }
            }
        }
        NavigationBar(containerColor = Color(0xFF1C1218)) {
            tabs.forEachIndexed { i, title ->
                NavigationBarItem(
                    selected = tab == i,
                    onClick = { tab = i },
                    icon = { Icon(tabIcons[i], contentDescription = title) },
                    label = { Text(title, maxLines = 1) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF0A050C),
                        selectedTextColor = PinkMauve,
                        unselectedIconColor = Color(0xFFC2A6B8),
                        unselectedTextColor = Color(0xFFC2A6B8),
                        indicatorColor = PinkMauve
                    )
                )
            }
        }
    }

    if (selected != null) {
        val c = selected!!
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(c.name) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(c.chain, fontWeight = FontWeight.Bold, color = chainColor(c.chain))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(c.address, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${c.screens} salas", fontWeight = FontWeight.SemiBold)
                    if (c.formats.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Formatos: ${c.formats.joinToString(" · ")}", fontWeight = FontWeight.SemiBold, color = PinkMauve)
                    }
                    if (userLocation != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(String.format("%.1f km de tu ubicación", distanceKm(userLocation!!, c)), fontWeight = FontWeight.Bold, color = PinkMauve)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Para ver qué película quieres ver, sus horarios y comprar tus boletos, la app te lleva a la página oficial de ese cine.", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        OutlinedButton(
                            onClick = { toggleFavorite(c.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (favorites.contains(c.id)) "★ Quitar de favoritos" else "☆ Guardar en favoritos",
                                fontWeight = FontWeight.Bold,
                                color = if (favorites.contains(c.id)) Color(0xFFFFD54F) else PinkMauve
                            )
                        }
                        Button(
                            onClick = { openUrl(context, c.ticketUrl) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = PinkMauve, contentColor = Color(0xFF0A050C))
                        ) { Text(c.ticketLabel, fontWeight = FontWeight.Bold) }
                        OutlinedButton(onClick = { openUrl(context, directionsUrl(c)) }, modifier = Modifier.fillMaxWidth()) { Text("Cómo llegar") }
                        OutlinedButton(
                            onClick = {
                                offerChain = c.chain
                                selected = null
                                tab = 2
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Ver ofertas de ${c.chain}") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
fun MapTab(onCinemaClick: (Cinema) -> Unit, userLocation: GeoPoint? = null, onShowAll: () -> Unit = {}, favorites: Set<String> = emptySet(), onToggleFavorite: (String) -> Unit = {}) {
    val context = LocalContext.current
    var mapVisible by remember { mutableStateOf(true) }
    // El mapa queda fijo arriba, fuera de cualquier scroll, para que osmdroid
    // reciba todos los gestos (mover arriba/abajo, zoom). Solo la lista hace scroll.
    // Como la lista quedaba en un hueco muy chico, el mapa se puede ocultar para
    // que la lista ocupe casi toda la pantalla.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Toca un pin para ver el cine.",
            fontSize = 13.sp,
            color = Color(0xFFC2A6B8)
        )
        if (mapVisible) {
            OsmdroidMap(onCinemaClick = onCinemaClick, userLocation = userLocation)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    openUrl(
                        context,
                        "https://www.google.com/maps/search/?api=1&query=cines+Merida+Yucatan"
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Google Maps", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onShowAll() },
                modifier = Modifier.weight(1f)
            ) {
                Text("Ver lista", maxLines = 1)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Cines en Mérida", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF), modifier = Modifier.weight(1f))
            TextButton(onClick = { mapVisible = !mapVisible }) {
                Text(if (mapVisible) "Ocultar mapa" else "Ver mapa", color = PinkMauve, fontWeight = FontWeight.Bold)
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(CinesData.CINEMAS) { c ->
                CinemaRow(c = c, onClick = { onCinemaClick(c) }, distanceKm = userLocation?.let { distanceKm(it, c) }, isFavorite = favorites.contains(c.id), onToggleFavorite = { onToggleFavorite(c.id) })
            }
            item {
                Button(onClick = { openUrl(context, "https://www.google.com/maps/search/?api=1&query=cines+Merida+Yucatan") }, modifier = Modifier.fillMaxWidth()) { Text("Ver todos en Google Maps") }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
            item {
                Text("Mapa: OpenStreetMap (osmdroid). Mueve el mapa con el dedo y toca un pin para ver el cine. Para cómo llegar, usa Google Maps.", fontSize = 12.sp, color = Color(0xFFC2A6B8))
            }
        }
    }
}

fun logoPinDrawable(context: Context, chain: String): BitmapDrawable {
    val fill = when (chain) {
        "Cinépolis" -> android.graphics.Color.parseColor("#003152")
        "Cinemex" -> android.graphics.Color.parseColor("#E30613")
        else -> android.graphics.Color.parseColor("#0A7A3D")
    }
    val letter = when (chain) {
        "Cinépolis" -> "C"
        "Cinemex" -> "X"
        else -> "XXI"
    }
    val size = 144
    val bitmap = Bitmap.createBitmap(size, 192, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply { isAntiAlias = true }
    paint.color = fill
    canvas.drawCircle(72f, 72f, 62f, paint)
    val tail = Path().apply {
        moveTo(38f, 118f)
        lineTo(106f, 118f)
        lineTo(72f, 188f)
        close()
    }
    canvas.drawPath(tail, paint)
    paint.color = android.graphics.Color.WHITE
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 6f
    canvas.drawCircle(72f, 72f, 62f, paint)
    paint.style = Paint.Style.FILL
    paint.textSize = if (letter.length == 1) 64f else 44f
    paint.isFakeBoldText = true
    paint.textAlign = Paint.Align.CENTER
    canvas.drawText(letter, 72f, 94f, paint)
    return BitmapDrawable(context.resources, bitmap)
}

@Composable
fun OsmdroidMap(onCinemaClick: (Cinema) -> Unit, userLocation: GeoPoint? = null) {
    val context = LocalContext.current
    val click by rememberUpdatedState(onCinemaClick)
    val mapView = remember {
        Configuration.getInstance().load(
            context,
            context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = "CinesYucatan/1.8"
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(12.0)
            controller.setCenter(GeoPoint(20.97, -89.62))
            CinesData.CINEMAS.forEach { c ->
                val marker = Marker(this)
                marker.position = GeoPoint(c.lat, c.lon)
                marker.title = c.name
                marker.subDescription = c.address
                marker.icon = logoPinDrawable(context, c.chain)
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                marker.setOnMarkerClickListener { _, _ ->
                    click(c)
                    true
                }
                overlays.add(marker)
            }
        }
    }
    DisposableEffect(Unit) {
        mapView.onResume()
        onDispose { mapView.onPause() }
    }
    var userMarker by remember { mutableStateOf<Marker?>(null) }
    LaunchedEffect(userLocation) {
        val loc = userLocation ?: return@LaunchedEffect
        userMarker?.let { mapView.overlays.remove(it) }
        val m = Marker(mapView)
        m.position = loc
        m.title = "Estoy aquí"
        m.icon = userDotDrawable(context)
        m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        mapView.overlays.add(m)
        userMarker = m
        mapView.invalidate()
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, PinkMauve, RoundedCornerShape(18.dp))
    ) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun CinesTab(
    onCinemaClick: (Cinema) -> Unit,
    userLocation: GeoPoint? = null,
    locationStatus: String = "",
    onRequestLocation: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    favorites: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Todos") }
    var formatFilter by remember { mutableStateOf("Todos") }
    var sortByDistance by remember { mutableStateOf(false) }
    var onlyFavorites by remember { mutableStateOf(false) }
    val base = CinesData.CINEMAS.filter { c ->
        (filter == "Todos" || c.chain == filter) &&
            (formatFilter == "Todos" || c.formats.contains(formatFilter)) &&
            (!onlyFavorites || favorites.contains(c.id)) &&
            (query.isBlank() || c.name.contains(query, ignoreCase = true) || c.address.contains(query, ignoreCase = true))
    }
    val filtered = if (sortByDistance && userLocation != null) {
        base.sortedBy { distanceKm(userLocation, it) }
    } else {
        base
    }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Buscar cine o colonia…") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todos", "Cinépolis", "Cinemex", "Otros").forEach { f ->
                FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
            }
            FilterChip(
                selected = onlyFavorites,
                onClick = { onlyFavorites = !onlyFavorites },
                label = { Text("★ Favoritos") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFFD54F), selectedLabelColor = Color(0xFF0A050C))
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text("Formato", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC2A6B8))
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todos").plus(CinesData.FORMATS).forEach { f ->
                FilterChip(selected = formatFilter == f, onClick = { formatFilter = f }, label = { Text(f) })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (userLocation == null) {
                        sortByDistance = true
                        onRequestLocation()
                    } else {
                        sortByDistance = !sortByDistance
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (sortByDistance) PinkMauve else Color(0xFF1C1218),
                    contentColor = if (sortByDistance) Color(0xFF0A050C) else PinkMauve
                )
            ) { Text("Cerca de mí", maxLines = 1, fontSize = 13.sp) }
            OutlinedButton(
                onClick = { onRequestLocation() },
                modifier = Modifier.weight(1f)
            ) { Text("Actualizar ubicación", maxLines = 1, fontSize = 13.sp) }
        }
        if (locationStatus.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(locationStatus, fontSize = 13.sp, color = Color(0xFFC2A6B8))
            if (locationStatus.startsWith("Sin permiso")) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { onOpenSettings() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Abrir Ajustes", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            if (sortByDistance && userLocation != null) "${filtered.size} cines, del más cercano al más lejano"
            else "${filtered.size} cines",
            fontWeight = FontWeight.Bold, color = Color(0xFFC2A6B8)
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onlyFavorites && filtered.isEmpty()) {
                item {
                    Text("Aún no tienes favoritos. Toca la estrella ☆ de un cine para guardarlo aquí.", fontSize = 14.sp, color = Color(0xFFC2A6B8))
                }
            }
            items(filtered) { c ->
                CinemaRow(c = c, onClick = { onCinemaClick(c) }, distanceKm = userLocation?.let { distanceKm(it, c) }, isFavorite = favorites.contains(c.id), onToggleFavorite = { onToggleFavorite(c.id) })
            }
        }
    }
}

@Composable
fun CinemaRow(c: Cinema, onClick: () -> Unit, distanceKm: Double? = null, isFavorite: Boolean = false, onToggleFavorite: (() -> Unit)? = null) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1218)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF), modifier = Modifier.weight(1f))
                if (onToggleFavorite != null) {
                    TextButton(
                        onClick = { onToggleFavorite() },
                        contentPadding = PaddingValues(4.dp)
                    ) {
                        Text(
                            if (isFavorite) "★" else "☆",
                            fontSize = 24.sp,
                            color = if (isFavorite) Color(0xFFFFD54F) else Color(0xFFC2A6B8)
                        )
                    }
                }
            }
            Box(modifier = Modifier.background(chainColor(c.chain), RoundedCornerShape(999.dp)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                Text(c.chain, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0A050C))
            }
            Text(c.address, fontSize = 13.sp, color = Color(0xFFC2A6B8))
            if (c.formats.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    c.formats.forEach { f ->
                        Box(modifier = Modifier.background(Color(0xFF2A1A24), RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 3.dp)) {
                            Text(f, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = PinkMauve)
                        }
                    }
                }
            }
            Text(
                if (distanceKm != null) String.format("%.1f km · %d salas · Toca para ver cartelera y comprar boletos", distanceKm, c.screens)
                else "${c.screens} salas · Toca para ver cartelera y comprar boletos",
                fontSize = 12.sp, color = PinkMauve, fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun OfertasTab(chainFilter: String, onChainChange: (String) -> Unit) {
    val context = LocalContext.current
    val filtered = if (chainFilter == "Todos") CinesData.OFFERS else CinesData.OFFERS.filter { it.chain == chainFilter }
    // Ofertas de hoy: las del día de la semana van primero, luego las vigentes siempre
    val today = LocalDate.now()
    val todayName = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("es", "MX"))
    val todayOffers = filtered
        .filter { o -> o.days.isEmpty() || o.days.contains(today.dayOfWeek) }
        .sortedWith(compareBy({ it.days.isEmpty() }, { it.title }))
    val otherOffers = filtered
        .filter { o -> o.days.isNotEmpty() && !o.days.contains(today.dayOfWeek) }
        .sortedBy { it.days.first().value }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Text("Ofertas generales, verificar vigencia y condiciones en taquilla o en la página oficial. Los precios varían por cine y formato.", fontSize = 13.sp, color = Color(0xFFC2A6B8))
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todos", "Cinépolis", "Cinemex").forEach { f ->
                FilterChip(selected = chainFilter == f, onClick = { onChainChange(f) }, label = { Text(f) })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(
                    "Ofertas de hoy · ${todayName.replaceFirstChar { it.uppercase() }}",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF)
                )
            }
            if (todayOffers.isEmpty()) {
                item { Text("Hoy no hay ofertas de día para esta cadena.", fontSize = 14.sp, color = Color(0xFFC2A6B8)) }
            }
            items(todayOffers) { o ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1218))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(o.chain, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = chainColor(o.chain))
                            Box(modifier = Modifier.background(Color(0xFFFFD54F), RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 3.dp)) {
                                Text("HOY", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0A050C))
                            }
                        }
                        Text(o.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                        Text(o.detail, fontSize = 14.sp, color = Color(0xFFE8E8FF))
                        Text(o.validity, fontSize = 12.sp, color = Color(0xFFC2A6B8), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (otherOffers.isNotEmpty()) {
                item {
                    Text(
                        "Otras ofertas de la semana",
                        fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF)
                    )
                }
            }
            items(otherOffers) { o ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1218))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(o.chain, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = chainColor(o.chain))
                        Text(o.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                        Text(o.detail, fontSize = 14.sp, color = Color(0xFFE8E8FF))
                        Text(o.validity, fontSize = 12.sp, color = Color(0xFFC2A6B8), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = { openUrl(context, CinesData.CINEMEX_MERIDA_URL) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Cartelera Cinemex Mérida") }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { openUrl(context, CinesData.CINEPOLIS_MERIDA_URL) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Cartelera Cinépolis Mérida") }
    }
}
