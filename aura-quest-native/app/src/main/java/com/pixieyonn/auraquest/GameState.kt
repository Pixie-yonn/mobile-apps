package com.pixieyonn.auraquest

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------
// Estado de cada cosa del mundo
// ---------------------------------------------------------------------------
class RockState(val tileX: Int, val tileY: Int) {
    var hitsLeft: Int = ROCK_HITS
    var alive: Boolean = true
    var respawnIn: Float = 0f
    val center: Offset
        get() = Offset(tileX * TILE + TILE / 2f, tileY * TILE + TILE / 2f)
}

class TreeState(val tileX: Int, val tileY: Int) {
    var cooldown: Float = 0f
    val center: Offset
        get() = Offset(tileX * TILE + TILE / 2f, tileY * TILE + TILE / 2f)
}

class SlimeState(val spawn: Offset) {
    var pos: Offset = spawn
    var hp: Int = SLIME_MAX_HP
    var alive: Boolean = true
    var respawnIn: Float = 0f
    var wanderTarget: Offset = spawn
    var wanderTimer: Float = 0f
    var attackCd: Float = 0f
}

class Particle(
    var pos: Offset,
    var vel: Offset,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

class FloatText(
    var pos: Offset,
    val text: String,
    var life: Float,
    val color: Color
)

// ---------------------------------------------------------------------------
// Estado del juego (lógica pura, sin Compose; la UI solo lee estos campos)
// ---------------------------------------------------------------------------
class GameState(context: Context) {
    private val prefs = context.getSharedPreferences("aura_quest", Context.MODE_PRIVATE)

    var time: Float = 0f
    var paused: Boolean = false

    // Jugador
    var playerPos: Offset = PLAYER_START
    var moveVec: Offset = Offset.Zero
    var hp: Int = 100
    var maxHp: Int = 100
    var level: Int = 1
    var xp: Int = 0
    val attack: Int get() = 8 + level * 2

    // Mochila
    val inv: MutableMap<ItemType, Int> = mutableMapOf(
        ItemType.ORE to 0,
        ItemType.WOOD to 0,
        ItemType.POTION to 1,
        ItemType.GEM to 0
    )

    val rocks: List<RockState> = ROCK_TILES.map { RockState(it.first, it.second) }
    val trees: List<TreeState> = TREE_TILES.map { TreeState(it.first, it.second) }
    val slimes: List<SlimeState> = SLIME_SPAWNS.map { SlimeState(it) }

    private val particles = mutableListOf<Particle>()
    private val floats = mutableListOf<FloatText>()

    // Nombres medidos una sola vez ("Elorin", "Kikiki", "Slime"): medir texto
    // en cada frame es caro y estos nunca cambian.
    private val nameLayouts = mutableMapOf<String, TextLayoutResult>()

    private var attackCd: Float = 0f
    private var timeSinceDamage: Float = 99f
    private var regenAcc: Float = 0f
    private var saveTimer: Float = 0f
    private var dirty: Boolean = false

    // ------------------------------------------------------------------
    // Persistencia
    // ------------------------------------------------------------------
    fun save() {
        prefs.edit()
            .putInt("ore", inv[ItemType.ORE] ?: 0)
            .putInt("wood", inv[ItemType.WOOD] ?: 0)
            .putInt("potion", inv[ItemType.POTION] ?: 0)
            .putInt("gem", inv[ItemType.GEM] ?: 0)
            .putInt("level", level)
            .putInt("xp", xp)
            .putInt("hp", hp)
            .putInt("maxHp", maxHp)
            .apply()
        dirty = false
    }

    fun load() {
        inv[ItemType.ORE] = prefs.getInt("ore", 0)
        inv[ItemType.WOOD] = prefs.getInt("wood", 0)
        inv[ItemType.POTION] = prefs.getInt("potion", 1)
        inv[ItemType.GEM] = prefs.getInt("gem", 0)
        level = prefs.getInt("level", 1).coerceAtLeast(1)
        xp = prefs.getInt("xp", 0)
        maxHp = prefs.getInt("maxHp", 100).coerceAtLeast(100)
        hp = prefs.getInt("hp", maxHp).coerceIn(1, maxHp)
    }

    // ------------------------------------------------------------------
    // Cámara (sigue al jugador, sin salirse del mundo)
    // ------------------------------------------------------------------
    fun cameraOffset(viewport: IntSize): Offset {
        val cx = (playerPos.x - viewport.width / 2f)
            .coerceIn(0f, max(0f, WORLD_W - viewport.width))
        val cy = (playerPos.y - viewport.height / 2f)
            .coerceIn(0f, max(0f, WORLD_H - viewport.height))
        return Offset(cx, cy)
    }

    // ------------------------------------------------------------------
    // Colisiones (AABB simple, el jugador es un círculo aproximado)
    // ------------------------------------------------------------------
    private fun collides(pos: Offset, radius: Float): Boolean {
        if (pos.x < radius || pos.x > WORLD_W - radius ||
            pos.y < radius || pos.y > WORLD_H - radius
        ) return true
        if (HOUSE_RECT.inflate(radius).contains(pos)) return true
        if (FORGE_RECT.inflate(radius).contains(pos)) return true
        val npcRect = Rect(
            NPC_POS.x - 15f, NPC_POS.y - 15f,
            NPC_POS.x + 15f, NPC_POS.y + 15f
        )
        if (npcRect.inflate(radius).contains(pos)) return true
        for (t in trees) {
            val r = Rect(
                t.center.x - 14f, t.center.y - 14f,
                t.center.x + 14f, t.center.y + 14f
            )
            if (r.inflate(radius).contains(pos)) return true
        }
        for (r in rocks) {
            if (!r.alive) continue
            val rect = Rect(
                r.center.x - 22f, r.center.y - 22f,
                r.center.x + 22f, r.center.y + 22f
            )
            if (rect.inflate(radius).contains(pos)) return true
        }
        return false
    }

    // ------------------------------------------------------------------
    // Bucle principal (lo llama la UI con withFrameNanos)
    // ------------------------------------------------------------------
    fun update(dt: Float) {
        if (paused) return
        time += dt
        attackCd = max(0f, attackCd - dt)
        timeSinceDamage += dt

        // Movimiento del jugador (con dead zone del joystick)
        val mv = if (moveVec.getDistance() < 0.15f) Offset.Zero else moveVec
        if (mv != Offset.Zero) {
            val step = mv * PLAYER_SPEED * dt
            val nx = playerPos + Offset(step.x, 0f)
            if (!collides(nx, PLAYER_RADIUS)) playerPos = nx
            val ny = playerPos + Offset(0f, step.y)
            if (!collides(ny, PLAYER_RADIUS)) playerPos = ny
        }

        // Regeneración lenta si lleva 6 s sin recibir daño
        if (timeSinceDamage > 6f && hp < maxHp) {
            regenAcc += dt * 2f
            if (regenAcc >= 1f) {
                regenAcc -= 1f
                hp = min(maxHp, hp + 1)
                dirty = true
            }
        }

        // Rocas: reaparición
        for (rock in rocks) {
            if (!rock.alive) {
                rock.respawnIn -= dt
                if (rock.respawnIn <= 0f) {
                    rock.alive = true
                    rock.hitsLeft = ROCK_HITS
                }
            }
        }
        // Árboles: enfriamiento de tala
        for (tree in trees) {
            if (tree.cooldown > 0f) tree.cooldown -= dt
        }

        // Slimes
        for (slime in slimes) {
            if (!slime.alive) {
                slime.respawnIn -= dt
                if (slime.respawnIn <= 0f) {
                    slime.alive = true
                    slime.hp = SLIME_MAX_HP
                    slime.pos = slime.spawn
                }
                continue
            }
            slime.attackCd = max(0f, slime.attackCd - dt)
            val d = (playerPos - slime.pos).getDistance()
            if (d < SLIME_AGGRO_RANGE) {
                moveSlimeToward(slime, playerPos, SLIME_SPEED_CHASE, dt)
            } else {
                slime.wanderTimer -= dt
                if (slime.wanderTimer <= 0f) {
                    val tx = (slime.spawn.x + Random.nextFloat() * 260f - 130f)
                        .coerceIn(40f, WORLD_W - 40f)
                    val ty = (slime.spawn.y + Random.nextFloat() * 260f - 130f)
                        .coerceIn(40f, WORLD_H - 40f)
                    slime.wanderTarget = Offset(tx, ty)
                    slime.wanderTimer = 2f + Random.nextFloat() * 2f
                }
                moveSlimeToward(slime, slime.wanderTarget, SLIME_SPEED_WANDER, dt)
            }
            // Contacto: el slime muerde
            if ((playerPos - slime.pos).getDistance() < 42f && slime.attackCd <= 0f) {
                slime.attackCd = 1f
                hp -= SLIME_TOUCH_DAMAGE
                timeSinceDamage = 0f
                addFloat(playerPos + Offset(0f, -44f), "-${SLIME_TOUCH_DAMAGE}", Color(0xFFFF5252))
                burst(playerPos, Color(0xFFFF5252), 8)
                dirty = true
                if (hp <= 0) {
                    hp = maxHp
                    playerPos = PLAYER_START
                    addFloat(playerPos + Offset(0f, -44f), "¡Te derrotaron! Reapareciste en casa.", Color(0xFFFFD54F))
                }
            }
        }

        // Partículas y textos flotantes
        val itP = particles.iterator()
        while (itP.hasNext()) {
            val p = itP.next()
            p.life -= dt
            p.pos += p.vel * dt
            if (p.life <= 0f) itP.remove()
        }
        val itF = floats.iterator()
        while (itF.hasNext()) {
            val f = itF.next()
            f.life -= dt
            f.pos += Offset(0f, -28f) * dt
            if (f.life <= 0f) itF.remove()
        }

        // Guardado periódico
        saveTimer += dt
        if (saveTimer >= 2f) {
            saveTimer = 0f
            if (dirty) save()
        }
    }

    private fun moveSlimeToward(slime: SlimeState, target: Offset, speed: Float, dt: Float) {
        val dir = target - slime.pos
        val dist = dir.getDistance()
        if (dist < 4f) return
        val step = dir / dist * speed * dt
        val nx = slime.pos + Offset(step.x, 0f)
        if (!collides(nx, 14f)) slime.pos = nx
        val ny = slime.pos + Offset(0f, step.y)
        if (!collides(ny, 14f)) slime.pos = ny
    }

    // ------------------------------------------------------------------
    // Acciones del jugador
    // ------------------------------------------------------------------
    fun nearestRock(): RockState? =
        rocks.filter { it.alive }
            .minByOrNull { (it.center - playerPos).getDistance() }
            ?.takeIf { (it.center - playerPos).getDistance() < INTERACT_RANGE }

    fun nearestTree(): TreeState? =
        trees.minByOrNull { (it.center - playerPos).getDistance() }
            ?.takeIf {
                (it.center - playerPos).getDistance() < INTERACT_RANGE && it.cooldown <= 0f
            }

    fun nearestSlime(): SlimeState? =
        slimes.filter { it.alive }
            .minByOrNull { (it.pos - playerPos).getDistance() }
            ?.takeIf { (it.pos - playerPos).getDistance() < ATTACK_RANGE }

    fun nearNpc(): Boolean = (NPC_POS - playerPos).getDistance() < 90f

    /** Picar la roca más cercana. Devuelve true si picó algo. */
    fun tryMine(): Boolean {
        val rock = nearestRock() ?: return false
        return mineRock(rock)
    }

    private fun mineRock(rock: RockState): Boolean {
        rock.hitsLeft--
        burst(rock.center, Color(0xFFFFD54F), 6)
        if (rock.hitsLeft > 0) {
            addFloat(rock.center + Offset(0f, -40f), "¡Clank!", Color(0xFFFFD54F))
            return true
        }
        val gained = Random.nextInt(1, 4)
        inv[ItemType.ORE] = (inv[ItemType.ORE] ?: 0) + gained
        var msg = "¡Conseguiste mineral! +$gained"
        if (Random.nextFloat() < 0.10f) {
            inv[ItemType.GEM] = (inv[ItemType.GEM] ?: 0) + 1
            msg += "  ¡Y una gema!"
        }
        addFloat(rock.center + Offset(0f, -40f), msg, Color(0xFFFFD54F))
        burst(rock.center, Color(0xFFFFD54F), 18)
        rock.alive = false
        rock.respawnIn = ROCK_RESPAWN_S
        dirty = true
        return true
    }

    /** Talar el árbol más cercano. Devuelve true si taló algo. */
    fun tryChop(): Boolean {
        val tree = nearestTree() ?: return false
        tree.cooldown = TREE_COOLDOWN_S
        inv[ItemType.WOOD] = (inv[ItemType.WOOD] ?: 0) + 2
        addFloat(tree.center + Offset(0f, -44f), "+2 madera", Color(0xFF81C784))
        burst(tree.center, Color(0xFF81C784), 10)
        dirty = true
        return true
    }

    /** Atacar al slime más cercano. Devuelve true si golpeó. */
    fun tryAttack(): Boolean {
        val slime = nearestSlime() ?: return false
        if (attackCd > 0f) return false
        return attackSlime(slime)
    }

    private fun attackSlime(slime: SlimeState): Boolean {
        attackCd = ATTACK_COOLDOWN
        slime.hp -= attack
        val dir = (slime.pos - playerPos)
        val dist = max(1f, dir.getDistance())
        slime.pos += dir / dist * 16f
        slime.pos = Offset(
            slime.pos.x.coerceIn(20f, WORLD_W - 20f),
            slime.pos.y.coerceIn(20f, WORLD_H - 20f)
        )
        addFloat(slime.pos + Offset(0f, -40f), "-$attack", Color(0xFFFFF176))
        burst(slime.pos, Color(0xFFFFF176), 8)
        if (slime.hp > 0) return true
        // Slime derrotado: XP + botín
        slime.alive = false
        slime.respawnIn = SLIME_RESPAWN_S
        xp += SLIME_XP
        addFloat(slime.pos + Offset(0f, -58f), "+$SLIME_XP XP", Color(0xFFCE93D8))
        if (Random.nextFloat() < 0.60f) inv[ItemType.ORE] = (inv[ItemType.ORE] ?: 0) + 1
        if (Random.nextFloat() < 0.25f) inv[ItemType.POTION] = (inv[ItemType.POTION] ?: 0) + 1
        if (Random.nextFloat() < 0.20f) inv[ItemType.GEM] = (inv[ItemType.GEM] ?: 0) + 1
        burst(slime.pos, Color(0xFF81C784), 16)
        checkLevelUp()
        dirty = true
        return true
    }

    private fun checkLevelUp() {
        while (xp >= xpNeeded(level)) {
            xp -= xpNeeded(level)
            level++
            maxHp += 20
            hp = maxHp
            addFloat(playerPos + Offset(0f, -56f), "¡Subiste al nivel $level!", Color(0xFFFFD54F))
            burst(playerPos, Color(0xFFFFD54F), 40)
        }
    }

    /** Usar una poción: +30 HP. Devuelve true si se usó. */
    fun usePotion(): Boolean {
        val count = inv[ItemType.POTION] ?: 0
        if (count <= 0 || hp >= maxHp) return false
        inv[ItemType.POTION] = count - 1
        hp = min(maxHp, hp + POTION_HEAL)
        addFloat(playerPos + Offset(0f, -44f), "+$POTION_HEAL HP", Color(0xFF81C784))
        burst(playerPos, Color(0xFF81C784), 12)
        dirty = true
        return true
    }

    /** Toque en el mapa: picar roca, talar árbol o atacar slime cercano. */
    fun onTap(screen: Offset, viewport: IntSize) {
        val world = screen + cameraOffset(viewport)
        val rock = rocks.filter { it.alive }
            .minByOrNull { (it.center - world).getDistance() }
            ?.takeIf {
                (it.center - world).getDistance() < 60f &&
                    (it.center - playerPos).getDistance() < INTERACT_RANGE
            }
        if (rock != null) {
            mineRock(rock)
            return
        }
        val tree = trees
            .minByOrNull { (it.center - world).getDistance() }
            ?.takeIf {
                (it.center - world).getDistance() < 60f &&
                    (it.center - playerPos).getDistance() < INTERACT_RANGE &&
                    it.cooldown <= 0f
            }
        if (tree != null) {
            tree.cooldown = TREE_COOLDOWN_S
            inv[ItemType.WOOD] = (inv[ItemType.WOOD] ?: 0) + 2
            addFloat(tree.center + Offset(0f, -44f), "+2 madera", Color(0xFF81C784))
            burst(tree.center, Color(0xFF81C784), 10)
            dirty = true
            return
        }
        val slime = slimes.filter { it.alive }
            .minByOrNull { (it.pos - world).getDistance() }
            ?.takeIf {
                (it.pos - world).getDistance() < 55f &&
                    (it.pos - playerPos).getDistance() < ATTACK_RANGE + 20f
            }
        if (slime != null && attackCd <= 0f) attackSlime(slime)
    }

    // ------------------------------------------------------------------
    // Partículas y textos flotantes
    // ------------------------------------------------------------------
    private fun burst(center: Offset, color: Color, count: Int) {
        repeat(count) {
            val angle = Random.nextFloat() * 6.28318f
            val speed = 30f + Random.nextFloat() * 90f
            particles.add(
                Particle(
                    pos = center,
                    vel = Offset(
                        kotlin.math.cos(angle) * speed,
                        kotlin.math.sin(angle) * speed
                    ),
                    life = 0.5f + Random.nextFloat() * 0.5f,
                    maxLife = 1f,
                    color = color
                )
            )
        }
    }

    private fun addFloat(pos: Offset, text: String, color: Color) {
        floats.add(FloatText(pos, text, 1.4f, color))
    }

    // ------------------------------------------------------------------
    // Dibujo (lo llama el Canvas de la UI)
    // ------------------------------------------------------------------
    fun draw(
        scope: DrawScope,
        sprites: Sprites,
        background: ImageBitmap,
        measurer: TextMeasurer,
        camera: Offset,
        viewport: Size
    ) {
        with(scope) {
            // Verde de pasto para cubrir fuera del mundo (pantallas más anchas que el mapa)
            drawRect(Color(0xFF49A540), size = viewport)
            // Fondo estático (pasto, camino, casa, forja, árboles): un solo dibujo recortado
            val sx = camera.x.toInt().coerceIn(0, WORLD_W.toInt())
            val sy = camera.y.toInt().coerceIn(0, WORLD_H.toInt())
            val sw = min(viewport.width.toInt(), WORLD_W.toInt() - sx).coerceAtLeast(0)
            val sh = min(viewport.height.toInt(), WORLD_H.toInt() - sy).coerceAtLeast(0)
            if (sw > 0 && sh > 0) {
                drawImage(
                    image = background,
                    srcOffset = IntOffset(sx, sy),
                    srcSize = IntSize(sw, sh),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(sw, sh)
                )
            }
            // Rocas (dinámicas: desaparecen al picarlas)
            for (rock in rocks) {
                if (rock.alive) drawSpriteCentered(sprites.rock, rock.center - camera, 88f)
            }
            // NPC Kikiki con nombre y barra de vida
            drawSpriteCentered(sprites.npc, NPC_POS - camera, 88f)
            drawNameAndBar(
                measurer, NPC_NAME, NPC_POS - camera, 88f,
                1f, Color(0xFF4CAF50)
            )
            // Slimes con barra de vida
            for (slime in slimes) {
                if (!slime.alive) continue
                drawSpriteCentered(sprites.slime, slime.pos - camera, 76f)
                drawNameAndBar(
                    measurer, "Slime", slime.pos - camera, 76f,
                    slime.hp.toFloat() / SLIME_MAX_HP, Color(0xFFE53935)
                )
            }
            // Jugador: aura dorada pulsante + sprite + nombre y vida
            val pulse = 0.5f + 0.5f * sin(time * 3f)
            val auraR = 62f + pulse * 10f
            val pCenter = playerPos - camera
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66FFD54F), Color(0x00FFD54F)),
                    center = pCenter,
                    radius = auraR
                ),
                radius = auraR,
                center = pCenter
            )
            drawSpriteCentered(sprites.player, pCenter, 88f)
            drawNameAndBar(
                measurer, PLAYER_NAME, pCenter, 88f,
                hp.toFloat() / maxHp, Color(0xFF4CAF50)
            )
            // Partículas
            for (p in particles) {
                val a = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = a),
                    radius = 4f,
                    center = p.pos - camera
                )
            }
            // Textos flotantes
            for (f in floats) {
                val a = (f.life / 1.4f).coerceIn(0f, 1f)
                drawLabel(
                    measurer, f.text, f.pos - camera,
                    f.color.copy(alpha = a), 15.sp.value
                )
            }
        }
    }

    private fun DrawScope.drawLabel(
        measurer: TextMeasurer,
        text: String,
        center: Offset,
        color: Color,
        fontSize: Float
    ) {
        val style = TextStyle(
            color = color,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            shadow = androidx.compose.ui.graphics.Shadow(
                color = Color.Black,
                offset = Offset(1f, 1f),
                blurRadius = 2f
            )
        )
        val layout = measurer.measure(text, style)
        drawText(
            layout,
            topLeft = Offset(
                center.x - layout.size.width / 2f,
                center.y - layout.size.height / 2f
            )
        )
    }

    private fun DrawScope.drawNameAndBar(
        measurer: TextMeasurer,
        name: String,
        center: Offset,
        spriteSize: Float,
        hpFrac: Float,
        barColor: Color
    ) {
        val top = center.y - spriteSize / 2f
        // Nombre medido una sola vez (siempre mismo estilo: blanco, 13sp, negrita)
        val nameCenter = Offset(center.x, top - 22f)
        val nameStyle = TextStyle(
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            shadow = androidx.compose.ui.graphics.Shadow(
                color = Color.Black,
                offset = Offset(1f, 1f),
                blurRadius = 2f
            )
        )
        val layout = nameLayouts.getOrPut(name) { measurer.measure(name, nameStyle) }
        drawText(
            layout,
            topLeft = Offset(
                nameCenter.x - layout.size.width / 2f,
                nameCenter.y - layout.size.height / 2f
            )
        )
        val barW = 56f
        val barTop = top - 14f
        drawRect(
            color = Color(0xAA000000),
            topLeft = Offset(center.x - barW / 2f, barTop),
            size = Size(barW, 6f)
        )
        drawRect(
            color = barColor,
            topLeft = Offset(center.x - barW / 2f, barTop),
            size = Size(barW * hpFrac.coerceIn(0f, 1f), 6f)
        )
    }
}

// ---------------------------------------------------------------------------
// Dibujo de sprites (top-level para que el fondo estático los reutilice)
// ---------------------------------------------------------------------------
internal fun DrawScope.drawTile(image: ImageBitmap, dst: Offset) {
    drawImage(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset(dst.x.toInt(), dst.y.toInt()),
        dstSize = IntSize(TILE.toInt(), TILE.toInt())
    )
}

internal fun DrawScope.drawSpriteCentered(image: ImageBitmap, center: Offset, size: Float) {
    drawImage(
        image,
        dstOffset = IntOffset(
            (center.x - size / 2f).toInt(),
            (center.y - size / 2f).toInt()
        ),
        dstSize = IntSize(size.toInt(), size.toInt())
    )
}
