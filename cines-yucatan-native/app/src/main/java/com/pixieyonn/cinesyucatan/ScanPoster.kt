package com.pixieyonn.cinesyucatan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pixieyonn.cinesyucatan.data.MovieEntry
import com.pixieyonn.cinesyucatan.data.postersDir
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

// Llave gratuita de TMDB (v3 auth) para buscar pósters oficiales.
// Es una llave gratis y revocable; va dentro de la app porque el APK
// la necesita para llamar a TMDB directamente.
private const val TMDB_API_KEY = "e679d72949995523ed2ae61e3a4d5570"

data class TmdbMovie(
    val id: Int,
    val title: String,
    val year: String,
    val overview: String,
    val genreNames: List<String>,
    val voteAverage: Double,
    val popularity: Double,
    val posterPath: String
)

// Nombres en español de los géneros de TMDB (lista oficial de /genre/movie/list)
val TMDB_GENRES = mapOf(
    28 to "Acción", 12 to "Aventura", 16 to "Animación", 35 to "Comedia",
    80 to "Crimen", 99 to "Documental", 18 to "Drama", 10751 to "Familia",
    14 to "Fantasía", 36 to "Historia", 27 to "Terror", 10402 to "Música",
    9648 to "Misterio", 10749 to "Romance", 878 to "Ciencia ficción",
    10770 to "Película de TV", 53 to "Suspense", 10752 to "Bélica", 37 to "Western"
)

// Rareza de colección según calificación y popularidad en TMDB
fun rarityFor(voteAverage: Double, popularity: Double): String {
    return when {
        voteAverage >= 8.0 || popularity >= 200 -> "Legendaria"
        voteAverage >= 7.0 || popularity >= 80 -> "Épica"
        voteAverage >= 6.0 || popularity >= 30 -> "Rara"
        else -> "Común"
    }
}

fun searchTmdb(query: String, onResult: (List<TmdbMovie>) -> Unit) {
    Thread {
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL(
                "https://api.themoviedb.org/3/search/movie" +
                    "?api_key=$TMDB_API_KEY&language=es-MX&query=$encoded&page=1&include_adult=false"
            )
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            val text = conn.inputStream.bufferedReader().readText()
            val arr = JSONObject(text).optJSONArray("results")
            val list = mutableListOf<TmdbMovie>()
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
                    TmdbMovie(
                        id = o.optInt("id"),
                        title = o.optString("title"),
                        year = o.optString("release_date").take(4),
                        overview = o.optString("overview"),
                        genreNames = genreNames,
                        voteAverage = o.optDouble("vote_average"),
                        popularity = o.optDouble("popularity"),
                        posterPath = poster
                    )
                )
                if (list.size >= 5) break
            }
            Handler(Looper.getMainLooper()).post { onResult(list) }
        } catch (e: Exception) {
            Handler(Looper.getMainLooper()).post { onResult(emptyList()) }
        }
    }.start()
}

// Trae la sinopsis y la frase de una película en inglés, por su id de TMDB.
// Sirve para completar películas ya guardadas que no tenían sinopsis en español.
fun fetchTmdbOverviewEn(id: Int, onDone: (String, String) -> Unit) {
    Thread {
        var overview = ""
        var tagline = ""
        try {
            val url = URL("https://api.themoviedb.org/3/movie/$id?api_key=$TMDB_API_KEY&language=en-US")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            val obj = JSONObject(conn.inputStream.bufferedReader().readText())
            overview = obj.optString("overview").trim()
            tagline = obj.optString("tagline").trim()
        } catch (e: Exception) {
        }
        Handler(Looper.getMainLooper()).post { onDone(overview, tagline) }
    }.start()
}

fun downloadTmdbPoster(context: Context, posterPath: String, onDone: (File?) -> Unit) {
    Thread {
        try {
            val url = URL("https://image.tmdb.org/t/p/w500$posterPath")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            val file = File(postersDir(context), "poster_${UUID.randomUUID()}.jpg")
            conn.inputStream.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            Handler(Looper.getMainLooper()).post { onDone(file) }
        } catch (e: Exception) {
            Handler(Looper.getMainLooper()).post { onDone(null) }
        }
    }.start()
}

@Composable
fun TmdbThumb(posterPath: String, modifier: Modifier) {
    var bitmap by remember(posterPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(posterPath) {
        Thread {
            try {
                val url = URL("https://image.tmdb.org/t/p/w185$posterPath")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                val bmp = BitmapFactory.decodeStream(conn.inputStream)
                Handler(Looper.getMainLooper()).post { bitmap = bmp }
            } catch (e: Exception) {
            }
        }.start()
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Póster de la película",
            modifier = modifier.clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(modifier = modifier.background(Color(0xFF2A1A24), RoundedCornerShape(8.dp)))
    }
}

@Composable
fun ScanPosterScreen(
    onMoviePicked: (MovieEntry) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = context as ComponentActivity
    var detectedLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf(false) }
    var searchErrorText by remember { mutableStateOf("") }
    var searchSeq by remember { mutableStateOf(0) }
    var autoSearchDone by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadSeq by remember { mutableStateOf(0) }
    var results by remember { mutableStateOf<List<TmdbMovie>>(emptyList()) }
    var lastRun by remember { mutableStateOf(0L) }

    var scanStatus by remember { mutableStateOf("Preparando la cámara…") }

    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val previewView = remember { PreviewView(context) }

    fun pickResult(movie: TmdbMovie) {
        downloadSeq += 1
        val myDownloadSeq = downloadSeq
        downloading = true
        Handler(Looper.getMainLooper()).postDelayed({
            if (downloading && downloadSeq == myDownloadSeq) downloading = false
        }, 25000)
        Thread {
            // Sinopsis y dato curioso: la frase (tagline) oficial de la película.
            // Si TMDB no tiene sinopsis en español, se busca en inglés.
            var fact = ""
            var overview = movie.overview
            try {
                val url = URL("https://api.themoviedb.org/3/movie/${movie.id}?api_key=$TMDB_API_KEY&language=es-MX")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                val obj = JSONObject(conn.inputStream.bufferedReader().readText())
                fact = obj.optString("tagline").trim()
                if (overview.isBlank()) overview = obj.optString("overview").trim()
            } catch (e: Exception) {
            }
            if (overview.isBlank() || fact.isBlank()) {
                try {
                    val url = URL("https://api.themoviedb.org/3/movie/${movie.id}?api_key=$TMDB_API_KEY&language=en-US")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.connectTimeout = 10000
                    conn.readTimeout = 10000
                    val obj = JSONObject(conn.inputStream.bufferedReader().readText())
                    if (overview.isBlank()) overview = obj.optString("overview").trim()
                    if (fact.isBlank()) fact = obj.optString("tagline").trim()
                } catch (e: Exception) {
                }
            }
            if (fact.isBlank() && movie.voteAverage > 0) {
                fact = "Calificación en TMDB: ${"%.1f".format(movie.voteAverage)}/10"
            }
            downloadTmdbPoster(context, movie.posterPath) { file ->
                downloading = false
                if (file != null) {
                    onMoviePicked(
                        MovieEntry(
                            id = UUID.randomUUID().toString(),
                            title = movie.title,
                            cinema = "",
                            posterFile = file.name,
                            watched = false,
                            rating = 0,
                            note = "",
                            addedAt = System.currentTimeMillis(),
                            overview = overview,
                            year = movie.year,
                            genres = movie.genreNames,
                            fact = fact,
                            rarity = rarityFor(movie.voteAverage, movie.popularity),
                            shiny = (0..9).random() == 0
                        )
                    )
                }
            }
        }.start()
    }

    fun runSearch(q: String) {
        val clean = q.trim()
        if (clean.isEmpty()) return
        searchSeq += 1
        val mySeq = searchSeq
        searching = true
        searchError = false
        searchErrorText = ""
        results = emptyList()
        Handler(Looper.getMainLooper()).postDelayed({
            if (searching && searchSeq == mySeq) {
                searching = false
                searchError = true
                searchErrorText = "No pude conectar, revisa tu internet e inténtalo de nuevo."
            }
        }, 20000)
        searchTmdb(clean) { list ->
            if (searchSeq != mySeq) return@searchTmdb
            searching = false
            if (list.isEmpty()) {
                searchError = true
                searchErrorText = "No encontré el póster. Revisa el título o agrégala con foto manual."
            } else if (list.size == 1) {
                pickResult(list[0])
            } else {
                results = list
            }
        }
    }

    fun bestLine(lines: List<String>): String {
        return lines.maxWithOrNull(compareBy({ it.split(" ").size }, { it.length })) ?: ""
    }

    fun onLinesDetected(lines: List<String>) {
        val clean = lines.map { it.trim() }.filter { it.length >= 2 }.distinct().take(8)
        if (clean != detectedLines) detectedLines = clean
        if (clean.isNotEmpty() && !autoSearchDone && !searching && results.isEmpty()) {
            val sig = clean.joinToString("|")
            Handler(Looper.getMainLooper()).postDelayed({
                if (!autoSearchDone && !searching && results.isEmpty() && detectedLines.joinToString("|") == sig) {
                    autoSearchDone = true
                    runSearch(bestLine(detectedLines))
                }
            }, 1500)
        }
    }

    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
            {
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setTargetResolution(Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(
                        ContextCompat.getMainExecutor(context),
                        ImageAnalysis.Analyzer { proxy ->
                            val now = System.currentTimeMillis()
                            if (now - lastRun < 1200) {
                                proxy.close()
                                return@Analyzer
                            }
                            lastRun = now
                            val mediaImage = proxy.image
                            if (mediaImage == null) {
                                proxy.close()
                                return@Analyzer
                            }
                            val inputImage = InputImage.fromMediaImage(
                                mediaImage,
                                proxy.imageInfo.rotationDegrees
                            )
                            recognizer.process(inputImage)
                                .addOnSuccessListener { visionText ->
                                    val lines = visionText.textBlocks
                                        .flatMap { block -> block.lines }
                                        .map { it.text }
                                    scanStatus = if (lines.isEmpty()) "No veo texto, acércate más al título…" else ""
                                    onLinesDetected(lines)
                                }
                                .addOnFailureListener { e ->
                                    scanStatus = if ((e.message ?: "").contains("download", ignoreCase = true))
                                        "Descargando el lector de texto, espera un momento…"
                                    else
                                        "No se pudo leer el texto, sigue apuntando al póster…"
                                }
                                .addOnCompleteListener { proxy.close() }
                        }
                    )
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                } catch (e: Exception) {
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (e: Exception) {
            }
            recognizer.close()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Text("Escanear póster", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
        Text(
            "Apunta la cámara al título de la película. Toca el texto que sea el título y te busco su póster oficial.",
            fontSize = 13.sp, color = Color(0xFFC2A6B8)
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, PinkMauve, RoundedCornerShape(18.dp))
            ) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            }
            if (scanStatus.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(scanStatus, fontSize = 13.sp, color = Color(0xFFFFD54F), fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("O escribe el título…") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(
                enabled = query.isNotBlank() && !searching,
                onClick = { runSearch(query) }
            ) { Text("Buscar") }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (searching) {
            Text("Buscando póster…", fontSize = 14.sp, color = PinkMauve, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
        }
        if (downloading) {
            Text("Descargando póster…", fontSize = 14.sp, color = PinkMauve, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
        }
        if (searchError) {
            Text(
                searchErrorText,
                fontSize = 14.sp, color = Color(0xFFFFD54F)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (results.isNotEmpty()) {
                item {
                    Text("Elige el póster", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                }
                items(results) { movie ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { pickResult(movie) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1218))
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TmdbThumb(posterPath = movie.posterPath, modifier = Modifier.width(54.dp).height(81.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(movie.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                                if (movie.year.isNotBlank()) {
                                    Text(movie.year, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                                }
                                Text("Toca para usar este póster", fontSize = 12.sp, color = PinkMauve, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else if (detectedLines.isNotEmpty()) {
                item {
                    Text("Texto que veo en el póster", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                }
                items(detectedLines) { line ->
                    OutlinedButton(
                        onClick = {
                            query = line
                            runSearch(line)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(line, maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                item {
                    Text(
                        "Apunta al póster y espera un momento a que lea el título…",
                        fontSize = 14.sp, color = Color(0xFFC2A6B8)
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Cancelar")
        }
    }
}
