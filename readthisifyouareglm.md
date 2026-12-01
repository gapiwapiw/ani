# ani-cine — read this if you are GLM

`ani-cine` is a second Android app module in this repo: a client for the same
resolver.js backend, but with the **Cinemana visual style and layout** instead of
the original Ani theme. The original `app` module is untouched — both apps build
from the same repo and share nothing at runtime (separate applicationId
`app.ani.cine`, so they can be installed side by side).

## Project structure

```
anime.json                       # home-menu config (featured + genre rows) — edit this
resolver.js                      # shared scraping backend (single source of truth)
ani-cine/
  build.gradle.kts               # app.ani.cine, BuildConfig.ANIME_URL / RESOLVER_URL
  src/main/AndroidManifest.xml   # supportsRtl, locale configChanges
  src/main/java/app/ani/cine/
    Graph.kt                     # manual DI: store, repo, downloads (+ AnimeConfigRepo.init)
    CineMainActivity.kt          # attachBaseContext wraps LocaleHelper (prefs.lang)
    CineApplication.kt
    CineDownloadService.kt       # Media3 DownloadManager foreground service
    data/                        # Models, Resolver (QuickJS), Repo, Store (state.json),
                                 # Show, Playback, Subs, Downloads, AnimeConfig
    ui/                          # CineApp (nav), Home, Search, Show, Player, Sheets,
                                 # Downloads, Settings, Components, Icons, Theme
  src/main/res/
    font/almarai_regular.ttf     # bundled Cinemana font (SIL OFL 1.0)
    font/almarai_bold.ttf
    values/strings.xml           # English
    values-ar/strings.xml        # Arabic (full RTL support)
.github/workflows/build-cine.yml # builds :ani-cine:assembleDebug, artifact "cine-debug"
```

## Architecture

Same decisions as the main app (see HANDOFF.md — do not reopen):

- Kotlin/Compose (no Material3 dependency — only foundation/ui/animation; dialogs
  like the "remove from recents" confirm are hand-built).
- Media3 ExoPlayer + HLS + DownloadService (max 2 parallel downloads).
- All site scraping lives in repo-root `resolver.js`, run through QuickJS
  (`io.github.dokar3:quickjs-kt`). The resolver loads: remote `BuildConfig.RESOLVER_URL`,
  then cached copy, then bundled copy (copied from `resolver.js` at build time by
  the `copyResolver` task; `anime.json` is copied by `copyAnime`).
- Persistence: `state.json` in filesDir via org.json (no Room/KSP).
- Package `app.ani.cine` is a full copy of `app.ani.data` + `app.ani.ui` with the
  Cinemana theme and the tweaks below. If you fix a data-layer bug, fix it in
  **both** modules or extract a shared module.

Differences from the main app:

- **Theme** (`ui/Theme.kt`): Cinemana palette — bg `#051016`, surfaces `#0C161F`
  `#141E28` `#1C2836`, hairline `0x14FFFFFF`, text `#FFFFFF`, muted `#90949D`,
  accent red `#C8140B` / `#E0483C`, IMDb badge `#FAEC58` on `#0A0A0A`. Almarai font
  everywhere (`CineFont`).
- **Home** (`ui/Home.kt`): no generic movies/series rows and no المجموعات block.
  Sections: big featured posters (from `anime.json` `featured`, IMDb badge + tag
  such as "4K") → Continue watching → genre rows (from `anime.json` `rows`).
- **Search** (`ui/Search.kt`): Cinemana layout kept. Recent searches = recently
  viewed shows (no text-query history is saved at all). Long-press a recent item →
  custom confirm dialog → removes it from recents.
- **Player** (`ui/Player.kt`): resolution, subtitles, aspect ratio, seek step
  (per-pref 5/10/15/30/60s), speed, auto-next toggle, and an "Ani settings" row
  that closes the player and opens the Settings tab. No content-scrubbing toggle.
- **Show details** (`ui/Show.kt`): no cast/crew (الكادر والطاقم), no similar works
  (اعمال مشابهة).
- **Tabs**: Home, Downloads, Search, Settings (Person icon; الحساب renamed to
  الإعدادات). No Sections tab, no Cinemana login/promo/other-apps cards.
- **i18n**: all UI text via `stringResource`; EN in `values/`, AR in `values-ar/`.
  Language is set in Settings → App language (System/English/العربية), stored as
  `prefs.lang` in state.json ("system"/"en"/"ar"), applied in
  `CineMainActivity.attachBaseContext` via `LocaleHelper.wrap()` (also sets layout
  direction for RTL), activity recreates on change. Genre row titles use
  `titleAr` when the locale is Arabic.

## anime.json format

Kept at repo root (like resolver.js), copied into assets at build time and also
fetched at runtime from `BuildConfig.ANIME_URL`
(default `https://raw.githubusercontent.com/gapiwapiw/ani/main/anime.json`,
override with `-PanimeUrl=...` or env `ANIME_URL`). Remote is tried first,
bundled copy is the fallback; Settings → Home menu source → refresh re-fetches.

```json
{
  "version": 1,
  "featured": [
    { "title": "Frieren: Beyond Journey's End", "tag": "4K" },
    { "title": "Jujutsu Kaisen", "tag": "famous" }
  ],
  "rows": [
    {
      "id": "action",
      "title": "Action",
      "titleAr": "أكشن",
      "titles": ["Attack on Titan", "Jujutsu Kaisen"]
    }
  ]
}
```

- `featured`: big hero posters on top of Home. `tag` is a free-form badge
  ("4K", "famous", anything).
- `rows`: genre shelves under the hero. `title` is the EN heading, `titleAr` the
  AR heading, `titles[]` are exact show titles — each is resolved through
  `search(title)` (first result wins) when the config loads; results that resolve
  to nothing are skipped silently. Titles must match what the resolver/search
  returns, otherwise the shelf entry disappears.

## Build setup

- CI: `.github/workflows/build-cine.yml` → `gradle :ani-cine:assembleDebug`,
  artifact **cine-debug**. Triggers on pushes/PRs touching `ani-cine/**`,
  `anime.json`, `resolver.js`, Gradle files; also `workflow_dispatch`.
- The main `build.yml` builds both modules (`assembleDebug`) — its artifact only
  globs `app/…/apk`, so it stays app-only.
- JDK 21 temurin, Gradle 9.9.2, AGP 9.5.3 (built-in Kotlin — never apply
  `org.jetbrains.kotlin.android`), compileSdk 37.1.
- The sandbox cannot reach Maven/Gradle hosts; there is no local build. Verify
  everything by pushing and reading the CI run log via the Actions API.

## Key implementation notes

- `AnimeConfigRepo` (data/AnimeConfig.kt) holds `config`/`resolved` as Compose
  state; `resolveAll()` searches each configured title and calls
  `Graph.store.remember(group)` so hero/row items also appear in Continue
  watching and recents naturally.
- `Prefs` in the cine Store adds `seekStep: Int = 10`, `autoNext: Boolean = true`,
  `lang: String = "system"`; text-search history (`recentQ`) was removed and
  replaced by `removeRecent(key)` for the long-press delete.
- The player's settings panel and the Settings screen share the same prefs, so
  changing seek step / auto-next in either place is reflected everywhere.
- Almarai fonts are extracted from the Cinemana APK, licensed SIL Open Font
  License 1.0 — fine to redistribute.
