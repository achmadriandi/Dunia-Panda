package com.example.data

import android.content.Context
import com.example.R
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PandaRepository(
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
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    fun observeProgress(userId: String): Flow<PlayerProgress?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID pengguna tidak sesuai sesi aktif." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        PlayerProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGameRecords(userId: String): Flow<List<GameRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID pengguna tidak sesuai sesi aktif." }
        val path = "users/$uid/gameRecords"
        emitAll(
            db.collection("users").document(uid)
                .collection("gameRecords")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GameRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialProgress(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID tidak cocok." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "pandaName" to "Poko",
                    "stars" to 3L,
                    "coins" to 150L,
                    "equippedAccessory" to PandaAccessory.NONE.id,
                    "unlockedAccessories" to listOf(PandaAccessory.NONE.id),
                    "unlockedOutfitColors" to listOf(OutfitColor.OCEAN.id),
                    "unlockedStickers" to emptyList<String>(),
                    "completedGamesCount" to 0L,
                    "hapticsEnabled" to true,
                    "avatarStyle" to AvatarStyle.BLOCKY.id,
                    "outfitColor" to OutfitColor.OCEAN.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else if (!snap.contains("coins") || !snap.contains("unlockedOutfitColors")) {
                val current = snap.toObject(
                    PlayerProgress::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: PlayerProgress(userId = uid)
                val starterCoins = if (snap.contains("coins")) {
                    current.coins
                } else {
                    (150L + current.stars * 25L).coerceAtMost(999999L)
                }
                val initialColors = if (snap.contains("unlockedOutfitColors")) {
                    current.unlockedOutfitColors
                } else {
                    listOf(OutfitColor.OCEAN.id, current.outfitColor).distinct()
                }
                docRef.update(
                    mapOf(
                        "coins" to starterCoins,
                        "unlockedOutfitColors" to initialColors,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMiniGameCompletion(
        userId: String,
        zone: GameZone,
        title: String,
        starsEarned: Long,
        stickerToUnlock: PandaSticker?
    ): Result<Unit> {
        val userPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID tidak cocok." }
            val cleanTitle = title.trim().take(60).ifEmpty { zone.title }
            val boundedStars = starsEarned.coerceIn(1L, 25L)

            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val current = snap.toObject(
                PlayerProgress::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: PlayerProgress(userId = uid)

            val currentStars = current.stars
            val currentCoins = if (snap.contains("coins")) current.coins else (150L + currentStars * 25L)
            val newStars = (currentStars + boundedStars).coerceAtMost(999999L)
            val coinsEarned = boundedStars * 30L
            val newCoins = (currentCoins + coinsEarned).coerceAtMost(999999L)
            val newGamesCount = (current.completedGamesCount + 1L).coerceAtMost(999999L)
            val updatedStickers = current.unlockedStickers.toMutableList()
            if (stickerToUnlock != null && !updatedStickers.contains(stickerToUnlock.id) && updatedStickers.size < 40) {
                updatedStickers.add(stickerToUnlock.id)
            }
            if (newStars >= 15L && !updatedStickers.contains(PandaSticker.SUPER_EXPLORER.id) && updatedStickers.size < 40) {
                updatedStickers.add(PandaSticker.SUPER_EXPLORER.id)
            }

            userRef.update(
                mapOf(
                    "stars" to newStars,
                    "coins" to newCoins,
                    "unlockedStickers" to updatedStickers,
                    "completedGamesCount" to newGamesCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val recordRef = userRef.collection("gameRecords").document()
            val recordPayload = mapOf(
                "userId" to uid,
                "zoneId" to zone.id,
                "title" to cleanTitle,
                "starsEarned" to boundedStars,
                "createdAt" to FieldValue.serverTimestamp()
            )
            recordRef.set(recordPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun unlockOrEquipAccessory(
        userId: String,
        accessory: PandaAccessory
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID tidak cocok." }
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val current = snap.toObject(
                PlayerProgress::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Profil tidak ditemukan"))

            val currentCoins = if (snap.contains("coins")) current.coins else (150L + current.stars * 25L)
            val alreadyUnlocked = current.unlockedAccessories.contains(accessory.id) || accessory.costCoins == 0L
            if (alreadyUnlocked) {
                val updatedUnlocked = (current.unlockedAccessories + accessory.id).distinct().take(40)
                userRef.update(
                    mapOf(
                        "coins" to currentCoins,
                        "equippedAccessory" to accessory.id,
                        "unlockedAccessories" to updatedUnlocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                if (currentCoins < accessory.costCoins) {
                    return Result.failure(IllegalStateException("Koin game belum cukup! Butuh ${accessory.costCoins} Koin."))
                }
                val newUnlocked = (current.unlockedAccessories + accessory.id).distinct().take(40)
                val remainingCoins = (currentCoins - accessory.costCoins).coerceAtLeast(0L)
                userRef.update(
                    mapOf(
                        "coins" to remainingCoins,
                        "equippedAccessory" to accessory.id,
                        "unlockedAccessories" to newUnlocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyOrEquipOutfitColor(
        userId: String,
        outfitColor: OutfitColor
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID tidak cocok." }
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val current = snap.toObject(
                PlayerProgress::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Profil tidak ditemukan"))

            val currentCoins = if (snap.contains("coins")) current.coins else (150L + current.stars * 25L)
            val existingUnlocked = if (snap.contains("unlockedOutfitColors")) {
                current.unlockedOutfitColors
            } else {
                listOf(OutfitColor.OCEAN.id, current.outfitColor).distinct()
            }
            val alreadyUnlocked = existingUnlocked.contains(outfitColor.id) || outfitColor.costCoins == 0L

            if (alreadyUnlocked) {
                val updatedUnlocked = (existingUnlocked + outfitColor.id).distinct().take(20)
                userRef.update(
                    mapOf(
                        "coins" to currentCoins,
                        "outfitColor" to outfitColor.id,
                        "unlockedOutfitColors" to updatedUnlocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                if (currentCoins < outfitColor.costCoins) {
                    return Result.failure(IllegalStateException("Koin game belum cukup! Butuh ${outfitColor.costCoins} Koin."))
                }
                val updatedUnlocked = (existingUnlocked + outfitColor.id).distinct().take(20)
                val remainingCoins = (currentCoins - outfitColor.costCoins).coerceAtLeast(0L)
                userRef.update(
                    mapOf(
                        "coins" to remainingCoins,
                        "outfitColor" to outfitColor.id,
                        "unlockedOutfitColors" to updatedUnlocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAvatarStyle(
        userId: String,
        avatarStyle: AvatarStyle
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID tidak cocok." }
            db.collection("users").document(uid).update(
                mapOf(
                    "avatarStyle" to avatarStyle.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        userId: String,
        pandaName: String,
        hapticsEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID tidak cocok." }
            val sanitizedName = pandaName.trim().take(30)
            require(sanitizedName.isNotEmpty()) { "Nama panda tidak boleh kosong." }
            db.collection("users").document(uid).update(
                mapOf(
                    "pandaName" to sanitizedName,
                    "hapticsEnabled" to hapticsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetProgress(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID tidak cocok." }
            db.collection("users").document(uid).update(
                mapOf(
                    "stars" to 3L,
                    "coins" to 150L,
                    "equippedAccessory" to PandaAccessory.NONE.id,
                    "unlockedAccessories" to listOf(PandaAccessory.NONE.id),
                    "unlockedOutfitColors" to listOf(OutfitColor.OCEAN.id),
                    "unlockedStickers" to emptyList<String>(),
                    "completedGamesCount" to 0L,
                    "avatarStyle" to AvatarStyle.BLOCKY.id,
                    "outfitColor" to OutfitColor.OCEAN.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
