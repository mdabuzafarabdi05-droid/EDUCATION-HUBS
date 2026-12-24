package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class CreatorRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("इस कार्य के लिए कृपया पहले Google से साइन इन करें।")

    private fun <T> Flow<T>.safeCatch(path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val ex = fsError ?: (error as? Exception)
            if (ex != null) handleFirestoreError(ex, op, path)
            throw error
        }

    // --- 1. PUBLIC READ-ONLY CATALOG (Works for BOTH Guests & Signed-In Users) ---
    fun observePublicChannels(): Flow<List<FsChannel>> = flow {
        emitAll(
            db.collection("channels")
                .whereEqualTo("isPublic", true)
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { it.toObjects(FsChannel::class.java, est) }
                .safeCatch("channels", OperationType.LIST)
        )
    }

    fun observePublicVideos(): Flow<List<FsCreatorVideo>> = flow {
        emitAll(
            db.collection("creatorVideos")
                .whereEqualTo("visibility", "PUBLIC")
                .whereIn("status", listOf("PUBLISHED", "LIVE_NOW", "ENDED", "SCHEDULED"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCreatorVideo::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .safeCatch("creatorVideos", OperationType.LIST)
        )
    }

    fun observePublicPlaylists(): Flow<List<FsCreatorPlaylist>> = flow {
        emitAll(
            db.collection("creatorPlaylists")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCreatorPlaylist::class.java, est)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .safeCatch("creatorPlaylists", OperationType.LIST)
        )
    }

    fun observePublicCourses(): Flow<List<FsCreatorCourse>> = flow {
        emitAll(
            db.collection("creatorCourses")
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCreatorCourse::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .safeCatch("creatorCourses", OperationType.LIST)
        )
    }

    fun observePublicCommunityPosts(): Flow<List<FsCommunityPost>> = flow {
        emitAll(
            db.collection("communityPosts")
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCommunityPost::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .safeCatch("communityPosts", OperationType.LIST)
        )
    }

    fun observeVisibleComments(videoId: String): Flow<List<FsVideoComment>> = flow {
        emitAll(
            db.collection("videoComments")
                .whereEqualTo("videoId", videoId)
                .whereEqualTo("hidden", false)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsVideoComment::class.java, est)
                        .sortedWith(compareByDescending<FsVideoComment> { it.pinned }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .safeCatch("videoComments", OperationType.LIST)
        )
    }

    // --- 2. SIGNED-IN USER SCOPED OBSERVERS ---
    fun observeMyChannels(uid: String): Flow<List<FsChannel>> = flow {
        emitAll(
            db.collection("channels")
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { it.toObjects(FsChannel::class.java, est) }
                .safeCatch("channels", OperationType.LIST)
        )
    }

    fun observeMyVideos(uid: String): Flow<List<FsCreatorVideo>> = flow {
        emitAll(
            db.collection("creatorVideos")
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCreatorVideo::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .safeCatch("creatorVideos", OperationType.LIST)
        )
    }

    fun observeMyPlaylists(uid: String): Flow<List<FsCreatorPlaylist>> = flow {
        emitAll(
            db.collection("creatorPlaylists")
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { it.toObjects(FsCreatorPlaylist::class.java, est) }
                .safeCatch("creatorPlaylists", OperationType.LIST)
        )
    }

    fun observeMyCourses(uid: String): Flow<List<FsCreatorCourse>> = flow {
        emitAll(
            db.collection("creatorCourses")
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { it.toObjects(FsCreatorCourse::class.java, est) }
                .safeCatch("creatorCourses", OperationType.LIST)
        )
    }

    fun observeMySubscriptions(uid: String): Flow<List<FsChannelSubscriber>> = flow {
        emitAll(
            db.collection("channelSubscribers")
                .whereEqualTo("subscriberUid", uid)
                .snapshots()
                .map { it.toObjects(FsChannelSubscriber::class.java, est) }
                .safeCatch("channelSubscribers", OperationType.LIST)
        )
    }

    fun observeMyChannelSubscribers(ownerUid: String): Flow<List<FsChannelSubscriber>> = flow {
        emitAll(
            db.collection("channelSubscribers")
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { it.toObjects(FsChannelSubscriber::class.java, est) }
                .safeCatch("channelSubscribers", OperationType.LIST)
        )
    }

    fun observeMyLikes(uid: String): Flow<List<FsVideoLike>> = flow {
        emitAll(
            db.collection("videoLikes")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { it.toObjects(FsVideoLike::class.java, est) }
                .safeCatch("videoLikes", OperationType.LIST)
        )
    }

    fun observeLikesForMyChannel(ownerUid: String): Flow<List<FsVideoLike>> = flow {
        emitAll(
            db.collection("videoLikes")
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { it.toObjects(FsVideoLike::class.java, est) }
                .safeCatch("videoLikes", OperationType.LIST)
        )
    }

    fun observeCommentsForMyChannel(ownerUid: String): Flow<List<FsVideoComment>> = flow {
        emitAll(
            db.collection("videoComments")
                .whereEqualTo("channelOwnerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsVideoComment::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .safeCatch("videoComments", OperationType.LIST)
        )
    }

    fun observeMySavedItems(uid: String): Flow<List<FsSavedItem>> = flow {
        emitAll(
            db.collection("savedItems")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsSavedItem::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .safeCatch("savedItems", OperationType.LIST)
        )
    }

    fun observeMyEnrollments(uid: String): Flow<List<FsCreatorEnrollment>> = flow {
        emitAll(
            db.collection("creatorEnrollments")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { it.toObjects(FsCreatorEnrollment::class.java, est) }
                .safeCatch("creatorEnrollments", OperationType.LIST)
        )
    }

    fun observeMyPollVotes(uid: String): Flow<List<FsPollVote>> = flow {
        emitAll(
            db.collection("pollVotes")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { it.toObjects(FsPollVote::class.java, est) }
                .safeCatch("pollVotes", OperationType.LIST)
        )
    }

    fun observeMyViewEvents(ownerUid: String): Flow<List<FsVideoViewEvent>> = flow {
        emitAll(
            db.collection("videoViewEvents")
                .whereEqualTo("channelOwnerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsVideoViewEvent::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .safeCatch("videoViewEvents", OperationType.LIST)
        )
    }

    fun observeAllReportsForAdmin(): Flow<List<FsContentReport>> = flow {
        emitAll(
            db.collection("contentReports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsContentReport::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .safeCatch("contentReports", OperationType.LIST)
        )
    }

    // --- 3. CHANNEL CREATE / EDIT ---
    suspend fun createChannel(
        handleRaw: String,
        channelName: String,
        description: String,
        language: String,
        category: String,
        specialization: String,
        educationLevel: String,
        socialLink: String,
        avatarTheme: String,
        bannerTheme: String
    ): Result<FsChannel> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val handle = sanitizeHandle(handleRaw)
        if (handle.length < 3) {
            return Result.failure(IllegalArgumentException("हैंडल कम से कम 3 अंग्रेज़ी अक्षरों/अंकों का होना चाहिए (उदा: amit_maths)।"))
        }
        val name = channelName.trim()
        if (name.length < 2) {
            return Result.failure(IllegalArgumentException("कृपया चैनल का नाम लिखें।"))
        }
        val cleanSocial = socialLink.trim()
        if (cleanSocial.isNotEmpty() && !cleanSocial.startsWith("https://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("सोशल लिंक सुरक्षित HTTPS (https://) से शुरू होना चाहिए।"))
        }
        val ref = db.collection("channels").document(handle)
        return try {
            val existing = ref.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("@$handle हैंडल पहले से लिया जा चुका है। कृपया दूसरा हैंडल चुनें।"))
            }
            val payload = mapOf(
                "ownerUid" to uid,
                "handle" to handle,
                "channelName" to name.take(80),
                "description" to description.trim().take(1200),
                "language" to language.take(40),
                "category" to category.take(60),
                "specialization" to specialization.trim().take(120),
                "educationLevel" to educationLevel.take(60),
                "socialLink" to cleanSocial.take(240),
                "avatarTheme" to avatarTheme.take(24),
                "bannerTheme" to bannerTheme.take(24),
                "verified" to false, // Strictly Admin-controlled
                "commentsEnabled" to true,
                "isPublic" to true,
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                FsChannel(
                    id = handle, ownerUid = uid, handle = handle, channelName = name,
                    description = description.trim(), language = language, category = category,
                    specialization = specialization.trim(), educationLevel = educationLevel,
                    socialLink = cleanSocial, avatarTheme = avatarTheme, bannerTheme = bannerTheme
                )
            )
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateChannel(
        channelId: String,
        channelName: String,
        description: String,
        language: String,
        category: String,
        specialization: String,
        educationLevel: String,
        socialLink: String,
        avatarTheme: String,
        bannerTheme: String,
        commentsEnabled: Boolean,
        isPublic: Boolean
    ): Result<Unit> {
        val cleanSocial = socialLink.trim()
        if (cleanSocial.isNotEmpty() && !cleanSocial.startsWith("https://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("सोशल लिंक HTTPS (https://) से शुरू होना चाहिए।"))
        }
        val ref = db.collection("channels").document(channelId)
        return try {
            ref.update(
                mapOf(
                    "channelName" to channelName.trim().take(80),
                    "description" to description.trim().take(1200),
                    "language" to language.take(40),
                    "category" to category.take(60),
                    "specialization" to specialization.trim().take(120),
                    "educationLevel" to educationLevel.take(60),
                    "socialLink" to cleanSocial.take(240),
                    "avatarTheme" to avatarTheme.take(24),
                    "bannerTheme" to bannerTheme.take(24),
                    "commentsEnabled" to commentsEnabled,
                    "isPublic" to isPublic,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun setChannelVerifiedByAdmin(channelId: String, verified: Boolean): Result<Unit> {
        val ref = db.collection("channels").document(channelId)
        return try {
            ref.update(mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- 4. SUBSCRIPTIONS ---
    suspend fun toggleSubscribe(channel: FsChannel, currentlySubscribed: Boolean): Result<Boolean> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docId = "${channel.id}_$uid"
        val ref = db.collection("channelSubscribers").document(docId)
        return try {
            if (currentlySubscribed) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(
                    mapOf(
                        "channelId" to channel.id,
                        "channelHandle" to channel.handle,
                        "channelName" to channel.channelName,
                        "ownerUid" to channel.ownerUid,
                        "subscriberUid" to uid,
                        "notifEnabled" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    // --- 5. CREATOR VIDEOS / SHORTS / LIVE ---
    suspend fun publishCreatorVideo(
        channel: FsChannel,
        kind: String,
        title: String,
        description: String,
        videoUrl: String,
        subject: String,
        educationLevel: String,
        chapter: String,
        topic: String,
        language: String,
        tags: List<String>,
        playlistId: String,
        courseId: String,
        visibility: String,
        status: String,
        scheduleLabel: String,
        durationLabel: String,
        commentsEnabled: Boolean,
        transcript: String,
        notesText: String,
        chaptersJson: String,
        quizJson: String
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (title.trim().length < 2) {
            return Result.failure(IllegalArgumentException("कृपया वीडियो का शीर्षक लिखें।"))
        }
        val cleanUrl = videoUrl.trim()
        if (cleanUrl.isNotEmpty()) {
            val check = VideoUrlHelper.parse(cleanUrl)
            if (check is ParsedVideoSource.Invalid) {
                return Result.failure(IllegalArgumentException(check.reasonHi))
            }
        }
        val ref = db.collection("creatorVideos").document()
        return try {
            ref.set(
                mapOf(
                    "channelId" to channel.id,
                    "channelHandle" to channel.handle,
                    "channelName" to channel.channelName,
                    "ownerUid" to uid,
                    "kind" to kind,
                    "title" to title.trim().take(160),
                    "description" to description.trim().take(2000),
                    "videoUrl" to cleanUrl.take(500),
                    "thumbnailKey" to channel.bannerTheme,
                    "subject" to subject.take(60),
                    "educationLevel" to educationLevel.take(60),
                    "chapter" to chapter.trim().take(120),
                    "topic" to topic.trim().take(120),
                    "language" to language.take(40),
                    "tags" to tags.map { it.trim().take(30) }.filter { it.isNotBlank() }.take(15),
                    "playlistId" to playlistId,
                    "courseId" to courseId,
                    "visibility" to visibility,
                    "status" to status,
                    "scheduleLabel" to scheduleLabel.trim().take(80),
                    "durationLabel" to durationLabel.trim().ifBlank { if (kind == "SHORT") "0:58" else "10:00" }.take(40),
                    "commentsEnabled" to commentsEnabled,
                    "transcript" to transcript.trim().take(6000),
                    "notesText" to notesText.trim().take(4000),
                    "chaptersJson" to chaptersJson.take(4000),
                    "quizJson" to quizJson.take(6000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateVideoStatus(videoId: String, newStatus: String, newVisibility: String? = null): Result<Unit> {
        val ref = db.collection("creatorVideos").document(videoId)
        val updates = mutableMapOf<String, Any>(
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newVisibility != null) updates["visibility"] = newVisibility
        return try {
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateCreatorVideoDetails(
        videoId: String,
        title: String,
        videoUrl: String,
        visibility: String,
        status: String
    ): Result<Unit> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2) {
            return Result.failure(IllegalArgumentException("कृपया कम से कम 2 अक्षरों का शीर्षक लिखें।"))
        }
        val cleanUrl = videoUrl.trim()
        if (cleanUrl.isNotEmpty()) {
            val check = VideoUrlHelper.parse(cleanUrl)
            if (check is ParsedVideoSource.Invalid) {
                return Result.failure(IllegalArgumentException(check.reasonHi))
            }
            if (check is ParsedVideoSource.LocalPreview) {
                return Result.failure(IllegalArgumentException("अन्य छात्रों के लिए कृपया YouTube या HTTPS MP4/HLS लिंक डालें।"))
            }
        }
        val ref = db.collection("creatorVideos").document(videoId)
        return try {
            ref.update(
                mapOf(
                    "title" to cleanTitle.take(160),
                    "videoUrl" to cleanUrl.take(500),
                    "visibility" to visibility,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCreatorVideo(videoId: String): Result<Unit> {
        val ref = db.collection("creatorVideos").document(videoId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- 6. LIKES, COMMENTS, SAVES, VIEW EVENTS ---
    suspend fun toggleLike(video: FsCreatorVideo, currentlyLiked: Boolean): Result<Boolean> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("videoLikes").document("${video.id}_$uid")
        return try {
            if (currentlyLiked) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(
                    mapOf(
                        "videoId" to video.id,
                        "ownerUid" to video.ownerUid,
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun postComment(
        video: FsCreatorVideo,
        authorName: String,
        authorRole: String,
        text: String,
        parentCommentId: String = ""
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 600) {
            return Result.failure(IllegalArgumentException("कमेंट 1 से 600 अक्षरों के बीच होना चाहिए।"))
        }
        val ref = db.collection("videoComments").document()
        return try {
            ref.set(
                mapOf(
                    "videoId" to video.id,
                    "channelId" to video.channelId,
                    "channelOwnerUid" to video.ownerUid,
                    "authorUid" to uid,
                    "authorName" to authorName.ifBlank { "Student" }.take(100),
                    "authorRole" to authorRole,
                    "parentCommentId" to parentCommentId,
                    "text" to clean,
                    "pinned" to false,
                    "hidden" to false,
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

    suspend fun moderateComment(commentId: String, pinned: Boolean? = null, hidden: Boolean? = null): Result<Unit> {
        val ref = db.collection("videoComments").document(commentId)
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (pinned != null) updates["pinned"] = pinned
        if (hidden != null) updates["hidden"] = hidden
        return try {
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleSaveItem(itemType: String, itemId: String, title: String, channelHandle: String, currentlySaved: Boolean): Result<Boolean> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docId = "${uid}_${itemType}_${itemId}".replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val ref = db.collection("savedItems").document(docId)
        return try {
            if (currentlySaved) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "itemType" to itemType,
                        "itemId" to itemId,
                        "title" to title.take(160),
                        "channelHandle" to channelHandle.take(32),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun recordViewEvent(video: FsCreatorVideo, watchSec: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val ref = db.collection("videoViewEvents").document()
        return try {
            ref.set(
                mapOf(
                    "videoId" to video.id,
                    "channelId" to video.channelId,
                    "channelOwnerUid" to video.ownerUid,
                    "viewerUid" to uid,
                    "watchSec" to watchSec.coerceIn(0L, 28800L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- 7. PLAYLISTS ---
    suspend fun createPlaylist(
        channel: FsChannel,
        title: String,
        description: String,
        visibility: String,
        videoIds: List<String>
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("creatorPlaylists").document()
        return try {
            ref.set(
                mapOf(
                    "channelId" to channel.id,
                    "channelHandle" to channel.handle,
                    "channelName" to channel.channelName,
                    "ownerUid" to uid,
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(800),
                    "visibility" to visibility,
                    "videoIds" to videoIds.take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> = try {
        db.collection("creatorPlaylists").document(playlistId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) { throw e } catch (e: Exception) {
        Result.failure(e)
    }

    // --- 8. CREATOR COURSES (Free Structured Courses) ---
    suspend fun createCreatorCourse(
        channel: FsChannel,
        title: String,
        description: String,
        subject: String,
        educationLevel: String,
        language: String,
        durationLabel: String,
        modules: List<CreatorCourseModule>,
        status: String
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("creatorCourses").document()
        return try {
            ref.set(
                mapOf(
                    "channelId" to channel.id,
                    "channelHandle" to channel.handle,
                    "channelName" to channel.channelName,
                    "ownerUid" to uid,
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(1500),
                    "subject" to subject.take(60),
                    "educationLevel" to educationLevel.take(60),
                    "language" to language.take(40),
                    "durationLabel" to durationLabel.ifBlank { "4 सप्ताह" }.take(40),
                    "modulesJson" to encodeModules(modules),
                    "pricingMode" to "FREE", // Paid monetization disabled pending legal/payment setup
                    "status" to status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleCourseLessonComplete(course: FsCreatorCourse, lessonId: String, currentCompleted: List<String>, totalLessons: Int): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val next = if (lessonId in currentCompleted) currentCompleted - lessonId else currentCompleted + lessonId
        val pct = if (totalLessons <= 0) 0L else ((next.size * 100L) / totalLessons.toLong()).coerceIn(0L, 100L)
        val ref = db.collection("creatorEnrollments").document("${course.id}_$uid")
        return try {
            ref.set(
                mapOf(
                    "courseId" to course.id,
                    "channelId" to course.channelId,
                    "userId" to uid,
                    "completedLessonIds" to next,
                    "progressPercent" to pct,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    // --- 9. COMMUNITY POSTS & POLLS ---
    suspend fun createCommunityPost(
        channel: FsChannel,
        postType: String,
        title: String,
        body: String,
        pollOptions: List<String>
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("communityPosts").document()
        return try {
            ref.set(
                mapOf(
                    "channelId" to channel.id,
                    "channelHandle" to channel.handle,
                    "channelName" to channel.channelName,
                    "ownerUid" to uid,
                    "postType" to postType,
                    "title" to title.trim().take(120),
                    "body" to body.trim().take(1200),
                    "pollOptions" to pollOptions.map { it.trim().take(80) }.filter { it.isNotBlank() }.take(6),
                    "status" to "PUBLISHED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun votePoll(post: FsCommunityPost, optionIndex: Int): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("pollVotes").document("${post.id}_$uid")
        return try {
            ref.set(
                mapOf(
                    "postId" to post.id,
                    "channelId" to post.channelId,
                    "userId" to uid,
                    "optionIndex" to optionIndex.coerceIn(0, 10).toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    // --- 10. SAFETY REPORTS ---
    suspend fun submitReport(targetType: String, targetId: String, reason: String, details: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("contentReports").document()
        return try {
            ref.set(
                mapOf(
                    "reporterUid" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "reason" to reason,
                    "details" to details.trim().take(600),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- JSON HELPERS ---
    companion object {
        fun encodeChapters(list: List<VideoChapterTimestamp>): String {
            val arr = JSONArray()
            list.forEach { c ->
                if (c.title.isNotBlank()) {
                    arr.put(JSONObject().apply {
                        put("timeLabel", c.timeLabel.ifBlank { "00:00" })
                        put("title", c.title)
                    })
                }
            }
            return arr.toString()
        }

        fun decodeChapters(json: String): List<VideoChapterTimestamp> = try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                VideoChapterTimestamp(o.optString("timeLabel", "00:00"), o.optString("title"))
            }.filter { it.title.isNotBlank() }
        } catch (_: Exception) { emptyList() }

        fun encodeQuiz(list: List<VideoQuizItem>): String {
            val arr = JSONArray()
            list.forEach { q ->
                if (q.question.isNotBlank()) {
                    arr.put(JSONObject().apply {
                        put("question", q.question)
                        put("options", JSONArray(q.options))
                        put("correctIndex", q.correctIndex)
                        put("explanation", q.explanation)
                    })
                }
            }
            return arr.toString()
        }

        fun decodeQuiz(json: String): List<VideoQuizItem> = try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val opts = o.optJSONArray("options")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
                VideoQuizItem(
                    question = o.optString("question"),
                    options = opts,
                    correctIndex = o.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                    explanation = o.optString("explanation")
                )
            }.filter { it.question.isNotBlank() }
        } catch (_: Exception) { emptyList() }

        fun encodeModules(list: List<CreatorCourseModule>): String {
            val arr = JSONArray()
            list.forEach { m ->
                arr.put(JSONObject().apply {
                    put("title", m.title)
                    put("chapter", m.chapter)
                    val la = JSONArray()
                    m.lessons.forEach { l ->
                        la.put(JSONObject().apply {
                            put("id", l.id)
                            put("title", l.title)
                            put("videoId", l.videoId)
                            put("notes", l.notes)
                        })
                    }
                    put("lessons", la)
                })
            }
            return arr.toString()
        }

        fun decodeModules(json: String): List<CreatorCourseModule> = try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val la = o.optJSONArray("lessons")
                val lessons = if (la != null) (0 until la.length()).mapNotNull { j ->
                    val lo = la.optJSONObject(j) ?: return@mapNotNull null
                    CreatorCourseLesson(
                        id = lo.optString("id", "m${i}_l$j"),
                        title = lo.optString("title"),
                        videoId = lo.optString("videoId"),
                        notes = lo.optString("notes")
                    )
                } else emptyList()
                CreatorCourseModule(
                    title = o.optString("title"),
                    chapter = o.optString("chapter"),
                    lessons = lessons
                )
            }
        } catch (_: Exception) { emptyList() }
    }
}
