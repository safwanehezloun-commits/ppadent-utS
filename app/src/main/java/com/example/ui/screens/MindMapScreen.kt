package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.toArgb
import com.example.domain.model.CardWithReview
import com.example.domain.model.MindMapBranch
import com.example.domain.model.MindMapData
import com.example.domain.model.MindMapGrouping
import com.example.domain.model.MindMapLeaf
import com.example.domain.model.RecallStatus
import com.example.pipeline.MindMapGenerator
import com.example.ui.components.BidiText
import com.example.ui.theme.LocalStudyColors
import com.example.util.MindMapPngPalette
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MindMapScreen(
    deckId: String,
    deckTitle: String,
    cards: List<CardWithReview>,
    onBack: () -> Unit,
    onJumpToCard: (Int) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onSpeak: (String) -> Unit,
    onCopyMessage: (String) -> Unit,
    initialViewport: Triple<Float, Float, Float> = Triple(0.92f, 24f, 24f),
    onViewportChanged: (scale: Float, offsetX: Float, offsetY: Float) -> Unit = { _, _, _ -> },
    onExportPng: (MindMapData, MindMapPngPalette, Set<String>) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val clipboard = LocalClipboardManager.current
    val studyColors = LocalStudyColors.current
    val colorScheme = MaterialTheme.colorScheme
    var grouping by remember { mutableStateOf(MindMapGrouping.AUTO_SECTION) }
    var isOutlineView by remember { mutableStateOf(false) }
    var collapsedBranchIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedLeaf by remember { mutableStateOf<MindMapLeaf?>(null) }

    val mapData = remember(deckId, deckTitle, cards, grouping) {
        MindMapGenerator.build(deckId, deckTitle, cards, grouping)
    }

    // Keep bottom sheet leaf favorite/status fresh when cards flow updates
    val liveSelectedLeaf = remember(selectedLeaf, cards) {
        selectedLeaf?.let { sel ->
            cards.firstOrNull { it.id == sel.cardId }?.let { fresh ->
                sel.copy(isFavorite = fresh.isFavorite, status = fresh.recallStatus)
            } ?: sel
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    BidiText(
                        text = "خريطة ذهنية • $deckTitle",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Text(
                        text = "${mapData.branches.size} محاور • ${mapData.totalCards} عقدة • ${(mapData.masteryRatio * 100).toInt()}% إتقان",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("mindmap_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
            },
            actions = {
                IconButton(
                    onClick = { isOutlineView = !isOutlineView },
                    modifier = Modifier.testTag("mindmap_toggle_view_button")
                ) {
                    Icon(
                        if (isOutlineView) Icons.Rounded.AccountTree else Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = if (isOutlineView) "عرض الخريطة البصرية" else "عرض المخطط الهرمي"
                    )
                }
                IconButton(
                    onClick = {
                        val palette = MindMapPngPalette(
                            background = colorScheme.background.toArgb(),
                            surface = colorScheme.surface.toArgb(),
                            primary = colorScheme.primary.toArgb(),
                            onPrimary = colorScheme.onPrimary.toArgb(),
                            onSurface = colorScheme.onSurface.toArgb(),
                            onSurfaceVariant = colorScheme.onSurfaceVariant.toArgb(),
                            outline = colorScheme.outline.toArgb(),
                            knownDot = studyColors.knownContent.toArgb(),
                            reviewDot = studyColors.reviewContent.toArgb(),
                            branchColors = studyColors.branchColors.map { it.toArgb() }
                        )
                        onExportPng(mapData, palette, collapsedBranchIds)
                    },
                    enabled = mapData.totalCards > 0,
                    modifier = Modifier.testTag("mindmap_export_png_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = "تصدير كصورة PNG")
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(mapData.toMarkdownOutline()))
                        onCopyMessage("تم نسخ المخطط الذهني بصيغة Markdown")
                    },
                    modifier = Modifier.testTag("mindmap_copy_markdown_button")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ المخطط بصيغة Markdown")
                }
            }
        )

        // Grouping chips + Collapse/Expand all
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MindMapGrouping.entries.forEach { option ->
                FilterChip(
                    selected = grouping == option,
                    onClick = {
                        grouping = option
                        collapsedBranchIds = emptySet()
                    },
                    label = { Text(option.labelAr) },
                    modifier = Modifier.testTag("mindmap_group_${option.key}")
                )
            }
            if (mapData.branches.isNotEmpty()) {
                val allCollapsed = collapsedBranchIds.size == mapData.branches.size
                FilterChip(
                    selected = false,
                    onClick = {
                        collapsedBranchIds = if (allCollapsed) emptySet()
                        else mapData.branches.map { it.id }.toSet()
                    },
                    label = { Text(if (allCollapsed) "توسيع الكل" else "طي الكل") }
                )
            }
        }

        if (mapData.totalCards == 0) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لا توجد بطاقات لبناء الخريطة الذهنية بعد.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (isOutlineView) {
            MindMapOutlineView(
                mapData = mapData,
                collapsedBranchIds = collapsedBranchIds,
                onToggleBranch = { id ->
                    collapsedBranchIds = if (id in collapsedBranchIds) collapsedBranchIds - id else collapsedBranchIds + id
                },
                onSelectLeaf = { selectedLeaf = it },
                modifier = Modifier.weight(1f)
            )
        } else {
            InteractiveMindMapCanvas(
                deckId = deckId,
                mapData = mapData,
                branchColors = studyColors.branchColors,
                collapsedBranchIds = collapsedBranchIds,
                initialViewport = initialViewport,
                onViewportChanged = onViewportChanged,
                onToggleBranch = { id ->
                    collapsedBranchIds = if (id in collapsedBranchIds) collapsedBranchIds - id else collapsedBranchIds + id
                },
                onSelectLeaf = { selectedLeaf = it },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (liveSelectedLeaf != null) {
        val leaf = liveSelectedLeaf
        ModalBottomSheet(
            onDismissRequest = { selectedLeaf = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${MindMapGenerator.typeLabelAr(leaf.type)} • ص ${leaf.sourcePage}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row {
                        IconButton(onClick = { onSpeak("${leaf.fullQuestion}. ${leaf.fullAnswer}") }) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = "نطق العقدة")
                        }
                        IconButton(onClick = { onToggleFavorite(leaf.cardId, !leaf.isFavorite) }) {
                            Icon(
                                if (leaf.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "مفضلة",
                                tint = if (leaf.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                BidiText(
                    text = leaf.fullQuestion,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BidiText(
                        text = leaf.fullAnswer,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                if (leaf.evidence.isNotBlank()) {
                    BidiText(
                        text = "الدليل من الدرس: «${leaf.evidence}»",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString("${leaf.fullQuestion}\n${leaf.fullAnswer}"))
                            onCopyMessage("تم نسخ السؤال والجواب")
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نسخ")
                    }
                    Button(
                        onClick = {
                            selectedLeaf = null
                            onJumpToCard(leaf.cardIndex)
                        },
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("mindmap_open_card_button")
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("فتح البطاقة")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private data class PositionedBranch(
    val branch: MindMapBranch,
    val xDp: Float,
    val yDp: Float,
    val leaves: List<PositionedLeaf>,
    val color: Color
)

private data class PositionedLeaf(
    val leaf: MindMapLeaf,
    val xDp: Float,
    val yDp: Float
)

@Composable
private fun InteractiveMindMapCanvas(
    deckId: String,
    mapData: MindMapData,
    branchColors: List<Color>,
    collapsedBranchIds: Set<String>,
    initialViewport: Triple<Float, Float, Float>,
    onViewportChanged: (scale: Float, offsetX: Float, offsetY: Float) -> Unit,
    onToggleBranch: (String) -> Unit,
    onSelectLeaf: (MindMapLeaf) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val studyColors = LocalStudyColors.current
    var scale by remember(deckId) { mutableFloatStateOf(initialViewport.first) }
    var offsetX by remember(deckId) { mutableFloatStateOf(initialViewport.second) }
    var offsetY by remember(deckId) { mutableFloatStateOf(initialViewport.third) }

    val rootWidthDp = 176f
    val rootHeightDp = 76f
    val branchWidthDp = 186f
    val branchHeightDp = 62f
    val leafWidthDp = 212f
    val leafHeightDp = 50f
    val leafGapDp = 14f
    val branchGapDp = 26f
    val col1X = 24f
    val col2X = col1X + rootWidthDp + 64f
    val col3X = col2X + branchWidthDp + 64f

    val layout = remember(mapData, collapsedBranchIds, branchColors) {
        var cursorY = 30f
        val positionedBranches = mapData.branches.mapIndexed { idx, branch ->
            val color = branchColors[idx % branchColors.size]
            val isCollapsed = branch.id in collapsedBranchIds
            val leaves = if (isCollapsed) emptyList() else branch.leaves
            val blockHeight = if (leaves.isEmpty()) branchHeightDp
            else leaves.size * leafHeightDp + (leaves.size - 1) * leafGapDp
            val branchY = cursorY + (blockHeight - branchHeightDp) / 2f
            val leafItems = leaves.mapIndexed { leafIdx, leaf ->
                PositionedLeaf(
                    leaf = leaf,
                    xDp = col3X,
                    yDp = cursorY + leafIdx * (leafHeightDp + leafGapDp)
                )
            }
            cursorY += blockHeight.coerceAtLeast(branchHeightDp) + branchGapDp
            PositionedBranch(branch, col2X, branchY, leafItems, color)
        }
        val totalHeight = cursorY.coerceAtLeast(260f)
        val rootY = (totalHeight - rootHeightDp) / 2f
        Triple(positionedBranches, rootY, totalHeight)
    }

    val (positionedBranches, rootY, totalHeightDp) = layout

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(deckId) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.42f, 2.0f)
                    offsetX += pan.x
                    offsetY += pan.y
                    onViewportChanged(scale, offsetX, offsetY)
                }
            }
            .testTag("mindmap_canvas")
    ) {
        // Use LTR coordinate space for deterministic node-to-Bezier line alignment
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    )
                    .size(width = (col3X + leafWidthDp + 80f).dp, height = (totalHeightDp + 80f).dp)
            ) {
                // Curved Bezier connector lines
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rootAnchorX = with(density) { (col1X + rootWidthDp).dp.toPx() }
                    val rootAnchorY = with(density) { (rootY + rootHeightDp / 2f).dp.toPx() }
                    val branchW = with(density) { branchWidthDp.dp.toPx() }
                    val branchH = with(density) { branchHeightDp.dp.toPx() }
                    val leafH = with(density) { leafHeightDp.dp.toPx() }

                    positionedBranches.forEach { pb ->
                        val bStartX = with(density) { pb.xDp.dp.toPx() }
                        val bStartY = with(density) { pb.yDp.dp.toPx() } + branchH / 2f
                        val ctrlDelta = (bStartX - rootAnchorX) * 0.5f

                        val rootPath = Path().apply {
                            moveTo(rootAnchorX, rootAnchorY)
                            cubicTo(
                                rootAnchorX + ctrlDelta, rootAnchorY,
                                bStartX - ctrlDelta, bStartY,
                                bStartX, bStartY
                            )
                        }
                        drawPath(
                            path = rootPath,
                            color = pb.color.copy(alpha = 0.72f),
                            style = Stroke(width = with(density) { 2.6.dp.toPx() }, cap = StrokeCap.Round)
                        )

                        val bEndX = bStartX + branchW
                        pb.leaves.forEach { pl ->
                            val lX = with(density) { pl.xDp.dp.toPx() }
                            val lY = with(density) { pl.yDp.dp.toPx() } + leafH / 2f
                            val lCtrl = (lX - bEndX) * 0.52f
                            val leafPath = Path().apply {
                                moveTo(bEndX, bStartY)
                                cubicTo(
                                    bEndX + lCtrl, bStartY,
                                    lX - lCtrl, lY,
                                    lX, lY
                                )
                            }
                            drawPath(
                                path = leafPath,
                                color = pb.color.copy(alpha = 0.45f),
                                style = Stroke(width = with(density) { 1.8.dp.toPx() }, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // Root Node
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                with(density) { col1X.dp.toPx() }.roundToInt(),
                                with(density) { rootY.dp.toPx() }.roundToInt()
                            )
                        }
                        .size(width = rootWidthDp.dp, height = rootHeightDp.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = mapData.rootTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${mapData.knownCards}/${mapData.totalCards} متقنة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }

                // Branch Nodes + Leaf Nodes
                positionedBranches.forEach { pb ->
                    val isCollapsed = pb.branch.id in collapsedBranchIds
                    Surface(
                        onClick = { onToggleBranch(pb.branch.id) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.8.dp, pb.color),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    with(density) { pb.xDp.dp.toPx() }.roundToInt(),
                                    with(density) { pb.yDp.dp.toPx() }.roundToInt()
                                )
                            }
                            .size(width = branchWidthDp.dp, height = branchHeightDp.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(pb.color)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pb.branch.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pb.branch.knownCount}/${pb.branch.totalCount} بطاقة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                contentDescription = if (isCollapsed) "توسيع" else "طي",
                                tint = pb.color,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    pb.leaves.forEach { pl ->
                        val statusColor = when (pl.leaf.status) {
                            RecallStatus.KNOWN -> studyColors.knownContent
                            RecallStatus.NEEDS_REVIEW -> studyColors.reviewContent
                            else -> MaterialTheme.colorScheme.outline
                        }
                        Surface(
                            onClick = { onSelectLeaf(pl.leaf) },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, pb.color.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        with(density) { pl.xDp.dp.toPx() }.roundToInt(),
                                        with(density) { pl.yDp.dp.toPx() }.roundToInt()
                                    )
                                }
                                .size(width = leafWidthDp.dp, height = leafHeightDp.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                BidiText(
                                    text = pl.leaf.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 2,
                                    modifier = Modifier.weight(1f)
                                )
                                if (pl.leaf.isFavorite) {
                                    Icon(
                                        Icons.Rounded.Favorite,
                                        contentDescription = "مفضلة",
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Zoom controls pill (48dp touch targets)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    scale = (scale - 0.16f).coerceAtLeast(0.42f)
                    onViewportChanged(scale, offsetX, offsetY)
                }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "تصغير")
                }
                IconButton(onClick = {
                    scale = 0.92f
                    offsetX = 24f
                    offsetY = 24f
                    onViewportChanged(scale, offsetX, offsetY)
                }) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "إعادة الضبط")
                }
                IconButton(onClick = {
                    scale = (scale + 0.16f).coerceAtMost(2.0f)
                    onViewportChanged(scale, offsetX, offsetY)
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "تكبير")
                }
            }
        }
    }
}

@Composable
private fun MindMapOutlineView(
    mapData: MindMapData,
    collapsedBranchIds: Set<String>,
    onToggleBranch: (String) -> Unit,
    onSelectLeaf: (MindMapLeaf) -> Unit,
    modifier: Modifier = Modifier
) {
    val studyColors = LocalStudyColors.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(mapData.branches, key = { it.id }) { branch ->
            val color = studyColors.branchColors[branch.colorIndex % studyColors.branchColors.size]
            val isCollapsed = branch.id in collapsedBranchIds

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleBranch(branch.id) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = branch.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            LinearProgressIndicator(
                                progress = { branch.masteryRatio },
                                color = color,
                                trackColor = color.copy(alpha = 0.16f),
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
                            )
                        }
                        Text(
                            text = "${branch.knownCount}/${branch.totalCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                            contentDescription = null,
                            tint = color
                        )
                    }
                    AnimatedVisibility(visible = !isCollapsed) {
                        Column(
                            modifier = Modifier.padding(start = 18.dp, end = 14.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            branch.leaves.forEach { leaf ->
                                val statusColor = when (leaf.status) {
                                    RecallStatus.KNOWN -> studyColors.knownContent
                                    RecallStatus.NEEDS_REVIEW -> studyColors.reviewContent
                                    else -> MaterialTheme.colorScheme.outline
                                }
                                Surface(
                                    onClick = { onSelectLeaf(leaf) },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(statusColor)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            BidiText(
                                                text = leaf.fullQuestion,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                maxLines = 2
                                            )
                                            BidiText(
                                                text = leaf.fullAnswer,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = "ص ${leaf.sourcePage}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
