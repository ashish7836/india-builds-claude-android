# India Builds Atlas — native Android app (Kotlin + Jetpack Compose)

A single offline atlas of India's infrastructure, industrial, defence, science and deep-tech
projects: **1,313 entries** across **48 sectors**, plus **34 national programmes**, **33 global
partnerships**, **62 route corridors** and a **225-place gazetteer** — all bundled in the APK,
with a hand-drawn vector map of India. No web view, no network calls.

- **App name:** India Builds Atlas
- **Package:** `com.indiabuilds.atlas.v5`
- **Version:** 1.0-v5 (versionCode 1)
- **Android:** 8.0+ (minSdk 26), targetSdk 34
- **Built APK:** [`apk/IndiaBuildsAtlas-v5-debug-1.0.apk`](apk/IndiaBuildsAtlas-v5-debug-1.0.apk) — 8,320,419 bytes

---

## 1. Repository layout

```
india-builds-claude-android/
├── README.md                      ← this file
├── .gitignore                     Gradle/IDE/build/keystore rules (also ignores *.apk)
├── push_to_github.sh              helper: init + commit + push this folder to a repo URL
├── settings.gradle.kts            root project "IndiaBuildsAtlas", includes :app
├── build.gradle.kts               plugin versions (AGP 8.5.2, Kotlin 1.9.24)
├── gradle.properties              org.gradle.jvmargs=-Xmx2g, android.useAndroidX=true
├── gradle/wrapper/
│   └── gradle-wrapper.properties  pins Gradle 8.7 (wrapper JAR/scripts not committed)
├── apk/                           built debug APKs, one per build (see §9)
│   ├── IndiaBuildsAtlas-v5-debug-1.0.apk
│   ├── IndiaBuildsAtlas-debug-1.0-v2pkg.apk
│   └── IndiaBuilds-debug-2.0.0.apk
└── app/
    ├── build.gradle.kts           module config: SDK levels, Compose, dependencies
    ├── proguard-rules.pro         keeps com.indiabuilds.atlas.** in release builds
    └── src/main/
        ├── AndroidManifest.xml    single launcher activity, no permissions declared
        ├── assets/                all app data (see §5)
        ├── res/                   theme, strings, adaptive launcher icon
        └── java/com/indiabuilds/atlas/
            ├── MainActivity.kt
            ├── data/
            │   ├── Models.kt
            │   ├── AtlasViewModel.kt
            │   ├── Collections.kt
            │   └── Geo.kt
            └── ui/
                ├── AtlasApp.kt
                ├── Theme.kt
                ├── Common.kt
                ├── HomeScreen.kt
                ├── ExploreScreen.kt
                ├── ProjectsScreen.kt
                ├── MapScreen.kt
                ├── Sheets.kt
                └── MoreScreen.kt
```

---

## 2. Installing the APK

The APK in `apk/` is a **debug build**, signed with the standard Android debug key.

1. Copy `IndiaBuildsAtlas-v5-debug-1.0.apk` to the phone.
2. Open it and allow "install from unknown sources" for your file manager or browser if asked.
3. Requires Android 8.0 (API 26) or newer.

Or over USB:

```bash
adb install IndiaBuildsAtlas-v5-debug-1.0.apk
```

**If the phone offers "Update" instead of "Install":** it already has an app with this package ID
(`com.indiabuilds.atlas.v5`). A debug key is unique per machine, so an APK built elsewhere can never
update it. Uninstall that copy first (`adb uninstall com.indiabuilds.atlas.v5`), or rebuild with a
different `applicationId`.

---

## 3. The app

Five tabs, animated pill navigation: **Home · Explore · Projects · Map · More**.

| Screen | What it does |
|---|---|
| **Home** | Totals and sector breakdown — count-up numbers, animated donut and bars, drifting hero gradient, highlight stats |
| **Explore** | Six curated collections with slide transitions, each with its own sub-tabs: **Defence & deals** (Army / Navy / Air Force / Industry / Deals), **Startups**, **Government labs**, **Deep-tech radar**, **Electric vehicles**, **Infrastructure pipeline** (Present / Being built / Planned) |
| **Projects** | Sticky search over project names, states and sectors; sector, status and kind filter pills; a Filters sheet with status/type/place search and a live result count; "Nearby projects" on each project sheet; active-filter count on the nav tab |
| **Map** | Vector map of India drawn on a Compose Canvas — pinch and pan, double-tap and button zoom, camera fly-to, state density heat layer, clusters, state and city labels, route lines (solid / dashed / dotted by status), pulsing selection, scrollable project cards |
| **More** | Dark/light theme toggle, "What is inside", a "Reading the map" legend (marker fill = sector, outer ring = status), and About with the data date and a source caveat |

**Design and motion:** dark-first premium theme with an aurora background and glass cards,
per-sector colours, spring press feedback and light haptics. The app opens in dark mode; **More →
Dark theme** switches to the light scheme. Both colour schemes are defined in `Theme.kt`.

**Everything is offline.** The manifest declares no permissions — not even `INTERNET` — so the app
cannot fetch anything at runtime; the map geometry and all records ship inside the APK.

---

## 4. Data model

`app/src/main/java/com/indiabuilds/atlas/data/Models.kt`

| Type | Fields |
|---|---|
| `Project` | id, name, sector, family, status, state, lat/lon, description, facts, tags, collections, route path, search haystack |
| `Sector` | key, label, group, colour |
| `Programme` | name, category, description, facts |
| `Partner` | country, organisation, area, status, sector, description, facts |
| `Place` | name, state, lat/lon, kind (city / district / state), priority |
| `Atlas` | name, as-of date, sectors, items, programmes, partners + derived sector map, state list, families |
| `Status` | enum — Operational, Partly operational, Under construction, Proposed / approved (each with a label and colour) |

`Collections.kt` defines the Explore tabs as label + predicate pairs over `Project`.
`Geo.kt` holds the projection (a simple linear transform of lon/lat into map units) and builds the
`Path` objects for the land outline and route lines.

---

## 5. Bundled data (`app/src/main/assets/`)

| File | Size | Contents |
|---|---|---|
| `atlas_all.json` | 440 KB | `name` ("Combined atlas"), `asOf` ("15 December 2026"), `sectors` (48), `items` (1,313), `programmes` (34), `partners` (33) |
| `india_geo.json` | 72 KB | `states` (36) — name, code and polygon rings for the map outline |
| `places.json` | 17 KB | 225 places (city / district / state) — drive the place filter and the map's place labels |

Figures verified against the shipped files:

- **1,313 projects** — 621 Operational, 412 Under construction, 206 Proposed / approved, 74 Partly operational
- **48 sectors**, **48 state/region labels**, **48 families**
- **62 projects carry route geometry** (corridors drawn as lines on the map)
- **34 national programmes**, **33 global partnerships**, **225 places**, **36 state polygons**

The data is a snapshot dated **15 December 2026**. It is static — the app makes no network calls and
nothing in it changes at runtime.

---

## 6. Technology

| Component | Version |
|---|---|
| Android Gradle Plugin | 8.5.2 |
| Gradle | 8.7 (pinned in `gradle/wrapper/gradle-wrapper.properties`) |
| Kotlin | 1.9.24 |
| Compose compiler extension | 1.5.14 |
| Compose BOM | 2024.06.00 |
| compileSdk / targetSdk | 34 |
| minSdk | 26 |
| Java / JVM target | 17 |

Dependencies (`app/build.gradle.kts`):

- `androidx.compose.ui:ui`, `ui-graphics`, `androidx.compose.material3:material3` (via BOM)
- `androidx.activity:activity-compose:1.9.0`
- `androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2`, `lifecycle-runtime-ktx:2.8.2`
- `androidx.core:core-ktx:1.13.1`

There is no third-party map SDK: the map is Compose `Canvas` drawing on the bundled geometry.

---

## 7. Building from source

**Requirements:** JDK 17, Android SDK Platform 34, build-tools 34.0.0.

### Android Studio

1. Open this folder (the repository root — it is the Gradle project root).
2. Let Gradle sync; install SDK Platform 34 if prompted.
3. **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Output: `app/build/outputs/apk/debug/app-debug.apk`.

### Command line

The wrapper JAR and `gradlew` scripts are **not** committed — only the wrapper properties. Either
use Android Studio, add the wrapper (`gradle wrapper --gradle-version 8.7`), or use a local Gradle 8.7:

```bash
echo "sdk.dir=$ANDROID_HOME" > local.properties
gradle assembleDebug          # or: ./gradlew assembleDebug once the wrapper exists
```

Release build (minified, **unsigned** — supply your own keystore):

```bash
gradle assembleRelease
```

---

## 8. Changes made to this project

Two commits made this repository build and match the APK in `apk/`:

| Commit | Change | Why |
|---|---|---|
| `424b10a` | `MapScreen.kt`: added `import androidx.compose.ui.graphics.nativeCanvas` | Used at lines 284, 307 and 339; without it the project fails with `Unresolved reference: nativeCanvas` |
| `424b10a` | `app/build.gradle.kts`: `applicationId` → `com.indiabuilds.atlas.v5`, `versionName` → `1.0-v5` | `com.indiabuilds.atlas` is already installed on the target phone under a different signing key, so an APK with that ID could not be installed |

The APK in `apk/` was rebuilt from this exact source: `gradle assembleDebug` with JDK 17, AGP 8.5.2,
Kotlin 1.9.24 and Gradle 8.7 reproduces it byte-for-byte (MD5 `f214a1f3613b10901afb31f2f8e19d1c`).

---

## 9. APKs in `apk/` and their package IDs

| File | Package ID | Version | Size |
|---|---|---|---|
| `IndiaBuildsAtlas-v5-debug-1.0.apk` | `com.indiabuilds.atlas.v5` | 1.0-v5 | 8.3 MB |
| `IndiaBuildsAtlas-debug-1.0-v2pkg.apk` | `com.indiabuilds.atlas.v2` | 1.0-v2 | 8.4 MB |
| `IndiaBuilds-debug-2.0.0.apk` | `com.indiabuilds.atlas.debug` | 2.0.0-debug | 17.5 MB |

All three are debug-signed with the same key. Each distinct ID installs as a separate app with its
own data, so they can sit side by side on one phone.

- **`…v5`** — the build that matches the source in this repository (see §8). Use this one.
- **`…v2`** — an earlier build of the same app, packaged under `com.indiabuilds.atlas.v2` to install
alongside a copy that could not be updated.
- **`…atlas.debug`** — a **different app**: the earlier India Builds Atlas version that used the
osmdroid map library instead of the native Canvas map (minSdk 24, targetSdk 35, 17.5 MB). Its source
is not in this repository.

MD5 checksums, if you want to verify a download:

| File | MD5 |
|---|---|
| `IndiaBuildsAtlas-v5-debug-1.0.apk` | `f214a1f3613b10901afb31f2f8e19d1c` |
| `IndiaBuildsAtlas-debug-1.0-v2pkg.apk` | `7e772a5df3e53912e7129e74b5fa4da4` |
| `IndiaBuilds-debug-2.0.0.apk` | `1f206ceee9c46f45b71d11ccb4844db4` |

---

## 10. Known limitations

- **Debug-signed.** Fine for sideloading; not suitable for Play Store distribution. Create your own
  keystore before publishing, and keep it out of git (`.gitignore` already excludes `*.jks`/`*.keystore`).
- **Static data.** The catalogue is a snapshot dated 15 December 2026 and is not updated by the app.
- **Offline by design.** No network permission, so no live data, tiles or news.
- **`.gitignore` excludes `*.apk`.** The APK in `apk/` was force-added (`git add -f`); new APKs need
  the same, or add a `!apk/*.apk` exception.
- **Not run on a device from this repository's build environment.** The source compiles and packages
  cleanly; UI behaviour has not been exercised on hardware or an emulator here.

---

## 11. Helper script

`push_to_github.sh` initialises a repository in the current folder and pushes it:

```bash
./push_to_github.sh https://github.com/<user>/<repo>.git
```

It contains no credentials — the URL is passed as an argument, so authentication comes from your own
git setup.

---

## 12. Data notes

The catalogue merges the project's two source datasets into one list with duplicates removed
(per the project's own notes), and adds route corridors, national programmes, global deals and the
place gazetteer. Figures in this README were counted from the JSON files in `app/src/main/assets/`,
not copied from earlier documentation. Verify project details against official sources before
relying on them — the app presents a curated snapshot, not a live feed.
