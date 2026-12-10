/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import type { GetTopItems, TopResult } from '$lib/domain/top'
import type { DetailTarget } from '$lib/model/detail'
import type { AppError } from '$lib/model/result'
import type { Ranked, TimeRange, TopAlbum, TopArtist, TopKind, TopTrack } from '$lib/model/top'
import { weighCovers, type CoverTile } from './cover-mosaic'

/** One row, whatever the kind: the screen only needs a title, a subtitle and an image. */
export interface TopRow {
  key: string
  title: string
  subtitle: string | null
  imageUrl: string | null
  ranked: Ranked<unknown>
  /** Where tapping the row leads. */
  detail: DetailTarget
}

export interface TopState {
  kind: TopKind
  range: TimeRange
  loading: boolean
  rows: TopRow[]
  fetchedAt: number | null
  error: AppError | null
  /** The ranking as a list, or as a shareable wall of covers. */
  view: TopView
  /** How many covers the wall sizes by weight. */
  wallCount: CoverCount
}

export type TopView = 'list' | 'wall'
/** How many covers get a size by weight on the wall (same options as the Android app). */
export const COVER_COUNTS = [10, 20, 30] as const
export type CoverCount = (typeof COVER_COUNTS)[number]

/** The wall's covers, heaviest first: streams when known, rank otherwise. */
export function wallTiles(rows: readonly TopRow[]): CoverTile[] {
  return weighCovers(
    rows.map((row) => ({
      key: row.key,
      title: row.title,
      imageUrl: row.imageUrl,
      rank: row.ranked.rank,
      streams: row.ranked.streams,
    })),
  )
}

const toRows = {
  tracks: (result: TopResult<TopTrack>, range: TimeRange): TopRow[] =>
    result.items.map((r) => ({
      key: `${r.item.id ?? r.item.name}|${r.item.artistName}`,
      title: r.item.name,
      subtitle: r.item.artistName,
      imageUrl: r.item.imageUrl,
      ranked: r,
      detail: {
        kind: 'track',
        name: r.item.name,
        artist: r.item.artistName,
        id: r.item.id,
        imageUrl: r.item.imageUrl,
        range,
      },
    })),
  artists: (result: TopResult<TopArtist>, range: TimeRange): TopRow[] =>
    result.items.map((r) => ({
      key: r.item.id ?? r.item.name,
      title: r.item.name,
      subtitle: r.item.genres.slice(0, 2).join(', ') || null,
      imageUrl: r.item.imageUrl,
      ranked: r,
      detail: { kind: 'artist', name: r.item.name, artist: '', id: r.item.id, imageUrl: r.item.imageUrl, range },
    })),
  albums: (result: TopResult<TopAlbum>, range: TimeRange): TopRow[] =>
    result.items.map((r) => ({
      key: r.item.key,
      title: r.item.name,
      subtitle: r.item.artistName,
      imageUrl: r.item.imageUrl,
      ranked: r,
      // Derived albums carry Spotify's album id as key when they come from the API.
      detail: {
        kind: 'album',
        name: r.item.name,
        artist: r.item.artistName,
        id: r.item.key.includes('|') ? null : r.item.key,
        imageUrl: r.item.imageUrl,
        range,
      },
    })),
}

export class TopViewModel {
  state = $state<TopState>({
    kind: 'tracks',
    range: 'FOUR_WEEKS',
    loading: true,
    rows: [],
    fetchedAt: null,
    error: null,
    view: 'list',
    wallCount: 20,
  })
  readonly #top: GetTopItems
  #request = 0

  constructor(top: GetTopItems) {
    this.#top = top
  }

  select(kind: TopKind) {
    this.state.kind = kind
    return this.load()
  }

  selectRange(range: TimeRange) {
    this.state.range = range
    return this.load()
  }

  refresh() {
    return this.load(true)
  }

  showView(view: TopView) {
    this.state.view = view
  }

  selectWallCount(count: CoverCount) {
    this.state.wallCount = count
  }

  async load(refresh = false): Promise<void> {
    // Fast switching between tabs: only the latest request may update the screen.
    const request = ++this.#request
    const { kind, range } = this.state
    this.state.loading = true
    const { rows, fetchedAt, error } = await this.#fetch(kind, range, refresh)
    if (request !== this.#request) return
    this.state = { ...this.state, kind, range, loading: false, rows, fetchedAt, error }
  }

  async #fetch(kind: TopKind, range: TimeRange, refresh: boolean) {
    switch (kind) {
      case 'tracks': {
        const result = await this.#top.tracks(range, refresh)
        return { rows: toRows.tracks(result, range), fetchedAt: result.fetchedAt, error: result.error }
      }
      case 'artists': {
        const result = await this.#top.artists(range, refresh)
        return { rows: toRows.artists(result, range), fetchedAt: result.fetchedAt, error: result.error }
      }
      case 'albums': {
        const result = await this.#top.albums(range, refresh)
        return { rows: toRows.albums(result, range), fetchedAt: result.fetchedAt, error: result.error }
      }
    }
  }
}
