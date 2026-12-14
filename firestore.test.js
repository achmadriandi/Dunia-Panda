const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_panda_123";
const BOB_UID = "bob_panda_456";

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

test("Unauthenticated user cannot read or write user progress or game records", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gameRecords")
      .get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      pandaName: "Poko",
      stars: 0,
      equippedAccessory: "none",
      unlockedAccessories: ["none"],
      unlockedStickers: [],
      completedGamesCount: 0,
      hapticsEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can create and update valid PlayerProgress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      pandaName: "Poko",
      stars: 0,
      equippedAccessory: "none",
      unlockedAccessories: ["none"],
      unlockedStickers: [],
      completedGamesCount: 0,
      hapticsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reward update action
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      stars: 3,
      unlockedStickers: ["sticker_chef"],
      completedGamesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Wardrobe update action
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      stars: 1,
      equippedAccessory: "chef_hat",
      unlockedAccessories: ["none", "chef_hat"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Settings update action
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pandaName: "Poko Pintar",
      hapticsEnabled: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Rejects ghost fields, invalid accessory, future timestamp, and immutable createdAt change", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Ghost field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      pandaName: "Poko",
      stars: 0,
      equippedAccessory: "none",
      unlockedAccessories: ["none"],
      unlockedStickers: [],
      completedGamesCount: 0,
      hapticsEnabled: true,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      pandaName: "Poko",
      stars: 0,
      equippedAccessory: "none",
      unlockedAccessories: ["none"],
      unlockedStickers: [],
      completedGamesCount: 0,
      hapticsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid accessory enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      stars: 0,
      equippedAccessory: "hacked_hat",
      unlockedAccessories: ["none"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tampered createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pandaName: "Poko",
      hapticsEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pandaName: "Poko",
      hapticsEnabled: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice progress and records", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const now = new Date(Date.now() - 10000);
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      pandaName: "Poko",
      stars: 5,
      equippedAccessory: "none",
      unlockedAccessories: ["none"],
      unlockedStickers: [],
      completedGamesCount: 1,
      hapticsEnabled: true,
      createdAt: now,
      updatedAt: now,
    });
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("gameRecords")
      .doc("rec_1")
      .set({
        userId: ALICE_UID,
        zoneId: "kitchen",
        title: "Kue Stroberi",
        starsEarned: 3,
        createdAt: now,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      pandaName: "Bajak",
      hapticsEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gameRecords").get()
  );
});

test("Owner can create and list gameRecords, updates are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gameRecords")
      .doc("rec_1")
      .set({
        userId: ALICE_UID,
        zoneId: "clinic",
        title: "Merawat Kelinci Lulu",
        starsEarned: 3,
        createdAt: created,
      })
  );

  // List matches Kotlin query on users/{uid}/gameRecords
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gameRecords").get()
  );

  // Immutable record update denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gameRecords")
      .doc("rec_1")
      .update({ starsEarned: 10 })
  );

  // Invalid zone denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gameRecords")
      .doc("rec_2")
      .set({
        userId: ALICE_UID,
        zoneId: "unknown_zone",
        title: "Invalid",
        starsEarned: 3,
        createdAt: created,
      })
  );
});
