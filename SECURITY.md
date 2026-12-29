# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in **CodeLens AI**, please **do not** open a public issue containing exploit details or sensitive credentials.

Instead, report it privately to the repository maintainer via GitHub Security Advisories (under the repository's **Security** tab) or direct email with:
- A concise description of the issue and affected component (Android, Web, or Firestore rules).
- Minimal reproduction steps.
- Suggested remediation if available.

## Security Design Principles

- **Zero-trust Firestore Rules:** `firestore.rules` defaults to deny-all and validates authentication, ownership (`userId == request.auth.uid`), allowed fields, field sizes, timestamp freshness, and terminal state locks.
- **No Client-Side Gemini Keys:** AI calls use **Firebase AI Logic** rather than embedding a `GEMINI_API_KEY` in source code or APKs.
- **Least-Privilege Android Permissions:** Uses only `INTERNET` and the zero-permission Android Photo Picker (no broad media/storage permissions).
- **Secret Hygiene:** Keystores (`*.jks`, `*.keystore`, `debug.keystore*`), `.env` files, `local.properties`, and service-account keys are excluded via `.gitignore` and must never be committed.
- **Note on Firebase Client Configs:** `app/google-services.json`, `firebase_applet_config.xml`, and `VITE_FIREBASE_*` values are public client identifiers—access control is enforced by Firebase Authentication and Firestore Security Rules, not by hiding those identifiers.

## Pre-Production Hardening Checklist
Before releasing to a wide public audience:
- Configure production **App Check** attestation providers (standard reCAPTCHA v3 on Web, Play Integrity or reCAPTCHA on Android) before enabling enforcement.
- Move `libs.firebase.appcheck.debug` from `implementation` to `debugImplementation` in `app/build.gradle.kts`.
- Consider enabling R8/ProGuard shrinking (`isMinifyEnabled = true`) using the existing `app/proguard-rules.pro` rules.
- Restrict Web API keys by HTTP referrer in Google Cloud Console and verify SHA-1/SHA-256 restrictions on Android.
