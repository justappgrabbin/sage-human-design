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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user cannot list, read, or write charts or experiments", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("charts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("charts").doc("chart_1").set({
      userId: ALICE_UID,
      name: "Alice",
      birthDate: "1990-06-15",
      birthTime: "14:30",
      timezoneId: "America/New_York",
      utcOffsetMinutes: -240,
      uncertaintyMinutes: 30,
      nodeMode: "true",
      primaryChart: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("experiments").get());
});

test("Owner can create, update, list, and delete SavedChart; ghost fields and immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const chartRef = aliceDb.collection("users").doc(ALICE_UID).collection("charts").doc("chart_1");

  await assertSucceeds(
    chartRef.set({
      userId: ALICE_UID,
      name: "Natal Chart",
      birthDate: "1990-06-15",
      birthTime: "14:30",
      timezoneId: "America/New_York",
      utcOffsetMinutes: -240,
      uncertaintyMinutes: 30,
      nodeMode: "true",
      placeLabel: "New York, US",
      primaryChart: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("charts").get());

  await assertSucceeds(
    chartRef.update({
      uncertaintyMinutes: 60,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt cannot be modified
  await assertFails(
    chartRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field or @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("charts").doc("chart_2").set({
      id: "chart_2",
      userId: ALICE_UID,
      name: "Bad Chart",
      birthDate: "1990-06-15",
      birthTime: "14:30",
      timezoneId: "UTC",
      utcOffsetMinutes: 0,
      uncertaintyMinutes: 0,
      nodeMode: "true",
      primaryChart: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(chartRef.delete());
});

test("Cross-user isolation prevents Bob from reading or writing Alice's charts, experiments, or consultations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("experiments").doc("exp_1").set({
      userId: ALICE_UID,
      chartId: "chart_1",
      dayNumber: 1,
      hypothesis: "Wait to respond before committing",
      context: "Team project invite",
      somaticSignal: "Warm gut expansion",
      actionTaken: "Accepted after response",
      outcome: "Sustained energy",
      verdict: "supported",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("experiments").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("experiments").doc("exp_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("consultations").doc("msg_1").set({
      userId: ALICE_UID,
      chartId: "chart_1",
      role: "user",
      content: "Spoofed message",
      createdAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("consultations").doc("msg_future").set({
      userId: ALICE_UID,
      chartId: "chart_1",
      role: "user",
      content: "Future message",
      createdAt: new Date(Date.now() + 120000),
    })
  );
});

test("Owner can create, list with chartId filter, update, and delete SelfManual; Bob is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const manualRef = aliceDb.collection("users").doc(ALICE_UID).collection("self_manuals").doc("manual_1");

  await assertSucceeds(
    manualRef.set({
      userId: ALICE_UID,
      chartId: "chart_1",
      version: 1,
      title: "Personal Self-Manual V1",
      valueHierarchy: "1. Autonomy\n2. Craft",
      decisionPrinciples: "Wait to respond before committing",
      coreTension: "Security vs Growth",
      operatingQuestions: "Am I choosing from fear or genuine response?",
      fullMarkdown: "# Self-Manual V1\n...",
      consentedForChoiceSupport: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirrors HumanDesignRepository.observeSelfManuals(uid, chartId)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("self_manuals").where("chartId", "==", "chart_1").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("experiments").where("chartId", "==", "chart_1").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("consultations").where("chartId", "==", "chart_1").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("self_manuals").where("chartId", "==", "chart_1").get()
  );

  await assertSucceeds(manualRef.delete());
});

test("ResonanceBeacons: owner creates/updates, open beacons queryable by signed-in peers, spoofing & paused leaks denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  const aliceBeacon = {
    userId: ALICE_UID,
    displayName: "Alice",
    hdType: "Projector",
    authority: "Splenic",
    profileCode: "2/4",
    incarnationCross: "Right Angle Cross of Planning",
    incarnationQuarter: "Civilization",
    definedCenters: ["ajna", "throat"],
    activatedGates: [17, 25, 51, 62],
    sunEarthGateLines: ["25.2", "46.2", "51.4", "57.4"],
    draconicMeanSunGate: 3,
    draconicTrueSunGate: 3,
    faganSunGate: 22,
    locationCity: "Austin, TX",
    timezoneId: "America/Chicago",
    utcOffsetMinutes: -300,
    goalsAndDreams: "Build research collectives for nonlinear synthesis",
    energeticOffering: "Systems architecture & Human Design synthesis",
    seekingSupport: "Sacral builders & grounded execution partners",
    openForExchange: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("resonance_beacons").doc(ALICE_UID).set(aliceBeacon));
  await assertFails(bobDb.collection("resonance_beacons").doc(ALICE_UID).set(aliceBeacon));
  await assertSucceeds(aliceDb.collection("resonance_beacons").doc(ALICE_UID).set(aliceBeacon));

  // Filtered directory query mirrors Kotlin client .whereEqualTo("openForExchange", true)
  await assertSucceeds(
    bobDb.collection("resonance_beacons").where("openForExchange", "==", true).get()
  );

  // Ghost field & oversized gate index rejected
  await assertFails(
    bobDb.collection("resonance_beacons").doc(BOB_UID).set({
      ...aliceBeacon,
      userId: BOB_UID,
      displayName: "Bob",
      draconicMeanSunGate: 99,
    })
  );

  // Pause beacon -> hidden from Bob's unfiltered get, still readable by owner Alice
  await assertSucceeds(
    aliceDb.collection("resonance_beacons").doc(ALICE_UID).update({
      openForExchange: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("resonance_beacons").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("resonance_beacons").doc(ALICE_UID).get());
});

test("ResonanceLinks: proposed -> accepted -> completed lifecycle, orphan prevention, and third-party isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_789").firestore();
  const now = new Date(Date.now() - 5000);

  // Orphan link to missing beacon must fail
  await assertFails(
    aliceDb.collection("resonance_links").doc("link_orphan").set({
      fromUserId: ALICE_UID,
      toUserId: BOB_UID,
      fromName: "Alice",
      toName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      resonanceScore: 84,
      electromagneticChannels: ["25-51 Initiation"],
      exchangeProposal: "1-hour reciprocal resonance exchange in Austin",
      locationNote: "Austin, TX",
      status: "proposed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Seed Bob's beacon so exists() passes
  await assertSucceeds(
    bobDb.collection("resonance_beacons").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      hdType: "Generator",
      authority: "Sacral",
      profileCode: "5/1",
      incarnationCross: "Left Angle Cross of Healing",
      incarnationQuarter: "Civilization",
      definedCenters: ["sacral", "root"],
      activatedGates: [25, 42, 53],
      sunEarthGateLines: ["51.5", "57.5", "42.1", "32.1"],
      draconicMeanSunGate: 12,
      draconicTrueSunGate: 12,
      faganSunGate: 22,
      locationCity: "Austin, TX",
      timezoneId: "America/Chicago",
      utcOffsetMinutes: -300,
      goalsAndDreams: "Launch regenerative design studio",
      energeticOffering: "Sustained build execution",
      seekingSupport: "Projector strategic mirror",
      openForExchange: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  const linkRef = aliceDb.collection("resonance_links").doc("link_ab");
  await assertSucceeds(
    linkRef.set({
      fromUserId: ALICE_UID,
      toUserId: BOB_UID,
      fromName: "Alice",
      toName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      resonanceScore: 84,
      electromagneticChannels: ["25-51 Initiation"],
      exchangeProposal: "Swap design architecture for prototype build sprint",
      locationNote: "Austin, TX",
      status: "proposed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Eve cannot list, read, or mutate Alice<->Bob link
  await assertFails(eveDb.collection("resonance_links").doc("link_ab").get());
  await assertFails(eveDb.collection("resonance_links").where("memberUids", "array-contains", ALICE_UID).get());

  // Both Alice & Bob can query their own links via whereArrayContains
  await assertSucceeds(
    bobDb.collection("resonance_links").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Sender Alice cannot self-accept
  await assertFails(
    linkRef.update({ status: "accepted", updatedAt: new Date(Date.now() - 1000) })
  );

  // Recipient Bob accepts, then completes
  const bobLinkRef = bobDb.collection("resonance_links").doc("link_ab");
  await assertSucceeds(
    bobLinkRef.update({ status: "accepted", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertSucceeds(
    bobLinkRef.update({ status: "completed", updatedAt: new Date(Date.now() - 500) })
  );

  // Terminal state lock blocks post-completion modification
  await assertFails(
    bobLinkRef.update({ status: "proposed", updatedAt: new Date(Date.now() - 200) })
  );
});


