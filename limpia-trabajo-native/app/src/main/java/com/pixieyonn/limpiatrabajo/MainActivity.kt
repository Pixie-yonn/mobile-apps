package com.pixieyonn.limpiatrabajo

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min

// ---------------------------------------------------------------------------
// Limpia Trabajo v1
// Reconoce las fotos de la tabla del trabajo por tres señales que se repiten
// aunque cambien los datos y el encuadre:
//   1. Etiquetas fijas de la tabla (OCR local con ML Kit, sin internet).
//   2. Bloques de celdas verdes / beige / azules.
//   3. Estructura de rejilla (muchas líneas rectas horizontales y verticales).
// Nada se borra solo: el usuario revisa la cuadrícula y Android pide su
// confirmación para mover lo seleccionado a la papelera.
// ---------------------------------------------------------------------------

private val Bg = Color(0xFF0B1410)
private val SurfaceCard = Color(0xFF14201A)
private val Green = Color(0xFF58C928)
private val GreenDark = Color(0xFF2E7D1B)
private val Beige = Color(0xFFE8D9A8)
private val Blue = Color(0xFF2FA8E0)
private val TextMain = Color(0xFFF2F7F0)
private val TextDim = Color(0xFFB9C9BC)
private val Danger = Color(0xFFE5484D)
private val Amber = Color(0xFFFFB224)

private val DEFAULT_LABELS = listOf(
    "PROVEEDOR", "FOLIO", "LINEA", "OPERADOR", "TRACTO", "PLACAS",
    "REMOLQUE", "PLACA", "DATOS GENERALES", "FECHA DESCARGA",
    "FECHA DE CARGA", "HORA DESCARGA", "ORIGEN", "CITA",
    "DETERMINATE", "NOMENCLATURA", "MARCHAMOS", "CARTA PORTE",
    "ID SALIDA", "FOLIO TARIMAS"
)

data class GalleryImage(
    val id: Long,
    val uri: Uri,
    val name: String,
    val dateMillis: Long,
    val bucket: String
)

data class Match(
    val image: GalleryImage,
    val score: Int,
    val secure: Boolean,
    val labelHits: List<String>,
    val selected: Boolean
)

data class ColorProfile(
    val green: Double,
    val beige: Double,
    val blue: Double,
    val red: Double,
    val structure: Double
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Bg,
                    surface = SurfaceCard,
                    primary = Green,
                    onPrimary = Color.Black,
                    onBackground = TextMain,
                    onSurface = TextMain
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
                    LimpiaTrabajoApp()
                }
            }
        }
    }
}

@Composable
fun LimpiaTrabajoApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var status by remember {
        mutableStateOf(
            "Perfil listo: tabla del trabajo. Si quieres, elige 3 a 5 ejemplos para afinarlo; " +
                "si no, escanea directo."
        )
    }
    var scanning by remember { mutableStateOf(false) }
    var calibrating by remember { mutableStateOf(false) }
    var scanned by remember { mutableStateOf(0) }
    var total by remember { mutableStateOf(0) }
    var keepLatest by remember { mutableStateOf(true) }
    var labels by remember { mutableStateOf(DEFAULT_LABELS) }
    var greenThreshold by remember { mutableStateOf(0.006) }
    var exampleCount by remember { mutableStateOf(0) }
    val results = remember { mutableStateListOf<Match>() }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var pendingTrash by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val secureCount = results.count { it.secure }
    val doubtfulCount = results.size - secureCount
    val selectedCount = results.count { it.selected }

    fun startScan() {
        if (scanning) return
        scanning = true
        scanned = 0
        total = 0
        results.clear()
        status = "Escaneando tu galería en el teléfono…"
        scanJob = scope.launch {
            try {
                val found = scanGallery(
                    context = context,
                    labels = labels,
                    greenThreshold = greenThreshold,
                    onProgress = { done, all, foundSoFar ->
                        scanned = done
                        total = all
                        status = "Revisadas $done de $all · encontradas $foundSoFar"
                    }
                )
                val newestId = found.maxByOrNull { it.image.dateMillis }?.image?.id
                results.clear()
                results.addAll(
                    found.map { m ->
                        m.copy(selected = m.secure && !(keepLatest && m.image.id == newestId))
                    }
                )
                status = when {
                    found.isEmpty() ->
                        "No encontré imágenes de ese formato. Prueba eligiendo ejemplos de tu galería."
                    else ->
                        "Listo: ${found.count { it.secure }} seguras y " +
                            "${found.count { !it.secure }} dudosas. Revisa y desmarca lo que quieras conservar."
                }
            } catch (e: CancellationException) {
                status = "Escaneo cancelado. Puedes volver a escanear cuando quieras."
                throw e
            } catch (e: Exception) {
                status = "Algo falló al escanear: ${e.message ?: "error desconocido"}"
            } finally {
                scanning = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        if (granted) {
            startScan()
        } else {
            status = "Necesito permiso para ver tus fotos y poder encontrar las del trabajo. " +
                "Sin ese permiso la app no puede revisar la galería."
        }
    }

    fun requestScan() {
        val needed = when {
            Build.VERSION.SDK_INT >= 34 -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        val already = needed.any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (already) startScan() else permissionLauncher.launch(needed)
    }

    val examplePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        calibrating = true
        status = "Aprendiendo de tus ${uris.size} ejemplos…"
        scope.launch {
            try {
                val learned = calibrateFromExamples(context, uris)
                exampleCount = uris.size
                if (learned.first.size >= 4) labels = learned.first
                greenThreshold = learned.second
                status = "Ejemplos listos: reconozco ${labels.size} etiquetas fijas de tu formato. " +
                    "Ahora escanea tu galería."
            } catch (e: Exception) {
                status = "No pude aprender de esos ejemplos (${e.message ?: "error"}). " +
                    "El perfil de la tabla sigue activo."
            } finally {
                calibrating = false
            }
        }
    }

    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingTrash.isNotEmpty()) {
            val gone = pendingTrash.toSet()
            results.removeAll { it.image.uri in gone }
            status = "${gone.size} imágenes movidas a la papelera. " +
                "Puedes recuperarlas desde la papelera de tu galería durante un tiempo."
            Toast.makeText(context, "Movidas a la papelera", Toast.LENGTH_SHORT).show()
        } else {
            status = "No se movió nada. Tu selección sigue igual."
        }
        pendingTrash = emptyList()
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(18.dp))
        Text("🧹 Limpia Trabajo", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextMain)
        Text(
            "Encuentra las fotos de tu tabla aunque cambien los datos. " +
                "Todo se analiza en tu teléfono, sin internet.",
            fontSize = 14.sp, color = TextDim
        )
        Spacer(Modifier.height(14.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Conservar la más reciente", color = TextMain, fontWeight = FontWeight.SemiBold)
                        Text(
                            "La última que encuentre queda desmarcada.",
                            color = TextDim, fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = keepLatest,
                        onCheckedChange = { keepLatest = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Green)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            examplePicker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        enabled = !scanning && !calibrating,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (exampleCount > 0) "Ejemplos ($exampleCount) ✓" else "Elegir ejemplos")
                    }
                    if (scanning) {
                        Button(
                            onClick = { scanJob?.cancel() },
                            colors = ButtonDefaults.buttonColors(containerColor = Danger),
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancelar", color = Color.White) }
                    } else {
                        Button(
                            onClick = { requestScan() },
                            enabled = !calibrating,
                            colors = ButtonDefaults.buttonColors(containerColor = Green),
                            modifier = Modifier.weight(1f)
                        ) { Text("Escanear galería", color = Color.Black, fontWeight = FontWeight.Bold) }
                    }
                }
                if (scanning || calibrating) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = {
                            if (total > 0) scanned.toFloat() / total.toFloat() else 0f
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = Green
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(status, color = TextDim, fontSize = 13.sp)
            }
        }

        if (results.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "🟢 $secureCount seguras · 🟡 $doubtfulCount dudosas",
                    color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        for (i in results.indices) {
                            if (results[i].secure) results[i] = results[i].copy(selected = true)
                        }
                    }) { Text("Seguras", fontSize = 12.sp) }
                    OutlinedButton(onClick = {
                        for (i in results.indices) results[i] = results[i].copy(selected = false)
                    }) { Text("Ninguna", fontSize = 12.sp) }
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(results, key = { it.image.id }) { match ->
                    MatchCard(match = match) {
                        val idx = results.indexOfFirst { it.image.id == match.image.id }
                        if (idx >= 0) results[idx] = results[idx].copy(selected = !results[idx].selected)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val uris = results.filter { it.selected }.map { it.image.uri }
                    if (uris.isEmpty()) return@Button
                    pendingTrash = uris
                    val pendingIntent = MediaStore.createTrashRequest(context.contentResolver, uris, true)
                    trashLauncher.launch(
                        IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    )
                },
                enabled = selectedCount > 0 && !scanning,
                colors = ButtonDefaults.buttonColors(containerColor = Danger),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    "Mover $selectedCount a la papelera",
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
            }
            Text(
                "Android te pedirá confirmar. Nada se borra de forma permanente en este paso.",
                color = TextDim, fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        } else {
            Spacer(Modifier.height(16.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("Cómo decide", color = Beige, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "🟢 Segura: coinciden varias etiquetas fijas (PROVEEDOR, FOLIO, LÍNEA…) " +
                            "con las celdas verdes y la estructura de la tabla.\n" +
                            "🟡 Dudosa: solo coincide una parte; tú decides si se va.\n" +
                            "Las dudosas nunca vienen marcadas.",
                        color = TextDim, fontSize = 13.sp
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                "v1.0 · Análisis 100% local",
                color = TextDim, fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
fun MatchCard(match: Match, onToggle: () -> Unit) {
    val context = LocalContext.current
    var thumb by remember(match.image.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(match.image.id) {
        thumb = withContext(Dispatchers.IO) { loadThumb(context, match.image.uri) }
    }
    val borderColor = when {
        match.selected -> Danger
        match.secure -> Green
        else -> Amber
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .clickable { onToggle() }
            .border(2.dp, borderColor, RoundedCornerShape(12.dp))
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
                    .background(Color(0xFF1C2A21))
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Imagen encontrada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .background(
                            if (match.secure) GreenDark else Color(0xFF7A5410),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        "${if (match.secure) "Segura" else "Dudosa"} ${match.score}%",
                        color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold
                    )
                }
                Checkbox(
                    checked = match.selected,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = Danger,
                        uncheckedColor = Color.White,
                        checkmarkColor = Color.White
                    ),
                    modifier = Modifier.align(Alignment.TopEnd).size(34.dp)
                )
            }
            Column(Modifier.padding(horizontal = 6.dp, vertical = 5.dp)) {
                Text(
                    SimpleDateFormat("d MMM yyyy", Locale("es", "MX"))
                        .format(Date(match.image.dateMillis)),
                    color = TextMain, fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${match.labelHits.size} etiquetas · ${match.image.bucket}",
                    color = TextDim, fontSize = 10.sp, maxLines = 1
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Escaneo
// ---------------------------------------------------------------------------

private suspend fun scanGallery(
    context: Context,
    labels: List<String>,
    greenThreshold: Double,
    onProgress: (Int, Int, Int) -> Unit
): List<Match> = withContext(Dispatchers.IO) {
    val images = queryGallery(context)
    val found = mutableListOf<Match>()
    var done = 0
    for (image in images) {
        ensureActive()
        done++
        val bitmap = decodeSampled(context, image.uri, 1100)
        if (bitmap != null) {
            try {
                val colors = analyzeColors(bitmap)
                val candidate = colors.green >= max(0.0035, greenThreshold * 0.55) ||
                    (colors.green >= 0.002 && colors.beige + colors.blue >= 0.012)
                if (candidate) {
                    val text = recognizeText(bitmap)
                    val hits = labelHits(text, labels)
                    val score = scoreMatch(hits.size, colors)
                    val secure = hits.size >= 4 && colors.green >= greenThreshold && score >= 68
                    val doubtful = !secure && (
                        (hits.size >= 2 && score >= 42) ||
                            hits.size >= 3 ||
                            (hits.size >= 1 && colors.green >= 0.02 && score >= 50)
                        )
                    if (secure || doubtful) {
                        found.add(
                            Match(
                                image = image,
                                score = score,
                                secure = secure,
                                labelHits = hits,
                                selected = false
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Una imagen dañada no debe tumbar todo el escaneo.
            } finally {
                bitmap.recycle()
            }
        }
        if (done % 8 == 0 || done == images.size) {
            withContext(Dispatchers.Main) { onProgress(done, images.size, found.size) }
        }
    }
    found.sortedWith(
        compareByDescending<Match> { it.secure }
            .thenByDescending { it.image.dateMillis }
    )
}

private fun queryGallery(context: Context): List<GalleryImage> {
    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.DATE_TAKEN,
        MediaStore.Images.Media.DATE_ADDED,
        MediaStore.Images.Media.BUCKET_DISPLAY_NAME
    )
    val selection = "${MediaStore.MediaColumns.IS_TRASHED} = 0"
    val sort = "${MediaStore.Images.Media.DATE_TAKEN} DESC"
    val out = mutableListOf<GalleryImage>()
    context.contentResolver.query(collection, projection, selection, null, sort)?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
        val takenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
        val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
        val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val taken = cursor.getLong(takenCol)
            val date = if (taken > 0) taken else cursor.getLong(addedCol) * 1000L
            out.add(
                GalleryImage(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id),
                    name = cursor.getString(nameCol) ?: "",
                    dateMillis = date,
                    bucket = cursor.getString(bucketCol) ?: "Galería"
                )
            )
        }
    }
    return out
}

private suspend fun calibrateFromExamples(
    context: Context,
    uris: List<Uri>
): Pair<List<String>, Double> = withContext(Dispatchers.IO) {
    val labelCounts = mutableMapOf<String, Int>()
    var minGreen = Double.MAX_VALUE
    for (uri in uris) {
        val bitmap = decodeSampled(context, uri, 1100) ?: continue
        try {
            val colors = analyzeColors(bitmap)
            if (colors.green > 0) minGreen = min(minGreen, colors.green)
            val hits = labelHits(recognizeText(bitmap), DEFAULT_LABELS)
            for (hit in hits) labelCounts[hit] = (labelCounts[hit] ?: 0) + 1
        } finally {
            bitmap.recycle()
        }
    }
    val needed = max(1, (uris.size + 1) / 2)
    val learned = DEFAULT_LABELS.filter { (labelCounts[it] ?: 0) >= needed }
    val threshold = if (minGreen == Double.MAX_VALUE) 0.006
    else (minGreen * 0.45).coerceIn(0.0035, 0.02)
    learned to threshold
}

// ---------------------------------------------------------------------------
// Señales: etiquetas, colores, estructura
// ---------------------------------------------------------------------------

private fun normalizeText(raw: String): String {
    val noAccents = Normalizer.normalize(raw.uppercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
    return " " + noAccents.replace(Regex("[^A-Z0-9]+"), " ").trim() + " "
}

private fun labelHits(ocrText: String, labels: List<String>): List<String> {
    val normalized = normalizeText(ocrText)
    return labels.filter { label -> normalized.contains(" ${normalizeText(label).trim()} ") }
}

private fun scoreMatch(hitCount: Int, colors: ColorProfile): Int {
    val labelScore = min(55, hitCount * 9)
    val greenScore = when {
        colors.green >= 0.03 -> 25
        colors.green >= 0.015 -> 21
        colors.green >= 0.008 -> 16
        colors.green >= 0.004 -> 10
        colors.green >= 0.002 -> 5
        else -> 0
    }
    var colorScore = 0
    if (colors.beige >= 0.008) colorScore += 4
    if (colors.blue >= 0.004) colorScore += 3
    if (colors.red >= 0.004) colorScore += 3
    val structureScore = (colors.structure * 10).toInt().coerceIn(0, 10)
    return min(100, labelScore + greenScore + colorScore + structureScore)
}

private fun analyzeColors(source: Bitmap): ColorProfile {
    val w = 220
    val h = max(1, (220f * source.height / source.width).toInt()).coerceAtMost(220)
    val small = Bitmap.createScaledBitmap(source, w, h, true)
    var green = 0
    var beige = 0
    var blue = 0
    var red = 0
    var hEdges = 0
    var vEdges = 0
    var edgeChecks = 0
    val pixels = IntArray(w * h)
    small.getPixels(pixels, 0, w, 0, 0, w, h)
    fun gray(p: Int): Int {
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        return (r * 30 + g * 59 + b * 11) / 100
    }
    for (y in 0 until h) {
        for (x in 0 until w) {
            val p = pixels[y * w + x]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            if (g > 100 && g > r * 1.22 && g > b * 1.12) green++
            if (r > 140 && g > 118 && b > 66 && r >= g && g >= b && r - b > 22) beige++
            if (b > 82 && b > r * 1.25 && b >= g * 0.95) blue++
            if (r > 130 && r > g * 1.55 && r > b * 1.55) red++
            if (x + 2 < w && y + 2 < h) {
                edgeChecks++
                if (kotlin.math.abs(gray(p) - gray(pixels[y * w + x + 2])) > 38) hEdges++
                if (kotlin.math.abs(gray(p) - gray(pixels[(y + 2) * w + x])) > 38) vEdges++
            }
        }
    }
    if (small !== source) small.recycle()
    val n = (w * h).toDouble()
    val structure = if (edgeChecks == 0) 0.0 else {
        val hr = hEdges.toDouble() / edgeChecks
        val vr = vEdges.toDouble() / edgeChecks
        // Una tabla tiene muchas líneas rectas en ambas direcciones.
        (min(hr, vr) / 0.09).coerceIn(0.0, 1.0)
    }
    return ColorProfile(
        green = green / n,
        beige = beige / n,
        blue = blue / n,
        red = red / n,
        structure = structure
    )
}

// ---------------------------------------------------------------------------
// Imagen y OCR
// ---------------------------------------------------------------------------

private val recognizer by lazy {
    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
}

private suspend fun recognizeText(bitmap: Bitmap): String =
    suspendCancellableCoroutine { cont ->
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result.text)
            }
            .addOnFailureListener { e ->
                if (cont.isActive) cont.resumeWithException(e)
            }
    }

private fun decodeSampled(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        var bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null
        // Respetar la orientación EXIF (fotos verticales del monitor).
        val rotation = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                when (ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (e: Exception) {
            0f
        }
        if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) {
                bitmap.recycle()
                bitmap = rotated
            }
        }
        bitmap
    } catch (e: Exception) {
        null
    }
}

private val thumbCache = LruCache<String, Bitmap>(120)

private fun loadThumb(context: Context, uri: Uri): Bitmap? {
    thumbCache.get(uri.toString())?.let { return it }
    val bmp = try {
        context.contentResolver.loadThumbnail(uri, Size(360, 360), null)
    } catch (e: Exception) {
        decodeSampled(context, uri, 360)
    }
    if (bmp != null) thumbCache.put(uri.toString(), bmp)
    return bmp
}
