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
    unauthDb.collection("users").doc(ALICE_UID).collection("gameRecords").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      pandaName: "Poko",
      stars: 3,
      equippedAccessory: "none",
      unlockedAccessories: ["none"],
      unlockedStickers: [],
      completedGamesCount: 0,
      hapticsEnabled: true,
      avatarStyle: "blocky",
      outfitColor: "ocean",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can create, customize avatar, and record new Roblox-style zones", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      pandaName: "Poko",
      stars: 3,
      coins: 150,
      equippedAccessory: "none",
      unlockedAccessories: ["none"],
      unlockedOutfitColors: ["ocean"],
      unlockedStickers: [],
      completedGamesCount: 0,
      hapticsEnabled: true,
      avatarStyle: "blocky",
      outfitColor: "ocean",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reward update action from new Obby / Tycoon worlds (stars + coins)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      stars: 8,
      coins: 300,
      unlockedStickers: ["sticker_obby"],
      completedGamesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shop purchase: hat / baby panda accessory using game coins
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 200,
      equippedAccessory: "bell_collar",
      unlockedAccessories: ["none", "bell_collar"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shop purchase: outfit color using game coins
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 60,
      outfitColor: "sakura",
      unlockedOutfitColors: ["ocean", "sakura"],
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Avatar style switch action
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarStyle: "classic",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Settings update action
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pandaName: "Poko Blox",
      hapticsEnabled: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Rejects ghost fields, invalid accessory/style/color, future timestamp, and immutable createdAt change", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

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

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      stars: 0,
      equippedAccessory: "hacked_hat",
      unlockedAccessories: ["none"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarStyle: "invalid_style",
      outfitColor: "ocean",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pandaName: "Poko",
      hapticsEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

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
        zoneId: "obby",
        title: "Obby Pelangi Mega",
        starsEarned: 5,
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

test("Owner can create and list gameRecords across all new zones, updates are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  for (const [idx, zoneId] of ["blox_three", "obby", "tycoon", "disaster", "pets", "racing", "sandbox"].entries()) {
    await assertSucceeds(
      aliceDb
        .collection("users")
        .doc(ALICE_UID)
        .collection("gameRecords")
        .doc(`rec_${idx}`)
        .set({
          userId: ALICE_UID,
          zoneId,
          title: `Menang ${zoneId}`,
          starsEarned: 5,
          createdAt: created,
        })
    );
  }

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gameRecords").get()
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gameRecords")
      .doc("rec_0")
      .update({ starsEarned: 10 })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gameRecords")
      .doc("rec_bad")
      .set({
        userId: ALICE_UID,
        zoneId: "unknown_zone",
        title: "Invalid",
        starsEarned: 3,
        createdAt: created,
      })
  );
});
