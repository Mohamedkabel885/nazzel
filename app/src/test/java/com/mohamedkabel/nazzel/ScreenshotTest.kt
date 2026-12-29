package com.mohamedkabel.nazzel

import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.cash.paparazzi.DeviceConfig
import com.android.resources.LayoutDirection
import app.cash.paparazzi.Paparazzi
import com.google.android.material.progressindicator.LinearProgressIndicator
import org.junit.Rule
import org.junit.Test

class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "ar", layoutDirection = LayoutDirection.RTL),
        theme = "Theme.Nazzel",
        showSystemUi = false
    )

    private fun sampleResults(): List<SearchResult> = listOf(
        SearchResult("https://youtu.be/a", "تعلم Power BI من الصفر - كورس كامل بالعربي", "قناة البيانات", "1:24:10", null),
        SearchResult("https://youtu.be/b", "SQL للمبتدئين في ساعة", "Data Academy", "58:02", null),
        SearchResult("https://youtu.be/c", "Excel Pivot Tables شرح مبسط", "Mohamed Ali", "12:37", null)
    )

    @Test
    fun mainScreen() {
        val view = paparazzi.inflate<View>(R.layout.activity_main)
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        paparazzi.snapshot(view)
    }

    @Test
    fun downloadingState() {
        val view = paparazzi.inflate<View>(R.layout.activity_main)
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        view.findViewById<View>(R.id.progressBox).visibility = View.VISIBLE
        view.findViewById<TextView>(R.id.txtStatus).text = "بيحمّل…"
        view.findViewById<TextView>(R.id.txtPercent).text = "42%"
        view.findViewById<TextView>(R.id.txtDetail).text = "[download] 42.3% of 24.10MiB at 3.2MiB/s"
        val bar = view.findViewById<LinearProgressIndicator>(R.id.progress)
        bar.isIndeterminate = false
        bar.progress = 42
        paparazzi.snapshot(view)
    }

    @Test
    fun searchResultsState() {
        val view = paparazzi.inflate<View>(R.layout.activity_main)
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        view.findViewById<TextView>(R.id.inputSearch).text = "power bi"
        view.findViewById<View>(R.id.searchStatusRow).visibility = View.VISIBLE
        view.findViewById<View>(R.id.searchProgress).visibility = View.GONE
        view.findViewById<TextView>(R.id.txtSearchStatus).text = "نتائج البحث · 3"
        view.findViewById<TextView>(R.id.txtListHeader).text = "نتائج البحث"
        val list = view.findViewById<RecyclerView>(R.id.listHistory)
        val adapter = SearchAdapter { }
        list.layoutManager = LinearLayoutManager(view.context)
        list.adapter = adapter
        adapter.submit(sampleResults())
        paparazzi.snapshot(view)
    }
}
