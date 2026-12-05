package com.pixieyonn.estatuscortinas.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object Storage {
    private const val PREFS = "estatus_cortinas_prefs"
    private const val KEY = "estatus-cortinas-v1"

    fun load(context: Context): AppState {
        return try {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY, null) ?: return CortinasData.defaultState()
            val json = JSONObject(raw)
            val d = CortinasData.defaultState()
            val cortinasJson = json.optJSONObject("cortinas")
            if (cortinasJson != null) {
                CortinasData.ALL.forEach { n ->
                    val cJson = cortinasJson.optJSONObject(n.toString())
                    if (cJson != null) {
                        d.cortinas[n] = Cortina(
                            status = if (cJson.isNull("status")) null else cJson.optString("status", null),
                            since = if (cJson.isNull("since")) null else cJson.optLong("since", 0L).takeIf { it != 0L },
                            note = cJson.optString("note", ""),
                            problem = cJson.optString("problem", "")
                        )
                    }
                }
            }
            val histArray = json.optJSONArray("history")
            if (histArray != null) {
                for (i in 0 until histArray.length()) {
                    val h = histArray.getJSONObject(i)
                    d.history.add(
                        HistoryEntry(
                            c = h.getInt("c"),
                            from = if (h.isNull("from")) null else h.optString("from", null),
                            to = if (h.isNull("to")) null else h.optString("to", null),
                            ts = h.getLong("ts")
                        )
                    )
                }
            }
            d.reminder = json.optBoolean("reminder", true)
            d.reminderAck = json.optLong("reminderAck", 0L)
            d
        } catch (e: Exception) {
            CortinasData.defaultState()
        }
    }

    fun save(context: Context, state: AppState) {
        try {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val json = JSONObject()
            val cortinasJson = JSONObject()
            CortinasData.ALL.forEach { n ->
                val c = state.cortinas[n] ?: CortinasData.emptyCortina()
                val cj = JSONObject()
                if (c.status == null) cj.put("status", JSONObject.NULL) else cj.put("status", c.status)
                if (c.since == null) cj.put("since", JSONObject.NULL) else cj.put("since", c.since)
                cj.put("note", c.note)
                cj.put("problem", c.problem)
                cortinasJson.put(n.toString(), cj)
            }
            json.put("cortinas", cortinasJson)
            val histArray = JSONArray()
            state.history.forEach { h ->
                val hj = JSONObject()
                hj.put("c", h.c)
                if (h.from == null) hj.put("from", JSONObject.NULL) else hj.put("from", h.from)
                if (h.to == null) hj.put("to", JSONObject.NULL) else hj.put("to", h.to)
                hj.put("ts", h.ts)
                histArray.put(hj)
            }
            json.put("history", histArray)
            json.put("reminder", state.reminder)
            json.put("reminderAck", state.reminderAck)
            prefs.edit().putString(KEY, json.toString()).apply()
        } catch (e: Exception) {
            // ignore
        }
    }
}
