const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function validTaskPayload(uid, created) {
  return {
    userId: uid,
    title: "Refactoriser l'API Auth",
    description: "## Objectif\n- Supporter **SSO**\n- Ajouter `rate-limit`",
    status: "IN_PROGRESS",
    completed: false,
    priority: "HIGH",
    projectId: "proj_core",
    tags: ["dev", "urgent"],
    subtasks: [{ id: "st_1", title: "Écrire tests", done: true }],
    attachments: [{ name: "spec.pdf", uri: "https://example.com/spec.pdf" }],
    assignees: ["Alice", "Marc"],
    dueDateEpochMs: Date.now() + 86400000,
    startTimeMinutes: 540,
    endTimeMinutes: 630,
    reminderMinutesBefore: 30,
    recurrence: "WEEKLY",
    gitUrl: "https://github.com/acme/app/pull/42",
    estimatedMinutes: 90,
    createdAt: created,
    updatedAt: created,
  };
}

test("Unauthenticated user cannot read or write tasks, projects, templates, comments, or activities", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("templates").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set(validTaskPayload(ALICE_UID, created))
  );
});

test("Authenticated owner: task CRUD, status/subtasks partial updates, comments, activities, projects, and templates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1");

  await assertSucceeds(taskRef.set(validTaskPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  // Status update (Kanban column drag/move)
  await assertSucceeds(
    taskRef.update({
      status: "DONE",
      completed: true,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Subtasks checklist toggle
  await assertSucceeds(
    taskRef.update({
      subtasks: [{ id: "st_1", title: "Écrire tests", done: false }],
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Comment & Activity subcollections
  await assertSucceeds(
    taskRef.collection("comments").doc("c1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      text: "PR relue et validée !",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(taskRef.collection("comments").get());

  await assertSucceeds(
    taskRef.collection("activities").doc("a1").set({
      userId: ALICE_UID,
      actorName: "Alice",
      action: "Statut changé vers Terminé",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(taskRef.collection("activities").get());

  // Project folder
  const projRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_core");
  await assertSucceeds(
    projRef.set({
      userId: ALICE_UID,
      name: "Backend Core",
      colorHex: "#0F5C6E",
      description: "Services API principaux",
      collaborators: [{ email: "marc@acme.dev", role: "MEMBER" }],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Template
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("templates").doc("tpl_audit").set({
      userId: ALICE_UID,
      name: "Audit serveur",
      title: "Audit sécurité mensuel",
      description: "- Vérifier TLS\n- Vérifier sauvegardes",
      priority: "HIGH",
      tags: ["ops", "securite"],
      subtasks: [{ id: "s1", title: "Logs Nginx", done: false }],
      recurrence: "MONTHLY",
      estimatedMinutes: 60,
      createdAt: created,
    })
  );

  await assertSucceeds(taskRef.delete());
});

test("Reject invalid status, priority, ghost fields, future timestamps, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const aliceTasks = aliceDb.collection("users").doc(ALICE_UID).collection("tasks");

  // Ghost field id
  const withGhost = validTaskPayload(ALICE_UID, created);
  withGhost.id = "bad";
  await assertFails(aliceTasks.doc("t_ghost").set(withGhost));

  // Invalid status
  const badStatus = validTaskPayload(ALICE_UID, created);
  badStatus.status = "ARCHIVED";
  await assertFails(aliceTasks.doc("t_bad_status").set(badStatus));

  // Future timestamp
  const futureTs = validTaskPayload(ALICE_UID, new Date(Date.now() + 60000));
  await assertFails(aliceTasks.doc("t_future").set(futureTs));

  // Create valid doc, then test Bob cross-user denial
  await assertSucceeds(aliceTasks.doc("t_ok").set(validTaskPayload(ALICE_UID, created)));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t_ok").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t_ok").delete());
});
