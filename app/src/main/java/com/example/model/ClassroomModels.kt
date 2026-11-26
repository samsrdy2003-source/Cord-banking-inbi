package com.example.model

import androidx.annotation.Keep
import com.example.data.BankLabRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val PRIMARY_DOSEN_EMAIL = "samsrdy2003@gmail.com"
const val DEFAULT_CLASS_ID = "INBI-PBS-2026"

enum class RoleplayRole(val code: String, val label: String, val badge: String) {
    CS("CS", "Customer Service", "CS"),
    TELLER("TELLER", "Teller Operasional", "TLR"),
    AO("AO", "AO / Credit Officer", "AO"),
    SUPERVISOR("SUPERVISOR", "Supervisor (BOSM / Kacab)", "BOSM"),
    NASABAH("NASABAH", "Nasabah / Penguji", "NSB");

    fun toDemoRole(): DemoRole = when (this) {
        CS -> DemoRole.CS
        TELLER -> DemoRole.TELLER
        AO -> DemoRole.AO
        SUPERVISOR -> DemoRole.SUPERVISOR
        NASABAH -> DemoRole.TELLER
    }

    companion object {
        fun fromCode(raw: String?): RoleplayRole =
            entries.firstOrNull { it.code == raw } ?: TELLER
    }
}

enum class DevicePlatform(val label: String) {
    ANDROID("Android App"),
    WEB_KOMPUTER("Web / Komputer");

    companion object {
        fun fromLabel(raw: String?): DevicePlatform =
            entries.firstOrNull { it.label == raw } ?: ANDROID
    }
}

enum class JoinRequestStatus(val code: String, val label: String) {
    PENDING("PENDING", "Menunggu Izin Dosen"),
    APPROVED("APPROVED", "Disetujui (ACC)"),
    REJECTED("REJECTED", "Ditolak");

    companion object {
        fun fromCode(raw: String?): JoinRequestStatus =
            entries.firstOrNull { it.code == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class ClassRoomDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val classCode: String = DEFAULT_CLASS_ID,
    val sessionTitle: String = "Praktikum Dual Core Banking Syariah & Konvensional INBI",
    val lecturerName: String = "Dosen Pengampu Prodi S1 Perbankan Syariah",
    val activeScenario: String = "Roleplay Lengkap Bank Syariah (CS, Teller BOSM, Pembiayaan, PSAK) & Bank Konvensional (CS, Teller Bunga/Kliring, Kredit, SAK)",
    val appDownloadLink: String = "",
    val approvalRequired: Boolean = true,
    val roleplayOpen: Boolean = true,
    val appKeyShared: Boolean = false,
    val accessKeySalt: String = "",
    val accessKeyHash: String = "",
    val accessKeyHint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isPasswordConfigured: Boolean get() = accessKeySalt.isNotBlank() && accessKeyHash.length == 64

    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerId" to ownerId,
        "classCode" to classCode,
        "sessionTitle" to sessionTitle,
        "lecturerName" to lecturerName,
        "activeScenario" to activeScenario,
        "appDownloadLink" to appDownloadLink,
        "approvalRequired" to approvalRequired,
        "roleplayOpen" to roleplayOpen,
        "appKeyShared" to appKeyShared,
        "accessKeySalt" to accessKeySalt,
        "accessKeyHash" to accessKeyHash,
        "accessKeyHint" to accessKeyHint,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class JoinRequestDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val classId: String = DEFAULT_CLASS_ID,
    val classOwnerId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val nim: String = "",
    val requestedRole: String = RoleplayRole.TELLER.code,
    val assignedRole: String = RoleplayRole.TELLER.code,
    val devicePlatform: String = DevicePlatform.ANDROID.label,
    val status: String = JoinRequestStatus.PENDING.code,
    val verifiedKeyHash: String = "",
    val reviewerNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffCredentialDoc(
    @DocumentId val id: String = "",
    val username: String = "",
    val displayName: String = "",
    val role: String = DemoRole.TELLER.name,
    val unit: String = "",
    val classId: String = DEFAULT_CLASS_ID,
    val classOwnerId: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "username" to username,
        "displayName" to displayName,
        "role" to role,
        "unit" to unit,
        "classId" to classId,
        "classOwnerId" to classOwnerId,
        "passwordSalt" to passwordSalt,
        "passwordHash" to passwordHash,
        "enabled" to enabled,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class RegulationCategory(val label: String) {
    SEMUA("Semua"),
    PSAK_SYARIAH("PSAK Syariah"),
    FATWA_DSN("Fatwa DSN-MUI"),
    SOP_OJK("SOP & OJK"),
    SAK_KONV("SAK Konvensional")
}

@Keep
@IgnoreExtraProperties
data class SyariahRegulationDoc(
    @DocumentId val id: String = "",
    val regId: String = "",
    val code: String = "",
    val title: String = "",
    val category: String = RegulationCategory.PSAK_SYARIAH.label,
    val relatedModule: String = "",
    val summary: String = "",
    val journalGuide: String = "",
    val keywords: List<String> = emptyList(),
    val authorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "regId" to regId,
        "code" to code,
        "title" to title,
        "category" to category,
        "relatedModule" to relatedModule,
        "summary" to summary,
        "journalGuide" to journalGuide,
        "keywords" to keywords,
        "authorUid" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun matchesSearch(query: String, selectedCategory: RegulationCategory): Boolean {
        if (selectedCategory != RegulationCategory.SEMUA && category != selectedCategory.label) {
            return false
        }
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return code.lowercase().contains(q) ||
            title.lowercase().contains(q) ||
            category.lowercase().contains(q) ||
            relatedModule.lowercase().contains(q) ||
            summary.lowercase().contains(q) ||
            journalGuide.lowercase().contains(q) ||
            keywords.any { it.lowercase().contains(q) }
    }
}

val DEFAULT_SYARIAH_REGULATIONS = listOf(
    SyariahRegulationDoc(
        regId = "psak-101-penyajian",
        code = "PSAK 101",
        title = "Penyajian Laporan Keuangan Entitas Syariah",
        category = RegulationCategory.PSAK_SYARIAH.label,
        relatedModule = "Back Office • Laporan Keuangan",
        summary = "Mengatur struktur laporan posisi keuangan bank syariah, laporan laba rugi, laporan perubahan dana investasi terikat, serta laporan sumber dan penyaluran dana zakat (ZISWAF) dan kebajikan (Qardhul Hasan).",
        journalGuide = "Aset = Liabilitas + Dana Syirkah Temporer + Ekuitas (Persamaan Dasar Akuntansi Syariah)",
        keywords = listOf("psak 101", "laporan keuangan", "dana syirkah temporer", "neraca syariah")
    ),
    SyariahRegulationDoc(
        regId = "psak-102-murabahah",
        code = "PSAK 102",
        title = "Akuntansi Murabahah (Pembiayaan Jual Beli)",
        category = RegulationCategory.PSAK_SYARIAH.label,
        relatedModule = "AO • Pembiayaan Murabahah",
        summary = "Digunakan pada simulasi BSI Mitraguna Berkah & Griya Hasanah. Margin keuntungan disepakati di awal (fixed), diakui sebagai Margin Murabahah Tangguhan saat pencairan dan diamortisasi proporsional setiap angsuran.",
        journalGuide = "Pencairan: Dr. Piutang Murabahah / Cr. Kas-Rekening Nasabah (Pokok) & Cr. Margin Tangguhan\nAngsuran: Dr. Kas / Cr. Piutang Murabahah + Dr. Margin Tangguhan / Cr. Pendapatan Margin",
        keywords = listOf("psak 102", "murabahah", "mitraguna", "griya hasanah", "margin", "angsuran")
    ),
    SyariahRegulationDoc(
        regId = "psak-105-mudharabah",
        code = "PSAK 105",
        title = "Akuntansi Mudharabah (Tabungan, Deposito & Bagi Hasil)",
        category = RegulationCategory.PSAK_SYARIAH.label,
        relatedModule = "CS & Teller • Bagi Hasil",
        summary = "Mengatur penghimpunan dana Tabungan Easy Mudharabah / Deposito Mudharabah sebagai Dana Syirkah Temporer (DST) dan pembiayaan Mudharabah Modal Kerja dengan nisbah bagi hasil yang disepakati di awal.",
        journalGuide = "Setoran DST: Dr. Kas / Cr. Dana Syirkah Temporer (Tabungan Mudharabah)\nDistribusi Bagi Hasil: Dr. Hak Bagi Hasil Nasabah / Cr. Tabungan Mudharabah Nasabah",
        keywords = listOf("psak 105", "mudharabah", "nisbah", "bagi hasil", "deposito", "easy mudharabah")
    ),
    SyariahRegulationDoc(
        regId = "psak-107-ijarah",
        code = "PSAK 107",
        title = "Akuntansi Ijarah & Ijarah Multijasa",
        category = RegulationCategory.PSAK_SYARIAH.label,
        relatedModule = "AO • Pembiayaan Jasa",
        summary = "Berlaku untuk akad sewa/jasa manfaat seperti pembiayaan pendidikan, kesehatan, atau umrah tanpa pemindahan kepemilikan (Ijarah) maupun dengan opsi perpindahan hak milik (IMBT). Pendapatan ujrah diakui selama masa akad.",
        journalGuide = "Pencairan Jasa: Dr. Piutang Ijarah / Cr. Kas & Cr. Pendapatan Ujrah Tangguhan\nAngsuran Ujrah: Dr. Kas / Cr. Piutang Ijarah",
        keywords = listOf("psak 107", "ijarah", "multijasa", "ujrah", "imbt", "sewa")
    ),
    SyariahRegulationDoc(
        regId = "psak-109-ziswaf",
        code = "PSAK 109",
        title = "Akuntansi Zakat, Infak, Sedekah & Wakaf (ZISWAF)",
        category = RegulationCategory.PSAK_SYARIAH.label,
        relatedModule = "Teller • Penyaluran ZISWAF",
        summary = "Dana ZISWAF dikelola secara terpisah sebagai dana non-komersial (bukan pendapatan bank) dan dicatat pada Laporan Sumber dan Penyaluran Dana Zakat/Infak untuk disalurkan kepada 8 asnaf yang berhak.",
        journalGuide = "Penerimaan ZISWAF: Dr. Tabungan Nasabah (atau Kas) / Cr. Dana Zakat / Infak / Wakaf (Titipan ZISWAF)",
        keywords = listOf("psak 109", "zakat", "infak", "sedekah", "wakaf", "ziswaf", "teller")
    ),
    SyariahRegulationDoc(
        regId = "dsn-mui-02-wadiah",
        code = "Fatwa DSN-MUI 02/2000",
        title = "Tabungan & Giro Berdasarkan Prinsip Wadiah Yad Dhamanah",
        category = RegulationCategory.FATWA_DSN.label,
        relatedModule = "CS • Tabungan Easy Wadiah",
        summary = "Simpanan bersifat titipan yang dapat diambil sewaktu-waktu tanpa imbalan yang diperjanjikan di awal. Bank dapat memberikan bonus sukarela sesuai kebijakan manajemen tanpa akad mengikat.",
        journalGuide = "Pembukaan / Setor: Dr. Kas / Cr. Simpanan Wadiah (Liabilitas Segera)",
        keywords = listOf("dsn-mui", "wadiah", "easy wadiah", "giro wadiah", "titipan", "bonus")
    ),
    SyariahRegulationDoc(
        regId = "sop-bsi-bosm-ojk",
        code = "SOP BSI & POJK",
        title = "Dual Control & Otorisasi Supervisor (BOSM) > Rp 5.000.000",
        category = RegulationCategory.SOP_OJK.label,
        relatedModule = "Teller & AO • Otorisasi BOSM",
        summary = "Sesuai penerapan Tata Kelola Manajemen Risiko OJK dan SOP Operasional BSI KC Tangerang, setiap transaksi Tarik Tunai di atas Rp 5.000.000 serta pencairan pembiayaan wajib diotorisasi oleh Supervisor (BOSM / Kacab).",
        journalGuide = "Tarik Tunai > Rp 5 Jt: Validasi BOSM wajib aktif sebelum posting Dr. Tabungan Nasabah / Cr. Kas Teller",
        keywords = listOf("sop", "bosm", "supervisor", "ojk", "tarik tunai", "dual control", "5000000")
    ),
    SyariahRegulationDoc(
        regId = "sak-konvensional-bunga",
        code = "SAK / PAPI & PPh",
        title = "Bunga Simpanan Konvensional, PPh 20%, Kliring & Kredit",
        category = RegulationCategory.SAK_KONV.label,
        relatedModule = "Unit Konvensional • Teller & Kredit",
        summary = "Pada unit Bank Konvensional, simpanan menggunakan sistem suku bunga (% p.a.) dengan pemotongan PPh Pasal 4(2) 20% atas bunga di atas batas ketentuan, layanan Kliring/BI-FAST berbiaya admin, dan kredit (KMK/KTA/KPR) dengan bunga dan provisi.",
        journalGuide = "Posting Bunga: Dr. Beban Bunga Simpanan / Cr. Tabungan Nasabah (Neto) & Cr. Utang Pajak PPh 20%\nKredit: Dr. Kredit yang Diberikan / Cr. Kas & Cr. Pendapatan Provisi Kredit",
        keywords = listOf("sak", "papi", "konvensional", "bunga", "pph 20", "kliring", "bi-fast", "kredit", "provisi")
    )
)

data class RemoteBosmRequest(
    val requestId: String = "",
    val bankMode: String = BankSystemMode.SYARIAH.name, // SYARIAH | KONVENSIONAL
    val actionType: String = "", // TARIK_TUNAI | PENCAIRAN_MURABAHAH | CONV_TARIK_TUNAI | PENCAIRAN_KREDIT
    val requestedByName: String = "",
    val requestedByEmail: String = "",
    val summary: String = "",
    val amount: Long = 0L,
    val status: String = "PENDING", // PENDING | APPROVED | REJECTED
    val accountNumber: String = "",
    val customerName: String = "",
    val description: String = "",
    val financingProduct: String = "",
    val purpose: String = "",
    val costPrice: Long = 0L,
    val bankMargin: Long = 0L,
    val annualRatePct: Double = 0.0,
    val tenorMonths: Int = 12,
    val reviewedBy: String = "",
    val createdAtText: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "requestId" to requestId,
        "bankMode" to bankMode,
        "actionType" to actionType,
        "requestedByName" to requestedByName,
        "requestedByEmail" to requestedByEmail,
        "summary" to summary,
        "amount" to amount,
        "status" to status,
        "accountNumber" to accountNumber,
        "customerName" to customerName,
        "description" to description,
        "financingProduct" to financingProduct,
        "purpose" to purpose,
        "costPrice" to costPrice,
        "bankMargin" to bankMargin,
        "annualRatePct" to annualRatePct,
        "tenorMonths" to tenorMonths,
        "reviewedBy" to reviewedBy,
        "createdAtText" to createdAtText
    )

    companion object {
        fun fromMap(m: Map<String, Any?>): RemoteBosmRequest = RemoteBosmRequest(
            requestId = m["requestId"] as? String ?: "",
            bankMode = m["bankMode"] as? String ?: BankSystemMode.SYARIAH.name,
            actionType = m["actionType"] as? String ?: "",
            requestedByName = m["requestedByName"] as? String ?: "",
            requestedByEmail = m["requestedByEmail"] as? String ?: "",
            summary = m["summary"] as? String ?: "",
            amount = (m["amount"] as? Number)?.toLong() ?: 0L,
            status = m["status"] as? String ?: "PENDING",
            accountNumber = m["accountNumber"] as? String ?: "",
            customerName = m["customerName"] as? String ?: "",
            description = m["description"] as? String ?: "",
            financingProduct = m["financingProduct"] as? String ?: "",
            purpose = m["purpose"] as? String ?: "",
            costPrice = (m["costPrice"] as? Number)?.toLong() ?: 0L,
            bankMargin = (m["bankMargin"] as? Number)?.toLong() ?: 0L,
            annualRatePct = (m["annualRatePct"] as? Number)?.toDouble() ?: 0.0,
            tenorMonths = (m["tenorMonths"] as? Number)?.toInt() ?: 12,
            reviewedBy = m["reviewedBy"] as? String ?: "",
            createdAtText = m["createdAtText"] as? String ?: ""
        )
    }
}

data class ClassLedgerState(
    val classId: String = DEFAULT_CLASS_ID,
    val classOwnerId: String = "",
    // Unit Bank Syariah (terpisah)
    val customers: List<CustomerAccount> = emptyList(),
    val transactions: List<BankTransaction> = emptyList(),
    val financings: List<MurabahahFinancing> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val bosmRequests: List<RemoteBosmRequest> = emptyList(),
    val nextCifSeq: Int = 3,
    val nextAccountSeq: Long = 7100800101L,
    val nextTxSeq: Int = 1005,
    val nextContractSeq: Int = 2,
    // Unit Bank Konvensional (terpisah)
    val convCustomers: List<ConvCustomerAccount> = emptyList(),
    val convTransactions: List<ConvBankTransaction> = emptyList(),
    val convCredits: List<ConvCreditFacility> = emptyList(),
    val convJournals: List<ConvJournalEntry> = emptyList(),
    val convNextCifSeq: Int = 3,
    val convNextAccountSeq: Long = 1100800101L,
    val convNextTxSeq: Int = 2005,
    val convNextContractSeq: Int = 2,
    val lastUpdatedByEmail: String = "",
    val lastUpdatedByRole: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "classId" to classId,
        "classOwnerId" to classOwnerId,
        "customers" to customers.map { customerToMap(it) },
        "transactions" to transactions.map { txToMap(it) },
        "financings" to financings.map { financingToMap(it) },
        "journalEntries" to journalEntries.map { journalToMap(it) },
        "bosmRequests" to bosmRequests.map { it.toFirestoreMap() },
        "nextCifSeq" to nextCifSeq.toLong(),
        "nextAccountSeq" to nextAccountSeq,
        "nextTxSeq" to nextTxSeq.toLong(),
        "nextContractSeq" to nextContractSeq.toLong(),
        "convCustomers" to convCustomers.map { convCustomerToMap(it) },
        "convTransactions" to convTransactions.map { convTxToMap(it) },
        "convCredits" to convCredits.map { convCreditToMap(it) },
        "convJournals" to convJournals.map { convJournalToMap(it) },
        "convNextCifSeq" to convNextCifSeq.toLong(),
        "convNextAccountSeq" to convNextAccountSeq,
        "convNextTxSeq" to convNextTxSeq.toLong(),
        "convNextContractSeq" to convNextContractSeq.toLong(),
        "lastUpdatedByEmail" to lastUpdatedByEmail,
        "lastUpdatedByRole" to lastUpdatedByRole,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "customers" to customers.map { customerToMap(it) },
        "transactions" to transactions.map { txToMap(it) },
        "financings" to financings.map { financingToMap(it) },
        "journalEntries" to journalEntries.map { journalToMap(it) },
        "bosmRequests" to bosmRequests.map { it.toFirestoreMap() },
        "nextCifSeq" to nextCifSeq.toLong(),
        "nextAccountSeq" to nextAccountSeq,
        "nextTxSeq" to nextTxSeq.toLong(),
        "nextContractSeq" to nextContractSeq.toLong(),
        "convCustomers" to convCustomers.map { convCustomerToMap(it) },
        "convTransactions" to convTransactions.map { convTxToMap(it) },
        "convCredits" to convCredits.map { convCreditToMap(it) },
        "convJournals" to convJournals.map { convJournalToMap(it) },
        "convNextCifSeq" to convNextCifSeq.toLong(),
        "convNextAccountSeq" to convNextAccountSeq,
        "convNextTxSeq" to convNextTxSeq.toLong(),
        "convNextContractSeq" to convNextContractSeq.toLong(),
        "lastUpdatedByEmail" to lastUpdatedByEmail,
        "lastUpdatedByRole" to lastUpdatedByRole,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromSnapshot(doc: DocumentSnapshot): ClassLedgerState? {
            if (!doc.exists()) return null
            val rawCustomers = (doc.get("customers") as? List<*>)
                ?.mapNotNull { it as? Map<String, Any?> }
                ?.map { mapToCustomer(it) }
                ?: emptyList()
            val rawTx = (doc.get("transactions") as? List<*>)
                ?.mapNotNull { it as? Map<String, Any?> }
                ?.map { mapToTx(it) }
                ?: emptyList()
            val rawFin = (doc.get("financings") as? List<*>)
                ?.mapNotNull { it as? Map<String, Any?> }
                ?.map { mapToFinancing(it) }
                ?: emptyList()
            val rawJournals = (doc.get("journalEntries") as? List<*>)
                ?.mapNotNull { it as? Map<String, Any?> }
                ?.map { mapToJournal(it) }
                ?: emptyList()
            val rawBosm = (doc.get("bosmRequests") as? List<*>)
                ?.mapNotNull { it as? Map<String, Any?> }
                ?.map { RemoteBosmRequest.fromMap(it) }
                ?: emptyList()

            val convSeedFallback = if (doc.get("convCustomers") == null) {
                BankLabRepository.createInitialConvSeed()
            } else null

            val rawConvCustomers = (doc.get("convCustomers") as? List<*>)
                ?.mapNotNull { it as? Map<String, Any?> }
                ?.map { mapToConvCustomer(it) }
                ?: convSeedFallback?.customers
                ?: emptyList()
            val rawConvTx = (doc.get("convTransactions") as? List<*>)
                ?.mapNotNull { it as? Map<String, Any?> }
                ?.map { mapToConvTx(it) }
                ?: convSeedFallback?.transactions
                ?: emptyList()
            val rawConvCredits = (doc.get("convCredits") as? List<*>)
                ?.mapNotNull { it as? Map<String, Any?> }
                ?.map { mapToConvCredit(it) }
                ?: convSeedFallback?.credits
                ?: emptyList()
            val rawConvJournals = (doc.get("convJournals") as? List<*>)
                ?.mapNotNull { it as? Map<String, Any?> }
                ?.map { mapToConvJournal(it) }
                ?: convSeedFallback?.journals
                ?: emptyList()

            return ClassLedgerState(
                classId = doc.getString("classId") ?: DEFAULT_CLASS_ID,
                classOwnerId = doc.getString("classOwnerId") ?: "",
                customers = rawCustomers,
                transactions = rawTx,
                financings = rawFin,
                journalEntries = rawJournals,
                bosmRequests = rawBosm,
                nextCifSeq = (doc.getLong("nextCifSeq") ?: 3L).toInt(),
                nextAccountSeq = doc.getLong("nextAccountSeq") ?: 7100800101L,
                nextTxSeq = (doc.getLong("nextTxSeq") ?: 1005L).toInt(),
                nextContractSeq = (doc.getLong("nextContractSeq") ?: 2L).toInt(),
                convCustomers = rawConvCustomers,
                convTransactions = rawConvTx,
                convCredits = rawConvCredits,
                convJournals = rawConvJournals,
                convNextCifSeq = (doc.getLong("convNextCifSeq") ?: (convSeedFallback?.nextCifSeq ?: 3).toLong()).toInt(),
                convNextAccountSeq = doc.getLong("convNextAccountSeq") ?: (convSeedFallback?.nextAccountSeq ?: 1100800101L),
                convNextTxSeq = (doc.getLong("convNextTxSeq") ?: (convSeedFallback?.nextTxSeq ?: 2005).toLong()).toInt(),
                convNextContractSeq = (doc.getLong("convNextContractSeq") ?: (convSeedFallback?.nextContractSeq ?: 2).toLong()).toInt(),
                lastUpdatedByEmail = doc.getString("lastUpdatedByEmail") ?: "",
                lastUpdatedByRole = doc.getString("lastUpdatedByRole") ?: "",
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }

        private fun customerToMap(c: CustomerAccount): Map<String, Any> = mapOf(
            "cif" to c.cif,
            "accountNumber" to c.accountNumber,
            "fullName" to c.fullName,
            "nik" to c.nik,
            "phone" to c.phone,
            "email" to c.email,
            "address" to c.address,
            "occupation" to c.occupation,
            "product" to c.product.name,
            "nisbahCustomer" to c.nisbahCustomer.toLong(),
            "nisbahBank" to c.nisbahBank.toLong(),
            "balance" to c.balance,
            "createdAt" to c.createdAt
        )

        private fun mapToCustomer(m: Map<String, Any?>): CustomerAccount = CustomerAccount(
            cif = m["cif"] as? String ?: "",
            accountNumber = m["accountNumber"] as? String ?: "",
            fullName = m["fullName"] as? String ?: "",
            nik = m["nik"] as? String ?: "",
            phone = m["phone"] as? String ?: "",
            email = m["email"] as? String ?: "",
            address = m["address"] as? String ?: "",
            occupation = m["occupation"] as? String ?: "",
            product = SavingsProduct.entries.firstOrNull { it.name == (m["product"] as? String) }
                ?: SavingsProduct.EASY_WADIAH,
            nisbahCustomer = (m["nisbahCustomer"] as? Number)?.toInt() ?: 0,
            nisbahBank = (m["nisbahBank"] as? Number)?.toInt() ?: 100,
            balance = (m["balance"] as? Number)?.toLong() ?: 0L,
            createdAt = m["createdAt"] as? String ?: ""
        )

        private fun txToMap(t: BankTransaction): Map<String, Any> = mapOf(
            "refNo" to t.refNo,
            "timestamp" to t.timestamp,
            "type" to t.type.name,
            "accountNumber" to t.accountNumber,
            "customerName" to t.customerName,
            "targetAccountNumber" to t.targetAccountNumber,
            "targetCustomerName" to t.targetCustomerName,
            "amount" to t.amount,
            "description" to t.description,
            "processedBy" to t.processedBy,
            "bosmAuthorized" to t.bosmAuthorized,
            "bosmAuthorizer" to t.bosmAuthorizer
        ).filterValues { it != null }.mapValues { it.value as Any }

        private fun mapToTx(m: Map<String, Any?>): BankTransaction = BankTransaction(
            refNo = m["refNo"] as? String ?: "",
            timestamp = m["timestamp"] as? String ?: "",
            type = TellerTxType.entries.firstOrNull { it.name == (m["type"] as? String) }
                ?: TellerTxType.SETOR_TUNAI,
            accountNumber = m["accountNumber"] as? String ?: "",
            customerName = m["customerName"] as? String ?: "",
            targetAccountNumber = m["targetAccountNumber"] as? String,
            targetCustomerName = m["targetCustomerName"] as? String,
            amount = (m["amount"] as? Number)?.toLong() ?: 0L,
            description = m["description"] as? String ?: "",
            processedBy = m["processedBy"] as? String ?: "",
            bosmAuthorized = m["bosmAuthorized"] as? Boolean ?: false,
            bosmAuthorizer = m["bosmAuthorizer"] as? String
        )

        private fun financingToMap(f: MurabahahFinancing): Map<String, Any> = mapOf(
            "contractNo" to f.contractNo,
            "cif" to f.cif,
            "accountNumber" to f.accountNumber,
            "customerName" to f.customerName,
            "product" to f.product.name,
            "purpose" to f.purpose,
            "costPrice" to f.costPrice,
            "bankMargin" to f.bankMargin,
            "sellingPrice" to f.sellingPrice,
            "tenorMonths" to f.tenorMonths.toLong(),
            "monthlyInstallment" to f.monthlyInstallment,
            "paidInstallments" to f.paidInstallments.toLong(),
            "remainingReceivable" to f.remainingReceivable,
            "disbursedAt" to f.disbursedAt,
            "disbursedBy" to f.disbursedBy,
            "bosmAuthorized" to f.bosmAuthorized
        )

        private fun mapToFinancing(m: Map<String, Any?>): MurabahahFinancing = MurabahahFinancing(
            contractNo = m["contractNo"] as? String ?: "",
            cif = m["cif"] as? String ?: "",
            accountNumber = m["accountNumber"] as? String ?: "",
            customerName = m["customerName"] as? String ?: "",
            product = FinancingProduct.entries.firstOrNull { it.name == (m["product"] as? String) }
                ?: FinancingProduct.MITRAGUNA_BERKAH,
            purpose = m["purpose"] as? String ?: "",
            costPrice = (m["costPrice"] as? Number)?.toLong() ?: 0L,
            bankMargin = (m["bankMargin"] as? Number)?.toLong() ?: 0L,
            sellingPrice = (m["sellingPrice"] as? Number)?.toLong() ?: 0L,
            tenorMonths = (m["tenorMonths"] as? Number)?.toInt() ?: 12,
            monthlyInstallment = (m["monthlyInstallment"] as? Number)?.toLong() ?: 0L,
            paidInstallments = (m["paidInstallments"] as? Number)?.toInt() ?: 0,
            remainingReceivable = (m["remainingReceivable"] as? Number)?.toLong() ?: 0L,
            disbursedAt = m["disbursedAt"] as? String ?: "",
            disbursedBy = m["disbursedBy"] as? String ?: "",
            bosmAuthorized = m["bosmAuthorized"] as? Boolean ?: false
        )

        private fun journalToMap(j: JournalEntry): Map<String, Any> = mapOf(
            "id" to j.id,
            "refNo" to j.refNo,
            "timestamp" to j.timestamp,
            "module" to j.module.name,
            "accountCode" to j.accountCode,
            "accountName" to j.accountName,
            "description" to j.description,
            "debit" to j.debit,
            "credit" to j.credit,
            "createdBy" to j.createdBy
        )

        private fun mapToJournal(m: Map<String, Any?>): JournalEntry = JournalEntry(
            id = m["id"] as? String ?: "",
            refNo = m["refNo"] as? String ?: "",
            timestamp = m["timestamp"] as? String ?: "",
            module = JournalModule.entries.firstOrNull { it.name == (m["module"] as? String) }
                ?: JournalModule.TELLER,
            accountCode = m["accountCode"] as? String ?: "",
            accountName = m["accountName"] as? String ?: "",
            description = m["description"] as? String ?: "",
            debit = (m["debit"] as? Number)?.toLong() ?: 0L,
            credit = (m["credit"] as? Number)?.toLong() ?: 0L,
            createdBy = m["createdBy"] as? String ?: ""
        )

        // --- Konvensional Mappers ---
        private fun convCustomerToMap(c: ConvCustomerAccount): Map<String, Any> = mapOf(
            "cif" to c.cif,
            "accountNumber" to c.accountNumber,
            "fullName" to c.fullName,
            "nik" to c.nik,
            "phone" to c.phone,
            "email" to c.email,
            "address" to c.address,
            "occupation" to c.occupation,
            "product" to c.product.name,
            "annualInterestRatePct" to c.annualInterestRatePct,
            "balance" to c.balance,
            "createdAt" to c.createdAt
        )

        private fun mapToConvCustomer(m: Map<String, Any?>): ConvCustomerAccount = ConvCustomerAccount(
            cif = m["cif"] as? String ?: "",
            accountNumber = m["accountNumber"] as? String ?: "",
            fullName = m["fullName"] as? String ?: "",
            nik = m["nik"] as? String ?: "",
            phone = m["phone"] as? String ?: "",
            email = m["email"] as? String ?: "",
            address = m["address"] as? String ?: "",
            occupation = m["occupation"] as? String ?: "",
            product = ConvSavingsProduct.entries.firstOrNull { it.name == (m["product"] as? String) }
                ?: ConvSavingsProduct.TABUNGAN_REGULER,
            annualInterestRatePct = (m["annualInterestRatePct"] as? Number)?.toDouble() ?: 1.5,
            balance = (m["balance"] as? Number)?.toLong() ?: 0L,
            createdAt = m["createdAt"] as? String ?: ""
        )

        private fun convTxToMap(t: ConvBankTransaction): Map<String, Any> = mapOf(
            "refNo" to t.refNo,
            "timestamp" to t.timestamp,
            "type" to t.type.name,
            "accountNumber" to t.accountNumber,
            "customerName" to t.customerName,
            "targetAccountNumber" to t.targetAccountNumber,
            "targetCustomerName" to t.targetCustomerName,
            "amount" to t.amount,
            "adminFee" to t.adminFee,
            "description" to t.description,
            "processedBy" to t.processedBy,
            "supervisorAuthorized" to t.supervisorAuthorized,
            "supervisorAuthorizer" to t.supervisorAuthorizer
        ).filterValues { it != null }.mapValues { it.value as Any }

        private fun mapToConvTx(m: Map<String, Any?>): ConvBankTransaction = ConvBankTransaction(
            refNo = m["refNo"] as? String ?: "",
            timestamp = m["timestamp"] as? String ?: "",
            type = ConvTellerTxType.entries.firstOrNull { it.name == (m["type"] as? String) }
                ?: ConvTellerTxType.SETOR_TUNAI,
            accountNumber = m["accountNumber"] as? String ?: "",
            customerName = m["customerName"] as? String ?: "",
            targetAccountNumber = m["targetAccountNumber"] as? String,
            targetCustomerName = m["targetCustomerName"] as? String,
            amount = (m["amount"] as? Number)?.toLong() ?: 0L,
            adminFee = (m["adminFee"] as? Number)?.toLong() ?: 0L,
            description = m["description"] as? String ?: "",
            processedBy = m["processedBy"] as? String ?: "",
            supervisorAuthorized = m["supervisorAuthorized"] as? Boolean ?: false,
            supervisorAuthorizer = m["supervisorAuthorizer"] as? String
        )

        private fun convCreditToMap(f: ConvCreditFacility): Map<String, Any> = mapOf(
            "contractNo" to f.contractNo,
            "cif" to f.cif,
            "accountNumber" to f.accountNumber,
            "customerName" to f.customerName,
            "product" to f.product.name,
            "purpose" to f.purpose,
            "principalAmount" to f.principalAmount,
            "annualInterestRatePct" to f.annualInterestRatePct,
            "provisionFee" to f.provisionFee,
            "totalInterestAmount" to f.totalInterestAmount,
            "totalRepayment" to f.totalRepayment,
            "tenorMonths" to f.tenorMonths.toLong(),
            "monthlyInstallment" to f.monthlyInstallment,
            "paidInstallments" to f.paidInstallments.toLong(),
            "remainingPrincipal" to f.remainingPrincipal,
            "disbursedAt" to f.disbursedAt,
            "disbursedBy" to f.disbursedBy,
            "supervisorAuthorized" to f.supervisorAuthorized
        )

        private fun mapToConvCredit(m: Map<String, Any?>): ConvCreditFacility = ConvCreditFacility(
            contractNo = m["contractNo"] as? String ?: "",
            cif = m["cif"] as? String ?: "",
            accountNumber = m["accountNumber"] as? String ?: "",
            customerName = m["customerName"] as? String ?: "",
            product = ConvCreditProduct.entries.firstOrNull { it.name == (m["product"] as? String) }
                ?: ConvCreditProduct.KMK,
            purpose = m["purpose"] as? String ?: "",
            principalAmount = (m["principalAmount"] as? Number)?.toLong() ?: 0L,
            annualInterestRatePct = (m["annualInterestRatePct"] as? Number)?.toDouble() ?: 11.5,
            provisionFee = (m["provisionFee"] as? Number)?.toLong() ?: 0L,
            totalInterestAmount = (m["totalInterestAmount"] as? Number)?.toLong() ?: 0L,
            totalRepayment = (m["totalRepayment"] as? Number)?.toLong() ?: 0L,
            tenorMonths = (m["tenorMonths"] as? Number)?.toInt() ?: 12,
            monthlyInstallment = (m["monthlyInstallment"] as? Number)?.toLong() ?: 0L,
            paidInstallments = (m["paidInstallments"] as? Number)?.toInt() ?: 0,
            remainingPrincipal = (m["remainingPrincipal"] as? Number)?.toLong() ?: 0L,
            disbursedAt = m["disbursedAt"] as? String ?: "",
            disbursedBy = m["disbursedBy"] as? String ?: "",
            supervisorAuthorized = m["supervisorAuthorized"] as? Boolean ?: false
        )

        private fun convJournalToMap(j: ConvJournalEntry): Map<String, Any> = mapOf(
            "id" to j.id,
            "refNo" to j.refNo,
            "timestamp" to j.timestamp,
            "module" to j.module.name,
            "accountCode" to j.accountCode,
            "accountName" to j.accountName,
            "description" to j.description,
            "debit" to j.debit,
            "credit" to j.credit,
            "createdBy" to j.createdBy
        )

        private fun mapToConvJournal(m: Map<String, Any?>): ConvJournalEntry = ConvJournalEntry(
            id = m["id"] as? String ?: "",
            refNo = m["refNo"] as? String ?: "",
            timestamp = m["timestamp"] as? String ?: "",
            module = JournalModule.entries.firstOrNull { it.name == (m["module"] as? String) }
                ?: JournalModule.TELLER,
            accountCode = m["accountCode"] as? String ?: "",
            accountName = m["accountName"] as? String ?: "",
            description = m["description"] as? String ?: "",
            debit = (m["debit"] as? Number)?.toLong() ?: 0L,
            credit = (m["credit"] as? Number)?.toLong() ?: 0L,
            createdBy = m["createdBy"] as? String ?: ""
        )
    }
}

fun buildWhatsAppInviteMessage(
    classRoom: ClassRoomDoc,
    plainAccessKeyForWa: String? = null
): String = buildString {
    appendLine("ASSALAMU'ALAIKUM — PRAKTIKUM DUAL CORE BANKING (SYARIAH & KONVENSIONAL) INBI")
    appendLine("Mata Kuliah / Sesi: ${classRoom.sessionTitle}")
    appendLine("Dosen Pengampu: ${classRoom.lecturerName}")
    appendLine("Kode Kelas: *${classRoom.classCode}*")
    if (!plainAccessKeyForWa.isNullOrBlank()) {
        appendLine("Sandi Kunci Aplikasi dari Dosen: *$plainAccessKeyForWa*")
    } else {
        appendLine("Sandi Kunci Aplikasi: *Diberikan langsung oleh Dosen di kelas/WA*")
    }
    if (classRoom.activeScenario.isNotBlank()) {
        appendLine("Skenario Roleplay: ${classRoom.activeScenario}")
    }
    appendLine()
    appendLine("1) Buka di Laptop / Komputer / Web:")
    appendLine(SHARED_APP_URL)
    if (classRoom.appDownloadLink.isNotBlank() && classRoom.appDownloadLink != SHARED_APP_URL) {
        appendLine()
        appendLine("2) Unduh Aplikasi Android (APK):")
        appendLine(classRoom.appDownloadLink)
    }
    appendLine()
    appendLine("Cara Masuk di Perangkat Masing-Masing:")
    appendLine("- Masuk menggunakan Akun Google masing-masing")
    appendLine("- Masukkan Kode Kelas: *${classRoom.classCode}* & Sandi Kunci dari Dosen")
    appendLine("- Pilih perangkat (Laptop/Komputer/HP) & peran roleplay (CS / Teller / AO / Supervisor / Nasabah)")
    appendLine("- Ajukan Izin & tunggu ACC Dosen agar Core Banking Syariah & Konvensional terbuka.")
}
