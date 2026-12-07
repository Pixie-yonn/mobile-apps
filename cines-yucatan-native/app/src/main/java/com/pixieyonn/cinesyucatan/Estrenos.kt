package com.pixieyonn.cinesyucatan

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.json.JSONObject

// Estreno en cartelera en México (TMDB /movie/now_playing, región MX)
data class Estreno(
    val id: Int,
    val title: String,
    val releaseDate: String,
    val overview: String,
    val genreNames: List<String>,
    val voteAverage: Double,
    val posterPath: String
)

fun fetchEstrenos(onResult: (List<Estreno>) -> Unit) {
    Thread {
        try {
            val url = URL("https://api.themoviedb.org/3/movie/now_playing?api_key=$TMDB_API_KEY&language=es-MX&region=MX&page=1")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            val arr = JSONObject(conn.inputStream.bufferedReader().readText()).optJSONArray("results")
            val list = mutableListOf<Estreno>()
            for (i in 0 until (arr?.length() ?: 0)) {
                val o = arr.getJSONObject(i)
                val poster = o.optString("poster_path")
                if (poster.isBlank()) continue
                val genreIds = o.optJSONArray("genre_ids")
                val genreNames = mutableListOf<String>()
                for (j in 0 until (genreIds?.length() ?: 0)) {
                    TMDB_GENRES[genreIds.getInt(j)]?.let { genreNames.add(it) }
                }
                list.add(
                    Estreno(
                        id = o.optInt("id"),
                        title = o.optString("title"),
                        releaseDate = o.optString("release_date"),
                        overview = o.optString("overview"),
                        genreNames = genreNames,
                        voteAverage = o.optDouble("vote_average"),
                        posterPath = poster
                    )
                )
            }
            val sorted = list.sortedByDescending { it.releaseDate }.take(14)
            Handler(Looper.getMainLooper()).post { onResult(sorted) }
        } catch (e: Exception) {
            Handler(Looper.getMainLooper()).post { onResult(emptyList()) }
        }
    }.start()
}

fun formatEstrenoDate(raw: String): String {
    return try {
        val d = LocalDate.parse(raw)
        d.format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale("es", "MX")))
    } catch (e: Exception) {
        raw
    }
}

@Composable
fun RemotePosterImage(url: String, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(url) {
        Thread {
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                val bmp = BitmapFactory.decodeStream(conn.inputStream)
                Handler(Looper.getMainLooper()).post { bitmap = bmp }
            } catch (e: Exception) {
            }
        }.start()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = null,
            modifier = modifier.clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF1C1218)),
            contentAlignment = Alignment.Center
        ) {
            Text("Cargando…", fontSize = 12.sp, color = Color(0xFFC2A6B8))
        }
    }
}

@Composable
fun EstrenosTab() {
    var estrenos by remember { mutableStateOf<List<Estreno>?>(null) }
    var detail by remember { mutableStateOf<Estreno?>(null) }
    LaunchedEffect(Unit) {
        fetchEstrenos { estrenos = it }
    }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Text(
            "Películas que están llegando al cine en México, con su póster y fecha de estreno.",
            fontSize = 13.sp, color = Color(0xFFC2A6B8)
        )
        Spacer(modifier = Modifier.height(10.dp))
        when {
            estrenos == null -> {
                Text("Buscando estrenos…", fontSize = 14.sp, color = Color(0xFFC2A6B8))
            }
            estrenos!!.isEmpty() -> {
                Text("No pude cargar los estrenos. Revisa tu internet y vuelve a abrir la pestaña.", fontSize = 14.sp, color = Color(0xFFC2A6B8))
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item(span = { GridItemSpan(2) }) {
                        Text("Estrenos · ${estrenos!!.size}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                    }
                    items(estrenos!!, key = { it.id }) { e ->
                        Column(modifier = Modifier.clickable { detail = e }) {
                            RemotePosterImage(
                                url = "https://image.tmdb.org/t/p/w342${e.posterPath}",
                                modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(e.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF), maxLines = 2)
                            Text(formatEstrenoDate(e.releaseDate), fontSize = 12.sp, color = Color(0xFFC2A6B8))
                        }
                    }
                }
            }
        }
    }
    val current = detail
    if (current != null) {
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text(current.title) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RemotePosterImage(
                        url = "https://image.tmdb.org/t/p/w500${current.posterPath}",
                        modifier = Modifier.fillMaxWidth().height(300.dp)
                    )
                    Text("Estreno: ${formatEstrenoDate(current.releaseDate)}", fontSize = 14.sp, color = Color(0xFFE8E8FF), fontWeight = FontWeight.SemiBold)
                    if (current.genreNames.isNotEmpty()) {
                        Text(current.genreNames.joinToString(" · "), fontSize = 13.sp, color = PinkMauve, fontWeight = FontWeight.Bold)
                    }
                    if (current.voteAverage > 0) {
                        Text("Calificación en TMDB: ${"%.1f".format(current.voteAverage)}/10", fontSize = 14.sp, color = Color(0xFFE8E8FF))
                    }
                    if (current.overview.isNotBlank()) {
                        Text("Sinopsis", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                        Text(current.overview, fontSize = 14.sp, color = Color(0xFFE8E8FF))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detail = null }) { Text("Cerrar") }
            }
        )
    }
}
