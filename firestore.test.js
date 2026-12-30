const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-spinearn-2de5ab3d-a2eb-407a-946e-05d401899985";
const ADMIN_EMAIL = "demo71830@gmail.com";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("./firestore.rules", "utf8"),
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

function dbFor(uid, extraToken = {}) {
  return testEnv.authenticatedContext(uid, extraToken).firestore();
}

function unauthDb() {
  return testEnv.unauthenticatedContext().firestore();
}

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureDate(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

function baseUserPayload(overrides = {}) {
  const ts = pastDate(5000);
  return {
    displayName: "Alice",
    email: "alice@example.com",
    referralCode: "ALICE123",
    points: 0,
    spinsTotal: 5,
    spinsLeft: 5,
    slotsTokens: 10,
    scratchCardsLeft: 3,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("unauthenticated users cannot read or write any collection", async () => {
  const db = unauthDb();
  await assertFails(db.collection("users").doc("u1").get());
  await assertFails(db.collection("users").doc("u1").set(baseUserPayload()));
  await assertFails(db.collection("app_config").doc("economy").get());
  await assertFails(db.collection("game_configs").doc("SPIN_WHEEL").get());
  await assertFails(db.collection("custom_ads").doc("ad1").get());
  await assertFails(db.collection("withdrawals").doc("w1").get());
  await assertFails(db.collection("topup_requests").doc("123456789012").get());
});

test("user profile creation, starting balance, future timestamp denial, and cross-user isolation", async () => {
  const aliceDb = dbFor("alice", { email: "alice@example.com", email_verified: true });
  const bobDb = dbFor("bob", { email: "bob@example.com", email_verified: true });

  // Reject cheated starting points
  await assertFails(aliceDb.collection("users").doc("alice").set(baseUserPayload({ points: 9999 })));
  // Reject future timestamp
  await assertFails(aliceDb.collection("users").doc("alice").set(baseUserPayload({ createdAt: futureDate() })));

  // Valid create succeeds
  await assertSucceeds(aliceDb.collection("users").doc("alice").set(baseUserPayload()));

  // Owner read & partial update succeed
  await assertSucceeds(aliceDb.collection("users").doc("alice").get());
  await assertSucceeds(
    aliceDb.collection("users").doc("alice").update({
      points: 50,
      spinsLeft: 4,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable referralCode mutation
  await assertFails(
    aliceDb.collection("users").doc("alice").update({
      referralCode: "HACK999",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read/write/list denied
  await assertFails(bobDb.collection("users").doc("alice").get());
  await assertFails(bobDb.collection("users").doc("alice").update({ points: 0, updatedAt: pastDate(500) }));
  await assertFails(bobDb.collection("users").get());
});

test("activities subcollection enforces owner isolation and schema validation", async () => {
  const aliceDb = dbFor("alice");
  const bobDb = dbFor("bob");

  await assertSucceeds(
    aliceDb.collection("users").doc("alice").collection("activities").doc("act1").set({
      activityType: "spin_win",
      description: "Won 50 pts from Spin Wheel",
      pointsChange: 50,
      createdAt: pastDate(1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc("alice").collection("activities").get());
  await assertFails(bobDb.collection("users").doc("alice").collection("activities").get());
  await assertFails(
    bobDb.collection("users").doc("alice").collection("activities").doc("act2").set({
      activityType: "spin_win",
      description: "Spoofed",
      pointsChange: 999,
      createdAt: pastDate(1000),
    })
  );
});

test("referral codes and claims prevent self-referral and protect balances", async () => {
  const aliceDb = dbFor("alice");
  const bobDb = dbFor("bob");
  const ts = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("ALICE123").set({
      ownerUid: "alice",
      ownerName: "Alice",
      createdAt: ts,
    })
  );

  // Single lookup allowed, full list denied
  await assertSucceeds(bobDb.collection("referral_codes").doc("ALICE123").get());
  await assertFails(bobDb.collection("referral_codes").get());

  // Self-referral denied
  await assertFails(
    aliceDb.collection("referral_claims").doc("alice").set({
      referrerUid: "alice",
      referrerName: "Alice",
      refereeUid: "alice",
      refereeName: "Alice",
      bonusPts: 50,
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid claim by Bob succeeds
  await assertSucceeds(
    bobDb.collection("referral_claims").doc("bob").set({
      referrerUid: "alice",
      referrerName: "Alice",
      refereeUid: "bob",
      refereeName: "Bob",
      bonusPts: 50,
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Referrer can query own incoming claims and mark credited
  await assertSucceeds(
    aliceDb.collection("referral_claims").where("referrerUid", "==", "alice").get()
  );
  await assertSucceeds(
    aliceDb.collection("referral_claims").doc("bob").update({
      status: "credited",
      updatedAt: pastDate(500),
    })
  );

  // Unfiltered list denied for non-admin
  await assertFails(bobDb.collection("referral_claims").get());
});

test("topup_requests enforce unique UTR doc ID and owner/verified-admin scoping", async () => {
  const aliceDb = dbFor("alice");
  const bobDb = dbFor("bob");
  const adminDb = dbFor("admin", { email: ADMIN_EMAIL, email_verified: true });
  const spoofAdminDb = dbFor("spoof", { email: ADMIN_EMAIL, email_verified: false });

  const utr = "432198765432";
  const ts = pastDate(3000);
  const payload = {
    userId: "alice",
    username: "Alice",
    packName: "Starter Pack",
    pointsAmount: 500,
    priceInr: 10,
    paymentRef: utr,
    status: "pending",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(aliceDb.collection("topup_requests").doc(utr).set(payload));
  // Duplicate UTR rejected
  await assertFails(
    bobDb.collection("topup_requests").doc(utr).set({ ...payload, userId: "bob", username: "Bob" })
  );

  // Filtered owner query succeeds; unfiltered fails
  await assertSucceeds(aliceDb.collection("topup_requests").where("userId", "==", "alice").get());
  await assertFails(aliceDb.collection("topup_requests").get());

  // Spoofed unverified admin email denied
  await assertFails(
    spoofAdminDb.collection("topup_requests").doc(utr).update({
      status: "approved",
      adminNote: "Spoofed",
      updatedAt: pastDate(500),
    })
  );

  // Verified admin succeeds
  await assertSucceeds(adminDb.collection("topup_requests").get());
  await assertSucceeds(
    adminDb.collection("topup_requests").doc(utr).update({
      status: "approved",
      adminNote: "UTR verified",
      updatedAt: pastDate(500),
    })
  );
});

test("withdrawals and support tickets enforce min amount, owner isolation, and admin resolution", async () => {
  const aliceDb = dbFor("alice");
  const bobDb = dbFor("bob");
  const adminDb = dbFor("admin", { email: ADMIN_EMAIL, email_verified: true });
  const ts = pastDate(3000);

  // Below 500 pts fails
  await assertFails(
    aliceDb.collection("withdrawals").doc("w_low").set({
      userId: "alice",
      username: "Alice",
      amountPoints: 100,
      method: "UPI (Simulated)",
      details: "alice@upi",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid withdrawal succeeds
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("w1").set({
      userId: "alice",
      username: "Alice",
      amountPoints: 600,
      method: "UPI (Simulated)",
      details: "alice@upi",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("withdrawals").doc("w1").get());
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("w1").update({
      status: "approved",
      adminNotes: "Paid",
      updatedAt: pastDate(500),
    })
  );

  // Support ticket
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("t1").set({
      userId: "alice",
      username: "Alice",
      subject: "Need help",
      message: "Question about points redemption timing.",
      status: "open",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("support_tickets").doc("t1").get());
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("t1").update({
      status: "resolved",
      adminReply: "Resolved now!",
      updatedAt: pastDate(500),
    })
  );
});

test("app_config, game_configs, and custom_ads are read-only for users and writable by verified admin", async () => {
  const aliceDb = dbFor("alice");
  const adminDb = dbFor("admin", { email: ADMIN_EMAIL, email_verified: true });
  const spoofAdminDb = dbFor("spoof", { email: ADMIN_EMAIL, email_verified: false });
  const ts = pastDate(3000);

  const econ = {
    referralBonusPts: 50,
    dailyBonusPts: 25,
    adRewardPts: 15,
    adOwnerRevenueInr: 0.5,
    dailyAdLimit: 10,
    totalAdViews: 0,
    totalAdRevenueInr: 0,
    totalTopUpRevenueInr: 0,
    totalGameWageredPts: 0,
    totalGamePaidPts: 0,
    adminUpiId: "owner@ybl",
    adminUpiName: "SpinEarn Official",
    paymentNote: "Send exact amount and submit UTR.",
    updatedAt: ts,
  };

  await assertFails(aliceDb.collection("app_config").doc("economy").set(econ));
  await assertFails(spoofAdminDb.collection("app_config").doc("economy").set(econ));
  await assertSucceeds(adminDb.collection("app_config").doc("economy").set(econ));
  await assertSucceeds(aliceDb.collection("app_config").doc("economy").get());

  await assertSucceeds(
    adminDb.collection("game_configs").doc("SPIN_WHEEL").set({
      title: "Spin Wheel",
      enabled: true,
      minBet: 10,
      maxBet: 500,
      houseEdgePct: 12,
      totalBetsCount: 0,
      totalWagered: 0,
      totalPaidOut: 0,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("game_configs").doc("SPIN_WHEEL").update({
      houseEdgePct: 0,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(aliceDb.collection("game_configs").get());

  await assertSucceeds(
    adminDb.collection("custom_ads").doc("ad1").set({
      title: "Weekend Sponsor Clip",
      description: "Preview to earn bonus points.",
      sponsorName: "ArcadeMax",
      rewardPts: 20,
      durationSec: 5,
      ownerRevenueInr: 0.6,
      active: true,
      totalViews: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("custom_ads").doc("ad1").delete());
  await assertSucceeds(aliceDb.collection("custom_ads").get());
});
