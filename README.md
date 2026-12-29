# CodeLens AI

> **See Code. Understand Code. Master Coding.**

An AI-powered cross-platform Visual Coding Assistant built with **Google Gemini** (via Firebase AI Logic), **Kotlin**, **Jetpack Compose**, **React**, **TypeScript**, and **Firebase**.

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=000000)
![TypeScript](https://img.shields.io/badge/TypeScript-5.8-3178C6?logo=typescript&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth_%7C_Firestore_%7C_AI_Logic-FFCA28?logo=firebase&logoColor=000000)
![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)

---

## Download Android APK

Download the installable Android demonstration build from **GitHub Releases**:

- **Release:** [CodeLens AI v1.0.0 (Releases)](https://github.com/itsabijithk/CodeLens-AI/releases/tag/v1.0.0)
- **Asset filename:** `CodeLens-AI-v1.0.0.apk` *(debug build for college demonstration)*
- **Version:** `1.0` (`versionCode 1`) • **Package ID:** `com.aistudio.codelens.xkqmpr`
- **File size:** ~30 MB (`31,453,414` bytes)
- **SHA-256:** `0d42ce2e69ed734edcc9d726ff55f2386e19244259bafd919c7657ed9ecff7d1`

### Minimum Requirements
- **Android 7.0 (Nougat, API 24)** or higher
- **Internet connection** (for Google Sign-In, Cloud Firestore sync, and Gemini AI Logic)
- **Google account** (for Firebase Authentication via Credential Manager)

### Installation Instructions
1. Open the [v1.0.0 Releases page](https://github.com/itsabijithk/CodeLens-AI/releases/tag/v1.0.0) on your Android device and download `CodeLens-AI-v1.0.0.apk`.
2. When prompted, allow **Install unknown apps** for your browser or file manager (**Settings → Apps → Special app access → Install unknown apps**).
3. Tap the downloaded APK and select **Install**, then launch **CodeLens AI** and sign in with Google.

> **Note:** Because this is a debug build intended for demonstration (no production Play Store upload keystore configured), Android may show a Play Protect warning during sideloading. See [`docs/RELEASE_NOTES_v1.0.0.md`](docs/RELEASE_NOTES_v1.0.0.md) for full release notes.

---

## Problem Statement

Learners and developers constantly juggle separate tools to inspect unfamiliar code, decode stack traces, transcribe screenshots, visualize control flow, translate snippets between languages, and practice interview problems. Most tools also keep history trapped on a single device.

**CodeLens AI** unifies all of those workflows into one native **Android** + **Web** ecosystem backed by a shared **Firebase** project—so projects, analyses, debug sessions, flowcharts, AI tutor threads, practice progress, and user preferences sync in real time across devices.

---

## Key Features

| Feature | Description |
| :--- | :--- |
| **AI Code Analyzer** | Reviews pasted code for risks, bugs, improvements, and time/space complexity with structured JSON output and streaming responses. |
| **Screenshot Code Analyzer** | Scans IDE or code screenshots using Gemini multimodal vision via the zero-permission Android Photo Picker or Web file upload. |
| **AI Debugger** | Diagnoses stack traces and error symptoms, explains the root cause, produces numbered fix steps, generates corrected code, and locks sessions once marked resolved. |
| **Code Explainer** | Breaks down unfamiliar code clearly in the user's preferred language and skill level. |
| **Visual Flowchart Generator** | Generates directed control-flow graphs (`start`, `process`, `decision`, `io`, `end`) rendered natively via Jetpack Compose `Canvas` on Android and SVG on Web. |
| **Multi-language Code Converter** | Translates code between supported programming languages (Kotlin, Python, TypeScript, JavaScript, Java, C++, Go, etc.). |
| **AI Programming Tutor** | Multi-turn streaming mentoring chat synced across devices via Firestore conversations and messages subcollections. |
| **Practice Arena** | Generates difficulty-graded coding challenges, evaluates user solutions from 0–100 with actionable feedback, and locks completed attempts. |
| **Project Management** | Create, edit, organize, delete, and open saved code snippets in Studio/Debug/Flowcharts from either client with real-time sync. |
| **Synced Analysis History** | Clickable history detail sheets for analyses, debug sessions, flowcharts, and practice sessions with delete confirmation and one-tap handoffs between AI tools. |

Additional highlights:
- **One-tap cross-tool handoffs** (Save as Project, Open in Studio, Debug, Flowchart, Ask Tutor) directly from results and history detail sheets.
- **In-app Account Deletion** on Android (**Profile & Settings**) with Google re-authentication and owner-scoped Firestore cleanup.
- **Daily AI quota tracking** (`usage/{uid}_{YYYY-MM-DD}`) enforced monotonically by Firestore security rules.
- **Dark & Light Material 3 themes** with bundled `Space Grotesk`, `Inter`, and `JetBrains Mono` typography.

---

## Screenshots

> Add real screenshots captured from your Android emulator/device and Web browser under `docs/screenshots/` and replace the placeholders below.

| Home Dashboard (Android) | Lens Studio & Analysis (Android) | Debug Lab & Flowcharts (Android) |
| :---: | :---: | :---: |
| _[Placeholder: `docs/screenshots/android-home.png`]_ | _[Placeholder: `docs/screenshots/android-lens.png`]_ | _[Placeholder: `docs/screenshots/android-flowchart.png`]_ |

| AI Tutor & Practice (Android) | Web Workspace (React + TypeScript) |
| :---: | :---: |
| _[Placeholder: `docs/screenshots/android-tutor.png`]_ | _[Placeholder: `docs/screenshots/web-workspace.png`]_ |

---

## Technology Stack

- **Android Client** (`/app`): Kotlin, Jetpack Compose, Material 3, Navigation/ViewModel + StateFlow, Coil, Credential Manager (Google Sign-In), Firebase BoM (`firebase-auth`, `firebase-firestore`, `firebase-ai`, `firebase-appcheck-debug`, `firebase-appcheck-recaptcha`).
- **Web Client** (`/web`): React 19, TypeScript 5.8, Vite 6, Firebase JS SDK 11 (`firebase/auth`, `firebase/firestore`, `firebase/ai`, optional `firebase/app-check`), Lucide icons, Nginx container.
- **Backend & Security**: Firebase Authentication (Google Sign-In + prepared Email/Password on Web), Cloud Firestore (named database with offline persistence), Firebase AI Logic, zero-trust `firestore.rules`, optional `storage.rules`.
- **AI Models**: `gemini-4-hydrogen` (primary, `ThinkingLevel.LOW`) with automatic split-timeout failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) on transient 429/503/504/timeout errors.
- **Testing & Deployment**: Node.js `@firebase/rules-unit-testing` (`firestore.test.js`), Google Cloud Run (`web/Dockerfile`, `web/cloudbuild.yaml`), signed Android App Bundle (`.aab`) for Google Play Internal Testing.

---

## Application Architecture

```mermaid
flowchart LR
    subgraph Clients["Cross-Platform Clients"]
        A["Android App\nKotlin + Jetpack Compose\n(Credential Manager)"]
        W["Web App\nReact + TypeScript + Vite\n(Google + Email/Password)"]
    end

    subgraph Firebase["Shared Firebase Project"]
        Auth["Firebase Authentication\n(Shared UIDs)"]
        FS["Cloud Firestore\nNamed Database + Offline Cache\n(Zero-Trust firestore.rules)"]
        AI["Firebase AI Logic\n(Gemini 4 Hydrogen →\nGemini 3.5 Flash-Lite failover)"]
        ST["Firebase Storage\n(Optional — storage.rules)"]
    end

    A --> Auth
    W --> Auth
    A <--> FS
    W <--> FS
    A --> AI
    W --> AI
    A -. optional .-> ST
    W -. optional .-> ST
```

### Shared Firestore Collections
- `users/{userId}` — Profile, preferred language, skill level, theme mode, immutable daily quota limit.
- `projects/{projectId}` — Synced code projects (`userId` ownership).
- `analyses/{analysisId}` — Immutable analysis/explain/convert/screenshot snapshots.
- `debug_sessions/{sessionId}` — Root cause, fix steps, corrected code (locks once `status == "resolved"`).
- `flowcharts/{flowchartId}` — Structured `nodes[]` / `edges[]` and source code.
- `practice_sessions/{sessionId}` — Graded coding challenges (locks once `status == "completed"`).
- `conversations/{conversationId}` + `messages/{messageId}` — Synced AI Tutor threads with denormalized `userId`.
- `usage/{uid}_{YYYY-MM-DD}` — Monotonic daily AI request counters (owner-only read even before creation; `delete` denied).

---

## Project Folder Structure

```text
CodeLens-AI/
├── app/                                # Native Android client (Kotlin + Jetpack Compose)
│   ├── build.gradle.kts                # App dependencies, SDK config, release signing config
│   ├── google-services.json            # Non-secret Android Firebase config (replace for your project)
│   ├── proguard-rules.pro              # R8 keep rules for Firestore @Keep models
│   └── src/main/
│       ├── AndroidManifest.xml         # Permissions (INTERNET only) & launcher activity
│       ├── java/com/example/
│       │   ├── MainActivity.kt         # Entry point; initializes App Check before Compose UI
│       │   ├── core/                   # AppCheckHelper, AuthManager, FirestoreErrorHandler
│       │   ├── data/                   # Models, CodeLensPrompts, CodeLensAiService, Repository
│       │   └── ui/                     # CodeLensApp, ViewModel, theme, components, 6 screens
│       └── res/                        # Strings, fonts, adaptive launcher icon, firebase_applet_config.xml
├── web/                                # React + TypeScript + Vite web client
│   ├── .env.example                    # Public Firebase Web configuration template
│   ├── .dockerignore                   # Container build exclusions
│   ├── Dockerfile                      # Multi-stage Node 20 -> Nginx 1.27 build
│   ├── cloudbuild.yaml                 # Artifact Registry + Cloud Run deployment pipeline
│   ├── nginx.conf                      # Port 8080 SPA routing, /healthz, security headers
│   ├── package.json
│   └── src/
│       ├── App.tsx
│       ├── components/                 # AuthView, FlowchartSvg
│       ├── services/                   # firebase.ts, ai.ts, repository.ts
│       └── shared/                     # Shared prompts.ts and types.ts (1:1 Android parity)
├── docs/
│   └── play-internal-testing.md        # Google Play Internal Testing & signing guide
├── firebase.json                       # Named Firestore database binding & emulator config
├── firebase-blueprint.json             # Firestore schema documentation
├── firestore.rules                     # Zero-trust ABAC Firestore security rules
├── firestore.test.js                   # Rules unit tests (run against Firestore emulator)
├── storage.rules                       # Optional Firebase Storage rules
├── INTEGRATION.md                      # Cross-platform setup & deployment runbook
├── CONTRIBUTING.md
├── SECURITY.md
├── LICENSE
└── README.md
```

---

## Setup Instructions

### Prerequisites
- **Android Studio** (JDK 17+ / Android SDK matching `compileSdk = 37`)
- **Node.js 20+** and `npm` (for Web client and Firestore rules tests)
- **Firebase CLI** (`npm install -g firebase-tools`) if deploying rules or running emulators
- A **Firebase project** with Authentication, Cloud Firestore, and Firebase AI Logic enabled

### 1. Firebase Configuration
1. **Authentication:** In Firebase Console → **Authentication → Sign-in method**, enable **Google** and (optionally for Web) **Email/Password**. Add `localhost` and your deployed Web domain to **Authorized domains**.
2. **Firestore Database:** Ensure your database matches the ID configured in `firebase.json`, `app/src/main/res/values/firebase_applet_config.xml`, and `web/.env`. Deploy rules:
   ```bash
   firebase deploy --only firestore:rules
   ```
3. **App Check (Simplified for Development / College Projects):**
   - No **reCAPTCHA Enterprise** setup is required for local/college development.
   - Keep **App Check enforcement** set to **Unenforced** on Firestore, Auth, Storage, and Firebase AI Logic until production attestation providers are configured.
   - On **Android debug builds**, `DebugAppCheckProviderFactory` is installed automatically in `MainActivity.onCreate()`.
   - On **Web local dev**, optionally set `VITE_APP_CHECK_DEBUG_TOKEN=true` (or a registered debug token UUID) in `web/.env`—DEV builds only. Production Web builds optionally support a free standard reCAPTCHA v3 key via `VITE_RECAPTCHA_V3_SITE_KEY`.
4. **Optional Firebase Storage:** Enable Storage in Firebase Console and paste `storage.rules` if you want persistent screenshot/avatar uploads (Screenshot Lens already works inline without Storage).

See [`INTEGRATION.md`](INTEGRATION.md) for the full project-specific runbook.

### 2. Android Setup & Build
1. Confirm `app/google-services.json` belongs to your Firebase project and includes your debug/release SHA-1 & SHA-256 fingerprints.
2. Open the repository root in **Android Studio** and sync Gradle, or build from CLI:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. For a signed **release AAB** (required alias is `upload` per `app/build.gradle.kts`):
   ```bash
   export KEYSTORE_PATH="/absolute/path/to/my-upload-key.jks"
   export STORE_PASSWORD="<store_password>"
   export KEY_PASSWORD="<key_password>"
   ./gradlew :app:bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab` (see [`docs/play-internal-testing.md`](docs/play-internal-testing.md)).

### 3. Web Setup & Build
```bash
cp web/.env.example web/.env
# Fill in VITE_FIREBASE_API_KEY and VITE_FIREBASE_APP_ID from Firebase Console -> Add Web App
npm --prefix web install
npm --prefix web run dev     # Local dev server
npm --prefix web run build   # Production build -> web/dist/
```

### 4. Gemini AI Integration Details
- All Gemini calls run through **Firebase AI Logic** (`Firebase.ai` on Android, `firebase/ai` on Web) — no client-side `GEMINI_API_KEY` is used or packaged.
- Structured JSON responses (`responseMimeType: "application/json"` + strict `responseSchema`) drive Code Analysis, Debug Lab, Flowcharts, and Practice grading.
- Streaming responses (`generateContentStream` / `sendMessageStream`) power real-time analysis and AI Tutor mentoring.
- Split-timeout failover (`25s` primary → `35s` fallback) switches from `gemini-4-hydrogen` to `gemini-3.5-flash-lite` on transient timeouts, 429s, or 503/504 errors.

### 5. Firestore Rules Testing
Run the automated security rules tests against the local Firestore emulator (port `8085` per `firebase.json`):
```bash
firebase emulators:start --only firestore
# In a second terminal:
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## Deployment Instructions

### Web Client → Google Cloud Run
From the repository root (see [`INTEGRATION.md`](INTEGRATION.md) for one-time API and Artifact Registry setup):
```bash
gcloud builds submit --config=web/cloudbuild.yaml . \
  --substitutions=\
_VITE_FIREBASE_API_KEY="YOUR_WEB_API_KEY",\
_VITE_FIREBASE_APP_ID="YOUR_WEB_APP_ID",\
_TAG="v1.0.0"
```

### Android Client → Google Play Internal Testing
Follow [`docs/play-internal-testing.md`](docs/play-internal-testing.md) to generate an upload keystore (`-alias upload`), register release & Play App Signing SHA fingerprints in Firebase Console, build `app-release.aab`, and upload it to **Internal testing**.

---

## Future Development Roadmap
- Syntax-highlighted code editors on Android & Web with starter snippet templates.
- Full Android + Web Email/Password UI parity (once enabled outside AI Studio guidelines).
- Optional Firebase Storage archival toggle for scanned IDE screenshots.
- Search, filtering, and thread deletion in AI Tutor.
- Export flowcharts as PNG/SVG and share formatted analysis reports.
- Optional R8/ProGuard shrinking (`isMinifyEnabled = true`) and moving `firebase-appcheck-debug` to `debugImplementation` for public Play Store release.

---

## Contributing

Contributions are welcome! Please read [`CONTRIBUTING.md`](CONTRIBUTING.md) and [`SECURITY.md`](SECURITY.md) before opening a pull request.

## License

This project is licensed under the **MIT License** — see [`LICENSE`](LICENSE) for details.
