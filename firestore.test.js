const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-apex3d-0a79d6fa-e1a0-4b8c-9e41-e1eed904d425";
const EMULATOR_HOST = "127.0.0.1";
const EMULATOR_PORT = 8085;

let testEnv;

function nowPastDate() {
  return new Date(Date.now() - 5000);
}

function futureDate() {
  return new Date(Date.now() + 3600 * 1000);
}

function validCustomization() {
  return {
    finishId: "metallic",
    rimId: "silver",
    spoilerId: "stock",
    underglowId: "none",
    liveryId: "none",
    tintId: "dark",
    stanceId: "stock",
    headlightId: "white",
    nitroFlameId: "cyan",
    wheelStyleId: "spoke",
    caliperId: "red",
    smokeId: "white",
    bodyKitId: "stock",
    hoodId: "stock",
    exhaustId: "dual",
    camberId: "zero",
    roofId: "body",
  };
}

function validProfile(uid, ts = nowPastDate()) {
  return {
    userId: uid,
    coins: 250,
    unlockedCarIds: ["strada_gt"],
    selectedCarId: "strada_gt",
    selectedPaintId: "coral",
    selectedTrackId: "costa_solar",
    soundEnabled: true,
    controlMode: "BUTTONS",
    customization: validCustomization(),
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRecord(trackId, ts = nowPastDate()) {
  return {
    trackId,
    bestRaceMs: 84320,
    bestLapMs: 27100,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCareerStage(stageId, ts = nowPastDate()) {
  return {
    stageId,
    bestPosition: 1,
    stars: 3,
    bestRaceMs: 79200,
    stageCompleted: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validStoryChapter(chapterId, ts = nowPastDate()) {
  return {
    chapterId,
    chapterCompleted: true,
    bestPosition: 1,
    bestDriftPoints: 520,
    bestRaceMs: 71200,
    choiceId: "ch_1_1_a",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPresence(uid, region = "BR", online = true, ts = nowPastDate()) {
  return {
    userId: uid,
    displayName: "Piloto Teste",
    region,
    online,
    lastSeen: ts,
  };
}

function validRoom(roomCode, hostUid, ts = nowPastDate()) {
  return {
    roomCode,
    region: "BR",
    trackId: "ponte_atlantica",
    laps: 3,
    status: "WAITING",
    hostUid,
    hostName: "Host",
    memberUids: [hostUid],
    hostState: { uid: hostUid, ready: true, splineDist: 0 },
    createdAt: ts,
    updatedAt: ts,
  };
}

function userDb(uid) {
  return testEnv.authenticatedContext(uid).firestore({ databaseId: DATABASE_ID });
}

function anonDb() {
  return testEnv.unauthenticatedContext().firestore({ databaseId: DATABASE_ID });
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: EMULATOR_HOST,
      port: EMULATOR_PORT,
      rules: fs.readFileSync("firestore.rules", "utf8"),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv.cleanup();
});

test("owner can create, read, update with 24 cars & 17-key customization, and delete profile", async () => {
  const db = userDb("alice_1");
  const ref = db.doc("users/alice_1");

  await assertSucceeds(ref.set(validProfile("alice_1")));
  await assertSucceeds(ref.get());
  await assertSucceeds(
    ref.update({
      coins: 520,
      unlockedCarIds: ["strada_gt", "skyline_r34", "f1_silver", "baja_raptor"],
      selectedCarId: "f1_silver",
      customization: { ...validCustomization(), spoilerId: "gt_wing", underglowId: "cyan" },
      updatedAt: nowPastDate(),
    })
  );
  await assertSucceeds(ref.delete());
});

test("owner can manage story chapters and cross-user/unauth denied", async () => {
  const alice = userDb("alice_1");
  const bob = userDb("bob_2");
  const unauth = anonDb();
  const ref = alice.doc("users/alice_1/story/ch_1_1");

  await assertSucceeds(ref.set(validStoryChapter("ch_1_1")));
  await assertSucceeds(alice.collection("users/alice_1/story").get());
  await assertSucceeds(
    ref.update({ bestDriftPoints: 890, chapterCompleted: true, updatedAt: nowPastDate() })
  );

  await assertFails(bob.doc("users/alice_1/story/ch_1_1").get());
  await assertFails(bob.collection("users/alice_1/story").get());
  await assertFails(unauth.doc("users/alice_1/story/ch_1_1").get());

  await assertSucceeds(ref.delete());
});

test("presence allows signed-in online queries and denies invalid regions or spoofing", async () => {
  const alice = userDb("alice_1");
  const bob = userDb("bob_2");
  const unauth = anonDb();

  await assertSucceeds(alice.doc("presence/alice_1").set(validPresence("alice_1", "BR", true)));
  await assertSucceeds(bob.doc("presence/bob_2").set(validPresence("bob_2", "PT", false)));

  // Signed-in can query online == true
  await assertSucceeds(alice.collection("presence").where("online", "==", true).get());
  // Unfiltered list denied
  await assertFails(alice.collection("presence").get());
  // Spoofing denied
  await assertFails(bob.doc("presence/alice_1").update({ region: "JP", lastSeen: nowPastDate() }));
  // Invalid region denied
  await assertFails(alice.doc("presence/alice_1").set(validPresence("alice_1", "XX", true)));
  // Unauth denied
  await assertFails(unauth.collection("presence").where("online", "==", true).get());
});

test("online rooms allow host create, guest join, member telemetry update, guest leave, and host delete", async () => {
  const alice = userDb("alice_1");
  const bob = userDb("bob_2");
  const charlie = userDb("charlie_3");
  const refA = alice.doc("rooms/AB12CD");
  const refB = bob.doc("rooms/AB12CD");
  const refC = charlie.doc("rooms/AB12CD");

  // Create
  await assertSucceeds(refA.set(validRoom("AB12CD", "alice_1")));
  // List denied
  await assertFails(alice.collection("rooms").get());
  // Bob joins
  await assertSucceeds(
    refB.update({
      guestUid: "bob_2",
      guestName: "Bob",
      memberUids: ["alice_1", "bob_2"],
      guestState: { uid: "bob_2", ready: false },
      updatedAt: nowPastDate(),
    })
  );
  // Charlie cannot hijack full room
  await assertFails(
    refC.update({ status: "RACING", updatedAt: nowPastDate() })
  );
  // Host starts race
  await assertSucceeds(refA.update({ status: "RACING", updatedAt: nowPastDate() }));
  // Bob cannot delete host room
  await assertFails(refB.delete());
  // Host deletes room
  await assertSucceeds(refA.delete());
});

test("rejects malformed profiles, invalid customization, and unmatched paths", async () => {
  const alice = userDb("alice_1");
  const ref = alice.doc("users/alice_1");

  await assertFails(ref.set({ ...validProfile("alice_1"), unlockedCarIds: ["strada_gt", "fake_car"] }));
  await assertFails(ref.set({ ...validProfile("alice_1"), customization: { badKey: "x" } }));
  await assertFails(ref.set(validProfile("alice_1", futureDate())));
  await assertFails(alice.doc("users/alice_1/records/costa_solar").set(validRecord("passo_alpino")));
  await assertFails(alice.doc("users/alice_1/career/stage_costa").set({ ...validCareerStage("stage_costa"), stars: 4 }));
  await assertFails(alice.doc("leaderboard/global").get());
});

test("globalLeaderboards allows signed-in reads, owner faster-only updates, and denies spoofing/unauth", async () => {
  const alice = userDb("alice_1");
  const bob = userDb("bob_2");
  const unauth = anonDb();
  const ts = nowPastDate();
  const entryA = {
    userId: "alice_1",
    trackId: "costa_solar",
    displayName: "Alice",
    carId: "strada_gt",
    carName: "Strada GT",
    bestRaceMs: 88500,
    bestLapMs: 28100,
    laps: 3,
    createdAt: ts,
    updatedAt: ts,
  };
  const refA = alice.doc("globalLeaderboards/costa_solar/entries/alice_1");

  await assertSucceeds(refA.set(entryA));
  // Other signed-in user can read and list
  await assertSucceeds(bob.collection("globalLeaderboards/costa_solar/entries").orderBy("bestRaceMs").get());
  // Unauthenticated cannot read or write
  await assertFails(unauth.collection("globalLeaderboards/costa_solar/entries").get());
  await assertFails(unauth.doc("globalLeaderboards/costa_solar/entries/alice_1").set(entryA));
  // Cross-user cannot overwrite or delete Alice's time
  await assertFails(bob.doc("globalLeaderboards/costa_solar/entries/alice_1").update({ bestRaceMs: 50000, updatedAt: nowPastDate() }));
  await assertFails(bob.doc("globalLeaderboards/costa_solar/entries/alice_1").delete());
  // Owner cannot replace with a slower time
  await assertFails(refA.update({ bestRaceMs: 92000, updatedAt: nowPastDate() }));
  // Owner cannot submit unrealistic 0ms time
  await assertFails(refA.update({ bestRaceMs: 500, updatedAt: nowPastDate() }));
  // Owner can replace with a strictly faster time
  await assertSucceeds(refA.update({ bestRaceMs: 81200, bestLapMs: 26300, carId: "vortex_rs", carName: "Vortex RS", updatedAt: nowPastDate() }));
  // Owner can delete own entry
  await assertSucceeds(refA.delete());
});
