package com.littlewood.brouillard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class EntryStore(context: Context) {
    private val preferences = context.getSharedPreferences("brouillard_caisse", Context.MODE_PRIVATE)

    fun load(): MutableList<CashEntry> {
        val json = preferences.getString(KEY_ENTRIES, null) ?: return mutableListOf()
        return try {
            val array = JSONArray(json)
            val entries = mutableListOf<CashEntry>()
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                entries.add(
                    CashEntry(
                        id = item.getString("id"),
                        lieu = item.getString("lieu"),
                        date = item.getString("date"),
                        heure = item.getString("heure"),
                        nature = item.getString("nature"),
                        moyen = item.getString("moyen"),
                        produit = item.optString("produit"),
                        montant = item.getLong("montant"),
                    )
                )
            }
            entries
        } catch (error: Exception) {
            mutableListOf()
        }
    }

    fun save(entries: List<CashEntry>) {
        val array = JSONArray()
        for (entry in entries) {
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("lieu", entry.lieu)
                    put("date", entry.date)
                    put("heure", entry.heure)
                    put("nature", entry.nature)
                    put("moyen", entry.moyen)
                    put("produit", entry.produit)
                    put("montant", entry.montant)
                }
            )
        }
        preferences.edit().putString(KEY_ENTRIES, array.toString()).apply()
    }

    private companion object {
        const val KEY_ENTRIES = "entries"
    }
}
