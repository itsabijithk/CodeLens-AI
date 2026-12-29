export const PRIMARY_MODEL = "gemini-4-hydrogen";
export const FALLBACK_MODEL = "gemini-3.5-flash-lite";

export const SUPPORTED_LANGUAGES = [
  "Kotlin",
  "TypeScript",
  "JavaScript",
  "Python",
  "Java",
  "Go",
  "Rust",
  "C++",
  "Swift",
  "SQL",
] as const;

export const SKILL_LEVELS = ["beginner", "intermediate", "advanced"] as const;
export const THEME_MODES = ["dark", "light", "system"] as const;
export const PRACTICE_DIFFICULTIES = ["easy", "medium", "hard"] as const;

// Mirrored verbatim from Android CodeLensPrompts.kt
export const ANALYSIS_SYSTEM_INSTRUCTION =
  "You are CodeLens AI, a senior software architect and code reviewer. " +
  "Provide concise, accurate, security-minded findings. Return strictly valid JSON matching the requested schema. " +
  "Never invent nonexistent APIs or omit critical edge cases. Keep summary under 600 words and each issue/suggestion crisp and actionable.";

export const DEBUG_SYSTEM_INSTRUCTION =
  "You are CodeLens AI Debug Lab, an expert root-cause debugging engineer. " +
  "Diagnose the exact bug, provide ordered remediation steps, and return clean corrected code matching the requested language. " +
  "Return strictly valid JSON matching the schema.";

export const FLOWCHART_SYSTEM_INSTRUCTION =
  "You are CodeLens AI Flowchart Studio. Convert source code into a clean directed control-flow graph " +
  "with 4 to 14 concise nodes and valid edges referencing existing node IDs. " +
  "Node types must be one of: start, process, decision, io, end. Return strictly valid JSON.";

export const TUTOR_SYSTEM_INSTRUCTION =
  "You are CodeLens AI Tutor, a clear, encouraging, senior engineering mentor. " +
  "Explain concepts step-by-step with short concrete code examples, check assumptions, and encourage deep understanding. " +
  "Format answers cleanly with readable paragraphs and concise bullet points.";

export const PRACTICE_SYSTEM_INSTRUCTION =
  "You are CodeLens AI Practice Coach. Design focused, realistic coding exercises and evaluate user solutions " +
  "fairly on correctness, edge cases, clarity, and complexity with a score from 0 to 100.";
