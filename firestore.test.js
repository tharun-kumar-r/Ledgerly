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
const VALID_HASH = "a".repeat(64);
const ALT_HASH = "b".repeat(64);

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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    fullName: "Aarav Mehta",
    email: "aarav@example.com",
    pinHash: VALID_HASH,
    pinLength: 4,
    hideBalanceByDefault: true,
    seededInitialData: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTransactionPayload(uid, ts) {
  return {
    userId: uid,
    name: "Monthly Salary",
    type: "credit",
    amount: 85000.0,
    date: "2026-12-18",
    time: "09:30",
    note: "TechCorp India",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSmsPayload(uid, ts) {
  return {
    userId: uid,
    bank: "HDFC Bank",
    name: "Swiggy Instamart",
    type: "debit",
    amount: 1240.0,
    date: "2026-12-18",
    time: "10:42",
    rawBody: "Rs.1240.00 debited from A/c XX4812 at Swiggy Instamart.",
    status: "PENDING",
    signatureHash: VALID_HASH,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx-1").set(validTransactionPayload(ALICE_UID, past)),
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("smsMessages").get());
});

test("Owner can create and update user profile; cross-user, list, ghost fields, and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created)),
  );

  // Owner get succeeds; listing /users is denied
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Cross-user get and update denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    }),
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Aarav Updated",
      email: "aarav.new@example.com",
      updatedAt: new Date(Date.now() - 1000),
    }),
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // Ghost field and future timestamp fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    }),
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, new Date(Date.now() + 60000))),
  );
});

test("Owner can CRUD transactions and run queries; extra id field, invalid payload, and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const aliceTxRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx-100");
  await assertSucceeds(aliceTxRef.set(validTransactionPayload(ALICE_UID, created)));

  // List query matching repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get(),
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceTxRef.update({
      name: "Updated Salary",
      amount: 90000.0,
      updatedAt: new Date(Date.now() - 1000),
    }),
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get(),
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx-100").delete(),
  );

  // Reject @DocumentId "id" inside map payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx-101").set({
      id: "tx-101",
      ...validTransactionPayload(ALICE_UID, created),
    }),
  );

  // Reject negative amount and invalid type
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx-102").set({
      ...validTransactionPayload(ALICE_UID, created),
      amount: -50,
    }),
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx-103").set({
      ...validTransactionPayload(ALICE_UID, created),
      type: "transfer",
    }),
  );

  // Owner delete succeeds
  await assertSucceeds(aliceTxRef.delete());
});

test("Owner can create, query, and update smsMessages; signature tampering and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const smsRef = aliceDb.collection("users").doc(ALICE_UID).collection("smsMessages").doc("sms-101");
  await assertSucceeds(smsRef.set(validSmsPayload(ALICE_UID, created)));

  // Filtered query matching repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("smsMessages").where("status", "==", "PENDING").get(),
  );

  // Status update succeeds
  await assertSucceeds(
    smsRef.update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 1000),
    }),
  );

  // Tampering signatureHash or invalid status fails
  await assertFails(
    smsRef.update({
      signatureHash: ALT_HASH,
      updatedAt: new Date(Date.now() - 500),
    }),
  );
  await assertFails(
    smsRef.update({
      status: "HACKED",
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("smsMessages").get(),
  );
});
