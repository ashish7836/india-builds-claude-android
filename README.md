# India Builds Atlas v4 - native Android (Kotlin + Jetpack Compose)

One unified atlas: all data from both source files merged (1,313 entries, duplicates removed),
plus 21+ route corridors, 34 national programmes, 33 global deals and a 225-place gazetteer. Fully offline.

## Design and motion
- Dark premium theme with aurora background, glass cards, per-sector colours
- Floating pill navigation with animated selection, animated tab transitions, slide transitions in Explore
- Count-up numbers, drifting hero gradient, animated donut and bars, staggered list entrances
- Springy press feedback and light haptics on cards, pills and buttons

## Screens
Home / Explore (Defence, Startups, Labs, Deep-tech, EV, Pipeline, Global deals, Programmes) /
Projects (sticky search, filters, near-a-place) / Map / More

## Map
Native Canvas map, smooth camera fly-to (zoom buttons, double-tap, cluster tap, Fit), pinch + pan,
state density heat layer, clusters, state + city labels, route lines (solid / dashed / dotted by status),
pulsing selection, scrollable picked-project cards.

## Build
Android Studio Koala+ (JDK 17): open this folder, let Gradle sync, Build > Build APK(s)
-> app/build/outputs/apk/debug/app-debug.apk

## v4 fixes
- Default text colour is now set at the theme root, so no text falls back to black in dark mode
- Light mode: soft rounded cards with gentle shadow and faint border instead of hard boxes
- Project cards redesigned with a tinted sector badge and status dot; status bar icons follow the theme

## Upload to GitHub
1. Create an empty repository on github.com.
2. In this folder run: `./push_to_github.sh https://github.com/<you>/<repo>.git`
   (or: git init, git add ., git commit -m "Initial commit", git branch -M main, git remote add origin <url>, git push -u origin main)
