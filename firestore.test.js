const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(id, overrides = {}) {
  const now = Date.now() - 1000;
  return {
    id,
    fullName: "Ama Mensah",
    phoneNumber: "0240000000",
    email: "ama@example.com",
    region: "Greater Accra",
    constituency: "Ayawaso West",
    role: "User",
    status: "Active",
    profilePhoto: "",
    passwordHash: "",
    languagePreference: "English",
    createdAt: now,
    updatedAt: now,
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("quizzes").get());
  await assertFails(unauth.collection("leaderboard").get());
  await assertFails(unauth.collection("attempts").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
});

test("User self-registration enforces User role and Active status; blocks role escalation and cross-user reads", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());

  // Cross-user PII read blocked
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());

  // Role escalation on create blocked
  await assertFails(bob.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { role: "Super Admin" })));

  // Role escalation on update blocked
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ role: "Admin", updatedAt: Date.now() }));

  // Legitimate profile update allowed
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({ fullName: "Ama K. Mensah", updatedAt: Date.now() }));
});

test("Verified bootstrapped admin email can manage catalog and read users", async () => {
  const unverified = testEnv
    .authenticatedContext(ADMIN_UID, { email: "shaibu5278@gmail.com", email_verified: false })
    .firestore();
  const verifiedAdmin = testEnv
    .authenticatedContext(ADMIN_UID, { email: "shaibu5278@gmail.com", email_verified: true })
    .firestore();

  // Spoofed unverified email rejected
  await assertFails(unverified.collection("categories").doc("cat_1").set({
    id: "cat_1",
    categoryName: "History",
    categoryImage: "",
    description: "NDC History",
  }));

  // Verified admin allowed
  await assertSucceeds(verifiedAdmin.collection("categories").doc("cat_1").set({
    id: "cat_1",
    categoryName: "History",
    categoryImage: "",
    description: "NDC History",
  }));
  await assertSucceeds(verifiedAdmin.collection("users").get());
});

test("Attempts are isolated to owner UID and validated on create", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = Date.now() - 1000;

  await assertSucceeds(alice.collection("attempts").doc("att_1").set({
    id: "att_1",
    userId: ALICE_UID,
    quizId: "quiz_1",
    score: 8,
    completionTimeSeconds: 120,
    startedAt: now - 120000,
    submittedAt: now,
  }));

  // Owner filtered query succeeds; unfiltered query fails
  await assertSucceeds(alice.collection("attempts").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collection("attempts").get());
  await assertFails(bob.collection("attempts").doc("att_1").get());
  await assertFails(bob.collection("attempts").doc("att_2").set({
    id: "att_2",
    userId: ALICE_UID,
    quizId: "quiz_1",
    score: 10,
    completionTimeSeconds: 10,
    startedAt: now - 10000,
    submittedAt: now,
  }));
});

test("Leaderboard entries allow owner creation and signed-in reads, restrict deletes to admins", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("leaderboard").doc("lb_1").set({
    id: "lb_1",
    userId: ALICE_UID,
    userFullName: "Ama Mensah",
    quizId: "quiz_1",
    categoryId: "cat_1",
    score: 9,
    completionTimeSeconds: 95,
    ranking: 1,
    timePeriod: "Global",
    region: "Greater Accra",
    constituency: "Ayawaso West",
  }));

  await assertSucceeds(bob.collection("leaderboard").get());
  await assertFails(bob.collection("leaderboard").doc("lb_1").delete());
});
