import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  increment,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  type Unsubscribe,
} from "firebase/firestore";
import { auth, db } from "./firebase";
import type {
  Analysis,
  AnalysisMode,
  Conversation,
  ConversationMessage,
  DebugSession,
  Flowchart,
  FlowchartEdge,
  FlowchartNode,
  PracticeDifficulty,
  PracticeSession,
  Project,
  SkillLevel,
  ThemeMode,
  UsageCategory,
  UsageRecord,
  UserProfile,
} from "../shared/types";

function requireUid(): string {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error("Sign in required before accessing Firestore.");
  return uid;
}

function makeId(prefix: string): string {
  return `${prefix}_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
}

export function todayDateKey(): string {
  return new Date().toISOString().slice(0, 10);
}

export async function ensureWebUserProfile(): Promise<void> {
  const user = auth.currentUser;
  if (!user) return;
  const ref = doc(db, "users", user.uid);
  const snap = await getDoc(ref);
  if (!snap.exists()) {
    const payload: Record<string, unknown> = {
      userId: user.uid,
      displayName: (user.displayName || user.email?.split("@")[0] || "Developer").slice(0, 80),
      email: (user.email || "user@codelens.app").slice(0, 254),
      preferredLanguage: "TypeScript",
      skillLevel: "intermediate",
      themeMode: "dark",
      dailyQuotaLimit: 50,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (user.photoURL) payload.photoUrl = user.photoURL.slice(0, 500);
    await setDoc(ref, payload);
  }
}

export function observeProfile(uid: string, cb: (p: UserProfile | null) => void): Unsubscribe {
  return onSnapshot(doc(db, "users", uid), (snap) => {
    cb(snap.exists() ? ({ id: snap.id, ...snap.data() } as UserProfile) : null);
  });
}

export async function updateWebProfile(
  displayName: string,
  preferredLanguage: string,
  skillLevel: SkillLevel,
  themeMode: ThemeMode
): Promise<void> {
  const uid = requireUid();
  await updateDoc(doc(db, "users", uid), {
    displayName: displayName.trim().slice(0, 80),
    preferredLanguage,
    skillLevel,
    themeMode,
    updatedAt: serverTimestamp(),
  });
}

function observeOwned<T extends { id: string }>(
  colName: string,
  uid: string,
  cb: (items: T[]) => void
): Unsubscribe {
  const q = query(collection(db, colName), where("userId", "==", uid));
  return onSnapshot(q, (snap) => {
    cb(snap.docs.map((d) => ({ id: d.id, ...d.data() } as T)));
  });
}

export const observeProjects = (uid: string, cb: (items: Project[]) => void) =>
  observeOwned<Project>("projects", uid, cb);
export const observeAnalyses = (uid: string, cb: (items: Analysis[]) => void) =>
  observeOwned<Analysis>("analyses", uid, cb);
export const observeDebugSessions = (uid: string, cb: (items: DebugSession[]) => void) =>
  observeOwned<DebugSession>("debug_sessions", uid, cb);
export const observeFlowcharts = (uid: string, cb: (items: Flowchart[]) => void) =>
  observeOwned<Flowchart>("flowcharts", uid, cb);
export const observePracticeSessions = (uid: string, cb: (items: PracticeSession[]) => void) =>
  observeOwned<PracticeSession>("practice_sessions", uid, cb);
export const observeConversations = (uid: string, cb: (items: Conversation[]) => void) =>
  observeOwned<Conversation>("conversations", uid, cb);

export function observeMessages(
  conversationId: string,
  uid: string,
  cb: (items: ConversationMessage[]) => void
): Unsubscribe {
  const q = query(
    collection(db, "conversations", conversationId, "messages"),
    where("userId", "==", uid)
  );
  return onSnapshot(q, (snap) => {
    const items = snap.docs
      .map((d) => ({ id: d.id, ...d.data() } as ConversationMessage))
      .sort((a, b) => (a.createdAt?.toMillis() ?? 0) - (b.createdAt?.toMillis() ?? 0));
    cb(items);
  });
}

export function observeTodayUsage(uid: string, cb: (u: UsageRecord | null) => void): Unsubscribe {
  const usageId = `${uid}_${todayDateKey()}`;
  return onSnapshot(doc(db, "usage", usageId), (snap) => {
    cb(snap.exists() ? ({ id: snap.id, ...snap.data() } as UsageRecord) : null);
  });
}

export async function incrementWebUsage(category: UsageCategory, dailyLimit = 50): Promise<void> {
  const uid = requireUid();
  const dateKey = todayDateKey();
  const usageId = `${uid}_${dateKey}`;
  const ref = doc(db, "usage", usageId);
  const snap = await getDoc(ref);
  if (!snap.exists()) {
    await setDoc(
      ref,
      {
        userId: uid,
        dateKey,
        requestCount: 1,
        analysisCount: category === "analysis" ? 1 : 0,
        debugCount: category === "debug" ? 1 : 0,
        flowchartCount: category === "flowchart" ? 1 : 0,
        tutorCount: category === "tutor" ? 1 : 0,
        screenshotCount: category === "screenshot" ? 1 : 0,
        dailyLimit: Math.min(100, Math.max(1, dailyLimit)),
        updatedAt: serverTimestamp(),
      },
      { merge: true }
    );
  } else {
    const data = snap.data();
    const cur = Number(data.requestCount || 0);
    const lim = Number(data.dailyLimit || dailyLimit);
    if (cur >= lim) throw new Error(`Daily AI quota reached (${cur}/${lim}).`);
    const fieldMap: Record<UsageCategory, string> = {
      analysis: "analysisCount",
      debug: "debugCount",
      flowchart: "flowchartCount",
      tutor: "tutorCount",
      screenshot: "screenshotCount",
    };
    await updateDoc(ref, {
      requestCount: increment(1),
      [fieldMap[category]]: increment(1),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function saveWebProject(
  input: { title: string; description: string; language: string; codeSnippet: string; tags: string[] },
  existingId?: string
): Promise<string> {
  const uid = requireUid();
  const id = existingId || makeId("proj");
  const ref = doc(db, "projects", id);
  if (existingId) {
    await updateDoc(ref, {
      title: input.title.trim().slice(0, 120),
      description: input.description.trim().slice(0, 1000),
      language: input.language,
      codeSnippet: input.codeSnippet.slice(0, 50000),
      tags: input.tags.slice(0, 10),
      archived: false,
      updatedAt: serverTimestamp(),
    });
  } else {
    await setDoc(ref, {
      userId: uid,
      title: input.title.trim().slice(0, 120),
      description: input.description.trim().slice(0, 1000),
      language: input.language,
      codeSnippet: input.codeSnippet.slice(0, 50000),
      tags: input.tags.slice(0, 10),
      archived: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
  return id;
}

export const deleteWebProject = (id: string) => deleteDoc(doc(db, "projects", id));

export async function saveWebAnalysis(input: {
  projectId?: string | null;
  mode: AnalysisMode;
  sourceLanguage: string;
  targetLanguage?: string | null;
  inputCode: string;
  summary: string;
  issues: string[];
  suggestions: string[];
  convertedCode?: string | null;
  complexity: string;
  modelUsed: string;
}) {
  const uid = requireUid();
  const payload: Record<string, unknown> = {
    userId: uid,
    mode: input.mode,
    sourceLanguage: input.sourceLanguage,
    inputCode: input.inputCode.slice(0, 50000),
    summary: input.summary.slice(0, 8000),
    issues: input.issues.slice(0, 30),
    suggestions: input.suggestions.slice(0, 30),
    complexity: input.complexity.slice(0, 200),
    modelUsed: input.modelUsed.slice(0, 80),
    createdAt: serverTimestamp(),
  };
  if (input.projectId) payload.projectId = input.projectId;
  if (input.targetLanguage) payload.targetLanguage = input.targetLanguage;
  if (input.convertedCode) payload.convertedCode = input.convertedCode.slice(0, 50000);
  await setDoc(doc(db, "analyses", makeId("ana")), payload);
}

export async function saveWebDebugSession(input: {
  language: string;
  code: string;
  errorMessage: string;
  rootCause: string;
  steps: string[];
  fixedCode: string;
}) {
  const uid = requireUid();
  await setDoc(doc(db, "debug_sessions", makeId("dbg")), {
    userId: uid,
    language: input.language,
    code: input.code.slice(0, 50000),
    errorMessage: input.errorMessage.slice(0, 4000),
    rootCause: input.rootCause.slice(0, 6000),
    steps: input.steps.slice(0, 25),
    fixedCode: input.fixedCode.slice(0, 50000),
    status: "open",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export const resolveWebDebugSession = (id: string) =>
  updateDoc(doc(db, "debug_sessions", id), { status: "resolved", updatedAt: serverTimestamp() });

export async function saveWebFlowchart(input: {
  title: string;
  language: string;
  sourceCode: string;
  nodes: FlowchartNode[];
  edges: FlowchartEdge[];
}) {
  const uid = requireUid();
  await setDoc(doc(db, "flowcharts", makeId("fc")), {
    userId: uid,
    title: input.title.slice(0, 120),
    language: input.language,
    sourceCode: input.sourceCode.slice(0, 50000),
    nodes: input.nodes,
    edges: input.edges,
    createdAt: serverTimestamp(),
  });
}

export async function createWebPractice(topic: string, language: string, difficulty: PracticeDifficulty, prompt: string) {
  const uid = requireUid();
  await setDoc(doc(db, "practice_sessions", makeId("prac")), {
    userId: uid,
    topic: topic.slice(0, 100),
    language,
    difficulty,
    prompt: prompt.slice(0, 4000),
    userSolution: "",
    feedback: "",
    score: 0,
    status: "in_progress",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function completeWebPractice(id: string, userSolution: string, feedback: string, score: number) {
  await updateDoc(doc(db, "practice_sessions", id), {
    userSolution: userSolution.slice(0, 30000),
    feedback: feedback.slice(0, 8000),
    score: Math.max(0, Math.min(100, Math.round(score))),
    status: "completed",
    updatedAt: serverTimestamp(),
  });
}

export async function createWebConversation(title: string, topic: string): Promise<string> {
  const uid = requireUid();
  const id = makeId("conv");
  await setDoc(doc(db, "conversations", id), {
    userId: uid,
    title: title.slice(0, 120),
    topic: topic.slice(0, 100),
    messageCount: 0,
    lastMessagePreview: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  return id;
}

export async function appendWebMessage(
  conversationId: string,
  role: "user" | "model",
  content: string,
  nextMessageCount: number,
  modelUsed?: string
) {
  const uid = requireUid();
  const batch = writeBatch(db);
  const convRef = doc(db, "conversations", conversationId);
  const msgRef = doc(db, "conversations", conversationId, "messages", makeId("msg"));
  const msgData: Record<string, unknown> = {
    userId: uid,
    role,
    content: content.slice(0, 20000),
    createdAt: serverTimestamp(),
  };
  if (modelUsed) msgData.modelUsed = modelUsed.slice(0, 80);
  batch.set(msgRef, msgData);
  batch.update(convRef, {
    messageCount: nextMessageCount,
    lastMessagePreview: content.replace(/\n/g, " ").slice(0, 280),
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
}
