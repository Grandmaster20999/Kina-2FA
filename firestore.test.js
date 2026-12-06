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

test("Unauthenticated user cannot read or write profiles, deliverables, or checkins", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("deliverables").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("checkins").get());
});

test("Owner can create and update user profile, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Sofía",
      email: "sofia@uni.edu",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Sofía M.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("Owner can create, list, toggle microTasks, and delete deliverable; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("deliverables").doc("del_1").set({
      userId: ALICE_UID,
      title: "TAREA: PLATAFORMA CISCO",
      description: "Completar módulos 1 y 2.",
      dueDate: "2026-12-05",
      priority: "Alta",
      microTasks: [{ id: "m1", titulo: "Leer instrucciones", completada: false }],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("deliverables").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("deliverables").doc("del_1").update({
      microTasks: [{ id: "m1", titulo: "Leer instrucciones", completada: true }],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("deliverables").doc("del_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId "id" key injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("deliverables").doc("del_2").set({
      id: "del_2",
      userId: ALICE_UID,
      title: "Extra id",
      description: "",
      dueDate: "2026-12-05",
      priority: "Media",
      microTasks: [{ id: "m1", titulo: "Paso 1", completada: false }],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("deliverables").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("deliverables").doc("del_1").delete());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("deliverables").doc("del_1").delete()
  );
});

test("Owner can create and list emotional checkins; invalid emotions rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkins").doc("chk_1").set({
      userId: ALICE_UID,
      emotion: "TRANQUILO",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkins").get()
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkins").doc("chk_2").set({
      userId: ALICE_UID,
      emotion: "INVALID",
      createdAt: created,
    })
  );
});
