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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    uid,
    email: "alice@example.com",
    displayName: "Alice Player",
    tokenBalance: 6,
    firstBoxFree: true,
    telegramHandle: "",
    telegramId: "",
    telegramLinked: false,
    referralCode: "QH-7492",
    invitesCount: 0,
    lastDailyClaimMs: 0,
    lastWeeklyClaimedWeekId: "",
    darkMode: false,
    language: "AR",
    completedBonusTaskIds: [],
    onboardingCompleted: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAccount(uid, ts) {
  return {
    userId: uid,
    email: "player1@gmail.com",
    displayName: "Main Account",
    tier: "GOLD",
    points: 120,
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validBoxState(uid, boxId, ts) {
  return {
    userId: uid,
    boxId,
    name: "Gossip Harbor",
    nameAr: "Gossip Harbor",
    packageName: "com.mergegames.gossipharbor",
    category: "Merge & Story",
    originalCost: 4,
    discountedCost: 2,
    popular: true,
    hot: true,
    colorStartHex: 0xff10b981,
    colorEndHex: 0xff047857,
    monogram: "GH",
    rewardPointsHint: 25,
    unlocked: true,
    rewardClaimed: false,
    customBox: false,
    completedTaskIds: ["gh_1"],
    customTaskTitles: [],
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("trackedAccounts").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("boxStates").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("weeklyLogs").get());
});

test("Owner can create and partially update UserProfile; rejects ghost fields, immutable createdAt & future timestamps", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  // Preferences update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      darkMode: true,
      language: "EN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Wallet update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      tokenBalance: 8,
      completedBonusTaskIds: ["task_add_profile"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on update
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      darkMode: false,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject listing /users root
  await assertFails(alice.collection("users").get());
});

test("Cross-user isolation: Bob cannot read or write Alice's profile or subcollections", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts));
    await db.collection("users").doc(ALICE_UID).collection("trackedAccounts").doc("acc_1").set(validAccount(ALICE_UID, ts));
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ darkMode: true, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("trackedAccounts").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("trackedAccounts").doc("acc_1").delete());
});

test("TrackedAccounts: valid CRUD & list; rejects @DocumentId 'id' field & invalid tier", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);
  const col = alice.collection("users").doc(ALICE_UID).collection("trackedAccounts");

  // Empty list allowed for owner
  await assertSucceeds(col.get());

  // Valid create (no `id` property)
  await assertSucceeds(col.doc("acc_1").set(validAccount(ALICE_UID, ts)));

  // Reject extra `id` field matching @DocumentId hazard
  await assertFails(
    col.doc("acc_2").set({
      id: "acc_2",
      ...validAccount(ALICE_UID, ts),
    })
  );

  // Reject invalid tier
  await assertFails(
    col.doc("acc_3").set({
      ...validAccount(ALICE_UID, ts),
      tier: "MYTHIC",
    })
  );

  // Valid active toggle update
  await assertSucceeds(
    col.doc("acc_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid delete
  await assertSucceeds(col.doc("acc_1").delete());
});

test("BoxStates, WeeklyLogs, RedeemedPromos & CustomPromos enforce bounds & immutability", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);
  const userDoc = alice.collection("users").doc(ALICE_UID);

  // BoxState create + task toggle + reward claim
  await assertSucceeds(userDoc.collection("boxStates").doc("gossip_harbor").set(validBoxState(ALICE_UID, "gossip_harbor", ts)));
  await assertSucceeds(userDoc.collection("boxStates").get());
  await assertSucceeds(
    userDoc.collection("boxStates").doc("gossip_harbor").update({
      completedTaskIds: ["gh_1", "gh_2"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    userDoc.collection("boxStates").doc("gossip_harbor").update({
      rewardClaimed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mismatched boxId rejected
  await assertFails(
    userDoc.collection("boxStates").doc("other_box").set(validBoxState(ALICE_UID, "wrong_id", ts))
  );

  // WeeklyLog create (immutable) & delete
  await assertSucceeds(
    userDoc.collection("weeklyLogs").doc("log_1").set({
      userId: ALICE_UID,
      accountEmail: "player1@gmail.com",
      tier: "GOLD",
      pointsWon: 50,
      weekId: "2026-W51",
      note: "Friday draw",
      createdAt: ts,
    })
  );
  await assertFails(
    userDoc.collection("weeklyLogs").doc("log_1").update({ pointsWon: 999 })
  );
  await assertSucceeds(userDoc.collection("weeklyLogs").get());
  await assertSucceeds(userDoc.collection("weeklyLogs").doc("log_1").delete());

  // Oversized note rejected
  await assertFails(
    userDoc.collection("weeklyLogs").doc("log_2").set({
      userId: ALICE_UID,
      accountEmail: "player1@gmail.com",
      tier: "GOLD",
      pointsWon: 50,
      weekId: "2026-W51",
      note: "x".repeat(305),
      createdAt: ts,
    })
  );

  // RedeemedPromo & CustomPromo
  await assertSucceeds(
    userDoc.collection("redeemedPromos").doc("WELCOME5").set({
      userId: ALICE_UID,
      code: "WELCOME5",
      tokenReward: 5,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    userDoc.collection("customPromos").doc("MYCODE10").set({
      userId: ALICE_UID,
      code: "MYCODE10",
      tokenReward: 10,
      createdAt: ts,
    })
  );
  await assertFails(
    userDoc.collection("customPromos").doc("MYCODE10").update({ tokenReward: 99 })
  );
});

test("BotBoxes shared catalog: signed-in users can read/list; unauthenticated & client writes are denied", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("botBoxes").doc("bot_game_1").set({
      boxId: "bot_game_1",
      name: "Bot Synced Game",
      nameAr: "لعبة البوت",
      packageName: "com.example.botgame",
      category: "Bot Sync",
      originalCost: 3,
      discountedCost: 2,
      popular: true,
      hot: true,
      colorStartHex: 0xff2563eb,
      colorEndHex: 0xff0ea5e9,
      monogram: "BG",
      rewardPointsHint: 25,
      taskTitles: ["Complete bot task 1"],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();

  // Signed-in user can get and list bot boxes
  await assertSucceeds(alice.collection("botBoxes").doc("bot_game_1").get());
  await assertSucceeds(alice.collection("botBoxes").get());

  // Unauthenticated cannot read or list bot boxes
  await assertFails(unauth.collection("botBoxes").doc("bot_game_1").get());
  await assertFails(unauth.collection("botBoxes").get());

  // Regular clients cannot forge/modify/delete bot catalog boxes
  await assertFails(
    alice.collection("botBoxes").doc("fake_box").set({
      boxId: "fake_box",
      name: "Fake",
      active: true,
    })
  );
  await assertFails(alice.collection("botBoxes").doc("bot_game_1").update({ name: "Hijacked" }));
  await assertFails(alice.collection("botBoxes").doc("bot_game_1").delete());
});
