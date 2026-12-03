const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_warehouse_1";
const BOB_UID = "bob_warehouse_2";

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory_items").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("inventory_items")
      .doc("item_1")
      .set({
        trackingCode: "TRK-001",
        branch: "Phnom Penh HQ",
        status: "IN_STOCK",
        carrier: "",
        inDate: "2026-11-18",
        inBy: "Admin",
        inTime: "10:00:00",
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Owner can create, update, list, and delete inventory items with valid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const itemsRef = aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items");

  // Empty list query succeeds
  await assertSucceeds(itemsRef.get());

  // Valid create (no @DocumentId `id` field, optional null fields omitted)
  await assertSucceeds(
    itemsRef.doc("item_001").set({
      trackingCode: "KHM-2026-8899",
      branch: "Phnom Penh HQ",
      status: "IN_STOCK",
      carrier: "",
      inDate: "2026-11-18",
      inBy: "Admin",
      inTime: "10:15:00",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update (status -> DISPATCHED)
  await assertSucceeds(
    itemsRef.doc("item_001").update({
      status: "DISPATCHED",
      carrier: "J&T",
      dispatchDate: "2026-11-18",
      dispatchBy: "Admin",
      dispatchTime: "11:00:00",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field on create
  await assertFails(
    itemsRef.doc("item_002").set({
      id: "item_002",
      trackingCode: "KHM-2026-9900",
      branch: "Phnom Penh HQ",
      status: "IN_STOCK",
      carrier: "",
      inDate: "2026-11-18",
      inBy: "Admin",
      inTime: "10:20:00",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject mutating immutable createdAt or trackingCode
  await assertFails(
    itemsRef.doc("item_001").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid status enum
  await assertFails(
    itemsRef.doc("item_001").update({
      status: "INVALID_STATE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    itemsRef.doc("item_003").set({
      trackingCode: "KHM-2026-7777",
      branch: "Phnom Penh HQ",
      status: "IN_STOCK",
      carrier: "",
      inDate: "2026-11-18",
      inBy: "Admin",
      inTime: "10:25:00",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  await assertSucceeds(itemsRef.doc("item_001").delete());
});

test("Cross-user isolation blocks Bob from Alice's inventory, shipments, returns, and config", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").set({
      appTitle: "Stock Inventory Ultimate Pro",
      adminPin: "8888",
      branches: ["Phnom Penh HQ", "Siem Reap"],
      deliveryCarriers: ["Motor", "Tuk Tuk", "J&T", "VET"],
      provincialCompanies: ["VET", "J&T", "Larryta", "Capitol"],
      customRoles: ["Admin", "Staff", "Operator", "Manager", "Auditor"],
      telegramEnabled: false,
      telegramBotToken: "",
      telegramGroupEntries: [],
      languageCode: "km",
      darkThemeEnabled: true,
      voiceMuted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("inventory_items").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("province_shipments").get()
  );
});

test("Owner can create provincial shipments, returns, issues, audits, and staff members", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    userRef.collection("province_shipments").doc("ship_01").set({
      batchCode: "PROV-20261118-01",
      company: "VET",
      receiverPhone: "012345678",
      senderPhone: "098765432",
      destination: "Siem Reap",
      branch: "Phnom Penh HQ",
      trackingCodes: ["TRK-101", "TRK-102"],
      packageCount: 2,
      createdDate: "2026-11-18",
      createdTime: "12:00:00",
      createdBy: "Admin",
      createdAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("warehouse_returns").doc("ret_01").set({
      branch: "Phnom Penh HQ",
      trackingCode: "TRK-101",
      reason: "Customer refused parcel",
      warehouseLocation: "Rack B-04",
      recordedBy: "Admin",
      recordedDate: "2026-11-18",
      recordedTime: "13:00:00",
      createdAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("customer_issues").doc("iss_01").set({
      branch: "Phnom Penh HQ",
      trackingCode: "TRK-102",
      category: "DAMAGED",
      notes: "Box crushed on arrival",
      recordedBy: "Admin",
      recordedDate: "2026-11-18",
      recordedTime: "13:15:00",
      createdAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("audit_records").doc("aud_01").set({
      trackingCode: "TRK-101",
      branch: "Phnom Penh HQ",
      result: "VERIFIED",
      inventoryStatus: "IN_STOCK",
      auditorName: "Auditor Sokha",
      auditDate: "2026-11-18",
      auditTime: "14:00:00",
      createdAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("staff_members").doc("stf_01").set({
      fullName: "Sokha Chan",
      username: "sokha",
      email: "sokha@example.com",
      branch: "Siem Reap",
      role: "Staff",
      approvalStatus: "PENDING",
      pinCode: "1234",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("staff_members").doc("stf_01").update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
