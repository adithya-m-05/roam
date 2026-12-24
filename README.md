# Roam

**A local-first Android exploration & trip journal** where every drive, cafe stop, viewpoint, and trip lives as its own isolated offline folder — linked to an interactive dark-themed map and wrapped in a restrained darkroom/glass UI with fluid 120Hz spring motion.

---

## Highlights

- **Local-First & Private:** Zero accounts, zero cloud sync, zero ads. Every journey's media is stored strictly inside app-specific scoped storage (`getExternalFilesDir(null)/journeys/{journeyId}/`).
- **Editorial Darkroom UI:** Warm-neutral obsidian canvas (`#0A0B0D`), warm bone-white typography (`#F3EFE8`), serif display headlines paired with crisp sans-serif tabular metadata, hairline smoked-glass surfaces, and muted sage/champagne accents so *your photos* stay the focus.
- **Fluid 120Hz Motion:** Requests the display's highest native-resolution refresh rate (120Hz/144Hz) in `MainActivity`, powered by a unified iOS-inspired spring physics system (`RoamMotion`) — right-edge push/pop parallax navigation, expanding dock pill labels, animated filter underlines, and Photos-style spring swipe-to-dismiss in the Lightbox.
- **Custom Adaptive & Monochrome Icon:** Minimalist matte charcoal & warm bone-ivory precision compass icon with full Android 14 themed-icon (`<monochrome>`) support and multi-density fallbacks (`mdpi`–`xxxhdpi`).

---

## Screenshots

| Journeys Hub | Journey Folder | Dark Map | Satellite View | Collections |
|:---:|:---:|:---:|:---:|:---:|
| ![Journeys Hub](docs/screenshots/home.jpg) | ![Journey Folder](docs/screenshots/journey-detail.jpg) | ![Dark Map](docs/screenshots/map-dark.jpg) | ![Satellite View](docs/screenshots/map-satellite.jpg) | ![Collections](docs/screenshots/collections.jpg) |

> *Screenshots captured on Pixel 9 emulator (Android 14+ aesthetic) using demo travel entries.*

---

## Features

### 1. Journeys Hub (Home)
- Editorial masthead with live entry/media counts and a clean date header.
- **Swipeable category filters** (`HorizontalPager`) synced two-way with animated underline tabs: **All · Drives · Cafes · Viewpoints · Photo Spots · Trips · Wishlist · Other**.
- Full-bleed photographic cards with silky feathered scrims and automatic full-width hero framing.
- Floating **`+ New`** action button opening the frosted **Create / Edit Journey** bottom sheet (title, story, category, Wishlist toggle, one-tap GPS auto-tag).

### 2. Organized Journey Folder (Detail)
- Collapsing parallax cover header with frosted back button and options menu (Edit, Move to Wishlist / Mark as Visited, Delete Journey + folder cleanup).
- Segmented glass tab switch: **Photos · Notes · Details**.
- **Photos Tab:**
  - Responsive staggered grid of photos and video thumbnails.
  - **Long-press multi-select** with haptics, check badges, `Select All` / `Clear`, and Back-key exit.
  - **Save to Gallery:** Exports selected photos/videos into a visible **`DCIM/Roam`** album via `MediaStore` (zero storage permissions needed on Android 10–14+).
  - **Safe Deletion:** Explicit **Yes / No** confirmation dialogs for multi-select, single Lightbox, and Journey deletes.
- **Notes Tab:** Glass timeline cards with an inline expandable **`+ Add Note`** composer.
- **Details Tab:** Story overview, coordinates & one-tap GPS pinning, disk usage readout, scoped folder ID, and Wishlist ↔ Visited conversion.
- **Embedded CameraX Capture:** Full-screen viewfinder with flash cycle, front/back switch, pinch-to-zoom, optional geotagging, and instant save into `/journeys/{id}/`.
- **System Photo Picker Import:** Multi-select gallery import copying originals into `/journeys/{id}/` while reading EXIF / video timestamps & GPS — no broad media permissions required.
- **Immersive Lightbox Viewer:** Swipeable `HorizontalPager` with animated pinch/double-tap zoom, Media3 ExoPlayer video playback, spring swipe-to-dismiss with corner rounding, inline caption editing, Set Cover, and Delete (with Yes/No confirmation).

### 3. Roam Map (`osmdroid`)
- Full-screen OpenStreetMap (`MAPNIK`) styled with a custom **obsidian dark `ColorMatrixColorFilter`** — no Google Maps API key required.
- One-tap **Dark Map / Satellite** toggle using **Esri World Imagery** tiles (`tile/{z}/{y}/{x}`).
- Glowing custom pins distinct for **Visited** vs. **Wishlist** spots.
- Top floating search bar + filter chips (**All · Visited · Wishlist**), GPS recenter button, and a spring-animated frosted **Journey Preview Card** linking straight into the journey folder.

### 4. Collections / Saved
- Category groups with rotated photo-stack previews and trip/media counts.
- **Want to Visit** wishlist cards with one-tap **Start Journey (Mark Visited)** conversion.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language & UI | Kotlin `2.2.10` · Jetpack Compose (BOM `2026.02.01`) · Material 3 |
| SDK Targets | `minSdk = 26` · `targetSdk = 34` (Android 14) · `compileSdk = 37` |
| Build Toolchain | AGP `9.5.3` (built-in Kotlin) · KSP `2.3.16` · R8 release optimization |
| Architecture | MVVM + unidirectional `StateFlow` (`data/`, `media/`, `navigation/`, `ui/`) |
| Database | Room `2.8.5` (SQLite + Coroutines/Flow + `CASCADE` foreign keys) |
| Media & Camera | CameraX `1.7.0` · Coil `2.7.0` (+ `coil-video`) · Media3 ExoPlayer `1.11.2` · ExifInterface `1.4.2` |
| Maps & Location | `osmdroid` `6.1.20` (OSM + Esri Imagery) · Play Services Location `21.4.0` |
| Navigation | Navigation Compose `2.10.2` with iOS-style parallax push/pop transitions |

---

## Project Structure

```text
app/src/main/java/com/app/roam/
├── RoamApplication.kt              # AppContainer DI & osmdroid configuration
├── MainActivity.kt                 # Edge-to-edge setup & 120Hz display mode selection
├── data/
│   ├── db/                         # RoomDatabase, DAO, TypeConverters
│   ├── model/                      # Journey, MediaItem, JournalNote, JourneySummary
│   └── repository/                 # RoamRepository (DB + scoped storage coordination)
├── media/
│   ├── JourneyMediaStorage.kt      # Isolated /journeys/{id}/ I/O, EXIF, DCIM/Roam export
│   ├── LocationHelper.kt           # FusedLocation + LocationManager + Geocoder
│   ├── CameraXCaptureScreen.kt     # Embedded CameraX viewfinder
│   └── LightboxViewer.kt           # Swipeable photo/video viewer with spring dismiss
├── navigation/
│   ├── RoamDestination.kt          # Type-safe route definitions
│   └── RoamNavHost.kt              # Parallax push/pop transitions & floating dock host
└── ui/
    ├── theme/                      # Color, Type (Serif + Sans), Theme, RoamMotion
    ├── components/                 # AmbientCanvas, GlassComponents, Sheets, Dialogs
    ├── home/                       # Journeys Hub, swipeable filter pager & ViewModel
    ├── detail/                     # Journey Folder, multi-select, Notes, Details & ViewModel
    ├── map/                        # Dark OSM + Esri Satellite map & ViewModel
    ├── collections/                # Category photo stacks & Wishlist screen & ViewModel
    └── util/                       # Date, coordinate, storage size & category helpers
```

---

## Permissions

Roam requests permissions **strictly on demand** and never blocks launch:

| Permission | When Used |
|---|---|
| `CAMERA` | Only when tapping **Camera** inside a journey (with in-app rationale). |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Only when tapping **Auto-tag GPS**, **Pin Current GPS Location**, or map recenter. |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Downloading OpenStreetMap and Esri Satellite tiles via `osmdroid`. |
| `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`) | Legacy Android 8–9 fallback when exporting to `DCIM/Roam`. |

No `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, or `READ_EXTERNAL_STORAGE` permissions are requested — gallery imports use the Android System Photo Picker (`PickMultipleVisualMedia`).

---

## Getting Started

### Prerequisites
- Android Studio (supporting AGP `9.5.x`)
- JDK 11+ (managed via Gradle toolchain)
- Android device or emulator running Android 8.0+ (API 26+); Android 12–14+ recommended for full 120Hz and adaptive themed icons.

### Build & Run (Debug)
```powershell
.\gradlew.bat :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Or open the folder in Android Studio, select your device, and click **Run ▶**.

### Build Signed Release APK
1. In Android Studio: **Build → Generate Signed Bundle / APK… → APK → Next**.
2. Select or create your `.jks` keystore *(keep it private — keystores and `app/release/` are gitignored)*.
3. Choose **release** (R8 optimization enabled with keep rules in `app/src/main/keepRules/rules.keep`) and click **Create**.
4. When updating an existing phone installation, always sign with the **same keystore** so Android updates in-place and preserves all local journeys and media.

---

## Pushing to GitHub

This repository is initialized locally with Git. To publish it to a new GitHub repo:

```powershell
git remote add origin https://github.com/<your-username>/<repo-name>.git
git branch -M main
git push -u origin main
```

---

## License

This project is licensed under the [MIT License](LICENSE).
