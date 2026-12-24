package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudentHubsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("कृपया पहले Google से साइन इन करें।")

    private fun <T> Flow<T>.logAndRethrow(path: String, op: OperationType, uid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val ex = fsError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- 1. OBSERVE USER PROFILE & ROLE ---
    fun observeMyProfile(uid: String): Flow<FsUserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> if (snap.exists()) snap.toObject(FsUserProfile::class.java, est) else null }
                .logAndRethrow(path, OperationType.GET, uid)
        )
    }

    fun observeAllUsers(uid: String): Flow<List<FsUserProfile>> = flow {
        emitAll(
            db.collection("users").snapshots()
                .map { it.toObjects(FsUserProfile::class.java, est) }
                .logAndRethrow("users", OperationType.LIST, uid)
        )
    }

    fun observeMySettings(uid: String): Flow<FsUserSettings> = flow {
        val path = "users/$uid/settings/prefs"
        emitAll(
            db.collection("users").document(uid).collection("settings").document("prefs")
                .snapshots()
                .map { snap -> snap.toObject(FsUserSettings::class.java, est) ?: FsUserSettings() }
                .logAndRethrow(path, OperationType.GET, uid)
        )
    }

    fun observeMyNotifications(uid: String): Flow<List<FsNotification>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(FsNotification::class.java, est) }
                .logAndRethrow(path, OperationType.LIST, uid)
        )
    }

    fun observeBoards(uid: String): Flow<List<FsBoard>> = flow {
        emitAll(
            db.collection("boards").snapshots()
                .map { it.toObjects(FsBoard::class.java, est) }
                .logAndRethrow("boards", OperationType.LIST, uid)
        )
    }

    fun observeClasses(uid: String): Flow<List<FsAcademicClass>> = flow {
        emitAll(
            db.collection("classes").snapshots()
                .map { it.toObjects(FsAcademicClass::class.java, est) }
                .logAndRethrow("classes", OperationType.LIST, uid)
        )
    }

    fun observeCourses(uid: String): Flow<List<FsCourse>> = flow {
        emitAll(
            db.collection("courses").snapshots()
                .map { it.toObjects(FsCourse::class.java, est) }
                .logAndRethrow("courses", OperationType.LIST, uid)
        )
    }

    // Strict query alignment with firestore.rules!
    fun observeBatchesForRole(uid: String, role: String): Flow<List<FsBatch>> = flow {
        val query = when (role) {
            "ADMIN" -> db.collection("batches")
            "TEACHER" -> db.collection("batches").whereEqualTo("teacherUid", uid)
            else -> db.collection("batches").whereArrayContains("authorizedUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { it.toObjects(FsBatch::class.java, est) }
                .logAndRethrow("batches", OperationType.LIST, uid)
        )
    }

    fun observeContentsForRole(uid: String, role: String): Flow<List<FsContentItem>> = flow {
        val query = when (role) {
            "ADMIN" -> db.collection("contents")
            "TEACHER" -> db.collection("contents").whereEqualTo("teacherUid", uid)
            else -> db.collection("contents")
                .whereArrayContains("authorizedUids", uid)
                .whereEqualTo("status", "PUBLISHED")
        }
        emitAll(
            query.snapshots()
                .map { it.toObjects(FsContentItem::class.java, est) }
                .logAndRethrow("contents", OperationType.LIST, uid)
        )
    }

    fun observeNoticesForRole(uid: String, role: String): Flow<List<FsNotice>> = flow {
        if (role == "ADMIN") {
            emitAll(
                db.collection("notices").snapshots()
                    .map { it.toObjects(FsNotice::class.java, est) }
                    .logAndRethrow("notices", OperationType.LIST, uid)
            )
        } else {
            val platformFlow = db.collection("notices")
                .whereEqualTo("targetScope", "PLATFORM")
                .snapshots()
                .map { it.toObjects(FsNotice::class.java, est) }
                .logAndRethrow("notices", OperationType.LIST, uid)
            val batchFlow = db.collection("notices")
                .whereArrayContains("authorizedUids", uid)
                .snapshots()
                .map { it.toObjects(FsNotice::class.java, est) }
                .logAndRethrow("notices", OperationType.LIST, uid)
            emitAll(
                combine(platformFlow, batchFlow) { platform, batch ->
                    (platform + batch).distinctBy { it.id }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
            )
        }
    }

    fun observeDoubtsForRole(uid: String, role: String): Flow<List<FsDoubt>> = flow {
        val query = when (role) {
            "ADMIN" -> db.collection("doubts")
            "TEACHER" -> db.collection("doubts").whereEqualTo("teacherUid", uid)
            else -> db.collection("doubts").whereArrayContains("authorizedUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { it.toObjects(FsDoubt::class.java, est) }
                .logAndRethrow("doubts", OperationType.LIST, uid)
        )
    }

    fun observeAssignmentsForRole(uid: String, role: String): Flow<List<FsAssignment>> = flow {
        val query = when (role) {
            "ADMIN" -> db.collection("assignments")
            "TEACHER" -> db.collection("assignments").whereEqualTo("teacherUid", uid)
            else -> db.collection("assignments").whereArrayContains("authorizedUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { it.toObjects(FsAssignment::class.java, est) }
                .logAndRethrow("assignments", OperationType.LIST, uid)
        )
    }

    fun observeAuditLogs(uid: String): Flow<List<FsAuditLog>> = flow {
        emitAll(
            db.collection("auditLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(FsAuditLog::class.java, est) }
                .logAndRethrow("auditLogs", OperationType.LIST, uid)
        )
    }

    fun observeMyTestAttempts(uid: String): Flow<List<FsTestAttempt>> = flow {
        val path = "users/$uid/testAttempts"
        emitAll(
            db.collection("users").document(uid).collection("testAttempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(FsTestAttempt::class.java, est) }
                .logAndRethrow(path, OperationType.LIST, uid)
        )
    }

    // --- 2. REGISTRATION & PROFILE MUTATIONS ---
    suspend fun registerOrCreateProfile(
        name: String,
        mobile: String,
        requestedRole: String,
        specialization: String = ""
    ): Result<FsUserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign-in required"))
        val email = auth.currentUser?.email ?: return Result.failure(IllegalStateException("Email missing"))
        val verified = auth.currentUser?.isEmailVerified == true
        val path = "users/$uid"
        return try {
            val isBootstrapAdmin = verified && email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
            val safeRole = when {
                isBootstrapAdmin -> "ADMIN"
                requestedRole == "TEACHER" -> "TEACHER"
                else -> "STUDENT"
            }
            val safeStatus = if (safeRole == "TEACHER") "PENDING_APPROVAL" else "ACTIVE"
            val prefix = when (safeRole) {
                "ADMIN" -> "ADM"
                "TEACHER" -> "TCH"
                else -> "STD"
            }
            val code = "$prefix${uid.take(4).uppercase()}"

            val batch = db.batch()
            val payload = mapOf(
                "uid" to uid,
                "userCode" to code,
                "name" to name.trim().take(100),
                "email" to email.trim().take(120),
                "mobile" to mobile.trim().take(20),
                "role" to safeRole,
                "status" to safeStatus,
                "board" to "Bihar Board (BSEB)",
                "className" to "Class 10",
                "specialization" to specialization.trim().take(120),
                "enrolledBatchIds" to emptyList<String>(),
                "assignedBatchIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(db.collection("users").document(uid), payload)

            if (isBootstrapAdmin) {
                batch.set(
                    db.collection("admins").document(uid),
                    mapOf("uid" to uid, "email" to email, "createdAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()

            Result.success(
                FsUserProfile(
                    id = uid, uid = uid, userCode = code, name = name.trim(),
                    email = email, mobile = mobile.trim(), role = safeRole, status = safeStatus,
                    specialization = specialization.trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserSettings(settings: FsUserSettings): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/settings/prefs"
        return try {
            db.document(path).set(
                mapOf(
                    "darkTheme" to settings.darkTheme,
                    "useHindiLabels" to settings.useHindiLabels,
                    "notifLive" to settings.notifLive,
                    "notifMaterial" to settings.notifMaterial,
                    "notifTest" to settings.notifTest,
                    "soundMaster" to settings.soundMaster,
                    "soundVolume" to settings.soundVolume.coerceIn(0.0, 1.0),
                    "soundNotif" to settings.soundNotif,
                    "soundJoin" to settings.soundJoin,
                    "soundBgMusic" to settings.soundBgMusic,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 3. ADMIN MANAGEMENT (Users, Approvals, Boards, Classes, Courses, Batches, Enrollment) ---
    suspend fun updateUserStatus(targetUid: String, newStatus: String, actorRole: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$targetUid"
        return try {
            db.collection("users").document(targetUid).update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(uid, actorRole, "USER_STATUS_$newStatus", "USER", targetUid, "Updated account status to $newStatus")
            pushNotification(targetUid, "खाता स्थिति अपडेट", "आपका खाता अब '$newStatus' स्थिति में है।", "NOTICE", "Dashboard")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createBoard(name: String, code: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("boards").document()
        return try {
            ref.set(
                mapOf(
                    "name" to name.trim().take(100),
                    "code" to code.trim().uppercase().take(24),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, "ADMIN", "CREATE_BOARD", "BOARD", ref.id, "Created board: $name")
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createAcademicClass(boardId: String, name: String, stream: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("classes").document()
        return try {
            ref.set(
                mapOf(
                    "boardId" to boardId,
                    "name" to name.trim().take(60),
                    "stream" to stream.trim().take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, "ADMIN", "CREATE_CLASS", "CLASS", ref.id, "Created class: $name ($stream)")
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createCourse(
        boardName: String,
        className: String,
        streamName: String,
        name: String,
        subtitle: String,
        medium: String,
        subjects: List<String>,
        coverKey: String = "maths"
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("courses").document()
        return try {
            ref.set(
                mapOf(
                    "boardName" to boardName.trim().take(100),
                    "className" to className.trim().take(60),
                    "streamName" to streamName.trim().take(60),
                    "name" to name.trim().take(140),
                    "subtitle" to subtitle.trim().take(240),
                    "medium" to medium.trim().take(40),
                    "subjects" to subjects.take(20),
                    "status" to "ACTIVE",
                    "coverKey" to coverKey,
                    "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, "ADMIN", "CREATE_COURSE", "COURSE", ref.id, "Created course: $name")
            Result.success(ref.id)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createBatch(
        course: FsCourse,
        name: String,
        timing: String,
        medium: String,
        teacher: FsUserProfile
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("batches").document()
        val assignRef = db.collection("teacherAssignments").document("${teacher.uid}_${ref.id}")
        return try {
            val wb = db.batch()
            wb.set(
                ref,
                mapOf(
                    "courseId" to course.id,
                    "courseName" to course.name,
                    "name" to name.trim().take(120),
                    "timing" to timing.trim().take(80),
                    "medium" to medium.trim().take(40),
                    "teacherUid" to teacher.uid,
                    "teacherName" to teacher.name,
                    "authorizedUids" to listOf(teacher.uid),
                    "studentCount" to 0L,
                    "nextClassTitle" to "कक्षा शीघ्र निर्धारित होगी",
                    "nextClassTime" to timing,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                assignRef,
                mapOf(
                    "teacherUid" to teacher.uid,
                    "teacherName" to teacher.name,
                    "courseId" to course.id,
                    "batchId" to ref.id,
                    "status" to "ACTIVE",
                    "assignedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.update(
                db.collection("users").document(teacher.uid),
                mapOf(
                    "assignedBatchIds" to FieldValue.arrayUnion(ref.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            writeAuditLog(uid, "ADMIN", "CREATE_BATCH", "BATCH", ref.id, "Created batch '$name' & assigned ${teacher.name}")
            pushNotification(teacher.uid, "नया बैच सौंप दिया गया", "आपको '${course.name}' में '${name}' बैच आवंटित किया गया है।", "LIVE", "Batches", ref.id)
            Result.success(ref.id)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun enrollStudentInBatch(student: FsUserProfile, batch: FsBatch): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val enrollRef = db.collection("enrollments").document("${student.uid}_${batch.id}")
        return try {
            val wb = db.batch()
            wb.set(
                enrollRef,
                mapOf(
                    "studentUid" to student.uid,
                    "studentName" to student.name,
                    "courseId" to batch.courseId,
                    "batchId" to batch.id,
                    "status" to "ACTIVE",
                    "assignedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.update(
                db.collection("batches").document(batch.id),
                mapOf(
                    "authorizedUids" to FieldValue.arrayUnion(student.uid),
                    "studentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.update(
                db.collection("users").document(student.uid),
                mapOf(
                    "enrolledBatchIds" to FieldValue.arrayUnion(batch.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Propagate authorizedUids to existing batch-scoped docs so the newly enrolled student sees them immediately
            listOf("contents", "notices", "doubts", "assignments").forEach { col ->
                val docs = db.collection(col).whereEqualTo("batchId", batch.id).get().await()
                docs.documents.forEach { d ->
                    wb.update(
                        d.reference,
                        mapOf(
                            "authorizedUids" to FieldValue.arrayUnion(student.uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            wb.commit().await()
            writeAuditLog(uid, "ADMIN", "ENROLL_STUDENT", "BATCH", batch.id, "Enrolled ${student.name} into ${batch.name}")
            pushNotification(student.uid, "बैच नामांकन सफल!", "आपको '${batch.name}' (${batch.courseName}) में जोड़ दिया गया है।", "NOTICE", "Batches", batch.id)
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, enrollRef.path)
            Result.failure(e)
        }
    }

    // --- 4. TEACHER CONTENT MANAGEMENT (DRAFT / PUBLISHED / UNPUBLISHED / ARCHIVED) ---
    suspend fun createContentItem(
        batch: FsBatch,
        owner: FsUserProfile,
        subject: String,
        chapter: String,
        topic: String,
        contentType: String,
        title: String,
        description: String,
        definitionHighlight: String,
        formulaHighlight: String,
        resourceUrl: String,
        status: String
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("contents").document()
        return try {
            ref.set(
                mapOf(
                    "courseId" to batch.courseId,
                    "batchId" to batch.id,
                    "batchName" to batch.name,
                    "subject" to subject.trim().take(80),
                    "chapter" to chapter.trim().take(120),
                    "topic" to topic.trim().take(120),
                    "contentType" to contentType,
                    "title" to title.trim().take(160),
                    "description" to description.trim().take(1000),
                    "definitionHighlight" to definitionHighlight.trim().take(600),
                    "formulaHighlight" to formulaHighlight.trim().take(400),
                    "resourceUrl" to resourceUrl.trim().take(500),
                    "status" to status,
                    "ownerUid" to uid,
                    "ownerName" to owner.name,
                    "teacherUid" to batch.teacherUid,
                    "authorizedUids" to batch.authorizedUids.ifEmpty { listOf(uid) },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, owner.role, "CREATE_CONTENT", "CONTENT", ref.id, "Created $contentType '$title' ($status) in ${batch.name}")
            if (status == "PUBLISHED") {
                val cat = if (contentType == "LIVE") "LIVE" else "MATERIAL"
                val targetScreen = when (contentType) {
                    "LIVE" -> "LiveClasses"
                    "RECORDED" -> "RecordedClasses"
                    else -> "NotesPdfs"
                }
                batch.authorizedUids.filter { it != uid }.forEach { memberUid ->
                    pushNotification(memberUid, "नई सामग्री: $subject", "'$title' अब आपके बैच (${batch.name}) में उपलब्ध है।", cat, targetScreen, ref.id)
                }
            }
            Result.success(ref.id)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateContentResourceUrl(contentId: String, resourceUrl: String, actorRole: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("contents").document(contentId)
        return try {
            ref.update(
                mapOf("resourceUrl" to resourceUrl.trim().take(500), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(uid, actorRole, "UPDATE_CONTENT_LINK", "CONTENT", contentId, "Updated video/live link")
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateContentStatus(contentId: String, newStatus: String, actorRole: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("contents").document(contentId)
        return try {
            ref.update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(uid, actorRole, "CONTENT_STATUS_$newStatus", "CONTENT", contentId, "Changed content status to $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- 5. NOTICES & REAL-TIME NOTIFICATIONS ---
    suspend fun publishNotice(
        owner: FsUserProfile,
        title: String,
        description: String,
        priority: String,
        expiryLabel: String,
        batch: FsBatch?,
        allUserUids: List<String>
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("notices").document()
        val isPlatform = batch == null
        val targetUids = if (isPlatform) (allUserUids + uid).distinct().take(500) else batch!!.authorizedUids.ifEmpty { listOf(uid) }
        return try {
            ref.set(
                mapOf(
                    "title" to title.trim().take(160),
                    "description" to description.trim().take(1500),
                    "targetScope" to if (isPlatform) "PLATFORM" else "BATCH",
                    "batchId" to (batch?.id ?: ""),
                    "targetLabel" to (batch?.name ?: "Entire Platform"),
                    "priority" to priority,
                    "expiryLabel" to expiryLabel.trim().take(60),
                    "archived" to false,
                    "ownerUid" to uid,
                    "createdByName" to owner.name,
                    "authorizedUids" to targetUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, owner.role, "PUBLISH_NOTICE", "NOTICE", ref.id, "Published notice '$title'")
            targetUids.filter { it != uid }.take(30).forEach { targetUid ->
                pushNotification(targetUid, "नई सूचना: $title", description.take(120), "NOTICE", "Notices", ref.id)
            }
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/notifications/$notifId"
        return try {
            db.document(path).update(
                mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 6. DOUBTS, ASSIGNMENTS & TEST ATTEMPTS ---
    suspend fun askDoubt(
        student: FsUserProfile,
        batch: FsBatch,
        subject: String,
        chapter: String,
        question: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("doubts").document()
        return try {
            ref.set(
                mapOf(
                    "courseId" to batch.courseId,
                    "batchId" to batch.id,
                    "subject" to subject.trim().take(80),
                    "chapter" to chapter.trim().take(120),
                    "studentUid" to uid,
                    "studentName" to student.name,
                    "teacherUid" to batch.teacherUid,
                    "question" to question.trim().take(1000),
                    "status" to "OPEN",
                    "authorizedUids" to batch.authorizedUids.ifEmpty { listOf(uid, batch.teacherUid) },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun replyDoubt(doubt: FsDoubt, replier: FsUserProfile, replyText: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("doubts").document(doubt.id)
        return try {
            ref.update(
                mapOf(
                    "teacherReply" to replyText.trim().take(1500),
                    "replyBy" to replier.name,
                    "status" to "ANSWERED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            pushNotification(doubt.studentUid, "डाउट का उत्तर मिल गया!", "${replier.name}: ${replyText.take(100)}", "DOUBT", "Doubts", doubt.id)
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createAssignment(
        batch: FsBatch,
        subject: String,
        chapter: String,
        title: String,
        description: String,
        totalMarks: Int,
        deadline: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("assignments").document()
        return try {
            ref.set(
                mapOf(
                    "courseId" to batch.courseId,
                    "batchId" to batch.id,
                    "subject" to subject.trim().take(80),
                    "chapter" to chapter.trim().take(120),
                    "title" to title.trim().take(160),
                    "description" to description.trim().take(1000),
                    "totalMarks" to totalMarks.coerceIn(1, 500).toLong(),
                    "deadline" to deadline.trim().take(80),
                    "teacherUid" to batch.teacherUid,
                    "authorizedUids" to batch.authorizedUids.ifEmpty { listOf(uid) },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, "TEACHER", "CREATE_ASSIGNMENT", "ASSIGNMENT", ref.id, "Created assignment '$title' in ${batch.name}")
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun submitAssignment(
        assignment: FsAssignment,
        student: FsUserProfile,
        answerNote: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("assignments").document(assignment.id)
            .collection("submissions").document(uid)
        return try {
            ref.set(
                mapOf(
                    "assignmentId" to assignment.id,
                    "batchId" to assignment.batchId,
                    "studentUid" to uid,
                    "studentName" to student.name.take(100),
                    "teacherUid" to assignment.teacherUid,
                    "answerNote" to answerNote.trim().ifBlank { "उत्तर कॉपी संलग्न" }.take(1500),
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun saveTestAttempt(testId: String, testTitle: String, score: Int, totalMarks: Int): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("users").document(uid).collection("testAttempts").document()
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "testId" to testId,
                    "testTitle" to testTitle.take(160),
                    "score" to score.toLong(),
                    "totalMarks" to totalMarks.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- 7. ADMIN STARTER SEED (Writes real Firestore docs for instant testing) ---
    suspend fun seedStarterAcademicData(adminProfile: FsUserProfile): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val wb = db.batch()
            wb.set(
                db.collection("boards").document("board_bseb"),
                mapOf("name" to "Bihar Board (BSEB)", "code" to "BSEB", "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp())
            )
            wb.set(
                db.collection("classes").document("class_10"),
                mapOf("boardId" to "board_bseb", "name" to "Class 10", "stream" to "Matric All Subjects", "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp())
            )
            wb.set(
                db.collection("courses").document("course_main_10"),
                mapOf(
                    "boardName" to "Bihar Board (BSEB)", "className" to "Class 10", "streamName" to "All Subjects",
                    "name" to "Class 10 Main Course 2027",
                    "subtitle" to "बिहार बोर्ड मैट्रिक संपूर्ण तैयारी • हिंदी माध्यम",
                    "medium" to "Hindi Medium",
                    "subjects" to listOf("गणित", "विज्ञान", "सामाजिक विज्ञान", "हिंदी", "अंग्रेज़ी", "संस्कृत"),
                    "status" to "ACTIVE", "coverKey" to "maths", "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("courses").document("course_crash_10"),
                mapOf(
                    "boardName" to "Bihar Board (BSEB)", "className" to "Class 10", "streamName" to "Revision + Mock",
                    "name" to "Class 10 Crash Course 2027",
                    "subtitle" to "90 दिन में तेज़ रिवीजन एवं मॉडल पेपर प्रैक्टिस",
                    "medium" to "Hindi Medium",
                    "subjects" to listOf("गणित", "विज्ञान", "सामाजिक विज्ञान", "हिंदी"),
                    "status" to "ACTIVE", "coverKey" to "science", "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("batches").document("batch_morning_27"),
                mapOf(
                    "courseId" to "course_main_10", "courseName" to "Class 10 Main Course 2027",
                    "name" to "Morning Batch (सवेरा बैच)", "timing" to "06:30 AM – 08:30 AM",
                    "medium" to "Hindi Medium", "teacherUid" to uid, "teacherName" to adminProfile.name,
                    "authorizedUids" to listOf(uid), "studentCount" to 0L,
                    "nextClassTitle" to "द्विघात समीकरण — सूत्र विधि", "nextClassTime" to "आज, 06:30 PM",
                    "status" to "ACTIVE", "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("batches").document("batch_evening_27"),
                mapOf(
                    "courseId" to "course_main_10", "courseName" to "Class 10 Main Course 2027",
                    "name" to "Evening Batch (उड़ान बैच)", "timing" to "05:00 PM – 07:00 PM",
                    "medium" to "Hindi Medium", "teacherUid" to uid, "teacherName" to adminProfile.name,
                    "authorizedUids" to listOf(uid), "studentCount" to 0L,
                    "nextClassTitle" to "अम्ल, क्षारक एवं लवण (pH स्केल)", "nextClassTime" to "आज, 05:00 PM",
                    "status" to "ACTIVE", "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("contents").document("cnt_quad_formula"),
                mapOf(
                    "courseId" to "course_main_10", "batchId" to "batch_morning_27", "batchName" to "Morning Batch (सवेरा बैच)",
                    "subject" to "गणित", "chapter" to "अध्याय 4: द्विघात समीकरण", "topic" to "श्रीधराचार्य सूत्र",
                    "contentType" to "FORMULA_SHEET", "title" to "द्विघात समीकरण — संपूर्ण सूत्र शीट",
                    "description" to "बिहार बोर्ड कक्षा 10 के लिए सभी महत्वपूर्ण सूत्र और उदाहरण।",
                    "definitionHighlight" to "परिभाषा: ax² + bx + c = 0 (जहाँ a ≠ 0) को द्विघात समीकरण कहते हैं।",
                    "formulaHighlight" to "D = b² - 4ac  |  मूल x = (-b ± √D) / 2a",
                    "status" to "PUBLISHED", "ownerUid" to uid, "ownerName" to adminProfile.name,
                    "teacherUid" to uid, "authorizedUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            writeAuditLog(uid, "ADMIN", "SEED_STARTER_DATA", "PLATFORM", "bseb_10", "Seeded Bihar Board Class 10 starter structure")
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seedStarterAcademicData")
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(
        actorUid: String,
        actorRole: String,
        action: String,
        targetType: String,
        targetId: String,
        summary: String
    ) {
        try {
            db.collection("auditLogs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorRole" to actorRole,
                    "action" to action,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "summary" to summary.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) { /* Non-fatal audit logging */ }
    }

    private suspend fun pushNotification(
        targetUid: String,
        title: String,
        message: String,
        category: String,
        targetScreen: String,
        targetEntityId: String = ""
    ) {
        try {
            db.collection("users").document(targetUid).collection("notifications").document().set(
                mapOf(
                    "userId" to targetUid,
                    "title" to title.take(160),
                    "message" to message.take(600),
                    "category" to category,
                    "targetScreen" to targetScreen,
                    "targetEntityId" to targetEntityId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) { /* Non-fatal notification fan-out */ }
    }
}
