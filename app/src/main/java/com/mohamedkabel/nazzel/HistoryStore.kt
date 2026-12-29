package com.mohamedkabel.nazzel

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class HistoryItem(
    val url: String,
    val title: String,
    val kind: String,
    val path: String,
    val time: Long
)

object HistoryStore {

    private const val PREF = "nazzel"
    private const val KEY = "history"
    private const val MAX = 40

    fun load(ctx: Context): MutableList<HistoryItem> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return mutableListOf()
        val out = mutableListOf<HistoryItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    HistoryItem(
                        url = o.optString("url"),
                        title = o.optString("title"),
                        kind = o.optString("kind"),
                        path = o.optString("path"),
                        time = o.optLong("time")
                    )
                )
            }
        } catch (e: Exception) {
            out.clear()
        }
        return out
    }

    fun add(ctx: Context, item: HistoryItem) {
        val list = load(ctx)
        list.removeAll { it.url == item.url && it.kind == item.kind }
        list.add(0, item)
        while (list.size > MAX) list.removeAt(list.size - 1)
        save(ctx, list)
    }

    fun remove(ctx: Context, item: HistoryItem) {
        val list = load(ctx)
        list.removeAll { it.url == item.url && it.time == item.time }
        save(ctx, list)
    }

    fun clear(ctx: Context) {
        save(ctx, emptyList())
    }

    private fun save(ctx: Context, list: List<HistoryItem>) {
        val arr = JSONArray()
        for (item in list) {
            val o = JSONObject()
            o.put("url", item.url)
            o.put("title", item.title)
            o.put("kind", item.kind)
            o.put("path", item.path)
            o.put("time", item.time)
            arr.put(o)
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
    }
}
