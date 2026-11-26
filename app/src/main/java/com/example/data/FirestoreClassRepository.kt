package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.BankSystemMode
import com.example.model.ClassLedgerState
import com.example.model.ClassRoomDoc
import com.example.model.ClassSecurityHelper
import com.example.model.DEFAULT_CLASS_ID
import com.example.model.DEFAULT_SYARIAH_REGULATIONS
import com.example.model.DEMO_ACCOUNTS
import com.example.model.DemoAccount
import com.example.model.DemoRole
import com.example.model.DevicePlatform
import com.example.model.JoinRequestDoc
import com.example.model.JoinRequestStatus
import com.example.model.PRIMARY_DOSEN_EMAIL
import com.example.model.RegulationCategory
import com.example.model.RoleplayRole
import com.example.model.SHARED_APP_URL
import com.example.model.StaffCredentialDoc
import com.example.model.SyariahRegulationDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class FirestoreClassRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    context: Context? = null
) {
    private val localPrefs = context?.applicationContext?.getSharedPreferences(
        DOSEN_KEY_PREFS,
        Context.MODE_PRIVATE
    )

    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth,
        context = context.applicationContext
    )

    fun saveDosenLocalAccessKey(classId: String, plainPassword: String) {
        localPrefs?.edit()?.putString("key_$classId", plainPassword)?.apply()
    }

    fun getDosenLocalAccessKey(classId: String): String {
        return localPrefs?.getString("key_$classId", "") ?: ""
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna wajib masuk dengan akun Google terlebih dahulu.")

    private fun requireUserEmail(): String =
        auth.currentUser?.email
            ?: throw IllegalStateException("Email Google tidak ditemukan pada sesi ini.")

    fun isPrimaryDosen(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(PRIMARY_DOSEN_EMAIL, ignoreCase = true)
    }

    suspend fun ensureDefaultClassRoomForDosen(): Result<ClassRoomDoc> {
        val path = "class_rooms/$DEFAULT_CLASS_ID"
        return try {
            val uid = requireUserId()
            val classRef = db.collection("class_rooms").document(DEFAULT_CLASS_ID)
            val snap = classRef.get().await()
            val room = if (!snap.exists()) {
                val displayName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
                    ?: "Dosen Pengampu INBI"
                val newRoom = ClassRoomDoc(
                    id = DEFAULT_CLASS_ID,
                    ownerId = uid,
                    classCode = DEFAULT_CLASS_ID,
                    sessionTitle = "Praktikum Dual Core Banking Syariah & Konvensional INBI",
                    lecturerName = displayName,
                    activeScenario = "Roleplay Terpisah Bank Syariah (PSAK) & Bank Konvensional (SAK)",
                    appDownloadLink = SHARED_APP_URL,
                    approvalRequired = true,
                    roleplayOpen = true,
                    appKeyShared = false,
                    accessKeySalt = "",
                    accessKeyHash = "",
                    accessKeyHint = "Minta sandi akses langsung ke Dosen sebelum masuk."
                )
                classRef.set(newRoom.toCreateMap()).await()
                newRoom
            } else {
                snap.toObject(ClassRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: ClassRoomDoc(id = DEFAULT_CLASS_ID, ownerId = uid, classCode = DEFAULT_CLASS_ID)
            }

            val ownerUid = room.ownerId.ifBlank { uid }
            ensureLedgerSeeded(DEFAULT_CLASS_ID, ownerUid)
            ensureStaffCredentialsSeeded(DEFAULT_CLASS_ID, ownerUid)
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createOrGetCustomClassRoom(
        rawClassCode: String,
        sessionTitle: String,
        lecturerName: String,
        rawAccessPassword: String = "",
        appDownloadLink: String = SHARED_APP_URL
    ): Result<ClassRoomDoc> {
        val code = rawClassCode.trim().uppercase(Locale.ROOT)
        val path = "class_rooms/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 4..40 && code.matches(Regex("^[A-Z0-9_\\-]+$"))) {
                "Kode kelas harus 4-40 karakter (huruf kapital, angka, '-' atau '_')."
            }
            require(sessionTitle.trim().length in 1..120) {
                "Judul sesi wajib diisi (maks 120 karakter)."
            }
            require(lecturerName.trim().length in 1..80) {
                "Nama dosen wajib diisi (maks 80 karakter)."
            }

            val classRef = db.collection("class_rooms").document(code)
            val snap = classRef.get().await()
            val room = if (!snap.exists()) {
                val cleanPass = rawAccessPassword.trim()
                val (salt, hash, shared) = if (cleanPass.length >= 4) {
                    val s = ClassSecurityHelper.generateSalt()
                    val h = ClassSecurityHelper.hashPassword(s, cleanPass)
                    saveDosenLocalAccessKey(code, cleanPass)
                    Triple(s, h, true)
                } else {
                    Triple("", "", false)
                }
                val created = ClassRoomDoc(
                    id = code,
                    ownerId = uid,
                    classCode = code,
                    sessionTitle = sessionTitle.trim(),
                    lecturerName = lecturerName.trim(),
                    activeScenario = "Roleplay Lengkap Unit Syariah & Unit Konvensional",
                    appDownloadLink = appDownloadLink.trim(),
                    approvalRequired = true,
                    roleplayOpen = true,
                    appKeyShared = shared,
                    accessKeySalt = salt,
                    accessKeyHash = hash,
                    accessKeyHint = "Minta sandi akses langsung ke Dosen pengampu."
                )
                classRef.set(created.toCreateMap()).await()
                ensureLedgerSeeded(code, uid)
                ensureStaffCredentialsSeeded(code, uid)
                created
            } else {
                val existing = snap.toObject(ClassRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Gagal membaca kelas $code")
                if (existing.ownerId == uid || isPrimaryDosen()) {
                    ensureLedgerSeeded(code, existing.ownerId)
                    ensureStaffCredentialsSeeded(code, existing.ownerId)
                }
                existing
            }
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureLedgerSeeded(classId: String, classOwnerId: String) {
        val ledgerRef = db.collection("class_rooms").document(classId)
            .collection("ledgers").document("main")
        val snap = ledgerRef.get().await()
        if (!snap.exists()) {
            val seed = BankLabRepository.createInitialSeed()
            val convSeed = BankLabRepository.createInitialConvSeed()
            val ledger = ClassLedgerState(
                classId = classId,
                classOwnerId = classOwnerId,
                customers = seed.customers,
                transactions = seed.transactions,
                financings = seed.financings,
                journalEntries = seed.journalEntries,
                bosmRequests = emptyList(),
                nextCifSeq = seed.nextCifSeq,
                nextAccountSeq = seed.nextAccountSeq,
                nextTxSeq = seed.nextTxSeq,
                nextContractSeq = seed.nextContractSeq,
                convCustomers = convSeed.customers,
                convTransactions = convSeed.transactions,
                convCredits = convSeed.credits,
                convJournals = convSeed.journals,
                convNextCifSeq = convSeed.nextCifSeq,
                convNextAccountSeq = convSeed.nextAccountSeq,
                convNextTxSeq = convSeed.nextTxSeq,
                convNextContractSeq = convSeed.nextContractSeq,
                lastUpdatedByEmail = auth.currentUser?.email ?: PRIMARY_DOSEN_EMAIL,
                lastUpdatedByRole = "DOSEN"
            )
            ledgerRef.set(ledger.toCreateMap()).await()
        }
    }

    suspend fun ensureStaffCredentialsSeeded(classId: String, classOwnerId: String) {
        val credsColl = db.collection("class_rooms").document(classId).collection("staff_credentials")
        for (account in DEMO_ACCOUNTS) {
            val docRef = credsColl.document(account.username)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val salt = ClassSecurityHelper.generateSalt()
                val hash = ClassSecurityHelper.hashPassword(salt, account.password)
                val credDoc = StaffCredentialDoc(
                    id = account.username,
                    username = account.username,
                    displayName = account.displayName,
                    role = account.role.name,
                    unit = account.unit,
                    classId = classId,
                    classOwnerId = classOwnerId,
                    passwordSalt = salt,
                    passwordHash = hash,
                    enabled = true
                )
                docRef.set(credDoc.toCreateMap()).await()
            }
        }
    }

    suspend fun validateStaffCredential(
        classId: String,
        rawUsername: String,
        rawPassword: String
    ): Result<DemoAccount> {
        val username = rawUsername.trim().lowercase(Locale.ROOT)
        if (username.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama pengguna wajib diisi."))
        }
        if (username.length > 40 || !username.matches(Regex("^[a-z0-9_]+$"))) {
            return Result.failure(
                IllegalArgumentException(
                    "Nama pengguna \"$username\" belum sesuai. Gunakan username tanpa spasi (cth: cs_inbi, teller_inbi, ao_inbi, spv_inbi, dosen_pbs) atau klik kotak Akun Demo."
                )
            )
        }
        if (rawPassword.isBlank()) {
            return Result.failure(IllegalArgumentException("Kata sandi wajib diisi."))
        }

        val path = "class_rooms/$classId/staff_credentials/$username"
        return try {
            val uid = requireUserId()

            val classSnap = db.collection("class_rooms").document(classId).get().await()
            val classRoom = classSnap.toObject(ClassRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Ruang kelas $classId belum tersedia di server."))
            val isDosenHere = isPrimaryDosen() || classRoom.ownerId == uid

            val credRef = db.collection("class_rooms").document(classId)
                .collection("staff_credentials").document(username)
            var snap = credRef.get().await()
            if (!snap.exists() && isDosenHere) {
                ensureStaffCredentialsSeeded(classId, classRoom.ownerId.ifBlank { uid })
                snap = credRef.get().await()
            }

            if (!snap.exists()) {
                return Result.failure(
                    IllegalArgumentException("Akun \"$username\" tidak ditemukan pada database kelas $classId.")
                )
            }

            val cred = snap.toObject(StaffCredentialDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Gagal membaca data kredensial dari Firestore."))

            if (!cred.enabled) {
                return Result.failure(IllegalStateException("Akun \"$username\" sedang dinonaktifkan oleh Dosen."))
            }

            val verified = ClassSecurityHelper.verifyPassword(
                salt = cred.passwordSalt,
                rawPassword = rawPassword,
                expectedHash = cred.passwordHash
            )
            if (!verified) {
                return Result.failure(
                    IllegalArgumentException("Kata sandi salah untuk akun \"$username\". Silakan periksa kembali.")
                )
            }

            val parsedRole = DemoRole.entries.firstOrNull { it.name == cred.role } ?: DemoRole.TELLER
            if (parsedRole == DemoRole.DOSEN && !isDosenHere) {
                return Result.failure(
                    SecurityException("Akun dosen_pbs hanya dapat diakses oleh akun Google Dosen pengampu kelas.")
                )
            }

            Result.success(
                DemoAccount(
                    username = cred.username,
                    password = "",
                    displayName = cred.displayName,
                    role = parsedRole,
                    unit = "$classId • ${cred.unit}",
                    isStudentAccount = !isDosenHere
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            val msg = e.localizedMessage.orEmpty()
            if (msg.contains("PERMISSION_DENIED", ignoreCase = true)) {
                Result.failure(
                    SecurityException("Akses kredensial ditolak server: pastikan Dosen telah membuka kunci & memberi ACC pada tab Mahasiswa (Email & Kunci).")
                )
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun ensureSyariahRegulationsSeeded(): Result<Unit> {
        val path = "syariah_regulations"
        return try {
            val uid = requireUserId()
            if (!isPrimaryDosen()) return Result.success(Unit)
            val coll = db.collection("syariah_regulations")
            val existingSnap = coll.limit(1).get().await()
            if (existingSnap.isEmpty) {
                for (reg in DEFAULT_SYARIAH_REGULATIONS) {
                    coll.document(reg.regId).set(reg.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSyariahRegulations(): Flow<List<SyariahRegulationDoc>> = flow {
        requireUserId()
        emitAll(
            db.collection("syariah_regulations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SyariahRegulationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.code }
                }
        )
    }

    suspend fun saveSyariahRegulation(
        regIdRaw: String,
        code: String,
        title: String,
        category: RegulationCategory,
        relatedModule: String,
        summary: String,
        journalGuide: String,
        keywordsRaw: String
    ): Result<Unit> {
        val cleanId = regIdRaw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_\\-]+"), "-")
            .trim('-')
            .take(64)
        if (cleanId.length < 2) {
            return Result.failure(IllegalArgumentException("Kode/ID regulasi minimal 2 karakter huruf/angka."))
        }
        val cleanCode = code.trim()
        val cleanTitle = title.trim()
        val cleanModule = relatedModule.trim()
        val cleanSummary = summary.trim()
        if (cleanCode.length !in 2..40) {
            return Result.failure(IllegalArgumentException("Nomor/kode PSAK atau regulasi wajib diisi (2-40 karakter)."))
        }
        if (cleanTitle.length !in 3..140) {
            return Result.failure(IllegalArgumentException("Judul regulasi wajib diisi (3-140 karakter)."))
        }
        if (cleanModule.length !in 2..60) {
            return Result.failure(IllegalArgumentException("Modul praktikum terkait wajib diisi (2-60 karakter)."))
        }
        if (cleanSummary.length !in 5..1500) {
            return Result.failure(IllegalArgumentException("Ringkasan regulasi minimal 5 karakter."))
        }
        val safeCategory = if (category == RegulationCategory.SEMUA) {
            RegulationCategory.PSAK_SYARIAH.label
        } else category.label
        val keywords = keywordsRaw.split(",")
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .take(20)

        val path = "syariah_regulations/$cleanId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("syariah_regulations").document(cleanId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val doc = SyariahRegulationDoc(
                    id = cleanId,
                    regId = cleanId,
                    code = cleanCode,
                    title = cleanTitle,
                    category = safeCategory,
                    relatedModule = cleanModule,
                    summary = cleanSummary,
                    journalGuide = journalGuide.trim().take(800),
                    keywords = keywords,
                    authorUid = uid
                )
                docRef.set(doc.toCreateMap(uid)).await()
            } else {
                docRef.update(
                    mapOf(
                        "code" to cleanCode,
                        "title" to cleanTitle,
                        "category" to safeCategory,
                        "relatedModule" to cleanModule,
                        "summary" to cleanSummary,
                        "journalGuide" to journalGuide.trim().take(800),
                        "keywords" to keywords,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchClassRoom(rawClassCode: String): Result<ClassRoomDoc?> {
        val code = rawClassCode.trim().uppercase(Locale.ROOT)
        val path = "class_rooms/$code"
        return try {
            requireUserId()
            if (code.length !in 4..40 || !code.matches(Regex("^[A-Z0-9_\\-]+$"))) {
                return Result.failure(IllegalArgumentException("Format kode kelas tidak valid."))
            }
            val snap = db.collection("class_rooms").document(code).get().await()
            val doc = snap.toObject(ClassRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(doc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeOwnedClassRooms(ownerId: String): Flow<List<ClassRoomDoc>> = flow {
        val uid = requireUserId()
        require(uid == ownerId) { "UID sesi tidak cocok." }
        emitAll(
            db.collection("class_rooms")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    fun observeClassRoom(classId: String): Flow<ClassRoomDoc?> = flow {
        requireUserId()
        emitAll(
            db.collection("class_rooms").document(classId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(ClassRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    suspend fun updateClassRoomSettings(
        classId: String,
        sessionTitle: String,
        lecturerName: String,
        activeScenario: String,
        appDownloadLink: String,
        approvalRequired: Boolean,
        roleplayOpen: Boolean
    ): Result<Unit> {
        val path = "class_rooms/$classId"
        return try {
            requireUserId()
            require(sessionTitle.trim().length in 1..120) { "Judul sesi wajib diisi (maks 120 karakter)." }
            require(lecturerName.trim().length in 1..80) { "Nama dosen wajib diisi (maks 80 karakter)." }
            val cleanLink = appDownloadLink.trim()
            if (cleanLink.isNotEmpty()) {
                require(cleanLink.startsWith("http://") || cleanLink.startsWith("https://")) {
                    "Tautan aplikasi harus diawali http:// atau https:// atau dikosongkan."
                }
            }
            db.collection("class_rooms").document(classId).update(
                mapOf(
                    "sessionTitle" to sessionTitle.trim(),
                    "lecturerName" to lecturerName.trim(),
                    "activeScenario" to activeScenario.trim().take(300),
                    "appDownloadLink" to cleanLink.take(400),
                    "approvalRequired" to approvalRequired,
                    "roleplayOpen" to roleplayOpen,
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

    suspend fun updateDosenAccessLock(
        classId: String,
        newPlainPasswordOrNull: String?,
        accessKeyHint: String,
        appKeyShared: Boolean
    ): Result<Unit> {
        val path = "class_rooms/$classId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "appKeyShared" to appKeyShared,
                "accessKeyHint" to accessKeyHint.trim().take(100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanPass = newPlainPasswordOrNull?.trim().orEmpty()
            if (cleanPass.isNotEmpty()) {
                require(cleanPass.length in 4..64) {
                    "Sandi akses kelas minimal 4 karakter."
                }
                val salt = ClassSecurityHelper.generateSalt()
                val hash = ClassSecurityHelper.hashPassword(salt, cleanPass)
                updates["accessKeySalt"] = salt
                updates["accessKeyHash"] = hash
                saveDosenLocalAccessKey(classId, cleanPass)
            } else {
                val snap = db.collection("class_rooms").document(classId).get().await()
                val existingHash = snap.getString("accessKeyHash").orEmpty()
                if (appKeyShared && existingHash.length != 64) {
                    return Result.failure(
                        IllegalStateException("Tetapkan sandi akses Dosen terlebih dahulu sebelum membuka kunci kelas.")
                    )
                }
            }
            db.collection("class_rooms").document(classId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitJoinRequest(
        classRoom: ClassRoomDoc,
        studentName: String,
        nim: String,
        enteredAccessKey: String,
        requestedRole: RoleplayRole,
        devicePlatform: DevicePlatform
    ): Result<Unit> {
        val classId = classRoom.id.ifBlank { classRoom.classCode }
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "class_rooms/$classId/join_requests/$uid"
        return try {
            val currentUid = requireUserId()
            val email = requireUserEmail()
            val cleanName = studentName.trim()
            require(cleanName.length in 2..80) { "Nama lengkap wajib diisi (minimal 2 karakter)." }
            require(nim.trim().length <= 30) { "NIM maksimal 30 karakter." }
            require(classRoom.appKeyShared && classRoom.isPasswordConfigured) {
                "Aplikasi masih dikunci oleh Dosen (${classRoom.lecturerName}). Tunggu hingga Dosen membuka kunci dan membagikan sandinya."
            }
            val cleanKey = enteredAccessKey.trim()
            require(cleanKey.isNotEmpty()) { "Masukkan sandi akses yang dibagikan oleh Dosen." }
            val verifiedOk = ClassSecurityHelper.verifyPassword(
                salt = classRoom.accessKeySalt,
                rawPassword = cleanKey,
                expectedHash = classRoom.accessKeyHash
            )
            require(verifiedOk) {
                "Sandi akses salah! Pastikan Anda memasukkan sandi terbaru dari Dosen."
            }

            val reqRef = db.collection("class_rooms").document(classId)
                .collection("join_requests").document(currentUid)
            val existing = reqRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to currentUid,
                    "classId" to classId,
                    "classOwnerId" to classRoom.ownerId,
                    "studentName" to cleanName,
                    "studentEmail" to email,
                    "nim" to nim.trim(),
                    "requestedRole" to requestedRole.code,
                    "assignedRole" to requestedRole.code,
                    "devicePlatform" to devicePlatform.label,
                    "status" to JoinRequestStatus.PENDING.code,
                    "verifiedKeyHash" to classRoom.accessKeyHash,
                    "reviewerNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                reqRef.set(payload).await()
            } else {
                reqRef.update(
                    mapOf(
                        "studentName" to cleanName,
                        "nim" to nim.trim(),
                        "requestedRole" to requestedRole.code,
                        "assignedRole" to requestedRole.code,
                        "devicePlatform" to devicePlatform.label,
                        "status" to JoinRequestStatus.PENDING.code,
                        "verifiedKeyHash" to classRoom.accessKeyHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyJoinRequest(classId: String, userId: String): Flow<JoinRequestDoc?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "UID sesi tidak cocok." }
        emitAll(
            db.collection("class_rooms").document(classId)
                .collection("join_requests").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(JoinRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    fun observeJoinRequestsForDosen(classId: String, ownerId: String): Flow<List<JoinRequestDoc>> = flow {
        requireUserId()
        emitAll(
            db.collection("class_rooms").document(classId)
                .collection("join_requests")
                .whereEqualTo("classOwnerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(JoinRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    suspend fun reviewJoinRequest(
        classId: String,
        studentUid: String,
        status: JoinRequestStatus,
        assignedRole: RoleplayRole,
        reviewerNote: String
    ): Result<Unit> {
        val path = "class_rooms/$classId/join_requests/$studentUid"
        return try {
            requireUserId()
            require(studentUid.isNotBlank()) { "Student UID tidak boleh kosong." }
            db.collection("class_rooms").document(classId)
                .collection("join_requests").document(studentUid)
                .update(
                    mapOf(
                        "status" to status.code,
                        "assignedRole" to assignedRole.code,
                        "reviewerNote" to reviewerNote.trim().take(200),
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

    fun observeClassLedger(classId: String): Flow<ClassLedgerState?> = flow {
        requireUserId()
        emitAll(
            db.collection("class_rooms").document(classId)
                .collection("ledgers").document("main")
                .snapshots()
                .map { snap -> ClassLedgerState.fromSnapshot(snap) }
        )
    }

    suspend fun commitLedgerTransaction(
        classId: String,
        transform: (ClassLedgerState) -> ClassLedgerState
    ): Result<ClassLedgerState> {
        val path = "class_rooms/$classId/ledgers/main"
        return try {
            requireUserId()
            val docRef = db.document(path)
            val updated = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val current = ClassLedgerState.fromSnapshot(snap)
                    ?: throw IllegalStateException("Buku besar kelas belum tersedia.")
                val next = transform(current)
                tx.update(docRef, next.toUpdateMap())
                next
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetLedgerToSeed(classId: String, modeOnly: BankSystemMode? = null): Result<Unit> {
        val path = "class_rooms/$classId/ledgers/main"
        return try {
            requireUserId()
            val email = requireUserEmail()
            val seed = BankLabRepository.createInitialSeed()
            val convSeed = BankLabRepository.createInitialConvSeed()
            val docRef = db.document(path)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val existing = ClassLedgerState.fromSnapshot(snap)
                val currentOwner = snap.getString("classOwnerId") ?: requireUserId()
                val resetSyariah = modeOnly == null || modeOnly == BankSystemMode.SYARIAH
                val resetConv = modeOnly == null || modeOnly == BankSystemMode.KONVENSIONAL

                val resetState = ClassLedgerState(
                    classId = classId,
                    classOwnerId = currentOwner,
                    customers = if (resetSyariah) seed.customers else existing?.customers ?: seed.customers,
                    transactions = if (resetSyariah) seed.transactions else existing?.transactions ?: seed.transactions,
                    financings = if (resetSyariah) seed.financings else existing?.financings ?: seed.financings,
                    journalEntries = if (resetSyariah) seed.journalEntries else existing?.journalEntries ?: seed.journalEntries,
                    bosmRequests = if (modeOnly == null) emptyList() else (existing?.bosmRequests ?: emptyList()).filter {
                        it.bankMode != modeOnly.name
                    },
                    nextCifSeq = if (resetSyariah) seed.nextCifSeq else existing?.nextCifSeq ?: seed.nextCifSeq,
                    nextAccountSeq = if (resetSyariah) seed.nextAccountSeq else existing?.nextAccountSeq ?: seed.nextAccountSeq,
                    nextTxSeq = if (resetSyariah) seed.nextTxSeq else existing?.nextTxSeq ?: seed.nextTxSeq,
                    nextContractSeq = if (resetSyariah) seed.nextContractSeq else existing?.nextContractSeq ?: seed.nextContractSeq,
                    convCustomers = if (resetConv) convSeed.customers else existing?.convCustomers ?: convSeed.customers,
                    convTransactions = if (resetConv) convSeed.transactions else existing?.convTransactions ?: convSeed.transactions,
                    convCredits = if (resetConv) convSeed.credits else existing?.convCredits ?: convSeed.credits,
                    convJournals = if (resetConv) convSeed.journals else existing?.convJournals ?: convSeed.journals,
                    convNextCifSeq = if (resetConv) convSeed.nextCifSeq else existing?.convNextCifSeq ?: convSeed.nextCifSeq,
                    convNextAccountSeq = if (resetConv) convSeed.nextAccountSeq else existing?.convNextAccountSeq ?: convSeed.nextAccountSeq,
                    convNextTxSeq = if (resetConv) convSeed.nextTxSeq else existing?.convNextTxSeq ?: convSeed.nextTxSeq,
                    convNextContractSeq = if (resetConv) convSeed.nextContractSeq else existing?.convNextContractSeq ?: convSeed.nextContractSeq,
                    lastUpdatedByEmail = email,
                    lastUpdatedByRole = "DOSEN"
                )
                if (!snap.exists()) {
                    tx.set(docRef, resetState.toCreateMap())
                } else {
                    tx.update(docRef, resetState.toUpdateMap())
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        private const val DOSEN_KEY_PREFS = "inbi_dosen_access_key_prefs"
    }
}
