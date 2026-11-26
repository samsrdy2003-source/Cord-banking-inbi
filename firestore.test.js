const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DOSEN_UID = "dosen_uid_001";
const DOSEN_EMAIL = "samsrdy2003@gmail.com";
const STUDENT_A_UID = "student_a_101";
const STUDENT_A_EMAIL = "mhs.a@inbi.ac.id";
const STUDENT_B_UID = "student_b_202";
const STUDENT_B_EMAIL = "mhs.b@inbi.ac.id";
const CLASS_ID = "INBI-PBS-2026";
const CUSTOM_CLASS_ID = "PBS-4A-2026";

const SALT_1 = "11223344556677889900aabbccddeeff";
const HASH_1 = crypto.createHash("sha256").update(`${SALT_1}:INBI-KEY-2026`).digest("hex");
const HASH_2 = crypto.createHash("sha256").update(`${SALT_1}:NEW-KEY-999`).digest("hex");

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validClassRoomPayload(
  ownerId,
  classCode = CLASS_ID,
  { appKeyShared = true, accessKeySalt = SALT_1, accessKeyHash = HASH_1 } = {},
  ts = new Date(Date.now() - 2000)
) {
  return {
    ownerId,
    classCode,
    sessionTitle: "Praktikum Dual Core Banking Syariah & Konvensional INBI",
    lecturerName: "Dosen Pengampu INBI",
    activeScenario: "Sesi 1: Syariah (PSAK) & Konvensional (SAK)",
    appDownloadLink: "https://ais-pre-j64riot64as6a4mrqo7wln-902308588859.asia-northeast1.run.app",
    approvalRequired: true,
    roleplayOpen: true,
    appKeyShared,
    accessKeySalt,
    accessKeyHash,
    accessKeyHint: "Minta sandi ke Dosen",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validJoinRequestPayload(
  studentUid,
  studentEmail,
  verifiedKeyHash = HASH_1,
  classId = CLASS_ID,
  classOwnerId = DOSEN_UID,
  ts = new Date(Date.now() - 2000)
) {
  return {
    userId: studentUid,
    classId,
    classOwnerId,
    studentName: "Siti Rahma",
    studentEmail,
    nim: "202401001",
    requestedRole: "TELLER",
    assignedRole: "TELLER",
    devicePlatform: "Web / Komputer",
    status: "PENDING",
    verifiedKeyHash,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLedgerPayload(classId = CLASS_ID, classOwnerId = DOSEN_UID, ts = new Date(Date.now() - 2000)) {
  return {
    classId,
    classOwnerId,
    customers: [{ cif: "CIF-2026-0001", accountNumber: "7100123456", fullName: "Siti Aminah", balance: 12500000 }],
    transactions: [{ refNo: "TRX-INBI-1001", amount: 12500000 }],
    financings: [],
    journalEntries: [{ id: "j1", debit: 12500000, credit: 0 }, { id: "j2", debit: 0, credit: 12500000 }],
    bosmRequests: [],
    nextCifSeq: 3,
    nextAccountSeq: 7100800101,
    nextTxSeq: 1005,
    nextContractSeq: 2,
    convCustomers: [{ cif: "CIF-KONV-0001", accountNumber: "1100123456", fullName: "Budi Santoso", balance: 15000000 }],
    convTransactions: [{ refNo: "TRX-KONV-2001", amount: 15000000 }],
    convCredits: [],
    convJournals: [{ id: "jk1", debit: 15000000, credit: 0 }, { id: "jk2", debit: 0, credit: 15000000 }],
    convNextCifSeq: 3,
    convNextAccountSeq: 1100800101,
    convNextTxSeq: 2005,
    convNextContractSeq: 2,
    lastUpdatedByEmail: DOSEN_EMAIL,
    lastUpdatedByRole: "DOSEN",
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("class_rooms").doc(CLASS_ID).get());
  await assertFails(unauthDb.collection("class_rooms").get());
  await assertFails(
    unauthDb.collection("class_rooms").doc(CLASS_ID).set(validClassRoomPayload(DOSEN_UID))
  );
});

test("Official class room INBI-PBS-2026 cannot be hijacked by student or spoofed unverified email", async () => {
  const studentDb = testEnv
    .authenticatedContext(STUDENT_A_UID, { email: STUDENT_A_EMAIL, email_verified: true })
    .firestore();
  await assertFails(
    studentDb.collection("class_rooms").doc(CLASS_ID).set(validClassRoomPayload(STUDENT_A_UID))
  );

  const spoofedDosenDb = testEnv
    .authenticatedContext("spoof_uid", { email: DOSEN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(
    spoofedDosenDb.collection("class_rooms").doc(CLASS_ID).set(validClassRoomPayload("spoof_uid"))
  );

  const dosenDb = testEnv
    .authenticatedContext(DOSEN_UID, { email: DOSEN_EMAIL, email_verified: true })
    .firestore();
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).set(validClassRoomPayload(DOSEN_UID))
  );
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).collection("ledgers").doc("main").set(validLedgerPayload())
  );
});

test("Lecturer app lock & password verification gate student join requests and ledger access", async () => {
  const dosenDb = testEnv
    .authenticatedContext(DOSEN_UID, { email: DOSEN_EMAIL, email_verified: true })
    .firestore();
  const studentADb = testEnv
    .authenticatedContext(STUDENT_A_UID, { email: STUDENT_A_EMAIL, email_verified: true })
    .firestore();

  // Initially Dosen keeps appKeyShared = false (locked!)
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).set(
      validClassRoomPayload(DOSEN_UID, CLASS_ID, { appKeyShared: false })
    )
  );
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).collection("ledgers").doc("main").set(validLedgerPayload())
  );

  // Student A cannot join while appKeyShared == false
  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID)
      .set(validJoinRequestPayload(STUDENT_A_UID, STUDENT_A_EMAIL, HASH_1))
  );

  // Dosen unlocks and shares the key
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).update({
      appKeyShared: true,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Wrong password hash fails
  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID)
      .set(validJoinRequestPayload(STUDENT_A_UID, STUDENT_A_EMAIL, HASH_2))
  );

  // Correct password hash succeeds as PENDING
  await assertSucceeds(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID)
      .set(validJoinRequestPayload(STUDENT_A_UID, STUDENT_A_EMAIL, HASH_1))
  );

  // Before Dosen ACC, ledger read/write fails
  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("ledgers").doc("main").get()
  );

  // Dosen ACCs Student A
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID).update({
      status: "APPROVED",
      assignedRole: "TELLER",
      reviewerNote: "ACC Dosen",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Student A can read and update dual Syariah/Konvensional ledger
  await assertSucceeds(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("ledgers").doc("main").get()
  );
  await assertSucceeds(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("ledgers").doc("main").update({
      convNextTxSeq: 2006,
      lastUpdatedByEmail: STUDENT_A_EMAIL,
      lastUpdatedByRole: "TLR",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // When Dosen rotates the password (HASH_2), Student A with old HASH_1 is immediately locked out!
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).update({
      accessKeyHash: HASH_2,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("ledgers").doc("main").get()
  );
  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("ledgers").doc("main").update({
      convNextTxSeq: 2007,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Student join request PII isolation and anti-spoofing", async () => {
  const dosenDb = testEnv
    .authenticatedContext(DOSEN_UID, { email: DOSEN_EMAIL, email_verified: true })
    .firestore();
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).set(validClassRoomPayload(DOSEN_UID))
  );

  const studentADb = testEnv
    .authenticatedContext(STUDENT_A_UID, { email: STUDENT_A_EMAIL, email_verified: true })
    .firestore();
  const studentBDb = testEnv
    .authenticatedContext(STUDENT_B_UID, { email: STUDENT_B_EMAIL, email_verified: true })
    .firestore();

  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID).set({
      ...validJoinRequestPayload(STUDENT_A_UID, STUDENT_A_EMAIL, HASH_1),
      status: "APPROVED",
    })
  );

  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID)
      .set(validJoinRequestPayload(STUDENT_A_UID, STUDENT_B_EMAIL, HASH_1))
  );

  await assertSucceeds(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID)
      .set(validJoinRequestPayload(STUDENT_A_UID, STUDENT_A_EMAIL, HASH_1))
  );

  await assertFails(
    studentBDb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID).get()
  );
  await assertFails(
    studentBDb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").get()
  );
});

test("Secondary instructor can host custom classroom and query owned classrooms", async () => {
  const instructorDb = testEnv
    .authenticatedContext(STUDENT_B_UID, { email: STUDENT_B_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(
    instructorDb.collection("class_rooms").doc(CUSTOM_CLASS_ID)
      .set(validClassRoomPayload(STUDENT_B_UID, CUSTOM_CLASS_ID))
  );
  await assertSucceeds(
    instructorDb.collection("class_rooms").where("ownerId", "==", STUDENT_B_UID).get()
  );
  await assertFails(instructorDb.collection("class_rooms").get());
});

test("Staff credentials collection enforces salted hashes and lecturer/approved-student boundaries", async () => {
  const dosenDb = testEnv
    .authenticatedContext(DOSEN_UID, { email: DOSEN_EMAIL, email_verified: true })
    .firestore();
  const studentADb = testEnv
    .authenticatedContext(STUDENT_A_UID, { email: STUDENT_A_EMAIL, email_verified: true })
    .firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).set(validClassRoomPayload(DOSEN_UID))
  );

  const staffPayload = {
    username: "cs_inbi",
    displayName: "Aulia Rahmawati (CS)",
    role: "CS",
    unit: "Layanan Nasabah & CIF",
    classId: CLASS_ID,
    classOwnerId: DOSEN_UID,
    passwordSalt: SALT_1,
    passwordHash: HASH_1,
    enabled: true,
    createdAt: ts,
    updatedAt: ts,
  };

  // Student cannot create or list staff_credentials
  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("staff_credentials").doc("cs_inbi").set(staffPayload)
  );

  // Dosen cannot write invalid plaintext/short hash
  await assertFails(
    dosenDb.collection("class_rooms").doc(CLASS_ID).collection("staff_credentials").doc("cs_inbi").set({
      ...staffPayload,
      passwordHash: "inbi123",
    })
  );

  // Dosen creates valid salted SHA-256 credential
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).collection("staff_credentials").doc("cs_inbi").set(staffPayload)
  );

  // Unapproved student cannot read staff_credentials
  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("staff_credentials").doc("cs_inbi").get()
  );

  // Student submits join request & Dosen approves
  await assertSucceeds(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID)
      .set(validJoinRequestPayload(STUDENT_A_UID, STUDENT_A_EMAIL, HASH_1))
  );
  await assertSucceeds(
    dosenDb.collection("class_rooms").doc(CLASS_ID).collection("join_requests").doc(STUDENT_A_UID).update({
      status: "APPROVED",
      assignedRole: "CS",
      reviewerNote: "ACC",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Approved student can validate specific username credential via get, but still cannot list or modify
  await assertSucceeds(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("staff_credentials").doc("cs_inbi").get()
  );
  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("staff_credentials").get()
  );
  await assertFails(
    studentADb.collection("class_rooms").doc(CLASS_ID).collection("staff_credentials").doc("cs_inbi").update({
      enabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Syariah regulations knowledge base allows signed-in reads and restricts writes to Dosen/Admin", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const dosenDb = testEnv
    .authenticatedContext(DOSEN_UID, { email: DOSEN_EMAIL, email_verified: true })
    .firestore();
  const studentADb = testEnv
    .authenticatedContext(STUDENT_A_UID, { email: STUDENT_A_EMAIL, email_verified: true })
    .firestore();
  const ts = new Date(Date.now() - 2000);

  const regPayload = {
    regId: "psak-102-murabahah",
    code: "PSAK 102",
    title: "Akuntansi Murabahah (Jual Beli Margin)",
    category: "PSAK Syariah",
    relatedModule: "AO • Pembiayaan",
    summary: "Mengatur pengakuan aset murabahah, piutang murabahah, dan margin tangguhan secara proporsional.",
    journalGuide: "Dr. Piutang Murabahah / Cr. Persediaan Aset & Cr. Margin Murabahah Tangguhan",
    keywords: ["psak 102", "murabahah", "margin", "angsuran"],
    authorUid: DOSEN_UID,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(unauthDb.collection("syariah_regulations").get());
  await assertFails(
    studentADb.collection("syariah_regulations").doc("psak-102-murabahah").set({
      ...regPayload,
      authorUid: STUDENT_A_UID,
    })
  );

  await assertSucceeds(
    dosenDb.collection("syariah_regulations").doc("psak-102-murabahah").set(regPayload)
  );
  await assertSucceeds(studentADb.collection("syariah_regulations").doc("psak-102-murabahah").get());
  await assertSucceeds(studentADb.collection("syariah_regulations").get());
  await assertFails(studentADb.collection("syariah_regulations").doc("psak-102-murabahah").delete());
});
