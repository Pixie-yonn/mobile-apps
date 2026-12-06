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
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.pixieyonn.cinesyucatan.data.CinesData
import com.pixieyonn.cinesyucatan.data.Cinema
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

@Composable
fun CinesApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<Cinema?>(null) }
    var offerChain by remember { mutableStateOf("Todos") }
    val tabs = listOf("Mapa", "Cines", "Ofertas")

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A050C))) {
        Column(modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 8.dp)) {
            Text("Cines Yucatán", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFF5F5FF))
            Text("Mérida · 15 cines", fontSize = 14.sp, color = Color(0xFFC2A6B8))
        }
        TabRow(selectedTabIndex = tab, containerColor = Color(0xFF1C1218), contentColor = PinkMauve) {
            tabs.forEachIndexed { i, title ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title, fontWeight = FontWeight.Bold) })
            }
        }
        when (tab) {
            0 -> MapTab(onCinemaClick = { selected = it })
            1 -> CinesTab(onCinemaClick = { selected = it })
            2 -> OfertasTab(chainFilter = offerChain, onChainChange = { offerChain = it })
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
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Para ver qué película quieres ver, sus horarios y comprar tus boletos, la app te lleva a la página oficial de ese cine.", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
fun MapTab(onCinemaClick: (Cinema) -> Unit) {
    val context = LocalContext.current
    // El mapa queda fijo arriba, fuera de cualquier scroll, para que osmdroid
    // reciba todos los gestos (mover arriba/abajo, zoom). Solo la lista hace scroll.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Toca un pin para ver el cine. Toca un cine de la lista para ver su cartelera y comprar boletos.",
            fontSize = 13.sp,
            color = Color(0xFFC2A6B8)
        )
        OsmdroidMap(onCinemaClick = onCinemaClick)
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
                onClick = { onCinemaClick(CinesData.CINEMAS[0]) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Ver cartelera", maxLines = 1)
            }
        }
        Text("Cines en Mérida", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(CinesData.CINEMAS) { c ->
                CinemaRow(c = c, onClick = { onCinemaClick(c) })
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
fun OsmdroidMap(onCinemaClick: (Cinema) -> Unit) {
    val context = LocalContext.current
    val click by rememberUpdatedState(onCinemaClick)
    val mapView = remember {
        Configuration.getInstance().load(
            context,
            context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = "CinesYucatan/1.7"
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(380.dp)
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
fun CinesTab(onCinemaClick: (Cinema) -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Todos") }
    val filtered = CinesData.CINEMAS.filter { c ->
        (filter == "Todos" || c.chain == filter) &&
            (query.isBlank() || c.name.contains(query, ignoreCase = true) || c.address.contains(query, ignoreCase = true))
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
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text("${filtered.size} cines", fontWeight = FontWeight.Bold, color = Color(0xFFC2A6B8))
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered) { c ->
                CinemaRow(c = c, onClick = { onCinemaClick(c) })
            }
        }
    }
}

@Composable
fun CinemaRow(c: Cinema, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1218)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(c.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF), modifier = Modifier.fillMaxWidth())
            Box(modifier = Modifier.background(chainColor(c.chain), RoundedCornerShape(999.dp)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                Text(c.chain, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0A050C))
            }
            Text(c.address, fontSize = 13.sp, color = Color(0xFFC2A6B8))
            Text("${c.screens} salas · Toca para ver cartelera y comprar boletos", fontSize = 12.sp, color = PinkMauve, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun OfertasTab(chainFilter: String, onChainChange: (String) -> Unit) {
    val context = LocalContext.current
    val filtered = if (chainFilter == "Todos") CinesData.OFFERS else CinesData.OFFERS.filter { it.chain == chainFilter }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Text("Ofertas generales, verificar vigencia y condiciones en taquilla o en la página oficial. Los precios varían por cine y formato.", fontSize = 13.sp, color = Color(0xFFC2A6B8))
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todos", "Cinépolis", "Cinemex").forEach { f ->
                FilterChip(selected = chainFilter == f, onClick = { onChainChange(f) }, label = { Text(f) })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered) { o ->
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
