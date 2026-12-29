import type { Timestamp } from "firebase/firestore";

export type SkillLevel = "beginner" | "intermediate" | "advanced";
export type ThemeMode = "dark" | "light" | "system";
export type AnalysisMode = "analyze" | "explain" | "convert" | "screenshot";
export type PracticeDifficulty = "easy" | "medium" | "hard";
export type UsageCategory = "analysis" | "debug" | "flowchart" | "tutor" | "screenshot";

export interface UserProfile {
  id: string;
  userId: string;
  displayName: string;
  email: string;
  photoUrl?: string | null;
  preferredLanguage: string;
  skillLevel: SkillLevel;
  themeMode: ThemeMode;
  dailyQuotaLimit: number;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface Project {
  id: string;
  userId: string;
  title: string;
  description: string;
  language: string;
  codeSnippet: string;
  tags: string[];
  archived: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface Analysis {
  id: string;
  userId: string;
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
  createdAt?: Timestamp | null;
}

export interface DebugSession {
  id: string;
  userId: string;
  projectId?: string | null;
  language: string;
  code: string;
  errorMessage: string;
  rootCause: string;
  steps: string[];
  fixedCode: string;
  status: "open" | "resolved";
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface FlowchartNode {
  id: string;
  label: string;
  type: "start" | "process" | "decision" | "io" | "end";
}

export interface FlowchartEdge {
  from: string;
  to: string;
  label: string;
}

export interface Flowchart {
  id: string;
  userId: string;
  projectId?: string | null;
  title: string;
  language: string;
  sourceCode: string;
  nodes: FlowchartNode[];
  edges: FlowchartEdge[];
  createdAt?: Timestamp | null;
}

export interface PracticeSession {
  id: string;
  userId: string;
  topic: string;
  language: string;
  difficulty: PracticeDifficulty;
  prompt: string;
  userSolution: string;
  feedback: string;
  score: number;
  status: "in_progress" | "completed";
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface Conversation {
  id: string;
  userId: string;
  projectId?: string | null;
  title: string;
  topic: string;
  messageCount: number;
  lastMessagePreview: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface ConversationMessage {
  id: string;
  userId: string;
  role: "user" | "model";
  content: string;
  modelUsed?: string | null;
  createdAt?: Timestamp | null;
}

export interface UsageRecord {
  id: string;
  userId: string;
  dateKey: string;
  requestCount: number;
  analysisCount: number;
  debugCount: number;
  flowchartCount: number;
  tutorCount: number;
  screenshotCount: number;
  dailyLimit: number;
  updatedAt?: Timestamp | null;
}
