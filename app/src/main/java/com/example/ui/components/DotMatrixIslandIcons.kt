package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class DotMatrixGlyph {
    LOCK,
    CLOCK,
    BELL_OFF,
    FLAME,
    TROPHY,
    BOLT,
    APPS,
    SNOOZE,
    CHECK,
    SPARKLE
}

/**
 * Crisp high-DPI 7x7 circular LED dot-matrix icons for the authentic Nothing-inspired Dot Theme.
 * Each lit pixel renders with a subtle soft bloom halo + razor-sharp circular core for a "4K" look.
 */
@Composable
fun DotMatrixGlyphIcon(
    glyph: DotMatrixGlyph,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    unlitAlpha: Float = 0.08f
) {
    val pattern = dotPatternFor(glyph)
    Canvas(
        modifier = modifier.semantics {
            if (!contentDescription.isNullOrBlank()) {
                this.contentDescription = contentDescription
            }
        }
    ) {
        val rows = pattern.size
        val cols = pattern[0].length
        val side = size.minDimension
        val cell = side / maxOf(rows, cols)
        val startX = (size.width - cols * cell) * 0.5f + cell * 0.5f
        val startY = (size.height - rows * cell) * 0.5f + cell * 0.5f
        val dotR = (cell * 0.37f).coerceAtLeast(0.85f)
        val glowR = dotR * 1.65f

        for (r in 0 until rows) {
            val row = pattern[r]
            for (c in 0 until cols) {
                val center = Offset(startX + c * cell, startY + r * cell)
                if (row[c] == '#') {
                    drawCircle(
                        color = tint.copy(alpha = 0.22f),
                        radius = glowR,
                        center = center
                    )
                    drawCircle(
                        color = tint,
                        radius = dotR,
                        center = center
                    )
                } else if (unlitAlpha > 0f && row[c] == '.') {
                    drawCircle(
                        color = Color.White.copy(alpha = unlitAlpha),
                        radius = dotR * 0.62f,
                        center = center
                    )
                }
            }
        }
    }
}

/**
 * Calibrated LED dot-matrix progress bar for the Dot Theme expanded cards.
 */
@Composable
fun DotMatrixProgressBar(
    progress: Float,
    activeColor: Color,
    trackColor: Color = Color.White.copy(alpha = 0.14f),
    dotCount: Int = 24,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
    ) {
        val count = dotCount.coerceAtLeast(8)
        val step = size.width / count
        val r = (step * 0.30f).coerceIn(1.6.dp.toPx(), 2.8.dp.toPx())
        val cy = size.height * 0.5f
        val litCount = (clamped * count).toInt().coerceIn(0, count)

        for (i in 0 until count) {
            val cx = step * (i + 0.5f)
            val isLit = i < litCount
            if (isLit) {
                drawCircle(
                    color = activeColor.copy(alpha = 0.24f),
                    radius = r * 1.65f,
                    center = Offset(cx, cy)
                )
            }
            drawCircle(
                color = if (isLit) activeColor else trackColor,
                radius = r,
                center = Offset(cx, cy)
            )
        }
    }
}

private fun dotPatternFor(glyph: DotMatrixGlyph): Array<String> = when (glyph) {
    DotMatrixGlyph.LOCK -> arrayOf(
        "..###..",
        ".#...#.",
        ".#...#.",
        "#######",
        "###.###",
        "###.###",
        "#######"
    )
    DotMatrixGlyph.CLOCK -> arrayOf(
        "..###..",
        ".#.#.#.",
        "#..#..#",
        "#..##.#",
        "#.....#",
        ".#...#.",
        "..###.."
    )
    DotMatrixGlyph.BELL_OFF -> arrayOf(
        "#..#...",
        ".#####.",
        ".##.##.",
        ".###.#.",
        "####.##",
        "....##.",
        "...#..#"
    )
    DotMatrixGlyph.FLAME -> arrayOf(
        "...#...",
        "..##...",
        ".####..",
        "###.###",
        "##...##",
        ".#####.",
        "..###.."
    )
    DotMatrixGlyph.TROPHY -> arrayOf(
        "#######",
        "#.#.#.#",
        ".#####.",
        "..###..",
        "...#...",
        "..###..",
        ".#####."
    )
    DotMatrixGlyph.BOLT -> arrayOf(
        "...##..",
        "..##...",
        ".#####.",
        "..####.",
        "...##..",
        "..##...",
        ".#....."
    )
    DotMatrixGlyph.APPS -> arrayOf(
        "##...##",
        "##...##",
        ".......",
        "##...##",
        "##...##",
        ".......",
        "##...##"
    )
    DotMatrixGlyph.SNOOZE -> arrayOf(
        "#####..",
        "...#...",
        "..#....",
        ".#####.",
        "....###",
        ".....#.",
        "....###"
    )
    DotMatrixGlyph.CHECK -> arrayOf(
        ".......",
        ".....##",
        "....##.",
        "#..##..",
        "####...",
        ".##....",
        "......."
    )
    DotMatrixGlyph.SPARKLE -> arrayOf(
        "...#...",
        "...#...",
        "..###..",
        "#######",
        "..###..",
        "...#...",
        "...#..."
    )
}
