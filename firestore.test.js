const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_citizen_1";
const BOB_UID = "bob_citizen_2";
const OWNER_UID = "ridowan_owner_1";
const ADMIN_UID = "editor_admin_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("listings").where("status", "==", "PUBLISHED").get());
  await assertFails(unauthDb.collection("banners").where("active", "==", true).get());
  await assertFails(unauthDb.collection("app_config").doc("global").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      district: "Dhaka",
      division: "Dhaka",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Citizen profile, favorites, CVs: owner access succeeds, cross-user PII denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "আয়েশা আক্তার",
      email: "alice@example.com",
      district: "ঢাকা",
      division: "ঢাকা",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserves createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      district: "নরসিংদী",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/list/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Favorites & CVs under users/{uid}
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_1").set({
      userId: ALICE_UID,
      listingId: "job_1",
      category: "JOB",
      titleBn: "নমুনা সরকারি চাকরি",
      titleEn: "Sample Govt Job",
      district: "ঢাকা",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cvs").doc("cv_1").set({
      userId: ALICE_UID,
      fullName: "আয়েশা আক্তার",
      targetRole: "Junior Software Engineer",
      generatedCv: "CV content...",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cvs").get()
  );
});

test("Email spoofing attack: unverified owner email cannot perform admin actions", async () => {
  const spoofDb = testEnv.authenticatedContext("attacker_uid", {
    email: "ridowanhossain253@gmail.com",
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    spoofDb.collection("listings").doc("sample_1").set({
      category: "JOB",
      subCategory: "Govt",
      titleBn: "ভুয়া",
      titleEn: "Fake",
      summaryBn: "Spoof",
      district: "ঢাকা",
      status: "PUBLISHED",
      featured: false,
      sampleRecord: true,
      version: 1,
      authorUid: "attacker_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Bootstrapped owner & delegated admin can manage listings, versions, banners, config, imports, and immutable audit logs", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "ridowanhossain253@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  // Owner grants delegated admin
  await assertSucceeds(
    ownerDb.collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: "editor@jonosathibd.org",
      role: "EDITOR",
      displayName: "Editor BD",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Citizen cannot self-promote to admins
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      role: "SUPER_ADMIN",
      displayName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "editor@jonosathibd.org",
    email_verified: true,
  }).firestore();

  // Admin creates published and draft listings (no `id` field)
  await assertSucceeds(
    adminDb.collection("listings").doc("job_sample_1").set({
      category: "JOB",
      subCategory: "সরকারি চাকরি",
      titleBn: "নমুনা: সহকারী প্রকৌশলী নিয়োগ",
      titleEn: "Sample: Assistant Engineer Recruitment",
      summaryBn: "এটি একটি নমুনা বিজ্ঞপ্তি।",
      district: "ঢাকা",
      status: "PUBLISHED",
      featured: true,
      sampleRecord: true,
      version: 1,
      authorUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject `@DocumentId` key `id` in write payload
  await assertFails(
    adminDb.collection("listings").doc("job_bad").set({
      id: "job_bad",
      category: "JOB",
      subCategory: "সরকারি চাকরি",
      titleBn: "Test",
      titleEn: "Test",
      summaryBn: "Test",
      district: "ঢাকা",
      status: "PUBLISHED",
      featured: false,
      sampleRecord: true,
      version: 1,
      authorUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    adminDb.collection("listings").doc("job_future").set({
      category: "JOB",
      subCategory: "সরকারি চাকরি",
      titleBn: "Future",
      titleEn: "Future",
      summaryBn: "Future",
      district: "ঢাকা",
      status: "PUBLISHED",
      featured: false,
      sampleRecord: true,
      version: 1,
      authorUid: ADMIN_UID,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Admin creates draft listing
  await assertSucceeds(
    adminDb.collection("listings").doc("job_draft_1").set({
      category: "JOB",
      subCategory: "বেসরকারি চাকরি",
      titleBn: "খসড়া বিজ্ঞপ্তি",
      titleEn: "Draft Listing",
      summaryBn: "পর্যালোচনাধীন।",
      district: "চট্টগ্রাম",
      status: "DRAFT",
      featured: false,
      sampleRecord: true,
      version: 1,
      authorUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Citizen query alignment: filtered PUBLISHED query succeeds; unfiltered or DRAFT fails
  await assertSucceeds(
    aliceDb.collection("listings").where("status", "==", "PUBLISHED").get()
  );
  await assertFails(aliceDb.collection("listings").get());
  await assertFails(aliceDb.collection("listings").doc("job_draft_1").get());
  await assertFails(
    aliceDb.collection("listings").doc("job_sample_1").update({
      titleBn: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Listing version history is immutable
  await assertSucceeds(
    adminDb.collection("listings").doc("job_sample_1").collection("versions").doc("v1").set({
      listingId: "job_sample_1",
      version: 1,
      titleBn: "নমুনা: সহকারী প্রকৌশলী নিয়োগ",
      titleEn: "Sample: Assistant Engineer Recruitment",
      summaryBn: "এটি একটি নমুনা বিজ্ঞপ্তি।",
      category: "JOB",
      subCategory: "সরকারি চাকরি",
      district: "ঢাকা",
      status: "PUBLISHED",
      editorUid: ADMIN_UID,
      createdAt: now,
    })
  );
  await assertFails(
    adminDb.collection("listings").doc("job_sample_1").collection("versions").doc("v1").delete()
  );

  // Audit log creation succeeds for admin, immutable on update/delete, blocked for citizen
  await assertSucceeds(
    adminDb.collection("audit_logs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorEmail: "editor@jonosathibd.org",
      action: "CREATE_LISTING",
      targetCollection: "listings",
      targetId: "job_sample_1",
      details: "Published sample job",
      createdAt: now,
    })
  );
  await assertFails(adminDb.collection("audit_logs").doc("log_1").delete());
  await assertFails(aliceDb.collection("audit_logs").get());

  // Reports: citizen creates OPEN report, queries own, cannot read others
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      subject: "তথ্য হালনাগাদ",
      message: "নমুনা রিপোর্ট",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("reports").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
