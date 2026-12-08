package com.pixieyonn.auraquest

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

// ---------------------------------------------------------------------------
// Mundo (top-down, 1 tile = 64 px del mundo)
// ---------------------------------------------------------------------------
const val TILE = 64f
const val MAP_COLS = 30
const val MAP_ROWS = 20
val WORLD_W: Float = MAP_COLS * TILE
val WORLD_H: Float = MAP_ROWS * TILE

// Camino de tierra: una fila horizontal, una columna vertical y el
// caminito frente a la casa.
val PATH_TILES: Set<Pair<Int, Int>> = buildSet {
    for (x in 0 until MAP_COLS) add(x to 11)
    for (y in 0..11) add(14 to y)
    for (x in 2..9) add(x to 4)
}

// Árboles (tile x, tile y). Colisionan y se pueden talar para madera.
val TREE_TILES: List<Pair<Int, Int>> = listOf(
    1 to 1, 10 to 1, 13 to 5, 20 to 2, 25 to 6, 2 to 8,
    28 to 10, 15 to 16, 5 to 17, 22 to 15, 11 to 8, 27 to 17, 18 to 10
)

// Rocas minables (tile x, tile y). 3 golpes -> mineral, reaparecen a los 30 s.
val ROCK_TILES: List<Pair<Int, Int>> = listOf(
    12 to 4, 6 to 7, 18 to 6, 24 to 13,
    9 to 14, 16 to 12, 27 to 4, 3 to 15
)

// Casa con techo rojo: ocupa los tiles (3..5, 2..3).
val HOUSE_RECT = Rect(3 * TILE, 2 * TILE, 6 * TILE, 4 * TILE)
val HOUSE_CENTER = Offset(4.5f * TILE, 3 * TILE)

// Horno / forja: tile (8, 2).
val FORGE_RECT = Rect(8 * TILE, 2 * TILE, 9 * TILE, 3 * TILE)
val FORGE_CENTER = Offset(8.5f * TILE, 2.5f * TILE)

// NPC "Kikiki" parado junto a la forja, sobre el caminito.
val NPC_POS = Offset(9.5f * TILE, 4.5f * TILE)
const val NPC_NAME = "Kikiki"

// Posición inicial del jugador.
val PLAYER_START = Offset(6.5f * TILE, 8.5f * TILE)
const val PLAYER_NAME = "Elorin"

// Puntos donde aparecen los slimes.
val SLIME_SPAWNS: List<Offset> = listOf(
    Offset(20.5f * TILE, 8.5f * TILE),
    Offset(24.5f * TILE, 14.5f * TILE),
    Offset(12.5f * TILE, 16.5f * TILE),
    Offset(26.5f * TILE, 8.5f * TILE),
    Offset(8.5f * TILE, 18.5f * TILE)
)

// ---------------------------------------------------------------------------
// Objetos de la mochila
// ---------------------------------------------------------------------------
enum class ItemType(val id: String, val nombre: String, val drawableRes: Int) {
    ORE("ore", "Mineral", R.drawable.item_ore),
    WOOD("wood", "Madera", R.drawable.item_wood),
    POTION("potion", "Poción", R.drawable.item_potion),
    GEM("gem", "Gema", R.drawable.item_gem)
}

// ---------------------------------------------------------------------------
// Reglas del juego
// ---------------------------------------------------------------------------
const val PLAYER_SPEED = 190f
const val PLAYER_RADIUS = 16f
const val SLIME_SPEED_CHASE = 95f
const val SLIME_SPEED_WANDER = 45f
const val SLIME_AGGRO_RANGE = 170f
const val SLIME_TOUCH_DAMAGE = 8
const val SLIME_MAX_HP = 30
const val ATTACK_RANGE = 95f
const val ATTACK_COOLDOWN = 0.5f
const val INTERACT_RANGE = 110f
const val ROCK_HITS = 3
const val ROCK_RESPAWN_S = 30f
const val TREE_COOLDOWN_S = 10f
const val SLIME_RESPAWN_S = 20f
const val SLIME_XP = 20
const val POTION_HEAL = 30

fun xpNeeded(level: Int): Int = 40 + (level - 1) * 20
