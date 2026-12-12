package com.pixieyonn.auraquest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AuraQuestGame()
            }
        }
    }
}

private fun Offset.coerceMagnitude(max: Float): Offset {
    val d = getDistance()
    return if (d <= max || d == 0f) this else this / d * max
}

@Composable
fun AuraQuestGame() {
    val context = LocalContext.current
    val game = remember { GameState(context).also { it.load() } }
    val sprites = rememberSprites()
    val background = rememberBackground(sprites)
    val textMeasurer = rememberTextMeasurer()

    var tick by remember { mutableStateOf(0L) }
    var hudTick by remember { mutableStateOf(0L) }
    var showInventory by remember { mutableStateOf(false) }
    var showNpc by remember { mutableStateOf(false) }
    var showForge by remember { mutableStateOf(false) }
    var viewportPx by remember { mutableStateOf(IntSize(1080, 1920)) }
    var knob by remember { mutableStateOf(Offset.Zero) }

    val density = LocalDensity.current
    val joyRadiusPx = with(density) { 62.dp.toPx() }
    val joyCenter = Offset(joyRadiusPx, joyRadiusPx)

    // Bucle del juego a 60 fps: tick solo se lee dentro del Canvas, así que
    // redibuja el mundo sin recomponer toda la pantalla en cada frame.
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                game.update(dt)
                tick++
            }
        }
    }
    // HUD y botones se actualizan 8 veces por segundo, no 60: basta para
    // barras, contadores y botones, y la pantalla deja de trabarse.
    LaunchedEffect(Unit) {
        while (true) {
            delay(125)
            hudTick++
        }
    }
    // Pausa mientras hay un diálogo abierto
    LaunchedEffect(showInventory, showNpc, showForge) {
        game.paused = showInventory || showNpc || showForge
    }
    // Guardar al salir
    DisposableEffect(Unit) {
        onDispose { game.save() }
    }

    // El HUD se lee para que se actualice 8 veces por segundo (hudTick).
    @Suppress("UNUSED_VARIABLE")
    val hud = hudTick

    val nearestRock = game.nearestRock()
    val nearestTree = game.nearestTree()
    val nearestEnemy = game.nearestEnemy()
    val nearNpc = game.nearNpc()
    val nearForge = game.nearForge()

    val hint = when {
        nearNpc -> "¡Kikiki quiere hablar! Toca 💬"
        nearForge -> "La forja: toca 🔨 para mejorar tu equipo"
        nearestEnemy != null -> when (nearestEnemy.type) {
            EnemyType.SLIME -> "¡Un slime! Toca ⚔️ para atacar"
            EnemyType.BAT -> "¡Un murciélago! Toca ⚔️ para atacar"
            EnemyType.SKELETON -> "¡Un esqueleto! Toca ⚔️ para atacar"
            EnemyType.BOSS -> "¡El Rey Slime! Toca ⚔️ para atacar"
        }
        nearestRock != null -> "Roca cerca: toca ⛏️ o la roca para picar"
        nearestTree != null -> "Árbol cerca: toca ⛏️ o el árbol para madera"
        else -> null
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B12))
            .onSizeChanged { viewportPx = it }
    ) {
        // Mundo
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { game.onTap(it, viewportPx) }
                }
        ) {
            // El tick solo se lee aquí: redibuja el Canvas sin recomponer el HUD.
            @Suppress("UNUSED_VARIABLE")
            val f = tick
            val cam = game.cameraOffset(viewportPx)
            game.draw(this, sprites, background, textMeasurer, cam, size)
        }

        // HUD superior: nivel, vida, XP y conteo rápido
        Column(Modifier.align(Alignment.TopStart).padding(12.dp)) {
            Text(
                "Nv ${game.level}  •  $PLAYER_NAME",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Box(
                Modifier
                    .width(200.dp)
                    .height(16.dp)
                    .background(Color(0x88000000), RoundedCornerShape(8.dp))
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth((game.hp.toFloat() / game.maxHp).coerceIn(0f, 1f))
                        .background(Color(0xFF66BB6A), RoundedCornerShape(8.dp))
                )
            }
            Text("HP ${game.hp}/${game.maxHp}", color = Color.White, fontSize = 11.sp)
            Box(
                Modifier
                    .width(200.dp)
                    .height(8.dp)
                    .background(Color(0x88000000), RoundedCornerShape(4.dp))
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth((game.xp.toFloat() / xpNeeded(game.level)).coerceIn(0f, 1f))
                        .background(Color(0xFFBA68C8), RoundedCornerShape(4.dp))
                )
            }
            Text(
                "XP ${game.xp}/${xpNeeded(game.level)}",
                color = Color.White,
                fontSize = 11.sp
            )
            Text(
                "⛏️ ${game.inv[ItemType.ORE]}   🪵 ${game.inv[ItemType.WOOD]}   " +
                    "🧪 ${game.inv[ItemType.POTION]}   💎 ${game.inv[ItemType.GEM]}",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            // Misión actual de Kikiki con su progreso
            Text(
                "📜 ${game.mission.nombre} (${game.missionProgress()}/${game.mission.goal})",
                color = Color(0xFFFFD54F),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Botón mochila
        Button(
            onClick = { showInventory = true },
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
        ) {
            Text("🎒 Mochila")
        }

        // Pista contextual
        if (hint != null) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(hint, color = Color(0xFFFFD54F), fontSize = 13.sp)
            }
        }

        // Joystick virtual (abajo a la izquierda)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 24.dp)
                .size(124.dp)
                .background(Color(0x55000000), CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { off ->
                            knob = (off - joyCenter).coerceMagnitude(joyRadiusPx)
                            game.moveVec = knob / joyRadiusPx
                        },
                        onDragEnd = {
                            knob = Offset.Zero
                            game.moveVec = Offset.Zero
                        },
                        onDragCancel = {
                            knob = Offset.Zero
                            game.moveVec = Offset.Zero
                        }
                    ) { _, dragAmount ->
                        knob = (knob + dragAmount).coerceMagnitude(joyRadiusPx)
                        game.moveVec = knob / joyRadiusPx
                    }
                }
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .align(Alignment.Center)
                    .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                    .background(Color(0xFFFFD54F), CircleShape)
            )
        }

        // Botones de acción (abajo a la derecha)
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (nearNpc) {
                Button(
                    onClick = { showNpc = true },
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E35B1))
                ) {
                    Text("💬", fontSize = 26.sp)
                }
            }
            if (nearForge) {
                Button(
                    onClick = { showForge = true },
                    modifier = Modifier
                        .size(64.dp)
                        .padding(top = 8.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF6C00))
                ) {
                    Text("🔨", fontSize = 26.sp)
                }
            }
            Button(
                onClick = { game.tryAttack() },
                enabled = nearestEnemy != null,
                modifier = Modifier
                    .size(64.dp)
                    .padding(top = 8.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
            ) {
                Text("⚔️", fontSize = 26.sp)
            }
            Button(
                onClick = {
                    if (nearestRock != null) game.tryMine() else game.tryChop()
                },
                enabled = nearestRock != null || nearestTree != null,
                modifier = Modifier
                    .size(64.dp)
                    .padding(top = 8.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8F00))
            ) {
                Text("⛏️", fontSize = 26.sp)
            }
        }
    }

    if (showInventory) {
        InventoryDialog(game = game, sprites = sprites, onClose = { showInventory = false })
    }
    if (showNpc) {
        NpcDialog(game = game, onClose = { showNpc = false })
    }
    if (showForge) {
        ForgeDialog(game = game, sprites = sprites, onClose = { showForge = false })
    }
}

@Composable
fun InventoryDialog(game: GameState, sprites: Sprites, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("🎒 Mochila") },
        text = {
            Column {
                Text("Toca una poción para usarla (+30 HP).", fontSize = 13.sp)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .height(280.dp)
                        .padding(top = 8.dp)
                ) {
                    items(ItemType.entries.toList()) { item ->
                        val count = game.inv[item] ?: 0
                        Column(
                            modifier = Modifier
                                .padding(4.dp)
                                .clickable(enabled = item == ItemType.POTION) {
                                    game.usePotion()
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                bitmap = sprites.iconFor(item),
                                contentDescription = item.nombre,
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                item.nombre,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text("x$count", fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Cerrar") }
        }
    )
}

@Composable
fun NpcDialog(game: GameState, onClose: () -> Unit) {
    val m = game.mission
    val progress = game.missionProgress()
    val complete = game.missionComplete()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(NPC_NAME) },
        text = {
            Column {
                Text(
                    "📜 Misión: ${m.nombre}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    m.descripcion,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    "Progreso: $progress/${m.goal}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    "Recompensa: +${m.xpReward} XP y " +
                        "+${itemCountText(m.itemReward, m.itemRewardCount)}",
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (complete) {
                    Text(
                        "¡Ya la tienes! Entrégamela cuando quieras.",
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        },
        confirmButton = {
            if (complete) {
                TextButton(onClick = { game.deliverMission() }) { Text("Entregar") }
            } else {
                TextButton(onClick = onClose) { Text("¡Voy por ella!") }
            }
        },
        dismissButton = if (complete) {
            { TextButton(onClick = onClose) { Text("Luego") } }
        } else {
            null
        }
    )
}

@Composable
fun ForgeDialog(game: GameState, sprites: Sprites, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("🔨 Forja") },
        text = {
            Column {
                Text(
                    "Mejora tu equipo gastando recursos.\n" +
                        "Tienes: ⛏️ ${game.inv[ItemType.ORE]}   " +
                        "🪵 ${game.inv[ItemType.WOOD]}   💎 ${game.inv[ItemType.GEM]}",
                    fontSize = 13.sp
                )
                for (type in UpgradeType.entries) {
                    val lvl = game.upgradeLevel(type)
                    val maxed = lvl >= type.maxLevel
                    Row(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val icon = when (type) {
                            UpgradeType.SWORD -> sprites.sword
                            UpgradeType.ARMOR -> sprites.armor
                            UpgradeType.BOOTS -> sprites.boots
                            UpgradeType.PICKAXE -> null
                        }
                        if (icon != null) {
                            Image(
                                bitmap = icon,
                                contentDescription = type.nombre,
                                modifier = Modifier.size(44.dp)
                            )
                        } else {
                            Text(
                                "⛏️",
                                fontSize = 30.sp,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(
                                "${type.nombre}  Nv $lvl/${type.maxLevel}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(type.descripcion, fontSize = 12.sp)
                            if (!maxed) {
                                val costText = type.costs[lvl].entries
                                    .joinToString(" + ") { (item, n) ->
                                        itemCountText(item, n)
                                    }
                                Text("Costo: $costText", fontSize = 12.sp)
                            } else {
                                Text(
                                    "¡Al máximo!",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Button(
                            onClick = { game.buyUpgrade(type) },
                            enabled = !maxed && game.canAfford(type.costs[lvl])
                        ) {
                            Text("Mejorar")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Cerrar") }
        }
    )
}
