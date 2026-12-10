/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import type { Ranked, TopTrack } from '$lib/model/top'
import { addDays, localDateOf, startOfDay, type LocalDate } from './dates'
import type { HistoryRepository } from './repositories'
import { feed } from './stats'
import { topTracksAccumulator } from './top'

export const MAX_YEARS = 5
export const DAYS_AROUND = 3

/** The song you played most around today's date, some years ago. */
export interface OnThisDay {
  readonly yearsAgo: number
  readonly track: Ranked<TopTrack>
}

/** Same date, `years` earlier (29 February falls back to the 28th). */
function yearsBefore(date: LocalDate, years: number): LocalDate {
  const [year, month, day] = date.split('-').map(Number) as [number, number, number]
  const shifted = new Date(year - years, month - 1, day)
  if (shifted.getMonth() !== month - 1) shifted.setDate(0)
  return localDateOf(shifted.getTime())
}

/** Port of `GetOnThisDayUseCase`: the top track of the week around this date, 1 to 5 years ago. */
export async function onThisDay(history: HistoryRepository, now: number): Promise<OnThisDay[]> {
  const today = localDateOf(now)
  const years = Array.from({ length: MAX_YEARS }, (_, index) => index + 1)
  const found = await Promise.all(
    years.map(async (yearsAgo) => {
      const day = yearsBefore(today, yearsAgo)
      const plays = await history.playsBetween(
        startOfDay(addDays(day, -DAYS_AROUND)),
        startOfDay(addDays(day, DAYS_AROUND + 1)),
      )
      const ranking = topTracksAccumulator(1)
      feed(plays, ranking)
      const [track] = ranking.result()
      return track && (track.streams ?? 0) > 0 ? { yearsAgo, track } : null
    }),
  )
  return found.filter((memory): memory is OnThisDay => memory !== null)
}
