package com.pixieyonn.cinesyucatan.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

// Colección personal de películas: pósters con su rareza,
// guardados en el teléfono.
data class MovieEntry(
    val id: String,
    val title: String,
    val cinema: String,
    val posterFile: String?,
    val watched: Boolean,
    val rating: Int,
    val note: String,
    val addedAt: Long,
    // Datos que trae TMDB al agregar la película (solo se muestran en el detalle)
    val overview: String = "",
    val year: String = "",
    val genres: List<String> = emptyList(),
    val fact: String = "",
    // Colección: rareza (Común, Rara, Épica, Legendaria) y si salió brillante
    val rarity: String = "",
    val shiny: Boolean = false
)

fun postersDir(context: Context): File {
    return File(context.filesDir, "posters").apply { mkdirs() }
}

private fun moviesFile(context: Context): File {
    return File(context.filesDir, "movies.json")
}

fun loadMovies(context: Context): List<MovieEntry> {
    return try {
        val file = moviesFile(context)
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText())
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val genreArr = o.optJSONArray("genres")
            val genreList = mutableListOf<String>()
            for (j in 0 until (genreArr?.length() ?: 0)) genreList.add(genreArr.getString(j))
            MovieEntry(
                id = o.optString("id"),
                title = o.optString("title"),
                cinema = o.optString("cinema"),
                posterFile = o.optString("poster").ifBlank { null },
                watched = o.optBoolean("watched"),
                rating = o.optInt("rating"),
                note = o.optString("note"),
                addedAt = o.optLong("addedAt"),
                overview = o.optString("overview"),
                year = o.optString("year"),
                genres = genreList,
                fact = o.optString("fact"),
                rarity = o.optString("rarity"),
                shiny = o.optBoolean("shiny")
            )
        }.filter { it.id.isNotBlank() && it.title.isNotBlank() }
    } catch (e: Exception) {
        emptyList()
    }
}

fun saveMovies(context: Context, movies: List<MovieEntry>) {
    try {
        val arr = JSONArray()
        movies.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("cinema", m.cinema)
                    put("poster", m.posterFile ?: "")
                    put("watched", m.watched)
                    put("rating", m.rating)
                    put("note", m.note)
                    put("addedAt", m.addedAt)
                    put("overview", m.overview)
                    put("year", m.year)
                    put("genres", JSONArray(m.genres))
                    put("fact", m.fact)
                    put("rarity", m.rarity)
                    put("shiny", m.shiny)
                }
            )
        }
        moviesFile(context).writeText(arr.toString())
    } catch (e: Exception) {
        // Si no se puede guardar, la lista en memoria sigue valiendo
    }
}

fun deletePoster(context: Context, fileName: String?) {
    try {
        if (fileName.isNullOrBlank()) return
        File(postersDir(context), fileName).delete()
    } catch (e: Exception) {
    }
}
