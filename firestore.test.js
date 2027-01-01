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

test("Users can delete only their own profile doc (self-service account deletion)", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Cross-user delete must fail
  await assertFails(bob.collection("users").doc(ALICE_UID).delete());

  // Self delete must succeed
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).delete());
});

test("sms_logs and sms_templates are strictly admin-only", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const verifiedAdmin = testEnv
    .authenticatedContext(ADMIN_UID, { email: "shaibu5278@gmail.com", email_verified: true })
    .firestore();
  const now = Date.now() - 1000;

  const logPayload = {
    id: "sms_log_1",
    recipientCount: 12,
    recipientsPreview: "All Active Users",
    senderId: "NDCQuizApp",
    messageType: "BROADCAST",
    messagePreview: "Quiz reminder tonight at 7pm.",
    status: "SENT",
    providerMessage: "Successfully sent",
    sentByUid: ADMIN_UID,
    sentByName: "Super Admin",
    scheduledAt: "",
    timestamp: now,
  };

  const templatePayload = {
    id: "tpl_1",
    name: "Quiz Reminder",
    category: "REMINDER",
    body: "Join tonight's NDC Quiz challenge!",
    updatedAt: now,
  };

  // Standard user cannot read or write SMS logs or templates
  await assertFails(alice.collection("sms_logs").doc("sms_log_1").set(logPayload));
  await assertFails(alice.collection("sms_logs").get());
  await assertFails(alice.collection("sms_templates").doc("tpl_1").set(templatePayload));
  await assertFails(alice.collection("sms_templates").get());

  // Verified admin can manage SMS logs and templates
  await assertSucceeds(verifiedAdmin.collection("sms_logs").doc("sms_log_1").set(logPayload));
  await assertSucceeds(verifiedAdmin.collection("sms_logs").get());
  await assertSucceeds(verifiedAdmin.collection("sms_templates").doc("tpl_1").set(templatePayload));
  await assertSucceeds(verifiedAdmin.collection("sms_templates").get());
  await assertSucceeds(verifiedAdmin.collection("sms_templates").doc("tpl_1").delete());

  // Logs must reject invalid status values
  await assertFails(verifiedAdmin.collection("sms_logs").doc("sms_log_bad").set({
    ...logPayload,
    id: "sms_log_bad",
    status: "UNKNOWN_STATUS",
  }));
});

test("app_settings/banner_carousel is readable by signed-in users and writable only by admins with valid timer bounds", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const verifiedAdmin = testEnv
    .authenticatedContext(ADMIN_UID, { email: "shaibu5278@gmail.com", email_verified: true })
    .firestore();
  const now = Date.now() - 1000;

  // Unauthenticated cannot read or write
  await assertFails(unauth.collection("app_settings").doc("banner_carousel").get());

  // Regular user cannot write
  await assertFails(alice.collection("app_settings").doc("banner_carousel").set({
    intervalSeconds: 5,
    updatedAt: now,
  }));

  // Admin rejects invalid bounds (e.g. 1s or 120s)
  await assertFails(verifiedAdmin.collection("app_settings").doc("banner_carousel").set({
    intervalSeconds: 1,
    updatedAt: now,
  }));
  await assertFails(verifiedAdmin.collection("app_settings").doc("banner_carousel").set({
    intervalSeconds: 120,
    updatedAt: now,
  }));

  // Admin can save valid timer (e.g. 8s or 0 for Off)
  await assertSucceeds(verifiedAdmin.collection("app_settings").doc("banner_carousel").set({
    intervalSeconds: 8,
    updatedAt: now,
  }));
  await assertSucceeds(verifiedAdmin.collection("app_settings").doc("banner_carousel").update({
    intervalSeconds: 0,
    updatedAt: now + 500,
  }));

  // Signed-in user can read the single doc, but cannot list or delete
  await assertSucceeds(alice.collection("app_settings").doc("banner_carousel").get());
  await assertFails(alice.collection("app_settings").get());
  await assertFails(verifiedAdmin.collection("app_settings").doc("banner_carousel").delete());
});

test("challenges, challenge_entries, and challenge_winners enforce zero-trust rules", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const verifiedAdmin = testEnv
    .authenticatedContext(ADMIN_UID, { email: "shaibu5278@gmail.com", email_verified: true })
    .firestore();
  const now = Date.now() - 1000;

  const challengePayload = {
    id: "chg_test_1",
    title: "Weekly Regional Clash",
    description: "Score high for your region.",
    gameType: "CONSTITUENCY_CLASH",
    prizeText: "GHc 500 + Badge",
    sponsorName: "Party Youth",
    startTimeMillis: now,
    endTimeMillis: now + 86400000,
    durationSeconds: 90,
    maxAttempts: 3,
    quizId: "",
    timelineItems: [],
    active: true,
    finalized: false,
    createdBy: ADMIN_UID,
    createdAt: now,
  };

  // Non-admin cannot create challenge
  await assertFails(alice.collection("challenges").doc("chg_test_1").set(challengePayload));

  // Admin can create and users can read
  await assertSucceeds(verifiedAdmin.collection("challenges").doc("chg_test_1").set(challengePayload));
  await assertSucceeds(alice.collection("challenges").get());

  // Entry creation requires matching userId == auth.uid
  const aliceEntry = {
    id: "ent_alice_1",
    challengeId: "chg_test_1",
    userId: ALICE_UID,
    userFullName: "Ama Mensah",
    region: "Greater Accra",
    constituency: "Ayawaso West",
    gameType: "CONSTITUENCY_CLASH",
    score: 850,
    correctCount: 7,
    totalItems: 8,
    maxStreak: 5,
    timeUsedSeconds: 65,
    submittedAt: now + 500,
  };
  await assertFails(bob.collection("challenge_entries").doc("ent_spoof").set({ ...aliceEntry, id: "ent_spoof" }));
  await assertSucceeds(alice.collection("challenge_entries").doc("ent_alice_1").set(aliceEntry));
  await assertSucceeds(bob.collection("challenge_entries").get());

  // Players cannot tamper with or delete entries after submission
  await assertFails(alice.collection("challenge_entries").doc("ent_alice_1").update({ score: 99999 }));
  await assertFails(alice.collection("challenge_entries").doc("ent_alice_1").delete());

  // Only admins can publish Hall of Fame winners
  const winnerPayload = {
    id: "chg_test_1_rank_1",
    challengeId: "chg_test_1",
    challengeTitle: "Weekly Regional Clash",
    gameType: "CONSTITUENCY_CLASH",
    rank: 1,
    userId: ALICE_UID,
    userFullName: "Ama Mensah",
    region: "Greater Accra",
    constituency: "Ayawaso West",
    score: 850,
    prizeText: "GHc 500 + Badge",
    awardedAt: now + 1000,
    announcedBy: "Super Admin",
  };
  await assertFails(alice.collection("challenge_winners").doc("chg_test_1_rank_1").set(winnerPayload));
  await assertSucceeds(verifiedAdmin.collection("challenge_winners").doc("chg_test_1_rank_1").set(winnerPayload));
  await assertSucceeds(bob.collection("challenge_winners").get());
});



