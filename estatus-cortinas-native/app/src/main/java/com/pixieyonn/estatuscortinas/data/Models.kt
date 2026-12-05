package com.pixieyonn.estatuscortinas.data

data class Cortina(
    var status: String? = null,
    var since: Long? = null,
    var note: String = "",
    var problem: String = ""
)

data class HistoryEntry(
    val c: Int,
    val from: String?,
    val to: String?,
    val ts: Long
)

data class AppState(
    val cortinas: MutableMap<Int, Cortina>,
    val history: MutableList<HistoryEntry>,
    var reminder: Boolean = true,
    var reminderAck: Long = 0L
)

object CortinasData {
    val CENTER = listOf(11, 12, 13, 14, 15, 16, 17, 18, 19)
    val SAMS = listOf(74, 75, 76)
    val ALL = CENTER + SAMS
    val STATUSES = listOf("retiro", "llena", "vacío", "corte de marchamos")

    fun emptyCortina() = Cortina()

    fun defaultState(): AppState {
        val map = mutableMapOf<Int, Cortina>()
        ALL.forEach { map[it] = emptyCortina() }
        map[14]?.since = System.currentTimeMillis()
        return AppState(map, mutableListOf(), true, 0L)
    }
}
