# Musique

Private Android music app: search Bilibili videos and play the audio.
Private use only, not shared, not published.

- Display name: Musique (French for music)
- Package / applicationId: `com.siyu.musique`
- Stack: native Android, Kotlin, Jetpack Compose, single Activity
- minSdk 26, targetSdk 36, compileSdk 36
- Current version: 0.1.5 (see Versioning below)

## What it does

Anonymous, no login, no search history, no playback history, no lyrics.

- **Search**: keyword search through `search/all/v2` (20 results per
  page, Bilibili's own order, never re-sorted), with suggestions.
  A BV id goes straight to the video; `av<number>` converts to BV
  first. Tapping a result fills in its parts (cid) through the
  signed `wbi/view` endpoint, with pagelist as the cid-only
  fallback.
- **Play**: Media3 ExoPlayer streaming, background playback through
  a MediaSessionService, wake lock held while playing so
  screen-off track changes work. Player page is a full-screen
  overlay above the tabs; swipe down to dismiss (follows the
  finger, 120dp or a fast fling, ends in a fade). Mini player bar
  floats above all pages. Progress bar with seek, in-app volume
  (independent of phone volume).
- **Quality**: Best (default), 192K, 132K, 64K, persisted. Best
  tries 30251 (Hi-Res), 30250, 30280, 30232, 30216 in that order;
  each setting falls back downward only. Anonymous play URLs top
  out at 192K AAC; FLAC and Dolby need a Bilibili login plus VIP,
  which the app does not do.
- **Repeat and shuffle**: repeat OFF / ALL / ONE plus shuffle,
  all persisted. Shuffle plays the queue in rounds: a random
  order covering every track once before any of them repeats,
  then a fresh round (the track that ended a round never opens
  the next one). Previous walks back through what played, and
  next replays forward before drawing. Shuffle never walks
  into a video's parts, and rounds keep coming whatever the
  repeat mode.
- **Queue**: the player queue sheet shows a video's parts as a
  tree under the whole-video row only. Next, previous, and
  auto-advance walk the parts of a whole-video entry, then
  continue down the list. A tap on a part entry plays that part
  directly and never expands it; a whole-video entry restarts
  from its first part when re-selected after switching away.
  There is no playback restore: a restarted process starts with
  no track, queue, or position.
- **Playlists**: Default plus any number of custom playlists, all
  stored in DataStore. Custom playlists are renameable and
  deletable (long-press menu on the playlist list); Default and
  Downloads are not. Playlist detail: long-press enters selection
  mode with a contextual action bar and circular checkboxes;
  drag-handle reorder in Default and custom playlists only
  (order saved on drop). Downloads is a built-in playlist that
  fills itself on download; removing a song from it deletes its
  file.
- **Downloads**: app-private files, one file per song at the
  current quality preference. Playback checks the downloaded
  file before going to the network, including for whole-video
  playlist entries, so a downloaded song still plays after
  the uploader deletes the video. Downloads run in the
  ViewModel scope, so leaving the player page or switching tabs
  does not stop one; killing the app ends it (no foreground
  service, no resume, no retry).
- **Settings**: language (English, Simplified Chinese, French;
  defaults to the phone language), combined cache size with a
  clear button (asks first), and a manual update check.
- **Update check**: manual, in Settings. It compares the
  installed versionCode against `version.json` from the latest
  GitHub Release and, when there is a newer build, downloads
  the APK and installs it through a PackageInstaller session.

## How playback and downloads reach the audio

Play URLs come from `playurl` (fnval 4048, unsigned), resolved
fresh on every tap and never cached. Each play URL ships a base
mirror plus backup mirrors; on an HTTP error, or after a 10
second buffering stall, the player fails over to the next mirror
and resumes at the stalled position. On an HTTP playback failure
the URL is refetched once, then the player stops in the error
state. Per-tap intent numbers discard stale resolves, so tapping
A then B never plays A.

The upos CDN rejects plain GETs on play URLs (Akamai answers 403,
Shenzhen COS answers 567), so every request the app makes to it
carries a `Range` header: the downloader sends `bytes=0-` on every
download, and the player wraps its upstream data source
(`RangeForcingDataSource`) so a request Media3 would otherwise
send without a Range header (a fresh start: position 0, unset
length) gets one too. The decision lives in the pure
`RangeRequestPolicy` so it is covered by unit tests. Failure logs
carry the Media3 error code and the HTTP status
(`code=... status=...`) on the player failover and error lines.

The audio cache is a 200MB LRU SimpleCache keyed by
`bvid:cid:qualityId`, shared by the player and the settings
screen (resolved fresh on every use: a released SimpleCache
throws on every call). Coil cover images have their own
uncapped disk cache; covers are CDN-resized.

Bootstrap (device identity, buvid pair, GenWebTicket, WBI keys)
runs in the background and never blocks startup or search;
its state persists in DataStore.

## Project layout

```
app/src/main/java/com/siyu/musique/
  ui/        Compose screens, SearchViewModel (search, player,
             queue, playlists, quality, modes, volume, cache,
             logs, language, downloads, update)
  player/    ExoPlayer engine, playback service, cache holder,
             mirror failover, Range forcing
  data/      repository, API client, bootstrap, downloads,
             update check
  core/      pure Kotlin: WBI signing, cookies, logging, errors
  model/     Track, Playlist, quality and mode types
```

Tap, expansion, and highlight decisions for the three lists live
in pure functions in `ui/ListRowDecisions.kt`, covered by unit
tests. Errors are rendered by `describeError` (API code, network,
parse, HTTP status, otherwise the exception class name) and
never include exception messages or URLs. Logs never contain
full play URLs, cookies, tickets, or keys: hosts, ids, counts,
and error kinds only. Open the in-app log screen with the
日志 button: the last 300 lines, auto-scrolled, with Copy and
Clear; the same lines are in logcat under tag `Musique`.

## Build and test

### Run in Android Studio

Prerequisites: Android Studio (latest stable), JDK 17 (bundled),
Android SDK 36.

1. Open Android Studio, choose Open, select this `musique` folder.
2. Let Gradle sync finish (first sync downloads dependencies).
3. Run on a phone or an emulator (API 36 recommended). The app
   opens on an empty Home screen; search a keyword (or a BV id,
   or `av<number>`) and tap a row to play.

The usual install route is the release APK (see below), not
Studio deploy: the two builds are signed with different keys
and cannot install over each other without an uninstall.

### Command line (Windows PowerShell)

From the `musique` folder:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

`assembleDebug` writes the debug APK under
`app\build\outputs\apk\debug\`. The delivered file is always
called `musique.apk`. `testDebugUnitTest` runs the unit tests;
the report is at
`app\build\reports\tests\testDebugUnitTest\index.html`.

### GitHub Actions (the real build machine)

Every push to `main` (and every manual run) builds the debug APK
in CI: see `.github/workflows/build-apk.yml`. It checks out the
repo, sets up Temurin JDK 17 and Gradle, runs
`./gradlew assembleDebug`, and keeps the APK as the `musique`
Actions artifact for 30 days. Only a `v*` tag publishes a
release: pushing a version tag makes CI publish a versioned
release with `musique.apk` and `version.json`. Re-pushing an
existing version tag replaces its release (the workflow deletes
any existing release for the tag first).

Signing: the release keystore lives only in GitHub Actions
secrets; the workflow decodes it per run and the build reads
the keystore path and passwords from the environment, falling
back to the default debug key when unset (local Studio builds).
Never regenerate the keystore casually: installed copies refuse
updates from a build signed with a different key. The Play
Protect prompt on install is the unknown-sideloaded-app flag,
not a signature problem.

`versionCode` is the CI run number (`GITHUB_RUN_NUMBER`, fallback
1 for local builds); the update check compares versionCode, not
versionName.

### Versioning

A version is tagged only when its features are complete, never
one version per commit. Current versionName is 0.1.5. Pushing
main only builds; pushing a `v*` tag builds and publishes.

## Unit tests

503 tests in 51 test classes (all in `app/src/test`), run with
`testDebugUnitTest` or, in the agent sandbox where Gradle cannot
run (the daemon needs loopback TCP, which is blocked), with the
kotlinc + Compose-compiler-plugin script that compiles all main
sources and runs JUnitCore. Every feature ships with tests in the
same step; decision logic lives in pure functions so the suite
can cover it. The Compose UI files, the DataStore stores, and
the Android log sink are statically reviewed only.

## Privacy

No login, no account, no search or playback history, no cloud
backup (`allowBackup` is false), downloads and cache are
app-private storage. Uninstall removes everything.
