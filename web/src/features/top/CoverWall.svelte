<!--
  MusicMania - open-source Spotify listening statistics for the web.
  Copyright (C) 2026 MusicMania contributors
  SPDX-License-Identifier: GPL-3.0-or-later
-->
<script lang="ts">
  import Button from '$lib/ui/components/Button.svelte'
  import Notice from '$lib/ui/components/Notice.svelte'
  import SegmentedControl from '$lib/ui/components/SegmentedControl.svelte'
  import { useUi } from '$lib/ui/context'
  import { entrances } from '$lib/ui/motion'
  import { createCoverWallImage, shareOrDownload } from '$lib/ui/share-card'
  import { coverMosaic, type CoverTile } from './cover-mosaic'
  import { COVER_COUNTS, type CoverCount } from './TopViewModel.svelte'

  interface Props {
    /** Heaviest first. */
    tiles: CoverTile[]
    count: CoverCount
    /** "Top albums · 4 weeks": shown under the mosaic and drawn on the image. */
    caption: string
    oncount: (count: CoverCount) => void
  }

  let { tiles, count, caption, oncount }: Props = $props()
  const ui = useUi()
  const play = !ui.reduceMotion && entrances.shouldPlay('top-wall')
  const counts = $derived(
    COVER_COUNTS.map((value) => ({ value: String(value) as `${CoverCount}`, label: ui.tp('top_wall_count', value) })),
  )
  const mosaic = $derived(
    coverMosaic(
      tiles.map((t) => t.weight),
      count,
    ),
  )
  let sharing = $state(false)
  let failed = $state(false)

  async function share() {
    sharing = true
    failed = false
    try {
      const cells = mosaic.cells.map((cell) => ({
        ...cell,
        cover: cell.tile === null ? null : (tiles[cell.tile] ?? null),
      }))
      const image = await createCoverWallImage({
        brand: ui.t('app_name'),
        caption,
        columns: mosaic.columns,
        rows: mosaic.rows,
        cells,
      })
      await shareOrDownload(image, `musicmania-cover-wall-${count}.png`)
    } catch {
      failed = true
    } finally {
      sharing = false
    }
  }
</script>

<section class="wall-screen">
  <SegmentedControl
    label={ui.t('top_wall_size')}
    options={counts}
    value={String(count) as `${CoverCount}`}
    onchange={(value) => oncount(Number(value) as CoverCount)}
  />
  <p class="hint">{ui.t('top_wall_hint')}</p>
  <figure
    class="card"
    aria-label={ui.t('top_wall_preview', { count: mosaic.cells.filter((c) => c.tile !== null).length })}
  >
    <div class="grid" style:--columns={mosaic.columns} style:--rows={mosaic.rows} class:play>
      {#each mosaic.cells as cell, order (`${cell.row}-${cell.column}`)}
        {@const tile = cell.tile === null ? undefined : tiles[cell.tile]}
        <div
          class="tile"
          style:grid-column="{cell.column + 1} / span {cell.span}"
          style:grid-row="{cell.row + 1} / span {cell.span}"
          style:--i={order}
        >
          {#if tile?.imageUrl}
            <img src={tile.imageUrl} alt="" loading="lazy" referrerpolicy="no-referrer" />
          {:else if tile}
            <span>{tile.title}</span>
          {/if}
        </div>
      {/each}
    </div>
    <figcaption>
      <strong>{ui.t('app_name')}</strong>
      <span>{caption}</span>
    </figcaption>
  </figure>
  {#if failed}
    <Notice tone="error">{ui.t('top_wall_failed')}</Notice>
  {/if}
  <div class="actions">
    <Button variant="primary" disabled={sharing || tiles.length === 0} onclick={share}>{ui.t('top_wall_share')}</Button>
  </div>
</section>

<style>
  .wall-screen {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    margin-top: var(--space-3);
  }
  /* Brand card: always dark so the preview matches the exported image. */
  .card {
    container-type: inline-size;
    margin: 0;
    padding: 4px;
    border-radius: var(--radius-l);
    background: #0b0b10;
    overflow: hidden;
  }
  .hint {
    margin: calc(-1 * var(--space-2)) 0 0;
    color: var(--on-surface-variant);
    font-size: 0.82rem;
  }
  /* Square cells: rows are as tall as a column is wide (container query units). */
  .grid {
    display: grid;
    grid-template-columns: repeat(var(--columns), 1fr);
    grid-auto-rows: calc((100cqw - (var(--columns) - 1) * 4px) / var(--columns));
    gap: 4px;
  }
  .tile {
    display: grid;
    place-items: center;
    overflow: hidden;
    background: #1a1a22;
  }
  .tile img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }
  .tile span {
    padding: var(--space-1);
    color: #a3a3b8;
    font-size: 0.7rem;
    text-align: center;
    overflow: hidden;
    display: -webkit-box;
    -webkit-line-clamp: 3;
    line-clamp: 3;
    -webkit-box-orient: vertical;
  }
  .play .tile {
    animation: pop var(--duration-medium) cubic-bezier(0.2, 0.8, 0.2, 1) both;
    animation-delay: calc(min(var(--i), 12) * 30ms);
  }
  @keyframes pop {
    from {
      opacity: 0;
      transform: scale(0.85);
    }
  }
  figcaption {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: var(--space-2);
    padding: var(--space-3) var(--space-3) var(--space-2);
  }
  figcaption strong {
    font-family: var(--font-display);
    font-size: 1.1rem;
    background: linear-gradient(90deg, #c8ff4d, #4de8ff, #8b7cff);
    background-clip: text;
    -webkit-background-clip: text;
    color: transparent;
  }
  figcaption span {
    color: rgb(244 244 248 / 70%);
    font-size: 0.82rem;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .actions {
    display: flex;
    justify-content: center;
  }
</style>
