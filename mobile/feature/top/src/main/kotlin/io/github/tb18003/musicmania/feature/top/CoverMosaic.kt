/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.top

/** A tile of the mosaic: [tile] index in the input list (or null for an empty cell), position and side in cells. */
data class MosaicCell(
    val tile: Int?,
    val column: Int,
    val row: Int,
    val span: Int,
)

data class CoverMosaic(
    val columns: Int,
    val rows: Int,
    val cells: List<MosaicCell>,
)

/**
 * Lays covers out as a bento mosaic where size follows weight (streams, or rank when Spotify gives no
 * counts). Same algorithm and test cases as `cover-mosaic.ts` in the web app.
 *
 * - The heaviest cover is 3×3; another one may be 3×3 if it weighs at least [LARGE_SHARE] of it.
 * - Covers with at least [MEDIUM_SHARE] of the heaviest weight are 2×2 (at most [MAX_MEDIUM]).
 * - The rest are 1×1. Tiles are placed first-fit, row by row.
 * - Holes left inside the last rows are filled with the next covers of the list, so the wall is a
 *   full rectangle whenever there are enough covers.
 *
 * [weights] must be sorted from heaviest to lightest; [count] is how many covers get a tier.
 */
fun coverMosaic(weights: List<Double>, count: Int, columns: Int = MOSAIC_COLUMNS): CoverMosaic {
    val spans = spansFor(weights.take(count), columns)
    if (spans.isEmpty()) return CoverMosaic(columns, 0, emptyList())
    val grid = MosaicGrid(columns)
    val cells = spans.mapIndexed { index, span ->
        val (row, column) = grid.firstFit(span)
        grid.occupy(row, column, span)
        MosaicCell(index, column, row, span)
    }.toMutableList()
    // Fill the holes with the next covers (or leave empty cells when the list runs out).
    var next = spans.size
    grid.holes().forEach { (row, column) ->
        cells += MosaicCell(if (next < weights.size) next++ else null, column, row, 1)
    }
    return CoverMosaic(columns, grid.rows, cells)
}

/** 3 for the heaviest (and one near-equal), 2 for heavy ones, 1 for the rest. */
private fun spansFor(weights: List<Double>, columns: Int): List<Int> {
    val heaviest = weights.firstOrNull() ?: return emptyList()
    var large = 0
    var medium = 0
    return weights.mapIndexed { index, weight ->
        val share = if (heaviest > 0) weight / heaviest else 0.0
        val span = when {
            index == 0 || (share >= LARGE_SHARE && large < MAX_LARGE) -> LARGE.also { large++ }
            share >= MEDIUM_SHARE && medium < MAX_MEDIUM -> MEDIUM.also { medium++ }
            else -> 1
        }
        span.coerceAtMost(columns)
    }
}

/** Occupancy of the mosaic, growing downwards as tiles are placed. */
private class MosaicGrid(private val columns: Int) {
    private val taken = mutableListOf<BooleanArray>()
    val rows: Int get() = taken.size

    private fun isFree(row: Int, column: Int) = row >= taken.size || !taken[row][column]

    private fun fits(row: Int, column: Int, span: Int) = column + span <= columns &&
        (row until row + span).all { r -> (column until column + span).all { c -> isFree(r, c) } }

    /** First (row, column), row by row, where a [span] square fits. */
    fun firstFit(span: Int): Pair<Int, Int> = generateSequence(0) { it + 1 }
        .firstNotNullOf { row -> (0 until columns).firstOrNull { fits(row, it, span) }?.let { row to it } }

    fun occupy(row: Int, column: Int, span: Int) {
        while (taken.size < row + span) taken += BooleanArray(columns)
        for (r in row until row + span) taken[r].fill(true, column, column + span)
    }

    /** Free cells inside the occupied rows, row by row. */
    fun holes(): List<Pair<Int, Int>> = taken.indices.flatMap { row -> (0 until columns).filter { !taken[row][it] }.map { row to it } }
}

const val MOSAIC_COLUMNS = 6
private const val LARGE = 3
private const val MEDIUM = 2
private const val LARGE_SHARE = 0.85
private const val MEDIUM_SHARE = 0.5
private const val MAX_LARGE = 2
private const val MAX_MEDIUM = 4
