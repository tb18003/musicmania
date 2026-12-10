<!--
  MusicMania - open-source Spotify listening statistics for the web.
  Copyright (C) 2026 MusicMania contributors
  SPDX-License-Identifier: GPL-3.0-or-later
-->
<script lang="ts">
  import {
    badgeCount,
    CHALLENGE_TARGETS,
    CHALLENGES,
    perfectWeeks,
    type Challenge,
    type WeeklyChallenges,
  } from '$lib/domain/challenges'
  import Card from '$lib/ui/components/Card.svelte'
  import { useUi } from '$lib/ui/context'
  import type { MessageKey } from '$lib/ui/i18n/en'

  interface Props {
    challenges: WeeklyChallenges
    play: boolean
    index: number
  }

  let { challenges, play, index }: Props = $props()
  const ui = useUi()

  const EMOJI: Record<Challenge, string> = { explorer: '🧭', variety: '🎨', consistency: '📅' }
  const title = (challenge: Challenge) => ui.t(`insights_challenge_${challenge}` as MessageKey)
  const perfect = $derived(perfectWeeks(challenges))
</script>

<Card title={ui.t('insights_challenges')} {play} {index}>
  <p class="muted">
    {challenges.daysLeft === 1
      ? ui.t('insights_challenges_last_day')
      : ui.t('insights_challenges_days_left', { count: challenges.daysLeft })}
  </p>
  <ul class="challenges">
    {#each challenges.progress as progress (progress.challenge)}
      {@const target = CHALLENGE_TARGETS[progress.challenge]}
      <li
        aria-label={ui.t('insights_challenge_progress', {
          name: title(progress.challenge),
          value: Math.min(progress.value, target),
          target,
        })}
      >
        <span class="emoji" aria-hidden="true">{EMOJI[progress.challenge]}</span>
        <div class="body" aria-hidden="true">
          <div class="row">
            <strong>{title(progress.challenge)}</strong>
            {#if progress.completed}
              <span class="done">✓</span>
            {:else}
              <span class="count">{progress.value}/{target}</span>
            {/if}
          </div>
          <span class="muted small">{ui.tp(`insights_challenge_${progress.challenge}_goal`, target)}</span>
          <div class="bar" class:complete={progress.completed}>
            <span style:width={`${Math.min(progress.value / target, 1) * 100}%`}></span>
          </div>
        </div>
      </li>
    {/each}
  </ul>

  <h3>{ui.t('insights_badges')}</h3>
  <ul class="badges">
    {#each CHALLENGES as challenge (challenge)}
      {@const count = badgeCount(challenges, challenge)}
      <li
        class:locked={count === 0}
        aria-label={ui.tp('insights_badge_description', count, { name: title(challenge) })}
      >
        <span class="emoji" aria-hidden="true">{EMOJI[challenge]}</span>
        <strong aria-hidden="true">×{count}</strong>
        <span class="muted small" aria-hidden="true">{title(challenge)}</span>
      </li>
    {/each}
  </ul>
  <p class="muted small">
    {#if perfect > 0}
      {ui.tp('insights_perfect_weeks', perfect)}
    {:else if challenges.earned.length === 0}
      {ui.t('insights_badges_none')}
    {:else}
      {ui.t('insights_badges_perfect_hint')}
    {/if}
  </p>
</Card>

<style>
  .muted {
    margin: 0 0 var(--space-3);
    color: var(--on-surface-variant);
  }
  .small {
    font-size: 0.85rem;
    margin: 0;
  }
  ul {
    list-style: none;
    margin: 0;
    padding: 0;
  }
  .challenges {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    margin-bottom: var(--space-4);
  }
  .challenges li {
    display: flex;
    gap: var(--space-3);
    align-items: center;
  }
  .challenges .emoji {
    flex: none;
    display: grid;
    place-items: center;
    width: 40px;
    height: 40px;
    border-radius: 50%;
    background: var(--surface-highest);
    font-size: 1.2rem;
  }
  .body {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
  }
  .row {
    display: flex;
    justify-content: space-between;
    align-items: baseline;
    gap: var(--space-2);
  }
  .count {
    font-weight: 700;
    font-size: 0.9rem;
  }
  .done {
    color: var(--primary);
    font-weight: 700;
  }
  .bar {
    height: 6px;
    margin-top: var(--space-1);
    border-radius: 999px;
    background: var(--surface-highest);
    overflow: hidden;
  }
  .bar span {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: var(--tertiary);
  }
  .bar.complete span {
    background: var(--primary);
  }
  h3 {
    font-size: 0.95rem;
    margin: 0 0 var(--space-3);
    padding-top: var(--space-4);
    border-top: 1px solid var(--outline);
  }
  .badges {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: var(--space-3);
    margin-bottom: var(--space-3);
  }
  .badges li {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: var(--space-3) var(--space-2);
    border-radius: var(--radius-s);
    background: var(--surface-highest);
    text-align: center;
  }
  .badges .emoji {
    font-size: 1.6rem;
  }
  .badges strong {
    color: var(--primary);
    font-size: 1.1rem;
  }
  .badges li.locked .emoji {
    opacity: 0.35;
  }
  .badges li.locked strong {
    color: var(--on-surface-variant);
  }
</style>
