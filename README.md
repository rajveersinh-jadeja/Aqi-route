# AirPulse

**AirPulse** is an Android app that provides an interactive real-time Air Quality Index (AQI) map, clean-air route planning, personalized outdoor activity recommendations, health precautions, and high-pollution alerts — wrapped in a translucent **Liquid Glass** UI.

---

## Features

- **Interactive AQI Map**: Live air quality updates, station pins, and tap-to-inspect locations.
- **Clean-Air Route Planner**: Compare walking/commuting routes by air quality exposure.
- **Personalized Health Guidance**: Outdoor activity advice and health precautions tailored to your sensitivity profile.
- **High-Pollution Alerts**: Background monitoring with configurable AQI thresholds and push notifications.
- **Startup API Key Setup**: Prompts for your Gemini API key on first launch and stores it securely on-device.
- **Liquid Glass UI**: Translucent frosted surfaces, subtle specular borders, and clean typography.

---

## Download & Install (Android)

You can download the latest pre-built `app-debug.apk` directly from **GitHub Releases**:

👉 **[Download AirPulse APK (latest-debug)](https://github.com/rajveersinh-jadeja/Aqi-route/releases/tag/latest-debug)**

1. Download `app-debug.apk` on your Android phone.
2. Tap the file to install (enable **Install from unknown sources** if prompted).
3. Open **AirPulse** and enter your Gemini API key when prompted (or tap **Skip for now**).

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 + custom Liquid Glass components
- **Maps**: MapLibre
- **Persistence**: Jetpack DataStore Preferences
- **Background Work**: WorkManager
- **CI/CD**: GitHub Actions (`.github/workflows/build.yml`)

---

## Build Locally

1. Clone the repository:
   ```bash
   git clone https://github.com/rajveersinh-jadeja/Aqi-route.git
   ```
2. Open the project in **Android Studio**.
3. *(Optional)* Copy `.env.example` to `.env` if you want to bundle a key at build time, or simply enter your API key in the app on first launch.
4. Click **Run** (▶) to install on a connected device, or **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
