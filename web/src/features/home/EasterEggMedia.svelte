<!--
  MusicMania - open-source Spotify listening statistics for the web.
  Copyright (C) 2026 MusicMania contributors
  SPDX-License-Identifier: GPL-3.0-or-later
-->
<script lang="ts">
  import type { EasterEggMedia } from './easter-egg-content'

  /**
   * An easter egg's picture. A GIF plays as an <img>; with reduced motion (`still`) it is drawn once on a
   * canvas instead, which keeps only its first frame.
   */
  interface Props {
    media: EasterEggMedia
    still: boolean
    alt: string
  }

  let { media, still, alt }: Props = $props()
  let canvas: HTMLCanvasElement | undefined = $state()
  const frozen = $derived(media.kind === 'gif' && still)

  $effect(() => {
    if (!frozen || !canvas) return
    const target = canvas
    const image = new Image()
    image.onload = () => {
      target.width = image.naturalWidth
      target.height = image.naturalHeight
      target.getContext('2d')?.drawImage(image, 0, 0)
    }
    image.src = media.src
  })
</script>

{#if frozen}
  <div class="still" role="img" aria-label={alt}>
    <canvas bind:this={canvas} aria-hidden="true"></canvas>
  </div>
{:else}
  <img src={media.src} {alt} decoding="async" />
{/if}

<style>
  img,
  canvas {
    display: block;
    width: 100%;
    max-height: 280px;
    object-fit: contain;
    border-radius: var(--radius-m);
  }
</style>
