const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_survivor_1";
const BOB_UID = "bob_survivor_2";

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

function validCloudSave(uid, slotId = "solo_slot_1", overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    slotId,
    seed: 204901,
    gameDay: 3,
    timeOfDayHours: 14.5,
    hardcoreMode: false,
    killsCount: 6,
    resourcesGatheredCount: 28,
    payloadJson: JSON.stringify({ seed: 204901, gameDay: 3 }),
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validLeaderboard(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Elena",
    bestDay: 7,
    killsCount: 15,
    questsClaimed: 4,
    reputation: 42,
    hardcoreRun: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write cloud saves or leaderboard", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("cloud_saves").get());
  await assertFails(unauth.collection("leaderboard").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("cloud_saves").doc("solo_slot_1").set(validCloudSave(ALICE_UID))
  );
  await assertFails(unauth.collection("leaderboard").doc(ALICE_UID).set(validLeaderboard(ALICE_UID)));
});

test("Owner can create, update, list and delete own cloud save while Bob is isolated", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ref = alice.collection("users").doc(ALICE_UID).collection("cloud_saves").doc("solo_slot_1");

  await assertSucceeds(ref.set(validCloudSave(ALICE_UID)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("cloud_saves").get());
  await assertSucceeds(ref.update({ gameDay: 4, killsCount: 9, updatedAt: new Date(Date.now() - 1000) }));

  // Bob cannot read, list, update or delete Alice's cloud save
  const bobRef = bob.collection("users").doc(ALICE_UID).collection("cloud_saves").doc("solo_slot_1");
  await assertFails(bobRef.get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("cloud_saves").get());
  await assertFails(bobRef.update({ gameDay: 99, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobRef.delete());

  // Invalid slotId, ghost field, future timestamp, and immutable createdAt rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("cloud_saves").doc("bad_slot").set(validCloudSave(ALICE_UID, "bad_slot"))
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("cloud_saves").doc("solo_slot_2").set(
      validCloudSave(ALICE_UID, "solo_slot_2", { extraField: true })
    )
  );
  await assertFails(
    ref.update({ updatedAt: new Date(Date.now() + 60000) })
  );
  await assertFails(
    ref.update({ createdAt: new Date(Date.now() - 1000), updatedAt: new Date(Date.now() - 1000) })
  );

  await assertSucceeds(ref.delete());
});

test("Leaderboard allows signed-in read, restricts write to owner, and enforces schema", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceEntry = alice.collection("leaderboard").doc(ALICE_UID);

  await assertSucceeds(aliceEntry.set(validLeaderboard(ALICE_UID)));
  await assertSucceeds(bob.collection("leaderboard").orderBy("bestDay", "desc").limit(20).get());
  await assertFails(bob.collection("leaderboard").doc(ALICE_UID).update({ bestDay: 999, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bob.collection("leaderboard").doc(ALICE_UID).delete());
  await assertFails(
    alice.collection("leaderboard").doc("spoofed_uid").set(validLeaderboard(ALICE_UID))
  );
  await assertFails(
    aliceEntry.update({ displayName: "X".repeat(50), updatedAt: new Date(Date.now() - 1000) })
  );
  await assertSucceeds(
    aliceEntry.update({ bestDay: 10, killsCount: 25, updatedAt: new Date(Date.now() - 1000) })
  );
  // Valid weekly challenge update with whitelisted badges
  await assertSucceeds(
    aliceEntry.update({
      weekKey: "2026-W52",
      weeklyScore: 380,
      badges: ["survivor_week", "mutant_hunter"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Invalid weekKey format rejected
  await assertFails(
    aliceEntry.update({ weekKey: "2026-99", updatedAt: new Date(Date.now() - 1000) })
  );
  // Unknown badge ID rejected
  await assertFails(
    aliceEntry.update({ badges: ["fake_god_badge"], updatedAt: new Date(Date.now() - 1000) })
  );
  // Out-of-bounds weeklyScore rejected
  await assertFails(
    aliceEntry.update({ weeklyScore: 999999, updatedAt: new Date(Date.now() - 1000) })
  );
});
