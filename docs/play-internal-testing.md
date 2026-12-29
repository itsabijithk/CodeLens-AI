# Google Play Internal Testing Configuration — CodeLens AI

## 1. App Identity & Policy Metadata
- **App Name**: `CodeLens AI` (11 / 30 characters — compliant)
- **Package / Application ID**: `com.aistudio.codelens.xkqmpr`
- **Version**: `versionCode = 1`, `versionName = "1.0"`
- **Target / Compile SDK**: `37` (`minSdk = 24`)
- **Permissions**: `android.permission.INTERNET` only (zero broad storage/media permissions; uses Android Photo Picker)

## 2. Play Console Store Listing Defaults
- **Short Description** (≤80 chars): `AI code analysis, debugging, flowcharts, and tutoring synced via Firebase.`
- **Category**: Developer Tools / Productivity
- **Content Rating**: Everyone (no user-generated public feeds, no ads, no in-app purchases)

## 3. Data Safety Declarations (Match Firestore & Auth Usage)
- **Personal Info**: Name, Email address, User IDs (collected via Google Sign-In / Firebase Auth; encrypted in transit; used for app functionality & account management).
- **App Activity / Content**: Code snippets, analyses, debug sessions, flowcharts, practice attempts, and tutor messages saved per user in Cloud Firestore.
- **Photos**: Screenshots selected transiently via Photo Picker are sent directly to Gemini for analysis and not uploaded to persistent Storage unless you manually enable Firebase Storage.
- **Account Deletion**: In-app Account Deletion flow is implemented in **Profile & Settings** with confirmation checkbox and Google re-authentication (deletes profile, projects, analyses, debug sessions, flowcharts, practice history, and tutor threads).

## 4. Release Build & Signing Setup
`app/build.gradle.kts` reads `KEYSTORE_PATH` (default `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, and `KEY_PASSWORD`, with **`keyAlias = "upload"` hardcoded**. Your keystore **must** use alias `upload`.

Generate a keystore once (store securely outside git) and extract its fingerprints:

```bash
keytool -genkeypair -v \
  -keystore "$HOME/keystores/my-upload-key.jks" \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000

keytool -list -v \
  -keystore "$HOME/keystores/my-upload-key.jks" \
  -alias upload
```

Set these environment variables in your local shell or CI secret store and build the signed AAB:

```bash
export KEYSTORE_PATH="$HOME/keystores/my-upload-key.jks"
export STORE_PASSWORD="<store_password>"
export KEY_PASSWORD="<key_password>"
./gradlew :app:bundleRelease
```

Output bundle: `app/build/outputs/bundle/release/app-release.aab`

> **Current status**: `app/google-services.json` currently contains only the debug SHA-1 (`41b4f3544ea3fdd69c791bb252053d8dd8d4c9a2`). Register both your **upload key** SHA-1/SHA-256 and **Play App Signing** SHA-1/SHA-256 in **Firebase Console → Project Settings → Android App (`com.aistudio.codelens.xkqmpr`)**, then download the updated `app/google-services.json` before releasing.
>
> **Release config notes**: `isMinifyEnabled = false` in `app/build.gradle.kts` (R8 keep rules are already prepared in `app/proguard-rules.pro` if you enable shrinking later). `libs.firebase.appcheck.debug` is currently declared as `implementation`; consider switching it to `debugImplementation` before public Play Store launch.

## 5. Internal Testing Rollout Steps
1. Open **Google Play Console → CodeLens AI → Testing → Internal testing**.
2. Create an email list of testers (up to 100 internal testers).
3. Upload `app/build/outputs/bundle/release/app-release.aab`.
4. Add release notes: `Initial internal release with shared Firebase sync, Lens Studio, Debug Lab, Flowcharts, AI Tutor, and Practice Arena.`
5. Roll out to Internal Testing and share the opt-in link with testers.

## 6. Post-Release Verification (Your Checklist)
- Verify Google Sign-In succeeds on Play-signed build (confirms Play App Signing SHA-1 registered).
- If you enable App Check enforcement on Android release builds, verify `recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml` matches your app package `com.aistudio.codelens.xkqmpr`. (Keep enforcement off until providers are configured.)
- Verify Web ↔ Android live sync for projects, analyses, tutor messages, and profile settings.
