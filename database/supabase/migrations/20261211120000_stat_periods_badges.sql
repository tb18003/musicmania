-- MusicMania cloud schema: weekly-challenge badges as one more shared aggregate.
-- Licensed under GPL-3.0-or-later. See database/README.md for the access model.
--
-- The apps compute weekly challenges (new artists, variety, active days) on the device; each
-- challenge completed in a week is one badge. A period only stores how many badges were earned in
-- the weeks that start inside it: at most three per week, so the bound below fits a century.
-- Existing rows default to zero; the leaderboard view is unchanged (badges are shown per friend).

alter table musicmania.stat_periods
    add column badges integer not null default 0 check (badges between 0 and 16000);
