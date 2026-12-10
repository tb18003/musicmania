<!--
  MusicMania - open-source Spotify listening statistics for the web.
  Copyright (C) 2026 MusicMania contributors
  SPDX-License-Identifier: GPL-3.0-or-later
-->
<script lang="ts">
  import { startOfDay, type LocalDate } from '$lib/domain/dates'
  import type { ListeningStories } from '$lib/domain/stories'
  import Artwork from '$lib/ui/components/Artwork.svelte'
  import Card from '$lib/ui/components/Card.svelte'
  import { useUi } from '$lib/ui/context'
  import { formatNumber } from '$lib/ui/format'

  interface Props {
    stories: ListeningStories
    play: boolean
    /** Entrance index of the first card. */
    index: number
  }

  let { stories, play, index }: Props = $props()
  const ui = useUi()
  const number = (value: number) => formatNumber(value, ui.locale)
  const date = (value: LocalDate | number) =>
    new Intl.DateTimeFormat(ui.locale, { day: 'numeric', month: 'short', year: 'numeric' }).format(
      typeof value === 'number' ? value : startOfDay(value),
    )
  const hour = (h: number) => `${String(h).padStart(2, '0')}:00`

  function duration(ms: number): string {
    const minutes = Math.floor(ms / 60_000)
    return minutes < 60
      ? ui.t('insights_duration_minutes', { minutes: number(minutes) })
      : ui.t('insights_duration_hours', { hours: number(Math.floor(minutes / 60)), minutes: number(minutes % 60) })
  }

  const sessions = $derived(stories.sessions)
</script>

{#if sessions.count > 0}
  <Card title={ui.t('insights_sessions')} {play} {index}>
    <div class="pair">
      <div>
        <strong>{number(sessions.count)}</strong>
        <span>{ui.t('insights_sessions_label')}</span>
      </div>
      <div>
        <strong>{duration(sessions.averageMs)}</strong>
        <span>{ui.t('insights_sessions_average')}</span>
      </div>
    </div>
    {#if sessions.typicalStartHour !== null}
      <p>{ui.t('insights_sessions_start', { hour: hour(sessions.typicalStartHour) })}</p>
    {/if}
    {#if sessions.longest}
      <p class="muted">
        {ui.t('insights_sessions_longest', {
          duration: duration(sessions.longest.end - sessions.longest.start),
          songs: ui.tp('insights_songs', sessions.longest.streams, { count: number(sessions.longest.streams) }),
          date: date(sessions.longest.start),
        })}
      </p>
    {/if}
  </Card>
{/if}

{#if stories.obsessions.length > 0}
  <Card title={ui.t('insights_obsessions')} {play} index={index + 1}>
    <ul>
      {#each stories.obsessions as obsession (`${obsession.trackName}|${obsession.artistName}`)}
        <li>
          <Artwork imageUrl={obsession.imageUrl} title={obsession.trackName} size={48} />
          <div class="text">
            <strong>{obsession.trackName}</strong>
            <span class="accent">{obsession.artistName}</span>
            <span class="muted">
              {ui.t('insights_obsession_detail', {
                times: ui.tp('insights_times', obsession.streams, { count: number(obsession.streams) }),
                date: date(obsession.weekStart),
              })}
            </span>
          </div>
        </li>
      {/each}
    </ul>
  </Card>
{/if}

{#if stories.rediscoveries.length > 0}
  <Card title={ui.t('insights_rediscoveries')} {play} index={index + 2}>
    <ul>
      {#each stories.rediscoveries as rediscovery (rediscovery.artistName)}
        <li>
          <Artwork imageUrl={rediscovery.imageUrl} title={rediscovery.artistName} size={48} round />
          <div class="text">
            <strong>{rediscovery.artistName}</strong>
            <span class="accent">
              {ui.tp('insights_days_away', rediscovery.daysAway, { count: number(rediscovery.daysAway) })}
            </span>
            <span class="muted">{ui.t('insights_returned_on', { date: date(rediscovery.returnedOn) })}</span>
          </div>
        </li>
      {/each}
    </ul>
  </Card>
{/if}

<style>
  .pair {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--space-3);
    margin-bottom: var(--space-3);
  }
  .pair div {
    display: flex;
    flex-direction: column;
  }
  .pair strong {
    font-family: var(--font-display);
    font-size: 1.8rem;
    font-variant-numeric: tabular-nums;
  }
  .pair span {
    color: var(--on-surface-variant);
    font-size: 0.88rem;
  }
  p {
    margin: 0 0 var(--space-1);
  }
  .muted {
    color: var(--on-surface-variant);
    font-size: 0.88rem;
  }
  ul {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }
  li {
    display: flex;
    align-items: center;
    gap: var(--space-3);
  }
  .text {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }
  .text strong,
  .text span:not(.muted) {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .accent {
    color: var(--primary);
    font-size: 0.9rem;
  }
</style>
