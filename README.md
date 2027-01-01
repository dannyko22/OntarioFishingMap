# Ontario Fishing Map

A modernized Android app for exploring **2,826+ Ontario lakes and rivers** with offline **2026 Ontario Sport Fish Consumption Advisories**.

## Highlights
- **Kotlin + Jetpack Compose + Material 3**: Edge-to-edge UI with light/dark theme support and AndroidX SplashScreen.
- **Google Maps Compose + Marker Clustering**: Smoothly clusters all 2,826 waterbodies with Normal, Terrain, and Hybrid map layers.
- **Search & Species Filtering**: Search by lake, river, location, or fish species, or filter across all 51 Ontario sport fish species.
- **Offline 2026 Consumption Advisories (Room)**: Pre-populated from the official 2026 *Guide to Eating Ontario Fish* Open Data database (110,502 advisory rows) with General & Sensitive population meal limits per fish length, plus HTTPS link to the official Ontario Guide.
- **Offline Favorites**: Save your favorite fishing spots locally in Room for instant access on the water.
- **Modern Google AdMob**: Uses Google Play Services Ads SDK (with safe Google test IDs in `debug` builds); legacy Millennial Media SDK removed.

## Setup
1. Copy `local.properties.example` to `local.properties`.
2. Set your Android SDK path and Google Maps Android SDK API key:
   ```properties
   sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
   MAPS_API_KEY=your_google_maps_api_key
   ```
3. Build and run:
   ```powershell
   .\gradlew.bat assembleDebug testDebugUnitTest
   ```

## Data Attribution
Fish consumption advisory data is sourced from the Ontario Ministry of the Environment, Conservation and Parks — *Guide to Eating Ontario Fish: Advisory Database (2026)* (`https://www.ontario.ca/page/guide-eating-ontario-fish`).
