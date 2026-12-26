# Roam

**A local-first Android exploration & trip journal** where every drive, cafe stop, viewpoint, and trip lives as its own isolated offline folder — linked to an interactive map and wrapped in a restrained editorial dark/light glass UI with fluid 120Hz spring motion.

---

## Highlights

- **Local-First & Private:** Zero accounts, zero cloud sync, zero ads. Choose between copying media into isolated per-journey folders (`getExternalFilesDir(null)/journeys/{journeyId}/`) or linking original Gallery URIs to save storage.
- **Darkroom & Archival Light Themes:** Switch between **Dark** (warm-neutral obsidian `#0A0B0D`), **Light** (warm archival paper `#F3EFE7`), and **System** — pairing serif display headlines with crisp sans-serif tabular metadata.
- **Fluid 120Hz Motion:** Always targets the display's highest native-resolution refresh rate (120Hz/144Hz) in `MainActivity`, powered by a unified iOS-inspired spring physics system (`RoamMotion`) — right-edge push/pop parallax navigation, expanding dock pill labels, animated filter underlines, and Photos-style spring swipe-to-dismiss in the Lightbox.
- **Custom Adaptive & Monochrome Icon:** Minimalist matte charcoal & warm bone-ivory precision compass icon with full Android 14 themed-icon (`<monochrome>`) support and multi-density fallbacks (`mdpi`–`xxxhdpi`).

---

## Screenshots

| Journeys Hub | Journey Folder | Dark Map | Satellite View | Collections |
|:---:|:---:|:---:|:---:|:---:|
| ![Journeys Hub](docs/screenshots/home.jpg) | ![Journey Folder](docs/screenshots/journey-detail.jpg) | ![Dark Map](docs/screenshots/map-dark.jpg) | ![Satellite View](docs/screenshots/map-satellite.jpg) | ![Collections](docs/screenshots/collections.jpg) |

> *Screenshots captured on Pixel 9 emulator using demo travel entries.*

---

## Features

### 1. Journeys Hub (Home)
- Editorial masthead with live entry/media counts, **Sort** dropdown (**Newest first · Oldest first · Trip date · Title A–Z**), and **Settings** gear button.
- **Swipeable category filters** (`HorizontalPager`) synced two-way with animated underline tabs: **All · Drives · Cafes · Viewpoints · Photo Spots · Trips · Wishlist · Other**.
- Full-bleed photographic cards with silky feathered scrims and automatic full-width hero framing.
- Supports **Cozy (2-column)** and **Compact (3-column)** grid density.
- Floating **`+ New`** action button opening the frosted **Create / Edit Journey** bottom sheet (title, story, category, Wishlist toggle, one-tap GPS auto-tag).

### 2. Organized Journey Folder (Detail)
- Collapsing parallax cover header with frosted back button and options menu (Edit, Move to Wishlist / Mark as Visited, Delete Journey + folder cleanup).
- Segmented glass tab switch: **Photos · Notes · Details**.
- **Photos Tab:**
  - Responsive 2- or 3-column staggered grid of photos and video thumbnails with optional **Linked** badges on referenced Gallery items.
  - **Long-press multi-select** with haptics, check badges, `Select All` / `Clear`, and Back-key exit.
  - **Copy Here (Promote to Local):** Convert referenced Gallery items into isolated offline copies directly from multi-select or inside the Lightbox.
  - **Save to Gallery:** Exports selected photos/videos into a visible **`DCIM/Roam`** album via `MediaStore` (zero storage permissions needed on Android 10–14+).
  - **Safe Deletion:** Explicit **Yes / No** confirmation dialogs for multi-select, single Lightbox, and Journey deletes (removing a referenced item never deletes your original Gallery file).
- **Notes Tab:** Glass timeline cards with an inline expandable **`+ Add Note`** composer.
- **Details Tab:** Story overview, Decimal or DMS coordinates & one-tap GPS pinning, disk usage readout, scoped folder ID, and Wishlist ↔ Visited conversion.
- **Embedded CameraX Capture:** Full-screen viewfinder with flash cycle, front/back switch, pinch-to-zoom, optional auto-geotagging, Back-button close, and instant save into `/journeys/{id}/`.
- **System Photo Picker Import:** Multi-select gallery import respecting your **Copy** or **Reference original** setting and optional JPEG compression while reading EXIF / video timestamps & GPS.
- **Immersive Lightbox Viewer:** Swipeable `HorizontalPager` with smart gesture arbitration (single-finger swipe pages between photos, 2-finger pinch zooms), animated double-tap zoom, Media3 ExoPlayer video playback, spring swipe-to-dismiss, one-tap **Save copy in app** for referenced media, inline caption editing, Set Cover, Back-key return to the journey folder, and Delete (with Yes/No confirmation).

### 3. Roam Map (`osmdroid`)
- Full-screen OpenStreetMap (`MAPNIK`) with a 3-layer cycle button: **Dark Street** (custom obsidian `ColorMatrixColorFilter`), **Light Street**, and **Satellite** (**Esri World Imagery**, `tile/{z}/{y}/{x}`). No Google Maps API key required.
- Glowing custom pins distinct for **Visited** vs. **Wishlist** spots.
- Top floating search bar + filter chips (**All · Visited · Wishlist**), GPS recenter button, and a spring-animated frosted **Journey Preview Card** linking straight into the journey folder.

### 4. Collections / Saved
- Category groups with rotated photo-stack previews and trip/media counts.
- **Want to Visit** wishlist cards with one-tap **Start Journey (Mark Visited)** conversion.

### 5. Settings
- **Appearance:** **Dark / Light / System** theme switch, **Haptic Feedback** toggle, and **Grid Density** (`Cozy 2 cols` / `Compact 3 cols`).
- **Storage & Media:** **Gallery Import Mode** (`Copy to Roam` / `Reference original`), **Copy Compression** (`Original` / `High 2560px` / `Compact 1920px`), **Show Linked Badge**, **Save All Linked Media in App**, storage usage breakdown (journeys, map cache, image cache), cache cleanup, and full **Export Backup (`.zip`)** containing `roam_backup.json` + all local media.
- **Map & Location:** **Default Map Layer** (`Dark` / `Light` / `Satellite`), **Auto-Tag GPS**, and **Coordinate Format** (`Decimal` / `DMS`).
- **Privacy & About:** **App Lock (Biometric / PIN)** via `BiometricPrompt`, shortcut to Android App Permissions, version & total stats, and GitHub link.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language & UI | Kotlin `2.2.10` · Jetpack Compose (BOM `2026.02.01`) · Material 3 |
| SDK Targets | `minSdk = 26` · `targetSdk = 34` (Android 14) · `compileSdk = 37` |
| Build Toolchain | AGP `9.5.3` (built-in Kotlin) · KSP `2.3.16` · R8 release optimization |
| Architecture | MVVM + unidirectional `StateFlow` (`data/`, `media/`, `navigation/`, `ui/`) |
| Database | Room `2.8.5` (SQLite v2 with `MIGRATION_1_2` + Coroutines/Flow + `CASCADE` FKs) |
| Media & Camera | CameraX `1.7.0` · Coil `2.7.0` (+ `coil-video`) · Media3 ExoPlayer `1.11.2` · ExifInterface `1.4.2` |
| Maps & Location | `osmdroid` `6.1.20` (OSM + Esri Imagery) · Play Services Location `21.4.0` |
| Security & Nav | AndroidX Biometric `1.4.0` · Fragment KTX `1.9.2` · Navigation Compose `2.10.2` |

---

## Project Structure

```text
app/src/main/java/com/app/roam/
├── RoamApplication.kt              # AppContainer DI, SettingsRepository & osmdroid setup
├── MainActivity.kt                 # Edge-to-edge, 120Hz lock & Biometric App Lock gate
├── data/
│   ├── db/                         # RoomDatabase (v2 + MIGRATION_1_2), DAO, Converters
│   ├── model/                      # Journey, MediaItem (URI/file helpers), JournalNote
│   ├── repository/                 # RoamRepository (DB, reference promotion, ZIP export)
│   └── settings/                   # RoamSettings model & SharedPreferences StateFlow repo
├── media/
│   ├── JourneyMediaStorage.kt      # Isolated folders, compression, URIs, DCIM/Roam, ZIP
│   ├── LocationHelper.kt           # FusedLocation + LocationManager + Geocoder
│   ├── CameraXCaptureScreen.kt     # Embedded CameraX viewfinder
│   └── LightboxViewer.kt           # Swipeable photo/video viewer with smart gestures
├── navigation/
│   ├── RoamDestination.kt          # Route definitions (Home, Map, Collections, Detail, Settings)
│   └── RoamNavHost.kt              # Parallax push/pop transitions & floating dock host
└── ui/
    ├── theme/                      # Dark/Light RoamPalette, Type (Serif + Sans), RoamMotion
    ├── components/                 # AmbientCanvas, GlassComponents, Sheets, Dialogs, AppLock
    ├── home/                       # Journeys Hub, Sort menu, swipeable pager & ViewModel
    ├── detail/                     # Journey Folder, multi-select, Copy Here, Notes & ViewModel
    ├── map/                        # Dark / Light OSM + Esri Satellite map & ViewModel
    ├── collections/                # Category photo stacks & Wishlist screen & ViewModel
    ├── settings/                   # Settings menu, storage breakdown, ZIP backup & ViewModel
    └── util/                       # Dates, Decimal/DMS coordinates, storage & categories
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
- Android device or emulator running Android 8.0+ (API 26+); Android 12–14+ recommended for 120Hz and adaptive themed icons.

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

## License

This project is licensed under the [MIT License](LICENSE).
