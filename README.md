# MusicMania

**Your music, beautifully decoded.** An open-source Android app that turns your Spotify
listening into rich, animated statistics — tops with live ranking changes, your lifetime
history, a 24-hour listening clock, streaks, milestones and a story-style recap you can
open any day of the year. On iPhone (or any browser), the same stats run as an installable
**web app**.

Private by design: everything is computed and stored **on your device**. No tracking, no ads.
The only server is the optional friends ranking, which receives opt-in totals, never your history.

> MusicMania is an independent project, not affiliated with or endorsed by Spotify AB.

## Features

| | |
|---|---|
| 🏆 **Tops** | Tracks, artists, albums and genres for 4 weeks / 6 months / 1 year / all time, with ▲▼ NEW movement versus the previous snapshot (all time: versus the same ranking 7 days ago), and a shareable cover mosaic where the most played covers are the biggest |
| 🎧 **Now playing** | Live card that tints itself with the album art, with the cover spinning as a vinyl record and smooth progress (some artists hide a small easter egg) |
| 🕰️ **On this day** | The song you played most around today's date, one to five years ago |
| 🕘 **History** | Every play, grouped by day, kept up to date by an hourly background sync |
| 📦 **Lifetime import** | Import Spotify's *Extended Streaming History* (`.zip` or `.json`) for free, on device |
| 🧭 **Insights** | Listening clock, weekday × hour heatmap, streaks, skip/shuffle rates, platforms, period comparison, listening sessions, obsessions (a song on repeat for a week), rediscovered artists, milestones, weekly challenges (Explorer, Variety, Consistency) with badges |
| ✨ **Recap** | "Wrapped, any time": animated stories for any month or year, with a shareable card |
| 🔎 **Details** | Per track/artist/album: your streams, minutes, first/last listen, monthly chart |
| ➕ **Playlists** | Turn your top tracks into a private Spotify playlist |
| 📱 **Widget** | Today's minutes and this week's top artist on your home screen |
| 🎨 **Design** | Dark-first minimal UI, shared-element transitions, animated charts, Material You option, *reduce motion* support, English & Spanish |
| 🧪 **Demo mode** | Explore everything with generated sample data, no account needed |
| 🥇 **Friends ranking** | Optional: compare minutes, streams, streaks and artists with up to five friends (opt-in totals only), with a taste-compatibility score computed on your device and each friend's challenge badges |
| 🍏 **iPhone** | The installable web app: home, tops, history, lifetime import and the ranking, no App Store needed |

## Getting started

### Requirements
- Android Studio (recent) or JDK 21, Android SDK 36.
- A device or emulator running Android 8.0 (API 26) or newer.

### Repository layout
| Directory | Contents |
|---|---|
| [`mobile/`](mobile) | The Android app (Gradle project). Open this folder in Android Studio. |
| [`api/`](api) | Kotlin/Ktor API for the optional friends leaderboard; authenticates with the user's Spotify token. |
| [`database/`](database) | Cloud database schema for the optional friends leaderboard (Supabase/Postgres migrations + pgTAP tests). |
| [`web/`](web) | The installable web app (PWA) for iPhone and browsers: TypeScript + Svelte, published to GitHub Pages. |
| [`config/`](config) | Static-analysis configuration shared by every Kotlin project (Detekt, license header). |
| [`docs/`](docs) | Architecture decisions (ADRs) and setup guides. |

### Install the app
Signed APKs are attached to each [GitHub release](https://github.com/tb18003/musicmania/releases)
(`musicmania-X.Y.Z.apk`). The app tells you when a newer one is out. Maintainers: see
[`docs/setup/android-release.md`](docs/setup/android-release.md).

### Build and run (demo mode)
```bash
git clone https://github.com/tb18003/musicmania.git
cd musicmania/mobile
cp local.properties.example local.properties   # set sdk.dir
./gradlew installDebug
```
Open the app and tap **Explore with demo data**.

### Connect your Spotify account
Spotify now requires an HTTPS redirect, so a one-time setup is needed:

1. Create an app at the [Spotify Developer Dashboard](https://developer.spotify.com/dashboard)
   (the owner needs Spotify Premium) and select *Web API*.
2. Choose a redirect URL you control, e.g. `https://<you>.github.io/musicmania/callback`,
   and register it in the dashboard.
3. Publish `assetlinks.json` for that domain so Android verifies the App Link — full guide in
   [`docs/setup/spotify-app-links.md`](docs/setup/spotify-app-links.md).
4. Add up to 5 users (Development Mode limit) under *User Management*.
5. Put your values in `mobile/local.properties`:
   ```properties
   SPOTIFY_CLIENT_ID=your_client_id
   SPOTIFY_REDIRECT_URI=https://you.github.io/musicmania/callback
   ```

No client secret is used — the app uses the OAuth Authorization Code flow with PKCE.

### Friends ranking (optional)
With the cloud parts deployed ([`database/`](database), [`api/`](api)), up to five allow-listed friends
can compare their stats. Add the API URL to `mobile/local.properties`:
```properties
MUSICMANIA_API_URL=https://your-api.run.app
```
A **Ranking** tab appears. Sharing is opt-in (off by default) and only totals per week, month, year
and all time are uploaded (minutes, streams, streaks, unique artists, challenge badges, top 10 with their public Spotify
cover links) — never your history. Tap a friend to see their top artists and tracks with covers.
You can stop sharing and delete your server data any time in *Settings → Friends ranking*.
Without the URL, MusicMania stays 100 % local.

### Use MusicMania on iPhone
The web app lives at `https://<you>.github.io/musicmania/` once deployed
([`docs/setup/web-deploy.md`](docs/setup/web-deploy.md)). Open it in Safari, tap **Share → Add to
Home Screen**, and sign in with Spotify. A one-page guide to send to friends:
[English](docs/guides/iphone-en.md) · [Español](docs/guides/iphone-es.md).

iOS lets web apps do no background work, so the web app saves Spotify's last 50 plays each time
it is opened; importing the Spotify data export fills any gap. Development: [`web/README.md`](web/README.md).

### Import your lifetime history
In the app (Android or web): *Settings → Import* and follow the steps. Request
**Extended streaming history** on Spotify's [privacy page](https://www.spotify.com/account/privacy/);
the export can take a few days to arrive.

## Architecture

Multi-module Clean Architecture with MVVM/UDF, offline-first Room database, Hilt DI and
Jetpack Compose. See [`CLAUDE.md`](CLAUDE.md) for the full guide and
[`docs/adr`](docs/adr) for the key decisions.

```
app → feature:* → core:domain ← core:data → core:network / core:database / core:datastore
                 ↘ core:ui → core:designsystem
```

## Quality

From `mobile/`:
```bash
./gradlew spotlessCheck detekt lintDebug testDebugUnitTest test koverHtmlReport
```
Unit, integration (Room/MockWebServer/Robolectric), architecture (Konsist) and screenshot
(Roborazzi) tests run in CI on every pull request.

Instrumented tests (Android Keystore + Tink, Room schema, OAuth App Link resolution and an
end-to-end demo journey) run on a device or on a Gradle Managed Device:

```bash
./gradlew connectedDebugAndroidTest      # on a connected device or running emulator
./gradlew pixel6Api34DebugAndroidTest    # on a managed emulator (downloads an ATD image)
```

## Performance

Release builds ship a committed **Baseline Profile** (see [ADR 0007](docs/adr/0007-baseline-profile.md)).
Regenerate it after significant UI changes and measure cold start with Macrobenchmark:

```bash
./gradlew :app:generateReleaseBaselineProfile                                    # managed device
./gradlew :app:generateReleaseBaselineProfile -Pmusicmania.baselineprofile.connected  # running device, API 33+
./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest   -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=Macrobenchmark
```

## Security

Tokens are encrypted with Google Tink (AES-256-GCM) under an Android Keystore key, never
logged and excluded from backups; the web app keeps its refresh token under a non-extractable
WebCrypto key and runs under a strict Content Security Policy. Read [`SECURITY.md`](SECURITY.md)
for the threat model (app, ranking API and web) and how to report vulnerabilities.

## Contributing

Contributions are welcome! Please read [`CONTRIBUTING.md`](CONTRIBUTING.md) and the
[code of conduct](CODE_OF_CONDUCT.md). Work happens on `develop`; `master` only holds releases.

## License

Copyright (C) 2026 MusicMania contributors.

This program is free software: you can redistribute it and/or modify it under the terms of
the GNU General Public License as published by the Free Software Foundation, either version 3
of the License, or (at your option) any later version. See [`LICENSE`](LICENSE).

Third-party: Space Grotesk font © The Space Grotesk Project Authors, SIL Open Font License 1.1
([`third_party/SpaceGrotesk-OFL.txt`](third_party/SpaceGrotesk-OFL.txt)).
