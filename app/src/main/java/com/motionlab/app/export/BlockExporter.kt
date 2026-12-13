package com.motionlab.app.export

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import com.motionlab.app.model.CatalogItem
import com.motionlab.app.model.StudioNode
import com.motionlab.app.physics.SpringEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportBundle(
    val blockCss: String,
    val indexHtml: String,
    val manifestJson: String,
    val singleFileHtml: String,
    val folderName: String,
)

object BlockExporter {

    fun generateBundle(node: StudioNode, item: CatalogItem): ExportBundle {
        val analysis = SpringEngine.analyze(node.springParams)
        val t = node.tokens
        val frameWidth = node.stageWidthOverrideDp ?: item.frameWidthDp
        val slug = item.name.lowercase(Locale.US).replace(Regex("[^a-z0-9-]+"), "-")

        val pieceVars = StringBuilder()
        val pieceRules = StringBuilder()
        node.pieceEdits.forEach { edit ->
            val pid = edit.pieceId.replace(Regex("[^a-zA-Z0-9_-]"), "")
            if (!edit.colorHex.isNullOrBlank()) {
                pieceVars.append("  --ml-$pid-color: ${edit.colorHex};\n")
                pieceRules.append(".ml-$pid { color: var(--ml-$pid-color); }\n")
            }
        }

        val blockCss = buildString {
            appendLine("/* Motion Lab Export Contract v1 — Deterministic CSS + linear() Spring */")
            appendLine(".ml-block {")
            appendLine("  contain: layout paint style;")
            appendLine("  --ml-bg: ${t.bgHex};")
            appendLine("  --ml-fg: ${t.fgHex};")
            appendLine("  --ml-muted: ${t.mutedHex};")
            appendLine("  --ml-accent: ${t.accentHex};")
            appendLine("  --ml-radius: ${t.radiusDp}px;")
            appendLine("  --ml-font: ui-sans-serif, system-ui, -apple-system, sans-serif;")
            appendLine("  --ml-leading: ${t.leading};")
            appendLine("  --ml-tracking: ${t.trackingEm}em;")
            appendLine("  --ml-spring: ${analysis.linearCss};")
            appendLine("  --ml-duration: ${node.springParams.durationMs}ms;")
            if (pieceVars.isNotEmpty()) append(pieceVars)
            appendLine("  width: ${frameWidth}px;")
            appendLine("  max-width: 100%;")
            appendLine("  background: var(--ml-bg);")
            appendLine("  color: var(--ml-fg);")
            appendLine("  border-radius: var(--ml-radius);")
            appendLine("  font-family: var(--ml-font);")
            appendLine("  line-height: var(--ml-leading);")
            appendLine("  letter-spacing: var(--ml-tracking);")
            appendLine("  padding: 24px;")
            appendLine("  box-sizing: border-box;")
            appendLine("}")
            appendLine()
            appendLine(".ml-scene {")
            appendLine("  display: grid;")
            appendLine("  gap: 12px;")
            appendLine("  animation: ml-enter var(--ml-duration) var(--ml-spring) both;")
            appendLine("}")
            appendLine()
            appendLine(".ml-badge {")
            appendLine("  display: inline-flex;")
            appendLine("  align-items: center;")
            appendLine("  width: fit-content;")
            appendLine("  padding: 4px 10px;")
            appendLine("  border-radius: 999px;")
            appendLine("  background: color-mix(in oklab, var(--ml-accent) 16%, transparent);")
            appendLine("  color: var(--ml-accent);")
            appendLine("  font-size: 0.75rem;")
            appendLine("  font-weight: 600;")
            appendLine("}")
            appendLine()
            appendLine(".ml-title { margin: 0; font-size: 1.25rem; font-weight: 600; }")
            appendLine(".ml-desc { margin: 0; font-size: 0.9375rem; color: var(--ml-muted); }")
            appendLine(".ml-cta {")
            appendLine("  display: inline-flex;")
            appendLine("  align-items: center;")
            appendLine("  justify-content: center;")
            appendLine("  width: fit-content;")
            appendLine("  padding: 10px 18px;")
            appendLine("  border: 0;")
            appendLine("  border-radius: calc(var(--ml-radius) * 0.65);")
            appendLine("  background: var(--ml-accent);")
            appendLine("  color: #ffffff;")
            appendLine("  font-weight: 600;")
            appendLine("  cursor: pointer;")
            appendLine("  transition: transform var(--ml-duration) var(--ml-spring);")
            appendLine("}")
            appendLine(".ml-cta:active { transform: scale(0.95); }")
            if (pieceRules.isNotEmpty()) {
                appendLine()
                append(pieceRules)
            }
            appendLine()
            appendLine("@keyframes ml-enter {")
            appendLine("  from { opacity: 0; transform: translateY(14px) scale(0.97); }")
            appendLine("  to { opacity: 1; transform: translateY(0) scale(1); }")
            appendLine("}")
            appendLine()
            appendLine("@media (prefers-reduced-motion: reduce) {")
            appendLine("  .ml-scene, .ml-cta { animation: none; transition: none; }")
            appendLine("}")
        }

        val customTitle = node.pieceEdits.firstOrNull { it.pieceId == "p1" }?.text ?: item.title
        val customDesc = node.pieceEdits.firstOrNull { it.pieceId == "p2" }?.text ?: item.description

        val blockMarkup = """
<div class="ml-block" data-block="$slug" data-export="1">
  <div class="ml-scene">
    <span class="ml-badge ml-p0">${escapeHtml(item.brand.displayName)} · ${frameWidth}px</span>
    <h2 class="ml-title ml-p1">${escapeHtml(customTitle)}</h2>
    <p class="ml-desc ml-p2">${escapeHtml(customDesc)}</p>
    <button type="button" class="ml-cta ml-p3">Replay Motion</button>
  </div>
</div>
        """.trimIndent()

        val indexHtml = """
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${escapeHtml(item.title)} — Motion Lab Export</title>
  <link rel="stylesheet" href="./block.css" />
  <style>
    body { margin: 0; min-height: 100vh; display: grid; place-items: center; padding: 24px; background: #09090b; }
  </style>
</head>
<body>
$blockMarkup
</body>
</html>
        """.trimIndent()

        val singleFileHtml = """
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${escapeHtml(item.title)} — Motion Lab Single-File Export</title>
  <style>
    body { margin: 0; min-height: 100vh; display: grid; place-items: center; padding: 24px; background: #09090b; }
$blockCss
  </style>
</head>
<body>
$blockMarkup
</body>
</html>
        """.trimIndent()

        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val manifest = JSONObject().apply {
            put("\$schema", "https://ui.shadcn.com/schema/registry-item.json")
            put("name", slug)
            put("type", "registry:block")
            put("title", item.title)
            put("dependencies", JSONArray(item.dependencies))
            put("registryDependencies", JSONArray(item.registryDependencies))
            put("categories", JSONArray(item.categories))
            put("format", "motion-lab-export")
            put("exportVersion", 1)
            put("exportedAt", isoFormat.format(Date()))
            put("source", JSONObject().apply {
                put("brand", item.brand.id)
                put("item", item.name)
                put("install", item.installCommand)
            })
            put("frame", JSONObject().apply {
                put("width", frameWidth)
                put("stiffness", node.springParams.stiffness.toDouble())
                put("damping", node.springParams.damping.toDouble())
                put("mass", node.springParams.mass.toDouble())
                put("durationMs", node.springParams.durationMs)
                put("linear", analysis.linearCss)
            })
            put("tokens", JSONObject().apply {
                put("bg", t.bgHex)
                put("fg", t.fgHex)
                put("muted", t.mutedHex)
                put("accent", t.accentHex)
                put("radius", t.radiusDp)
                put("leading", t.leading.toDouble())
                put("tracking", t.trackingEm.toDouble())
            })
            put("pieces", JSONArray().apply {
                node.pieceEdits.forEach { edit ->
                    put(JSONObject().apply {
                        put("v", 2)
                        put("pieceId", edit.pieceId)
                        put("path", edit.path)
                        if (edit.text != null) put("text", edit.text)
                        if (edit.colorHex != null) put("color", edit.colorHex)
                    })
                }
            })
        }

        return ExportBundle(
            blockCss = blockCss,
            indexHtml = indexHtml,
            manifestJson = manifest.toString(2),
            singleFileHtml = singleFileHtml,
            folderName = "motionlab-$slug",
        )
    }

    fun buildZipBytes(bundle: ExportBundle): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun addText(entryName: String, content: String) {
                zip.putNextEntry(ZipEntry("${bundle.folderName}/$entryName"))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            addText("index.html", bundle.indexHtml)
            addText("block.css", bundle.blockCss)
            addText("motionlab.block.json", bundle.manifestJson)
        }
        return baos.toByteArray()
    }

    fun saveToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            } ?: return false
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            resolver.delete(uri, null, null)
            false
        }
    }

    private fun escapeHtml(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
