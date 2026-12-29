import React, { useState } from "react";
import {
  createUserWithEmailAndPassword,
  signInWithEmailAndPassword,
  signInWithPopup,
} from "firebase/auth";
import { auth, googleProvider } from "../services/firebase";

export const AuthView: React.FC = () => {
  const [isRegister, setIsRegister] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleGoogle = async () => {
    setError(null);
    setBusy(true);
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Google Sign-In failed.");
    } finally {
      setBusy(false);
    }
  };

  const handleEmailAuth = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setBusy(true);
    try {
      if (isRegister) {
        await createUserWithEmailAndPassword(auth, email.trim(), password);
      } else {
        await signInWithEmailAndPassword(auth, email.trim(), password);
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Authentication failed.";
      setError(
        msg.includes("operation-not-allowed")
          ? "Email/Password sign-in is not yet enabled in Firebase Console -> Authentication -> Sign-in method. Use Continue with Google or enable Email/Password manually."
          : msg
      );
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-wrap">
      <div className="card auth-card">
        <span className="pill">CODELENS AI • SHARED ECOSYSTEM</span>
        <h1>Code Intelligence. Synced Everywhere.</h1>
        <p className="muted">
          Sign in to sync projects, analyses, debug sessions, flowcharts, AI tutor threads, and settings between Web and Android.
        </p>

        {error && <div className="error-box">{error}</div>}

        <button className="btn" onClick={handleGoogle} disabled={busy}>
          Continue with Google
        </button>

        <div className="muted" style={{ textAlign: "center" }}>— or Email / Password (enable in Firebase Console) —</div>

        <form onSubmit={handleEmailAuth} style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          <input type="email" placeholder="Email address" value={email} onChange={(e) => setEmail(e.target.value)} required />
          <input type="password" placeholder="Password (6+ chars)" value={password} onChange={(e) => setPassword(e.target.value)} minLength={6} required />
          <button className="btn-outline" type="submit" disabled={busy} style={{ justifyContent: "center" }}>
            {isRegister ? "Create Account" : "Sign In with Email"}
          </button>
        </form>

        <button
          type="button"
          className="btn-outline"
          style={{ border: "none", background: "transparent", color: "var(--primary)", justifyContent: "center" }}
          onClick={() => setIsRegister((v) => !v)}
        >
          {isRegister ? "Already have an account? Sign in" : "Need an account? Register"}
        </button>
      </div>
    </div>
  );
};
