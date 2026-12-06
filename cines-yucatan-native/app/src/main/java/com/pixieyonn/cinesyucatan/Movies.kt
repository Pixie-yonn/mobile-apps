package com.pixieyonn.cinesyucatan

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
fun PosterImage(fileName: String?, modifier: Modifier) {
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
            contentScale = ContentScale.Crop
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

@Composable
fun MovieCard(movie: MovieEntry, onClick: () -> Unit, onToggleWatched: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1218)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PosterImage(fileName = movie.posterFile, modifier = Modifier.width(64.dp).height(96.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(movie.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                if (movie.cinema.isNotBlank()) {
                    Text(movie.cinema, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                }
                if (movie.genres.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        movie.genres.take(3).forEach { g ->
                            Box(modifier = Modifier.background(Color(0xFF2A1A24), RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 3.dp)) {
                                Text(g, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = PinkMauve)
                            }
                        }
                    }
                }
                if (movie.watched) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        (1..5).forEach { s ->
                            Text(
                                if (s <= movie.rating) "★" else "☆",
                                fontSize = 15.sp,
                                color = if (s <= movie.rating) Color(0xFFFFD54F) else Color(0xFFC2A6B8)
                            )
                        }
                    }
                    if (movie.note.isNotBlank()) {
                        Text(movie.note, fontSize = 13.sp, color = Color(0xFFE8E8FF), maxLines = 2)
                    }
                } else {
                    Text("Pendiente", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PinkMauve)
                    TextButton(
                        onClick = onToggleWatched,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Marcar como vista", color = PinkMauve, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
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

@Composable
fun MovieDetailDialog(
    movie: MovieEntry,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onUpdate: (MovieEntry) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var noteText by remember(movie.id) { mutableStateOf(movie.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(movie.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PosterImage(fileName = movie.posterFile, modifier = Modifier.fillMaxWidth().height(220.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onTakePhoto, modifier = Modifier.weight(1f)) {
                        Text("Tomar foto", maxLines = 1, fontSize = 13.sp)
                    }
                    OutlinedButton(onClick = onPickPhoto, modifier = Modifier.weight(1f)) {
                        Text("De galería", maxLines = 1, fontSize = 13.sp)
                    }
                }
                if (movie.cinema.isNotBlank()) {
                    Text(movie.cinema, fontSize = 14.sp, color = Color(0xFFC2A6B8))
                }
                if (movie.year.isNotBlank()) {
                    Text("Año: ${movie.year}", fontSize = 14.sp, color = Color(0xFFE8E8FF), fontWeight = FontWeight.SemiBold)
                }
                if (movie.genres.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        movie.genres.forEach { g ->
                            Box(modifier = Modifier.background(Color(0xFF2A1A24), RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 3.dp)) {
                                Text(g, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = PinkMauve)
                            }
                        }
                    }
                }
                if (movie.overview.isNotBlank()) {
                    Text("Sinopsis", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                    Text(movie.overview, fontSize = 14.sp, color = Color(0xFFE8E8FF))
                }
                if (movie.fact.isNotBlank()) {
                    Text("Dato interesante", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                    Text(movie.fact, fontSize = 14.sp, color = Color(0xFFE8E8FF))
                }
                Button(
                    onClick = { onUpdate(movie.copy(watched = !movie.watched)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (movie.watched) "Volver a pendientes" else "Ya la vi")
                }
                if (movie.watched) {
                    Text("Tu calificación", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFC2A6B8))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { s ->
                            TextButton(
                                onClick = { onUpdate(movie.copy(rating = s)) },
                                contentPadding = PaddingValues(4.dp)
                            ) {
                                Text(
                                    if (s <= movie.rating) "★" else "☆",
                                    fontSize = 28.sp,
                                    color = if (s <= movie.rating) Color(0xFFFFD54F) else Color(0xFFC2A6B8)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("¿Cómo estuvo?") },
                        placeholder = { Text("Escribe qué te pareció…") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onUpdate(movie.copy(note = noteText.trim())); onDismiss() }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Eliminar", color = Color(0xFFFF6B6B)) }
                TextButton(onClick = onDismiss) { Text("Cerrar") }
            }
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

    fun toggleWatched(m: MovieEntry) {
        onMoviesChange(movies.map { if (it.id == m.id) it.copy(watched = !it.watched) else it })
    }

    val pending = movies.filter { !it.watched }.sortedByDescending { it.addedAt }
    val watched = movies.filter { it.watched }.sortedByDescending { it.addedAt }

    if (showScan) {
        ScanPosterScreen(
            onMoviePicked = { entry ->
                onMoviesChange(movies + entry)
                showScan = false
            },
            onCancel = { showScan = false }
        )
    } else Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Text(
            "Guarda las películas que quieres ver con la foto del póster, y califica las que ya viste.",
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
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (movies.isEmpty()) {
                item {
                    Text(
                        "Aún no tienes películas. Agrega la primera con su foto del póster.",
                        fontSize = 14.sp, color = Color(0xFFC2A6B8)
                    )
                }
            }
            if (pending.isNotEmpty()) {
                item {
                    Text("Pendientes · ${pending.size}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                }
                groupByGenre(pending).forEach { (genre, list) ->
                    item {
                        Text("$genre · ${list.size}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PinkMauve)
                    }
                    items(list, key = { it.id }) { m ->
                        MovieCard(m, onClick = { detail = m }, onToggleWatched = { toggleWatched(m) })
                    }
                }
            }
            if (watched.isNotEmpty()) {
                item {
                    Text("Ya las vi · ${watched.size}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5FF))
                }
                groupByGenre(watched).forEach { (genre, list) ->
                    item {
                        Text("$genre · ${list.size}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PinkMauve)
                    }
                    items(list, key = { it.id }) { m ->
                        MovieCard(m, onClick = { detail = m }, onToggleWatched = { toggleWatched(m) })
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAdd) {
        AddMovieDialog(
            photoFile = newPhoto,
            onTakePhoto = { requestPhoto("NEW") },
            onPickPhoto = { pickPhoto("NEW") },
            onDismiss = { showAdd = false },
            onSave = { title, cinema ->
                val entry = MovieEntry(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    cinema = cinema,
                    posterFile = newPhoto?.name,
                    watched = false,
                    rating = 0,
                    note = "",
                    addedAt = System.currentTimeMillis()
                )
                onMoviesChange(movies + entry)
                newPhoto = null
                showAdd = false
            }
        )
    }
    val currentDetail = detail
    if (currentDetail != null) {
        MovieDetailDialog(
            movie = currentDetail,
            onTakePhoto = { requestPhoto(currentDetail.id) },
            onPickPhoto = { pickPhoto(currentDetail.id) },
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
}
