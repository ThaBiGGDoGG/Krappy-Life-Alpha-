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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCreatePayload(uid, nowMs = Date.now() - 2000) {
  const ts = new Date(nowMs);
  return {
    userId: uid,
    hunger: 85.0,
    sleep: 80.0,
    hygiene: 75.0,
    happiness: 78.0,
    energy: 82.0,
    coins: 45,
    totalEarned: 45,
    totalSpent: 0,
    cashTransactions: [],
    comfortRating: 10,
    highScore: 0,
    dayCount: 1,
    weather: "CLEAR",
    equippedHatId: "hat_raiders_cap",
    equippedShirtId: "shirt_raiders_jersey",
    equippedPantsId: "pants_dark_jeans",
    equippedShoesId: "shoes_retro_sneakers",
    equippedAccessoryId: "acc_gold_chain",
    ownedItemIds: [
      "hat_raiders_cap",
      "shirt_raiders_jersey",
      "pants_dark_jeans",
      "shoes_retro_sneakers",
      "acc_gold_chain",
    ],
    ownedFurnitureIds: ["furn_broken_chair"],
    furnitureCondition: { furn_broken_chair: 100.0 },
    doorCondition: 100.0,
    windowCondition: 100.0,
    lastTickEpochMs: nowMs,
    dailyMissionDateKey: "2026-11-28",
    dailyMissions: [
      {
        id: "m_sleep_8h",
        type: "SLEEP_HOURS",
        title: "Sleep for 8 hours",
        description: "Let Krappy crash for 8 in-game hours.",
        unitLabel: "hrs",
        target: 8,
        progress: 0,
        rewardCoins: 35,
        claimed: false,
      },
    ],
    dailyStreak: 0,
    dailyAllClearBonusClaimed: false,
    karma: 0,
    karmaLog: [],
    proScannerUnlocked: false,
    scannerManualPowerOff: false,
    autoWashUnlocked: false,
    unbreakableGearUnlocked: false,
    bigCashStashUnlocked: false,
    unlimitedPlaysUnlocked: false,
    vipPassUnlocked: false,
    activeApartmentTheme: "SLUM",
    unlockedApartmentThemes: ["SLUM"],
    dailyMinigamePlaysDateKey: "",
    dailyMinigamePlaysUsed: 0,
    bumCollectorsCount: 1,
    raccoonCollectorsCount: 1,
    junkCartUpgradeLevel: 1,
    pendingJunkCash: 0,
    pendingJunkCount: 0,
    lastJunkCollectEpochMs: nowMs,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user: cannot read, list, or write user save", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validCreatePayload(ALICE_UID)));
});

test("Authenticated owner: valid create, get, and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const payload = validCreatePayload(ALICE_UID);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(payload));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update mirroring KrappyRepository.saveProgress (SetOptions.merge)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      {
        hunger: 64.5,
        happiness: 88.0,
        coins: 120,
        totalEarned: 160,
        totalSpent: 40,
        cashTransactions: [
          {
            id: "tx_1",
            title: "Bought Crate & Warm Lamp",
            amount: -40,
            timestampEpochMs: Date.now() - 1000,
            category: "SHOP",
          },
        ],
        comfortRating: 25,
        weather: "RAIN",
        ownedItemIds: [...payload.ownedItemIds, "shirt_camo_hoodie"],
        ownedFurnitureIds: [...payload.ownedFurnitureIds, "furn_crate_lamp"],
        furnitureCondition: {
          furn_broken_chair: 96.2,
          furn_crate_lamp: 100.0,
        },
        doorCondition: 25.0,
        windowCondition: 58.0,
        dailyMissionDateKey: "2026-11-28",
        dailyMissions: [
          {
            id: "m_collect_5",
            type: "COLLECT_ITEMS",
            title: "Collect 5 items",
            description: "Snag 5 cash/cans in Hustle or buy gear.",
            unitLabel: "items",
            target: 5,
            progress: 5,
            rewardCoins: 40,
            claimed: true,
          },
        ],
        dailyStreak: 1,
        dailyAllClearBonusClaimed: false,
        karma: 24,
        karmaLog: ["+10 Mission: Collect 5 items", "+3 Fed Krappy"],
        scrapsCollected: 29,
        scrapCategoryCounts: { METAL: 10, RECYCLE: 15, FOOD: 4 },
        minigamesCompleted: 2,
        claimedAchievementIds: ["ach_survive_3_days"],
        claimedDealIds: ["daily_2026-12-04_food_dollar_slice"],
        proScannerUnlocked: true,
        scannerManualPowerOff: false,
        activeApartmentTheme: "NEON_LOFT",
        unlockedApartmentThemes: ["SLUM", "NEON_LOFT"],
        bumCollectorsCount: 2,
        raccoonCollectorsCount: 3,
        junkCartUpgradeLevel: 2,
        pendingJunkCash: 42,
        pendingJunkCount: 14,
        lastJunkCollectEpochMs: Date.now() - 500,
        lastTickEpochMs: Date.now() - 500,
        updatedAt: new Date(Date.now() - 500),
      },
      { merge: true }
    )
  );
});

test("Authenticated user: list collection is denied even when signed in", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").get());
});

test("Cross-user isolation: Alice cannot read, create, or update Bob's save", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(validCreatePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).set(validCreatePayload(ALICE_UID)));
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      coins: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Schema & integrity guards: reject @DocumentId id field, ghost fields, invalid stats, invalid transactions, and createdAt mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const base = validCreatePayload(ALICE_UID);

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      id: ALICE_UID,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      isAdmin: true,
    })
  );

  // Reject out-of-range stat (> 100)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      happiness: 150.0,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      doorCondition: 105.0,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      windowCondition: -5.0,
    })
  );

  // Reject invalid weather enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      weather: "METEOR_SHOWER",
    })
  );

  // Reject negative totalEarned or malformed cashTransactions entry
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      totalEarned: -10,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      cashTransactions: [{ id: "", title: "Bad", amount: 5, timestampEpochMs: 10, category: "PAWN" }],
    })
  );

  // Valid create, then test partial & full update mirroring KrappyRepository.buildUpdateMap
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(base));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dayCount: 106,
      karma: 150000,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      hunger: 72.5,
      sleep: 65.0,
      hygiene: 80.0,
      happiness: 91.0,
      energy: 60.0,
      coins: 520,
      totalEarned: 890,
      totalSpent: 370,
      cashTransactions: [
        {
          id: "tx_ragdoll_1",
          title: "Ragdoll Physics Chaos Smash",
          amount: 25,
          timestampEpochMs: Date.now() - 1000,
          category: "RAGDOLL",
        },
      ],
      comfortRating: 45,
      highScore: 340,
      dayCount: 107,
      weather: "SMOG",
      equippedHatId: "hat_raiders_cap",
      equippedShirtId: "shirt_raiders_jersey",
      equippedPantsId: "pants_dark_jeans",
      equippedShoesId: "shoes_retro_sneakers",
      equippedAccessoryId: "acc_gold_chain",
      ownedItemIds: [...base.ownedItemIds, "hat_beanie"],
      ownedFurnitureIds: [...base.ownedFurnitureIds, "furn_mini_fridge"],
      storedFurnitureIds: [],
      lockedFurnitureIds: ["furn_broken_chair"],
      furniturePositions: { furn_mini_fridge: "2:1" },
      furnitureCondition: { furn_broken_chair: 92.0, furn_mini_fridge: 99.0 },
      fridgeSlots: [{ itemId: "food_dollar_slice", count: 2 }],
      backpackSlots: [{ itemId: "food_soda", count: 1 }],
      doorCondition: 94.0,
      windowCondition: 88.0,
      windowBarsInstalled: true,
      windowReinforcedGlass: false,
      lastTickEpochMs: Date.now() - 500,
      dailyMissionDateKey: "2026-12-09",
      dailyMissions: base.dailyMissions,
      dailyStreak: 4,
      dailyAllClearBonusClaimed: false,
      karma: 42,
      karmaLog: ["+5 Ragdoll Hustle"],
      streetCred: 120,
      sprayedGraffitiIds: ["tag_brick_crown"],
      scrapsCollected: 45,
      scrapCategoryCounts: { METAL: 20, RECYCLE: 15, TECH: 10 },
      minigamesCompleted: 6,
      claimedAchievementIds: ["ach_first_buck"],
      claimedDealIds: [],
      proScannerUnlocked: true,
      scannerManualPowerOff: false,
      autoWashUnlocked: false,
      unbreakableGearUnlocked: false,
      bigCashStashUnlocked: true,
      unlimitedPlaysUnlocked: false,
      vipPassUnlocked: false,
      activeApartmentTheme: "SLUM",
      unlockedApartmentThemes: ["SLUM"],
      dailyMinigamePlaysDateKey: "2026-12-09",
      dailyMinigamePlaysUsed: 2,
      bumCollectorsCount: 3,
      raccoonCollectorsCount: 2,
      junkCartUpgradeLevel: 4,
      pendingJunkCash: 185,
      pendingJunkCount: 28,
      lastJunkCollectEpochMs: Date.now() - 500,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject negative dailyStreak or out-of-bounds karma
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      dailyStreak: -1,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      karma: -20000,
    })
  );

  // Reject non-boolean proScannerUnlocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...base,
      proScannerUnlocked: "yes",
    })
  );

  // Reject mutating immutable createdAt or userId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range junk crew counts
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bumCollectorsCount: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pendingJunkCash: -5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
