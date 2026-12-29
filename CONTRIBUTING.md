# Contributing to CodeLens AI

Thank you for your interest in improving **CodeLens AI**!

## How to Contribute

1. **Fork** the repository and create a feature branch from `main`:
   ```bash
   git checkout -b feat/your-feature-name
   ```
2. **Keep cross-platform parity** in mind:
   - Shared Firestore collection names, field names, and prompt schemas live in:
     - Android: `app/src/main/java/com/example/data/`
     - Web: `web/src/shared/` and `web/src/services/`
   - If you update a Firestore schema or access pattern, update `firestore.rules`, `firebase-blueprint.json`, and `firestore.test.js` together.
3. **Never commit secrets or signing material:**
   - Do not commit `.env`, `web/.env`, `local.properties`, `*.jks`, `*.keystore`, `debug.keystore.base64`, or service-account JSON files.
   - Do not hardcode `GEMINI_API_KEY`; AI requests must route through Firebase AI Logic.
4. **Verify your changes before opening a PR:**
   - **Android:** `./gradlew :app:assembleDebug`
   - **Web:** `npm --prefix web install && npm --prefix web run build`
   - **Firestore rules:** `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
5. **Commit messages:** Use clear, descriptive messages (e.g., `feat: add flowchart export button`, `fix: handle empty usage doc reads in rules`).
6. Open a **Pull Request** describing what changed, why, and how you tested it.
