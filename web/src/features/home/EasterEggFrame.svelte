<!--
  MusicMania - open-source Spotify listening statistics for the web.
  Copyright (C) 2026 MusicMania contributors
  SPDX-License-Identifier: GPL-3.0-or-later
-->
<script lang="ts">
  import type { Snippet } from 'svelte'
  import type { EasterEgg } from '$lib/domain/easter-eggs'
  import { useUi } from '$lib/ui/context'

  /**
   * Wraps the now-playing card: with an easter egg, a faint glow breathes behind its corner and a tiny
   * emoji wiggles there now and then; tapping the emoji reveals the message below the card. Both loops
   * are ambient: off with reduced motion and once opened.
   */
  interface Props {
    easterEgg: EasterEgg | null
    children: Snippet
  }

  let { easterEgg, children }: Props = $props()
  const ui = useUi()
  let eggOpen = $state(false)
  const EGGS = { SMITHS: { emoji: '🎬', message: 'home_easter_egg_smiths' } } as const
  const egg = $derived(easterEgg ? EGGS[easterEgg] : null)
  const animate = $derived(!ui.reduceMotion && !eggOpen)
</script>

<div class="frame">
  {#if egg}
    <div class="glow" class:breathe={animate} aria-hidden="true"></div>
  {/if}
  {@render children()}
  {#if egg}
    <button
      type="button"
      class="egg"
      aria-label={ui.t('home_easter_egg_teaser')}
      aria-expanded={eggOpen}
      aria-controls="easter-egg"
      onclick={() => (eggOpen = !eggOpen)}
    >
      <span class:wiggle={animate} aria-hidden="true">{egg.emoji}</span>
    </button>
  {/if}
</div>
{#if egg && eggOpen}
  <p id="easter-egg" class:fade={!ui.reduceMotion}>{ui.t(egg.message)}</p>
{/if}

<style>
  .frame {
    position: relative;
    isolation: isolate;
  }
  .glow {
    position: absolute;
    top: -32px;
    right: -32px;
    width: 160px;
    height: 160px;
    z-index: -1;
    border-radius: 50%;
    background: radial-gradient(circle, color-mix(in srgb, var(--tertiary) 45%, transparent), transparent 70%);
    opacity: 0.35;
    pointer-events: none;
  }
  .breathe {
    animation: breathe 1800ms ease-in-out infinite alternate;
  }
  @keyframes breathe {
    to {
      opacity: 1;
    }
  }
  .egg {
    position: absolute;
    top: 4px;
    right: 4px;
    width: var(--touch);
    height: var(--touch);
    display: grid;
    place-items: center;
    padding: 0;
    border: 0;
    border-radius: 50%;
    background: none;
    font-size: 1rem;
    cursor: pointer;
  }
  .egg span {
    display: inline-block;
  }
  .wiggle {
    animation: wiggle 3600ms ease-in-out infinite;
  }
  @keyframes wiggle {
    0%,
    17%,
    100% {
      transform: rotate(0);
    }
    3% {
      transform: rotate(-14deg);
    }
    7% {
      transform: rotate(14deg);
    }
    10% {
      transform: rotate(-7deg);
    }
  }
  p {
    margin: calc(-1 * var(--space-2)) var(--space-2) 0;
    color: var(--on-surface-variant);
    font-size: 0.85rem;
    font-style: italic;
  }
  .fade {
    animation: fade-in 600ms ease-out both;
  }
  @keyframes fade-in {
    from {
      opacity: 0;
    }
  }
</style>
