const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_0";
const ADMIN_EMAIL = "shaikhumarsu2002@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    userId: uid,
    username: "RoyalePlayer",
    email: `${uid}@example.com`,
    avatarId: "crown_gold",
    level: 1,
    xp: 0,
    totalGames: 0,
    wins: 0,
    losses: 0,
    promotionalCoins: 250,
    verificationStatus: "EMAIL_VERIFIED",
    ageConfirmed: true,
    dailyCoinLimit: 2000,
    dailyTimeLimitMinutes: 120,
    selfExcludedUntilEpochMs: 0,
    lastDailyClaimDay: "",
    dailyStreak: 0,
    unlockedAchievements: [],
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validRoomPayload(hostUid, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    roomCode: "ROYALE99",
    hostUid,
    mode: "PRIVATE",
    privateRoom: true,
    maxPlayers: 4,
    status: "WAITING",
    memberUids: [hostUid],
    seatUids: [hostUid, "", "", ""],
    seatNames: ["Alice", "", "", ""],
    seatAvatars: ["crown_gold", "", "", ""],
    tokens: Array(16).fill(-1),
    currentTurnColor: "RED",
    turnPhase: "ROLL",
    lastDiceValue: 0,
    diceHash: "",
    consecutiveSixes: 0,
    turnSequence: 0,
    winnerColor: "",
    turnDeadlineEpochMs: Date.now() + 25000,
    createdAt: past,
    updatedAt: past,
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboards").where("publicProfile", "==", true).get());
  await assertFails(unauthDb.collection("game_rooms").where("privateRoom", "==", false).get());
  await assertFails(unauthDb.collection("jurisdiction_rules").where("active", "==", true).get());
});

test("User account creation, PII isolation, shadow-field & self-verify prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Valid create
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Reject shadow field / ghost key
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { isAdmin: true }))
  );

  // Reject self-verification on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { verificationStatus: "VERIFIED" }))
  );

  // Cross-user PII read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ promotionalCoins: 99999, updatedAt: new Date(Date.now() - 1000) }));

  // Owner partial update succeeds, immutable createdAt change denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "QueenAlice",
      promotionalCoins: 500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Owner cannot elevate themselves to VERIFIED
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Wallet transactions are immutable and owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").doc("tx_1").set({
      userId: ALICE_UID,
      idempotencyKey: "daily_2026_12_17",
      type: "DAILY_REWARD",
      amount: 150,
      balanceAfter: 400,
      currency: "PROMO_COINS",
      description: "Daily login streak day 1",
      createdAt: past,
    })
  );

  // Immutable: update and delete denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").doc("tx_1").update({ amount: 9999 })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").doc("tx_1").delete()
  );
  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").get()
  );
});

test("Leaderboards query alignment & public profile projection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboards").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "QueenAlice",
      avatarId: "crown_gold",
      level: 3,
      xp: 1200,
      wins: 5,
      totalGames: 8,
      dailyXp: 300,
      weeklyXp: 800,
      monthlyXp: 1200,
      publicProfile: true,
      updatedAt: past,
    })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(bobDb.collection("leaderboards").where("publicProfile", "==", true).get());
  await assertFails(bobDb.collection("leaderboards").get());
  // Bob cannot overwrite Alice's leaderboard entry
  await assertFails(bobDb.collection("leaderboards").doc(ALICE_UID).update({ xp: 0, updatedAt: past }));
});

test("Multiplayer game_rooms join, turnSequence enforcement, terminal lock & admin fair-play lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();

  await assertSucceeds(aliceDb.collection("game_rooms").doc("ROYALE99").set(validRoomPayload(ALICE_UID)));

  // Bob joins waiting room and transitions to ACTIVE
  await assertSucceeds(
    bobDb.collection("game_rooms").doc("ROYALE99").update({
      memberUids: [ALICE_UID, BOB_UID],
      seatUids: [ALICE_UID, "", BOB_UID, ""],
      seatNames: ["Alice", "", "Bob", ""],
      seatAvatars: ["crown_gold", "", "sapphire_knight", ""],
      status: "ACTIVE",
      currentTurnColor: "RED",
      turnDeadlineEpochMs: Date.now() + 25000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Turn sequence skip (0 -> 2) is rejected; monotonic (0 -> 1) succeeds
  await assertFails(
    aliceDb.collection("game_rooms").doc("ROYALE99").update({
      lastDiceValue: 6,
      diceHash: "sha256_abc",
      turnPhase: "MOVE",
      consecutiveSixes: 1,
      turnSequence: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("game_rooms").doc("ROYALE99").update({
      lastDiceValue: 6,
      diceHash: "sha256_abc",
      turnPhase: "MOVE",
      consecutiveSixes: 1,
      turnSequence: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Spoofed unverified email admin cannot read or mutate room
  await assertFails(spoofAdminDb.collection("game_rooms").doc("ROYALE99").get());
  await assertFails(
    spoofAdminDb.collection("game_rooms").doc("ROYALE99").update({ status: "CANCELLED", updatedAt: new Date(Date.now() - 400) })
  );

  // Verified admin CANNOT alter dice or winner (fair-play lock)
  await assertFails(
    adminDb.collection("game_rooms").doc("ROYALE99").update({
      lastDiceValue: 1,
      winnerColor: "RED",
      status: "FINISHED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Finish the match & verify terminal state locks further player updates
  await assertSucceeds(
    aliceDb.collection("game_rooms").doc("ROYALE99").update({
      winnerColor: "RED",
      status: "FINISHED",
      turnPhase: "FINISHED",
      turnSequence: 2,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    bobDb.collection("game_rooms").doc("ROYALE99").update({
      winnerColor: "YELLOW",
      turnSequence: 3,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Jurisdiction rules writable only by verified admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const past = new Date(Date.now() - 1000);

  const rulePayload = {
    regionCode: "GLOBAL_FTP",
    regionName: "Global Free-to-Play",
    realMoneyEnabled: false,
    paidMatchesEnabled: false,
    withdrawalsEnabled: false,
    freeToPlayOnly: true,
    minAge: 18,
    active: true,
    notes: "Real-money gaming disabled pending jurisdiction licensing.",
    updatedAt: past,
  };

  await assertFails(aliceDb.collection("jurisdiction_rules").doc("GLOBAL_FTP").set(rulePayload));
  await assertSucceeds(adminDb.collection("jurisdiction_rules").doc("GLOBAL_FTP").set(rulePayload));
  await assertSucceeds(aliceDb.collection("jurisdiction_rules").where("active", "==", true).get());
});
