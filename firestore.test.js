const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "parent_alice_123";
const BOB_UID = "parent_bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated users cannot read or write any family sync path", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("children").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      paiParentApproved: false,
      activeChildId: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, read, and partially update household settings; rejects ghost fields & future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ummu Zaid",
      paiParentApproved: false,
      activeChildId: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update preserves immutable createdAt & userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      paiParentApproved: true,
      activeChildId: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      paiParentApproved: false,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can sync child profiles, topic progress, and skill mastery matching Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // 1. Child profile create, list, partial update
  const childRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("children")
    .doc("child_1");

  await assertSucceeds(
    childRef.set({
      userId: ALICE_UID,
      localId: 1,
      name: "Zaid",
      selectedKelas: 2,
      avatarColor: "mint",
      totalStars: 12,
      totalStickers: 4,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("children").get()
  );
  await assertSucceeds(
    childRef.update({
      totalStars: 15,
      totalStickers: 5,
      arabicEnabled: true,
      schoolType: "swasta_islam",
      updatedAt: updated,
    })
  );
  await assertFails(
    childRef.update({
      schoolType: "invalid_track",
      updatedAt: updated,
    })
  );

  // Reject invalid avatarColor or extra @DocumentId 'id' field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("children")
      .doc("child_2")
      .set({
        id: "child_2",
        userId: ALICE_UID,
        localId: 2,
        name: "Aisyah",
        selectedKelas: 1,
        avatarColor: "mint",
        totalStars: 0,
        totalStickers: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // 2. Topic progress create (optional stickerTitle omitted or string), list, update
  const progressRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("progress")
    .doc("c1_mat_a_bil_1");

  await assertSucceeds(
    progressRef.set({
      userId: ALICE_UID,
      childId: 1,
      topicId: "mat_a_bil_1",
      subject: "matematika",
      fase: "A",
      elementId: "bilangan",
      bestScore: 5,
      totalQuestions: 5,
      starsEarned: 3,
      completedCount: 1,
      stickerTitle: "Masjid Istiqlal",
      lastPlayedAt: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").get()
  );
  await assertSucceeds(
    progressRef.update({
      completedCount: 2,
      lastPlayedAt: Date.now(),
      updatedAt: updated,
    })
  );

  // 3. Skill mastery create, list, update
  const masteryRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("mastery")
    .doc("c1_skill_add_10");

  await assertSucceeds(
    masteryRef.set({
      userId: ALICE_UID,
      childId: 1,
      skillId: "skill_add_10",
      subject: "matematika",
      fase: "A",
      totalAttempts: 5,
      correctAttempts: 5,
      masteryPercent: 100,
      lastPracticedAt: Date.now(),
      reviewBox: 2,
      nextReviewAt: Date.now() + 86400000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mastery").get()
  );
  await assertSucceeds(
    masteryRef.update({
      totalAttempts: 6,
      correctAttempts: 6,
      reviewBox: 3,
      updatedAt: updated,
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, or write Alice's family data", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("children")
      .doc("child_1")
      .set({
        userId: ALICE_UID,
        localId: 1,
        name: "Zaid",
        selectedKelas: 2,
        avatarColor: "mint",
        totalStars: 12,
        totalStickers: 4,
        createdAt: created,
        updatedAt: created,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("children").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("children")
      .doc("child_1")
      .update({ name: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Per-child random cloud key (up to 1000000) is valid in household, child, progress and mastery docs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const key = 1000000;
  const user = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    user.set({
      userId: ALICE_UID,
      paiParentApproved: false,
      activeChildId: key,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    user.collection("children").doc(`child_${key}`).set({
      userId: ALICE_UID,
      localId: key,
      name: "Budi",
      selectedKelas: 3,
      avatarColor: "sky",
      totalStars: 5,
      totalStickers: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    user.collection("progress").doc(`c${key}_topic_1`).set({
      userId: ALICE_UID,
      childId: key,
      topicId: "topic_1",
      subject: "matematika",
      fase: "A",
      elementId: "bilangan",
      bestScore: 4,
      totalQuestions: 5,
      starsEarned: 2,
      completedCount: 1,
      lastPlayedAt: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    user.collection("mastery").doc(`c${key}_skill_1`).set({
      userId: ALICE_UID,
      childId: key,
      skillId: "skill_1",
      subject: "matematika",
      fase: "A",
      totalAttempts: 5,
      correctAttempts: 4,
      masteryPercent: 80,
      lastPracticedAt: 1700000000000,
      reviewBox: 1,
      nextReviewAt: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  // One above the rules' upper bound is rejected.
  await assertFails(
    user.collection("children").doc("child_1000001").set({
      userId: ALICE_UID,
      localId: 1000001,
      name: "Over",
      selectedKelas: 1,
      avatarColor: "mint",
      totalStars: 0,
      totalStickers: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Child doc accepts a bool arabicEnabled and rejects a non-bool", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t = new Date(Date.now() - 5000);
  const child = (id, extra) =>
    aliceDb.collection("users").doc(ALICE_UID).collection("children").doc(id).set({
      userId: ALICE_UID,
      localId: 1,
      name: "Zaid",
      selectedKelas: 2,
      avatarColor: "mint",
      totalStars: 0,
      totalStickers: 0,
      createdAt: t,
      updatedAt: t,
      ...extra,
    });

  await assertSucceeds(child("child_ar_ok", { arabicEnabled: true }));
  await assertFails(child("child_ar_bad", { arabicEnabled: "yes" }));
  await assertFails(child("child_ar_bad2", { arabicEnabled: 1 }));
});
