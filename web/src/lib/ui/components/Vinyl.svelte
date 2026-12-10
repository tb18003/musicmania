<!--
  MusicMania - open-source Spotify listening statistics for the web.
  Copyright (C) 2026 MusicMania contributors
  SPDX-License-Identifier: GPL-3.0-or-later
-->
<script lang="ts">
  import Artwork from './Artwork.svelte'

  interface Props {
    imageUrl: string | null
    /** Used for the label's initials fallback; the record itself is decorative. */
    title: string
    /** Turns at 33⅓ rpm while true; stops where it was when false. */
    spinning: boolean
    size?: number
    /** Reduced motion: the record never turns. */
    still?: boolean
  }

  let { imageUrl, title, spinning, size = 72, still = false }: Props = $props()
  const label = $derived(Math.round(size * 0.56))
</script>

<!-- Same look as VinylRecord.kt: grooved disc, the cover as the centre label, a fixed sheen on top. -->
<div
  class="vinyl"
  class:still
  class:paused={!spinning}
  style:width="{size}px"
  style:height="{size}px"
  aria-hidden="true"
>
  <div class="disc">
    <Artwork {imageUrl} {title} size={label} round />
  </div>
  <div class="sheen"></div>
</div>

<style>
  .vinyl {
    position: relative;
    flex: none;
    border-radius: 50%;
  }
  .disc {
    position: absolute;
    inset: 0;
    display: grid;
    place-items: center;
    border-radius: 50%;
    background:
      repeating-radial-gradient(circle, transparent 0 3px, rgb(138 138 153 / 18%) 3px 4px),
      radial-gradient(circle, #101014 0 66%, #26262e 98%);
    box-shadow: 0 6px 18px rgb(0 0 0 / 35%);
    /* 33⅓ rpm: one turn every 1.8 s. */
    animation: spin 1.8s linear infinite;
  }
  .paused .disc {
    animation-play-state: paused;
  }
  .still .disc {
    animation: none;
  }
  .sheen {
    position: absolute;
    inset: 0;
    border-radius: 50%;
    pointer-events: none;
    background:
      radial-gradient(circle, #101014 0 3.5%, transparent 4%),
      conic-gradient(
        from 300deg,
        transparent 0deg,
        rgb(255 255 255 / 14%) 30deg,
        transparent 70deg,
        transparent 180deg,
        rgb(255 255 255 / 10%) 210deg,
        transparent 250deg
      );
  }
  @keyframes spin {
    to {
      transform: rotate(360deg);
    }
  }
</style>
