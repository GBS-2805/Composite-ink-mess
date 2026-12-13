package com.motionlab.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.motionlab.app.R
import com.motionlab.app.export.ExportBundle
import com.motionlab.app.model.BlockTokens
import com.motionlab.app.model.CatalogItem
import com.motionlab.app.model.SpringParams
import com.motionlab.app.model.StudioNode
import com.motionlab.app.physics.SpringEngine
import com.motionlab.app.ui.MotionLabUiState
import com.motionlab.app.ui.components.TrueOneToOneStage
import com.motionlab.app.ui.demos.WorkshopDemoHost
import com.motionlab.app.ui.demos.parseHexColor
import com.motionlab.app.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioEditorScreen(
    uiState: MotionLabUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onAddBlock: (CatalogItem) -> Unit,
    onRemoveNode: (String) -> Unit,
    onMoveNode: (String, Int) -> Unit,
    onUpdateWidth: (String, Int?) -> Unit,
    onUpdateTokens: (String, BlockTokens) -> Unit,
    onUpdateSpring: (String, SpringParams) -> Unit,
    onUpdatePiece: (String, String, String, String?, String?) -> Unit,
    onOpenWorkshop: (CatalogItem) -> Unit,
    buildExport: (StudioNode, CatalogItem) -> ExportBundle,
    saveZip: (ExportBundle) -> Boolean,
    saveSingleHtml: (ExportBundle) -> Boolean,
    loadThumbnail: suspend (String) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showPickerSheet by remember { mutableStateOf(false) }
    var editingNodeId by remember { mutableStateOf<String?>(null) }
    var exportingPair by remember { mutableStateOf<Pair<StudioNode, CatalogItem>?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.studio_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "${uiState.studioNodes.size} stacked 1:1 blocks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = { showPickerSheet = true },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("studio_add_block_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.studio_add_block))
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.toggle_theme_cd),
                    )
                }
            }
        }

        if (uiState.studioNodes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                    Text(stringResource(R.string.studio_empty_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.studio_empty_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(
                    items = uiState.studioNodes,
                    key = { _, node -> node.instanceId },
                ) { index, node ->
                    val item = uiState.allItems.firstOrNull { it.id == node.itemId }
                    if (item != null) {
                        StudioNodeCard(
                            node = node,
                            item = item,
                            canMoveUp = index > 0,
                            canMoveDown = index < uiState.studioNodes.lastIndex,
                            onMoveUp = { onMoveNode(node.instanceId, -1) },
                            onMoveDown = { onMoveNode(node.instanceId, 1) },
                            onRemove = { onRemoveNode(node.instanceId) },
                            onSelectWidth = { onUpdateWidth(node.instanceId, it) },
                            onEditTokens = { editingNodeId = node.instanceId },
                            onExport = { exportingPair = node to item },
                            onOpenWorkshop = { onOpenWorkshop(item) },
                            loadThumbnail = loadThumbnail,
                        )
                    }
                }
            }
        }
    }

    // Add Block Picker Modal
    if (showPickerSheet) {
        var pickerQuery by remember { mutableStateOf("") }
        val matches = remember(pickerQuery, uiState.allItems) {
            val q = pickerQuery.trim().lowercase()
            if (q.isEmpty()) uiState.allItems.take(60)
            else uiState.allItems.filter {
                it.title.lowercase().contains(q) ||
                    it.brand.displayName.lowercase().contains(q) ||
                    it.name.lowercase().contains(q)
            }.take(60)
        }
        ModalBottomSheet(
            onDismissRequest = { showPickerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Add Block to Studio", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    placeholder = { Text("Filter catalogue blocks…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(matches, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onAddBlock(item)
                                    showPickerSheet = false
                                }
                                .testTag("picker_item_${item.name}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        text = "${item.brand.displayName} · ${item.frameWidthDp}dp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(Icons.Rounded.Add, contentDescription = "Add ${item.title}")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Tokens & Pieces Editor Modal
    val editingNode = uiState.studioNodes.firstOrNull { it.instanceId == editingNodeId }
    if (editingNode != null) {
        val editingItem = uiState.allItems.firstOrNull { it.id == editingNode.itemId }
        val currentTitle = editingNode.pieceEdits.firstOrNull { it.pieceId == "p1" }?.text ?: editingItem?.title.orEmpty()
        val currentDesc = editingNode.pieceEdits.firstOrNull { it.pieceId == "p2" }?.text ?: editingItem?.description.orEmpty()
        var titleDraft by remember(editingNode.instanceId) { mutableStateOf(currentTitle) }
        var descDraft by remember(editingNode.instanceId) { mutableStateOf(currentDesc) }

        ModalBottomSheet(
            onDismissRequest = { editingNodeId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Block Tokens & Piece Overrides", style = MaterialTheme.typography.titleMedium)

                Text("Accent Swatch", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("#8B6EFF", "#3DD6A4", "#F5A524", "#E5484D", "#38BDF8", "#5B3DF5").forEach { hex ->
                        val c = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                        val selected = editingNode.tokens.accentHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    onUpdateTokens(editingNode.instanceId, editingNode.tokens.copy(accentHex = hex))
                                }
                        )
                    }
                }

                Text("Corner Radius (${editingNode.tokens.radiusDp}dp)", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = editingNode.tokens.radiusDp.toFloat(),
                    onValueChange = {
                        onUpdateTokens(editingNode.instanceId, editingNode.tokens.copy(radiusDp = it.roundToInt()))
                    },
                    valueRange = 4f..32f,
                )

                Text(
                    text = String.format(Locale.US, "Line Leading (%.2f)", editingNode.tokens.leading),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = editingNode.tokens.leading,
                    onValueChange = {
                        onUpdateTokens(editingNode.instanceId, editingNode.tokens.copy(leading = it))
                    },
                    valueRange = 1.1f..1.9f,
                )

                Text("Spring Preset", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpringEngine.PRESETS.forEach { preset ->
                        FilterChip(
                            selected = editingNode.springParams.stiffness == preset.params.stiffness,
                            onClick = { onUpdateSpring(editingNode.instanceId, preset.params) },
                            label = { Text(preset.name) },
                        )
                    }
                }

                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = {
                        titleDraft = it
                        onUpdatePiece(editingNode.instanceId, "p1", ".ml-p1", it, null)
                    },
                    label = { Text("Piece p1 · Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = descDraft,
                    onValueChange = {
                        descDraft = it
                        onUpdatePiece(editingNode.instanceId, "p2", ".ml-p2", it, null)
                    },
                    label = { Text("Piece p2 · Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { editingNodeId = null },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Done")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Export Contract v1 Modal
    val activeExport = exportingPair
    if (activeExport != null) {
        val (node, item) = activeExport
        val bundle = remember(node, item) { buildExport(node, item) }
        var exportTab by remember { mutableIntStateOf(0) }
        val activeCode = when (exportTab) {
            0 -> bundle.blockCss
            1 -> bundle.indexHtml
            else -> bundle.manifestJson
        }

        ModalBottomSheet(
            onDismissRequest = { exportingPair = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.export_bundle_title), style = MaterialTheme.typography.titleMedium)

                TabRow(selectedTabIndex = exportTab) {
                    Tab(selected = exportTab == 0, onClick = { exportTab = 0 }, text = { Text("block.css") })
                    Tab(selected = exportTab == 1, onClick = { exportTab = 1 }, text = { Text("index.html") })
                    Tab(selected = exportTab == 2, onClick = { exportTab = 2 }, text = { Text("block.json") })
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp),
                ) {
                    Text(
                        text = activeCode,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("Motion Lab Export", activeCode))
                            Toast.makeText(context, context.getString(R.string.copied_toast), Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            val ok = saveZip(bundle)
                            Toast.makeText(
                                context,
                                context.getString(if (ok) R.string.export_saved_toast else R.string.export_failed_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_save_zip_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save .zip")
                    }
                    OutlinedButton(
                        onClick = {
                            val ok = saveSingleHtml(bundle)
                            Toast.makeText(
                                context,
                                context.getString(if (ok) R.string.export_saved_toast else R.string.export_failed_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_save_html_button"),
                    ) {
                        Text("Save .html")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StudioNodeCard(
    node: StudioNode,
    item: CatalogItem,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onSelectWidth: (Int?) -> Unit,
    onEditTokens: () -> Unit,
    onExport: () -> Unit,
    onOpenWorkshop: () -> Unit,
    loadThumbnail: suspend (String) -> Bitmap?,
) {
    val thumb by produceState<Bitmap?>(initialValue = null, key1 = item.thumbnailAssetPath) {
        value = item.thumbnailAssetPath?.let { loadThumbnail(it) }
    }
    val effectiveWidth = node.stageWidthOverrideDp ?: item.frameWidthDp
    val customTitle = node.pieceEdits.firstOrNull { it.pieceId == "p1" }?.text
    val customDesc = node.pieceEdits.firstOrNull { it.pieceId == "p2" }?.text

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .testTag("studio_node_${item.name}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customTitle ?: item.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.brand.displayName} · k=${node.springParams.stiffness.roundToInt()} c=${node.springParams.damping.roundToInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove from studio")
                    }
                }
            }

            // Responsive Width Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val widths = listOf<Pair<Int?, String>>(
                    null to "Default (${item.frameWidthDp}dp)",
                    375 to "375dp",
                    768 to "768dp",
                    1280 to "1280dp",
                )
                widths.forEach { (w, label) ->
                    FilterChip(
                        selected = node.stageWidthOverrideDp == w,
                        onClick = { onSelectWidth(w) },
                        label = { Text(label) },
                    )
                }
            }

            TrueOneToOneStage(frameWidthDp = effectiveWidth) {
                WorkshopDemoHost(
                    item = item,
                    springParams = node.springParams,
                    tokens = node.tokens,
                    scrubProgress = null,
                    autoplayTick = 0,
                    thumbnailBitmap = thumb,
                    customTitle = customTitle,
                    customDescription = customDesc,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEditTokens,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio_edit_tokens_${item.name}"),
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tokens")
                }
                OutlinedButton(
                    onClick = onOpenWorkshop,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Workshop")
                }
                Button(
                    onClick = onExport,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio_export_${item.name}"),
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export")
                }
            }
        }
    }
}
