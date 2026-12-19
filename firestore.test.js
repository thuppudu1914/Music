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
const ADMIN_EMAIL = "srinuthuppudu19@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("songs").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("reports").doc("rep_1").get());
});

test("User profile isolation and valid partial updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "Telugu",
      lyricsFontScale: 1.0,
      darkMode: true,
      audioQuality: "High",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      audioQuality: "Lossless",
      darkMode: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      audioQuality: "FakeInvalid",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner playlists, favorites, and history isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("te_vennela_raagam").set({
      songId: "te_vennela_raagam",
      title: "Vennela Raagam",
      artist: "Kavyasri Rao",
      language: "Telugu",
      addedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set({
      name: "Telugu Night",
      description: "Calm melodies",
      coverKey: "telugu_lamps",
      songIds: ["te_vennela_raagam"],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").update({
      songIds: ["te_vennela_raagam", "hi_chaandni_dil"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").delete());
});

test("Catalog read requires PUBLIC visibility filter; writes restricted to verified admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 5000);
  const songPayload = {
    ownerId: "admin_1",
    visibility: "PUBLIC",
    title: "Vennela Raagam",
    artist: "Kavyasri Rao",
    album: "Godavari Nights",
    movie: "Godavari Nights",
    musicDirector: "Raghavendra M",
    language: "Telugu",
    category: "Melody",
    durationMs: 52000,
    coverKey: "telugu_lamps",
    streamUrl: "",
    audioPreset: "telugu_raga",
    playCount: 1000,
    releaseYear: 2026,
    atmosAvailable: false,
    sourceFormat: "Stereo PCM · 44.1 kHz",
    lyricsLines: [],
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(aliceDb.collection("songs").doc("s1").set({ ...songPayload, ownerId: ALICE_UID }));
  await assertFails(spoofAdminDb.collection("songs").doc("s1").set({ ...songPayload, ownerId: "spoof_1" }));
  await assertSucceeds(adminDb.collection("songs").doc("s1").set(songPayload));

  // Aligned PUBLIC query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("songs").where("visibility", "==", "PUBLIC").get());
  await assertFails(aliceDb.collection("songs").get());
});

test("Reports allow owner create/read and admin resolution", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 4000);
  await assertSucceeds(
    aliceDb.collection("reports").doc("r1").set({
      userId: ALICE_UID,
      songId: "hi_chaandni_dil",
      songTitle: "Chaandni Dil Ki",
      reason: "Telugu Translation Fix",
      details: "Line 2 phrasing",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("reports").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("reports").doc("r1").get());
  await assertFails(aliceDb.collection("reports").doc("r1").update({ status: "RESOLVED", updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(adminDb.collection("reports").doc("r1").update({ status: "RESOLVED", updatedAt: new Date(Date.now() - 1000) }));
});
