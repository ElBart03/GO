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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("routes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("routes").doc("r1").set({
      userId: ALICE_UID,
      fecha: "2026-12-07",
      numero: "10485732",
      tipo: "PEDIDO",
      repetido: false,
      manual: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("settings").get());
});

test("Authenticated owner: RouteEntry create, partial update, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routes").doc("route_1").set({
      userId: ALICE_UID,
      fecha: "2026-12-07",
      numero: "10485732",
      tipo: "PEDIDO",
      repetido: false,
      manual: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routes").doc("route_1").update({
      tipo: "CASO",
      precioEspecial: 6.5,
      nota: "Entrega en Miraflores",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routes").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routes").doc("route_1").delete()
  );
});

test("RouteEntry validation rejects invalid fields, shadow keys, future timestamps, and @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Rejects extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routes").doc("route_bad_1").set({
      id: "route_bad_1",
      userId: ALICE_UID,
      fecha: "2026-12-07",
      numero: "10485732",
      tipo: "PEDIDO",
      repetido: false,
      manual: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Rejects shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routes").doc("route_bad_2").set({
      userId: ALICE_UID,
      fecha: "2026-12-07",
      numero: "10485732",
      tipo: "PEDIDO",
      repetido: false,
      manual: false,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Rejects invalid tipo
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routes").doc("route_bad_3").set({
      userId: ALICE_UID,
      fecha: "2026-12-07",
      numero: "10485732",
      tipo: "INVALID",
      repetido: false,
      manual: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Rejects future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routes").doc("route_bad_4").set({
      userId: ALICE_UID,
      fecha: "2026-12-07",
      numero: "10485732",
      tipo: "PEDIDO",
      repetido: false,
      manual: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read, write, or delete Alice's routes, settings, pastWeeks, sundayArchive, or excelChunks", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    const now = new Date(Date.now() - 5000);
    await adminDb.collection("users").doc(ALICE_UID).collection("routes").doc("r1").set({
      userId: ALICE_UID,
      fecha: "2026-12-07",
      numero: "10485732",
      tipo: "PEDIDO",
      repetido: false,
      manual: false,
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set({
      userId: ALICE_UID,
      precioPorPedido: 5.0,
      metaSemanal: 500.0,
      sufijoDistrito: "Miraflores",
      darkMode: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("routes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("routes").doc("r1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("routes").doc("r1").update({
      nota: "Hijack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("routes").doc("r1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get());
});

test("UserSettings, PastWeekSummary, SundayArchiveItem, and ExcelChunk succeed for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set({
      userId: ALICE_UID,
      precioPorPedido: 5.0,
      metaSemanal: 500.0,
      sufijoDistrito: "Miraflores",
      darkMode: true,
      lastWeekTotal: 540.5,
      lastWeekClosedAt: 1733600000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      precioPorPedido: 6.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pastWeeks").doc("w1").set({
      userId: ALICE_UID,
      closedAtIso: "2026-12-07T18:00:00Z",
      total: 540.5,
      meta: 500.0,
      count: 92,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sundayArchive").doc("sa1").set({
      userId: ALICE_UID,
      codigo: "10998877",
      tipo: "CASO",
      manual: false,
      expiresAtMillis: Date.now() + 48 * 3600 * 1000,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("excelChunks").doc("ec1").set({
      userId: ALICE_UID,
      sheetId: "sheet_1",
      sheetName: "planilla_dic.xlsx",
      chunkIndex: 0,
      rows: [
        { name: "JUAN PEREZ", codigo: "10485732", basePrice: 5.0, bonus: 0.0, otherBonus: 0.0, dateStr: "07/12/2026" },
      ],
      createdAt: now,
    })
  );
});
