package com.motionlab.app.model

enum class BrandId(
    val id: String,
    val displayName: String,
    val defaultFrameWidthDp: Int,
    val registryPrefix: String,
    val homepage: String,
) {
    BEUI("beui", "beUI", 640, "@beui", "https://beui.dev"),
    BENCHO("bencho", "Bencho", 520, "@bencho", "https://bencho.dev"),
    BLOCKSSO("blocksso", "blocks.so", 600, "@blocks-so", "https://blocks.so"),
    REACTBITS("reactbits", "React Bits", 720, "@react-bits", "https://reactbits.dev");

    companion object {
        fun fromId(id: String): BrandId = entries.firstOrNull { it.id == id } ?: BEUI
    }
}

enum class DemoKind(val label: String) {
    LIKE_BURST("Like Burst & Odometer"),
    ADAPTIVE_STEPPER("Adaptive Stepper"),
    TABS_GLIDE("Spring Pill Tabs"),
    SLIDE_CONFIRM("Slide to Confirm"),
    LIQUID_TOGGLE("Liquid Toggle"),
    WAKE_SLIDER("Wake Impulse Slider"),
    CHECKLIST_STRIKE("Checklist Strike"),
    BLUR_SPLIT_TEXT("Kinetic Typography"),
    MAGNIFYING_DOCK("Magnifying Dock"),
    TILT_CARD("3D Tilt & Card Swap"),
    STATS_GRID("1:1 Wide Stats Grid"),
    LOGIN_FORM("Auth Form Block"),
    TIMELINE_SCRUB("Scrubbable Timeline"),
    COMMAND_PALETTE("Command Palette"),
    PULL_REFRESH("Spring Tether & Pull"),
    THUMB_INSPECTOR("Source & Reference Frame")
}

data class SourceFile(
    val path: String,
    val target: String,
    val content: String?,
)

data class CatalogItem(
    val id: String,
    val name: String,
    val title: String,
    val description: String,
    val brand: BrandId,
    val author: String,
    val categories: List<String>,
    val dependencies: List<String>,
    val registryDependencies: List<String>,
    val frameWidthDp: Int,
    val demoKind: DemoKind,
    val thumbnailAssetPath: String?,
    val sourcePreviewPath: String?,
    val itemJsonAssetPath: String?,
    val inlineFiles: List<SourceFile>,
    val docsUrl: String?,
    val installCommand: String,
    val isFeaturedWorkshop: Boolean = false,
)

data class SpringParams(
    val stiffness: Float = 170f,
    val damping: Float = 16f,
    val mass: Float = 1f,
    val durationMs: Int = 500,
)

data class BlockTokens(
    val bgHex: String = "#141418",
    val fgHex: String = "#F4F4F5",
    val mutedHex: String = "#94949E",
    val accentHex: String = "#7C5CFF",
    val radiusDp: Int = 16,
    val leading: Float = 1.45f,
    val trackingEm: Float = -0.01f,
)

data class PieceEdit(
    val pieceId: String,
    val path: String,
    val text: String? = null,
    val colorHex: String? = null,
)

data class StudioNode(
    val instanceId: String,
    val itemId: String,
    val stageWidthOverrideDp: Int? = null, // null = block default, else 375, 768, 1280
    val tokens: BlockTokens = BlockTokens(),
    val springParams: SpringParams = SpringParams(),
    val pieceEdits: List<PieceEdit> = emptyList(),
)
