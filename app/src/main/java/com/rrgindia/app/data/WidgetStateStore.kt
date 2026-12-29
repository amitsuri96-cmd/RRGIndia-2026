package com.rrgindia.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight SharedPreferences snapshot store read by Android Home Screen Widgets
 * so widgets render instantly without blocking on network or heavy math.
 */
object WidgetStateStore {

    private const val PREF_NAME = "rrg_widget_snapshot"
    private const val KEY_JSON = "latest_snapshot"

    fun save(context: Context, snapshot: WidgetSnapshot) {
        val root = JSONObject().apply {
            put("benchmarkName", snapshot.benchmarkName)
            put("timeframeCode", snapshot.timeframeCode)
            put("asOfDate", snapshot.asOfDate)
            put("isLiveData", snapshot.isLiveData)
            put("leading", serializeItems(snapshot.leading))
            put("improving", serializeItems(snapshot.improving))
            put("miniPoints", JSONArray().apply {
                snapshot.miniPoints.forEach { m ->
                    put(JSONObject().apply {
                        put("name", m.displayName)
                        put("quadrant", m.quadrant.name)
                        put("tail", JSONArray().apply {
                            m.tail.forEach { p ->
                                put(JSONObject().put("x", p.rsRatio).put("y", p.rsMomentum))
                            }
                        })
                    })
                }
            })
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, root.toString())
            .apply()
    }

    fun load(context: Context): WidgetSnapshot {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null)
        if (!raw.isNullOrBlank()) {
            runCatching { return parse(raw) }
        }
        // Fallback so freshly added widgets always show valid RRG data
        val ds = SeedDataGenerator.generate(Timeframe.WEEKLY)
        val results = RrgCalculator.compute(ds, IndexCatalog.defaultBenchmark.id, tailLength = 6)
        return buildSnapshot(IndexCatalog.defaultBenchmark.displayName, Timeframe.WEEKLY.code, ds.dates.last(), false, results)
    }

    fun buildSnapshot(
        benchmarkName: String,
        timeframeCode: String,
        asOfDate: String,
        isLiveData: Boolean,
        results: List<RrgSectorResult>
    ): WidgetSnapshot {
        val leading = results
            .filter { it.quadrant == Quadrant.LEADING }
            .sortedByDescending { it.currentRatio }
            .take(5)
            .map { WidgetSectorItem(it.sector.displayName, it.currentRatio, it.currentMomentum, it.headingArrow) }

        val improving = results
            .filter { it.quadrant == Quadrant.IMPROVING }
            .sortedByDescending { it.currentMomentum }
            .take(5)
            .map { WidgetSectorItem(it.sector.displayName, it.currentRatio, it.currentMomentum, it.headingArrow) }

        val miniPoints = results
            .sortedByDescending { it.distanceFromCenter }
            .take(10)
            .map { WidgetMiniSector(it.sector.displayName, it.quadrant, it.tail) }

        return WidgetSnapshot(benchmarkName, timeframeCode, asOfDate, isLiveData, leading, improving, miniPoints)
    }

    private fun serializeItems(items: List<WidgetSectorItem>): JSONArray = JSONArray().apply {
        items.forEach {
            put(JSONObject().apply {
                put("name", it.displayName)
                put("rsRatio", it.rsRatio)
                put("rsMomentum", it.rsMomentum)
                put("arrow", it.headingArrow)
            })
        }
    }

    private fun parse(raw: String): WidgetSnapshot {
        val root = JSONObject(raw)
        fun readItems(key: String): List<WidgetSectorItem> {
            val arr = root.getJSONArray(key)
            return List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                WidgetSectorItem(o.getString("name"), o.getDouble("rsRatio"), o.getDouble("rsMomentum"), o.getString("arrow"))
            }
        }
        val miniArr = root.getJSONArray("miniPoints")
        val mini = List(miniArr.length()) { i ->
            val o = miniArr.getJSONObject(i)
            val tailArr = o.getJSONArray("tail")
            val tail = List(tailArr.length()) { t ->
                val pt = tailArr.getJSONObject(t)
                RrgPoint(pt.getDouble("x"), pt.getDouble("y"))
            }
            WidgetMiniSector(o.getString("name"), Quadrant.valueOf(o.getString("quadrant")), tail)
        }
        return WidgetSnapshot(
            benchmarkName = root.getString("benchmarkName"),
            timeframeCode = root.getString("timeframeCode"),
            asOfDate = root.getString("asOfDate"),
            isLiveData = root.optBoolean("isLiveData", false),
            leading = readItems("leading"),
            improving = readItems("improving"),
            miniPoints = mini
        )
    }
}
