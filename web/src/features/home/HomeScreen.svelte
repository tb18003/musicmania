<!--
  MusicMania - open-source Spotify listening statistics for the web.
  Copyright (C) 2026 MusicMania contributors
  SPDX-License-Identifier: GPL-3.0-or-later
-->
<script lang="ts">
  import Artwork from '$lib/ui/components/Artwork.svelte'
  import Vinyl from '$lib/ui/components/Vinyl.svelte'
  import Button from '$lib/ui/components/Button.svelte'
  import Card from '$lib/ui/components/Card.svelte'
  import Notice from '$lib/ui/components/Notice.svelte'
  import StatTile from '$lib/ui/components/StatTile.svelte'
  import { useUi } from '$lib/ui/context'
  import { errorMessageKey, formatMinutes, formatNumber, formatRelative } from '$lib/ui/format'
  import { detailHref } from '$lib/ui/links'
  import { entrance, entrances } from '$lib/ui/motion'
  import EasterEggFrame from './EasterEggFrame.svelte'
  import type { HomeState } from './HomeViewModel.svelte'

  interface Props {
    state: HomeState
    now: number
    onsync: () => void
    onimport: () => void
    onsettings: () => void
  }

  let { state, now, onsync, onimport, onsettings }: Props = $props()
  const ui = useUi()
  const play = !ui.reduceMotion && entrances.shouldPlay('home')
  const number = (value: number) => formatNumber(value, ui.locale)
</script>

<main>
  <header use:entrance={{ play, index: 0 }}>
    <button type="button" class="gear" aria-label={ui.t('home_settings')} onclick={onsettings}>
      <svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true">
        <path
          d="M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15l1.6 1-2 3.4-1.8-.7a7 7 0 0 1-2 1.2L15 22h-4l-.3-2.1a7 7 0 0 1-2-1.2l-1.8.7-2-3.4 1.6-1a7 7 0 0 1 0-2.4L4.9 11l2-3.4 1.8.7a7 7 0 0 1 2-1.2L11 5h4l.3 2.1a7 7 0 0 1 2 1.2l1.8-.7 2 3.4-1.6 1a7 7 0 0 1 0 2.4z"
          fill="none"
          stroke="currentColor"
          stroke-width="1.8"
          stroke-linejoin="round"
        />
      </svg>
    </button>
    <h1>
      {state.profile?.displayName
        ? ui.t('home_greeting', { name: state.profile.displayName })
        : ui.t('home_greeting_plain')}
    </h1>
    <p class="sync" aria-live="polite">
      {#if state.sync.running}
        {ui.t('home_syncing')}
      {:else if state.sync.lastSuccess !== null}
        {ui.t('home_synced', { time: formatRelative(state.sync.lastSuccess, now, ui.locale) })}
      {:else}
        {ui.t('home_never_synced')}
      {/if}
    </p>
  </header>

  {#if state.error}
    <Notice tone="error">{ui.t(errorMessageKey(state.error))}</Notice>
  {:else if state.sync.possibleGap}
    <Notice tone="warning">{ui.t('home_gap_warning')}</Notice>
    <Button variant="text" onclick={onimport}>{ui.t('home_import_action')}</Button>
  {/if}

  {#if state.nowPlaying}
    <EasterEggFrame easterEgg={state.easterEgg}>
      <Card title={ui.t('home_now_playing')} {play} index={1}>
        <div class="row">
          <Vinyl
            imageUrl={state.nowPlaying.imageUrl}
            title={state.nowPlaying.trackName}
            spinning={state.nowPlaying.isPlaying}
            still={ui.reduceMotion}
            size={72}
          />
          <div class="text">
            <strong>{state.nowPlaying.trackName}</strong>
            <span>{state.nowPlaying.artistName}{state.nowPlaying.isPlaying ? '' : ` · ${ui.t('home_paused')}`}</span>
          </div>
        </div>
      </Card>
    </EasterEggFrame>
  {/if}

  {#if !state.loading && state.totalPlays === 0}
    <Card title={ui.t('home_empty_title')} {play} index={2}>
      <p class="muted">{ui.t('home_empty_message')}</p>
      <div class="card-action">
        <Button variant="tonal" onclick={onimport}>{ui.t('home_import_action')}</Button>
      </div>
    </Card>
  {:else}
    <div class="grid">
      <StatTile
        label={ui.t('home_today')}
        value={formatMinutes(state.today.listenedMs, ui.locale)}
        unit={ui.t('home_minutes')}
        detail={ui.tp('home_streams', state.today.streams, { count: number(state.today.streams) })}
        {play}
        index={2}
      />
      <StatTile
        label={ui.t('home_this_week')}
        value={formatMinutes(state.week.listenedMs, ui.locale)}
        unit={ui.t('home_minutes')}
        detail={ui.tp('home_streams', state.week.streams, { count: number(state.week.streams) })}
        {play}
        index={3}
      />
      <StatTile
        label={ui.t('home_streak')}
        value={number(state.streaks.current)}
        unit={ui.tp('home_days_unit', state.streaks.current)}
        detail={ui.tp('home_streak_best', state.streaks.longest, { count: number(state.streaks.longest) })}
        {play}
        index={4}
      />
    </div>

    {#if state.topArtist}
      <Card title={ui.t('home_top_artist')} {play} index={5}>
        <a
          class="row link"
          href={detailHref({
            kind: 'artist',
            name: state.topArtist.artistName,
            artist: '',
            imageUrl: state.topArtist.imageUrl,
          })}
        >
          <Artwork imageUrl={state.topArtist.imageUrl} title={state.topArtist.artistName} size={56} round />
          <div class="text">
            <strong>{state.topArtist.artistName}</strong>
            <span>{ui.tp('home_streams', state.topArtist.streams, { count: number(state.topArtist.streams) })}</span>
          </div>
        </a>
      </Card>
    {/if}
  {/if}

  {#if state.onThisDay.length > 0}
    <Card title={ui.t('home_on_this_day')} {play} index={6}>
      <ul class="memories">
        {#each state.onThisDay as memory (memory.yearsAgo)}
          <li>
            <a
              class="memory"
              href={detailHref({
                kind: 'track',
                name: memory.track.item.name,
                artist: memory.track.item.artistName,
                id: memory.track.item.id,
                imageUrl: memory.track.item.imageUrl,
              })}
            >
              <Artwork imageUrl={memory.track.item.imageUrl} title={memory.track.item.name} size={132} />
              <span class="years">{ui.tp('home_years_ago', memory.yearsAgo, { count: number(memory.yearsAgo) })}</span>
              <strong>{memory.track.item.name}</strong>
              <span class="artist">{memory.track.item.artistName}</span>
            </a>
          </li>
        {/each}
      </ul>
    </Card>
  {/if}

  {#if state.totalPlays > 0}
    <Card title={ui.t('recap_open_title')} {play} index={7}>
      <p class="muted">{ui.t('recap_open_body')}</p>
      <div class="card-action"><a class="cta" href="#/recap">{ui.t('recap_open')}</a></div>
    </Card>
  {/if}

  <p class="hint">{ui.t('home_open_daily')}</p>
  <div class="actions">
    <Button variant="tonal" disabled={state.sync.running} onclick={onsync}>{ui.t('home_sync_now')}</Button>
  </div>
</main>

<style>
  main {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }
  header {
    position: relative;
    padding-right: var(--touch);
  }
  h1 {
    font-size: 2rem;
  }
  .gear {
    position: absolute;
    top: 0;
    right: calc(-1 * var(--space-2));
    width: var(--touch);
    height: var(--touch);
    display: grid;
    place-items: center;
    border: 0;
    border-radius: 50%;
    background: transparent;
    color: var(--on-background);
    cursor: pointer;
  }
  .sync,
  .muted,
  .hint {
    margin: var(--space-1) 0 0;
    color: var(--on-surface-variant);
    font-size: 0.9rem;
  }
  .muted {
    margin: 0;
  }
  .grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--space-3);
  }
  .grid > :global(:last-child:nth-child(odd)) {
    grid-column: 1 / -1;
  }
  .row {
    display: flex;
    align-items: center;
    gap: var(--space-3);
  }
  .link {
    color: inherit;
    text-decoration: none;
    min-height: var(--touch);
  }
  .text {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }
  .text strong,
  .text span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .text span {
    color: var(--on-surface-variant);
    font-size: 0.9rem;
  }
  .memories {
    list-style: none;
    margin: 0 calc(-1 * var(--space-4));
    padding: 0 var(--space-4);
    display: flex;
    gap: var(--space-3);
    overflow-x: auto;
    scroll-snap-type: x mandatory;
  }
  .memories li {
    flex: none;
    width: 132px;
    scroll-snap-align: start;
  }
  .memory {
    display: flex;
    flex-direction: column;
    gap: 2px;
    color: inherit;
    text-decoration: none;
  }
  .memory strong,
  .memory span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .years {
    margin-top: var(--space-2);
    color: var(--primary);
    font-size: 0.8rem;
    font-weight: 600;
  }
  .artist {
    color: var(--on-surface-variant);
    font-size: 0.88rem;
  }
  .actions {
    display: flex;
    justify-content: center;
  }
  .card-action {
    margin-top: var(--space-4);
  }
  .cta {
    display: inline-flex;
    align-items: center;
    min-height: var(--touch);
    padding: 0 var(--space-5);
    border-radius: 999px;
    background: var(--primary);
    color: var(--on-primary);
    font-family: var(--font-display);
    font-weight: 600;
    text-decoration: none;
  }
</style>
