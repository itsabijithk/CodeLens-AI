import React, { useEffect, useState } from "react";
import { onAuthStateChanged, signOut, type User } from "firebase/auth";
import { auth } from "./services/firebase";
import {
  appendWebMessage,
  completeWebPractice,
  createWebConversation,
  createWebPractice,
  deleteWebProject,
  ensureWebUserProfile,
  incrementWebUsage,
  observeAnalyses,
  observeConversations,
  observeDebugSessions,
  observeFlowcharts,
  observeMessages,
  observePracticeSessions,
  observeProfile,
  observeProjects,
  observeTodayUsage,
  resolveWebDebugSession,
  saveWebAnalysis,
  saveWebDebugSession,
  saveWebFlowchart,
  saveWebProject,
  updateWebProfile,
} from "./services/repository";
import {
  evaluateWebPracticeSolution,
  generateWebPracticePrompt,
  runWebAnalysis,
  runWebDebug,
  runWebFlowchart,
  sendWebTutorMessage,
} from "./services/ai";
import { PRACTICE_DIFFICULTIES, SKILL_LEVELS, SUPPORTED_LANGUAGES, THEME_MODES } from "./shared/prompts";
import type {
  Analysis,
  AnalysisMode,
  Conversation,
  ConversationMessage,
  DebugSession,
  Flowchart,
  PracticeDifficulty,
  PracticeSession,
  Project,
  SkillLevel,
  ThemeMode,
  UsageRecord,
  UserProfile,
} from "./shared/types";
import { AuthView } from "./components/AuthView";
import { FlowchartSvg } from "./components/FlowchartSvg";
import { Code2, FolderGit2, Home, LogOut, MessageSquare, Network, Sparkles } from "lucide-react";

type Tab = "home" | "lens" | "debug" | "tutor" | "projects";

export const App: React.FC = () => {
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);

  useEffect(() => {
    return onAuthStateChanged(auth, (u) => {
      setUser(u);
      setAuthReady(true);
    });
  }, []);

  if (!authReady) {
    return <div className="auth-wrap"><span className="muted">Connecting to CodeLens AI…</span></div>;
  }
  if (!user) return <AuthView />;
  return <Workspace key={user.uid} user={user} />;
};

const Workspace: React.FC<{ user: User }> = ({ user }) => {
  const [tab, setTab] = useState<Tab>("home");
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [projects, setProjects] = useState<Project[]>([]);
  const [analyses, setAnalyses] = useState<Analysis[]>([]);
  const [debugs, setDebugs] = useState<DebugSession[]>([]);
  const [flowcharts, setFlowcharts] = useState<Flowchart[]>([]);
  const [practices, setPractices] = useState<PracticeSession[]>([]);
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [activeConvId, setActiveConvId] = useState<string | null>(null);
  const [messages, setMessages] = useState<ConversationMessage[]>([]);
  const [usage, setUsage] = useState<UsageRecord | null>(null);

  const [code, setCode] = useState("");
  const [lang, setLang] = useState("TypeScript");
  const [targetLang, setTargetLang] = useState("Kotlin");
  const [lensMode, setLensMode] = useState<AnalysisMode>("analyze");
  const [screenshot, setScreenshot] = useState<File | null>(null);
  const [errorMsgInput, setErrorMsgInput] = useState("");
  const [tutorInput, setTutorInput] = useState("");
  const [tutorStream, setTutorStream] = useState("");
  const [practiceTopic, setPracticeTopic] = useState("Trees & Recursion");
  const [practiceDiff, setPracticeDiff] = useState<PracticeDifficulty>("medium");
  const [practiceSolution, setPracticeSolution] = useState("");
  const [projTitle, setProjTitle] = useState("");
  const [projDesc, setProjDesc] = useState("");
  const [displayName, setDisplayName] = useState("");
  const [skillLevel, setSkillLevel] = useState<SkillLevel>("intermediate");
  const [themeMode, setThemeMode] = useState<ThemeMode>("dark");
  const [latestAnalysis, setLatestAnalysis] = useState<{
    mode: AnalysisMode;
    modelUsed: string;
    complexity: string;
    summary: string;
    issues: string[];
    suggestions: string[];
    extractedCode: string;
    convertedCode: string | null;
  } | null>(null);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    void ensureWebUserProfile();
    const unsubs = [
      observeProfile(user.uid, (p) => {
        setProfile(p);
        if (p) {
          setDisplayName(p.displayName);
          setSkillLevel(p.skillLevel);
          setThemeMode(p.themeMode);
        }
      }),
      observeProjects(user.uid, setProjects),
      observeAnalyses(user.uid, setAnalyses),
      observeDebugSessions(user.uid, setDebugs),
      observeFlowcharts(user.uid, setFlowcharts),
      observePracticeSessions(user.uid, setPractices),
      observeConversations(user.uid, setConversations),
      observeTodayUsage(user.uid, setUsage),
    ];
    return () => unsubs.forEach((u) => u());
  }, [user.uid]);

  useEffect(() => {
    if (!activeConvId) {
      setMessages([]);
      return;
    }
    return observeMessages(activeConvId, user.uid, setMessages);
  }, [activeConvId, user.uid]);

  const withAction = async (fn: () => Promise<void>, successNote?: string) => {
    setErr(null);
    setNotice(null);
    setBusy(true);
    try {
      await fn();
      if (successNote) setNotice(successNote);
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Operation failed.");
    } finally {
      setBusy(false);
    }
  };

  const quotaLimit = profile?.dailyQuotaLimit ?? 50;
  const activePractice = practices.find((p) => p.status === "in_progress");

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand"><Code2 size={20} /> CodeLens AI</div>
        <button className={`nav-btn ${tab === "home" ? "active" : ""}`} onClick={() => setTab("home")}><Home size={16} /> Home</button>
        <button className={`nav-btn ${tab === "lens" ? "active" : ""}`} onClick={() => setTab("lens")}><Sparkles size={16} /> Lens Studio</button>
        <button className={`nav-btn ${tab === "debug" ? "active" : ""}`} onClick={() => setTab("debug")}><Network size={16} /> Debug & Flow</button>
        <button className={`nav-btn ${tab === "tutor" ? "active" : ""}`} onClick={() => setTab("tutor")}><MessageSquare size={16} /> Tutor & Practice</button>
        <button className={`nav-btn ${tab === "projects" ? "active" : ""}`} onClick={() => setTab("projects")}><FolderGit2 size={16} /> Projects & Profile</button>
        <div style={{ flex: 1 }} />
        <button className="nav-btn" onClick={() => signOut(auth)}><LogOut size={16} /> Sign Out</button>
      </aside>

      <main className="main">
        {err && <div className="error-box">{err}</div>}
        {notice && <div className="pill" style={{ alignSelf: "flex-start" }}>{notice}</div>}

        {tab === "home" && (
          <>
            <div className="card">
              <span className="pill">SYNCED WITH ANDROID • {user.uid.slice(0, 8)}</span>
              <h2>Welcome, {profile?.displayName || user.displayName || "Developer"}</h2>
              <p className="muted">All projects, analyses, debug sessions, flowcharts, tutor threads, and settings sync in real time via Cloud Firestore.</p>
            </div>
            <div className="grid-3">
              <div className="card"><span className="muted">Projects</span><h2>{projects.length}</h2></div>
              <div className="card"><span className="muted">Analyses</span><h2>{analyses.length}</h2></div>
              <div className="card"><span className="muted">Daily AI Usage</span><h2>{usage?.requestCount ?? 0}/{quotaLimit}</h2></div>
            </div>
            <div className="card">
              <h3>Recent Synced Analyses</h3>
              {analyses.length === 0 ? <p className="muted">No analyses yet. Open Lens Studio to run your first scan.</p> :
                analyses.slice(0, 5).map((a) => (
                  <div key={a.id} style={{ borderTop: "1px solid var(--border)", paddingTop: 10 }}>
                    <span className="pill">{a.mode} • {a.sourceLanguage}</span>
                    <p style={{ margin: "6px 0 0", fontSize: 13 }}>{a.summary}</p>
                  </div>
                ))}
            </div>
          </>
        )}

        {tab === "lens" && (
          <div className="card">
            <h2>Lens Studio</h2>
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
              {(["analyze", "explain", "convert", "screenshot"] as AnalysisMode[]).map((m) => (
                <button key={m} className={lensMode === m ? "btn" : "btn-outline"} onClick={() => setLensMode(m)}>{m}</button>
              ))}
            </div>
            <div className="grid-2">
              <select value={lang} onChange={(e) => setLang(e.target.value)}>
                {SUPPORTED_LANGUAGES.map((l) => <option key={l}>{l}</option>)}
              </select>
              {lensMode === "convert" && (
                <select value={targetLang} onChange={(e) => setTargetLang(e.target.value)}>
                  {SUPPORTED_LANGUAGES.map((l) => <option key={l}>{l}</option>)}
                </select>
              )}
            </div>
            {lensMode === "screenshot" ? (
              <input type="file" accept="image/png,image/jpeg,image/webp" onChange={(e) => setScreenshot(e.target.files?.[0] || null)} />
            ) : (
              <textarea className="code" value={code} onChange={(e) => setCode(e.target.value)} placeholder="Paste source code here…" />
            )}
            <button
              className="btn"
              disabled={busy || (lensMode === "screenshot" ? !screenshot : !code.trim())}
              onClick={() => withAction(async () => {
                await incrementWebUsage(lensMode === "screenshot" ? "screenshot" : "analysis", quotaLimit);
                const res = await runWebAnalysis(lensMode, lang, lensMode === "convert" ? targetLang : null, code, screenshot);
                setLatestAnalysis({ mode: lensMode, ...res });
                if (lensMode === "screenshot" && res.extractedCode) setCode(res.extractedCode);
                await saveWebAnalysis({
                  mode: lensMode,
                  sourceLanguage: lang,
                  targetLanguage: lensMode === "convert" ? targetLang : null,
                  inputCode: res.extractedCode || code || "Screenshot input",
                  summary: res.summary,
                  issues: res.issues,
                  suggestions: res.suggestions,
                  convertedCode: res.convertedCode,
                  complexity: res.complexity,
                  modelUsed: res.modelUsed,
                });
              }, "Analysis synced to Firestore")}
            >
              {busy ? "Running Gemini…" : `Run ${lensMode}`}
            </button>
            {latestAnalysis && (
              <div style={{ borderTop: "1px solid var(--border)", paddingTop: 12, display: "flex", flexDirection: "column", gap: 10 }}>
                <div style={{ display: "flex", justifyContent: "space-between", flexWrap: "wrap", gap: 8 }}>
                  <span className="pill">{latestAnalysis.mode} • {latestAnalysis.modelUsed}</span>
                  <span className="muted">{latestAnalysis.complexity}</span>
                </div>
                <p style={{ margin: 0, fontSize: 14 }}>{latestAnalysis.summary}</p>
                {latestAnalysis.issues.length > 0 && (
                  <div>
                    <strong style={{ color: "var(--amber)" }}>Issues ({latestAnalysis.issues.length})</strong>
                    <ul style={{ margin: "6px 0 0", paddingLeft: 18, fontSize: 13 }}>
                      {latestAnalysis.issues.map((issue, idx) => <li key={idx}>{issue}</li>)}
                    </ul>
                  </div>
                )}
                {latestAnalysis.suggestions.length > 0 && (
                  <div>
                    <strong style={{ color: "var(--emerald)" }}>Recommendations</strong>
                    <ul style={{ margin: "6px 0 0", paddingLeft: 18, fontSize: 13 }}>
                      {latestAnalysis.suggestions.map((tip, idx) => <li key={idx}>{tip}</li>)}
                    </ul>
                  </div>
                )}
                {latestAnalysis.convertedCode ? (
                  <pre className="code-pre"><code>{latestAnalysis.convertedCode}</code></pre>
                ) : latestAnalysis.mode === "screenshot" && latestAnalysis.extractedCode ? (
                  <pre className="code-pre"><code>{latestAnalysis.extractedCode}</code></pre>
                ) : null}
              </div>
            )}
          </div>
        )}

        {tab === "debug" && (
          <div className="grid-2">
            <div className="card">
              <h3>Debug Lab</h3>
              <select value={lang} onChange={(e) => setLang(e.target.value)}>
                {SUPPORTED_LANGUAGES.map((l) => <option key={l}>{l}</option>)}
              </select>
              <textarea className="code" value={code} onChange={(e) => setCode(e.target.value)} placeholder="Paste buggy code…" />
              <input value={errorMsgInput} onChange={(e) => setErrorMsgInput(e.target.value)} placeholder="Error or stack trace (optional)" />
              <div style={{ display: "flex", gap: 8 }}>
                <button className="btn" disabled={busy || !code.trim()} onClick={() => withAction(async () => {
                  await incrementWebUsage("debug", quotaLimit);
                  const res = await runWebDebug(lang, code, errorMsgInput);
                  await saveWebDebugSession({ language: lang, code, errorMessage: errorMsgInput, ...res });
                }, "Debug session saved")}>Debug</button>
                <button className="btn-outline" disabled={busy || !code.trim()} onClick={() => withAction(async () => {
                  await incrementWebUsage("flowchart", quotaLimit);
                  const res = await runWebFlowchart(lang, code);
                  await saveWebFlowchart({ title: res.title, language: lang, sourceCode: code, nodes: res.nodes, edges: res.edges });
                }, "Flowchart saved")}>Flowchart</button>
              </div>
              {debugs.slice(0, 3).map((d) => (
                <div key={d.id} style={{ borderTop: "1px solid var(--border)", paddingTop: 10, display: "flex", flexDirection: "column", gap: 6 }}>
                  <span className="pill" style={{ alignSelf: "flex-start" }}>{d.status} • {d.language}</span>
                  <p className="muted" style={{ margin: 0 }}>{d.rootCause}</p>
                  {d.steps.length > 0 && (
                    <ol style={{ margin: 0, paddingLeft: 18, fontSize: 12 }}>
                      {d.steps.map((s, idx) => <li key={idx}>{s}</li>)}
                    </ol>
                  )}
                  {d.fixedCode && <pre className="code-pre"><code>{d.fixedCode}</code></pre>}
                  {d.status === "open" && (
                    <button className="btn-outline" style={{ alignSelf: "flex-start" }} onClick={() => withAction(() => resolveWebDebugSession(d.id), "Resolved")}>
                      Mark Resolved
                    </button>
                  )}
                </div>
              ))}
            </div>
            <div className="card">
              <h3>Synced Flowcharts</h3>
              {flowcharts.length === 0 ? <p className="muted">Generate a flowchart to visualize control flow.</p> :
                flowcharts.slice(0, 2).map((fc) => (
                  <div key={fc.id}>
                    <strong>{fc.title}</strong>
                    <FlowchartSvg nodes={fc.nodes} edges={fc.edges} />
                  </div>
                ))}
            </div>
          </div>
        )}

        {tab === "tutor" && (
          <div className="grid-2">
            <div className="card">
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <h3>AI Tutor</h3>
                <button className="btn-outline" onClick={() => withAction(async () => {
                  const id = await createWebConversation(`${lang} Session`, lang);
                  setActiveConvId(id);
                })}>New Thread</button>
              </div>
              <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                {conversations.map((c) => (
                  <button key={c.id} className={activeConvId === c.id ? "btn" : "btn-outline"} onClick={() => setActiveConvId(c.id)}>{c.title}</button>
                ))}
              </div>
              <div style={{ display: "flex", flexDirection: "column", gap: 8, maxHeight: 340, overflowY: "auto" }}>
                {messages.map((m) => (
                  <div key={m.id} className="card" style={{ background: m.role === "user" ? "var(--primary-soft)" : "#0d141d", padding: 10 }}>
                    <span className="pill">{m.role}</span>
                    <div style={{ fontSize: 13, whiteSpace: "pre-wrap" }}>{m.content}</div>
                  </div>
                ))}
                {tutorStream && <div className="card" style={{ padding: 10 }}><span className="pill">streaming</span><div>{tutorStream}</div></div>}
              </div>
              <div style={{ display: "flex", gap: 8 }}>
                <input value={tutorInput} onChange={(e) => setTutorInput(e.target.value)} placeholder="Ask your coding tutor…" />
                <button className="btn" disabled={busy || !tutorInput.trim()} onClick={() => withAction(async () => {
                  await incrementWebUsage("tutor", quotaLimit);
                  const convId = activeConvId || (await createWebConversation(tutorInput.slice(0, 48), lang));
                  if (!activeConvId) setActiveConvId(convId);
                  const text = tutorInput.trim();
                  setTutorInput("");
                  const countAfterUser = messages.length + 1;
                  await appendWebMessage(convId, "user", text, countAfterUser);
                  const { reply, modelUsed } = await sendWebTutorMessage(messages, text, setTutorStream);
                  setTutorStream("");
                  await appendWebMessage(convId, "model", reply, countAfterUser + 1, modelUsed);
                })}>Send</button>
              </div>
            </div>

            <div className="card">
              <h3>Practice Arena</h3>
              <input value={practiceTopic} onChange={(e) => setPracticeTopic(e.target.value)} placeholder="Topic" />
              <select value={practiceDiff} onChange={(e) => setPracticeDiff(e.target.value as PracticeDifficulty)}>
                {PRACTICE_DIFFICULTIES.map((d) => <option key={d}>{d}</option>)}
              </select>
              <button className="btn" disabled={busy} onClick={() => withAction(async () => {
                await incrementWebUsage("analysis", quotaLimit);
                const prompt = await generateWebPracticePrompt(practiceTopic, lang, practiceDiff);
                await createWebPractice(practiceTopic, lang, practiceDiff, prompt);
              }, "Challenge created")}>Generate Challenge</button>
              {activePractice && (
                <div style={{ borderTop: "1px solid var(--border)", paddingTop: 10, display: "flex", flexDirection: "column", gap: 8 }}>
                  <span className="pill">{activePractice.difficulty} • {activePractice.language}</span>
                  <div style={{ fontSize: 13, whiteSpace: "pre-wrap" }}>{activePractice.prompt}</div>
                  <textarea className="code" value={practiceSolution} onChange={(e) => setPracticeSolution(e.target.value)} placeholder="Write your solution…" />
                  <button className="btn" disabled={busy || !practiceSolution.trim()} onClick={() => withAction(async () => {
                    await incrementWebUsage("analysis", quotaLimit);
                    const ev = await evaluateWebPracticeSolution(activePractice.language, activePractice.prompt, practiceSolution);
                    await completeWebPractice(activePractice.id, practiceSolution, ev.feedback, ev.score);
                    setPracticeSolution("");
                  }, "Solution graded")}>Submit Solution</button>
                </div>
              )}
              {practices.filter((p) => p.status === "completed").slice(0, 4).map((p) => (
                <div key={p.id} style={{ borderTop: "1px solid var(--border)", paddingTop: 10 }}>
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                    <strong>{p.topic}</strong>
                    <span className="pill">{p.score}/100</span>
                  </div>
                  <p className="muted" style={{ margin: "4px 0 0" }}>{p.feedback}</p>
                </div>
              ))}
            </div>
          </div>
        )}

        {tab === "projects" && (
          <div className="grid-2">
            <div className="card">
              <h3>Projects ({projects.length})</h3>
              <input value={projTitle} onChange={(e) => setProjTitle(e.target.value)} placeholder="Project title" />
              <input value={projDesc} onChange={(e) => setProjDesc(e.target.value)} placeholder="Description" />
              <textarea className="code" value={code} onChange={(e) => setCode(e.target.value)} placeholder="Code snippet" />
              <button className="btn" disabled={busy || !projTitle.trim()} onClick={() => withAction(async () => {
                await saveWebProject({ title: projTitle, description: projDesc, language: lang, codeSnippet: code, tags: [] });
                setProjTitle(""); setProjDesc("");
              }, "Project saved & synced")}>Save Project</button>
              {projects.map((p) => (
                <div key={p.id} style={{ borderTop: "1px solid var(--border)", paddingTop: 10 }}>
                  <div style={{ display: "flex", justifyContent: "space-between" }}>
                    <strong>{p.title}</strong>
                    <span className="pill">{p.language}</span>
                  </div>
                  <p className="muted">{p.description}</p>
                  <div style={{ display: "flex", gap: 8 }}>
                    <button className="btn-outline" onClick={() => { setCode(p.codeSnippet); setLang(p.language); setTab("lens"); }}>Open</button>
                    <button className="btn-outline" onClick={() => withAction(() => deleteWebProject(p.id), "Deleted")}>Delete</button>
                  </div>
                </div>
              ))}
            </div>

            <div className="card">
              <h3>Profile & Settings</h3>
              <span className="pill">{user.email}</span>
              <input value={displayName} onChange={(e) => setDisplayName(e.target.value)} placeholder="Display name" />
              <select value={skillLevel} onChange={(e) => setSkillLevel(e.target.value as SkillLevel)}>
                {SKILL_LEVELS.map((s) => <option key={s}>{s}</option>)}
              </select>
              <select value={themeMode} onChange={(e) => setThemeMode(e.target.value as ThemeMode)}>
                {THEME_MODES.map((t) => <option key={t}>{t}</option>)}
              </select>
              <button className="btn" disabled={busy || !displayName.trim()} onClick={() => withAction(
                () => updateWebProfile(displayName, lang, skillLevel, themeMode),
                "Profile synced"
              )}>Save Settings</button>
            </div>
          </div>
        )}
      </main>
    </div>
  );
};
