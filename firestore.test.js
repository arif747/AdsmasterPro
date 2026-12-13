const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user: cannot read or write profiles, settings, or slots", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("dashboard").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("slots").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("slots").doc("5").set({
      userId: ALICE_UID,
      slotNumber: 5,
      network: "ADMOB",
      dimensionsLabel: "Adaptive",
      adId: "ca-app-pub-7539473819472472/2558427609",
      tagOrUrl: "",
      diagnosticEnabled: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner: user profile create & partial update succeed; PII cross-user access & list fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Arif Raider",
      email: "arif@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Arif Raider Pro",
      email: "arif@example.com",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Top-level /users list denied
  await assertFails(aliceDb.collection("users").get());

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future User",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner: dashboard settings create, partial update, and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const settingsRef = aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("dashboard");

  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      intervalSeconds: 15,
      autoRefreshEnabled: true,
      adSensePublisherId: "ca-pub-1234567890",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update of publisher ID only
  await assertSucceeds(
    settingsRef.update({
      adSensePublisherId: "ca-pub-9999999999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full settings update
  await assertSucceeds(
    settingsRef.update({
      intervalSeconds: 30,
      autoRefreshEnabled: false,
      adSensePublisherId: "ca-pub-9999999999",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid intervalSeconds (< 5) rejected
  await assertFails(
    settingsRef.update({
      intervalSeconds: 2,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    settingsRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Invalid settingId rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("other").set({
      userId: ALICE_UID,
      intervalSeconds: 15,
      autoRefreshEnabled: true,
      adSensePublisherId: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read/write rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("dashboard").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").get()
  );
});

test("Owner: ad slot create, list, partial update, and shadow-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const slot5Ref = aliceDb.collection("users").doc(ALICE_UID).collection("slots").doc("5");

  // List empty subcollection succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("slots").get()
  );

  // Create Slot 5 (AdMob) mirroring Kotlin payload (no @DocumentId id field)
  await assertSucceeds(
    slot5Ref.set({
      userId: ALICE_UID,
      slotNumber: 5,
      network: "ADMOB",
      dimensionsLabel: "Adaptive",
      adId: "ca-app-pub-7539473819472472/2558427609",
      tagOrUrl: "",
      diagnosticEnabled: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update from Manual Ad ID menu (only adId + updatedAt)
  await assertSucceeds(
    slot5Ref.update({
      adId: "ca-app-pub-7539473819472472/1111111111",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full slot config update from SlotEditorSheet
  await assertSucceeds(
    slot5Ref.update({
      network: "HIGHPERF",
      dimensionsLabel: "300x250",
      adId: "zone-777",
      tagOrUrl: "<script>ad()</script>",
      diagnosticEnabled: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/shadow field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("slots").doc("6").set({
      id: "6",
      userId: ALICE_UID,
      slotNumber: 6,
      network: "ADMOB",
      dimensionsLabel: "Adaptive",
      adId: "ca-app-pub-7539473819472472/2558427609",
      tagOrUrl: "",
      diagnosticEnabled: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid network enum
  await assertFails(
    slot5Ref.update({
      network: "UNKNOWN_NET",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject mismatched slotNumber vs docId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("slots").doc("7").set({
      userId: ALICE_UID,
      slotNumber: 8,
      network: "HIGHPERF",
      dimensionsLabel: "300x250",
      adId: "",
      tagOrUrl: "",
      diagnosticEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user slot access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("slots").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("slots").doc("5").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("slots").doc("5").update({
      adId: "hijack",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
