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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(db.collection(`users/${ALICE_UID}/sessions`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/notes`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/contacts`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/notes/n1`).set({
      userId: ALICE_UID,
      kind: "todo",
      title: "Sneaky",
      body: "",
      completed: false,
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can manage sessions and messages including optional actionJson", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sessions/sess_1`).set({
      userId: ALICE_UID,
      title: "Voice Chat",
      pinned: false,
      personaId: "general",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sessions/sess_1/messages/msg_1`).set({
      userId: ALICE_UID,
      role: "model",
      content: "Calling Mom…",
      attachmentNames: [],
      actionJson: JSON.stringify({ type: "calling_card", name: "Mom", phone: "9876543210" }),
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/sessions/sess_1/messages/msg_1`).get()
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/sessions/sess_1/messages/msg_1`).update({
      role: "user",
      updatedAt: now,
    })
  );
});

test("Notes & To-Dos enforce owner isolation, valid kind, and immutable createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/notes`).get());

  const noteRef = aliceDb.doc(`users/${ALICE_UID}/notes/note_1`);
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      kind: "todo",
      title: "Buy milk",
      body: "Organic whole milk",
      completed: false,
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    noteRef.update({
      completed: true,
      pinned: true,
      updatedAt: now,
    })
  );

  // Invalid kind rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/notes/note_bad`).set({
      userId: ALICE_UID,
      kind: "reminder",
      title: "Bad kind",
      body: "",
      completed: false,
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Immutable createdAt rejected
  await assertFails(
    noteRef.update({
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user denied
  await assertFails(bobDb.doc(`users/${ALICE_UID}/notes/note_1`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/notes/note_1`).delete());
});

test("Contacts enforce numeric phone validation, bounds, and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/contacts`).get());

  const contactRef = aliceDb.doc(`users/${ALICE_UID}/contacts/c_mom`);
  await assertSucceeds(
    contactRef.set({
      userId: ALICE_UID,
      name: "Mom",
      nickname: "Home",
      phone: "9876543210",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    contactRef.update({
      nickname: "Ma",
      phone: "9876543211",
      updatedAt: now,
    })
  );

  // Non-digit phone rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/contacts/c_bad`).set({
      userId: ALICE_UID,
      name: "Invalid",
      nickname: "",
      phone: "987-654-3210",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user denied
  await assertFails(bobDb.doc(`users/${ALICE_UID}/contacts/c_mom`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/contacts`).get());
});
