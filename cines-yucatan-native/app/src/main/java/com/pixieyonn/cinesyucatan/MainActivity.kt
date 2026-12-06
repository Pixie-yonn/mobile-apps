package com.pixieyonn.cinesyucatan

import android.util.Log
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import androidx.compose.ui.draw.clip
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
    var mapKey by remember { mutableIntStateOf(0) }
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Toca un pin para ver el cine. Toca un cine de la lista para ver su cartelera y comprar boletos.",
            fontSize = 13.sp,
            color = Color(0xFFC2A6B8)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .clip(shape)
                .border(1.5.dp, PinkMauve, shape)
        ) {
            key(mapKey) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.allowFileAccess = true
                            settings.allowFileAccessFromFileURLs = true
                            settings.allowUniversalAccessFromFileURLs = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode =
                                WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(
                                    consoleMessage: ConsoleMessage?
                                ): Boolean {
                                    Log.e(
                                        "MapWebView",
                                        "${consoleMessage?.message()} (${consoleMessage?.sourceId()}:${consoleMessage?.lineNumber()})"
                                    )
                                    return true
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    Log.e(
                                        "MapWebView",
                                        "Error cargando ${request?.url}: ${error?.description} (code=${error?.errorCode})"
                                    )
                                }

                                override fun onPageFinished(view: WebView, url: String) {
                                    super.onPageFinished(view, url)
                                    view.evaluateJavascript(
                                        "if (typeof map !== 'undefined') { map.invalidateSize(); }",
                                        null
                                    )
                                }
                            }

                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            loadUrl("file:///android_asset/map.html")
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { mapKey++ },
                modifier = Modifier.weight(1f)
            ) {
                Text("Recargar mapa", maxLines = 1)
            }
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
        }
        Text("Cines en Mérida", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
        CinesData.CINEMAS.forEach { c ->
            CinemaRow(c = c, onClick = { onCinemaClick(c) })
        }
        Button(onClick = { openUrl(context, "https://www.google.com/maps/search/?api=1&query=cines+Merida+Yucatan") }, modifier = Modifier.fillMaxWidth()) { Text("Ver todos en Google Maps") }
        Spacer(modifier = Modifier.height(16.dp))
        Text("Mapa: OpenStreetMap / CARTO. Si el mapa sale en blanco, revisa tu internet o toca Recargar mapa.", fontSize = 12.sp, color = Color(0xFFC2A6B8))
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
