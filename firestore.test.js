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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write profiles, notes, or quiz attempts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("quiz_attempts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      stage: "THANAWIYA_2026",
      grade: 3,
      branch: "SCIENTIFIC_MATH",
      preferredLanguage: "AR",
      streakDays: 0,
      totalXp: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("UserStudyProfile: owner create, partial update, cross-user denial, and ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Taha",
      stage: "THANAWIYA_2026",
      grade: 3,
      branch: "SCIENTIFIC_MATH",
      preferredLanguage: "AR",
      streakDays: 1,
      totalXp: 50,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      stage: "PREPARATORY",
      grade: 3,
      branch: "GENERAL",
      totalXp: 120,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      totalXp: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      stage: "THANAWIYA_2026",
      grade: 3,
      branch: "LITERARY",
      preferredLanguage: "EN",
      streakDays: 0,
      totalXp: 0,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      stage: "THANAWIYA_2026",
      grade: 3,
      branch: "LITERARY",
      preferredLanguage: "EN",
      streakDays: 0,
      totalXp: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("SavedStudyNote: owner CRUD, optional visualSceneJson omission, and @DocumentId rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create without optional visualSceneJson (Kotlin .filterValues { it != null })
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      subjectId: "math_thanawiya_3",
      subjectName: "Mathematics",
      stage: "THANAWIYA_2026",
      grade: 3,
      topicTitle: "Derivatives & Tangents",
      explanationMarkdown: "Step 1: Find f'(x)...",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection succeeds even when queried directly under users/{uid}/notes
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );

  // Partial update adding visualSceneJson succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      visualSceneJson: '{"sceneType":"GRAPH","sceneTitle":"f(x)=x^2"}',
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject storing `id` field when @DocumentId is used
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_2").set({
      id: "note_2",
      userId: ALICE_UID,
      subjectId: "physics_thanawiya_3",
      subjectName: "Physics",
      stage: "THANAWIYA_2026",
      grade: 3,
      topicTitle: "Ohm's Law",
      explanationMarkdown: "V = I * R",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete());
});

test("QuizAttempt: owner create, immutable update rejection, invalid score bounds rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_attempts").doc("attempt_1").set({
      userId: ALICE_UID,
      subjectId: "chemistry_thanawiya_3",
      subjectName: "Chemistry",
      topicTitle: "Transition Elements",
      score: 4,
      totalQuestions: 5,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_attempts").get()
  );

  // Immutable: updates rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_attempts").doc("attempt_1").update({
      score: 5,
    })
  );

  // Score exceeding totalQuestions rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_attempts").doc("attempt_2").set({
      userId: ALICE_UID,
      subjectId: "chemistry_thanawiya_3",
      subjectName: "Chemistry",
      topicTitle: "Organic Chemistry",
      score: 6,
      totalQuestions: 5,
      createdAt: now,
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quiz_attempts").get());
});
