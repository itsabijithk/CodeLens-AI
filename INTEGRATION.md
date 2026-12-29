# CodeLens AI — Cross-Platform Ecosystem & Deployment Guide

## 1. Shared Firebase Project Identifiers

| Resource | Value |
| :--- | :--- |
| Firebase Project ID | `gen-lang-client-0604748382` |
| Project Number | `413514444148` |
| Firestore Database ID | `ai-studio-android-codelens-028926db-4c30-4137-9e12-d7cb794e8b9a` |
| Storage Bucket | `gen-lang-client-0604748382.firebasestorage.app` |
| Android Package Name | `com.aistudio.codelens.xkqmpr` |
| Primary / Fallback AI Models | `gemini-4-hydrogen` (`LOW`) → `gemini-3.5-flash-lite` (`MINIMAL`) |

## 2. Shared Firestore Collections (1:1 Android & Web Parity)

- `users/{userId}` — Profile, `preferredLanguage`, `skillLevel`, `themeMode`, immutable `dailyQuotaLimit`
- `projects/{projectId}` — Synced code projects (`userId` ownership)
- `analyses/{analysisId}` — Immutable history (`analyze`, `explain`, `convert`, `screenshot`)
- `debug_sessions/{sessionId}` — Root cause & fix checklist (locks once `status == "resolved"`)
- `flowcharts/{flowchartId}` — Structured `nodes[]` / `edges[]` rendered on Compose Canvas & Web SVG
- `practice_sessions/{sessionId}` — Coding challenge progress (locks once `status == "completed"`)
- `conversations/{conversationId}` + `messages/{messageId}` — Synced AI Tutor threads
- `usage/{uid}_{YYYY-MM-DD}` — Monotonic per-user daily AI request counter

## 3. Environment Variables & Configuration Files Inventory

### Root / Android
- `app/google-services.json` — Android Firebase config for `com.aistudio.codelens.xkqmpr` (currently contains only debug SHA-1 `41b4f3544ea3fdd69c791bb252053d8dd8d4c9a2`; add release + Play App Signing SHA-1/SHA-256 before Play release).
- `app/src/main/res/values/firebase_applet_config.xml` — Holds `firestore_database_id` and the optional `recaptcha_site_key` (only used in non-debug Android release builds; Android debug builds use `DebugAppCheckProviderFactory`).
- `.env.example` — Documents that no `GEMINI_API_KEY` is needed (Firebase AI Logic).
- `firebase.json` — Binds `firestore.rules` to database `ai-studio-android-codelens-028926db-4c30-4137-9e12-d7cb794e8b9a` (does not include a `storage` target yet).
- `firestore.rules` — Deployed live to the named database above (security rules remain strictly enforced).
- `storage.rules` — Ready to paste into Firebase Console → Storage → Rules after enabling Storage (optional).
- Android release signing env vars (read by `app/build.gradle.kts`):
  - `KEYSTORE_PATH` (optional; defaults to `${rootDir}/my-upload-key.jks`)
  - `STORE_PASSWORD` (required for signed release build)
  - `KEY_PASSWORD` (required for signed release build)
  - Required keystore alias: **`upload`** (hardcoded as `keyAlias = "upload"` in `app/build.gradle.kts`)

### Web (`web/.env.example`, `web/Dockerfile`, `web/cloudbuild.yaml`)
Required build-time Vite variables:

| Variable | Cloud Build Substitution | Status / Source |
| :--- | :--- | :--- |
| `VITE_FIREBASE_API_KEY` | `_VITE_FIREBASE_API_KEY` | **Manual** — from Firebase Console → Add Web App |
| `VITE_FIREBASE_AUTH_DOMAIN` | `_VITE_FIREBASE_AUTH_DOMAIN` | Pre-filled: `gen-lang-client-0604748382.firebaseapp.com` |
| `VITE_FIREBASE_PROJECT_ID` | `_VITE_FIREBASE_PROJECT_ID` | Pre-filled: `gen-lang-client-0604748382` |
| `VITE_FIREBASE_STORAGE_BUCKET` | `_VITE_FIREBASE_STORAGE_BUCKET` | Pre-filled: `gen-lang-client-0604748382.firebasestorage.app` |
| `VITE_FIREBASE_MESSAGING_SENDER_ID` | `_VITE_FIREBASE_MESSAGING_SENDER_ID` | Pre-filled: `413514444148` |
| `VITE_FIREBASE_APP_ID` | `_VITE_FIREBASE_APP_ID` | **Manual** — from Firebase Console → Add Web App |
| `VITE_FIRESTORE_DATABASE_ID` | `_VITE_FIRESTORE_DATABASE_ID` | Pre-filled: `ai-studio-android-codelens-028926db-4c30-4137-9e12-d7cb794e8b9a` |

Optional Web App Check variables (not required for local/college development — **no reCAPTCHA Enterprise required**):
- `VITE_APP_CHECK_DEBUG_TOKEN` — DEV builds only; set to `true` (or a registered debug token UUID) to enable the Firebase App Check debug provider locally.
- `VITE_RECAPTCHA_V3_SITE_KEY` — Optional free standard reCAPTCHA v3 key if you later choose to enforce App Check in production.

Cloud Build deployment defaults in `web/cloudbuild.yaml`: `_REGION="us-central1"`, `_AR_REPO="codelens-web"`, `_SERVICE_NAME="codelens-ai-web"`, `_TAG="latest"`.

## 4. Manual Actions Required in Firebase / GCP / Play Console

1. **Enable Email/Password Authentication**
   - Go to **Firebase Console → Authentication → Sign-in method → Email/Password → Enable**.
   - **Web Client**: Already wired in `web/src/components/AuthView.tsx` and works immediately after enabling.
   - **Android Client**: Uses Google Sign-In via Credential Manager exclusively in `app/src/main/` per AI Studio rules. To add Email/Password on Android outside AI Studio, add an email/password form calling `Firebase.auth.signInWithEmailAndPassword` / `createUserWithEmailAndPassword`.
2. **Keep App Check Unenforced While Developing (College Project Setup)**
   - Go to **Firebase Console → Build → App Check → APIs**.
   - Keep **Cloud Firestore**, **Authentication**, **Cloud Storage** (if used), and **Firebase AI Logic** **Unenforced** until you configure production attestation providers.
   - If **Firebase AI Logic** requires App Check in your project, register a debug token under **App Check → Apps → [Your Web App] → Manage debug tokens** and set `VITE_APP_CHECK_DEBUG_TOKEN=<token>` in `web/.env`. Android debug builds already use `DebugAppCheckProviderFactory`.
3. **Register Web App**
   - Go to **Project Settings → General → Your apps → Add Web App**.
   - Copy `apiKey` and `appId` into `web/.env` (from `web/.env.example`) and Cloud Build substitutions.
   - Add `localhost` (for local dev) and your Cloud Run hostname (once deployed) to **Authentication → Settings → Authorized domains**.
4. **Enable Firebase Storage (Optional)**
   - Go to **Firebase Console → Storage → Get Started**.
   - Paste and publish `/storage.rules` (owner-only, image MIME types, `<= 10 MB` screenshots, `<= 2 MB` avatars).
   - Screenshot Lens works without Storage using inline multimodal payloads.
5. **Register Release & Play App Signing Fingerprints**
   - Add your **upload key** SHA-1 & SHA-256 and **Google Play App Signing** SHA-1 & SHA-256 in **Firebase Console → Project Settings → Android App (`com.aistudio.codelens.xkqmpr`)**, then download the updated `app/google-services.json`.
6. **Pre-Production Android Hardening Notes** (optional before public launch; not modified automatically)
   - `app/build.gradle.kts` currently sets `isMinifyEnabled = false` on `release` (keep rules are already in `app/proguard-rules.pro`).
   - `app/build.gradle.kts` currently includes `implementation(libs.firebase.appcheck.debug)`; consider switching to `debugImplementation` before public Play Store launch.

## 5. Exact Deployment Commands (Run Locally / In CI)

> **Status**: None of the commands below have been executed in this environment. Deployment is **not complete** until you run and confirm them.

### A. Local Web Build Verification (Run Before Container Build)
```bash
cp web/.env.example web/.env
# Fill in VITE_FIREBASE_API_KEY and VITE_FIREBASE_APP_ID in web/.env
# Optionally set VITE_APP_CHECK_DEBUG_TOKEN=true for local App Check debug mode
npm --prefix web install
npm --prefix web run build
```
*(Optional: commit `web/package-lock.json` and switch `npm install` to `npm ci` in `web/Dockerfile` for reproducible CI builds.)*

### B. Deploy Web Client to Google Cloud Run
Run from the **repository root** (so `dir: "web"` in `web/cloudbuild.yaml` resolves correctly):
```bash
gcloud config set project gen-lang-client-0604748382

# 1. Enable required GCP APIs (one-time)
gcloud services enable \
  run.googleapis.com \
  cloudbuild.googleapis.com \
  artifactregistry.googleapis.com

# 2. Create Artifact Registry Docker repository (one-time)
gcloud artifacts repositories create codelens-web \
  --repository-format=docker \
  --location=us-central1 \
  --description="CodeLens AI Web container images"

# 3. Build, push, and deploy to Cloud Run
gcloud builds submit --config=web/cloudbuild.yaml . \
  --substitutions=\
_VITE_FIREBASE_API_KEY="YOUR_WEB_API_KEY",\
_VITE_FIREBASE_APP_ID="YOUR_WEB_APP_ID",\
_TAG="v1.0.0"

# 4. Verify deployed URL and health endpoint
gcloud run services describe codelens-ai-web --region=us-central1 --format='value(status.url)'
curl -fsS "$(gcloud run services describe codelens-ai-web --region=us-central1 --format='value(status.url)')/healthz"
```
After step 4, add the returned Cloud Run hostname (without `https://`) to **Firebase Console → Authentication → Settings → Authorized domains**.

### C. Re-deploy Firestore Rules (If Modified Later)
```bash
firebase deploy --only firestore:rules --project gen-lang-client-0604748382
```

### D. Android Signed Release AAB & Google Play Internal Testing
```bash
# 1. Generate upload keystore (one-time; store securely outside git)
# Alias MUST be "upload" to match app/build.gradle.kts
keytool -genkeypair -v \
  -keystore "$HOME/keystores/my-upload-key.jks" \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000

# 2. Extract SHA-1 & SHA-256 to register in Firebase Console
keytool -list -v \
  -keystore "$HOME/keystores/my-upload-key.jks" \
  -alias upload

# 3. Export signing env vars and build signed AAB
export KEYSTORE_PATH="$HOME/keystores/my-upload-key.jks"
export STORE_PASSWORD="YOUR_STORE_PASSWORD"
export KEY_PASSWORD="YOUR_KEY_PASSWORD"
./gradlew :app:bundleRelease
```
Output artifact: `app/build/outputs/bundle/release/app-release.aab`

Upload `app-release.aab` to **Google Play Console → CodeLens AI → Testing → Internal testing**.

## 6. What Cannot Be Completed Automatically Here

- Creating/registering the Firebase **Web App** (`VITE_FIREBASE_API_KEY`, `VITE_FIREBASE_APP_ID`) or registering a Web App Check debug token if AI Logic enforcement is enabled.
- Enabling **Email/Password Auth**, enabling **Firebase Storage**, or toggling **App Check enforcement** in Firebase Console.
- Running `gcloud services enable`, creating the Artifact Registry repository, or deploying to **Google Cloud Run**.
- Running `npm --prefix web install && npm --prefix web run build` (not executed in this Android build container).
- Generating/holding your production upload keystore (`my-upload-key.jks`), registering release/Play App Signing SHA fingerprints, building the signed `app-release.aab`, or uploading to **Google Play Console**.
- Device/browser end-to-end testing across Android & Web (left for you).

## 7. Verification Checklist (For Manual Execution)

- [ ] Register on Web (Google or Email/Password once enabled), sign in on Android → same `uid`.
- [ ] Save a project on Web → appears live in Android **Projects** tab.
- [ ] Run code analysis or Screenshot Lens on Android → appears live on Web **Home / Lens**.
- [ ] Send a message in AI Tutor on Android → reply streams and appears on Web thread.
- [ ] Update profile name/theme/language on Android → reflected on Web.
- [ ] Sign out on Android → listeners detach cleanly, AuthScreen shown; relaunch persists session when signed in.
- [ ] Unauthorized Firestore access blocked by `firestore.rules` (verified earlier via `firestore.test.js` — 5/5 passed).
