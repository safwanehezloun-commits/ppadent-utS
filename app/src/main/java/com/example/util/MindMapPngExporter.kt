package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.domain.model.MindMapData
import com.example.domain.model.RecallStatus
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

data class MindMapPngPalette(
    val background: Int,
    val surface: Int,
    val primary: Int,
    val onPrimary: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val outline: Int,
    val knownDot: Int,
    val reviewDot: Int,
    val branchColors: List<Int>
)

object MindMapPngExporter {

    private const val MAX_BITMAP_WIDTH = 2400f
    private const val MAX_BITMAP_HEIGHT = 4000f

    fun renderToPngBytes(
        mapData: MindMapData,
        palette: MindMapPngPalette,
        collapsedBranchIds: Set<String> = emptySet()
    ): ByteArray {
        val margin = 48f
        val rootW = 300f
        val rootH = 128f
        val branchW = 330f
        val branchH = 98f
        val leafW = 460f
        val leafH = 80f
        val colGap = 110f
        val leafGap = 20f
        val branchGap = 38f

        val col1X = margin
        val col2X = col1X + rootW + colGap
        val col3X = col2X + branchW + colGap

        data class LayoutLeaf(val label: String, val status: RecallStatus, val x: Float, val y: Float)
        data class LayoutBranch(
            val title: String,
            val subtitle: String,
            val color: Int,
            val x: Float,
            val y: Float,
            val leaves: List<LayoutLeaf>
        )

        val defaultColors = listOf(
            Color.rgb(15, 118, 110),
            Color.rgb(37, 99, 235),
            Color.rgb(124, 58, 237),
            Color.rgb(217, 119, 6),
            Color.rgb(220, 38, 38)
        )
        val branchPalette = palette.branchColors.ifEmpty { defaultColors }

        var cursorY = margin + 96f // room for header banner
        val branches = mapData.branches.mapIndexed { idx, branch ->
            val color = branchPalette[idx % branchPalette.size]
            val visibleLeaves = if (branch.id in collapsedBranchIds) emptyList() else branch.leaves
            val blockH = if (visibleLeaves.isEmpty()) branchH
            else visibleLeaves.size * leafH + (visibleLeaves.size - 1) * leafGap
            val bY = cursorY + (blockH - branchH) / 2f
            val leafLayouts = visibleLeaves.mapIndexed { lIdx, leaf ->
                LayoutLeaf(
                    label = leaf.label,
                    status = leaf.status,
                    x = col3X,
                    y = cursorY + lIdx * (leafH + leafGap)
                )
            }
            cursorY += max(blockH, branchH) + branchGap
            LayoutBranch(
                title = branch.title,
                subtitle = "${branch.knownCount}/${branch.totalCount} متقنة",
                color = color,
                x = col2X,
                y = bY,
                leaves = leafLayouts
            )
        }

        val rawWidth = col3X + leafW + margin
        val rawHeight = max(cursorY + margin, 520f)
        val rootY = ((rawHeight + 96f) - rootH) / 2f

        val scale = min(
            1f,
            min(MAX_BITMAP_WIDTH / rawWidth, MAX_BITMAP_HEIGHT / rawHeight)
        )
        val bmpW = ceil(rawWidth * scale).toInt().coerceAtLeast(320)
        val bmpH = ceil(rawHeight * scale).toInt().coerceAtLeast(240)

        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(palette.background)
        canvas.save()
        canvas.scale(scale, scale)

        // Subtle dot grid background
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(28, Color.red(palette.outline), Color.green(palette.outline), Color.blue(palette.outline))
        }
        var gx = 32f
        while (gx < rawWidth) {
            var gy = 32f
            while (gy < rawHeight) {
                canvas.drawCircle(gx, gy, 2.2f, dotPaint)
                gy += 36f
            }
            gx += 36f
        }

        // Header line
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 18f
        }
        canvas.drawText(
            "خريطة ذهنية • ${mapData.rootTitle}".take(70),
            margin,
            margin + 24f,
            headerPaint
        )
        canvas.drawText(
            "${mapData.branches.size} محاور • ${mapData.totalCards} بطاقة • ${(mapData.masteryRatio * 100).toInt()}% إتقان • بطاقاتي",
            margin,
            margin + 54f,
            subHeaderPaint
        )

        // Connector Bezier lines
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val rootAnchorX = col1X + rootW
        val rootAnchorY = rootY + rootH / 2f

        branches.forEach { b ->
            val bStartX = b.x
            val bCenterY = b.y + branchH / 2f
            val ctrlDelta = (bStartX - rootAnchorX) * 0.5f

            strokePaint.color = Color.argb(190, Color.red(b.color), Color.green(b.color), Color.blue(b.color))
            strokePaint.strokeWidth = 5f
            val rootPath = Path().apply {
                moveTo(rootAnchorX, rootAnchorY)
                cubicTo(
                    rootAnchorX + ctrlDelta, rootAnchorY,
                    bStartX - ctrlDelta, bCenterY,
                    bStartX, bCenterY
                )
            }
            canvas.drawPath(rootPath, strokePaint)

            val bEndX = b.x + branchW
            strokePaint.color = Color.argb(120, Color.red(b.color), Color.green(b.color), Color.blue(b.color))
            strokePaint.strokeWidth = 3.2f
            b.leaves.forEach { leaf ->
                val lCenterY = leaf.y + leafH / 2f
                val lCtrl = (leaf.x - bEndX) * 0.5f
                val leafPath = Path().apply {
                    moveTo(bEndX, bCenterY)
                    cubicTo(
                        bEndX + lCtrl, bCenterY,
                        leaf.x - lCtrl, lCenterY,
                        leaf.x, lCenterY
                    )
                }
                canvas.drawPath(leafPath, strokePaint)
            }
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // Root node
        val rootRect = RectF(col1X, rootY, col1X + rootW, rootY + rootH)
        fillPaint.color = palette.primary
        canvas.drawRoundRect(rootRect, 26f, 26f, fillPaint)
        drawWrappedText(
            canvas = canvas,
            text = mapData.rootTitle,
            rect = RectF(rootRect.left + 18f, rootRect.top + 16f, rootRect.right - 18f, rootRect.bottom - 38f),
            color = palette.onPrimary,
            textSize = 24f,
            bold = true,
            maxLines = 2
        )
        drawWrappedText(
            canvas = canvas,
            text = "${mapData.knownCards}/${mapData.totalCards} متقنة",
            rect = RectF(rootRect.left + 18f, rootRect.bottom - 36f, rootRect.right - 18f, rootRect.bottom - 10f),
            color = Color.argb(220, Color.red(palette.onPrimary), Color.green(palette.onPrimary), Color.blue(palette.onPrimary)),
            textSize = 16f,
            bold = false,
            maxLines = 1
        )

        // Branch nodes & leaf nodes
        branches.forEach { b ->
            val bRect = RectF(b.x, b.y, b.x + branchW, b.y + branchH)
            fillPaint.color = palette.surface
            canvas.drawRoundRect(bRect, 20f, 20f, fillPaint)
            borderPaint.color = b.color
            borderPaint.strokeWidth = 3.5f
            canvas.drawRoundRect(bRect, 20f, 20f, borderPaint)

            // Branch accent dot
            fillPaint.color = b.color
            canvas.drawCircle(bRect.left + 22f, bRect.centerY(), 8f, fillPaint)

            drawWrappedText(
                canvas = canvas,
                text = b.title,
                rect = RectF(bRect.left + 40f, bRect.top + 14f, bRect.right - 16f, bRect.bottom - 36f),
                color = palette.onSurface,
                textSize = 20f,
                bold = true,
                maxLines = 1
            )
            drawWrappedText(
                canvas = canvas,
                text = b.subtitle,
                rect = RectF(bRect.left + 40f, bRect.bottom - 36f, bRect.right - 16f, bRect.bottom - 10f),
                color = palette.onSurfaceVariant,
                textSize = 15f,
                bold = false,
                maxLines = 1
            )

            b.leaves.forEach { leaf ->
                val lRect = RectF(leaf.x, leaf.y, leaf.x + leafW, leaf.y + leafH)
                fillPaint.color = palette.surface
                canvas.drawRoundRect(lRect, 14f, 14f, fillPaint)
                borderPaint.color = Color.argb(120, Color.red(b.color), Color.green(b.color), Color.blue(b.color))
                borderPaint.strokeWidth = 2f
                canvas.drawRoundRect(lRect, 14f, 14f, borderPaint)

                val dotColor = when (leaf.status) {
                    RecallStatus.KNOWN -> palette.knownDot
                    RecallStatus.NEEDS_REVIEW -> palette.reviewDot
                    else -> palette.outline
                }
                fillPaint.color = dotColor
                canvas.drawCircle(lRect.left + 20f, lRect.centerY(), 6.5f, fillPaint)

                drawWrappedText(
                    canvas = canvas,
                    text = leaf.label,
                    rect = RectF(lRect.left + 36f, lRect.top + 10f, lRect.right - 16f, lRect.bottom - 10f),
                    color = palette.onSurface,
                    textSize = 17f,
                    bold = false,
                    maxLines = 2
                )
            }
        }

        canvas.restore()

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        rect: RectF,
        color: Int,
        textSize: Float,
        bold: Boolean,
        maxLines: Int
    ) {
        val availW = rect.width().toInt().coerceAtLeast(24)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
        val clean = text.replace('\n', ' ').trim()
        val staticLayout = StaticLayout.Builder.obtain(clean, 0, clean.length, tp, availW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(maxLines)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        val dy = rect.top + ((rect.height() - staticLayout.height) / 2f).coerceAtLeast(0f)
        canvas.save()
        canvas.translate(rect.left, dy)
        staticLayout.draw(canvas)
        canvas.restore()
    }
}
