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

function validWorkspacePayload(uid, ts) {
  return {
    userId: uid,
    botMode: "llm",
    liveGeminiEnabled: false,
    systemPrompt: "You are a clear, friendly AI assistant.",
    personaIndex: 0,
    temperature: 0.4,
    topP: 0.9,
    frequencyPenalty: 0.0,
    presencePenalty: 0.0,
    searchMethod: "embeddings",
    kbNotes: "Hours: Open Monday-Saturday 7:00 AM to 6:00 PM.",
    notesPresetIndex: 0,
    calcToolEnabled: true,
    clockToolEnabled: true,
    completedModules: ["m1"],
    evalScore: 4,
    quizAnswers: [1, 0, -1, -1, -1, -1],
    createdAt: ts,
    updatedAt: ts,
  };
}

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workspace").doc("config").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workspace").doc("config").set(validWorkspacePayload(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("custom_rules").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("kb_sources").get());
});

test("WorkspaceConfig: owner create, partial update, bounds & immutability enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const configRef = aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("config");

  await assertSucceeds(configRef.set(validWorkspacePayload(ALICE_UID, created)));
  await assertSucceeds(configRef.get());

  // Valid partial update of LLM generation parameters (topP, frequencyPenalty, presencePenalty)
  await assertSucceeds(configRef.update({
    temperature: 0.7,
    topP: 0.85,
    frequencyPenalty: 0.5,
    presencePenalty: -0.3,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject out-of-range topP (> 1.0)
  await assertFails(configRef.update({
    topP: 1.5,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject out-of-range frequencyPenalty (> 2.0)
  await assertFails(configRef.update({
    frequencyPenalty: 2.5,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject immutable createdAt mutation
  await assertFails(configRef.update({
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject shadow ghost field
  await assertFails(configRef.update({
    isAdmin: true,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject future timestamp
  await assertFails(configRef.update({
    temperature: 0.2,
    updatedAt: new Date(Date.now() + 60000),
  }));
});

test("CustomRule: owner CRUD works; cross-user & malformed payloads rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const ruleRef = aliceDb.collection("users").doc(ALICE_UID).collection("custom_rules").doc("rule_price");

  await assertSucceeds(ruleRef.set({
    userId: ALICE_UID,
    keywords: ["price", "cost"],
    reply: "Lattes start at $4.50!",
    createdAt: ts,
    updatedAt: ts,
  }));

  // List own rules succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("custom_rules").get());

  // Cross-user read/list/delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("custom_rules").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("custom_rules").doc("rule_price").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("custom_rules").doc("rule_price").delete());

  // Reject `@DocumentId` 'id' field leakage in payload
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("custom_rules").doc("rule_bad").set({
    id: "rule_bad",
    userId: ALICE_UID,
    keywords: ["test"],
    reply: "Bad payload",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Owner delete succeeds
  await assertSucceeds(ruleRef.delete());
});

test("KnowledgeSource: TXT/PDF/DOCX/URL create, toggle enabled, and invalid sourceType rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const srcRef = aliceDb.collection("users").doc(ALICE_UID).collection("kb_sources").doc("src_pdf_1");

  await assertSucceeds(srcRef.set({
    userId: ALICE_UID,
    title: "Handbook.pdf",
    sourceType: "PDF",
    origin: "Handbook.pdf",
    extractedContent: "Office hours are 9 AM to 5 PM.\nParking is free in Lot B.",
    lineCount: 2,
    enabled: true,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Partial update toggling enabled state
  await assertSucceeds(srcRef.update({
    enabled: false,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Owner list succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("kb_sources").get());

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("kb_sources").get());

  // Invalid sourceType rejected
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("kb_sources").doc("src_bad").set({
    userId: ALICE_UID,
    title: "Malware.exe",
    sourceType: "EXE",
    origin: "Malware.exe",
    extractedContent: "bad",
    lineCount: 1,
    enabled: true,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Owner delete succeeds
  await assertSucceeds(srcRef.delete());
});
