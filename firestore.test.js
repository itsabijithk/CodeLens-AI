const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated requests are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("projects").get());
  await assertFails(db.collection("analyses").get());
  await assertFails(db.collection("debug_sessions").get());
  await assertFails(db.collection("flowcharts").get());
  await assertFails(db.collection("practice_sessions").get());
  await assertFails(db.collection("conversations").get());
  await assertFails(db.collection("usage").get());
});

test("User profile lifecycle, quota lock, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Dev",
      email: "alice@example.com",
      preferredLanguage: "Kotlin",
      skillLevel: "intermediate",
      themeMode: "dark",
      dailyQuotaLimit: 50,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Update settings succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Engineer",
      preferredLanguage: "TypeScript",
      updatedAt: pastDate(1000),
    })
  );

  // Cannot escalate quota limit
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyQuotaLimit: 500,
      updatedAt: pastDate(500),
    })
  );

  // Cannot inject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijack",
      updatedAt: pastDate(500),
    })
  );
});

test("Projects CRUD, filtered list query, and future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Sort Engine",
      description: "Kotlin merge sort visualizer",
      language: "Kotlin",
      codeSnippet: "fun sort(list: List<Int>) = list.sorted()",
      tags: ["algorithms", "kotlin"],
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query matching Kotlin/Web repositories succeeds
  await assertSucceeds(
    aliceDb.collection("projects").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered list fails
  await assertFails(aliceDb.collection("projects").get());

  // Cross-user read denied
  await assertFails(bobDb.collection("projects").doc("proj_1").get());

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("projects").doc("proj_future").set({
      userId: ALICE_UID,
      title: "Future",
      description: "",
      language: "Python",
      codeSnippet: "pass",
      tags: [],
      archived: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Analyses, Debug Sessions, Flowcharts, and Practice terminal locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Core",
      description: "",
      language: "TypeScript",
      codeSnippet: "const x = 1;",
      tags: [],
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Analysis create succeeds & update denied (immutable history)
  await assertSucceeds(
    aliceDb.collection("analyses").doc("ana_1").set({
      userId: ALICE_UID,
      projectId: "proj_1",
      mode: "analyze",
      sourceLanguage: "TypeScript",
      inputCode: "const x = 1;",
      summary: "Simple constant declaration.",
      issues: [],
      suggestions: ["Use descriptive naming."],
      complexity: "O(1) time / O(1) space",
      modelUsed: "gemini-4-hydrogen",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("analyses").doc("ana_1").update({ summary: "Edited" })
  );

  // Debug session can resolve once, then locks
  await assertSucceeds(
    aliceDb.collection("debug_sessions").doc("dbg_1").set({
      userId: ALICE_UID,
      language: "Kotlin",
      code: "val x: String? = null; x!!.length",
      errorMessage: "NullPointerException",
      rootCause: "Force unwrap on null.",
      steps: ["Use safe call ?.length"],
      fixedCode: "val len = x?.length ?: 0",
      status: "open",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("debug_sessions").doc("dbg_1").update({
      status: "resolved",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("debug_sessions").doc("dbg_1").update({
      status: "open",
      updatedAt: pastDate(500),
    })
  );

  // Flowchart create succeeds
  await assertSucceeds(
    aliceDb.collection("flowcharts").doc("fc_1").set({
      userId: ALICE_UID,
      title: "Login Flow",
      language: "Kotlin",
      sourceCode: "if (ok) home() else error()",
      nodes: [
        { id: "n1", label: "Start", type: "start" },
        { id: "n2", label: "Valid?", type: "decision" },
      ],
      edges: [{ from: "n1", to: "n2", label: "" }],
      createdAt: ts,
    })
  );

  // Practice session completion locks record
  await assertSucceeds(
    aliceDb.collection("practice_sessions").doc("prac_1").set({
      userId: ALICE_UID,
      topic: "Arrays",
      language: "Python",
      difficulty: "easy",
      prompt: "Reverse a list in place.",
      userSolution: "",
      feedback: "",
      score: 0,
      status: "in_progress",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("practice_sessions").doc("prac_1").update({
      userSolution: "arr.reverse()",
      feedback: "Clean O(n) solution.",
      score: 95,
      status: "completed",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("practice_sessions").doc("prac_1").update({
      score: 100,
      updatedAt: pastDate(500),
    })
  );
});

test("Conversations, denormalized messages, and daily usage monotonic counter", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Coroutines Help",
      topic: "Kotlin Coroutines",
      messageCount: 1,
      lastMessagePreview: "How does StateFlow work?",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      content: "How does StateFlow work?",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages")
      .where("userId", "==", ALICE_UID)
      .get()
  );

  // Bob cannot inject message into Alice's conversation
  await assertFails(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_bad").set({
      userId: BOB_UID,
      role: "user",
      content: "Hijack",
      createdAt: ts,
    })
  );

  // Usage counter must match {uid}_{dateKey}, be readable before creation by owner only, and never decrement
  const usageId = `${ALICE_UID}_2026-12-29`;
  await assertSucceeds(aliceDb.collection("usage").doc(usageId).get());
  await assertFails(bobDb.collection("usage").doc(usageId).get());

  await assertSucceeds(
    aliceDb.collection("usage").doc(usageId).set({
      userId: ALICE_UID,
      dateKey: "2026-12-29",
      requestCount: 1,
      analysisCount: 1,
      debugCount: 0,
      flowchartCount: 0,
      tutorCount: 0,
      screenshotCount: 0,
      dailyLimit: 50,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("usage").doc(usageId).update({
      requestCount: 2,
      tutorCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(
    aliceDb.collection("usage").doc(usageId).update({
      requestCount: 0,
      updatedAt: pastDate(500),
    })
  );
});
