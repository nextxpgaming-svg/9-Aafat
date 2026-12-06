const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_001";
const OWNER_EMAIL = "nextxpgaming@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const OUTSIDER_UID = "outsider_999";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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

async function seedApprovedSquad() {
  const now = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(OWNER_UID).set({
      uid: OWNER_UID,
      grantedBy: OWNER_UID,
      createdAt: now,
    });
    await db.collection("invites").doc("9AAFAT-ALPHA").set({
      code: "9AAFAT-ALPHA",
      createdBy: OWNER_UID,
      active: true,
      maxUses: 5,
      usesCount: 0,
      note: "Core Squad",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("members").doc(OWNER_UID).set({
      uid: OWNER_UID,
      username: "squad_boss",
      displayName: "Squad Boss",
      role: "ADMIN",
      membershipStatus: "APPROVED",
      onlineStatus: "ONLINE",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("members").doc(ALICE_UID).set({
      uid: ALICE_UID,
      username: "alice_gg",
      displayName: "Alice",
      role: "MEMBER",
      membershipStatus: "APPROVED",
      onlineStatus: "GAMING",
      currentGame: "BGMI",
      inviteCodeUsed: "9AAFAT-ALPHA",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("members").doc(BOB_UID).set({
      uid: BOB_UID,
      username: "bob_clutch",
      displayName: "Bob",
      role: "MEMBER",
      membershipStatus: "APPROVED",
      onlineStatus: "ONLINE",
      inviteCodeUsed: "9AAFAT-ALPHA",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write any squad collection", async () => {
  await seedApprovedSquad();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("members").where("membershipStatus", "==", "APPROVED").get());
  await assertFails(unauthDb.collection("group_messages").get());
  await assertFails(unauthDb.collection("voice_rooms").get());
  await assertFails(unauthDb.collection("gaming_parties").get());
  await assertFails(unauthDb.collection("invites").doc("9AAFAT-ALPHA").get());
});

test("Email spoofing with unverified email cannot gain bootstrap admin privileges", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const now = pastDate();
  await assertFails(
    spoofDb.collection("members").doc("spoof_uid").set({
      uid: "spoof_uid",
      username: "fake_admin",
      displayName: "Fake",
      role: "ADMIN",
      membershipStatus: "APPROVED",
      onlineStatus: "ONLINE",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("invites").get());
});

test("Bootstrap owner with verified email can initialize admin profile and create invites", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate();

  await assertSucceeds(
    ownerDb.collection("admins").doc(OWNER_UID).set({
      uid: OWNER_UID,
      grantedBy: OWNER_UID,
      createdAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("members").doc(OWNER_UID).set({
      uid: OWNER_UID,
      username: "aafat_owner",
      displayName: "9 Aafat Owner",
      role: "ADMIN",
      membershipStatus: "APPROVED",
      onlineStatus: "ONLINE",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("invites").doc("9AAFAT-TEST1").set({
      code: "9AAFAT-TEST1",
      createdBy: OWNER_UID,
      active: true,
      maxUses: 10,
      usesCount: 0,
      note: "Friends wave 1",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Private registration requires valid active invite code and enforces PENDING status", async () => {
  await seedApprovedSquad();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = pastDate();

  // Cannot list invites
  await assertFails(outsiderDb.collection("invites").get());
  // Can verify a specific code by exact ID
  await assertSucceeds(outsiderDb.collection("invites").doc("9AAFAT-ALPHA").get());

  // Cannot self-approve or self-assign ADMIN
  await assertFails(
    outsiderDb.collection("members").doc(OUTSIDER_UID).set({
      uid: OUTSIDER_UID,
      username: "sneaky_user",
      displayName: "Sneaky",
      role: "MEMBER",
      membershipStatus: "APPROVED",
      onlineStatus: "ONLINE",
      inviteCodeUsed: "9AAFAT-ALPHA",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot register with bogus invite code
  await assertFails(
    outsiderDb.collection("members").doc(OUTSIDER_UID).set({
      uid: OUTSIDER_UID,
      username: "no_code_user",
      displayName: "No Code",
      role: "MEMBER",
      membershipStatus: "PENDING",
      onlineStatus: "ONLINE",
      inviteCodeUsed: "INVALID-CODE",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid invite registration as PENDING succeeds
  await assertSucceeds(
    outsiderDb.collection("members").doc(OUTSIDER_UID).set({
      uid: OUTSIDER_UID,
      username: "new_recruit",
      displayName: "New Recruit",
      role: "MEMBER",
      membershipStatus: "PENDING",
      onlineStatus: "ONLINE",
      inviteCodeUsed: "9AAFAT-ALPHA",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pending user still CANNOT read private squad messages or rooms
  await assertFails(outsiderDb.collection("group_messages").get());
  await assertFails(outsiderDb.collection("voice_rooms").get());
  await assertFails(outsiderDb.collection("gaming_parties").get());

  // Pending user cannot escalate their own status to APPROVED
  await assertFails(
    outsiderDb.collection("members").doc(OUTSIDER_UID).update({
      membershipStatus: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Admin can approve pending user
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    ownerDb.collection("members").doc(OUTSIDER_UID).update({
      membershipStatus: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Once approved, user can query approved members and group chat
  await assertSucceeds(
    outsiderDb.collection("members").where("membershipStatus", "==", "APPROVED").get()
  );
  await assertSucceeds(outsiderDb.collection("group_messages").get());
});

test("Approved member profile updates block role/status/ghost fields & PII is isolated", async () => {
  await seedApprovedSquad();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid self update
  await assertSucceeds(
    aliceDb.collection("members").doc(ALICE_UID).update({
      currentGame: "GTA V",
      onlineStatus: "GAMING",
      bio: "Grinding heists tonight",
      lastActiveAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field (shadow update attack)
  await assertFails(
    aliceDb.collection("members").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject role escalation
  await assertFails(
    aliceDb.collection("members").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("members").doc(ALICE_UID).update({
      bio: "Future time",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // PII isolation: Alice writes her private profile, Bob cannot read it
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      uid: ALICE_UID,
      email: "alice@example.com",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );
});

test("Group chat, DM isolation, Gaming parties, and Voice rooms enforce strict rules", async () => {
  await seedApprovedSquad();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(1000);

  // Group message create, edit by sender, reaction by Bob, delete blocked for non-sender Bob
  await assertSucceeds(
    aliceDb.collection("group_messages").doc("msg_1").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      text: "Squad up for BGMI!",
      pinned: false,
      edited: false,
      reactions: {},
      readByUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("group_messages").doc("msg_1").update({
      reactions: { "🔥": [BOB_UID] },
      updatedAt: pastDate(500),
    })
  );

  await assertFails(bobDb.collection("group_messages").doc("msg_1").delete());
  await assertSucceeds(ownerDb.collection("group_messages").doc("msg_1").delete());

  // DM thread strictly isolated to participantUids
  const threadId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("dm_threads").doc(threadId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessageText: "Hey Bob",
      lastMessageSenderUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("dm_threads").where("participantUids", "array-contains", ALICE_UID).get()
  );
  // Unfiltered DM list query fails
  await assertFails(aliceDb.collection("dm_threads").get());
  // Owner cannot snoop private DM thread they are not part of
  await assertFails(ownerDb.collection("dm_threads").doc(threadId).get());

  // Gaming party create + join + ready toggle
  await assertSucceeds(
    aliceDb.collection("gaming_parties").doc("party_1").set({
      title: "Midnight Erangel Push",
      game: "BGMI",
      leaderUid: ALICE_UID,
      leaderName: "Alice",
      maxPlayers: 4,
      memberUids: [ALICE_UID],
      readyUids: [ALICE_UID],
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("gaming_parties").doc("party_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      readyUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(400),
    })
  );

  // Voice room create + participant join
  await assertSucceeds(
    aliceDb.collection("voice_rooms").doc("room_1").set({
      name: "Main Squad Lounge",
      roomType: "VOICE",
      hostUid: ALICE_UID,
      hostName: "Alice",
      participantUids: [ALICE_UID],
      mutedUids: [],
      cameraOnUids: [],
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("voice_rooms").doc("room_1").update({
      participantUids: [ALICE_UID, BOB_UID],
      mutedUids: [BOB_UID],
      cameraOnUids: [],
      updatedAt: pastDate(300),
    })
  );
});
