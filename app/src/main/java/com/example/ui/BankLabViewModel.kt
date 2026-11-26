package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreClassRepository
import com.example.data.GroundedSource
import com.example.data.ShariaAiRepository
import com.example.model.BOSM_AUTHORIZATION_PASSWORD
import com.example.model.BankFormatters
import com.example.model.BankSystemMode
import com.example.model.BankTransaction
import com.example.model.BankUiModule
import com.example.model.ClassLedgerState
import com.example.model.ClassRoomDoc
import com.example.model.ConvBankTransaction
import com.example.model.ConvCreditFacility
import com.example.model.ConvCreditProduct
import com.example.model.ConvCustomerAccount
import com.example.model.ConvJournalEntry
import com.example.model.ConvSavingsProduct
import com.example.model.ConvTellerTxType
import com.example.model.CustomerAccount
import com.example.model.DEFAULT_CLASS_ID
import com.example.model.DemoAccount
import com.example.model.DemoRole
import com.example.model.DevicePlatform
import com.example.model.FinancingProduct
import com.example.model.JournalEntry
import com.example.model.JournalModule
import com.example.model.JoinRequestDoc
import com.example.model.JoinRequestStatus
import com.example.model.MurabahahFinancing
import com.example.model.RegulationCategory
import com.example.model.RemoteBosmRequest
import com.example.model.RoleplayRole
import com.example.model.SHARED_APP_URL
import com.example.model.SavingsProduct
import com.example.model.SyariahRegulationDoc
import com.example.model.TELLER_BOSM_THRESHOLD
import com.example.model.TellerTxType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PendingBosmAction {
    val title: String
    val summary: String
    val amount: Long
    val bankMode: BankSystemMode

    data class TellerWithdrawal(
        val accountNumber: String,
        val customerName: String,
        override val amount: Long,
        val description: String
    ) : PendingBosmAction {
        override val bankMode: BankSystemMode = BankSystemMode.SYARIAH
        override val title: String = "Otorisasi Tarik Tunai Syariah > Rp 5.000.000"
        override val summary: String =
            "SOP BSI mewajibkan persetujuan BOSM untuk penarikan tunai di atas Rp 5.000.000 pada rekening $accountNumber ($customerName)."
    }

    data class MurabahahDisbursement(
        val customer: CustomerAccount,
        val product: FinancingProduct,
        val purpose: String,
        val costPrice: Long,
        val bankMargin: Long,
        val tenorMonths: Int
    ) : PendingBosmAction {
        override val bankMode: BankSystemMode = BankSystemMode.SYARIAH
        override val title: String = "Otorisasi Pencairan ${product.productName}"
        override val amount: Long = costPrice + bankMargin
        override val summary: String =
            "Persetujuan BOSM untuk pencairan ${product.productName} (${product.akad}) a.n. ${customer.fullName} (Pokok ${BankFormatters.formatRupiah(costPrice)}, Total Kewajiban ${BankFormatters.formatRupiah(costPrice + bankMargin)}, Tenor $tenorMonths bln)."
    }

    data class ConvWithdrawal(
        val accountNumber: String,
        val customerName: String,
        override val amount: Long,
        val description: String
    ) : PendingBosmAction {
        override val bankMode: BankSystemMode = BankSystemMode.KONVENSIONAL
        override val title: String = "ACC Kepala Cabang — Tarik Tunai Konvensional > Rp 5 Jt"
        override val summary: String =
            "SOP Bank Konvensional mewajibkan otorisasi Supervisor / Pimpinan Cabang untuk penarikan tunai di atas Rp 5.000.000 pada rekening $accountNumber ($customerName)."
    }

    data class ConvCreditDisbursement(
        val customer: ConvCustomerAccount,
        val product: ConvCreditProduct,
        val purpose: String,
        val principalAmount: Long,
        val annualInterestRatePct: Double,
        val tenorMonths: Int
    ) : PendingBosmAction {
        override val bankMode: BankSystemMode = BankSystemMode.KONVENSIONAL
        override val title: String = "ACC Komite Kredit — ${product.productName}"
        override val amount: Long = principalAmount
        override val summary: String =
            "Otorisasi Pimpinan Cabang untuk realisasi ${product.productName} a.n. ${customer.fullName} sebesar ${BankFormatters.formatRupiah(principalAmount)} (Bunga ${String.format("%.2f%%", annualInterestRatePct)} p.a., Tenor $tenorMonths bln)."
    }
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Error(val message: String) : AiUiState
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val sources: List<GroundedSource> = emptyList(),
    val searchSuggestionsHtml: String? = null,
    val timestamp: String = BankFormatters.nowTimestamp()
)

data class BankLabUiState(
    val currentUserId: String = "",
    val currentUserEmail: String = "",
    val currentUserDisplayName: String = "",
    val isPrimaryDosen: Boolean = false,
    val isLoadingClassroom: Boolean = true,
    val classroomError: String? = null,
    val activeClassRoom: ClassRoomDoc? = null,
    val ownedClassRooms: List<ClassRoomDoc> = emptyList(),
    val myJoinRequest: JoinRequestDoc? = null,
    val joinRequests: List<JoinRequestDoc> = emptyList(),
    val isSubmittingRequest: Boolean = false,
    val isValidatingLogin: Boolean = false,
    val loginError: String? = null,
    val hasAuthenticatedPortalRole: Boolean = false,
    val isInRoleplayWorkspace: Boolean = false,
    val loggedInUser: DemoAccount? = null,
    val selectedBankMode: BankSystemMode = BankSystemMode.SYARIAH,
    val selectedModule: BankUiModule = BankUiModule.DASHBOARD,
    val dosenPlainAccessKey: String = "",
    // Unit Bank Syariah (terpisah)
    val customers: List<CustomerAccount> = emptyList(),
    val transactions: List<BankTransaction> = emptyList(),
    val financings: List<MurabahahFinancing> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    // Unit Bank Konvensional (terpisah)
    val convCustomers: List<ConvCustomerAccount> = emptyList(),
    val convTransactions: List<ConvBankTransaction> = emptyList(),
    val convCredits: List<ConvCreditFacility> = emptyList(),
    val convJournals: List<ConvJournalEntry> = emptyList(),
    val bosmRequests: List<RemoteBosmRequest> = emptyList(),
    val journalFilter: JournalModule = JournalModule.SEMUA,
    val nextCifSeq: Int = 3,
    val nextAccountSeq: Long = 7100800101L,
    val nextTxSeq: Int = 1005,
    val nextContractSeq: Int = 2,
    val lastSyncedBy: String = "",
    val isCommittingTx: Boolean = false,
    val pendingBosmAction: PendingBosmAction? = null,
    val bosmError: String? = null,
    val activeReceipt: BankTransaction? = null,
    val activeConvReceipt: ConvBankTransaction? = null,
    val snackbarMessage: String? = null,
    val regulations: List<SyariahRegulationDoc> = emptyList(),
    val isLoadingRegulations: Boolean = true,
    val regulationSearchQuery: String = "",
    val regulationCategoryFilter: RegulationCategory = RegulationCategory.SEMUA,
    val aiUiState: AiUiState = AiUiState.Idle,
    val aiMessages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = "welcome-ai",
            isUser = false,
            text = "Assalamu'alaikum! Saya Asisten Dual Core Banking Gemini untuk Laboratorium Bank Syariah & Konvensional INBI KC Tangerang.\n\nSilakan konsultasikan akad Syariah (Wadiah, Mudharabah, Murabahah, Ijarah, Qardh), PSAK Syariah 101–109, maupun operasional Bank Konvensional (Bunga Simpanan/PPh 20%, Kliring/BI-FAST, Kredit KMK/KPR & SAK)."
        )
    )
) {
    // Syariah Metrics
    val totalDpk: Long get() = customers.sumOf { it.balance }
    val totalOutstandingMurabahah: Long get() = financings.sumOf { it.remainingReceivable }
    val totalDebit: Long get() = journalEntries.sumOf { it.debit }
    val totalCredit: Long get() = journalEntries.sumOf { it.credit }
    val isJournalBalanced: Boolean get() = totalDebit == totalCredit

    // Konvensional Metrics
    val totalConvDpk: Long get() = convCustomers.sumOf { it.balance }
    val totalOutstandingCredits: Long get() = convCredits.sumOf { it.remainingPrincipal }
    val totalConvDebit: Long get() = convJournals.sumOf { it.debit }
    val totalConvCredit: Long get() = convJournals.sumOf { it.credit }
    val isConvJournalBalanced: Boolean get() = totalConvDebit == totalConvCredit

    val pendingJoinCount: Int get() = joinRequests.count { it.status == JoinRequestStatus.PENDING.code }
    val pendingBosmCount: Int get() = bosmRequests.count { it.status == "PENDING" }
    val isClassDosen: Boolean
        get() = isPrimaryDosen || (activeClassRoom?.ownerId == currentUserId && currentUserId.isNotBlank())
}

class BankLabViewModel(
    private val classRepo: FirestoreClassRepository,
    private val aiRepository: ShariaAiRepository,
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val currentUserDisplayName: String,
    private val isPrimaryDosen: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        BankLabUiState(
            currentUserId = currentUserId,
            currentUserEmail = currentUserEmail,
            currentUserDisplayName = currentUserDisplayName,
            isPrimaryDosen = isPrimaryDosen
        )
    )
    val uiState: StateFlow<BankLabUiState> = _uiState.asStateFlow()

    private var classRoomJob: Job? = null
    private var ownedClassesJob: Job? = null
    private var myJoinJob: Job? = null
    private var joinQueueJob: Job? = null
    private var ledgerJob: Job? = null
    private var regulationsJob: Job? = null
    private var observedLedgerClassId: String? = null
    private var userRequestedPortalStay: Boolean = false

    init {
        bootstrapSession()
    }

    private fun bootstrapSession() {
        viewModelScope.launch {
            startRegulationsObserver()
            if (isPrimaryDosen) {
                launch { classRepo.ensureSyariahRegulationsSeeded() }
                val res = classRepo.ensureDefaultClassRoomForDosen()
                res.onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoadingClassroom = false,
                            classroomError = e.localizedMessage ?: "Gagal memuat ruang kelas dosen."
                        )
                    }
                }
                startOwnedClassObserver()
                attachToClassRoom(DEFAULT_CLASS_ID, autoEnterAsDosen = true)
            } else {
                startOwnedClassObserver()
                lookupAndWatchClassRoom(DEFAULT_CLASS_ID)
            }
        }
    }

    private fun startRegulationsObserver() {
        regulationsJob?.cancel()
        regulationsJob = viewModelScope.launch {
            classRepo.observeSyariahRegulations()
                .catch { error ->
                    val fe = unwrapFirestoreException(error)
                    if (fe == null && error is CancellationException) throw error
                    Log.w(TAG, "Syariah regulations observer error", fe ?: error)
                    _uiState.update { it.copy(isLoadingRegulations = false) }
                }
                .collect { items ->
                    _uiState.update {
                        it.copy(
                            regulations = items,
                            isLoadingRegulations = false
                        )
                    }
                }
        }
    }

    private fun startOwnedClassObserver() {
        ownedClassesJob?.cancel()
        ownedClassesJob = viewModelScope.launch {
            classRepo.observeOwnedClassRooms(currentUserId)
                .catch { error ->
                    val fe = unwrapFirestoreException(error)
                    if (fe == null && error is CancellationException) throw error
                    Log.w(TAG, "Owned classrooms error", fe ?: error)
                }
                .collect { owned ->
                    _uiState.update { it.copy(ownedClassRooms = owned) }
                }
        }
    }

    fun lookupAndWatchClassRoom(rawClassCode: String) {
        val code = rawClassCode.trim().uppercase()
        if (code.length < 4) {
            _uiState.update { it.copy(classroomError = "Kode kelas minimal 4 karakter.") }
            return
        }
        _uiState.update { it.copy(isLoadingClassroom = true, classroomError = null) }
        viewModelScope.launch {
            classRepo.fetchClassRoom(code).fold(
                onSuccess = { room ->
                    if (room == null) {
                        _uiState.update {
                            it.copy(
                                isLoadingClassroom = false,
                                activeClassRoom = null,
                                classroomError = if (code == DEFAULT_CLASS_ID) {
                                    "Kelas $code belum dibuka oleh Dosen ($currentUserEmail / samsrdy2003@gmail.com)."
                                } else {
                                    "Kode kelas \"$code\" tidak ditemukan. Pastikan kode dari Dosen sudah benar."
                                }
                            )
                        }
                    } else {
                        val isOwnerOrPrimary = isPrimaryDosen || room.ownerId == currentUserId
                        attachToClassRoom(code, autoEnterAsDosen = isOwnerOrPrimary)
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isLoadingClassroom = false,
                            classroomError = e.localizedMessage ?: "Gagal memeriksa kode kelas."
                        )
                    }
                }
            )
        }
    }

    fun createCustomClassRoom(
        classCode: String,
        sessionTitle: String,
        lecturerName: String,
        initialAccessPassword: String = ""
    ) {
        _uiState.update { it.copy(isLoadingClassroom = true, classroomError = null) }
        viewModelScope.launch {
            classRepo.createOrGetCustomClassRoom(
                rawClassCode = classCode,
                sessionTitle = sessionTitle,
                lecturerName = lecturerName,
                rawAccessPassword = initialAccessPassword,
                appDownloadLink = SHARED_APP_URL
            ).fold(
                onSuccess = { room ->
                    val code = room.classCode.ifBlank { classCode.trim().uppercase() }
                    attachToClassRoom(code, autoEnterAsDosen = (room.ownerId == currentUserId || isPrimaryDosen))
                    showMessage("Kelas roleplay $code siap digunakan!")
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isLoadingClassroom = false,
                            classroomError = e.localizedMessage ?: "Gagal membuat ruang kelas."
                        )
                    }
                }
            )
        }
    }

    private fun isStudentGateSatisfied(room: ClassRoomDoc?, req: JoinRequestDoc?): Boolean {
        if (room == null || req == null) return false
        return room.appKeyShared &&
            room.isPasswordConfigured &&
            req.status == JoinRequestStatus.APPROVED.code &&
            req.verifiedKeyHash == room.accessKeyHash
    }

    private fun attachToClassRoom(classId: String, autoEnterAsDosen: Boolean) {
        classRoomJob?.cancel()
        myJoinJob?.cancel()
        joinQueueJob?.cancel()
        if (observedLedgerClassId != classId) {
            ledgerJob?.cancel()
            observedLedgerClassId = null
        }

        classRoomJob = viewModelScope.launch {
            classRepo.observeClassRoom(classId)
                .catch { error ->
                    val fe = unwrapFirestoreException(error)
                    if (fe == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(
                            isLoadingClassroom = false,
                            classroomError = (fe ?: error).localizedMessage ?: "Gagal menyinkronkan kelas."
                        )
                    }
                }
                .collect { room ->
                    val isDosenHere = isPrimaryDosen || room?.ownerId == currentUserId
                    val savedPlainKey = if (isDosenHere) classRepo.getDosenLocalAccessKey(classId) else ""
                    var unlockedForStudent = false
                    _uiState.update { current ->
                        val fallbackDosenAccount = DemoAccount(
                            username = currentUserEmail.ifBlank { "dosen_pbs" },
                            password = "",
                            displayName = currentUserDisplayName.ifBlank {
                                room?.lecturerName ?: "Dosen Pengampu"
                            },
                            role = current.loggedInUser?.role ?: DemoRole.DOSEN,
                            unit = "${room?.classCode ?: classId} • Dosen",
                            isStudentAccount = false
                        )
                        val currentUserAccount = if (isDosenHere) {
                            current.loggedInUser ?: fallbackDosenAccount
                        } else current.loggedInUser

                        unlockedForStudent = if (isDosenHere) true else isStudentGateSatisfied(room, current.myJoinRequest)
                        val wasEntered = current.isInRoleplayWorkspace
                        val shouldEnter = if (isDosenHere) {
                            !userRequestedPortalStay || current.hasAuthenticatedPortalRole
                        } else {
                            unlockedForStudent && (!userRequestedPortalStay || current.hasAuthenticatedPortalRole)
                        }

                        current.copy(
                            isLoadingClassroom = false,
                            activeClassRoom = room,
                            loggedInUser = currentUserAccount,
                            dosenPlainAccessKey = if (isDosenHere) savedPlainKey else "",
                            hasAuthenticatedPortalRole = if (isDosenHere && shouldEnter) true else current.hasAuthenticatedPortalRole,
                            isInRoleplayWorkspace = shouldEnter,
                            selectedModule = if (isDosenHere && shouldEnter && !wasEntered && !current.hasAuthenticatedPortalRole) {
                                BankUiModule.BACK_OFFICE
                            } else current.selectedModule
                        )
                    }
                    if (room != null && isDosenHere) {
                        ensureJoinQueueObserver(classId, room.ownerId)
                        ensureLedgerObserver(classId)
                    } else if (!isDosenHere) {
                        if (unlockedForStudent) {
                            ensureLedgerObserver(classId)
                        } else {
                            ledgerJob?.cancel()
                            observedLedgerClassId = null
                        }
                    }
                }
        }

        if (!autoEnterAsDosen) {
            myJoinJob = viewModelScope.launch {
                classRepo.observeMyJoinRequest(classId, currentUserId)
                    .catch { error ->
                        val fe = unwrapFirestoreException(error)
                        if (fe == null && error is CancellationException) throw error
                        _uiState.update {
                            it.copy(classroomError = (fe ?: error).localizedMessage ?: "Gagal memantau status izin.")
                        }
                    }
                    .collect { req ->
                        var shouldObserveLedger = false
                        _uiState.update { current ->
                            val room = current.activeClassRoom
                            val isDosenHere = isPrimaryDosen || room?.ownerId == currentUserId
                            val unlocked = isDosenHere || isStudentGateSatisfied(room, req)
                            shouldObserveLedger = unlocked

                            val assigned = RoleplayRole.fromCode(req?.assignedRole)
                            val demoRole = assigned.toDemoRole()
                            val activeAccount = if (unlocked && req != null && !current.hasAuthenticatedPortalRole) {
                                DemoAccount(
                                    username = req.studentEmail,
                                    password = "",
                                    displayName = "${req.studentName} (${assigned.badge})",
                                    role = demoRole,
                                    unit = "$classId • ${req.devicePlatform}",
                                    isStudentAccount = true
                                )
                            } else current.loggedInUser

                            val defaultModule = when (assigned) {
                                RoleplayRole.CS -> BankUiModule.CS
                                RoleplayRole.TELLER -> BankUiModule.TELLER
                                RoleplayRole.AO -> BankUiModule.AO
                                RoleplayRole.SUPERVISOR -> BankUiModule.DASHBOARD
                                RoleplayRole.NASABAH -> BankUiModule.DASHBOARD
                            }

                            val wasEntered = current.isInRoleplayWorkspace
                            val shouldEnter = if (isDosenHere) {
                                !userRequestedPortalStay || current.hasAuthenticatedPortalRole
                            } else {
                                unlocked && (!userRequestedPortalStay || current.hasAuthenticatedPortalRole)
                            }
                            current.copy(
                                myJoinRequest = req,
                                loggedInUser = activeAccount,
                                hasAuthenticatedPortalRole = if (isDosenHere && shouldEnter) true else current.hasAuthenticatedPortalRole,
                                isInRoleplayWorkspace = shouldEnter,
                                selectedModule = if (shouldEnter && !wasEntered && !current.hasAuthenticatedPortalRole) {
                                    if (isDosenHere) BankUiModule.BACK_OFFICE else defaultModule
                                } else current.selectedModule
                            )
                        }
                        if (shouldObserveLedger) {
                            ensureLedgerObserver(classId)
                        } else {
                            ledgerJob?.cancel()
                            observedLedgerClassId = null
                        }
                    }
            }
        }
    }

    private fun ensureJoinQueueObserver(classId: String, ownerId: String) {
        if (joinQueueJob?.isActive == true) return
        joinQueueJob = viewModelScope.launch {
            classRepo.observeJoinRequestsForDosen(classId, ownerId)
                .catch { error ->
                    val fe = unwrapFirestoreException(error)
                    if (fe == null && error is CancellationException) throw error
                    Log.w(TAG, "Join requests observer error", fe ?: error)
                }
                .collect { requests ->
                    _uiState.update {
                        it.copy(
                            joinRequests = requests.sortedByDescending { r -> r.updatedAt?.seconds ?: 0L }
                        )
                    }
                }
        }
    }

    private fun ensureLedgerObserver(classId: String) {
        if (observedLedgerClassId == classId && ledgerJob?.isActive == true) return
        ledgerJob?.cancel()
        observedLedgerClassId = classId
        ledgerJob = viewModelScope.launch {
            classRepo.observeClassLedger(classId)
                .catch { error ->
                    val fe = unwrapFirestoreException(error)
                    if (fe == null && error is CancellationException) throw error
                    Log.w(TAG, "Ledger observer error", fe ?: error)
                    val isPerm = fe?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                    if (!isPerm) {
                        _uiState.update {
                            it.copy(classroomError = (fe ?: error).localizedMessage ?: "Gagal membaca buku besar kelas.")
                        }
                    }
                }
                .collect { ledger ->
                    if (ledger != null) {
                        _uiState.update { current ->
                            current.copy(
                                customers = ledger.customers,
                                transactions = ledger.transactions,
                                financings = ledger.financings,
                                journalEntries = ledger.journalEntries,
                                convCustomers = ledger.convCustomers,
                                convTransactions = ledger.convTransactions,
                                convCredits = ledger.convCredits,
                                convJournals = ledger.convJournals,
                                bosmRequests = ledger.bosmRequests,
                                nextCifSeq = ledger.nextCifSeq,
                                nextAccountSeq = ledger.nextAccountSeq,
                                nextTxSeq = ledger.nextTxSeq,
                                nextContractSeq = ledger.nextContractSeq,
                                lastSyncedBy = if (ledger.lastUpdatedByEmail.isNotBlank()) {
                                    "${ledger.lastUpdatedByEmail} (${ledger.lastUpdatedByRole})"
                                } else ""
                            )
                        }
                    }
                }
        }
    }

    fun submitJoinRequest(
        studentName: String,
        nim: String,
        enteredAccessKey: String,
        requestedRole: RoleplayRole,
        devicePlatform: DevicePlatform
    ) {
        val room = _uiState.value.activeClassRoom ?: run {
            _uiState.update { it.copy(classroomError = "Pilih dan periksa kode kelas terlebih dahulu.") }
            return
        }
        _uiState.update { it.copy(isSubmittingRequest = true, classroomError = null) }
        viewModelScope.launch {
            classRepo.submitJoinRequest(
                classRoom = room,
                studentName = studentName,
                nim = nim,
                enteredAccessKey = enteredAccessKey,
                requestedRole = requestedRole,
                devicePlatform = devicePlatform
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSubmittingRequest = false,
                            snackbarMessage = "Sandi terverifikasi! Permintaan izin dikirim ke Dosen (${room.lecturerName})."
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isSubmittingRequest = false,
                            classroomError = e.localizedMessage ?: "Gagal mengirim permintaan izin."
                        )
                    }
                }
            )
        }
    }

    fun saveDosenAccessLock(
        newPlainPassword: String?,
        keyHint: String,
        appKeyShared: Boolean
    ): String? {
        if (!_uiState.value.isClassDosen) {
            return "Hanya Dosen yang memegang kendali kunci & sandi aplikasi."
        }
        val classId = _uiState.value.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID
        val cleanPass = newPlainPassword?.trim().orEmpty()
        if (cleanPass.isNotEmpty() && cleanPass.length < 4) {
            return "Sandi kunci aplikasi minimal 4 karakter."
        }
        viewModelScope.launch {
            classRepo.updateDosenAccessLock(
                classId = classId,
                newPlainPasswordOrNull = cleanPass.ifBlank { null },
                accessKeyHint = keyHint,
                appKeyShared = appKeyShared
            ).fold(
                onSuccess = {
                    val savedKey = if (cleanPass.isNotBlank()) cleanPass else classRepo.getDosenLocalAccessKey(classId)
                    _uiState.update {
                        it.copy(
                            dosenPlainAccessKey = savedKey,
                            snackbarMessage = if (appKeyShared) {
                                "Kunci aplikasi DIBUKA & sandi aktif siap dibagikan ke mahasiswa!"
                            } else {
                                "Aplikasi DIKUNCI oleh Dosen. Mahasiswa tidak dapat masuk sebelum Anda membagikannya kembali."
                            }
                        )
                    }
                },
                onFailure = { e ->
                    showMessage("Gagal memperbarui kunci aplikasi: ${e.localizedMessage}")
                }
            )
        }
        return null
    }

    fun approveOrRejectStudent(
        studentUid: String,
        status: JoinRequestStatus,
        assignedRole: RoleplayRole,
        note: String
    ) {
        val classId = _uiState.value.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID
        viewModelScope.launch {
            classRepo.reviewJoinRequest(
                classId = classId,
                studentUid = studentUid,
                status = status,
                assignedRole = assignedRole,
                reviewerNote = note
            ).fold(
                onSuccess = {
                    val label = if (status == JoinRequestStatus.APPROVED) "disetujui (${assignedRole.label})" else "ditolak"
                    showMessage("Izin mahasiswa berhasil $label.")
                },
                onFailure = { e ->
                    showMessage("Gagal memproses izin: ${e.localizedMessage}")
                }
            )
        }
    }

    fun approveAllPendingStudents() {
        val pending = _uiState.value.joinRequests.filter { it.status == JoinRequestStatus.PENDING.code }
        if (pending.isEmpty()) {
            showMessage("Tidak ada permintaan izin mahasiswa yang menunggu.")
            return
        }
        val classId = _uiState.value.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID
        viewModelScope.launch {
            var ok = 0
            pending.forEach { req ->
                val role = RoleplayRole.fromCode(req.requestedRole)
                val res = classRepo.reviewJoinRequest(
                    classId = classId,
                    studentUid = req.userId,
                    status = JoinRequestStatus.APPROVED,
                    assignedRole = role,
                    reviewerNote = "Disetujui serentak oleh Dosen"
                )
                if (res.isSuccess) ok++
            }
            showMessage("$ok permintaan izin mahasiswa berhasil disetujui (ACC)!")
        }
    }

    fun updateClassRoomSettings(
        sessionTitle: String,
        lecturerName: String,
        activeScenario: String,
        appDownloadLink: String,
        approvalRequired: Boolean,
        roleplayOpen: Boolean
    ): String? {
        if (!_uiState.value.isClassDosen) {
            return "Hanya Dosen pengampu kelas yang dapat mengubah pengaturan."
        }
        val classId = _uiState.value.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID
        if (sessionTitle.trim().isEmpty()) return "Judul sesi praktikum wajib diisi."
        if (lecturerName.trim().isEmpty()) return "Nama dosen wajib diisi."
        val link = appDownloadLink.trim()
        if (link.isNotEmpty() && !link.startsWith("http://") && !link.startsWith("https://")) {
            return "Link APK/Web harus diawali https:// atau http://."
        }

        viewModelScope.launch {
            classRepo.updateClassRoomSettings(
                classId = classId,
                sessionTitle = sessionTitle,
                lecturerName = lecturerName,
                activeScenario = activeScenario,
                appDownloadLink = link,
                approvalRequired = approvalRequired,
                roleplayOpen = roleplayOpen
            ).fold(
                onSuccess = {
                    showMessage("Pengaturan kelas & tautan undangan diperbarui!")
                },
                onFailure = { e ->
                    showMessage("Gagal menyimpan pengaturan kelas: ${e.localizedMessage}")
                }
            )
        }
        return null
    }

    fun switchDosenPreviewRole(role: DemoRole) {
        if (!_uiState.value.isClassDosen) return
        val targetModule = when (role) {
            DemoRole.CS -> BankUiModule.CS
            DemoRole.TELLER -> BankUiModule.TELLER
            DemoRole.AO -> BankUiModule.AO
            DemoRole.SUPERVISOR -> BankUiModule.DASHBOARD
            DemoRole.DOSEN -> BankUiModule.BACK_OFFICE
        }
        _uiState.update { current ->
            val updatedAccount = (current.loggedInUser ?: DemoAccount(
                username = currentUserEmail,
                password = "",
                displayName = currentUserDisplayName,
                role = role,
                unit = "Dosen Mode"
            )).copy(role = role)
            current.copy(
                loggedInUser = updatedAccount,
                selectedModule = targetModule,
                snackbarMessage = "Berpindah ke peran roleplay: ${role.label}"
            )
        }
    }

    fun selectBankMode(mode: BankSystemMode) {
        _uiState.update { it.copy(selectedBankMode = mode) }
    }

    fun loginWithFirestoreCredentials(username: String, password: String) {
        val current = _uiState.value
        val classId = current.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        if (cleanUser.isEmpty() || cleanPass.isEmpty()) {
            _uiState.update { it.copy(loginError = "Nama pengguna dan kata sandi wajib diisi.") }
            return
        }
        if (!current.isClassDosen && !isStudentGateSatisfied(current.activeClassRoom, current.myJoinRequest)) {
            _uiState.update {
                it.copy(
                    loginError = "Mahasiswa wajib membuka kunci kelas dan mendapat ACC Dosen terlebih dahulu di tab Mahasiswa (Email & Kunci)."
                )
            }
            return
        }

        _uiState.update { it.copy(isValidatingLogin = true, loginError = null) }
        viewModelScope.launch {
            classRepo.validateStaffCredential(classId, cleanUser, cleanPass).fold(
                onSuccess = { account ->
                    userRequestedPortalStay = false
                    val startModule = when (account.role) {
                        DemoRole.CS -> BankUiModule.CS
                        DemoRole.TELLER -> BankUiModule.TELLER
                        DemoRole.AO -> BankUiModule.AO
                        DemoRole.SUPERVISOR -> BankUiModule.DASHBOARD
                        DemoRole.DOSEN -> BankUiModule.BACK_OFFICE
                    }
                    ensureLedgerObserver(classId)
                    _uiState.update {
                        it.copy(
                            isValidatingLogin = false,
                            loginError = null,
                            loggedInUser = account,
                            hasAuthenticatedPortalRole = true,
                            isInRoleplayWorkspace = true,
                            selectedModule = startModule,
                            snackbarMessage = "Login tervalidasi Firestore: ${account.displayName}"
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isValidatingLogin = false,
                            loginError = e.localizedMessage ?: "Validasi kredensial ke Firestore gagal."
                        )
                    }
                }
            )
        }
    }

    fun clearLoginError() {
        _uiState.update { it.copy(loginError = null, classroomError = null) }
    }

    fun returnToLoginScreen() {
        userRequestedPortalStay = true
        _uiState.update {
            it.copy(
                hasAuthenticatedPortalRole = false,
                isInRoleplayWorkspace = false,
                loginError = null
            )
        }
    }

    fun returnToLobby() {
        returnToLoginScreen()
    }

    fun enterDosenWorkspace() {
        if (_uiState.value.isClassDosen) {
            userRequestedPortalStay = false
            _uiState.update { current ->
                val classId = current.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID
                val dosenAccount = DemoAccount(
                    username = "dosen_pbs",
                    password = "",
                    displayName = current.currentUserDisplayName.ifBlank {
                        current.activeClassRoom?.lecturerName ?: "Dosen Pengampu INBI"
                    },
                    role = DemoRole.DOSEN,
                    unit = "$classId • Dosen Pengampu",
                    isStudentAccount = false
                )
                current.copy(
                    loggedInUser = dosenAccount,
                    hasAuthenticatedPortalRole = true,
                    isInRoleplayWorkspace = true,
                    selectedModule = BankUiModule.BACK_OFFICE,
                    loginError = null
                )
            }
        }
    }

    fun cancelActiveListeners() {
        classRoomJob?.cancel()
        ownedClassesJob?.cancel()
        myJoinJob?.cancel()
        joinQueueJob?.cancel()
        ledgerJob?.cancel()
        regulationsJob?.cancel()
        observedLedgerClassId = null
    }

    fun updateRegulationSearch(query: String) {
        _uiState.update { it.copy(regulationSearchQuery = query) }
    }

    fun selectRegulationCategory(category: RegulationCategory) {
        _uiState.update { it.copy(regulationCategoryFilter = category) }
    }

    fun saveRegulation(
        regId: String,
        code: String,
        title: String,
        category: RegulationCategory,
        relatedModule: String,
        summary: String,
        journalGuide: String,
        keywordsRaw: String
    ): String? {
        if (!_uiState.value.isClassDosen) {
            return "Hanya Dosen pengampu yang dapat menambah atau mengubah pustaka regulasi."
        }
        val cleanCode = code.trim()
        val cleanTitle = title.trim()
        val cleanModule = relatedModule.trim()
        val cleanSummary = summary.trim()
        if (cleanCode.length !in 2..40) return "Kode PSAK/Regulasi wajib diisi (2–40 karakter)."
        if (cleanTitle.length !in 3..140) return "Judul regulasi wajib diisi (3–140 karakter)."
        if (cleanModule.length !in 2..60) return "Modul praktikum terkait wajib diisi (2–60 karakter)."
        if (cleanSummary.length !in 5..1500) return "Ringkasan materi minimal 5 karakter."
        val targetId = regId.trim().ifBlank {
            cleanCode.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        }
        if (targetId.length < 2) return "ID/Kode regulasi tidak valid."

        viewModelScope.launch {
            classRepo.saveSyariahRegulation(
                regIdRaw = targetId,
                code = cleanCode,
                title = cleanTitle,
                category = category,
                relatedModule = cleanModule,
                summary = cleanSummary,
                journalGuide = journalGuide,
                keywordsRaw = keywordsRaw
            ).fold(
                onSuccess = {
                    showMessage("Regulasi $cleanCode berhasil disimpan ke Pustaka Firestore!")
                },
                onFailure = { e ->
                    showMessage("Gagal menyimpan regulasi: ${e.localizedMessage}")
                }
            )
        }
        return null
    }

    fun selectModule(module: BankUiModule) {
        _uiState.update { it.copy(selectedModule = module) }
    }

    fun setJournalFilter(filter: JournalModule) {
        _uiState.update { it.copy(journalFilter = filter) }
    }

    fun dismissReceipt() {
        _uiState.update { it.copy(activeReceipt = null) }
    }

    fun showReceipt(tx: BankTransaction) {
        _uiState.update { it.copy(activeReceipt = tx) }
    }

    fun dismissConvReceipt() {
        _uiState.update { it.copy(activeConvReceipt = null) }
    }

    fun showConvReceipt(tx: ConvBankTransaction) {
        _uiState.update { it.copy(activeConvReceipt = tx) }
    }

    fun dismissBosmDialog() {
        _uiState.update { it.copy(pendingBosmAction = null, bosmError = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun currentOperatorLabel(): String {
        val u = _uiState.value.loggedInUser
        return u?.displayName?.ifBlank { u.username } ?: currentUserEmail
    }

    private fun currentOperatorRoleBadge(): String =
        _uiState.value.loggedInUser?.role?.badge ?: "LAB"

    private fun commitLedger(
        action: (ClassLedgerState) -> LedgerMutationResult
    ) {
        val classId = _uiState.value.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID
        _uiState.update { it.copy(isCommittingTx = true) }
        viewModelScope.launch {
            var mutationResult: LedgerMutationResult? = null
            classRepo.commitLedgerTransaction(classId) { currentLedger ->
                val res = action(currentLedger)
                mutationResult = res
                res.nextState
            }.fold(
                onSuccess = {
                    val res = mutationResult
                    _uiState.update {
                        it.copy(
                            isCommittingTx = false,
                            pendingBosmAction = null,
                            bosmError = null,
                            activeReceipt = res?.generatedReceipt ?: it.activeReceipt,
                            snackbarMessage = res?.successMessage ?: "Transaksi Syariah berhasil disimpan!"
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isCommittingTx = false,
                            snackbarMessage = "Transaksi gagal: ${e.localizedMessage ?: "Coba lagi atau cek status kelas."}"
                        )
                    }
                }
            )
        }
    }

    private fun commitConvLedger(
        action: (ClassLedgerState) -> ConvMutationResult
    ) {
        val classId = _uiState.value.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID
        _uiState.update { it.copy(isCommittingTx = true) }
        viewModelScope.launch {
            var mutationResult: ConvMutationResult? = null
            classRepo.commitLedgerTransaction(classId) { currentLedger ->
                val res = action(currentLedger)
                mutationResult = res
                res.nextState
            }.fold(
                onSuccess = {
                    val res = mutationResult
                    _uiState.update {
                        it.copy(
                            isCommittingTx = false,
                            pendingBosmAction = null,
                            bosmError = null,
                            activeConvReceipt = res?.generatedConvReceipt ?: it.activeConvReceipt,
                            snackbarMessage = res?.successMessage ?: "Transaksi Konvensional berhasil disimpan!"
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isCommittingTx = false,
                            snackbarMessage = "Transaksi gagal: ${e.localizedMessage ?: "Coba lagi atau cek status kelas."}"
                        )
                    }
                }
            )
        }
    }

    // =========================================================================
    // UNIT 1: CORE BANKING SYARIAH
    // =========================================================================
    fun openCustomerAccount(
        fullName: String,
        nik: String,
        phone: String,
        email: String,
        address: String,
        occupation: String,
        product: SavingsProduct,
        nisbahCustomer: Int,
        initialDeposit: Long
    ): String? {
        if (fullName.trim().length < 3) return "Nama lengkap minimal 3 karakter."
        if (nik.trim().length < 8 || !nik.trim().all { it.isDigit() }) {
            return "NIK harus berupa angka (minimal 8–16 digit)."
        }
        if (phone.trim().length < 8) return "Nomor HP tidak valid."
        if (initialDeposit < product.minInitialDeposit) {
            return "Setoran awal minimal untuk ${product.productName} adalah ${BankFormatters.formatRupiah(product.minInitialDeposit)}."
        }
        if (product.supportsNisbah && (nisbahCustomer !in 1..99)) {
            return "Nisbah nasabah harus di antara 1% – 99%."
        }

        val opLabel = currentOperatorLabel()
        val opRole = currentOperatorRoleBadge()
        commitLedger { ledger ->
            CoreBankingEngine.openCustomerAccount(
                state = ledger,
                operatorLabel = opLabel,
                operatorEmail = currentUserEmail,
                operatorRole = opRole,
                fullName = fullName,
                nik = nik,
                phone = phone,
                email = email,
                address = address,
                occupation = occupation,
                product = product,
                nisbahCustomer = nisbahCustomer,
                initialDeposit = initialDeposit
            )
        }
        return null
    }

    fun submitTellerTransaction(
        type: TellerTxType,
        accountNumber: String,
        targetAccountNumber: String?,
        amount: Long,
        description: String
    ): String? {
        val state = _uiState.value
        val source = state.customers.find { it.accountNumber == accountNumber }
            ?: return "Rekening syariah tidak ditemukan."
        if (amount <= 0L) return "Nominal transaksi harus lebih dari Rp 0."

        val cleanDesc = description.trim()
        val opLabel = currentOperatorLabel()
        val opRole = currentOperatorRoleBadge()

        when (type) {
            TellerTxType.SETOR_TUNAI -> {
                val desc = cleanDesc.ifBlank { "Setor Tunai Loket Teller Syariah" }
                commitLedger { ledger ->
                    CoreBankingEngine.executeSetorTunai(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        accountNumber = source.accountNumber,
                        amount = amount,
                        description = desc
                    )
                }
            }
            TellerTxType.TARIK_TUNAI -> {
                if (amount > source.balance) {
                    return "Saldo tidak mencukupi. Saldo tersedia: ${BankFormatters.formatRupiah(source.balance)}."
                }
                val desc = cleanDesc.ifBlank { "Tarik Tunai Loket Teller Syariah" }
                if (amount > TELLER_BOSM_THRESHOLD) {
                    _uiState.update {
                        it.copy(
                            pendingBosmAction = PendingBosmAction.TellerWithdrawal(
                                accountNumber = source.accountNumber,
                                customerName = source.fullName,
                                amount = amount,
                                description = desc
                            ),
                            bosmError = null
                        )
                    }
                } else {
                    commitLedger { ledger ->
                        CoreBankingEngine.executeTarikTunai(
                            state = ledger,
                            operatorLabel = opLabel,
                            operatorEmail = currentUserEmail,
                            operatorRole = opRole,
                            accountNumber = source.accountNumber,
                            amount = amount,
                            description = desc,
                            bosmAuthorized = false,
                            bosmAuthorizer = null
                        )
                    }
                }
            }
            TellerTxType.PEMINDAHBUKUAN -> {
                val targetAcc = targetAccountNumber?.trim().orEmpty()
                if (targetAcc.isBlank()) return "Pilih rekening tujuan pemindahbukuan."
                if (targetAcc == source.accountNumber) return "Rekening asal dan tujuan tidak boleh sama."
                if (state.customers.none { it.accountNumber == targetAcc }) {
                    return "Rekening tujuan $targetAcc tidak ditemukan."
                }
                if (amount > source.balance) {
                    return "Saldo pengirim tidak mencukupi (${BankFormatters.formatRupiah(source.balance)})."
                }
                val desc = cleanDesc.ifBlank { "Pemindahbukuan Internal Syariah" }
                commitLedger { ledger ->
                    CoreBankingEngine.executePemindahbukuan(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        sourceAccountNumber = source.accountNumber,
                        targetAccountNumber = targetAcc,
                        amount = amount,
                        description = desc
                    )
                }
            }
            TellerTxType.ZISWAF_ZAKAT -> {
                if (amount > source.balance) {
                    return "Saldo rekening tidak cukup untuk penyaluran ZISWAF."
                }
                val cat = cleanDesc.ifBlank { "Zakat Maal / Infaq BAZNAS" }
                commitLedger { ledger ->
                    CoreBankingEngine.executeZiswafDonation(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        accountNumber = source.accountNumber,
                        amount = amount,
                        description = cat
                    )
                }
            }
            TellerTxType.DISTRIBUSI_BAGI_HASIL -> {
                if (!source.product.supportsNisbah) {
                    return "Distribusi bagi hasil hanya berlaku untuk rekening Akad Mudharabah."
                }
                commitLedger { ledger ->
                    CoreBankingEngine.executeDistributeBagiHasil(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        accountNumber = source.accountNumber,
                        grossYieldPool = amount
                    )
                }
            }
            else -> return "Jenis transaksi teller syariah tidak dikenali."
        }
        return null
    }

    fun submitMurabahahDisbursement(
        accountNumber: String,
        product: FinancingProduct,
        purpose: String,
        costPrice: Long,
        bankMargin: Long,
        tenorMonths: Int
    ): String? {
        val customer = _uiState.value.customers.find { it.accountNumber == accountNumber }
            ?: return "Pilih nasabah pemohon pembiayaan syariah."
        if (purpose.trim().length < 4) return "Mohon isi tujuan / objek akad pembiayaan."
        if (costPrice < 500_000L) return "Plafon / Harga Pokok pembiayaan minimal Rp 500.000."
        val effectiveMargin = if (product == FinancingProduct.QARDHUL_HASAN) 0L else bankMargin
        if (effectiveMargin < 0L) return "Margin / Imbalan tidak boleh negatif."
        if (tenorMonths <= 0) return "Tenor harus lebih dari 0 bulan."

        _uiState.update {
            it.copy(
                pendingBosmAction = PendingBosmAction.MurabahahDisbursement(
                    customer = customer,
                    product = product,
                    purpose = purpose.trim(),
                    costPrice = costPrice,
                    bankMargin = effectiveMargin,
                    tenorMonths = tenorMonths
                ),
                bosmError = null
            )
        }
        return null
    }

    fun payMurabahahInstallment(contractNo: String, deductFromAccount: Boolean): String? {
        val state = _uiState.value
        val contract = state.financings.find { it.contractNo == contractNo }
            ?: return "Kontrak pembiayaan tidak ditemukan."
        if (contract.isPaidOff) return "Pembiayaan ini sudah lunas."

        val opLabel = currentOperatorLabel()
        val opRole = currentOperatorRoleBadge()
        commitLedger { ledger ->
            CoreBankingEngine.executePayInstallment(
                state = ledger,
                operatorLabel = opLabel,
                operatorEmail = currentUserEmail,
                operatorRole = opRole,
                contractNo = contractNo,
                deductFromAccount = deductFromAccount
            )
        }
        return null
    }

    // =========================================================================
    // UNIT 2: CORE BANKING KONVENSIONAL (TERPISAH)
    // =========================================================================
    fun openConvCustomerAccount(
        fullName: String,
        nik: String,
        phone: String,
        email: String,
        address: String,
        occupation: String,
        product: ConvSavingsProduct,
        annualInterestRatePct: Double,
        initialDeposit: Long
    ): String? {
        if (fullName.trim().length < 3) return "Nama lengkap minimal 3 karakter."
        if (nik.trim().length < 8 || !nik.trim().all { it.isDigit() }) {
            return "NIK harus berupa angka (minimal 8–16 digit)."
        }
        if (phone.trim().length < 8) return "Nomor HP tidak valid."
        if (initialDeposit < product.minInitialDeposit) {
            return "Setoran awal minimal untuk ${product.productName} adalah ${BankFormatters.formatRupiah(product.minInitialDeposit)}."
        }
        if (annualInterestRatePct < 0.0 || annualInterestRatePct > 25.0) {
            return "Suku bunga tahunan (p.a.) harus antara 0% – 25%."
        }

        val opLabel = currentOperatorLabel()
        val opRole = currentOperatorRoleBadge()
        commitConvLedger { ledger ->
            ConvCoreBankingEngine.openConvCustomerAccount(
                state = ledger,
                operatorLabel = opLabel,
                operatorEmail = currentUserEmail,
                operatorRole = opRole,
                fullName = fullName,
                nik = nik,
                phone = phone,
                email = email,
                address = address,
                occupation = occupation,
                product = product,
                annualInterestRatePct = annualInterestRatePct,
                initialDeposit = initialDeposit
            )
        }
        return null
    }

    fun submitConvTellerTransaction(
        type: ConvTellerTxType,
        accountNumber: String,
        targetAccountNumber: String?,
        amount: Long,
        adminFee: Long,
        description: String
    ): String? {
        val state = _uiState.value
        val source = state.convCustomers.find { it.accountNumber == accountNumber }
            ?: return "Rekening konvensional tidak ditemukan."

        val cleanDesc = description.trim()
        val opLabel = currentOperatorLabel()
        val opRole = currentOperatorRoleBadge()

        when (type) {
            ConvTellerTxType.SETOR_TUNAI -> {
                if (amount <= 0L) return "Nominal setor harus lebih dari Rp 0."
                val desc = cleanDesc.ifBlank { "Setor Tunai Loket Konvensional" }
                commitConvLedger { ledger ->
                    ConvCoreBankingEngine.executeSetorTunai(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        accountNumber = source.accountNumber,
                        amount = amount,
                        description = desc
                    )
                }
            }
            ConvTellerTxType.TARIK_TUNAI -> {
                if (amount <= 0L) return "Nominal penarikan harus lebih dari Rp 0."
                if (amount > source.balance) {
                    return "Saldo tidak mencukupi. Saldo tersedia: ${BankFormatters.formatRupiah(source.balance)}."
                }
                val desc = cleanDesc.ifBlank { "Tarik Tunai Loket Konvensional" }
                if (amount > TELLER_BOSM_THRESHOLD) {
                    _uiState.update {
                        it.copy(
                            pendingBosmAction = PendingBosmAction.ConvWithdrawal(
                                accountNumber = source.accountNumber,
                                customerName = source.fullName,
                                amount = amount,
                                description = desc
                            ),
                            bosmError = null
                        )
                    }
                } else {
                    commitConvLedger { ledger ->
                        ConvCoreBankingEngine.executeTarikTunai(
                            state = ledger,
                            operatorLabel = opLabel,
                            operatorEmail = currentUserEmail,
                            operatorRole = opRole,
                            accountNumber = source.accountNumber,
                            amount = amount,
                            description = desc,
                            supervisorAuthorized = false,
                            supervisorAuthorizer = null
                        )
                    }
                }
            }
            ConvTellerTxType.TRANSFER_KLIRING -> {
                if (amount <= 0L) return "Nominal transfer harus lebih dari Rp 0."
                val targetAcc = targetAccountNumber?.trim().orEmpty()
                if (targetAcc.isBlank()) return "Pilih rekening tujuan transfer."
                if (targetAcc == source.accountNumber) return "Rekening asal dan tujuan tidak boleh sama."
                if (state.convCustomers.none { it.accountNumber == targetAcc }) {
                    return "Rekening tujuan $targetAcc tidak ditemukan."
                }
                val totalDebit = amount + adminFee
                if (totalDebit > source.balance) {
                    return "Saldo tidak cukup untuk nominal + biaya admin (${BankFormatters.formatRupiah(totalDebit)})."
                }
                val desc = cleanDesc.ifBlank { "Transfer Kliring / BI-FAST Konvensional" }
                commitConvLedger { ledger ->
                    ConvCoreBankingEngine.executeTransferKliring(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        sourceAccountNumber = source.accountNumber,
                        targetAccountNumber = targetAcc,
                        amount = amount,
                        adminFee = adminFee,
                        description = desc
                    )
                }
            }
            ConvTellerTxType.POSTING_BUNGA -> {
                commitConvLedger { ledger ->
                    ConvCoreBankingEngine.executePostMonthlyInterest(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        accountNumber = source.accountNumber
                    )
                }
            }
            else -> return "Jenis transaksi teller konvensional tidak dikenali."
        }
        return null
    }

    fun submitConvCreditDisbursement(
        accountNumber: String,
        product: ConvCreditProduct,
        purpose: String,
        principalAmount: Long,
        annualInterestRatePct: Double,
        tenorMonths: Int
    ): String? {
        val customer = _uiState.value.convCustomers.find { it.accountNumber == accountNumber }
            ?: return "Pilih debitur konvensional."
        if (purpose.trim().length < 4) return "Mohon isi tujuan penggunaan kredit."
        if (principalAmount < 500_000L) return "Plafon kredit minimal Rp 500.000."
        if (annualInterestRatePct < 1.0 || annualInterestRatePct > 36.0) {
            return "Suku bunga kredit tahunan harus antara 1% – 36% p.a."
        }
        if (tenorMonths <= 0) return "Tenor harus lebih dari 0 bulan."

        _uiState.update {
            it.copy(
                pendingBosmAction = PendingBosmAction.ConvCreditDisbursement(
                    customer = customer,
                    product = product,
                    purpose = purpose.trim(),
                    principalAmount = principalAmount,
                    annualInterestRatePct = annualInterestRatePct,
                    tenorMonths = tenorMonths
                ),
                bosmError = null
            )
        }
        return null
    }

    fun payConvCreditInstallment(contractNo: String, deductFromAccount: Boolean): String? {
        val state = _uiState.value
        val credit = state.convCredits.find { it.contractNo == contractNo }
            ?: return "Kontrak kredit tidak ditemukan."
        if (credit.isPaidOff) return "Fasilitas kredit ini sudah lunas."

        val opLabel = currentOperatorLabel()
        val opRole = currentOperatorRoleBadge()
        commitConvLedger { ledger ->
            ConvCoreBankingEngine.executePayCreditInstallment(
                state = ledger,
                operatorLabel = opLabel,
                operatorEmail = currentUserEmail,
                operatorRole = opRole,
                contractNo = contractNo,
                deductFromAccount = deductFromAccount
            )
        }
        return null
    }

    // =========================================================================
    // OTORISASI SUPERVISOR (SYARIAH BOSM & KONVENSIONAL KEPALA CABANG)
    // =========================================================================
    fun authorizeBosm(passwordInput: String) {
        val pending = _uiState.value.pendingBosmAction ?: return
        if (passwordInput != BOSM_AUTHORIZATION_PASSWORD) {
            _uiState.update {
                it.copy(bosmError = "Kata sandi Supervisor salah. Masukkan password spv2026 atau kirim permintaan ACC online ke Dosen/Supervisor.")
            }
            return
        }

        val opLabel = currentOperatorLabel()
        val opRole = currentOperatorRoleBadge()
        when (pending) {
            is PendingBosmAction.TellerWithdrawal -> {
                commitLedger { ledger ->
                    CoreBankingEngine.executeTarikTunai(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        accountNumber = pending.accountNumber,
                        amount = pending.amount,
                        description = pending.description,
                        bosmAuthorized = true,
                        bosmAuthorizer = "spv_inbi (BOSM)"
                    )
                }
            }
            is PendingBosmAction.MurabahahDisbursement -> {
                commitLedger { ledger ->
                    CoreBankingEngine.executeMurabahahDisbursement(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        accountNumber = pending.customer.accountNumber,
                        product = pending.product,
                        purpose = pending.purpose,
                        costPrice = pending.costPrice,
                        bankMargin = pending.bankMargin,
                        tenorMonths = pending.tenorMonths,
                        bosmAuthorizer = "spv_inbi (BOSM)"
                    )
                }
            }
            is PendingBosmAction.ConvWithdrawal -> {
                commitConvLedger { ledger ->
                    ConvCoreBankingEngine.executeTarikTunai(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        accountNumber = pending.accountNumber,
                        amount = pending.amount,
                        description = pending.description,
                        supervisorAuthorized = true,
                        supervisorAuthorizer = "Kepala Cabang (SPV)"
                    )
                }
            }
            is PendingBosmAction.ConvCreditDisbursement -> {
                commitConvLedger { ledger ->
                    ConvCoreBankingEngine.executeCreditDisbursement(
                        state = ledger,
                        operatorLabel = opLabel,
                        operatorEmail = currentUserEmail,
                        operatorRole = opRole,
                        accountNumber = pending.customer.accountNumber,
                        product = pending.product,
                        purpose = pending.purpose,
                        principalAmount = pending.principalAmount,
                        annualInterestRatePct = pending.annualInterestRatePct,
                        tenorMonths = pending.tenorMonths,
                        supervisorAuthorizer = "Kepala Cabang (SPV)"
                    )
                }
            }
        }
    }

    fun sendBosmRequestOnline() {
        val pending = _uiState.value.pendingBosmAction ?: return
        val opName = currentOperatorLabel()
        val opRole = currentOperatorRoleBadge()
        val reqId = "SPV-${System.currentTimeMillis()}"
        val now = BankFormatters.nowTimestamp()

        val remoteReq = when (pending) {
            is PendingBosmAction.TellerWithdrawal -> RemoteBosmRequest(
                requestId = reqId,
                bankMode = BankSystemMode.SYARIAH.name,
                actionType = "TARIK_TUNAI",
                requestedByName = opName,
                requestedByEmail = currentUserEmail,
                summary = pending.summary,
                amount = pending.amount,
                status = "PENDING",
                accountNumber = pending.accountNumber,
                customerName = pending.customerName,
                description = pending.description,
                createdAtText = now
            )
            is PendingBosmAction.MurabahahDisbursement -> RemoteBosmRequest(
                requestId = reqId,
                bankMode = BankSystemMode.SYARIAH.name,
                actionType = "PENCAIRAN_MURABAHAH",
                requestedByName = opName,
                requestedByEmail = currentUserEmail,
                summary = pending.summary,
                amount = pending.amount,
                status = "PENDING",
                accountNumber = pending.customer.accountNumber,
                customerName = pending.customer.fullName,
                financingProduct = pending.product.name,
                purpose = pending.purpose,
                costPrice = pending.costPrice,
                bankMargin = pending.bankMargin,
                tenorMonths = pending.tenorMonths,
                createdAtText = now
            )
            is PendingBosmAction.ConvWithdrawal -> RemoteBosmRequest(
                requestId = reqId,
                bankMode = BankSystemMode.KONVENSIONAL.name,
                actionType = "CONV_TARIK_TUNAI",
                requestedByName = opName,
                requestedByEmail = currentUserEmail,
                summary = pending.summary,
                amount = pending.amount,
                status = "PENDING",
                accountNumber = pending.accountNumber,
                customerName = pending.customerName,
                description = pending.description,
                createdAtText = now
            )
            is PendingBosmAction.ConvCreditDisbursement -> RemoteBosmRequest(
                requestId = reqId,
                bankMode = BankSystemMode.KONVENSIONAL.name,
                actionType = "PENCAIRAN_KREDIT",
                requestedByName = opName,
                requestedByEmail = currentUserEmail,
                summary = pending.summary,
                amount = pending.amount,
                status = "PENDING",
                accountNumber = pending.customer.accountNumber,
                customerName = pending.customer.fullName,
                financingProduct = pending.product.name,
                purpose = pending.purpose,
                costPrice = pending.principalAmount,
                annualRatePct = pending.annualInterestRatePct,
                tenorMonths = pending.tenorMonths,
                createdAtText = now
            )
        }

        commitLedger { ledger ->
            val updatedReqs = (listOf(remoteReq) + ledger.bosmRequests).take(60)
            LedgerMutationResult(
                nextState = ledger.copy(
                    bosmRequests = updatedReqs,
                    lastUpdatedByEmail = currentUserEmail,
                    lastUpdatedByRole = opRole
                ),
                successMessage = "Permintaan otorisasi Supervisor dikirim ke perangkat Supervisor / Dosen!"
            )
        }
    }

    fun reviewRemoteBosm(requestId: String, approve: Boolean) {
        val canApprove = _uiState.value.isClassDosen ||
            _uiState.value.loggedInUser?.role == DemoRole.SUPERVISOR
        if (!canApprove) {
            showMessage("Hanya Supervisor (BOSM/Kacab) atau Dosen yang dapat menyetujui antrean otorisasi.")
            return
        }
        val reviewerLabel = "${currentOperatorLabel()} (${currentOperatorRoleBadge()})"
        val opRole = currentOperatorRoleBadge()
        commitLedger { ledger ->
            if (approve) {
                CoreBankingEngine.approveRemoteBosmRequest(
                    state = ledger,
                    requestId = requestId,
                    approverLabel = reviewerLabel,
                    approverEmail = currentUserEmail,
                    approverRole = opRole
                )
            } else {
                val updated = ledger.bosmRequests.map {
                    if (it.requestId == requestId) it.copy(status = "REJECTED", reviewedBy = reviewerLabel)
                    else it
                }
                LedgerMutationResult(
                    nextState = ledger.copy(
                        bosmRequests = updated,
                        lastUpdatedByEmail = currentUserEmail,
                        lastUpdatedByRole = opRole
                    ),
                    successMessage = "Permintaan otorisasi ditolak oleh $reviewerLabel."
                )
            }
        }
    }

    // --- RESET DATA PRAKTIKUM (KHUSUS DOSEN) ---
    fun resetLabData(modeOnly: BankSystemMode? = null) {
        if (!_uiState.value.isClassDosen) {
            showMessage("Akses ditolak: Reset Data Praktikum hanya untuk Dosen pengampu.")
            return
        }
        val classId = _uiState.value.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID
        viewModelScope.launch {
            classRepo.resetLedgerToSeed(classId, modeOnly).fold(
                onSuccess = {
                    val label = when (modeOnly) {
                        BankSystemMode.SYARIAH -> "Unit Bank Syariah"
                        BankSystemMode.KONVENSIONAL -> "Unit Bank Konvensional"
                        null -> "Seluruh Data Dual Core Banking"
                    }
                    _uiState.update {
                        it.copy(
                            pendingBosmAction = null,
                            bosmError = null,
                            activeReceipt = null,
                            activeConvReceipt = null,
                            snackbarMessage = "$label kelas $classId berhasil di-reset ke simulasi awal!"
                        )
                    }
                },
                onFailure = { e ->
                    showMessage("Gagal mereset data kelas: ${e.localizedMessage}")
                }
            )
        }
    }

    // --- ASISTEN DUAL CORE BANKING AI ---
    fun askShariaAi(question: String, includeLiveLabMetrics: Boolean = false) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank()) return
        if (_uiState.value.aiUiState is AiUiState.Loading) return

        val stateSnapshot = _uiState.value
        val fullPrompt = if (includeLiveLabMetrics) {
            """
            Konteks Data Laboratorium Dual Core Banking INBI KC Tangerang (Kelas ${stateSnapshot.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID}, Mode Aktif: ${stateSnapshot.selectedBankMode.label}):
            [UNIT BANK SYARIAH]
            - Rekening Aktif: ${stateSnapshot.customers.size} rekening • DPK: ${BankFormatters.formatRupiah(stateSnapshot.totalDpk)}
            - Pembiayaan: ${stateSnapshot.financings.size} akad • Sisa Piutang: ${BankFormatters.formatRupiah(stateSnapshot.totalOutstandingMurabahah)}
            - Jurnal PSAK Syariah: ${stateSnapshot.journalEntries.size} baris • Seimbang: ${stateSnapshot.isJournalBalanced}
            [UNIT BANK KONVENSIONAL]
            - Rekening Aktif: ${stateSnapshot.convCustomers.size} rekening • DPK: ${BankFormatters.formatRupiah(stateSnapshot.totalConvDpk)}
            - Fasilitas Kredit: ${stateSnapshot.convCredits.size} kontrak • Baki Debet: ${BankFormatters.formatRupiah(stateSnapshot.totalOutstandingCredits)}
            - Jurnal SAK Konvensional: ${stateSnapshot.convJournals.size} baris • Seimbang: ${stateSnapshot.isConvJournalBalanced}

            Pertanyaan: $cleanQuestion
            """.trimIndent()
        } else {
            cleanQuestion
        }

        val userMsg = AiChatMessage(
            id = "user-${System.currentTimeMillis()}",
            isUser = true,
            text = cleanQuestion
        )

        _uiState.update {
            it.copy(
                aiUiState = AiUiState.Loading,
                aiMessages = it.aiMessages + userMsg
            )
        }

        viewModelScope.launch {
            try {
                val result = aiRepository.askQuestion(fullPrompt)
                val botMsg = AiChatMessage(
                    id = "bot-${System.currentTimeMillis()}",
                    isUser = false,
                    text = result.text,
                    sources = result.sources,
                    searchSuggestionsHtml = result.searchSuggestionsHtml
                )
                _uiState.update {
                    it.copy(
                        aiUiState = AiUiState.Idle,
                        aiMessages = it.aiMessages + botMsg
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI query timed out", e)
                _uiState.update {
                    it.copy(
                        aiUiState = AiUiState.Error("Permintaan ke Asisten Gemini melebihi batas waktu 60 detik.")
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI query failed", e)
                _uiState.update {
                    it.copy(
                        aiUiState = AiUiState.Error(
                            e.localizedMessage ?: "Gagal menghubungi Asisten Gemini."
                        )
                    )
                }
            }
        }
    }

    fun clearAiError() {
        _uiState.update { it.copy(aiUiState = AiUiState.Idle) }
    }

    override fun onCleared() {
        cancelActiveListeners()
        super.onCleared()
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        private const val TAG = "BankLabViewModel"
    }
}
