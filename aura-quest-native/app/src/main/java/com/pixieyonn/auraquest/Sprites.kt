package com.pixieyonn.auraquest

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection

// ---------------------------------------------------------------------------
// Carga de sprites. Los PNG se generaron sobre fondo magenta #FF00FF porque
// el generador de imágenes no produce transparencia; aquí ese magenta se
// vuelve transparente (chroma key) al cargar cada sprite.
// Los tiles de suelo (pasto, camino) son cuadrados completos y no llevan key.
// ---------------------------------------------------------------------------
data class Sprites(
    val grass: ImageBitmap,
    val path: ImageBitmap,
    val dark: ImageBitmap,
    val tree: ImageBitmap,
    val rock: ImageBitmap,
    val house: ImageBitmap,
    val forge: ImageBitmap,
    val player: ImageBitmap,
    val npc: ImageBitmap,
    val slime: ImageBitmap,
    val bat: ImageBitmap,
    val skeleton: ImageBitmap,
    val bossSlime: ImageBitmap,
    val ore: ImageBitmap,
    val wood: ImageBitmap,
    val potion: ImageBitmap,
    val gem: ImageBitmap,
    val sword: ImageBitmap,
    val armor: ImageBitmap,
    val boots: ImageBitmap
)

private fun isMagenta(r: Int, g: Int, b: Int): Boolean = r > 200 && g < 90 && b > 200

fun loadSpriteBitmap(context: Context, resId: Int, chromaKey: Boolean): Bitmap {
    val raw = BitmapFactory.decodeResource(context.resources, resId)
        ?: throw IllegalStateException("No se pudo cargar el sprite $resId")
    val bmp = raw.copy(Bitmap.Config.ARGB_8888, true)
    if (chromaKey) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            if (isMagenta(r, g, b)) pixels[i] = 0
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }
    return bmp
}

@Composable
fun rememberSprites(): Sprites {
    val context = LocalContext.current
    return remember {
        Sprites(
            grass = loadSpriteBitmap(context, R.drawable.tile_grass, false).asImageBitmap(),
            path = loadSpriteBitmap(context, R.drawable.tile_path, false).asImageBitmap(),
            dark = loadSpriteBitmap(context, R.drawable.tile_dark, false).asImageBitmap(),
            tree = loadSpriteBitmap(context, R.drawable.tree, true).asImageBitmap(),
            rock = loadSpriteBitmap(context, R.drawable.rock, true).asImageBitmap(),
            house = loadSpriteBitmap(context, R.drawable.house, true).asImageBitmap(),
            forge = loadSpriteBitmap(context, R.drawable.forge, true).asImageBitmap(),
            player = loadSpriteBitmap(context, R.drawable.player, true).asImageBitmap(),
            npc = loadSpriteBitmap(context, R.drawable.npc_kikiki, true).asImageBitmap(),
            slime = loadSpriteBitmap(context, R.drawable.slime, true).asImageBitmap(),
            bat = loadSpriteBitmap(context, R.drawable.bat, true).asImageBitmap(),
            skeleton = loadSpriteBitmap(context, R.drawable.skeleton, true).asImageBitmap(),
            bossSlime = loadSpriteBitmap(context, R.drawable.boss_slime, true).asImageBitmap(),
            ore = loadSpriteBitmap(context, R.drawable.item_ore, true).asImageBitmap(),
            wood = loadSpriteBitmap(context, R.drawable.item_wood, true).asImageBitmap(),
            potion = loadSpriteBitmap(context, R.drawable.item_potion, true).asImageBitmap(),
            gem = loadSpriteBitmap(context, R.drawable.item_gem, true).asImageBitmap(),
            sword = loadSpriteBitmap(context, R.drawable.item_sword, true).asImageBitmap(),
            armor = loadSpriteBitmap(context, R.drawable.item_armor, true).asImageBitmap(),
            boots = loadSpriteBitmap(context, R.drawable.item_boots, true).asImageBitmap()
        )
    }
}

/** Sprite del ícono de un objeto de la mochila. */
fun Sprites.iconFor(item: ItemType): ImageBitmap = when (item) {
    ItemType.ORE -> ore
    ItemType.WOOD -> wood
    ItemType.POTION -> potion
    ItemType.GEM -> gem
}

/**
 * Fondo estático del mundo (pasto, camino, casa, forja, árboles) renderizado
 * una sola vez. Antes se redibujaban ~600 tiles con escalado en cada frame,
 * que es lo que trababa el juego. Las rocas no van aquí porque desaparecen
 * al picarlas y reaparecen.
 */
@Composable
fun rememberBackground(sprites: Sprites): ImageBitmap {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    return remember(sprites) {
        val bmp = ImageBitmap(WORLD_W.toInt(), WORLD_H.toInt())
        val canvas = Canvas(bmp)
        CanvasDrawScope().draw(density, layoutDirection, canvas, Size(WORLD_W, WORLD_H)) {
            for (ty in 0 until MAP_ROWS) {
                for (tx in 0 until MAP_COLS) {
                    val dst = Offset(tx * TILE, ty * TILE)
                    if (tx >= DARK_FOREST_MIN_X) drawTile(sprites.dark, dst)
                    else drawTile(sprites.grass, dst)
                    if (tx to ty in PATH_TILES) drawTile(sprites.path, dst)
                }
            }
            drawSpriteCentered(sprites.house, HOUSE_CENTER, 220f)
            drawSpriteCentered(sprites.forge, FORGE_CENTER, 120f)
            for ((tx, ty) in TREE_TILES) {
                drawSpriteCentered(
                    sprites.tree,
                    Offset(tx * TILE + TILE / 2f, ty * TILE + TILE / 2f),
                    104f
                )
            }
        }
        bmp
    }
}
