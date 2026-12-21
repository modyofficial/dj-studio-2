package com.mixdj.studio.data

import android.content.Context
import com.mixdj.studio.core.AppAccent
import com.mixdj.studio.core.AppLanguage
import com.mixdj.studio.core.ExportFormat
import com.mixdj.studio.core.ProFxParams
import com.mixdj.studio.core.RecentProject
import com.mixdj.studio.core.StudioPreset
import org.json.JSONArray
import org.json.JSONObject

class StudioPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("mix_dj_studio_pro_v2", Context.MODE_PRIVATE)

    var language: AppLanguage
        get() = runCatching { AppLanguage.valueOf(prefs.getString("lang", AppLanguage.AR.name)!!) }.getOrDefault(AppLanguage.AR)
        set(value) = prefs.edit().putString("lang", value.name).apply()

    var accent: AppAccent
        get() = runCatching { AppAccent.valueOf(prefs.getString("accent", AppAccent.CYBER_CRIMSON.name)!!) }.getOrDefault(AppAccent.CYBER_CRIMSON)
        set(value) = prefs.edit().putString("accent", value.name).apply()

    var exportFormat: ExportFormat
        get() = runCatching { ExportFormat.valueOf(prefs.getString("export_fmt", ExportFormat.WAV.name)!!) }.getOrDefault(ExportFormat.WAV)
        set(value) = prefs.edit().putString("export_fmt", value.name).apply()

    var maxDecodeSeconds: Int
        get() = prefs.getInt("max_decode_sec", 480).coerceIn(120, 900)
        set(value) = prefs.edit().putInt("max_decode_sec", value.coerceIn(120, 900)).apply()

    var autoAnalyze: Boolean
        get() = prefs.getBoolean("auto_analyze", true)
        set(value) = prefs.edit().putBoolean("auto_analyze", value).apply()

    fun loadRecentProjects(): List<RecentProject> {
        val raw = prefs.getString("recents_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                RecentProject(
                    uri = o.getString("uri"),
                    title = o.getString("title"),
                    presetName = o.optString("presetName", "Slowed + Reverb"),
                    bpm = o.optDouble("bpm", 0.0),
                    keyName = o.optString("keyName", "—"),
                    durationSec = o.optDouble("durationSec", 0.0),
                    timestampMs = o.optLong("timestampMs", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun pushRecentProject(project: RecentProject) {
        val current = loadRecentProjects().filterNot { it.uri == project.uri }.toMutableList()
        current.add(0, project)
        val trimmed = current.take(12)
        val arr = JSONArray()
        trimmed.forEach { p ->
            arr.put(JSONObject().apply {
                put("uri", p.uri)
                put("title", p.title)
                put("presetName", p.presetName)
                put("bpm", p.bpm)
                put("keyName", p.keyName)
                put("durationSec", p.durationSec)
                put("timestampMs", p.timestampMs)
            })
        }
        prefs.edit().putString("recents_json", arr.toString()).apply()
    }

    fun clearRecents() {
        prefs.edit().putString("recents_json", "[]").apply()
    }

    fun loadCustomPresets(): List<StudioPreset> {
        val raw = prefs.getString("custom_presets_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val eqArr = o.optJSONArray("eq")
                val eq = List(10) { idx ->
                    if (eqArr != null && idx < eqArr.length()) eqArr.getDouble(idx).toFloat() else 0f
                }
                StudioPreset(
                    id = o.getString("id"),
                    nameEn = o.getString("name"),
                    nameAr = o.getString("name"),
                    tag = "CUSTOM",
                    descriptionEn = "Saved studio preset",
                    descriptionAr = "بريست محفوظ مخصص",
                    isCustom = true,
                    params = ProFxParams(
                        rate = o.optDouble("rate", 0.85),
                        room = o.optDouble("room", 0.8).toFloat(),
                        damping = o.optDouble("damping", 0.5).toFloat(),
                        wet = o.optDouble("wet", 0.3).toFloat(),
                        preDelayMs = o.optDouble("preDelayMs", 24.0).toFloat(),
                        bassDb = o.optDouble("bassDb", 0.0),
                        trebleDb = o.optDouble("trebleDb", 0.0),
                        filterKnob = o.optDouble("filterKnob", 0.0).toFloat(),
                        eqBands = eq,
                        delayMs = o.optDouble("delayMs", 280.0).toFloat(),
                        delayFeedback = o.optDouble("delayFeedback", 0.34).toFloat(),
                        delayWet = o.optDouble("delayWet", 0.0).toFloat(),
                        stereoWidth = o.optDouble("stereoWidth", 1.0).toFloat(),
                        spatial8dAmount = o.optDouble("spatial8dAmount", 0.0).toFloat(),
                        spatial8dSpeedHz = o.optDouble("spatial8dSpeedHz", 0.14).toFloat(),
                        drive = o.optDouble("drive", 0.0).toFloat(),
                        compAmount = o.optDouble("compAmount", 0.15).toFloat(),
                        loudnessMatch = o.optBoolean("loudnessMatch", true),
                    ),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomPresets(list: List<StudioPreset>) {
        val arr = JSONArray()
        list.forEach { p ->
            val fx = p.params
            val eq = JSONArray()
            fx.eqBands.forEach { eq.put(it.toDouble()) }
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.nameEn)
                put("rate", fx.rate)
                put("room", fx.room.toDouble())
                put("damping", fx.damping.toDouble())
                put("wet", fx.wet.toDouble())
                put("preDelayMs", fx.preDelayMs.toDouble())
                put("bassDb", fx.bassDb)
                put("trebleDb", fx.trebleDb)
                put("filterKnob", fx.filterKnob.toDouble())
                put("eq", eq)
                put("delayMs", fx.delayMs.toDouble())
                put("delayFeedback", fx.delayFeedback.toDouble())
                put("delayWet", fx.delayWet.toDouble())
                put("stereoWidth", fx.stereoWidth.toDouble())
                put("spatial8dAmount", fx.spatial8dAmount.toDouble())
                put("spatial8dSpeedHz", fx.spatial8dSpeedHz.toDouble())
                put("drive", fx.drive.toDouble())
                put("compAmount", fx.compAmount.toDouble())
                put("loudnessMatch", fx.loudnessMatch)
            })
        }
        prefs.edit().putString("custom_presets_json", arr.toString()).apply()
    }
}
