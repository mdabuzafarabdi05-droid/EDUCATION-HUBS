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
const ADMIN_EMAIL = "mdabuzafarabdi05@gmail.com";
const TEACHER_A = "teacher_a_001";
const TEACHER_B = "teacher_b_002";
const STUDENT_A = "student_a_001";
const STUDENT_B = "student_b_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const past = (ms = 5000) => new Date(Date.now() - ms);

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function unverifiedAdminSpoofCtx() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function userCtx(uid, email = `${uid}@gmail.com`) {
  return testEnv.authenticatedContext(uid, { email, email_verified: true });
}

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

test("Unauthenticated users cannot read or write any protected collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(STUDENT_A).get());
  await assertFails(db.collection("courses").get());
  await assertFails(db.collection("batches").get());
  await assertFails(db.collection("contents").get());
  await assertFails(db.collection("auditLogs").get());
});

test("Email spoofing (email_verified=false) does NOT grant Admin access", async () => {
  const db = unverifiedAdminSpoofCtx().firestore();
  await assertFails(
    db.collection("courses").doc("c1").set({
      boardName: "Bihar Board",
      className: "Class 10",
      name: "Spoofed Course",
      status: "ACTIVE",
      ownerUid: "spoof_uid",
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertFails(db.collection("users").get());
});

test("Zero self-escalation: student cannot create ADMIN or self-approve TEACHER", async () => {
  const sDb = userCtx(STUDENT_A).firestore();
  await assertFails(
    sDb.collection("users").doc(STUDENT_A).set({
      uid: STUDENT_A,
      userCode: "ADM999",
      name: "Hacker",
      email: "student_a_001@gmail.com",
      role: "ADMIN",
      status: "ACTIVE",
      enrolledBatchIds: [],
      assignedBatchIds: [],
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Teacher self-registration as ACTIVE must fail
  const tDb = userCtx(TEACHER_A).firestore();
  await assertFails(
    tDb.collection("users").doc(TEACHER_A).set({
      uid: TEACHER_A,
      userCode: "TCH001",
      name: "Amit Sir",
      email: "teacher_a_001@gmail.com",
      role: "TEACHER",
      status: "ACTIVE",
      enrolledBatchIds: [],
      assignedBatchIds: [],
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Teacher self-registration as PENDING_APPROVAL succeeds
  await assertSucceeds(
    tDb.collection("users").doc(TEACHER_A).set({
      uid: TEACHER_A,
      userCode: "TCH001",
      name: "Amit Sir",
      email: "teacher_a_001@gmail.com",
      role: "TEACHER",
      status: "PENDING_APPROVAL",
      enrolledBatchIds: [],
      assignedBatchIds: [],
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Pending teacher cannot self-promote to ACTIVE
  await assertFails(
    tDb.collection("users").doc(TEACHER_A).update({
      status: "ACTIVE",
      updatedAt: past(1000),
    })
  );

  // Student self-registration as ACTIVE succeeds without ghost fields
  await assertSucceeds(
    sDb.collection("users").doc(STUDENT_A).set({
      uid: STUDENT_A,
      userCode: "STD001",
      name: "Aditya",
      email: "student_a_001@gmail.com",
      role: "STUDENT",
      status: "ACTIVE",
      enrolledBatchIds: [],
      assignedBatchIds: [],
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Cross-user PII read must fail
  const sBDb = userCtx(STUDENT_B).firestore();
  await assertFails(sBDb.collection("users").doc(STUDENT_A).get());

  // Admin approves teacher
  await assertSucceeds(
    adminCtx().firestore().collection("users").doc(TEACHER_A).update({
      status: "ACTIVE",
      assignedBatchIds: ["batch_morning"],
      updatedAt: past(1000),
    })
  );
});

test("Full Course, Batch, Content Isolation & Draft/Publish Enforcement", async () => {
  const aDb = adminCtx().firestore();
  const tADb = userCtx(TEACHER_A).firestore();
  const tBDb = userCtx(TEACHER_B).firestore();
  const sADb = userCtx(STUDENT_A).firestore();
  const sBDb = userCtx(STUDENT_B).firestore();

  // Seed active teachers & course & isolated batches via rules-disabled setup
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(TEACHER_A).set({
      uid: TEACHER_A, userCode: "TCH001", name: "Amit Sir", email: "a@lifeedu.in",
      role: "TEACHER", status: "ACTIVE", assignedBatchIds: ["batch_a"], createdAt: past(), updatedAt: past(),
    });
    await db.collection("users").doc(TEACHER_B).set({
      uid: TEACHER_B, userCode: "TCH002", name: "Priya Mam", email: "b@lifeedu.in",
      role: "TEACHER", status: "ACTIVE", assignedBatchIds: ["batch_b"], createdAt: past(), updatedAt: past(),
    });
    await db.collection("courses").doc("course_10").set({
      boardName: "Bihar Board", className: "Class 10", name: "Main Course 2027",
      status: "ACTIVE", ownerUid: ADMIN_UID, createdAt: past(), updatedAt: past(),
    });
    await db.collection("batches").doc("batch_a").set({
      courseId: "course_10", courseName: "Main Course 2027", name: "Morning Batch",
      timing: "06:30 AM", teacherUid: TEACHER_A, teacherName: "Amit Sir",
      authorizedUids: [TEACHER_A, STUDENT_A], studentCount: 1,
      status: "ACTIVE", createdAt: past(), updatedAt: past(),
    });
    await db.collection("batches").doc("batch_b").set({
      courseId: "course_10", courseName: "Main Course 2027", name: "Evening Batch",
      timing: "05:00 PM", teacherUid: TEACHER_B, teacherName: "Priya Mam",
      authorizedUids: [TEACHER_B, STUDENT_B], studentCount: 1,
      status: "ACTIVE", createdAt: past(), updatedAt: past(),
    });
  });

  // Student A can read Batch A, DENIED Batch B
  await assertSucceeds(sADb.collection("batches").doc("batch_a").get());
  await assertFails(sADb.collection("batches").doc("batch_b").get());

  // Teacher A creates DRAFT content in Batch A
  await assertSucceeds(
    tADb.collection("contents").doc("cnt_draft").set({
      courseId: "course_10", batchId: "batch_a", batchName: "Morning Batch",
      subject: "Maths", chapter: "Quadratic", contentType: "NOTES",
      title: "Quadratic Draft Notes", status: "DRAFT",
      ownerUid: TEACHER_A, ownerName: "Amit Sir", teacherUid: TEACHER_A,
      authorizedUids: [TEACHER_A, STUDENT_A], createdAt: past(), updatedAt: past(),
    })
  );

  // Teacher A CANNOT create content inside Teacher B's Batch B
  await assertFails(
    tADb.collection("contents").doc("cnt_hijack").set({
      courseId: "course_10", batchId: "batch_b", batchName: "Evening Batch",
      subject: "Maths", chapter: "Hack", contentType: "NOTES",
      title: "Unauthorized Upload", status: "PUBLISHED",
      ownerUid: TEACHER_A, ownerName: "Amit Sir", teacherUid: TEACHER_A,
      authorizedUids: [TEACHER_A, STUDENT_B], createdAt: past(), updatedAt: past(),
    })
  );

  // Student A CANNOT read DRAFT content
  await assertFails(sADb.collection("contents").doc("cnt_draft").get());

  // Teacher A publishes content
  await assertSucceeds(
    tADb.collection("contents").doc("cnt_draft").update({
      status: "PUBLISHED", updatedAt: past(1000),
    })
  );

  // Student A CAN read published content in Batch A (and scoped query succeeds)
  await assertSucceeds(sADb.collection("contents").doc("cnt_draft").get());
  await assertSucceeds(
    sADb.collection("contents")
      .where("authorizedUids", "array-contains", STUDENT_A)
      .where("status", "==", "PUBLISHED")
      .get()
  );

  // Unfiltered contents list MUST fail for Student A
  await assertFails(sADb.collection("contents").get());

  // Student B CANNOT read Batch A content
  await assertFails(sBDb.collection("contents").doc("cnt_draft").get());

  // Teacher B CANNOT edit Teacher A's content
  await assertFails(
    tBDb.collection("contents").doc("cnt_draft").update({
      title: "Tampered", updatedAt: past(500),
    })
  );

  // Admin can write audit log, student cannot
  await assertSucceeds(
    aDb.collection("auditLogs").doc("log_1").set({
      actorUid: ADMIN_UID, actorRole: "ADMIN", action: "APPROVE_TEACHER",
      targetType: "USER", targetId: TEACHER_A, summary: "Approved Amit Sir",
      createdAt: past(),
    })
  );
  await assertFails(aDb.collection("auditLogs").doc("log_1").update({ summary: "Altered" }));
  await assertFails(sADb.collection("auditLogs").get());

  // Future timestamp rejected
  await assertFails(
    sADb.collection("users").doc(STUDENT_A).collection("testAttempts").doc("att_1").set({
      userId: STUDENT_A, testId: "t1", testTitle: "Test", score: 5, totalMarks: 5,
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("Part 3: AI Review Gate, Live Chat Moderation, Attendance, Custom Tests & Watch History", async () => {
  const tADb = userCtx(TEACHER_A).firestore();
  const sADb = userCtx(STUDENT_A).firestore();
  const sBDb = userCtx(STUDENT_B).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(TEACHER_A).set({
      uid: TEACHER_A, userCode: "TCH001", name: "Amit Sir", email: "a@lifeedu.in",
      role: "TEACHER", status: "ACTIVE", assignedBatchIds: ["batch_a"], createdAt: past(), updatedAt: past(),
    });
    await db.collection("batches").doc("batch_a").set({
      courseId: "course_10", courseName: "Main Course 2027", name: "Morning Batch",
      timing: "06:30 AM", teacherUid: TEACHER_A, teacherName: "Amit Sir",
      authorizedUids: [TEACHER_A, STUDENT_A], studentCount: 1,
      status: "ACTIVE", createdAt: past(), updatedAt: past(),
    });
  });

  // 1. AI Analysis Draft (NEEDS_REVIEW) hidden from students until PUBLISHED
  await assertSucceeds(
    tADb.collection("aiAnalyses").doc("ai_1").set({
      courseId: "course_10", batchId: "batch_a", teacherUid: TEACHER_A,
      title: "Quadratic AI Notes", status: "NEEDS_REVIEW",
      authorizedUids: [TEACHER_A, STUDENT_A], createdAt: past(), updatedAt: past(),
    })
  );
  await assertFails(sADb.collection("aiAnalyses").doc("ai_1").get());
  await assertSucceeds(
    tADb.collection("aiAnalyses").doc("ai_1").update({
      status: "PUBLISHED", updatedAt: past(1000),
    })
  );
  await assertSucceeds(sADb.collection("aiAnalyses").doc("ai_1").get());
  await assertFails(sBDb.collection("aiAnalyses").doc("ai_1").get());

  // 2. Live Chat: Student can post when unmuted, cannot pin/delete, cannot post once muted
  await assertSucceeds(
    sADb.collection("liveChats").doc("msg_1").set({
      classId: "cls_1", batchId: "batch_a", teacherUid: TEACHER_A,
      senderUid: STUDENT_A, senderName: "Aditya", senderRole: "STUDENT",
      message: "Sir, formula repeat karein!", pinned: false, deleted: false,
      authorizedUids: [TEACHER_A, STUDENT_A], createdAt: past(), updatedAt: past(),
    })
  );
  await assertFails(
    sADb.collection("liveChats").doc("msg_1").update({ pinned: true, updatedAt: past(500) })
  );
  await assertSucceeds(
    tADb.collection("liveChats").doc("msg_1").update({ pinned: true, updatedAt: past(500) })
  );
  await assertSucceeds(
    tADb.collection("batchModeration").doc("batch_a").set({
      batchId: "batch_a", teacherUid: TEACHER_A,
      mutedUids: [STUDENT_A], blockedUids: [], updatedAt: past(500),
    })
  );
  await assertFails(
    sADb.collection("liveChats").doc("msg_muted").set({
      classId: "cls_1", batchId: "batch_a", teacherUid: TEACHER_A,
      senderUid: STUDENT_A, senderName: "Aditya", senderRole: "STUDENT",
      message: "Muted spam", pinned: false, deleted: false,
      authorizedUids: [TEACHER_A, STUDENT_A], createdAt: past(), updatedAt: past(),
    })
  );

  // 3. Attendance: Teacher marks, Student cannot forge
  await assertFails(
    sADb.collection("attendance").doc("att_1").set({
      classId: "cls_1", batchId: "batch_a", teacherUid: TEACHER_A,
      studentUid: STUDENT_A, status: "PRESENT", updatedAt: past(),
    })
  );
  await assertSucceeds(
    tADb.collection("attendance").doc("att_1").set({
      classId: "cls_1", batchId: "batch_a", teacherUid: TEACHER_A,
      studentUid: STUDENT_A, status: "PRESENT", updatedAt: past(),
    })
  );
  await assertSucceeds(sADb.collection("attendance").doc("att_1").get());
  await assertFails(sBDb.collection("attendance").doc("att_1").get());

  // 4. Custom Tests: Draft hidden from student
  await assertSucceeds(
    tADb.collection("customTests").doc("ct_1").set({
      batchId: "batch_a", teacherUid: TEACHER_A, title: "Weekly Maths Test",
      status: "DRAFT", authorizedUids: [TEACHER_A, STUDENT_A], updatedAt: past(),
    })
  );
  await assertFails(sADb.collection("customTests").doc("ct_1").get());
  await assertSucceeds(
    tADb.collection("customTests").doc("ct_1").update({ status: "PUBLISHED", updatedAt: past(500) })
  );
  await assertSucceeds(sADb.collection("customTests").doc("ct_1").get());

  // 5. Watch History: strictly private per user
  await assertSucceeds(
    sADb.collection("watchHistory").doc("wh_a").set({
      userId: STUDENT_A, contentId: "vid_1", watchedPercent: 55, updatedAt: past(),
    })
  );
  await assertFails(sBDb.collection("watchHistory").doc("wh_a").get());
});

test("Part 4: Creator Platform Public Browse, Channel Safety, Zero Self-Verification & Interactions", async () => {
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const sADb = userCtx(STUDENT_A).firestore();
  const sBDb = userCtx(STUDENT_B).firestore();
  const aDb = adminCtx().firestore();

  // 1. Any signed-in student can create their own channel, but CANNOT self-verify
  await assertFails(
    sADb.collection("channels").doc("amit_maths").set({
      ownerUid: STUDENT_A, handle: "amit_maths", channelName: "Amit Maths",
      category: "Mathematics", language: "Hindi", verified: true,
      isPublic: true, status: "ACTIVE", createdAt: past(), updatedAt: past(),
    })
  );
  await assertSucceeds(
    sADb.collection("channels").doc("amit_maths").set({
      ownerUid: STUDENT_A, handle: "amit_maths", channelName: "Amit Maths",
      category: "Mathematics", language: "Hindi", verified: false,
      commentsEnabled: true, isPublic: true, status: "ACTIVE",
      createdAt: past(), updatedAt: past(),
    })
  );

  // Guest can browse PUBLIC active channel
  await assertSucceeds(anonDb.collection("channels").doc("amit_maths").get());
  await assertSucceeds(
    anonDb.collection("channels")
      .where("isPublic", "==", true)
      .where("status", "==", "ACTIVE")
      .get()
  );

  // Another user CANNOT edit or self-verify channel
  await assertFails(
    sBDb.collection("channels").doc("amit_maths").update({
      channelName: "Hijacked", updatedAt: past(1000),
    })
  );
  await assertFails(
    sADb.collection("channels").doc("amit_maths").update({
      verified: true, updatedAt: past(1000),
    })
  );

  // Admin CAN verify channel
  await assertSucceeds(
    aDb.collection("channels").doc("amit_maths").update({
      verified: true, updatedAt: past(1000),
    })
  );

  // 2. Creator Videos: PUBLIC published readable by guest; DRAFT/PRIVATE denied
  await assertSucceeds(
    sADb.collection("creatorVideos").doc("vid_pub").set({
      channelId: "amit_maths", channelHandle: "amit_maths", channelName: "Amit Maths",
      ownerUid: STUDENT_A, kind: "VIDEO", title: "Quadratic Equations Class 10",
      visibility: "PUBLIC", status: "PUBLISHED", createdAt: past(), updatedAt: past(),
    })
  );
  await assertSucceeds(
    sADb.collection("creatorVideos").doc("vid_draft").set({
      channelId: "amit_maths", ownerUid: STUDENT_A, kind: "VIDEO", title: "Secret Draft",
      visibility: "PRIVATE", status: "DRAFT", createdAt: past(), updatedAt: past(),
    })
  );
  await assertSucceeds(anonDb.collection("creatorVideos").doc("vid_pub").get());
  await assertFails(anonDb.collection("creatorVideos").doc("vid_draft").get());
  await assertFails(sBDb.collection("creatorVideos").doc("vid_draft").get());
  await assertFails(
    anonDb.collection("creatorVideos").doc("vid_anon").set({
      channelId: "amit_maths", ownerUid: STUDENT_A, kind: "VIDEO", title: "Hack",
      visibility: "PUBLIC", status: "PUBLISHED", createdAt: past(), updatedAt: past(),
    })
  );

  // Non-owner CANNOT upload into someone else's channel
  await assertFails(
    sBDb.collection("creatorVideos").doc("vid_hijack").set({
      channelId: "amit_maths", ownerUid: STUDENT_B, kind: "VIDEO", title: "Hijack Video",
      visibility: "PUBLIC", status: "PUBLISHED", createdAt: past(), updatedAt: past(),
    })
  );

  // 3. Subscriptions: deduplicated by channelId_subscriberUid, zero spoofing
  await assertSucceeds(
    sBDb.collection("channelSubscribers").doc(`amit_maths_${STUDENT_B}`).set({
      channelId: "amit_maths", ownerUid: STUDENT_A, subscriberUid: STUDENT_B,
      notifEnabled: true, createdAt: past(),
    })
  );
  await assertFails(
    sBDb.collection("channelSubscribers").doc(`amit_maths_${STUDENT_A}`).set({
      channelId: "amit_maths", ownerUid: STUDENT_A, subscriberUid: STUDENT_A,
      notifEnabled: true, createdAt: past(),
    })
  );

  // 4. Likes & Comments: student posts comment, cannot self-pin; channel owner pins
  await assertSucceeds(
    sBDb.collection("videoLikes").doc(`vid_pub_${STUDENT_B}`).set({
      videoId: "vid_pub", ownerUid: STUDENT_A, userId: STUDENT_B, createdAt: past(),
    })
  );
  await assertSucceeds(
    sBDb.collection("videoComments").doc("c_1").set({
      videoId: "vid_pub", channelId: "amit_maths", channelOwnerUid: STUDENT_A,
      authorUid: STUDENT_B, authorName: "Rahul", authorRole: "STUDENT",
      parentCommentId: "", text: "बहुत अच्छा समझाया सर!", pinned: false, hidden: false,
      createdAt: past(), updatedAt: past(),
    })
  );
  await assertFails(
    sBDb.collection("videoComments").doc("c_1").update({ pinned: true, updatedAt: past(500) })
  );
  await assertSucceeds(
    sADb.collection("videoComments").doc("c_1").update({ pinned: true, updatedAt: past(500) })
  );

  // 5. Creator Courses: FREE only (paid monetization disabled at rule level)
  await assertFails(
    sADb.collection("creatorCourses").doc("cc_paid").set({
      channelId: "amit_maths", ownerUid: STUDENT_A, title: "Paid Course",
      pricingMode: "PAID", status: "PUBLISHED", createdAt: past(), updatedAt: past(),
    })
  );
  await assertSucceeds(
    sADb.collection("creatorCourses").doc("cc_free").set({
      channelId: "amit_maths", ownerUid: STUDENT_A, title: "Free Bihar Board Maths",
      pricingMode: "FREE", status: "PUBLISHED", createdAt: past(), updatedAt: past(),
    })
  );

  // 6. Content Reports: any signed-in user can report; only Admin can read/review
  await assertSucceeds(
    sBDb.collection("contentReports").doc("rep_1").set({
      reporterUid: STUDENT_B, targetType: "VIDEO", targetId: "vid_pub",
      reason: "SPAM", details: "Test report", status: "OPEN", createdAt: past(),
    })
  );
  await assertFails(sBDb.collection("contentReports").get());
  await assertSucceeds(aDb.collection("contentReports").get());

  // 7. Video View Events: append-only, real analytics read by owner/admin
  await assertSucceeds(
    sBDb.collection("videoViewEvents").doc("ev_1").set({
      videoId: "vid_pub", channelId: "amit_maths", channelOwnerUid: STUDENT_A,
      viewerUid: STUDENT_B, watchSec: 120, createdAt: past(),
    })
  );
  await assertFails(
    sBDb.collection("videoViewEvents").doc("ev_1").update({ watchSec: 9999 })
  );
  await assertSucceeds(
    sADb.collection("videoViewEvents").where("channelOwnerUid", "==", STUDENT_A).get()
  );
});
