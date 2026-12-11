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

test("Unauthenticated user cannot read or write profiles or medicines", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("medicines")
      .doc("med_1")
      .set({
        userId: ALICE_UID,
        memberName: "Martha",
        name: "Metformin",
        dosage: "1 pill",
        scheduleTimesCsv: "08:00",
        remainingQuantity: 30,
        reminderMinutesBefore: 5,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Authenticated owner can create and update profile and medicine", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Martha",
      email: "martha@example.com",
      largeTextEnabled: true,
      highContrastEnabled: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("medicines")
      .doc("med_1")
      .set({
        userId: ALICE_UID,
        memberName: "Martha",
        name: "Metformin",
        dosage: "1 pill",
        scheduleTimesCsv: "08:00,20:00",
        remainingQuantity: 30,
        reminderMinutesBefore: 5,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("medicines")
      .doc("med_1")
      .update({
        remainingQuantity: 29,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject ghost field / immutable createdAt mutation
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("medicines")
      .doc("med_1")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Authenticated user cannot read or write another user's medicines or appointments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("appointments")
      .doc("appt_1")
      .set({
        userId: BOB_UID,
        doctorName: "Patel",
        specialty: "Cardiology",
        appointmentMillis: Date.now() + 86400000,
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("appointments").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("appointments")
      .doc("appt_1")
      .delete()
  );
});
