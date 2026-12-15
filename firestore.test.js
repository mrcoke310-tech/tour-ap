const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "maazwali35@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function validUserPayload(uid, username = "NovaHunter") {
  const now = pastDate();
  return {
    userId: uid,
    username,
    fullName: "Player One",
    email: `${username.toLowerCase()}@example.com`,
    phone: "+923001234567",
    freeFireUid: "1234567890",
    freeFireIgn: "SK_Hunter",
    avatarUri: "",
    playerIdCode: "MZ6484458",
    referralCode: "SK90ALICE",
    referredBy: "",
    accountStatus: "active",
    lastWarningMessage: "",
    warningCount: 0,
    vipActive: false,
    vipExpiryMillis: 0,
    vipDiscountPercent: 0,
    novaCoins: 0,
    diamonds: 0,
    winningBalance: 0,
    totalWins: 0,
    totalKills: 0,
    totalWinnings: 0,
    totalPoints: 0,
    dailyStreak: 0,
    lastDailyClaimDay: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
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

test("Unauthenticated requests are denied across collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("tournaments").get());
  await assertFails(unauthDb.collection("payment_settings").doc("default").get());
  await assertFails(unauthDb.collection("diamond_requests").get());
  await assertFails(unauthDb.collection("support_tickets").get());
});

test("User profile: zero-balance creation succeeds, balance/VIP spoofing fails, cross-user read fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "AliceFF"))
  );

  // Spoofed initial balance or VIP rejected
  const spoofedPayload = validUserPayload(BOB_UID, "BobFF");
  spoofedPayload.novaCoins = 50000;
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(spoofedPayload));

  const spoofedVip = validUserPayload(BOB_UID, "BobFF");
  spoofedVip.vipActive = true;
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(spoofedVip));

  // Cross-user read & listing denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Profile edit succeeds; balance inflation fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      freeFireIgn: "SK_Alice2090",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      diamonds: 1000,
      updatedAt: pastDate(500),
    })
  );
});

test("Admin security: verified maazwali35@gmail.com succeeds, unverified email spoof fails", async () => {
  const adminDb = adminContext().firestore();
  const spoofDb = spoofedAdminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const paymentPayload = {
    jazzCashNumber: "03703540363",
    jazzCashAccountName: "SK Tournaments Official",
    jazzCashEnabled: true,
    paymentInstructions: "Send exact PKR amount to JazzCash and submit reference ID.",
    supportedDepositMethods: ["JazzCash"],
    supportedWithdrawalMethods: ["JazzCash", "EasyPaisa"],
    updatedAt: pastDate(),
  };

  await assertFails(spoofDb.collection("payment_settings").doc("default").set(paymentPayload));
  await assertFails(aliceDb.collection("payment_settings").doc("default").set(paymentPayload));
  await assertSucceeds(adminDb.collection("payment_settings").doc("default").set(paymentPayload));
  await assertSucceeds(aliceDb.collection("payment_settings").doc("default").get());
});

test("Tournaments & Room Secrets: non-participant denied room credentials; atomic join unlocks credentials", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const now = pastDate(5000);
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tour_bermuda_1").set({
      title: "Neo Bermuda Clash 2090",
      gameName: "Free Fire",
      gameMode: "Battle Royale",
      mapName: "Bermuda",
      teamSizeType: "SOLO",
      entryCurrency: "DIAMONDS",
      entryFee: 50,
      prizePool: 1500,
      perKillReward: 25,
      maxPlayers: 48,
      joinedPlayers: 0,
      matchDate: "2026-12-20",
      matchTime: "21:00 PKT",
      matchTimestampMillis: Date.now() + 86400000,
      status: "REGISTRATION_OPEN",
      rules: "No emulators. Respect fair play.",
      vipOnly: false,
      vipDiscountPercent: 20,
      thumbnailKey: "bermuda",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("tournaments").doc("tour_bermuda_1")
      .collection("room_secrets").doc("credentials").set({
        roomId: "90442211",
        roomPassword: "SK2090",
        openingTime: "20:45 PKT",
        startTime: "21:00 PKT",
        instructions: "Join slot 1-48 before countdown ends.",
        updatedAt: now,
      })
  );

  // Unregistered Alice & Bob CANNOT read room secrets
  await assertFails(
    aliceDb.collection("tournaments").doc("tour_bermuda_1")
      .collection("room_secrets").doc("credentials").get()
  );

  // Give Alice 100 diamonds as admin
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const u = validUserPayload(ALICE_UID, "AliceFF");
    u.diamonds = 100;
    await ctx.firestore().collection("users").doc(ALICE_UID).set(u);
  });

  // Alice performs atomic join batch
  const batch = aliceDb.batch();
  const tourRef = aliceDb.collection("tournaments").doc("tour_bermuda_1");
  const partRef = tourRef.collection("participants").doc(ALICE_UID);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const txRef = aliceDb.collection("transactions").doc("tx_join_1");

  const joinTime = pastDate(1000);
  batch.set(partRef, {
    userId: ALICE_UID,
    tournamentId: "tour_bermuda_1",
    freeFireUid: "1234567890",
    freeFireIgn: "SK_Alice",
    teamName: "",
    teammates: [],
    feePaid: 50,
    currencyUsed: "DIAMONDS",
    status: "REGISTERED",
    createdAt: joinTime,
    updatedAt: joinTime,
  });
  batch.update(tourRef, {
    joinedPlayers: 1,
    status: "REGISTRATION_OPEN",
    updatedAt: joinTime,
  });
  batch.update(userRef, {
    diamonds: 50,
    updatedAt: joinTime,
  });
  batch.set(txRef, {
    userId: ALICE_UID,
    txCode: "TX-JOIN-01",
    txType: "TOURNAMENT_ENTRY",
    currency: "DIAMONDS",
    amount: 50,
    previousBalance: 100,
    newBalance: 50,
    status: "COMPLETED",
    description: "Joined Neo Bermuda Clash 2090",
    createdAt: joinTime,
  });
  await assertSucceeds(batch.commit());

  // Now Alice CAN read room secrets, Bob still CANNOT
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tour_bermuda_1")
      .collection("room_secrets").doc("credentials").get()
  );
  await assertFails(
    bobDb.collection("tournaments").doc("tour_bermuda_1")
      .collection("room_secrets").doc("credentials").get()
  );
});

test("User cannot self-grant VIP via coupon", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "AliceFF"));
    await ctx.firestore().collection("coupons").doc("vip_cpn").set({
      code: "FREEVIP",
      rewardType: "VIP",
      rewardAmount: 20,
      vipDays: 30,
      usageLimit: 10,
      usedCount: 0,
      active: true,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    });
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const now = pastDate(500);
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    vipActive: true,
    lastCouponId: "vip_cpn",
    updatedAt: now,
  });
  batch.set(aliceDb.collection("coupon_redemptions").doc(`vip_cpn_${ALICE_UID}`), {
    userId: ALICE_UID,
    couponId: "vip_cpn",
    couponCode: "FREEVIP",
    rewardType: "VIP",
    rewardAmount: 20,
    createdAt: now,
  });
  await assertFails(batch.commit());
});

test("Deposits, Withdrawals, Support Tickets & Query Alignment", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const now = pastDate(1000);
  // Missing receipt proofImageUri must fail
  await assertFails(
    aliceDb.collection("diamond_requests").doc("dep_no_img").set({
      userId: ALICE_UID,
      username: "AliceFF",
      paymentMethod: "JazzCash",
      jazzCashNumberUsed: "03703540363",
      accountHolderNameUsed: "SK Tournaments Official",
      amountDiamonds: 500,
      amountPkr: 0,
      transactionRef: "JC99887766",
      proofNote: "",
      proofImageUri: "",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("diamond_requests").doc("dep_1").set({
      userId: ALICE_UID,
      username: "AliceFF",
      paymentMethod: "JazzCash",
      jazzCashNumberUsed: "03703540363",
      accountHolderNameUsed: "SK Tournaments Official",
      amountDiamonds: 500,
      amountPkr: 0,
      transactionRef: "JC99887766",
      proofNote: "",
      proofImageUri: `data:image/jpeg;base64,${"A".repeat(1200)}`,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-approve deposit; Admin can approve
  await assertFails(
    aliceDb.collection("diamond_requests").doc("dep_1").update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("diamond_requests").doc("dep_1").update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Filtered queries succeed, unfiltered fail for normal users
  await assertSucceeds(
    aliceDb.collection("diamond_requests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("diamond_requests").get());
  await assertFails(bobDb.collection("diamond_requests").doc("dep_1").get());

  // Support ticket isolation
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tick_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      username: "AliceFF",
      ticketCode: "SKT-1001",
      category: "Payment problems",
      title: "Missing diamonds",
      description: "Sent payment 10 minutes ago.",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tick_1").collection("messages").doc("msg_1").set({
      ticketId: "tick_1",
      ticketOwnerId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "AliceFF",
      senderRole: "USER",
      message: "Please check transaction JC99887766",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("support_tickets").doc("tick_1").get());
  await assertFails(
    bobDb.collection("support_tickets").doc("tick_1").collection("messages")
      .where("ticketOwnerId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tick_1").update({
      status: "IN_REVIEW",
      internalAdminNote: "Verifying JazzCash ref",
      updatedAt: pastDate(500),
    })
  );
});

test("Referral system: single-use referral code awards 5 F Coins once and cannot be reused", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const charlieUid = "charlie_uid_003";
  const charlieDb = testEnv.authenticatedContext(charlieUid, {
    email: "charlie@example.com",
    email_verified: true,
  }).firestore();

  const aliceUser = validUserPayload(ALICE_UID, "AliceFF");
  aliceUser.referralCode = "SKALICE9";
  aliceUser.playerIdCode = "MZ1111111";
  const bobUser = validUserPayload(BOB_UID, "BobFF");
  bobUser.referralCode = "SKBOB909";
  bobUser.playerIdCode = "MZ2222222";
  const charlieUser = validUserPayload(charlieUid, "CharlieFF");
  charlieUser.referralCode = "SKCHAR99";
  charlieUser.playerIdCode = "MZ3333333";

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(aliceUser));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(bobUser));
  await assertSucceeds(charlieDb.collection("users").doc(charlieUid).set(charlieUser));

  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("SKALICE9").set({
      code: "SKALICE9",
      ownerUid: ALICE_UID,
      ownerUsername: "AliceFF",
      used: false,
      usedByUid: "",
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("player_ids").doc("MZ1111111").set({
      code: "MZ1111111",
      userId: ALICE_UID,
      username: "AliceFF",
      createdAt: pastDate(2000),
    })
  );

  // Bob claims SKALICE9 -> receives +5 F Coins & marks referral code used
  await assertSucceeds(bobDb.collection("referral_codes").doc("SKALICE9").get());
  const claimTime = pastDate(1000);
  const bobBatch = bobDb.batch();
  bobBatch.update(bobDb.collection("referral_codes").doc("SKALICE9"), {
    used: true,
    usedByUid: BOB_UID,
  });
  bobBatch.update(bobDb.collection("users").doc(BOB_UID), {
    referredBy: "SKALICE9",
    novaCoins: 5,
    updatedAt: claimTime,
  });
  bobBatch.set(bobDb.collection("referrals").doc(BOB_UID), {
    userId: BOB_UID,
    referrerUid: ALICE_UID,
    referralCodeUsed: "SKALICE9",
    bonusAwarded: 5,
    referrerCredited: false,
    createdAt: claimTime,
  });
  bobBatch.set(bobDb.collection("transactions").doc(`tx_ref_${BOB_UID}`), {
    userId: BOB_UID,
    txCode: "REF-SKALICE9",
    txType: "REFERRAL_BONUS",
    currency: "NOVA_COIN",
    amount: 5,
    previousBalance: 0,
    newBalance: 5,
    status: "COMPLETED",
    description: "Referral bonus (+5 F Coins)",
    createdAt: claimTime,
  });
  await assertSucceeds(bobBatch.commit());

  // Charlie CANNOT reuse SKALICE9 because it is already used
  const charlieTime = pastDate(800);
  const charlieBatch = charlieDb.batch();
  charlieBatch.update(charlieDb.collection("referral_codes").doc("SKALICE9"), {
    used: true,
    usedByUid: charlieUid,
  });
  charlieBatch.update(charlieDb.collection("users").doc(charlieUid), {
    referredBy: "SKALICE9",
    novaCoins: 5,
    updatedAt: charlieTime,
  });
  charlieBatch.set(charlieDb.collection("referrals").doc(charlieUid), {
    userId: charlieUid,
    referrerUid: ALICE_UID,
    referralCodeUsed: "SKALICE9",
    bonusAwarded: 5,
    referrerCredited: false,
    createdAt: charlieTime,
  });
  await assertFails(charlieBatch.commit());

  // Alice claims her +5 F Coins referrer bonus for Bob
  const refClaimTime = pastDate(500);
  const aliceBatch = aliceDb.batch();
  aliceBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    novaCoins: 5,
    lastCouponId: BOB_UID,
    updatedAt: refClaimTime,
  });
  aliceBatch.update(aliceDb.collection("referrals").doc(BOB_UID), {
    referrerCredited: true,
  });
  aliceBatch.set(aliceDb.collection("transactions").doc(`tx_refclaim_${BOB_UID}`), {
    userId: ALICE_UID,
    txCode: "REFB-BOB",
    txType: "REFERRAL_BONUS",
    currency: "NOVA_COIN",
    amount: 5,
    previousBalance: 0,
    newBalance: 5,
    status: "COMPLETED",
    description: "Referrer bonus (+5 F Coins)",
    createdAt: refClaimTime,
  });
  await assertSucceeds(aliceBatch.commit());

  // Duplicate referrer claim fails
  const dupBatch = aliceDb.batch();
  dupBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    novaCoins: 10,
    lastCouponId: BOB_UID,
    updatedAt: pastDate(200),
  });
  dupBatch.set(aliceDb.collection("transactions").doc(`tx_refclaim_${BOB_UID}`), {
    userId: ALICE_UID,
    txCode: "REFB-DUP",
    txType: "REFERRAL_BONUS",
    currency: "NOVA_COIN",
    amount: 5,
    previousBalance: 5,
    newBalance: 10,
    status: "COMPLETED",
    description: "Duplicate claim",
    createdAt: pastDate(200),
  });
  await assertFails(dupBatch.commit());
});

test("Deposit history delete, F Coin withdrawal (1 Coin = 1 PKR), and Admin decide winner", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const now = pastDate(2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const u = validUserPayload(ALICE_UID, "AliceFF");
    u.novaCoins = 500;
    await ctx.firestore().collection("users").doc(ALICE_UID).set(u);
    await ctx.firestore().collection("leaderboard_public").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "AliceFF",
      avatarUri: "",
      vipActive: false,
      fCoins: 500,
      totalWinnings: 0,
      totalWins: 0,
      totalKills: 0,
      totalPoints: 0,
      period: "ALL_TIME",
      updatedAt: now,
    });
    await ctx.firestore().collection("diamond_requests").doc("dep_alice_1").set({
      userId: ALICE_UID,
      username: "AliceFF",
      paymentMethod: "JazzCash",
      jazzCashNumberUsed: "03703540363",
      accountHolderNameUsed: "SK Official",
      amountDiamonds: 250,
      amountPkr: 0,
      transactionRef: "JC112233",
      proofNote: "",
      proofImageUri: "content://media/picker/1",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await ctx.firestore().collection("tournaments").doc("tour_win_1").set({
      title: "Booyah Cup",
      gameName: "Free Fire",
      gameMode: "Clash Squad",
      mapName: "Bermuda",
      teamSizeType: "SOLO",
      entryCurrency: "DIAMONDS",
      entryFee: 20,
      prizePool: 1000,
      perKillReward: 0,
      maxPlayers: 16,
      joinedPlayers: 1,
      matchDate: "2026-12-20",
      matchTime: "09:00 PM",
      matchTimestampMillis: Date.now() + 600000,
      status: "LIVE",
      rules: "Fair play",
      vipOnly: false,
      vipDiscountPercent: 20,
      thumbnailKey: "bermuda",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Bob cannot delete Alice's deposit; Alice CAN delete her own deposit
  await assertFails(bobDb.collection("diamond_requests").doc("dep_alice_1").delete());
  await assertSucceeds(aliceDb.collection("diamond_requests").doc("dep_alice_1").delete());

  // Alice withdraws 200 F Coins (200 PKR)
  const wdTime = pastDate(500);
  const wdBatch = aliceDb.batch();
  wdBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    novaCoins: 300,
    updatedAt: wdTime,
  });
  wdBatch.update(aliceDb.collection("leaderboard_public").doc(ALICE_UID), {
    fCoins: 300,
    updatedAt: wdTime,
  });
  wdBatch.set(aliceDb.collection("withdrawals").doc("wd_alice_1"), {
    userId: ALICE_UID,
    username: "AliceFF",
    amount: 200,
    sourceCurrency: "NOVA_COIN",
    paymentMethod: "JazzCash",
    accountHolderName: "Alice",
    accountNumber: "03001234567",
    accountDetails: "",
    status: "PENDING",
    createdAt: wdTime,
    updatedAt: wdTime,
  });
  wdBatch.set(aliceDb.collection("transactions").doc("tx_wd_alice_1"), {
    userId: ALICE_UID,
    txCode: "WD-200PKR",
    txType: "WITHDRAWAL_REQUEST",
    currency: "NOVA_COIN",
    amount: 200,
    previousBalance: 500,
    newBalance: 300,
    status: "PENDING",
    description: "F Coin withdrawal (1 Coin = 1 PKR)",
    createdAt: wdTime,
  });
  wdBatch.set(aliceDb.collection("coin_ledger").doc("cl_wd_alice_1"), {
    userId: ALICE_UID,
    entryType: "WITHDRAWAL_REQUEST",
    delta: -200,
    balanceAfter: 300,
    description: "Withdrawal request 200 F Coins",
    referenceId: "wd_alice_1",
    createdAt: wdTime,
  });
  await assertSucceeds(wdBatch.commit());

  // Admin decides Alice as Tournament Winner with Winner Title
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tour_win_1").update({
      status: "COMPLETED",
      winnerUserId: ALICE_UID,
      winnerIgn: "SK_Alice",
      winnerTitle: "Booyah King",
      updatedAt: pastDate(300),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      latestWinnerTitle: "Booyah King",
      winnerTitles: ["Booyah King"],
      novaCoins: 1300,
      totalWins: 1,
      totalWinnings: 1000,
      updatedAt: pastDate(300),
    })
  );

  // Clear All delete checks: Bob cannot delete Alice's withdrawal/tx/ledger; Alice & Admin can
  await assertFails(bobDb.collection("withdrawals").doc("wd_alice_1").delete());
  await assertFails(bobDb.collection("transactions").doc("tx_wd_alice_1").delete());
  await assertFails(bobDb.collection("coin_ledger").doc("cl_wd_alice_1").delete());

  await assertSucceeds(aliceDb.collection("withdrawals").doc("wd_alice_1").delete());
  await assertSucceeds(aliceDb.collection("transactions").doc("tx_wd_alice_1").delete());
  await assertSucceeds(aliceDb.collection("coin_ledger").doc("cl_wd_alice_1").delete());

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("notifications").doc("notif_alice_1").set({
      userId: ALICE_UID,
      title: "Match update",
      body: "Room ready",
      category: "TOURNAMENT",
      read: false,
      createdAt: now,
    });
    await ctx.firestore().collection("admin_audit_logs").doc("audit_1").set({
      adminUid: ADMIN_UID,
      adminEmail: ADMIN_EMAIL,
      action: "TEST_ACTION",
      targetType: "user",
      targetId: ALICE_UID,
      reason: "Test",
      details: "",
      createdAt: now,
    });
  });

  await assertFails(bobDb.collection("notifications").doc("notif_alice_1").delete());
  await assertSucceeds(aliceDb.collection("notifications").doc("notif_alice_1").delete());
  await assertFails(aliceDb.collection("admin_audit_logs").doc("audit_1").delete());
  await assertSucceeds(adminDb.collection("admin_audit_logs").doc("audit_1").delete());
});


