package com.motionlab.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.motionlab.app.model.BrandId
import com.motionlab.app.model.CatalogItem
import com.motionlab.app.model.DemoKind
import com.motionlab.app.model.SourceFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class RegistryRepository(private val context: Context) {

    private var cachedItems: List<CatalogItem>? = null
    private val sourceCache = HashMap<String, String>()
    private val thumbCache = LruCache<String, Bitmap>(48)

    suspend fun loadCatalog(): List<CatalogItem> = withContext(Dispatchers.IO) {
        cachedItems?.let { return@withContext it }

        val assetFiles = context.assets
        val beuiThumbs = assetFiles.list("beui-thumbs")?.toSet().orEmpty()
        val beuiSources = assetFiles.list("beui-src")?.toSet().orEmpty()
        val itemJsonFiles = assetFiles.list("registry/items")?.toSet().orEmpty()

        // Pre-index standalone item JSON files for inline source
        val extraItemDetails = HashMap<String, JSONObject>()
        itemJsonFiles.forEach { fileName ->
            if (!fileName.endsWith(".json")) return@forEach
            val text = readAsset("registry/items/$fileName") ?: return@forEach
            if (!text.trimStart().startsWith("{")) return@forEach
            runCatching {
                val obj = JSONObject(text)
                val key = fileName.removeSuffix(".json")
                extraItemDetails[key] = obj
            }
        }

        val allItems = ArrayList<CatalogItem>(420)

        // 1. beUI
        parseRegistry(
            assetPath = "registry/beui.json",
            brand = BrandId.BEUI,
            extraDetails = extraItemDetails,
            beuiThumbs = beuiThumbs,
            beuiSources = beuiSources,
            filterFn = { name, type -> type != "registry:theme" && !name.equals("theme", ignoreCase = true) }
        ).let(allItems::addAll)

        // 2. Bencho
        parseRegistry(
            assetPath = "registry/bencho.json",
            brand = BrandId.BENCHO,
            extraDetails = extraItemDetails,
            beuiThumbs = beuiThumbs,
            beuiSources = beuiSources,
            filterFn = { name, _ -> name != "bencho-tokens" }
        ).let(allItems::addAll)

        // 3. blocks.so
        parseRegistry(
            assetPath = "registry/blocksso.json",
            brand = BrandId.BLOCKSSO,
            extraDetails = extraItemDetails,
            beuiThumbs = beuiThumbs,
            beuiSources = beuiSources,
            filterFn = { _, _ -> true }
        ).let(allItems::addAll)

        // 4. React Bits (TS-TW variants as specified in docs/superpowers/specs/2026-12-06-true-1-1-catalogue-design.md)
        parseRegistry(
            assetPath = "registry/reactbits.json",
            brand = BrandId.REACTBITS,
            extraDetails = extraItemDetails,
            beuiThumbs = beuiThumbs,
            beuiSources = beuiSources,
            filterFn = { name, _ -> name.endsWith("-TS-TW") }
        ).let(allItems::addAll)

        // Sort featured interactive workshops first within natural brand groups
        val sorted = allItems.sortedWith(
            compareByDescending<CatalogItem> { it.isFeaturedWorkshop }
                .thenBy { it.brand.ordinal }
                .thenBy { it.title }
        )

        cachedItems = sorted
        sorted
    }

    private fun parseRegistry(
        assetPath: String,
        brand: BrandId,
        extraDetails: Map<String, JSONObject>,
        beuiThumbs: Set<String>,
        beuiSources: Set<String>,
        filterFn: (name: String, type: String) -> Boolean,
    ): List<CatalogItem> {
        val raw = readAsset(assetPath) ?: return emptyList()
        val root = JSONObject(raw)
        val itemsArr = root.optJSONArray("items") ?: return emptyList()
        val result = ArrayList<CatalogItem>(itemsArr.length())

        for (i in 0 until itemsArr.length()) {
            val obj = itemsArr.optJSONObject(i) ?: continue
            val name = obj.optString("name")
            val type = obj.optString("type")
            if (name.isBlank() || !filterFn(name, type)) continue

            val title = obj.optString("title").ifBlank { name }
            val description = obj.optString("description")
            val author = obj.optString("author").ifBlank { brand.displayName }
            val categories = jsonStringList(obj.optJSONArray("categories")).ifEmpty {
                inferCategories(brand, name, description)
            }
            val dependencies = jsonStringList(obj.optJSONArray("dependencies"))
            val registryDeps = jsonStringList(obj.optJSONArray("registryDependencies"))

            val extraKey = "${brand.id}-$name"
            val extraObj = extraDetails[extraKey]

            val filesObj = (extraObj ?: obj).optJSONArray("files")
            val inlineFiles = parseFiles(filesObj)

            val thumbName = "$name.jpg"
            val thumbPath = if (brand == BrandId.BEUI && beuiThumbs.contains(thumbName)) {
                "beui-thumbs/$thumbName"
            } else null

            val srcTxt = "$name.txt"
            val srcPreviewPath = if (brand == BrandId.BEUI && beuiSources.contains(srcTxt)) {
                "beui-src/$srcTxt"
            } else null

            val demoKind = resolveDemoKind(brand, name)
            val isFeatured = demoKind != DemoKind.THUMB_INSPECTOR

            val frameOverride = when {
                name == "stats-01" -> 860
                name == "file-upload" -> 640
                name == "table" -> 760
                name.startsWith("sidebar-") -> 720
                name == "like" -> 360
                else -> brand.defaultFrameWidthDp
            }

            val docsUrl = obj.optString("docs").takeIf { it.isNotBlank() }
                ?: obj.optJSONObject("meta")?.optString("live")?.takeIf { it.isNotBlank() }

            result.add(
                CatalogItem(
                    id = "${brand.id}:$name",
                    name = name,
                    title = title,
                    description = description,
                    brand = brand,
                    author = author,
                    categories = categories,
                    dependencies = dependencies,
                    registryDependencies = registryDeps,
                    frameWidthDp = frameOverride,
                    demoKind = demoKind,
                    thumbnailAssetPath = thumbPath,
                    sourcePreviewPath = srcPreviewPath,
                    itemJsonAssetPath = if (extraObj != null) "registry/items/$extraKey.json" else null,
                    inlineFiles = inlineFiles,
                    docsUrl = docsUrl,
                    installCommand = "npx shadcn@latest add ${brand.registryPrefix}/$name",
                    isFeaturedWorkshop = isFeatured,
                )
            )
        }
        return result
    }

    suspend fun loadSourceText(item: CatalogItem): String = withContext(Dispatchers.IO) {
        sourceCache[item.id]?.let { return@withContext it }

        val sb = StringBuilder()
        item.sourcePreviewPath?.let { path ->
            readAsset(path)?.let { preview ->
                sb.appendLine("// Preview usage (${item.name})")
                sb.appendLine(preview.trim())
                sb.appendLine()
            }
        }

        val filesWithContent = item.inlineFiles.filter { !it.content.isNullOrBlank() }
        if (filesWithContent.isNotEmpty()) {
            filesWithContent.forEach { file ->
                sb.appendLine("// File: ${file.target.ifBlank { file.path }}")
                sb.appendLine(file.content?.trim().orEmpty())
                sb.appendLine()
            }
        } else if (item.inlineFiles.isNotEmpty()) {
            sb.appendLine("// Registry files included by ${item.installCommand}:")
            item.inlineFiles.forEach { file ->
                sb.appendLine("• ${file.path} → ${file.target.ifBlank { file.path }}")
            }
        }

        val text = sb.toString().ifBlank {
            "// Install via shadcn registry CLI:\n${item.installCommand}\n\n// Dependencies: ${item.dependencies.joinToString().ifBlank { "none" }}"
        }
        sourceCache[item.id] = text
        text
    }

    suspend fun loadThumbnail(assetPath: String): Bitmap? = withContext(Dispatchers.IO) {
        thumbCache.get(assetPath)?.let { return@withContext it }
        val bmp = runCatching {
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
        if (bmp != null) {
            thumbCache.put(assetPath, bmp)
        }
        bmp
    }

    private fun readAsset(path: String): String? = runCatching {
        context.assets.open(path).bufferedReader().use { it.readText() }
    }.getOrNull()

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optString(i)
            if (s.isNotBlank()) list.add(s)
        }
        return list
    }

    private fun parseFiles(arr: JSONArray?): List<SourceFile> {
        if (arr == null) return emptyList()
        val list = ArrayList<SourceFile>(arr.length())
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            list.add(
                SourceFile(
                    path = f.optString("path"),
                    target = f.optString("target"),
                    content = f.optString("content").takeIf { it.isNotBlank() },
                )
            )
        }
        return list
    }

    private fun inferCategories(brand: BrandId, name: String, desc: String): List<String> {
        val hay = "$name $desc".lowercase()
        val cats = mutableListOf<String>()
        if (hay.contains("button") || hay.contains("like") || hay.contains("press") || hay.contains("toggle")) cats.add("press")
        if (hay.contains("tab") || hay.contains("select") || hay.contains("picker") || hay.contains("combobox")) cats.add("select")
        if (hay.contains("slider") || hay.contains("drag") || hay.contains("swipe") || hay.contains("pull")) cats.add("drag")
        if (hay.contains("text") || hay.contains("input") || hay.contains("otp") || hay.contains("type")) cats.add("type")
        if (hay.contains("chart") || hay.contains("spark") || hay.contains("heatmap") || hay.contains("stats")) cats.add("data")
        if (hay.contains("ai") || hay.contains("prompt") || hay.contains("agent") || hay.contains("streaming")) cats.add("ai")
        if (hay.contains("dock") || hay.contains("tilt") || hay.contains("hover") || hay.contains("cursor")) cats.add("hover")
        if (cats.isEmpty()) cats.add(if (brand == BrandId.REACTBITS) "effects" else "motion")
        return cats.distinct()
    }

    private fun resolveDemoKind(brand: BrandId, name: String): DemoKind {
        val key = name.lowercase()
        return when {
            key == "like" || key == "like-button" || key == "upvote-button" || key == "bookmark-button" -> DemoKind.LIKE_BURST
            key == "adaptive-stepper" || key == "rolling-counter" || key == "number" -> DemoKind.ADAPTIVE_STEPPER
            key == "tabs" || key == "morphing-tabs" || key == "expandable-tabs" -> DemoKind.TABS_GLIDE
            key == "slide-confirm" || key == "slide-action-button" || key == "hold-action-button" -> DemoKind.SLIDE_CONFIRM
            key == "liq-toggle" || key == "switch" || key == "theme-toggle" || key == "mute-toggle" || key == "lock-toggle" -> DemoKind.LIQUID_TOGGLE
            key == "wake-slider" || key == "range-slider" || key == "before-after-slider" || key == "image-compare" -> DemoKind.WAKE_SLIDER
            key == "checklist" || key == "todo-list" || key == "todo-tower" || key == "checkbox" -> DemoKind.CHECKLIST_STRIKE
            key.startsWith("blurtext") || key.startsWith("splittext") || key.startsWith("shinytext") || key == "text-animation" || key == "text-morph" || key == "wave-reveal" -> DemoKind.BLUR_SPLIT_TEXT
            key == "dock" || key.startsWith("dock-") -> DemoKind.MAGNIFYING_DOCK
            key == "tilt-card" || key == "tilt" || key == "card-swap" || key == "card-dealer" || key == "swipe-deck" -> DemoKind.TILT_CARD
            key == "stats-01" || key.startsWith("stats-") -> DemoKind.STATS_GRID
            key == "login-01" || key.startsWith("login-") || key == "signup-form" || key == "file-upload" -> DemoKind.LOGIN_FORM
            key == "timeline" || key == "adaptive-stepper" -> DemoKind.TIMELINE_SCRUB
            key == "command-palette" || key == "morphing-search" || key == "seek" -> DemoKind.COMMAND_PALETTE
            key == "pull-to-refresh" || key == "pull" || key == "slingshot" || key == "drag-ball" -> DemoKind.PULL_REFRESH
            else -> DemoKind.THUMB_INSPECTOR
        }
    }
}
