import { initializeApp } from "firebase/app";
import { initializeAppCheck, ReCaptchaV3Provider } from "firebase/app-check";
import { getAuth, GoogleAuthProvider } from "firebase/auth";
import {
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
} from "firebase/firestore";
import { getAI, GoogleAIBackend } from "firebase/ai";

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || "gen-lang-client-0604748382.firebaseapp.com",
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || "gen-lang-client-0604748382",
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || "gen-lang-client-0604748382.firebasestorage.app",
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || "413514444148",
  appId: import.meta.env.VITE_FIREBASE_APP_ID,
};

export const FIRESTORE_DATABASE_ID =
  import.meta.env.VITE_FIRESTORE_DATABASE_ID ||
  "ai-studio-android-codelens-028926db-4c30-4137-9e12-d7cb794e8b9a";

export const app = initializeApp(firebaseConfig);

// Optional Firebase App Check (no reCAPTCHA Enterprise required for local/college development).
// - Local dev debug mode: set VITE_APP_CHECK_DEBUG_TOKEN=true (or a registered token UUID) in web/.env.
// - Production (free tier): optionally set VITE_RECAPTCHA_V3_SITE_KEY with a standard reCAPTCHA v3 key.
// - When neither is configured, App Check is skipped cleanly (keep services Unenforced until configured).
if (typeof window !== "undefined") {
  const debugTokenEnv = String(import.meta.env.VITE_APP_CHECK_DEBUG_TOKEN || "").trim();
  const recaptchaV3Key = String(import.meta.env.VITE_RECAPTCHA_V3_SITE_KEY || "").trim();
  const hasV3Key = recaptchaV3Key.length > 0 && !recaptchaV3Key.startsWith("REPLACE_");

  if (import.meta.env.DEV && debugTokenEnv.length > 0 && !debugTokenEnv.startsWith("REPLACE_")) {
    const g = globalThis as unknown as { FIREBASE_APPCHECK_DEBUG_TOKEN?: boolean | string };
    g.FIREBASE_APPCHECK_DEBUG_TOKEN = debugTokenEnv === "true" ? true : debugTokenEnv;
    initializeAppCheck(app, {
      // In debug mode, Firebase SDK intercepts token fetches before calling reCAPTCHA.
      provider: new ReCaptchaV3Provider(hasV3Key ? recaptchaV3Key : "debug-provider-not-used"),
      isTokenAutoRefreshEnabled: true,
    });
    console.info("[CodeLens AI] Firebase App Check debug provider enabled for local development.");
  } else if (hasV3Key) {
    initializeAppCheck(app, {
      provider: new ReCaptchaV3Provider(recaptchaV3Key),
      isTokenAutoRefreshEnabled: true,
    });
  } else if (import.meta.env.DEV) {
    console.info(
      "[CodeLens AI] App Check not initialized (no debug token or reCAPTCHA v3 key set). " +
        "Keep App Check enforcement off until a provider is configured."
    );
  }
}

export const auth = getAuth(app);
export const googleProvider = new GoogleAuthProvider();

// Always bind explicitly to the same named Firestore Enterprise database as Android
export const db = initializeFirestore(
  app,
  {
    localCache: persistentLocalCache({
      tabManager: persistentMultipleTabManager(),
    }),
  },
  FIRESTORE_DATABASE_ID
);

export const ai = getAI(app, { backend: new GoogleAIBackend() });
