/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import type { PlayEvent } from '$lib/model/music'
import { addDays, localDateOf, startOfDay, weekStart, type LocalDate } from './dates'
import { STREAM_MS, type Accumulator } from './stats'

/** Weekly challenges (Monday to Sunday, local time), in display order. */
export const CHALLENGES = ['explorer', 'variety', 'consistency'] as const
export type Challenge = (typeof CHALLENGES)[number]

/** How much each challenge takes to complete (Challenge.target). */
export const CHALLENGE_TARGETS: Readonly<Record<Challenge, number>> = { explorer: 5, variety: 20, consistency: 5 }

export interface ChallengeProgress {
  readonly challenge: Challenge
  readonly value: number
  readonly completed: boolean
}

/** The challenges completed in one week: one badge each. */
export interface WeekBadges {
  readonly weekStart: LocalDate
  readonly challenges: readonly Challenge[]
}

export interface WeeklyChallenges {
  readonly weekStart: LocalDate
  /** Days left in this week, today included (1 on Sunday). */
  readonly daysLeft: number
  readonly progress: readonly ChallengeProgress[]
  /** Weeks with at least one badge, oldest first (this week included). */
  readonly earned: readonly WeekBadges[]
}

export const badgeCount = (challenges: WeeklyChallenges, challenge: Challenge): number =>
  challenges.earned.filter((week) => week.challenges.includes(challenge)).length

/** Weeks in which every challenge was completed. */
export const perfectWeeks = (challenges: WeeklyChallenges): number =>
  challenges.earned.filter((week) => week.challenges.length === CHALLENGES.length).length

/** Badges earned in the weeks that start on or after `start` (what the friends ranking receives). */
export const badgesSince = (challenges: WeeklyChallenges, start: LocalDate): number =>
  challenges.earned.filter((week) => week.weekStart >= start).reduce((sum, week) => sum + week.challenges.length, 0)

const DAY_MS = 86_400_000

/**
 * Port of WeeklyChallengesAccumulator.kt (same rules, same test cases). Feed it every play, oldest
 * first, over the whole history up to now. Only streams (30 s or more) count.
 * - Explorer: artists streamed for the first time ever; the first week of the history has nothing to
 *   compare with, so it never earns this badge.
 * - Variety: different artists streamed.
 * - Consistency: days with at least one stream.
 */
export class WeeklyChallengesAccumulator implements Accumulator<WeeklyChallenges> {
  readonly #seenArtists = new Set<string>()
  #firstWeek: LocalDate | null = null
  #week: LocalDate | null = null
  readonly #weekArtists = new Set<string>()
  readonly #weekDays = new Set<LocalDate>()
  #weekNewArtists = 0
  readonly #earned: WeekBadges[] = []

  constructor(
    private readonly today: LocalDate,
    private readonly dateOf: (epochMs: number) => LocalDate = localDateOf,
  ) {}

  add(play: PlayEvent) {
    if (play.msPlayed < STREAM_MS) return
    const day = this.dateOf(play.playedAt)
    if (day > this.today) return
    const playWeek = weekStart(day)
    if (playWeek !== this.#week) {
      this.#closeWeek()
      this.#week = playWeek
      this.#firstWeek ??= playWeek
    }
    this.#weekDays.add(day)
    this.#weekArtists.add(play.artistName)
    if (!this.#seenArtists.has(play.artistName)) {
      this.#seenArtists.add(play.artistName)
      if (playWeek !== this.#firstWeek) this.#weekNewArtists++
    }
  }

  result(): WeeklyChallenges {
    const current = weekStart(this.today)
    const isCurrent = this.#week === current
    const progress = CHALLENGES.map((challenge) => {
      const value = isCurrent ? this.#valueOf(challenge) : 0
      return { challenge, value, completed: value >= CHALLENGE_TARGETS[challenge] }
    })
    // The last week fed is still open: this week, or a past one if nothing was streamed since.
    const open = this.#badgesOfWeek()
    const daysLeft = Math.round((startOfDay(addDays(current, 7)) - startOfDay(this.today)) / DAY_MS)
    return { weekStart: current, daysLeft, progress, earned: open ? [...this.#earned, open] : [...this.#earned] }
  }

  #closeWeek() {
    const badges = this.#badgesOfWeek()
    if (badges) this.#earned.push(badges)
    this.#weekArtists.clear()
    this.#weekDays.clear()
    this.#weekNewArtists = 0
  }

  #badgesOfWeek(): WeekBadges | null {
    if (this.#week === null) return null
    const completed = CHALLENGES.filter((challenge) => this.#valueOf(challenge) >= CHALLENGE_TARGETS[challenge])
    return completed.length > 0 ? { weekStart: this.#week, challenges: completed } : null
  }

  #valueOf(challenge: Challenge): number {
    switch (challenge) {
      case 'explorer':
        return this.#weekNewArtists
      case 'variety':
        return this.#weekArtists.size
      case 'consistency':
        return this.#weekDays.size
    }
  }
}
