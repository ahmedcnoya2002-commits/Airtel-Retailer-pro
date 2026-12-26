const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_agent_123";
const BOB_UID = "bob_agent_456";
const ADMIN_UID = "admin_001";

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

function nowPast() {
  return new Date(Date.now() - 2000);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/customers`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/sims`).get());
  await assertFails(unauth.doc(`users/${ALICE_UID}`).get());
});

test("Profile creation blocks non-admin self-assigning ADMIN role", async () => {
  const alice = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "agent@example.com",
      email_verified: true,
    })
    .firestore();
  const ts = nowPast();

  // Self-assigning ADMIN must fail
  await assertFails(
    alice.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      agentCode: "MW-AGT-101",
      displayName: "Alice Agent",
      email: "agent@example.com",
      shopLocation: "Lilongwe City",
      role: "ADMIN",
      seeded: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // AGENT role succeeds
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      agentCode: "MW-AGT-101",
      displayName: "Alice Agent",
      email: "agent@example.com",
      shopLocation: "Lilongwe City",
      role: "AGENT",
      seeded: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Privilege escalation via update must fail
  await assertFails(
    alice.doc(`users/${ALICE_UID}`).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Bootstrap admin with verified email can create ADMIN profile", async () => {
  const admin = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "ahmedcnoya2002@gmail.com",
      email_verified: true,
    })
    .firestore();
  const ts = nowPast();

  await assertSucceeds(
    admin.doc(`users/${ADMIN_UID}`).set({
      userId: ADMIN_UID,
      agentCode: "MW-ADM-001",
      displayName: "Admin Owner",
      email: "ahmedcnoya2002@gmail.com",
      shopLocation: "Lilongwe HQ",
      role: "ADMIN",
      seeded: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Unverified email spoofing bootstrap admin is denied", async () => {
  const spoof = testEnv
    .authenticatedContext("spoof_uid", {
      email: "ahmedcnoya2002@gmail.com",
      email_verified: false,
    })
    .firestore();
  const ts = nowPast();

  await assertFails(
    spoof.doc("users/spoof_uid").set({
      userId: "spoof_uid",
      agentCode: "MW-ADM-999",
      displayName: "Spoofer",
      email: "ahmedcnoya2002@gmail.com",
      shopLocation: "Blantyre",
      role: "ADMIN",
      seeded: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Customer CRUD enforces ownership, validation, and blocks ghost fields", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/customers/cust_1`).set({
      userId: ALICE_UID,
      fullName: "Chisomo Banda",
      phone: "+265991234567",
      nationalId: "MW-DEMO-8812",
      dateOfBirth: "1994-05-12",
      gender: "FEMALE",
      address: "Area 47, Sector 2",
      district: "Lilongwe",
      status: "VERIFIED",
      agentCode: "MW-AGT-101",
      agentName: "Alice Agent",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List own customers succeeds
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/customers`).get());

  // Cross-user read & update fail
  await assertFails(bob.doc(`users/${ALICE_UID}/customers/cust_1`).get());
  await assertFails(
    bob.doc(`users/${ALICE_UID}/customers/cust_1`).update({
      fullName: "Hijacked Name",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field / @DocumentId 'id' fails
  await assertFails(
    alice.doc(`users/${ALICE_UID}/customers/cust_2`).set({
      id: "cust_2",
      userId: ALICE_UID,
      fullName: "Test User",
      phone: "+265991000000",
      nationalId: "MW-DEMO-9999",
      dateOfBirth: "1990-01-01",
      gender: "MALE",
      address: "Blantyre",
      district: "Blantyre",
      status: "PENDING",
      agentCode: "MW-AGT-101",
      agentName: "Alice Agent",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update preserves createdAt
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/customers/cust_1`).update({
      status: "PENDING",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    alice.doc(`users/${ALICE_UID}/customers/cust_1`).update({
      status: "VERIFIED",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("SIM sale transitions AVAILABLE to SOLD and locks terminal state for agents", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/sims/sim_1`).set({
      userId: ALICE_UID,
      serialNumber: "8926501000001001",
      phoneNumber: "+265992001001",
      networkType: "4G",
      status: "AVAILABLE",
      assignedAgent: "Alice Agent",
      salePriceMwk: 1500,
      commissionMwk: 450,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Selling AVAILABLE SIM succeeds
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/sims/sim_1`).update({
      status: "SOLD",
      buyerName: "Chisomo Banda",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-admin cannot revert a SOLD SIM back to AVAILABLE
  await assertFails(
    alice.doc(`users/${ALICE_UID}/sims/sim_1`).update({
      status: "AVAILABLE",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Transactions are append-only for agents", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/transactions/tx_1`).set({
      userId: ALICE_UID,
      txType: "SIM_SALE",
      referenceCode: "TX-1001",
      title: "SIM Sale 4G",
      amountMwk: 1500,
      commissionMwk: 450,
      agentName: "Alice Agent",
      customerName: "Chisomo Banda",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Agent cannot tamper with or delete ledger record
  await assertFails(
    alice.doc(`users/${ALICE_UID}/transactions/tx_1`).update({
      commissionMwk: 99999,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(alice.doc(`users/${ALICE_UID}/transactions/tx_1`).delete());
});
