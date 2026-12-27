const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const CHARLIE_UID = "charlie_uid_3";
const ROOM_CODE = "AB12CD";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function makeUserProfile(uid, code = "CS-A1B2C3") {
  const ts = nowPast(5000);
  return {
    uid,
    playerCode: code,
    username: "Pilot_" + uid.slice(0, 4),
    avatarKey: "blue_pilot",
    level: 1,
    xp: 0,
    wins: 0,
    losses: 0,
    draws: 0,
    totalMatches: 0,
    bestScore: 0,
    totalHits: 0,
    unlockedSkins: ["neon_blue"],
    unlockedAchievements: [],
    online: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makePublicCard(uid, code = "CS-A1B2C3") {
  const ts = nowPast(5000);
  return {
    uid,
    playerCode: code,
    username: "Pilot_" + uid.slice(0, 4),
    avatarKey: "blue_pilot",
    level: 1,
    xp: 0,
    wins: 0,
    losses: 0,
    draws: 0,
    totalMatches: 0,
    bestScore: 0,
    online: true,
    visibility: "PUBLIC",
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeRoom(hostUid, visibility = "PUBLIC") {
  const ts = nowPast(5000);
  return {
    roomCode: ROOM_CODE,
    hostUid,
    mode: "TWO_V_TWO",
    maxPlayers: 4,
    visibility,
    status: "WAITING",
    blueScore: 0,
    redScore: 0,
    targetScore: 500,
    matchDurationSec: 120,
    objectiveText: "ELIMINATE TARGETS & RIVALS TO 500 PTS",
    winnerTeam: "NONE",
    memberUids: [hostUid],
    playerStates: {
      [hostUid]: {
        uid: hostUid,
        username: "Alice",
        avatarKey: "blue_pilot",
        level: 3,
        team: "BLUE",
        ready: false,
        connected: true,
        alive: true,
        health: 100,
        energy: 100,
        shieldActive: false,
        score: 0,
        hits: 0,
        eliminations: 0,
        deaths: 0,
      },
    },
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or rooms", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("rooms").doc(ROOM_CODE).set(makeRoom(ALICE_UID)));
  await assertFails(db.collection("players").where("visibility", "==", "PUBLIC").get());
});

test("Owner can create and update private user profile; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "NovaAce",
      xp: 250,
      level: 2,
      updatedAt: nowPast(1000),
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: nowPast(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 300,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob cannot read or mutate Alice's private user doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ username: "Hacked", updatedAt: nowPast(1000) }));
});

test("Public player card leaderboard query works only with visibility filter", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).set(makePublicCard(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("players").where("visibility", "==", "PUBLIC").get());
  await assertFails(aliceDb.collection("players").get());
});

test("Match history is strictly owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_history").doc("m1").set({
      userId: ALICE_UID,
      roomCode: ROOM_CODE,
      mode: "ONE_V_ONE",
      team: "BLUE",
      blueScore: 500,
      redScore: 320,
      playerScore: 500,
      hits: 18,
      eliminations: 4,
      deaths: 1,
      outcome: "VICTORY",
      xpEarned: 150,
      bestPlayerName: "NovaAce",
      createdAt: nowPast(1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("match_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("match_history").get());
});

test("Friendship request, acceptance by target, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).set(makePublicCard(ALICE_UID, "CS-ALICE1")));
  await assertSucceeds(bobDb.collection("players").doc(BOB_UID).set(makePublicCard(BOB_UID, "CS-BOB002")));

  const pairId = `${ALICE_UID}_${BOB_UID}`;
  const ts = nowPast(3000);
  await assertSucceeds(
    aliceDb.collection("friendships").doc(pairId).set({
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: ALICE_UID,
      targetUid: BOB_UID,
      requesterName: "Alice",
      targetName: "Bob",
      requesterAvatar: "blue_pilot",
      targetAvatar: "red_striker",
      requesterCode: "CS-ALICE1",
      targetCode: "CS-BOB002",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot self-accept her own request
  await assertFails(
    aliceDb.collection("friendships").doc(pairId).update({
      status: "ACCEPTED",
      updatedAt: nowPast(500),
    })
  );

  // Bob accepts
  await assertSucceeds(
    bobDb.collection("friendships").doc(pairId).update({
      status: "ACCEPTED",
      updatedAt: nowPast(500),
    })
  );

  // Query aligned with array-contains
  await assertSucceeds(
    aliceDb.collection("friendships").where("memberUids", "array-contains", ALICE_UID).get()
  );
  // Unfiltered query denied
  await assertFails(aliceDb.collection("friendships").get());
});

test("Room creation, joining, live updates, chat, and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(aliceDb.collection("rooms").doc(ROOM_CODE).set(makeRoom(ALICE_UID, "PUBLIC")));

  // Public matchmaking query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("rooms").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins waiting room
  const bobState = {
    uid: BOB_UID,
    username: "Bob",
    avatarKey: "red_striker",
    level: 2,
    team: "RED",
    ready: true,
    connected: true,
    alive: true,
    health: 100,
    energy: 100,
    shieldActive: false,
    score: 0,
    hits: 0,
    eliminations: 0,
    deaths: 0,
  };
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      [`playerStates.${BOB_UID}`]: bobState,
      updatedAt: nowPast(1000),
    })
  );

  // Chat message allowed for room member; denied for outsider
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("chat").doc("msg1").set({
      roomCode: ROOM_CODE,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderTeam: "RED",
      text: "Ready for AR battle!",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: nowPast(800),
    })
  );
  await assertFails(
    charlieDb.collection("rooms").doc(ROOM_CODE).collection("chat").doc("msg2").set({
      roomCode: ROOM_CODE,
      senderUid: CHARLIE_UID,
      senderName: "Charlie",
      senderTeam: "BLUE",
      text: "Intruder!",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: nowPast(800),
    })
  );

  // Host starts and finishes match
  await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM_CODE).update({
      status: "IN_PROGRESS",
      blueScore: 500,
      winnerTeam: "BLUE",
      updatedAt: nowPast(600),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM_CODE).update({
      status: "FINISHED",
      updatedAt: nowPast(400),
    })
  );

  // Terminal state locking: no further updates allowed after FINISHED
  await assertFails(
    aliceDb.collection("rooms").doc(ROOM_CODE).update({
      blueScore: 600,
      updatedAt: nowPast(100),
    })
  );
});
