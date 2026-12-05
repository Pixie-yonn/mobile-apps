package com.pixieyonn.estatuscortinas

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixieyonn.estatuscortinas.data.*
import com.pixieyonn.estatuscortinas.ui.EstatusTheme
import kotlinx.coroutines.delay
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EstatusTheme {
                EstatusApp()
            }
        }
    }
}

data class ShiftInfo(val id: String, val name: String, val alias: String, val range: String, val startDate: Calendar, val endDate: Calendar?)

fun pad(n: Int) = if (n < 10) "0$n" else "$n"
fun fmtTime(ts: Long): String {
    val d = Date(ts)
    val c = Calendar.getInstance().apply { time = d }
    return pad(c.get(Calendar.HOUR_OF_DAY)) + ":" + pad(c.get(Calendar.MINUTE))
}
fun fmtFecha(ts: Long): String {
    val c = Calendar.getInstance().apply { time = Date(ts) }
    return pad(c.get(Calendar.DAY_OF_MONTH)) + "/" + pad(c.get(Calendar.MONTH) + 1) + "/" + c.get(Calendar.YEAR)
}
fun esHoy(ts: Long): Boolean {
    val a = Calendar.getInstance().apply { time = Date(ts) }
    val b = Calendar.getInstance()
    return a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR) && a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
}
fun fmtDesde(ts: Long): String {
    var base = "desde " + fmtTime(ts)
    if (!esHoy(ts)) {
        val c = Calendar.getInstance().apply { time = Date(ts) }
        base += " · " + pad(c.get(Calendar.DAY_OF_MONTH)) + "/" + pad(c.get(Calendar.MONTH) + 1)
    }
    return base
}
fun fmtDur(mins: Double): String {
    val m = Math.round(mins).toInt()
    if (m < 60) return "$m min"
    val h = m / 60
    val r = m % 60
    return if (r != 0) "$h h $r min" else "$h h"
}
fun inicioHoy(): Long {
    val c = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    return c.timeInMillis
}
fun inicioSemana(): Long {
    val c = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        val dow = (get(Calendar.DAY_OF_WEEK) + 5) % 7 // lunes=0
        add(Calendar.DAY_OF_YEAR, -dow)
    }
    return c.timeInMillis
}
fun atTime(h: Int, m: Int, dayOffset: Int): Calendar {
    val c = Calendar.getInstance()
    c.add(Calendar.DAY_OF_YEAR, dayOffset)
    c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, m); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
    return c
}
fun getShiftInfo(now: Calendar): Pair<ShiftInfo?, ShiftInfo?> {
    val mins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    fun mk(id: String, s: Calendar, e: Calendar? = null): ShiftInfo {
        return when (id) {
            "matutino" -> ShiftInfo(id, "Matutino", "Mañana", "6:00 am – 2:00 pm", s, e)
            "vespertino" -> ShiftInfo(id, "Vespertino", "Tarde", "2:00 pm – 9:30 pm", s, e)
            else -> ShiftInfo(id, "Nocturno", "Noche", "10:00 pm – 5:00 am", s, e)
        }
    }
    var cur: ShiftInfo? = null
    var nxt: ShiftInfo? = null
    when {
        mins >= 360 && mins < 840 -> { cur = mk("matutino", atTime(6,0,0), atTime(14,0,0)); nxt = mk("vespertino", atTime(14,0,0)) }
        mins >= 840 && mins < 1290 -> { cur = mk("vespertino", atTime(14,0,0), atTime(21,30,0)); nxt = mk("nocturno", atTime(22,0,0)) }
        mins >= 1290 && mins < 1320 -> { nxt = mk("nocturno", atTime(22,0,0)) }
        mins >= 1320 -> { cur = mk("nocturno", atTime(22,0,0), atTime(5,0,1)); nxt = mk("matutino", atTime(6,0,1)) }
        mins < 300 -> { cur = mk("nocturno", atTime(22,0,-1), atTime(5,0,0)); nxt = mk("matutino", atTime(6,0,0)) }
        else -> { nxt = mk("matutino", atTime(6,0,0)) }
    }
    return Pair(cur, nxt)
}

@Composable
fun EstatusApp() {
    val context = LocalContext.current
    val state = remember { Storage.load(context) }
    var version by remember { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var statPeriod by remember { mutableStateOf("hoy") }
    var clearArmed by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun saveAndRefresh() {
        Storage.save(context, state)
        version++
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(10000)
            nowMs = System.currentTimeMillis()
        }
    }

    // Ensure version is read to trigger recomposition
    @Suppress("UNUSED_VARIABLE")
    val v = version

    val nowCal = remember(nowMs) { Calendar.getInstance().apply { timeInMillis = nowMs } }
    val shiftInfo = remember(nowMs) { getShiftInfo(nowCal) }
    val currentShift = shiftInfo.first
    val nextShift = shiftInfo.second

    // Reminder logic
    var showBanner = false
    var reminderInfo = "Desactivado"
    if (state.reminder) {
        if (currentShift != null) {
            var last = 0L
            state.history.forEach { if (it.ts > last) last = it.ts }
            CortinasData.ALL.forEach { n ->
                val c = state.cortinas[n]
                if (c != null && c.status != null && c.since != null && c.since!! > last) last = c.since!!
            }
            if (last == 0L) {
                reminderInfo = "Se activa con el primer cambio"
            } else {
                var base = last
                if (state.reminderAck > base) base = state.reminderAck
                val shiftStart = currentShift.startDate.timeInMillis
                if (base < shiftStart) base = shiftStart
                val due = base + 2 * 60 * 60 * 1000L
                if (nowMs >= due) {
                    showBanner = true
                    reminderInfo = "Aviso pendiente"
                } else {
                    reminderInfo = "Próximo aviso " + fmtTime(due)
                }
            }
        } else {
            reminderInfo = "Activo · solo dentro del turno"
        }
    }

    fun setStatus(n: Int, st: String?) {
        val c = state.cortinas[n] ?: return
        if (c.status == st) return
        val from = c.status
        c.status = st
        c.since = if (st != null || n == 14) System.currentTimeMillis() else null
        state.history.add(HistoryEntry(c = n, from = from, to = st, ts = System.currentTimeMillis()))
        saveAndRefresh()
    }

    fun reportLine(n: Int): String? {
        val c = state.cortinas[n] ?: return null
        if (n == 14) {
            var l = "Cortina 14 " + if (c.status == "resguardo") "resguardo" else "inhabitada"
            if (c.note.isNotEmpty()) l += " (" + c.note + ")"
            if (c.problem.isNotEmpty()) l += " ⚠ PROBLEMA: " + c.problem
            return l
        }
        if (c.status == null && c.problem.isEmpty()) return null
        var l = "Cortina $n"
        if (c.status != null) l += " " + c.status
        if (c.note.isNotEmpty()) l += " (" + c.note + ")"
        if (c.problem.isNotEmpty()) l += " ⚠ PROBLEMA: " + c.problem
        return l
    }

    fun buildReport(): String {
        val lines = mutableListOf<String>()
        CortinasData.CENTER.forEach { n -> reportLine(n)?.let { lines.add(it) } }
        lines.add("Sams:")
        CortinasData.SAMS.forEach { n -> reportLine(n)?.let { lines.add(it) } }
        return lines.joinToString("\n")
    }

    fun llenaMinutes(n: Int, pStart: Long, pEnd: Long): Double {
        val evs = state.history.filter { it.c == n }.sortedBy { it.ts }
        if (evs.isEmpty()) {
            val c = state.cortinas[n]
            if (c != null && c.status == "llena" && c.since != null) {
                return (Math.max(0L, Math.min(pEnd, pEnd) - Math.max(c.since!!, pStart))).toDouble() / 60000.0
            }
            return 0.0
        }
        var total = 0L
        for (i in evs.indices) {
            if (evs[i].to != "llena") continue
            val s = evs[i].ts
            val e = if (i + 1 < evs.size) evs[i + 1].ts else pEnd
            total += Math.max(0L, Math.min(e, pEnd) - Math.max(s, pStart))
        }
        return total.toDouble() / 60000.0
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Turno actual
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(7.dp).background(Color(0xFFF5B301)))
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("TURNO ACTUAL", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                if (currentShift != null) {
                                    Text(currentShift.name, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                                    Text(currentShift.alias, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                                    Text(currentShift.range, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary)
                                } else {
                                    Text("Entre turnos", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                                    Text("Ningún turno activo en este momento", color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Hora", color = MaterialTheme.colorScheme.secondary)
                            Text(fmtTime(nowMs) + " hrs", fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sigue", color = MaterialTheme.colorScheme.secondary)
                            Text(if (nextShift != null) nextShift.name + " · " + fmtTime(nextShift.startDate.timeInMillis) else "—", fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Recordatorio cada 2 horas", fontWeight = FontWeight.SemiBold)
                                Text(reminderInfo, fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                            }
                            Switch(
                                checked = state.reminder,
                                onCheckedChange = {
                                    state.reminder = it
                                    saveAndRefresh()
                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                        snackbarHostState.showSnackbar(if (it) "Recordatorio activado" else "Recordatorio desactivado")
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Reminder banner
            if (showBanner) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("⏰ Ya pasaron 2 horas desde el último cambio de estatus.", fontWeight = FontWeight.SemiBold)
                        Text("Actualiza el tablero para que el reporte salga correcto.", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = {
                            state.reminderAck = System.currentTimeMillis()
                            saveAndRefresh()
                        }) { Text("Ya actualicé") }
                    }
                }
            }

            // Center / Porteo
            Column {
                Text("Center / Porteo", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Toca una cortina para cambiar su estatus, agregar una nota o marcar un problema.", fontSize = 14.sp, color = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    modifier = Modifier.heightIn(max = 600.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    userScrollEnabled = false
                ) {
                    items(CortinasData.CENTER) { n ->
                        CortinaCard(n = n, state = state, onClick = { selected = n })
                    }
                }
            }

            // Sams
            Column {
                Text("Sams", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    modifier = Modifier.heightIn(max = 300.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    userScrollEnabled = false
                ) {
                    items(CortinasData.SAMS) { n ->
                        CortinaCard(n = n, state = state, onClick = { selected = n })
                    }
                }
            }

            // Reporte
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Reporte", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(buildReport(), fontSize = 14.sp, modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(12.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Button(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("reporte", buildReport()))
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                snackbarHostState.showSnackbar("Reporte copiado")
                            }
                        }) { Text("Copiar reporte") }
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, buildReport())
                                    setPackage("com.whatsapp")
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    val fallback = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, buildReport())
                                    }
                                    context.startActivity(Intent.createChooser(fallback, "Compartir reporte"))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22A95C))
                        ) { Text("WhatsApp", color = Color.White) }
                    }
                }
            }

            // Estadísticas
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Estadísticas", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = statPeriod == "hoy", onClick = { statPeriod = "hoy" }, label = { Text("Hoy") })
                        FilterChip(selected = statPeriod == "semana", onClick = { statPeriod = "semana" }, label = { Text("Esta semana") })
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val now = System.currentTimeMillis()
                    val pStart = if (statPeriod == "hoy") inicioHoy() else inicioSemana()
                    val inPeriod = state.history.filter { it.ts >= pStart && it.ts <= now }
                    val retiros = inPeriod.count { it.to == "retiro" }
                    var llenaTotal = 0.0
                    val rows = CortinasData.ALL.map { n ->
                        val r = inPeriod.count { it.c == n && it.to == "retiro" }
                        val lm = llenaMinutes(n, pStart, now)
                        llenaTotal += lm
                        val c = state.cortinas[n]
                        val actual = if (n == 14 && c?.status == null) "inhabitada" else (c?.status ?: "sin estatus")
                        Triple(n, r, lm to actual)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatBox(value = retiros.toString(), label = "Retiros en el periodo", modifier = Modifier.weight(1f))
                        StatBox(value = fmtDur(llenaTotal), label = "Tiempo acumulado en llena", modifier = Modifier.weight(1f))
                        StatBox(value = inPeriod.size.toString(), label = "Cambios de estatus", modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    // Table header
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Cortina", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Retiros", modifier = Modifier.width(70.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Tiempo en llena", modifier = Modifier.width(110.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Estatus actual", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    HorizontalDivider()
                    rows.forEach { (n, r, lmActual) ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(n.toString(), modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            Text(r.toString(), modifier = Modifier.width(70.dp))
                            Text(fmtDur(lmActual.first), modifier = Modifier.width(110.dp))
                            Text(lmActual.second, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider()
                    }
                }
            }

            // Historial
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Historial de cambios", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    val list = state.history.sortedByDescending { it.ts }.take(60)
                    if (list.isEmpty()) {
                        Text("Todavía no hay cambios registrados.", color = MaterialTheme.colorScheme.secondary)
                    } else {
                        list.forEach { h ->
                            val cuando = (if (esHoy(h.ts)) "" else fmtFecha(h.ts) + " · ") + fmtTime(h.ts)
                            val txt = if (h.to != null) "→ " + h.to else if (h.c == 14) "→ inhabitada" else "→ sin estatus"
                            val full = if (h.from != null) h.from + " " + txt else txt
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(cuando, fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                                Text("Cortina ${h.c}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(full, fontSize = 13.sp)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }

            // Acciones
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Acciones", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        OutlinedButton(onClick = {
                            // Build CSV and share
                            val rows = mutableListOf<String>()
                            rows.add("TABLERO ACTUAL")
                            rows.add("Cortina,Grupo,Estatus,Desde,Nota,Problema")
                            CortinasData.ALL.forEach { n ->
                                val c = state.cortinas[n]!!
                                val est = if (n == 14 && c.status == null) "inhabitada" else (c.status ?: "")
                                val grupo = if (CortinasData.SAMS.contains(n)) "Sams" else "Center/Porteo"
                                val desde = if (c.since != null) fmtFecha(c.since!!) + " " + fmtTime(c.since!!) else ""
                                fun esc(v: String) = if (v.contains(",") || v.contains("\"") || v.contains("\n")) "\"" + v.replace("\"", "\"\"") + "\"" else v
                                rows.add(listOf(n.toString(), esc(grupo), esc(est), esc(desde), esc(c.note), esc(c.problem)).joinToString(","))
                            }
                            rows.add("")
                            rows.add("HISTORIAL")
                            rows.add("Fecha,Hora,Cortina,Estatus anterior,Estatus nuevo")
                            state.history.sortedBy { it.ts }.forEach { h ->
                                fun esc(v: String) = if (v.contains(",")) "\"$v\"" else v
                                val toTxt = h.to ?: if (h.c == 14) "inhabitada" else "sin estatus"
                                rows.add(listOf(esc(fmtFecha(h.ts)), esc(fmtTime(h.ts)), h.c.toString(), esc(h.from ?: ""), esc(toTxt)).joinToString(","))
                            }
                            val csv = rows.joinToString("\r\n")
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_TEXT, csv)
                                putExtra(Intent.EXTRA_SUBJECT, "estatus-cortinas.csv")
                            }
                            context.startActivity(Intent.createChooser(intent, "Descargar CSV"))
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                snackbarHostState.showSnackbar("CSV listo para compartir")
                            }
                        }) { Text("Descargar en Excel (CSV)") }
                        OutlinedButton(
                            onClick = {
                                if (!clearArmed) {
                                    clearArmed = true
                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                        snackbarHostState.showSnackbar("¿Seguro? Toca otra vez para borrar todo")
                                    }
                                } else {
                                    clearArmed = false
                                    val nowTs = System.currentTimeMillis()
                                    CortinasData.ALL.forEach { n ->
                                        val c = state.cortinas[n]!!
                                        if (c.status != null) state.history.add(HistoryEntry(c = n, from = c.status, to = null, ts = nowTs))
                                        state.cortinas[n] = Cortina()
                                    }
                                    state.cortinas[14]?.since = nowTs
                                    saveAndRefresh()
                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                        snackbarHostState.showSnackbar("Tablero limpio")
                                    }
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text(if (clearArmed) "Confirmar limpieza" else "Limpiar todo") }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Edit sheet dialog
    if (selected != null) {
        val n = selected!!
        val c = state.cortinas[n]!!
        var noteInput by remember(n) { mutableStateOf(c.note) }
        var probInput by remember(n) { mutableStateOf(c.problem) }
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text("Cortina $n") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(if (n == 14) "Inhabitada · Solo resguardo de unidades" else if (CortinasData.SAMS.contains(n)) "Grupo Sams" else "Grupo Center / Porteo", color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("ESTATUS", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    val opts = if (n == 14) listOf("resguardo") else CortinasData.STATUSES
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        opts.forEach { st ->
                            val isSel = c.status == st
                            Button(
                                onClick = {
                                    setStatus(n, st)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = if (isSel) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors()
                            ) { Text(st) }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { setStatus(n, null) }, modifier = Modifier.fillMaxWidth()) { Text("Quitar estatus") }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("NOTA RÁPIDA", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = noteInput, onValueChange = { if (it.length <= 80) noteInput = it }, placeholder = { Text("Ej. esperando unidad, folio 123…") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("PROBLEMA", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = { probInput = "Puerta dañada" }, label = { Text("Puerta dañada") })
                        AssistChip(onClick = { probInput = "Unidad atorada" }, label = { Text("Unidad atorada") })
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = probInput, onValueChange = { if (it.length <= 80) probInput = it }, placeholder = { Text("O escribe el problema aquí…") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            c.note = noteInput.trim()
                            c.problem = probInput.trim()
                            saveAndRefresh()
                            selected = null
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                snackbarHostState.showSnackbar("Cortina $n actualizada")
                            }
                        }) { Text("Guardar nota y problema") }
                        OutlinedButton(onClick = { probInput = "" }) { Text("Quitar problema") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("El estatus se aplica en cuanto lo tocas. La nota aparece en la tarjeta y entre paréntesis en el reporte; el problema marca la tarjeta en rojo y sale en el reporte como ⚠ PROBLEMA.", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
fun CortinaCard(n: Int, state: AppState, onClick: () -> Unit) {
    val c = state.cortinas[n] ?: Cortina()
    val isProblem = c.problem.isNotEmpty()
    val isSinEstatus = c.status == null && n != 14
    val borderColor = if (isProblem) Color(0xFFDC2626) else MaterialTheme.colorScheme.outline
    val containerColor = if (isProblem) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp)
            .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("CORTINA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    Text(n.toString(), fontSize = 36.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp)
                }
            }
            if (n == 14) {
                Text("Inhabitada · Solo resguardo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
            }
            val pillText = when {
                n == 14 && c.status == null -> "inhabitada"
                c.status != null -> c.status!!
                else -> "sin estatus"
            }
            val pillColor = when (pillText) {
                "retiro" -> Color(0xFFDBEAFE)
                "llena" -> Color(0xFFFEF3C7)
                "vacío" -> Color(0xFFD1FAE5)
                "corte de marchamos" -> Color(0xFFFCE7F3)
                "resguardo", "inhabitada" -> Color(0xFFE2E8F0)
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            Box(modifier = Modifier.background(pillColor, RoundedCornerShape(999.dp)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                Text(pillText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            if (c.since != null && (c.status != null || n == 14)) {
                Text(fmtDesde(c.since!!), fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
            }
            if (c.note.isNotEmpty()) {
                Text("Nota: ${c.note}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            if (c.problem.isNotEmpty()) {
                Box(modifier = Modifier.background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp)).padding(6.dp)) {
                    Text("⚠ PROBLEMA: ${c.problem}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
        }
    }
}
