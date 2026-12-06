const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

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

test("Unauthenticated user cannot read, list, create, or update users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      plan: "TRIAL",
      paymentOption: "UPI",
      subscriptionActive: false,
      trialStartedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated user creates own 3-day TRIAL account and upgrades to paid Monthly/Yearly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Mirror UserAccountRepository.ensureUserAccount() create payload (NO @DocumentId id)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      plan: "TRIAL",
      paymentOption: "UPI",
      subscriptionActive: false,
      trialStartedAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner can read own document
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cannot list the users collection (prevents PII scraping)
  await assertFails(aliceDb.collection("users").get());

  // Mirror UserAccountRepository.updatePaymentOption()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      paymentOption: "CARD",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Mirror UserAccountRepository.activatePaidSubscription() after 3-day trial charge
  const nowMs = Date.now();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "MONTHLY_29",
      paymentOption: "UPI",
      subscriptionActive: true,
      paidStartedAt: new Date(nowMs - 1000),
      paidUntil: new Date(nowMs + 30 * 24 * 60 * 60 * 1000),
      updatedAt: new Date(nowMs - 1000),
    })
  );

  // Reject tampered paidUntil beyond plan limit (e.g., 90 days on Monthly)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "MONTHLY_29",
      paymentOption: "UPI",
      subscriptionActive: true,
      paidStartedAt: new Date(nowMs - 500),
      paidUntil: new Date(nowMs + 90 * 24 * 60 * 60 * 1000),
      updatedAt: new Date(nowMs - 500),
    })
  );

  // Upgrade / Recharge to Yearly ₹299 (365 days)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "YEARLY_299",
      paymentOption: "NETBANKING_PLAY",
      subscriptionActive: true,
      paidStartedAt: new Date(nowMs - 500),
      paidUntil: new Date(nowMs + 365 * 24 * 60 * 60 * 1000),
      updatedAt: new Date(nowMs - 500),
    })
  );
});

test("Security invariants: cannot reset trialStartedAt, cannot delete account doc, cannot pre-activate on create, cannot include @DocumentId id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 20000);

  // Cannot create with subscriptionActive=true or paid plan directly
  await assertFails(
    aliceDb.collection("users").doc("alice_forged_1").set({
      userId: ALICE_UID,
      plan: "YEARLY_299",
      paymentOption: "UPI",
      subscriptionActive: true,
      trialStartedAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot include @DocumentId `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      userId: ALICE_UID,
      plan: "TRIAL",
      paymentOption: "UPI",
      subscriptionActive: false,
      trialStartedAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid create (omitting optional email/displayName like Kotlin filterValues { it != null })
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      plan: "TRIAL",
      paymentOption: "UPI",
      subscriptionActive: false,
      trialStartedAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot reset trialStartedAt to extend 3-day free trial
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trialStartedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot mutate createdAt or userId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot delete account doc to reset trial
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).delete());

  // Cannot pass future timestamps beyond request.time
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      paymentOption: "CARD",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's account document", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const created = new Date(Date.now() - 10000);
    await context.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      displayName: "Bob",
      plan: "TRIAL",
      paymentOption: "UPI",
      subscriptionActive: false,
      trialStartedAt: created,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      plan: "YEARLY_299",
      subscriptionActive: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
