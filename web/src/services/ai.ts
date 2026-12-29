import { getGenerativeModel, Schema, type GenerativeModel } from "firebase/ai";
import { ai } from "./firebase";
import {
  ANALYSIS_SYSTEM_INSTRUCTION,
  DEBUG_SYSTEM_INSTRUCTION,
  FALLBACK_MODEL,
  FLOWCHART_SYSTEM_INSTRUCTION,
  PRACTICE_SYSTEM_INSTRUCTION,
  PRIMARY_MODEL,
  TUTOR_SYSTEM_INSTRUCTION,
} from "../shared/prompts";
import type { AnalysisMode, ConversationMessage, FlowchartEdge, FlowchartNode } from "../shared/types";

const PRIMARY_TIMEOUT_MS = 25_000;
const FALLBACK_TIMEOUT_MS = 35_000;

const analysisSchema = Schema.object({
  properties: {
    extractedCode: Schema.string(),
    summary: Schema.string(),
    issues: Schema.array({ items: Schema.string() }),
    suggestions: Schema.array({ items: Schema.string() }),
    convertedCode: Schema.string(),
    complexity: Schema.string(),
  },
  optionalProperties: ["convertedCode"],
});

const debugSchema = Schema.object({
  properties: {
    rootCause: Schema.string(),
    steps: Schema.array({ items: Schema.string() }),
    fixedCode: Schema.string(),
  },
});

const flowchartSchema = Schema.object({
  properties: {
    title: Schema.string(),
    nodes: Schema.array({
      items: Schema.object({
        properties: {
          id: Schema.string(),
          label: Schema.string(),
          type: Schema.enumString({ enum: ["start", "process", "decision", "io", "end"] }),
        },
      }),
    }),
    edges: Schema.array({
      items: Schema.object({
        properties: {
          from: Schema.string(),
          to: Schema.string(),
          label: Schema.string(),
        },
        optionalProperties: ["label"],
      }),
    }),
  },
});

const practiceEvalSchema = Schema.object({
  properties: {
    feedback: Schema.string(),
    score: Schema.integer(),
  },
});

function createJsonModel(modelName: string, systemInstruction: string, schema: ReturnType<typeof Schema.object>): GenerativeModel {
  return getGenerativeModel(ai, {
    model: modelName,
    systemInstruction,
    generationConfig: {
      responseMimeType: "application/json",
      responseSchema: schema,
      maxOutputTokens: 4096,
    },
  });
}

function withTimeout<T>(promise: Promise<T>, ms: number): Promise<T> {
  return new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error(`Timeout after ${ms}ms`)), ms);
    promise.then(
      (val) => {
        clearTimeout(timer);
        resolve(val);
      },
      (err) => {
        clearTimeout(timer);
        reject(err);
      }
    );
  });
}

function isTransient(err: unknown): boolean {
  const msg = String(err instanceof Error ? err.message : err).toLowerCase();
  if (msg.includes("app check") || /\b(400|401|403)\b/.test(msg)) return false;
  return /\b(429|503|504)\b/.test(msg) || /timeout|overloaded|unavailable|quota|rate limit/.test(msg);
}

async function runWithFallback<T>(
  factory: (modelName: string) => GenerativeModel,
  run: (model: GenerativeModel, modelName: string) => Promise<T>
): Promise<T> {
  try {
    return await withTimeout(run(factory(PRIMARY_MODEL), PRIMARY_MODEL), PRIMARY_TIMEOUT_MS);
  } catch (err) {
    if (!isTransient(err)) throw err;
    console.warn("Primary model hit transient error, falling back:", err);
  }
  return withTimeout(run(factory(FALLBACK_MODEL), FALLBACK_MODEL), FALLBACK_TIMEOUT_MS);
}

async function fileToBase64(file: File): Promise<{ mimeType: string; data: string }> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const res = String(reader.result);
      const base64 = res.split(",")[1] || "";
      resolve({ mimeType: file.type || "image/png", data: base64 });
    };
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(file);
  });
}

export async function runWebAnalysis(
  mode: AnalysisMode,
  sourceLanguage: string,
  targetLanguage: string | null,
  code: string,
  screenshot?: File | null
) {
  const taskDirective =
    mode === "explain"
      ? `Explain the following ${sourceLanguage} code clearly.`
      : mode === "convert"
      ? `Convert this ${sourceLanguage} code to idiomatic ${targetLanguage || "Python"} in convertedCode.`
      : mode === "screenshot"
      ? `Extract the code from this IDE screenshot (${sourceLanguage}), explain it, and flag issues.`
      : `Perform a thorough code review and static analysis of this ${sourceLanguage} code.`;

  const inlinePart = screenshot ? { inlineData: await fileToBase64(screenshot) } : null;

  return runWithFallback(
    (name) => createJsonModel(name, ANALYSIS_SYSTEM_INSTRUCTION, analysisSchema),
    async (model, modelUsed) => {
      const parts = inlinePart ? [inlinePart, taskDirective] : [`${taskDirective}\n\nCode:\n${code}`];
      const result = await model.generateContent(parts);
      const text = result.response.text();
      if (!text.trim()) throw new Error("AI returned empty JSON.");
      const parsed = JSON.parse(text);
      if (!parsed.summary) throw new Error("Analysis response missing summary.");
      return {
        extractedCode: String(parsed.extractedCode || code).slice(0, 50000),
        summary: String(parsed.summary).slice(0, 8000),
        issues: Array.isArray(parsed.issues) ? parsed.issues.map(String).slice(0, 30) : [],
        suggestions: Array.isArray(parsed.suggestions) ? parsed.suggestions.map(String).slice(0, 30) : [],
        convertedCode: parsed.convertedCode ? String(parsed.convertedCode).slice(0, 50000) : null,
        complexity: String(parsed.complexity || "Not specified").slice(0, 200),
        modelUsed,
      };
    }
  );
}

export async function runWebDebug(language: string, code: string, errorMessage: string) {
  return runWithFallback(
    (name) => createJsonModel(name, DEBUG_SYSTEM_INSTRUCTION, debugSchema),
    async (model, modelUsed) => {
      const result = await model.generateContent(
        `Debug this ${language} code.\nError:\n${errorMessage || "Unexpected behavior"}\n\nCode:\n${code}`
      );
      const parsed = JSON.parse(result.response.text());
      if (!parsed.rootCause) throw new Error("Debug response missing rootCause.");
      return {
        rootCause: String(parsed.rootCause).slice(0, 6000),
        steps: Array.isArray(parsed.steps) ? parsed.steps.map(String).slice(0, 25) : [],
        fixedCode: String(parsed.fixedCode || "").slice(0, 50000),
        modelUsed,
      };
    }
  );
}

export async function runWebFlowchart(language: string, code: string) {
  return runWithFallback(
    (name) => createJsonModel(name, FLOWCHART_SYSTEM_INSTRUCTION, flowchartSchema),
    async (model, modelUsed) => {
      const result = await model.generateContent(
        `Generate a clean directed control-flow flowchart for this ${language} code:\n\n${code}`
      );
      const parsed = JSON.parse(result.response.text());
      const allowed = new Set(["start", "process", "decision", "io", "end"]);
      const nodes: FlowchartNode[] = (Array.isArray(parsed.nodes) ? parsed.nodes : [])
        .slice(0, 40)
        .filter((n: FlowchartNode) => n && n.id && n.label)
        .map((n: FlowchartNode) => ({
          id: String(n.id).slice(0, 32),
          label: String(n.label).slice(0, 100),
          type: allowed.has(n.type) ? n.type : "process",
        }));
      if (nodes.length === 0) throw new Error("Flowchart contained zero valid nodes.");
      const ids = new Set(nodes.map((n) => n.id));
      const edges: FlowchartEdge[] = (Array.isArray(parsed.edges) ? parsed.edges : [])
        .slice(0, 80)
        .filter((e: FlowchartEdge) => ids.has(e.from) && ids.has(e.to))
        .map((e: FlowchartEdge) => ({
          from: String(e.from),
          to: String(e.to),
          label: String(e.label || "").slice(0, 40),
        }));
      return {
        title: String(parsed.title || "Code Flowchart").slice(0, 120),
        nodes,
        edges,
        modelUsed,
      };
    }
  );
}

export async function sendWebTutorMessage(
  history: ConversationMessage[],
  userMessage: string,
  onPartial?: (text: string) => void
): Promise<{ reply: string; modelUsed: string }> {
  return runWithFallback(
    (name) => getGenerativeModel(ai, { model: name, systemInstruction: TUTOR_SYSTEM_INSTRUCTION }),
    async (model, modelUsed) => {
      const chat = model.startChat({
        history: history.slice(-20).map((m) => ({
          role: m.role === "model" ? "model" : "user",
          parts: [{ text: m.content }],
        })),
      });
      const stream = await chat.sendMessageStream(userMessage);
      let buffer = "";
      for await (const chunk of stream.stream) {
        const delta = chunk.text();
        if (delta) {
          buffer += delta;
          onPartial?.(buffer);
        }
      }
      if (!buffer.trim()) throw new Error("AI Tutor returned empty reply.");
      return { reply: buffer.trim(), modelUsed };
    }
  );
}

export async function generateWebPracticePrompt(topic: string, language: string, difficulty: string) {
  return runWithFallback(
    (name) => getGenerativeModel(ai, { model: name, systemInstruction: PRACTICE_SYSTEM_INSTRUCTION }),
    async (model) => {
      const res = await model.generateContent(
        `Create one concise ${difficulty}-level coding challenge in ${language} about '${topic}'. Keep it under 220 words.`
      );
      return res.response.text().trim().slice(0, 4000);
    }
  );
}

export async function evaluateWebPracticeSolution(language: string, prompt: string, solution: string) {
  return runWithFallback(
    (name) => createJsonModel(name, PRACTICE_SYSTEM_INSTRUCTION, practiceEvalSchema),
    async (model) => {
      const res = await model.generateContent(
        `Challenge (${language}):\n${prompt}\n\nUser Solution:\n${solution}\n\nGrade strictly from 0 to 100.`
      );
      const parsed = JSON.parse(res.response.text());
      return {
        feedback: String(parsed.feedback || "No feedback returned.").slice(0, 8000),
        score: Math.max(0, Math.min(100, Math.round(Number(parsed.score || 0)))),
      };
    }
  );
}
