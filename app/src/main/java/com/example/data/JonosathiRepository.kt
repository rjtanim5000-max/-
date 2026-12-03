package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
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

class JonosathiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val clean = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return clean.take(120).ifBlank { "item_${System.currentTimeMillis()}" }
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Admin verification ---
    suspend fun checkIsAdmin(uid: String, email: String?, emailVerified: Boolean): Boolean {
        if (uid.isBlank()) return false
        if (emailVerified && email.equals("ridowanhossain253@gmail.com", ignoreCase = true)) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("JonosathiRepo", "Admin check failed: ${e.message}")
            false
        }
    }

    // --- Public Citizen Streams (Strictly aligned with firestore.rules) ---
    fun observePublishedListings(): Flow<List<ServiceListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("listings")
                .whereEqualTo("status", ListingStatus.PUBLISHED.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServiceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "listings")
        )
    }

    fun observeActiveBanners(): Flow<List<HomeBanner>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("banners")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        HomeBanner::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.priority }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "banners")
        )
    }

    fun observeActiveNotifications(): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notifications")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "notifications")
        )
    }

    fun observeAppConfig(): Flow<AppConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("app_config").document("global")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            AppConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AppConfig()
                    } else {
                        AppConfig()
                    }
                }
                .logFirestoreErrors(uid, OperationType.GET, "app_config/global")
        )
    }

    // --- User-Scoped Private Streams & Writes ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, "users/$userId")
        )
    }

    suspend fun saveUserProfile(
        displayName: String,
        email: String,
        phone: String,
        district: String,
        division: String,
        photoUrl: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val safeUid = requireUserId()
            val docRef = db.collection("users").document(safeUid)
            val existing = docRef.get().await()
            val cleanName = displayName.trim().take(100).ifBlank { "নাগরিক" }
            val cleanDistrict = district.trim().take(60).ifBlank { "ঢাকা" }
            val cleanDivision = division.trim().take(60).ifBlank { "ঢাকা" }

            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "district" to cleanDistrict,
                    "division" to cleanDivision,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (email.isNotBlank()) updates["email"] = email.trim().take(160)
                if (phone.isNotBlank()) updates["phone"] = phone.trim().take(30)
                if (photoUrl.isNotBlank()) updates["photoUrl"] = photoUrl.trim().take(500)
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to safeUid,
                    "displayName" to cleanName,
                    "district" to cleanDistrict,
                    "division" to cleanDivision,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (email.isNotBlank()) payload["email"] = email.trim().take(160)
                if (phone.isNotBlank()) payload["phone"] = phone.trim().take(30)
                if (photoUrl.isNotBlank()) payload["photoUrl"] = photoUrl.trim().take(500)
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FavoriteItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$userId/favorites")
        )
    }

    suspend fun toggleFavorite(listing: ServiceListing, currentlyFavorite: Boolean): Result<Unit> {
        val safeId = sanitizeId(listing.id)
        var path = "users/unknown/favorites/$safeId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/favorites/$safeId"
            val docRef = db.collection("users").document(uid).collection("favorites").document(safeId)
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "listingId" to safeId,
                    "category" to ListingCategory.safeParse(listing.category).name,
                    "titleBn" to listing.titleBn.take(180).ifBlank { listing.titleEn.take(180) },
                    "titleEn" to listing.titleEn.take(180).ifBlank { listing.titleBn.take(180) },
                    "subtitle" to listing.subCategory.take(200),
                    "district" to listing.district.take(60).ifBlank { "ঢাকা" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserCvs(userId: String): Flow<List<UserCv>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("cvs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserCv::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$userId/cvs")
        )
    }

    suspend fun saveUserCv(
        fullName: String,
        phone: String,
        email: String,
        district: String,
        education: String,
        experience: String,
        skills: String,
        targetRole: String,
        generatedCv: String
    ): Result<Unit> {
        var path = "users/unknown/cvs"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("cvs").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "fullName" to fullName.trim().take(120),
                "targetRole" to targetRole.trim().take(140),
                "generatedCv" to generatedCv.trim().take(20000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) payload["phone"] = phone.trim().take(30)
            if (email.isNotBlank()) payload["email"] = email.trim().take(160)
            if (district.isNotBlank()) payload["district"] = district.trim().take(60)
            if (education.isNotBlank()) payload["education"] = education.trim().take(2000)
            if (experience.isNotBlank()) payload["experience"] = experience.trim().take(2000)
            if (skills.isNotBlank()) payload["skills"] = skills.trim().take(1000)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMyReports(userId: String): Flow<List<SupportReport>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SupportReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "reports")
        )
    }

    suspend fun submitReport(
        subject: String,
        message: String,
        listingId: String = ""
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("reports").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "subject" to subject.trim().take(140).ifBlank { "সহায়তা অনুরোধ" },
                "message" to message.trim().take(2000),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val email = auth.currentUser?.email
            if (!email.isNullOrBlank()) payload["userEmail"] = email.take(160)
            if (listingId.isNotBlank()) payload["listingId"] = sanitizeId(listingId)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Streams & Privileged Mutations ---
    fun observeAllListingsAdmin(): Flow<List<ServiceListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("listings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServiceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "listings")
        )
    }

    fun observeListingVersionsAdmin(listingId: String): Flow<List<ListingVersion>> = flow {
        val uid = requireUserId()
        val safeId = sanitizeId(listingId)
        emitAll(
            db.collection("listings").document(safeId).collection("versions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ListingVersion::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.version }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "listings/$safeId/versions")
        )
    }

    fun observeAllBannersAdmin(): Flow<List<HomeBanner>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("banners")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        HomeBanner::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.priority }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "banners")
        )
    }

    fun observeAllReportsAdmin(): Flow<List<SupportReport>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SupportReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "reports")
        )
    }

    fun observeImportBatchesAdmin(): Flow<List<ImportBatch>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("import_batches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ImportBatch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "import_batches")
        )
    }

    fun observeAuditLogsAdmin(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audit_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "audit_logs")
        )
    }

    fun observeAdminsList(): Flow<List<AdminRole>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminRole::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, OperationType.LIST, "admins")
        )
    }

    private suspend fun writeAuditLog(
        action: String,
        targetCollection: String,
        targetId: String,
        details: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        val email = auth.currentUser?.email ?: ""
        val logRef = db.collection("audit_logs").document()
        val payload = mutableMapOf<String, Any>(
            "actorUid" to uid,
            "action" to action.take(100),
            "targetCollection" to targetCollection.take(80),
            "targetId" to sanitizeId(targetId),
            "details" to details.take(1000),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (email.isNotBlank()) payload["actorEmail"] = email.take(160)
        logRef.set(payload).await()
    }

    suspend fun saveListingAdmin(listing: ServiceListing): Result<String> {
        var path = "listings"
        return try {
            val uid = requireUserId()
            val isNew = listing.id.isBlank()
            val docRef = if (isNew) {
                db.collection("listings").document()
            } else {
                db.collection("listings").document(sanitizeId(listing.id))
            }
            path = docRef.path
            val nextVersion = if (isNew) 1L else (listing.version + 1L).coerceAtMost(10000L)
            val cat = ListingCategory.safeParse(listing.category).name
            val st = ListingStatus.safeParse(listing.status).name

            val baseFields = mutableMapOf<String, Any>(
                "category" to cat,
                "subCategory" to listing.subCategory.trim().take(80).ifBlank { "সাধারণ" },
                "titleBn" to listing.titleBn.trim().take(180).ifBlank { listing.titleEn.trim().take(180) },
                "titleEn" to listing.titleEn.trim().take(180).ifBlank { listing.titleBn.trim().take(180) },
                "summaryBn" to listing.summaryBn.trim().take(2000).ifBlank { "-" },
                "district" to listing.district.trim().take(60).ifBlank { "ঢাকা" },
                "status" to st,
                "featured" to listing.featured,
                "sampleRecord" to listing.sampleRecord,
                "version" to nextVersion,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (listing.summaryEn.isNotBlank()) baseFields["summaryEn"] = listing.summaryEn.trim().take(2000)
            if (listing.address.isNotBlank()) baseFields["address"] = listing.address.trim().take(300)
            if (listing.contactPhone.isNotBlank()) baseFields["contactPhone"] = listing.contactPhone.trim().take(40)
            if (listing.eligibilityOrDetails.isNotBlank()) baseFields["eligibilityOrDetails"] = listing.eligibilityOrDetails.trim().take(1500)
            if (listing.priceOrSalary.isNotBlank()) baseFields["priceOrSalary"] = listing.priceOrSalary.trim().take(120)
            if (listing.mapQuery.isNotBlank()) baseFields["mapQuery"] = listing.mapQuery.trim().take(240)

            if (isNew) {
                baseFields["authorUid"] = uid
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields).await()
            } else {
                docRef.update(baseFields).await()
            }

            // Record immutable version snapshot for rollback
            val versionRef = docRef.collection("versions").document("v_$nextVersion")
            val versionMap = mutableMapOf<String, Any>(
                "listingId" to docRef.id,
                "version" to nextVersion,
                "titleBn" to (baseFields["titleBn"] as String),
                "titleEn" to (baseFields["titleEn"] as String),
                "summaryBn" to (baseFields["summaryBn"] as String),
                "category" to cat,
                "subCategory" to (baseFields["subCategory"] as String),
                "district" to (baseFields["district"] as String),
                "status" to st,
                "editorUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (listing.summaryEn.isNotBlank()) versionMap["summaryEn"] = listing.summaryEn.trim().take(2000)
            versionRef.set(versionMap).await()

            writeAuditLog(
                action = if (isNew) "CREATE_LISTING" else "UPDATE_LISTING",
                targetCollection = "listings",
                targetId = docRef.id,
                details = "${baseFields["titleEn"]} (v$nextVersion, $st)"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rollbackListingVersionAdmin(listing: ServiceListing, version: ListingVersion): Result<Unit> {
        val path = "listings/${listing.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("listings").document(sanitizeId(listing.id))
            val nextVer = (listing.version + 1L).coerceAtMost(10000L)
            val updates = mutableMapOf<String, Any>(
                "titleBn" to version.titleBn,
                "titleEn" to version.titleEn,
                "summaryBn" to version.summaryBn,
                "category" to version.category,
                "subCategory" to version.subCategory.ifBlank { "সাধারণ" },
                "district" to version.district,
                "status" to version.status,
                "version" to nextVer,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (version.summaryEn.isNotBlank()) updates["summaryEn"] = version.summaryEn
            docRef.update(updates).await()

            writeAuditLog(
                action = "ROLLBACK_LISTING",
                targetCollection = "listings",
                targetId = docRef.id,
                details = "Rolled back ${listing.id} to v${version.version} -> v$nextVer by $uid"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteListingAdmin(listingId: String): Result<Unit> {
        val safeId = sanitizeId(listingId)
        val path = "listings/$safeId"
        return try {
            requireUserId()
            db.collection("listings").document(safeId).delete().await()
            writeAuditLog("DELETE_LISTING", "listings", safeId, "Deleted listing $safeId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBannerAdmin(banner: HomeBanner): Result<Unit> {
        var path = "banners"
        return try {
            requireUserId()
            val isNew = banner.id.isBlank()
            val docRef = if (isNew) db.collection("banners").document() else db.collection("banners").document(sanitizeId(banner.id))
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "titleBn" to banner.titleBn.trim().take(140),
                "titleEn" to banner.titleEn.trim().take(140).ifBlank { banner.titleBn.trim().take(140) },
                "subtitleBn" to banner.subtitleBn.trim().take(300),
                "targetCategory" to banner.targetCategory.take(40),
                "active" to banner.active,
                "priority" to banner.priority.coerceIn(0L, 1000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (banner.badgeText.isNotBlank()) payload["badgeText"] = banner.badgeText.trim().take(40)
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            writeAuditLog(if (isNew) "CREATE_BANNER" else "UPDATE_BANNER", "banners", docRef.id, banner.titleEn)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBannerAdmin(bannerId: String): Result<Unit> {
        val safeId = sanitizeId(bannerId)
        return try {
            requireUserId()
            db.collection("banners").document(safeId).delete().await()
            writeAuditLog("DELETE_BANNER", "banners", safeId, "Deleted banner $safeId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "banners/$safeId")
            Result.failure(e)
        }
    }

    suspend fun sendNotificationAdmin(
        titleBn: String,
        titleEn: String,
        bodyBn: String,
        bodyEn: String,
        category: String
    ): Result<Unit> {
        var path = "notifications"
        return try {
            requireUserId()
            val docRef = db.collection("notifications").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "titleBn" to titleBn.trim().take(140),
                "titleEn" to titleEn.trim().take(140).ifBlank { titleBn.trim().take(140) },
                "bodyBn" to bodyBn.trim().take(1000),
                "category" to category.take(40).ifBlank { "GENERAL" },
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (bodyEn.isNotBlank()) payload["bodyEn"] = bodyEn.trim().take(1000)
            docRef.set(payload).await()
            writeAuditLog("SEND_NOTIFICATION", "notifications", docRef.id, titleBn)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppConfigAdmin(config: AppConfig): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val docRef = db.collection("app_config").document("global")
            val payload = mutableMapOf<String, Any>(
                "appNameBn" to config.appNameBn.trim().take(80).ifBlank { "জনসাথী BD" },
                "taglineBn" to config.taglineBn.trim().take(160).ifBlank { "জনগণের প্রয়োজনে, সবসময় পাশে" },
                "founderName" to config.founderName.trim().take(100).ifBlank { "MD Ridowan Hossain" },
                "founderBioBn" to config.founderBioBn.trim().take(3000),
                "appVersion" to config.appVersion.trim().take(30).ifBlank { "1.0.0" },
                "maintenanceMode" to config.maintenanceMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (config.founderRoleBn.isNotBlank()) payload["founderRoleBn"] = config.founderRoleBn.trim().take(120)
            if (config.founderBioEn.isNotBlank()) payload["founderBioEn"] = config.founderBioEn.trim().take(3000)
            if (config.founderPhotoBase64.isNotBlank()) payload["founderPhotoBase64"] = config.founderPhotoBase64.take(350000)
            if (config.featuredNoticeBn.isNotBlank()) payload["featuredNoticeBn"] = config.featuredNoticeBn.trim().take(400)

            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
            }
            writeAuditLog("UPDATE_APP_CONFIG", "app_config", "global", "Updated config & founder profile")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReportAdmin(reportId: String, newStatus: String): Result<Unit> {
        val safeId = sanitizeId(reportId)
        return try {
            requireUserId()
            db.collection("reports").document(safeId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("UPDATE_REPORT", "reports", safeId, "Report marked $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$safeId")
            Result.failure(e)
        }
    }

    suspend fun recordImportDecisionAdmin(
        preview: ImportPreviewResult,
        approvedRecords: List<ImportedCandidateRecord>,
        decisionStatus: String
    ): Result<Int> {
        var path = "import_batches"
        return try {
            val uid = requireUserId()
            val batchRef = db.collection("import_batches").document()
            path = batchRef.path
            val total = preview.candidates.size.toLong()
            val dupes = preview.candidates.count { it.isDuplicate }.toLong()
            val flagged = preview.candidates.count { it.warningFlag.isNotBlank() }.toLong()
            val valid = (total - flagged).coerceAtLeast(0L)

            val batchPayload = mapOf(
                "fileName" to preview.fileName.take(200),
                "fileType" to preview.fileType.take(40),
                "detectedCategory" to preview.detectedCategory.take(60),
                "totalRows" to total,
                "validRows" to valid,
                "duplicateRows" to dupes,
                "flaggedRows" to flagged,
                "status" to decisionStatus,
                "payloadSummary" to preview.summaryBn.take(4000),
                "adminUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batchRef.set(batchPayload).await()

            var publishedCount = 0
            if (decisionStatus == "PUBLISHED") {
                for (rec in approvedRecords) {
                    val listing = ServiceListing(
                        category = rec.category.name,
                        subCategory = rec.subCategory.ifBlank { "আমদানিকৃত তথ্য" },
                        titleBn = rec.titleBn.ifBlank { rec.titleEn },
                        titleEn = rec.titleEn.ifBlank { rec.titleBn },
                        summaryBn = rec.summaryBn.ifBlank { rec.summaryEn },
                        summaryEn = rec.summaryEn,
                        district = rec.district.ifBlank { "ঢাকা" },
                        address = rec.address,
                        contactPhone = rec.contactPhone,
                        eligibilityOrDetails = rec.eligibilityOrDetails,
                        priceOrSalary = rec.priceOrSalary,
                        mapQuery = rec.mapQuery,
                        status = ListingStatus.PUBLISHED.name,
                        featured = false,
                        sampleRecord = false
                    )
                    val res = saveListingAdmin(listing)
                    if (res.isSuccess) publishedCount++
                }
            }

            writeAuditLog(
                action = "AI_IMPORT_$decisionStatus",
                targetCollection = "import_batches",
                targetId = batchRef.id,
                details = "${preview.fileName}: $publishedCount published of $total"
            )
            Result.success(publishedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addAdminRole(targetUid: String, email: String, displayName: String, role: String): Result<Unit> {
        val safeUid = sanitizeId(targetUid)
        return try {
            requireUserId()
            val payload = mapOf(
                "uid" to safeUid,
                "email" to email.trim().take(160),
                "role" to if (role == "SUPER_ADMIN") "SUPER_ADMIN" else "EDITOR",
                "displayName" to displayName.trim().take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("admins").document(safeUid).set(payload).await()
            writeAuditLog("ADD_ADMIN", "admins", safeUid, "Added $email as $role")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "admins/$safeUid")
            Result.failure(e)
        }
    }

    suspend fun seedSampleDataAdmin(): Result<Int> {
        return try {
            requireUserId()
            var count = 0
            for (sample in SampleSeedData.buildSampleListings()) {
                val res = saveListingAdmin(sample)
                if (res.isSuccess) count++
            }
            saveBannerAdmin(
                HomeBanner(
                    titleBn = "[নমুনা] জনসাথী BD ডিজিটাল সেবা সপ্তাহ",
                    titleEn = "[Sample] Jonosathi BD Citizen Service Week",
                    subtitleBn = "চাকরির সিভি তৈরি, স্বাস্থ্যসেবা ও বাংলা AI সহায়ক এখন এক অ্যাপে।",
                    badgeText = "নমুনা ব্যানার",
                    targetCategory = ListingCategory.JOB.name,
                    active = true,
                    priority = 10L
                )
            )
            sendNotificationAdmin(
                titleBn = "[নমুনা] জনসাথী BD-তে স্বাগতম",
                titleEn = "[Sample] Welcome to Jonosathi BD",
                bodyBn = "অ্যাডমিন প্যানেল থেকে নমুনা তথ্য যোগ করা হয়েছে। প্রকৃত বিজ্ঞপ্তি ও তথ্য প্রকাশ করতে অ্যাডমিন ড্যাশবোর্ড ব্যবহার করুন।",
                bodyEn = "Sample records seeded from Admin Panel. Publish real citizen records anytime.",
                category = "ANNOUNCEMENT"
            )
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun buildBackupJson(listings: List<ServiceListing>, banners: List<HomeBanner>, config: AppConfig): String {
        val root = JSONObject()
        root.put("app", "Jonosathi BD")
        root.put("exportedAtMillis", System.currentTimeMillis())
        val listingsArr = JSONArray()
        listings.forEach { item ->
            listingsArr.put(JSONObject().apply {
                put("id", item.id)
                put("category", item.category)
                put("subCategory", item.subCategory)
                put("titleBn", item.titleBn)
                put("titleEn", item.titleEn)
                put("summaryBn", item.summaryBn)
                put("district", item.district)
                put("status", item.status)
                put("sampleRecord", item.sampleRecord)
                put("version", item.version)
            })
        }
        root.put("listings", listingsArr)
        val bannersArr = JSONArray()
        banners.forEach { b ->
            bannersArr.put(JSONObject().apply {
                put("id", b.id)
                put("titleBn", b.titleBn)
                put("titleEn", b.titleEn)
                put("active", b.active)
            })
        }
        root.put("banners", bannersArr)
        root.put("founder", config.founderName)
        return root.toString(2)
    }
}
