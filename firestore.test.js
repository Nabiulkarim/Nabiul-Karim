const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";

const PRIMARY_ADMIN_UID = "uid_primary_admin";
const PRIMARY_ADMIN_PHONE = "+919830011223";

const SITE_CTRL_UID = "uid_site_ctrl";
const SITE_CTRL_PHONE = "+919830044556";

const AUDITOR_UID = "uid_auditor";
const AUDITOR_PHONE = "+919830077889";

const WORKER_RAMESH_UID = "uid_ramesh";
const WORKER_RAMESH_PHONE = "+919874100101";

const OUTSIDER_UID = "uid_outsider";
const OUTSIDER_PHONE = "+919999900000";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ts() {
  return new Date(Date.now() - 1000);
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

async function seedWorkspaceWithRoles() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("meta").doc("workspace").set({
      initialized: true,
      primaryAdminPhone: PRIMARY_ADMIN_PHONE,
      updatedAt: ts(),
    });
    await db.collection("authorized_controllers").doc(PRIMARY_ADMIN_PHONE).set({
      controllerId: "ctrl-suman",
      name: "Suman Chatterjee",
      mobile: "9830011223",
      phoneE164: PRIMARY_ADMIN_PHONE,
      role: "PRIMARY_ADMIN",
      employeeId: "KH-C001",
      updatedAt: ts(),
    });
    await db.collection("authorized_controllers").doc(SITE_CTRL_PHONE).set({
      controllerId: "ctrl-anirban",
      name: "Anirban Das",
      mobile: "9830044556",
      phoneE164: SITE_CTRL_PHONE,
      role: "SITE_CONTROLLER",
      employeeId: "KH-C002",
      updatedAt: ts(),
    });
    await db.collection("authorized_controllers").doc(AUDITOR_PHONE).set({
      controllerId: "ctrl-auditor",
      name: "Debashis Roy",
      mobile: "9830077889",
      phoneE164: AUDITOR_PHONE,
      role: "VIEWER_AUDITOR",
      employeeId: "KH-C003",
      updatedAt: ts(),
    });
    await db.collection("worker_phones").doc(WORKER_RAMESH_PHONE).set({
      workerId: "wrk-ramesh",
      mobile: "9874100101",
      phoneE164: WORKER_RAMESH_PHONE,
      updatedAt: ts(),
    });
    await db.collection("workers").doc("wrk-ramesh").set({
      name: "Ramesh Mondal",
      role: "Carpenter",
      mobile: "9874100101",
      hourlyRate: 15.0,
      isCheckedIn: false,
      activeCheckInLocation: "",
      lastUpdatedBy: "Suman Chatterjee",
      employeeId: "KH-W001",
      photoUri: "preset:artisan_1",
      createdAt: 1700000000000,
      updatedAt: ts(),
    });
    await db.collection("workers").doc("wrk-karim").set({
      name: "Karim Sheikh",
      role: "Electrician",
      mobile: "9874100202",
      hourlyRate: 120.0,
      isCheckedIn: true,
      activeStartTime: 1700001000000,
      activeRateApplied: 120.0,
      activeRecordedById: "ctrl-suman",
      activeRecordedByName: "Suman Chatterjee",
      activeCheckInLocation: "22.5726, 88.3639",
      lastUpdatedBy: "Suman Chatterjee",
      employeeId: "KH-W002",
      photoUri: "preset:electrician",
      createdAt: 1700000000000,
      updatedAt: ts(),
    });
    await db.collection("work_logs").doc("log-ramesh-1").set({
      workerId: "wrk-ramesh",
      workerName: "Ramesh Mondal",
      startTime: 1700000000000,
      endTime: 1700036000000,
      durationMillis: 36000000,
      rateApplied: 12.0,
      earnedAmount: 120.0,
      recordedById: "ctrl-suman",
      recordedByName: "Suman Chatterjee",
      checkInLocation: "22.5726, 88.3639",
      checkOutLocation: "22.5726, 88.3639",
      note: "Door frame",
      updatedAt: ts(),
    });
    await db.collection("payments").doc("pay-ramesh-1").set({
      workerId: "wrk-ramesh",
      workerName: "Ramesh Mondal",
      amount: 150.0,
      mode: "Cash",
      paymentDate: 1700050000000,
      note: "Advance",
      recordedById: "ctrl-suman",
      recordedByName: "Suman Chatterjee",
      updatedAt: ts(),
    });
  });
}

test("Public users can read public ledger collections, but are denied writes and private auth tables", async () => {
  await seedWorkspaceWithRoles();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Public ledger reads succeed
  await assertSucceeds(unauthDb.collection("workers").get());
  await assertSucceeds(unauthDb.collection("work_logs").get());
  await assertSucceeds(unauthDb.collection("payments").get());
  await assertSucceeds(unauthDb.collection("rate_changes").get());

  // Private controller/auth mappings remain hidden
  await assertFails(unauthDb.collection("controllers").get());
  await assertFails(unauthDb.collection("authorized_controllers").get());
  await assertFails(unauthDb.collection("worker_phones").get());
  await assertFails(unauthDb.collection("meta").doc("workspace").get());

  // Public writes are strictly denied everywhere
  await assertFails(
    unauthDb.collection("payments").doc("pay-public-tamper").set({
      workerId: "wrk-ramesh",
      workerName: "Ramesh Mondal",
      amount: 999.0,
      mode: "Cash",
      paymentDate: 1700060000000,
      note: "Tamper",
      recordedById: "ctrl-suman",
      recordedByName: "Suman",
      updatedAt: ts(),
    })
  );
  await assertFails(
    unauthDb.collection("workers").doc("wrk-ramesh").update({
      hourlyRate: 999.0,
      updatedAt: ts(),
    })
  );
  await assertFails(unauthDb.collection("workers").doc("wrk-ramesh").delete());
});

test("First phone-authenticated user can atomically bootstrap empty workspace as PRIMARY_ADMIN", async () => {
  const adminDb = testEnv.authenticatedContext(PRIMARY_ADMIN_UID, { phone_number: PRIMARY_ADMIN_PHONE }).firestore();
  const batch = adminDb.batch();
  batch.set(adminDb.collection("meta").doc("workspace"), {
    initialized: true,
    primaryAdminPhone: PRIMARY_ADMIN_PHONE,
    updatedAt: ts(),
  });
  batch.set(adminDb.collection("authorized_controllers").doc(PRIMARY_ADMIN_PHONE), {
    controllerId: "ctrl-suman",
    name: "Suman Chatterjee",
    mobile: "9830011223",
    phoneE164: PRIMARY_ADMIN_PHONE,
    role: "PRIMARY_ADMIN",
    employeeId: "KH-C001",
    updatedAt: ts(),
  });
  batch.set(adminDb.collection("controllers").doc("ctrl-suman"), {
    name: "Suman Chatterjee",
    mobile: "9830011223",
    employeeId: "KH-C001",
    role: "PRIMARY_ADMIN",
    photoUri: "preset:supervisor_1",
    createdAt: 1700000000000,
    updatedAt: ts(),
  });
  await assertSucceeds(batch.commit());
});

test("RBAC: Primary Admin manages controllers, Site Controller updates workers/logs/payments, Auditor is read-only", async () => {
  await seedWorkspaceWithRoles();
  const primaryDb = testEnv.authenticatedContext(PRIMARY_ADMIN_UID, { phone_number: PRIMARY_ADMIN_PHONE }).firestore();
  const siteDb = testEnv.authenticatedContext(SITE_CTRL_UID, { phone_number: SITE_CTRL_PHONE }).firestore();
  const auditorDb = testEnv.authenticatedContext(AUDITOR_UID, { phone_number: AUDITOR_PHONE }).firestore();

  // Primary Admin can add controller
  await assertSucceeds(
    primaryDb.collection("authorized_controllers").doc("+919830099999").set({
      controllerId: "ctrl-4",
      name: "Controller 4",
      mobile: "9830099999",
      phoneE164: "+919830099999",
      role: "SITE_CONTROLLER",
      employeeId: "KH-C004",
      updatedAt: ts(),
    })
  );

  // Site Controller cannot add authorized controllers
  await assertFails(
    siteDb.collection("authorized_controllers").doc("+919830088888").set({
      controllerId: "ctrl-5",
      name: "Rogue Ctrl",
      mobile: "9830088888",
      phoneE164: "+919830088888",
      role: "PRIMARY_ADMIN",
      employeeId: "KH-C005",
      updatedAt: ts(),
    })
  );

  // Site Controller CAN record payments & check-ins
  await assertSucceeds(
    siteDb.collection("payments").doc("pay-new-1").set({
      workerId: "wrk-ramesh",
      workerName: "Ramesh Mondal",
      amount: 500.0,
      mode: "UPI",
      paymentDate: 1700060000000,
      note: "UPI pay",
      recordedById: "ctrl-anirban",
      recordedByName: "Anirban Das",
      updatedAt: ts(),
    })
  );

  // Auditor CAN read workers/logs/payments, CANNOT write
  await assertSucceeds(auditorDb.collection("workers").get());
  await assertSucceeds(auditorDb.collection("payments").get());
  await assertFails(
    auditorDb.collection("payments").doc("pay-auditor").set({
      workerId: "wrk-ramesh",
      workerName: "Ramesh Mondal",
      amount: 100.0,
      mode: "Cash",
      paymentDate: 1700060000000,
      note: "Attempt",
      recordedById: "ctrl-auditor",
      recordedByName: "Debashis Roy",
      updatedAt: ts(),
    })
  );
});

test("Worker self-service: verified worker can update ONLY own photoUri and cannot modify wages or other records", async () => {
  await seedWorkspaceWithRoles();
  const rameshDb = testEnv.authenticatedContext(WORKER_RAMESH_UID, { phone_number: WORKER_RAMESH_PHONE }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, { phone_number: OUTSIDER_PHONE }).firestore();

  // Ramesh can read his own doc and filtered queries
  await assertSucceeds(rameshDb.collection("workers").doc("wrk-ramesh").get());
  await assertSucceeds(rameshDb.collection("work_logs").where("workerId", "==", "wrk-ramesh").get());
  await assertSucceeds(rameshDb.collection("payments").where("workerId", "==", "wrk-ramesh").get());

  // Ramesh can update ONLY his own photoUri
  await assertSucceeds(
    rameshDb.collection("workers").doc("wrk-ramesh").update({
      photoUri: "preset:artisan_2",
      updatedAt: ts(),
    })
  );

  // Ramesh CANNOT change his own hourlyRate or Karim's photoUri
  await assertFails(
    rameshDb.collection("workers").doc("wrk-ramesh").update({
      hourlyRate: 999.0,
      updatedAt: ts(),
    })
  );
  await assertFails(
    rameshDb.collection("workers").doc("wrk-karim").update({
      photoUri: "preset:artisan_2",
      updatedAt: ts(),
    })
  );

  // Outsider CANNOT modify workers or read private controller collections
  await assertFails(
    outsiderDb.collection("workers").doc("wrk-ramesh").update({
      photoUri: "preset:artisan_2",
      updatedAt: ts(),
    })
  );
  await assertFails(outsiderDb.collection("controllers").get());
  await assertFails(outsiderDb.collection("authorized_controllers").get());
});

test("Public remote config allows public reads, Primary Admin updates, and rejects invalid URLs or non-admin writes", async () => {
  await seedWorkspaceWithRoles();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const primaryDb = testEnv.authenticatedContext(PRIMARY_ADMIN_UID, { phone_number: PRIMARY_ADMIN_PHONE }).firestore();
  const siteDb = testEnv.authenticatedContext(SITE_CTRL_UID, { phone_number: SITE_CTRL_PHONE }).firestore();

  await assertSucceeds(
    primaryDb.collection("public_config").doc("site").set({
      siteTitle: "KajHisab Live",
      siteSubtitle: "Kolkata Site",
      noticeText: "Sunday payout at 5 PM",
      latestVersionCode: 3,
      updateUrl: "https://example.com/kajhisab.apk",
      updateMessage: "New update available",
      updatedAt: ts(),
    })
  );

  // Public can read site config
  await assertSucceeds(unauthDb.collection("public_config").doc("site").get());

  // Unauthenticated and Site Controller writes are denied
  await assertFails(
    unauthDb.collection("public_config").doc("site").set({
      noticeText: "Hacked",
    })
  );
  await assertFails(
    siteDb.collection("public_config").doc("site").set({
      noticeText: "Unauthorized",
    })
  );

  // Non-HTTPS updateUrl rejected
  await assertFails(
    primaryDb.collection("public_config").doc("site").set({
      updateUrl: "javascript:alert(1)",
    })
  );
});
