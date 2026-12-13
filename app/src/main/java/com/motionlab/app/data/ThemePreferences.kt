package com.motionlab.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.motionlab.app.model.BlockTokens
import com.motionlab.app.model.PieceEdit
import com.motionlab.app.model.SpringParams
import com.motionlab.app.model.StudioNode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.motionLabStore by preferencesDataStore(name = "motion_lab_prefs")

class ThemePreferences(private val context: Context) {

    private val KEY_DARK_THEME = booleanPreferencesKey("lab_dark_theme")
    private val KEY_STUDIO_BOARD = stringPreferencesKey("lab_studio_board_v1")

    val isDarkTheme: Flow<Boolean> = context.motionLabStore.data.map { prefs ->
        // Matches MainActivity.java: opens dark by default
        prefs[KEY_DARK_THEME] ?: true
    }

    val studioBoardJson: Flow<String?> = context.motionLabStore.data.map { prefs ->
        prefs[KEY_STUDIO_BOARD]
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.motionLabStore.edit { prefs ->
            prefs[KEY_DARK_THEME] = dark
        }
    }

    suspend fun saveStudioNodes(nodes: List<StudioNode>) {
        val arr = JSONArray()
        nodes.forEach { node ->
            arr.put(JSONObject().apply {
                put("instanceId", node.instanceId)
                put("itemId", node.itemId)
                if (node.stageWidthOverrideDp != null) put("stageWidthOverrideDp", node.stageWidthOverrideDp)
                put("tokens", JSONObject().apply {
                    put("bgHex", node.tokens.bgHex)
                    put("fgHex", node.tokens.fgHex)
                    put("mutedHex", node.tokens.mutedHex)
                    put("accentHex", node.tokens.accentHex)
                    put("radiusDp", node.tokens.radiusDp)
                    put("leading", node.tokens.leading.toDouble())
                    put("trackingEm", node.tokens.trackingEm.toDouble())
                })
                put("spring", JSONObject().apply {
                    put("stiffness", node.springParams.stiffness.toDouble())
                    put("damping", node.springParams.damping.toDouble())
                    put("mass", node.springParams.mass.toDouble())
                    put("durationMs", node.springParams.durationMs)
                })
                put("pieces", JSONArray().apply {
                    node.pieceEdits.forEach { p ->
                        put(JSONObject().apply {
                            put("pieceId", p.pieceId)
                            put("path", p.path)
                            if (p.text != null) put("text", p.text)
                            if (p.colorHex != null) put("colorHex", p.colorHex)
                        })
                    }
                })
            })
        }
        context.motionLabStore.edit { prefs ->
            prefs[KEY_STUDIO_BOARD] = arr.toString()
        }
    }

    fun parseStudioNodes(json: String?): List<StudioNode> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                val tok = obj.optJSONObject("tokens")
                val spr = obj.optJSONObject("spring")
                val piecesArr = obj.optJSONArray("pieces")
                val pieces = if (piecesArr != null) {
                    List(piecesArr.length()) { pIdx ->
                        val pObj = piecesArr.getJSONObject(pIdx)
                        PieceEdit(
                            pieceId = pObj.optString("pieceId"),
                            path = pObj.optString("path"),
                            text = pObj.optString("text").takeIf { it.isNotBlank() },
                            colorHex = pObj.optString("colorHex").takeIf { it.isNotBlank() },
                        )
                    }
                } else emptyList()

                StudioNode(
                    instanceId = obj.getString("instanceId"),
                    itemId = obj.getString("itemId"),
                    stageWidthOverrideDp = if (obj.has("stageWidthOverrideDp")) obj.getInt("stageWidthOverrideDp") else null,
                    tokens = if (tok != null) BlockTokens(
                        bgHex = tok.optString("bgHex", "#141418"),
                        fgHex = tok.optString("fgHex", "#F4F4F5"),
                        mutedHex = tok.optString("mutedHex", "#94949E"),
                        accentHex = tok.optString("accentHex", "#7C5CFF"),
                        radiusDp = tok.optInt("radiusDp", 16),
                        leading = tok.optDouble("leading", 1.45).toFloat(),
                        trackingEm = tok.optDouble("trackingEm", -0.01).toFloat(),
                    ) else BlockTokens(),
                    springParams = if (spr != null) SpringParams(
                        stiffness = spr.optDouble("stiffness", 170.0).toFloat(),
                        damping = spr.optDouble("damping", 16.0).toFloat(),
                        mass = spr.optDouble("mass", 1.0).toFloat(),
                        durationMs = spr.optInt("durationMs", 500),
                    ) else SpringParams(),
                    pieceEdits = pieces,
                )
            }
        }.getOrDefault(emptyList())
    }
}
