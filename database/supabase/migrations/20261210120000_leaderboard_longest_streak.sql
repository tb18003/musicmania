-- MusicMania cloud schema: the best streak next to the current one in the ranking.
-- Licensed under GPL-3.0-or-later. See database/README.md for the access model.
--
-- The streak ranking still orders by the current streak; each row now also carries the person's
-- longest streak so the apps can show it. `create or replace view` only allows appending columns,
-- so the existing ones keep their names, types and order.

create or replace view musicmania.leaderboard
    with (security_invoker = true)
as
select
    s.period_kind,
    s.period_start,
    s.spotify_user_id,
    coalesce(p.display_name, a.display_name) as display_name,
    p.avatar_url,
    s.minutes,
    s.streams,
    s.current_streak,
    s.unique_artists,
    rank() over (partition by s.period_kind, s.period_start order by s.minutes desc) as minutes_rank,
    rank() over (partition by s.period_kind, s.period_start order by s.streams desc) as streams_rank,
    rank() over (partition by s.period_kind, s.period_start order by s.current_streak desc) as streak_rank,
    rank() over (partition by s.period_kind, s.period_start order by s.unique_artists desc) as unique_artists_rank,
    s.longest_streak
from musicmania.stat_periods s
join musicmania.profiles p using (spotify_user_id)
join musicmania.allowlist a using (spotify_user_id)
where p.sharing_enabled and a.enabled;
