/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

/** A tile of the mosaic: `tile` index in the input list (or null for an empty cell), position and side in cells. */
export interface MosaicCell {
  readonly tile: number | null
  readonly column: number
  readonly row: number
  readonly span: number
}

export interface CoverMosaic {
  readonly columns: number
  readonly rows: number
  readonly cells: readonly MosaicCell[]
}

export const MOSAIC_COLUMNS = 6
const LARGE_SHARE = 0.85
const MEDIUM_SHARE = 0.5
const MAX_LARGE = 2
const MAX_MEDIUM = 4

/**
 * Lays covers out as a bento mosaic where size follows weight (port of CoverMosaic.kt, same tests).
 * The heaviest cover is 3×3 (a second one too if it weighs ≥ 85 % of it), covers with ≥ 50 % are
 * 2×2 (at most 4), the rest 1×1; first-fit row by row, and the holes of the last rows are filled
 * with the next covers. `weights` must be sorted from heaviest to lightest.
 */
export function coverMosaic(weights: readonly number[], count: number, columns = MOSAIC_COLUMNS): CoverMosaic {
  const ranked = weights.slice(0, count)
  const heaviest = ranked[0]
  if (heaviest === undefined) return { columns, rows: 0, cells: [] }
  let large = 0
  let medium = 0
  const spans = ranked.map((weight, index) => {
    const share = heaviest > 0 ? weight / heaviest : 0
    let span = 1
    if (index === 0 || (share >= LARGE_SHARE && large < MAX_LARGE)) {
      large++
      span = 3
    } else if (share >= MEDIUM_SHARE && medium < MAX_MEDIUM) {
      medium++
      span = 2
    }
    return Math.min(span, columns)
  })

  const grid: boolean[][] = []
  const free = (row: number, column: number) => !grid[row]?.[column]
  const fits = (row: number, column: number, span: number) => {
    if (column + span > columns) return false
    for (let r = row; r < row + span; r++) for (let c = column; c < column + span; c++) if (!free(r, c)) return false
    return true
  }
  const occupy = (row: number, column: number, span: number) => {
    while (grid.length < row + span) grid.push(Array<boolean>(columns).fill(false))
    grid.slice(row, row + span).forEach((cellsInRow) => cellsInRow.fill(true, column, column + span))
  }

  const cells: MosaicCell[] = []
  spans.forEach((span, index) => {
    for (let row = 0; ; row++) {
      let column = 0
      while (column < columns && !fits(row, column, span)) column++
      if (column < columns) {
        occupy(row, column, span)
        cells.push({ tile: index, column, row, span })
        return
      }
    }
  })
  let next = spans.length
  grid.forEach((cellsInRow, row) => {
    cellsInRow.forEach((taken, column) => {
      if (taken) return
      cellsInRow[column] = true
      cells.push({ tile: next < weights.length ? next++ : null, column, row, span: 1 })
    })
  })
  return { columns, rows: grid.length, cells }
}

/** One ranked item as the wall sees it. */
export interface CoverEntry {
  readonly key: string
  readonly title: string
  readonly imageUrl: string | null
  readonly rank: number
  readonly streams: number | null
}

/** One cover of the wall; `weight` decides its size. */
export interface CoverTile {
  readonly key: string
  readonly title: string
  readonly imageUrl: string | null
  readonly weight: number
}

/**
 * Merges entries that share a cover (tracks of one album) and weighs them: the sum of their streams
 * when every entry has a count, otherwise `1 / √rank` of the best rank. Heaviest first (stable).
 */
export function weighCovers(entries: readonly CoverEntry[]): CoverTile[] {
  const byStreams = entries.length > 0 && entries.every((e) => e.streams !== null)
  const id = (entry: CoverEntry) => entry.imageUrl ?? `title:${entry.title}`
  return entries
    .filter((entry, index) => entries.findIndex((other) => id(other) === id(entry)) === index)
    .map((first) => {
      const group = entries.filter((entry) => id(entry) === id(first))
      const weight = byStreams ? group.reduce((sum, e) => sum + (e.streams ?? 0), 0) : 1 / Math.sqrt(first.rank)
      return { key: first.key, title: first.title, imageUrl: first.imageUrl, weight }
    })
    .sort((a, b) => b.weight - a.weight)
}
