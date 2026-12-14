const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_bayani_123";
const BOB_UID = "bob_bayani_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    displayName: "Juan Dela Cruz",
    coins: 150,
    highScore: 2400,
    bestDistanceMeters: 520,
    totalRuns: 3,
    bossesDefeated: 1,
    selectedHeroId: "rizal",
    selectedCostumeId: "default",
    unlockedHeroes: ["rizal", "bonifacio"],
    unlockedCostumes: ["default"],
    unlockedAchievements: ["first_run"],
    discoveredEasterEggs: ["agik_echo"],
    createdAt: now,
    updatedAt: now,
  };
}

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

test("Unauthenticated user cannot read or write profiles or runs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
});

test("Authenticated owner can create and update profile with Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  // Action 1: Finish run stats update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 300,
      highScore: 4500,
      bestDistanceMeters: 850,
      totalRuns: 4,
      bossesDefeated: 2,
      unlockedAchievements: ["first_run", "boss_buster"],
      discoveredEasterEggs: ["agik_echo", "golden_jeep"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Shop unlock & equip update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 100,
      selectedHeroId: "bonifacio",
      selectedCostumeId: "katipunero",
      unlockedHeroes: ["rizal", "bonifacio"],
      unlockedCostumes: ["default", "katipunero"],
      unlockedAchievements: ["first_run", "boss_buster", "katipunero_drip"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 99999,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Cheater",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's profile or runs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("runs").doc("run_1").set({
      userId: ALICE_UID,
      heroId: "rizal",
      costumeId: "default",
      locationId: "intramuros",
      score: 2400,
      distanceMeters: 520,
      coinsCollected: 80,
      bossDefeated: true,
      easterEggsFound: 1,
      createdAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
});

test("Owner can log and list runs; runs are immutable once created", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const runRef = aliceDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_001");

  await assertSucceeds(
    runRef.set({
      userId: ALICE_UID,
      heroId: "bonifacio",
      costumeId: "katipunero",
      locationId: "intramuros",
      score: 3600,
      distanceMeters: 740,
      coinsCollected: 120,
      bossDefeated: true,
      easterEggsFound: 2,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // List subcollection succeeds for owner (including when ordered)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").orderBy("createdAt", "desc").limit(10).get()
  );

  // Update on immutable run fails
  await assertFails(runRef.update({ score: 999999 }));
});
