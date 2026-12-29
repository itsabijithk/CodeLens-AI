# CodeLens AI v1.0.0

> **See Code. Understand Code. Master Coding.**

First demonstration release of the **CodeLens AI** Android application (`com.aistudio.codelens.xkqmpr`), built with Kotlin, Jetpack Compose, Material 3, Firebase, and Google Gemini via Firebase AI Logic.

## Download
- **Asset:** `CodeLens-AI-v1.0.0.apk`
- **Build Type:** Debug APK (for college demonstration; no production signing keystore configured)
- **Version:** `1.0` (`versionCode 1`)
- **Size:** `31,453,414` bytes (~30 MB)
- **Minimum Android:** Android 7.0 Nougat (API 24)+
- **Target SDK:** API 37
- **SHA-256:** `0d42ce2e69ed734edcc9d726ff55f2386e19244259bafd919c7657ed9ecff7d1`

## What's Included
- **Google Sign-In Authentication** via Android Credential Manager backed by Firebase Auth.
- **Home Dashboard** with live synced KPIs, daily AI quota tracker, deep-link AI Toolkit tiles for every mode, and clickable Recent Analyses.
- **Lens Studio** with 4 modes: **Analyze**, **Explain**, **Convert**, and **Screenshot Lens** (zero-permission Android Photo Picker + Gemini multimodal vision).
- **Debug Lab & Flowchart Studio** with root-cause diagnostics, fix steps, corrected code, native Compose Canvas control-flow diagrams, and session resolution locking.
- **AI Tutor & Practice Arena** with multi-turn streaming tutoring chat, synced conversation threads, difficulty-graded coding challenges, and 0–100 AI evaluation.
- **Project Management & Real-Time Sync** across Android and Web using Cloud Firestore with offline persistence.
- **Clickable History Detail Sheets** for analyses, debug sessions, flowcharts, and practice sessions with delete confirmation and one-tap cross-tool handoffs (**Save Project**, **Studio**, **Debug**, **Flowchart**, **Ask Tutor**).
- **In-App Account Deletion** in **Profile & Settings** with acknowledgment checkbox, Google re-authentication, and owner-scoped Firestore cleanup.
- **Dark & Light Material 3 Themes** with bundled `Space Grotesk`, `Inter`, and `JetBrains Mono` typography.
- **Zero-Trust Security Rules** deployed for Cloud Firestore (including fix for reading non-existent owner `usage/{uid}_{YYYY-MM-DD}` docs before first daily use).

## Installation Instructions
1. Download `CodeLens-AI-v1.0.0.apk` on your Android device (Android 7.0 / API 24 or newer).
2. Enable **Install unknown apps** for your browser or file manager if prompted.
3. Open the APK file and tap **Install**.
4. Launch **CodeLens AI** and sign in with your Google account.

## Notes
- This is a **debug-signed build** prepared for demonstration. Android may display a Play Protect notice because it is sideloaded outside Google Play.
- No private keys, upload keystores, or Gemini API keys are included in this APK; AI requests run through Firebase AI Logic.
- Ensure **App Check enforcement** remains **Unenforced** in Firebase Console until production attestation providers are configured.
