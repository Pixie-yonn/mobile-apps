package com.pixieyonn.cinesyucatan

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.pixieyonn.cinesyucatan.data.MovieEntry
import com.pixieyonn.cinesyucatan.data.deletePoster
import com.pixieyonn.cinesyucatan.data.postersDir
import java.io.File
import java.util.UUID

fun decodeSampledBitmap(path: String, maxDim: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / sample > maxDim) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (e: Exception) {
        null
    }
}

@Composable
fun PosterImage(fileName: String?, modifier: Modifier, contentScale: ContentScale = ContentScale.Crop) {
    val context = LocalContext.current
    val bitmap = remember(fileName) {
        if (fileName.isNullOrBlank()) null
        else {
            val f = File(postersDir(context), fileName)
            if (!f.exists()) null else decodeSampledBitmap(f.path, 1024)
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Póster de la película",
            modifier = modifier.clip(RoundedCornerShape(12.dp)),
            contentScale = contentScale
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFF2A1A24), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("Sin foto", fontSize = 11.sp, color = Color(0xFFC2A6B8))
        }
    }
}

// Agrupa películas por su primer género (o "Sin género"), en orden alfabético
fun groupByGenre(movies: List<MovieEntry>): List<Pair<String, List<MovieEntry>>> {
    return movies.groupBy { it.genres.firstOrNull() ?: "Sin género" }
        .toList()
        .sortedBy { it.first }
}

// Color del marco según la rareza de la carta
fun rarityColor(rarity: String): Color {
    return when (rarity) {
        "Legendaria" -> Color(0xFFFFD54F)
        "Épica" -> Color(0xFFBA68C8)
        "Rara" -> Color(0xFF4FC3F7)
        else -> Color(0xFF9E9E9E)
    }
}

// Compartir una película por WhatsApp como texto, con el nombre de la app
fun shareMovieWhatsApp(context: Context, movie: MovieEntry) {
    val lines = mutableListOf<String>()
    lines.add("🎬 ${movie.title}" + if (movie.year.isNotBlank()) " (${movie.year})" else "")
    if (movie.genres.isNotEmpty()) lines.add(movie.genres.joinToString(" · "))
    if (movie.rarity.isNotBlank()) {
        lines.add("Rareza: ${movie.rarity}" + if (movie.shiny) " ✦ Brillante" else "")
    }
    if (movie.overview.isNotBlank()) lines.add("Sinopsis: ${movie.overview}")
    lines.add("La coleccioné en Cines Yucatán")
    val text = lines.joinToString("\n")
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        setPackage("com.whatsapp")
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(Intent.createChooser(fallback, "Compartir"))
        } catch (e2: Exception) {
        }
    }
}

// Celda de la colección: solo el póster, con marco de color por rareza
// y etiqueta; dorado si salió brillante. Se encoge un poco al tocarla
// y las brillantes tienen un brillo dorado suave.
@Composable
fun PosterCell(movie: MovieEntry, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(150), label = "posterPress"
    )
    val glowTransition = rememberInfiniteTransition(label = "shinyGlow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.55f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "shinyGlowAlpha"
    )
    val frameColor = when {
        movie.shiny -> Color(0xFFFFD54F).copy(alpha = glowAlpha)
        else -> rarityColor(movie.rarity)
    }
    Box(
        modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(12.dp))
            .border(3.dp, frameColor, RoundedCornerShape(12.dp))
            .clickable(interactionSource = interactionSource, indication = null) { onClick() }
    ) {
        PosterImage(fileName = movie.posterFile, modifier = Modifier.fillMaxSize())
        if (movie.rarity.isNotBlank() || movie.shiny) {
            Box(
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    .background(Color(0xCC0A050C), RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    if (movie.shiny) "✦ ${movie.rarity.ifBlank { "Brillante" }}" else movie.rarity,
                    fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = frameColor
                )
            }
        }
    }
}

@Composable
fun AddMovieDialog(
    photoFile: File?,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var cinema by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar película") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nombre de la película") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = cinema,
                    onValueChange = { cinema = it },
                    label = { Text("Cine (opcional)") },
                    placeholder = { Text("Ej. Cinépolis Altabrisa") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text("Foto del póster", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                PosterImage(fileName = photoFile?.name, modifier = Modifier.fillMaxWidth().height(180.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onTakePhoto, modifier = Modifier.weight(1f)) {
                        Text("Tomar foto", maxLines = 1, fontSize = 13.sp)
                    }
                    OutlinedButton(onClick = onPickPhoto, modifier = Modifier.weight(1f)) {
                        Text("De galería", maxLines = 1, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = title.isNotBlank(), onClick = { onSave(title.trim(), cinema.trim()) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieDetailDialog(
    movie: MovieEntry,
    onUpdate: (MovieEntry) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    // Si la película no tiene sinopsis guardada (TMDB no tenía en español),
    // se busca sola al abrir la ficha y se guarda.
    var overviewLoading by remember(movie.id) { mutableStateOf(false) }
    LaunchedEffect(movie.id) {
        if (movie.overview.isBlank() || movie.rarity.isBlank()) {
            val needsOverview = movie.overview.isBlank()
            if (needsOverview) overviewLoading = true
            searchTmdb(movie.title) { list ->
                val first = list.firstOrNull()
                if (first != null && first.title.equals(movie.title, ignoreCase = true)) {
                    var updated = movie
                    if (updated.overview.isBlank() && first.overview.isNotBlank()) {
                        updated = updated.copy(overview = first.overview)
                    }
                    if (updated.rarity.isBlank()) {
                        updated = updated.copy(rarity = rarityFor(first.voteAverage, first.popularity))
                    }
                    if (updated != movie) onUpdate(updated)
                    if (updated.overview.isBlank()) {
                        fetchTmdbOverviewEn(first.id) { enOverview, _ ->
                            if (enOverview.isNotBlank()) onUpdate(updated.copy(overview = enOverview))
                            if (needsOverview) overviewLoading = false
                        }
                    } else if (needsOverview) overviewLoading = false
                } else if (needsOverview) overviewLoading = false
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(movie.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PosterImage(fileName = movie.posterFile, modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f), contentScale = ContentScale.Fit)
                if (movie.cinema.isNotBlank()) {
                    Text(movie.cinema, fontSize = 14.sp, color = Color(0xFFC2A6B8))
                }
                if (movie.year.isNotBlank()) {
                    Text("Año: ${movie.year}", fontSize = 14.sp, color = Color(0xFFE8E8FF), fontWeight = FontWeight.SemiBold)
                }
                if (movie.genres.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        movie.genres.forEach { g ->
                            Box(modifier = Modifier.background(Color(0xFF2A1A24), RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 3.dp)) {
                                Text(g, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = PinkMauve)
                            }
                        }
                    }
                }
                if (movie.rarity.isNotBlank()) {
                    Text("Rareza: ${movie.rarity}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = rarityColor(movie.rarity))
                }
                if (movie.shiny) {
                    Text("✦ Carta brillante", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F))
                }
                if (movie.overview.isNotBlank()) {
                    Text("Sinopsis", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                    Text(movie.overview, fontSize = 14.sp, color = Color(0xFFE8E8FF))
                } else if (overviewLoading) {
                    Text("Sinopsis", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                    Text("Buscando sinopsis…", fontSize = 14.sp, color = Color(0xFFC2A6B8))
                }
                if (movie.fact.isNotBlank()) {
                    Text("Dato curioso", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                    Text(movie.fact, fontSize = 14.sp, color = Color(0xFFE8E8FF))
                }
                OutlinedButton(
                    onClick = { shareMovieWhatsApp(context, movie) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Compartir por WhatsApp", maxLines = 1, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
        dismissButton = {
            TextButton(onClick = onDelete) { Text("Eliminar", color = Color(0xFFFF6B6B)) }
        }
    )
}

@Composable
fun PeliculasTab(movies: List<MovieEntry>, onMoviesChange: (List<MovieEntry>) -> Unit) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var showScan by remember { mutableStateOf(false) }
    var pendingScan by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<MovieEntry?>(null) }
    var newPhoto by remember { mutableStateOf<File?>(null) }
    var photoTarget by remember { mutableStateOf<String?>(null) }
    var pendingFile by remember { mutableStateOf<File?>(null) }
    var cameraHint by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var genreFilter by remember { mutableStateOf("Todos") }
    var duplicateTitle by remember { mutableStateOf<String?>(null) }

    fun isDuplicate(title: String) = movies.any { it.title.equals(title.trim(), ignoreCase = true) }

    fun onPhotoReady(file: File) {
        val target = photoTarget ?: return
        if (target == "NEW") {
            newPhoto?.delete()
            newPhoto = file
        } else {
            val old = movies.find { it.id == target } ?: return
            val updated = movies.map { if (it.id == target) it.copy(posterFile = file.name) else it }
            onMoviesChange(updated)
            detail = updated.find { it.id == target }
            if (old.posterFile != file.name) deletePoster(context, old.posterFile)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) pendingFile?.let { onPhotoReady(it) }
    }

    fun launchCamera() {
        val file = File(postersDir(context), "poster_${UUID.randomUUID()}.jpg")
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingFile = file
        takePictureLauncher.launch(uri)
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (pendingScan) {
                pendingScan = false
                showScan = true
            } else {
                launchCamera()
            }
        } else cameraHint = true
    }
    val pickImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val file = File(postersDir(context), "poster_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            onPhotoReady(file)
        } catch (e: Exception) {
        }
    }

    fun requestPhoto(target: String) {
        photoTarget = target
        cameraHint = false
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    fun pickPhoto(target: String) {
        photoTarget = target
        pickImageLauncher.launch("image/*")
    }

    if (showScan) {
        ScanPosterScreen(
            onMoviePicked = { entry ->
                if (isDuplicate(entry.title)) {
                    duplicateTitle = entry.title
                } else {
                    onMoviesChange(movies + entry)
                }
                showScan = false
            },
            onCancel = { showScan = false }
        )
    } else Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Text(
            "Tu colección de películas. Escanea un póster para agregarla con su portada oficial.",
            fontSize = 13.sp, color = Color(0xFFC2A6B8)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { newPhoto = null; showAdd = true },
                modifier = Modifier.weight(1f)
            ) { Text("Agregar película", maxLines = 1, fontSize = 13.sp) }
            OutlinedButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (granted) showScan = true
                    else {
                        pendingScan = true
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Escanear póster", maxLines = 1, fontSize = 13.sp) }
        }
        if (cameraHint) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Sin permiso de cámara. Puedes elegir la foto de la galería.", fontSize = 13.sp, color = Color(0xFFFFD54F))
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Buscar en mi colección…") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todos").plus(movies.flatMap { it.genres }.distinct().sorted()).forEach { g ->
                FilterChip(selected = genreFilter == g, onClick = { genreFilter = g }, label = { Text(g) })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            val filtered = movies.filter { m ->
                (query.isBlank() || m.title.contains(query, ignoreCase = true)) &&
                    (genreFilter == "Todos" || m.genres.contains(genreFilter))
            }.sortedByDescending { it.addedAt }
            if (movies.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Text(
                        "Aún no tienes películas. Agrega la primera con su póster.",
                        fontSize = 14.sp, color = Color(0xFFC2A6B8)
                    )
                }
            } else if (filtered.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Text(
                        "No encontré películas con ese filtro.",
                        fontSize = 14.sp, color = Color(0xFFC2A6B8)
                    )
                }
            } else {
                item(span = { GridItemSpan(2) }) {
                    Text("Mi colección · ${movies.size}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                }
                groupByGenre(filtered).forEach { (genre, list) ->
                    item(span = { GridItemSpan(2) }) {
                        Text("$genre · ${list.size}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PinkMauve)
                    }
                    items(list, key = { it.id }) { m ->
                        PosterCell(m, onClick = { detail = m })
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddMovieDialog(
            photoFile = newPhoto,
            onTakePhoto = { requestPhoto("NEW") },
            onPickPhoto = { pickPhoto("NEW") },
            onDismiss = { showAdd = false },
            onSave = { title, cinema ->
                if (isDuplicate(title)) {
                    duplicateTitle = title
                    showAdd = false
                } else {
                    val entry = MovieEntry(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        cinema = cinema,
                        posterFile = newPhoto?.name,
                        watched = false,
                        rating = 0,
                        note = "",
                        addedAt = System.currentTimeMillis(),
                        shiny = (0..9).random() == 0
                    )
                    onMoviesChange(movies + entry)
                    newPhoto = null
                    showAdd = false
                }
            }
        )
    }
    val currentDetail = detail
    if (currentDetail != null) {
        MovieDetailDialog(
            movie = currentDetail,
            onUpdate = { updated ->
                onMoviesChange(movies.map { if (it.id == updated.id) updated else it })
                detail = updated
            },
            onDelete = {
                deletePoster(context, currentDetail.posterFile)
                onMoviesChange(movies.filter { it.id != currentDetail.id })
                detail = null
            },
            onDismiss = { detail = null }
        )
    }
    val dup = duplicateTitle
    if (dup != null) {
        AlertDialog(
            onDismissRequest = { duplicateTitle = null },
            title = { Text("¡Ya la tienes!") },
            text = { Text("$dup ya está en tu colección.", fontSize = 14.sp, color = Color(0xFFE8E8FF)) },
            confirmButton = {
                TextButton(onClick = { duplicateTitle = null }) { Text("Cerrar") }
            }
        )
    }
}
