package com.pixieyonn.auraquest

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

// ---------------------------------------------------------------------------
// Mundo (top-down, 1 tile = 64 px del mundo)
// ---------------------------------------------------------------------------
const val TILE = 64f
const val MAP_COLS = 44
const val MAP_ROWS = 26
val WORLD_W: Float = MAP_COLS * TILE
val WORLD_H: Float = MAP_ROWS * TILE

// Bosque Oscuro: la zona este del mapa (desde la columna 30) usa suelo
// oscuro y tiene más árboles y enemigos más fuertes.
const val DARK_FOREST_MIN_X = 30

// Camino de tierra: una fila horizontal, una columna vertical, el
// caminito frente a la casa, y el camino que entra al Bosque Oscuro
// (fila 11 hasta el este, columna 36 y fila 22 hasta el claro del jefe).
val PATH_TILES: Set<Pair<Int, Int>> = buildSet {
    for (x in 0 until MAP_COLS) add(x to 11)
    for (y in 0..11) add(14 to y)
    for (x in 2..9) add(x to 4)
    for (y in 11..22) add(36 to y)
    for (x in 30 until MAP_COLS) add(x to 22)
}

// Árboles (tile x, tile y). Colisionan y se pueden talar para madera.
// Los del este son el Bosque Oscuro, más denso.
val TREE_TILES: List<Pair<Int, Int>> = listOf(
    1 to 1, 10 to 1, 13 to 5, 20 to 2, 25 to 6, 2 to 8,
    28 to 10, 15 to 16, 5 to 17, 22 to 15, 11 to 8, 27 to 17, 18 to 10,
    30 to 2, 33 to 4, 36 to 1, 39 to 5, 42 to 2, 31 to 15,
    34 to 18, 38 to 24, 41 to 24, 43 to 10, 30 to 25, 35 to 25
)

// Rocas minables (tile x, tile y). 3 golpes -> mineral, reaparecen a los 30 s.
val ROCK_TILES: List<Pair<Int, Int>> = listOf(
    12 to 4, 6 to 7, 18 to 6, 24 to 13,
    9 to 14, 16 to 12, 27 to 4, 3 to 15,
    32 to 6, 38 to 14, 41 to 8, 33 to 21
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

// ---------------------------------------------------------------------------
// Enemigos
// ---------------------------------------------------------------------------
enum class EnemyType(
    val nombre: String,
    val maxHp: Int,
    val damage: Int,
    val chaseSpeed: Float,
    val wanderSpeed: Float,
    val aggroRange: Float,
    val touchDist: Float,
    val xp: Int,
    val respawnS: Float,
    val barColor: Long,
    val size: Float,
    val flies: Boolean
) {
    SLIME("Slime", 30, 8, 95f, 45f, 170f, 42f, 20, 20f, 0xFFE53935, 76f, false),
    BAT("Murciélago", 20, 6, 140f, 80f, 170f, 40f, 25, 20f, 0xFF7E57C2, 64f, true),
    SKELETON("Esqueleto", 50, 12, 70f, 35f, 170f, 46f, 35, 20f, 0xFFBDBDBD, 84f, false),
    BOSS("Rey Slime", 180, 20, 80f, 40f, 200f, 80f, 150, 90f, 0xFFFFD54F, 140f, false)
}

// Puntos donde aparecen los enemigos: 6 slimes, 4 murciélagos,
// 3 esqueletos y el Rey Slime en el claro del Bosque Oscuro.
val ENEMY_SPAWNS: List<Pair<EnemyType, Offset>> = listOf(
    EnemyType.SLIME to Offset(20.5f * TILE, 8.5f * TILE),
    EnemyType.SLIME to Offset(24.5f * TILE, 14.5f * TILE),
    EnemyType.SLIME to Offset(12.5f * TILE, 16.5f * TILE),
    EnemyType.SLIME to Offset(26.5f * TILE, 8.5f * TILE),
    EnemyType.SLIME to Offset(8.5f * TILE, 18.5f * TILE),
    EnemyType.SLIME to Offset(31.5f * TILE, 13.5f * TILE),
    EnemyType.BAT to Offset(33.5f * TILE, 5.5f * TILE),
    EnemyType.BAT to Offset(37.5f * TILE, 10.5f * TILE),
    EnemyType.BAT to Offset(31.5f * TILE, 19.5f * TILE),
    EnemyType.BAT to Offset(41.5f * TILE, 14.5f * TILE),
    EnemyType.SKELETON to Offset(35.5f * TILE, 8.5f * TILE),
    EnemyType.SKELETON to Offset(39.5f * TILE, 20.5f * TILE),
    EnemyType.SKELETON to Offset(32.5f * TILE, 23.5f * TILE),
    EnemyType.BOSS to Offset(40.5f * TILE, 18.5f * TILE)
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
const val ATTACK_RANGE = 95f
const val ATTACK_COOLDOWN = 0.5f
const val INTERACT_RANGE = 110f
const val ROCK_HITS = 3
const val ROCK_RESPAWN_S = 30f
const val TREE_COOLDOWN_S = 10f
const val POTION_HEAL = 30

fun xpNeeded(level: Int): Int = 40 + (level - 1) * 20
