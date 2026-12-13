package com.motionlab.app.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.motionlab.app.data.RegistryRepository
import com.motionlab.app.data.ThemePreferences
import com.motionlab.app.export.BlockExporter
import com.motionlab.app.export.ExportBundle
import com.motionlab.app.model.BlockTokens
import com.motionlab.app.model.BrandId
import com.motionlab.app.model.CatalogItem
import com.motionlab.app.model.DemoKind
import com.motionlab.app.model.PieceEdit
import com.motionlab.app.model.SpringParams
import com.motionlab.app.model.StudioNode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class MotionLabUiState(
    val isLoading: Boolean = true,
    val allItems: List<CatalogItem> = emptyList(),
    val filteredItems: List<CatalogItem> = emptyList(),
    val selectedBrand: BrandId? = null,
    val selectedCategory: String? = null,
    val searchQuery: String = "",
    val onlyLiveDemos: Boolean = false,
    val categories: List<String> = emptyList(),
    val brandCounts: Map<BrandId, Int> = emptyMap(),
    val studioNodes: List<StudioNode> = emptyList(),
)

class MotionLabViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RegistryRepository(application)
    private val prefs = ThemePreferences(application)

    val isDarkTheme: StateFlow<Boolean> = prefs.isDarkTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _allItems = MutableStateFlow<List<CatalogItem>>(emptyList())
    private val _selectedBrand = MutableStateFlow<BrandId?>(null)
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _onlyLiveDemos = MutableStateFlow(false)
    private val _studioNodes = MutableStateFlow<List<StudioNode>>(emptyList())
    private val _isLoading = MutableStateFlow(true)

    val uiState: StateFlow<MotionLabUiState> = combine(
        _isLoading,
        _allItems,
        _selectedBrand,
        _selectedCategory,
        _searchQuery,
        _onlyLiveDemos,
        _studioNodes,
    ) { values ->
        val loading = values[0] as Boolean
        @Suppress("UNCHECKED_CAST")
        val items = values[1] as List<CatalogItem>
        val brand = values[2] as BrandId?
        val category = values[3] as String?
        val query = values[4] as String
        val liveOnly = values[5] as Boolean
        @Suppress("UNCHECKED_CAST")
        val studio = values[6] as List<StudioNode>

        val trimmed = query.trim().lowercase()
        val filtered = items.filter { item ->
            val brandOk = brand == null || item.brand == brand
            val catOk = category == null || item.categories.any { it.equals(category, ignoreCase = true) }
            val liveOk = !liveOnly || item.demoKind != DemoKind.THUMB_INSPECTOR
            val queryOk = trimmed.isEmpty() ||
                item.title.lowercase().contains(trimmed) ||
                item.name.lowercase().contains(trimmed) ||
                item.description.lowercase().contains(trimmed) ||
                item.categories.any { it.lowercase().contains(trimmed) }
            brandOk && catOk && liveOk && queryOk
        }

        val allCats = items.flatMap { it.categories }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(14)
            .map { it.key }

        val counts = BrandId.entries.associateWith { b -> items.count { it.brand == b } }

        MotionLabUiState(
            isLoading = loading,
            allItems = items,
            filteredItems = filtered,
            selectedBrand = brand,
            selectedCategory = category,
            searchQuery = query,
            onlyLiveDemos = liveOnly,
            categories = allCats,
            brandCounts = counts,
            studioNodes = studio,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MotionLabUiState())

    init {
        viewModelScope.launch {
            val loaded = repository.loadCatalog()
            _allItems.value = loaded

            val savedJson = prefs.studioBoardJson.first()
            val parsedNodes = prefs.parseStudioNodes(savedJson)
            if (parsedNodes.isNotEmpty()) {
                _studioNodes.value = parsedNodes
            } else {
                // Seed Studio with 3 signature blocks across registries (including wide Stats 1:1 proof)
                val defaults = listOfNotNull(
                    loaded.firstOrNull { it.id == "bencho:like" },
                    loaded.firstOrNull { it.id == "blocksso:stats-01" },
                    loaded.firstOrNull { it.id == "beui:tabs" },
                ).map { item ->
                    StudioNode(
                        instanceId = UUID.randomUUID().toString(),
                        itemId = item.id,
                    )
                }
                _studioNodes.value = defaults
                prefs.saveStudioNodes(defaults)
            }
            _isLoading.value = false
        }
    }

    fun toggleTheme() {
        viewModelScope.launch {
            prefs.setDarkTheme(!isDarkTheme.value)
        }
    }

    fun selectBrand(brand: BrandId?) {
        _selectedBrand.value = brand
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun toggleLiveOnly() {
        _onlyLiveDemos.value = !_onlyLiveDemos.value
    }

    fun findItemById(id: String): CatalogItem? =
        _allItems.value.firstOrNull { it.id == id }

    suspend fun loadSource(item: CatalogItem): String =
        repository.loadSourceText(item)

    suspend fun loadThumbnail(path: String): Bitmap? =
        repository.loadThumbnail(path)

    fun addBlockToStudio(item: CatalogItem) {
        val node = StudioNode(
            instanceId = UUID.randomUUID().toString(),
            itemId = item.id,
        )
        val next = _studioNodes.value + node
        updateStudioNodes(next)
    }

    fun removeStudioNode(instanceId: String) {
        updateStudioNodes(_studioNodes.value.filterNot { it.instanceId == instanceId })
    }

    fun moveStudioNode(instanceId: String, delta: Int) {
        val list = _studioNodes.value.toMutableList()
        val idx = list.indexOfFirst { it.instanceId == instanceId }
        val target = idx + delta
        if (idx < 0 || target !in list.indices) return
        val removed = list.removeAt(idx)
        list.add(target, removed)
        updateStudioNodes(list)
    }

    fun updateNodeWidth(instanceId: String, widthDp: Int?) {
        updateStudioNodes(
            _studioNodes.value.map {
                if (it.instanceId == instanceId) it.copy(stageWidthOverrideDp = widthDp) else it
            }
        )
    }

    fun updateNodeTokens(instanceId: String, tokens: BlockTokens) {
        updateStudioNodes(
            _studioNodes.value.map {
                if (it.instanceId == instanceId) it.copy(tokens = tokens) else it
            }
        )
    }

    fun updateNodeSpring(instanceId: String, spring: SpringParams) {
        updateStudioNodes(
            _studioNodes.value.map {
                if (it.instanceId == instanceId) it.copy(springParams = spring) else it
            }
        )
    }

    fun updateNodePiece(instanceId: String, pieceId: String, path: String, text: String?, colorHex: String?) {
        updateStudioNodes(
            _studioNodes.value.map { node ->
                if (node.instanceId != instanceId) return@map node
                val filtered = node.pieceEdits.filterNot { it.pieceId == pieceId }
                val updated = filtered + PieceEdit(pieceId = pieceId, path = path, text = text, colorHex = colorHex)
                node.copy(pieceEdits = updated)
            }
        )
    }

    fun buildExport(node: StudioNode, item: CatalogItem): ExportBundle =
        BlockExporter.generateBundle(node, item)

    fun saveBundleZip(bundle: ExportBundle): Boolean {
        val bytes = BlockExporter.buildZipBytes(bundle)
        return BlockExporter.saveToDownloads(
            context = getApplication(),
            fileName = "${bundle.folderName}.zip",
            mimeType = "application/zip",
            bytes = bytes,
        )
    }

    fun saveSingleHtml(bundle: ExportBundle): Boolean {
        return BlockExporter.saveToDownloads(
            context = getApplication(),
            fileName = "${bundle.folderName}.html",
            mimeType = "text/html",
            bytes = bundle.singleFileHtml.toByteArray(Charsets.UTF_8),
        )
    }

    private fun updateStudioNodes(next: List<StudioNode>) {
        _studioNodes.value = next
        viewModelScope.launch {
            prefs.saveStudioNodes(next)
        }
    }
}
