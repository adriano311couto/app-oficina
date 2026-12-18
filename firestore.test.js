const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "adriano311amanda@gmail.com";
const USER_UID = "user_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validConfig(overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    configVersion: 1,
    appName: "AutoGest",
    tagline: "PLATAFORMA MULTI-OFICINAS",
    primaryColorHex: "#EA580C",
    secondaryColorHex: "#0284C7",
    defaultThemeMode: "SYSTEM",
    announcementEnabled: true,
    announcementTitle: "Atualizacao Disponivel",
    announcementMessage: "Nova interface publicada para todas as oficinas.",
    announcementSeverity: "INFO",
    maintenanceMode: false,
    maintenanceMessage: "Sistema em manutencao programada.",
    loginNoticeText: "Acesso exclusivo para usuarios autorizados.",
    showWorkshopBadge: true,
    lastChangeSummary: "Publicacao inicial da interface",
    updatedByName: "Administrador",
    updatedByUid: ADMIN_UID,
    createdAt: past,
    updatedAt: past,
    ...overrides,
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

test("Public devices: can get /app_config/global but cannot list or write", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("app_config")
      .doc("global")
      .set(validConfig());
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("app_config").doc("global").get());
  await assertFails(unauthDb.collection("app_config").get());
  await assertFails(unauthDb.collection("app_config").doc("other").get());
  await assertFails(
    unauthDb
      .collection("app_config")
      .doc("global")
      .update({ appName: "Hacked", configVersion: 2 })
  );
  await assertFails(unauthDb.collection("app_config").doc("global").delete());
});

test("Verified admin: can create and monotonically update /app_config/global", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const initialCreated = new Date(Date.now() - 10000);
  await assertSucceeds(
    adminDb
      .collection("app_config")
      .doc("global")
      .set(validConfig({ createdAt: initialCreated, updatedAt: initialCreated }))
  );

  // Partial update mirroring Kotlin runTransaction update map
  await assertSucceeds(
    adminDb
      .collection("app_config")
      .doc("global")
      .update({
        configVersion: 2,
        appName: "AutoGest Pro",
        primaryColorHex: "#0284C7",
        lastChangeSummary: "Nova cor azul e nome Pro",
        updatedByName: "Administrador",
        updatedByUid: ADMIN_UID,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject non-increasing configVersion
  await assertFails(
    adminDb.collection("app_config").doc("global").update({
      configVersion: 2,
      appName: "Replayed",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    adminDb.collection("app_config").doc("global").update({
      configVersion: 3,
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject delete even by admin
  await assertFails(adminDb.collection("app_config").doc("global").delete());
});

test("Security: unverified admin email, non-admin users, invalid hex, ghost fields, future timestamps are rejected", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext(USER_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  await assertFails(
    spoofedAdminDb
      .collection("app_config")
      .doc("global")
      .set(validConfig({ updatedByUid: USER_UID }))
  );

  const regularDb = testEnv
    .authenticatedContext(USER_UID, {
      email: "user@example.com",
      email_verified: true,
    })
    .firestore();
  await assertFails(
    regularDb
      .collection("app_config")
      .doc("global")
      .set(validConfig({ updatedByUid: USER_UID }))
  );

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Invalid color hex
  await assertFails(
    adminDb
      .collection("app_config")
      .doc("global")
      .set(validConfig({ primaryColorHex: "orange" }))
  );

  // Ghost field injection
  await assertFails(
    adminDb
      .collection("app_config")
      .doc("global")
      .set(validConfig({ extraGhostField: true }))
  );

  // Future timestamp
  await assertFails(
    adminDb
      .collection("app_config")
      .doc("global")
      .set(validConfig({ updatedAt: new Date(Date.now() + 60000) }))
  );

  // Wrong updatedByUid
  await assertFails(
    adminDb
      .collection("app_config")
      .doc("global")
      .set(validConfig({ updatedByUid: USER_UID }))
  );
});

test("Admins collection: read-own only, no client writes or listing", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
    });
  });

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const userDb = testEnv
    .authenticatedContext(USER_UID, {
      email: "user@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(adminDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(userDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(adminDb.collection("admins").get());
  await assertFails(
    userDb.collection("admins").doc(USER_UID).set({ uid: USER_UID })
  );
});
