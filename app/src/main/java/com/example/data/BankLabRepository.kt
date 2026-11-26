package com.example.data

import android.content.Context
import com.example.model.BankTransaction
import com.example.model.ClassAccessConfig
import com.example.model.ClassSecurityHelper
import com.example.model.CustomerAccount
import com.example.model.DEFAULT_CLASS_CODE
import com.example.model.DEFAULT_CLASS_PASSWORD
import com.example.model.DemoRole
import com.example.model.FinancingProduct
import com.example.model.JournalEntry
import com.example.model.JournalModule
import com.example.model.MurabahahFinancing
import com.example.model.SavingsProduct
import com.example.model.StudentSessionLog
import com.example.model.TellerTxType
import org.json.JSONArray
import org.json.JSONObject

data class BankLabSnapshot(
    val customers: List<CustomerAccount>,
    val transactions: List<BankTransaction>,
    val financings: List<MurabahahFinancing>,
    val journalEntries: List<JournalEntry>,
    val nextCifSeq: Int,
    val nextAccountSeq: Long,
    val nextTxSeq: Int,
    val nextContractSeq: Int,
    val classAccessConfig: ClassAccessConfig,
    val studentSessions: List<StudentSessionLog> = emptyList()
)

class BankLabRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadOrSeed(): BankLabSnapshot {
        val raw = prefs.getString(KEY_SNAPSHOT, null)
        if (!raw.isNullOrBlank()) {
            try {
                return deserialize(raw)
            } catch (_: Exception) {
                // Fall back to fresh seed if stored schema is corrupted
            }
        }
        val seed = createInitialSeed()
        save(seed)
        return seed
    }

    fun save(snapshot: BankLabSnapshot) {
        prefs.edit().putString(KEY_SNAPSHOT, serialize(snapshot)).apply()
    }

    fun resetToSeed(preserveClassConfig: ClassAccessConfig? = null): BankLabSnapshot {
        val baseSeed = createInitialSeed()
        val seed = if (preserveClassConfig != null) {
            baseSeed.copy(classAccessConfig = preserveClassConfig)
        } else baseSeed
        save(seed)
        return seed
    }

    fun createInitialSeed(): BankLabSnapshot = Companion.createInitialSeed()

    companion object {
        private const val PREFS_NAME = "inbi_mini_bank_lab_v1"
        private const val KEY_SNAPSHOT = "lab_snapshot_json"

        fun createInitialSeed(): BankLabSnapshot {
            val customers = listOf(
            CustomerAccount(
                cif = "CIF-2026-0001",
                accountNumber = "7100123456",
                fullName = "Siti Aminah",
                nik = "3671054809980001",
                phone = "0812-8890-1122",
                email = "siti.aminah@inbi.ac.id",
                address = "Jl. KH. Hasyim Ashari No. 45, Kota Tangerang",
                occupation = "Staf Akademik INBI",
                product = SavingsProduct.EASY_WADIAH,
                nisbahCustomer = 0,
                nisbahBank = 0,
                balance = 12_500_000L,
                createdAt = "26 Nov 2026, 08:00:00 WIB"
            ),
            CustomerAccount(
                cif = "CIF-2026-0002",
                accountNumber = "7100654321",
                fullName = "Muhammad Rizky",
                nik = "3671091204990004",
                phone = "0857-1122-3344",
                email = "m.rizky@mhs.inbi.ac.id",
                address = "Perumahan Taman Cibodas Blok C3, Tangerang",
                occupation = "Mahasiswa S1 Perbankan Syariah",
                product = SavingsProduct.EASY_MUDHARABAH,
                nisbahCustomer = 60,
                nisbahBank = 40,
                balance = 8_750_000L,
                createdAt = "26 Nov 2026, 08:15:00 WIB"
            )
        )

        val financings = listOf(
            MurabahahFinancing(
                contractNo = "MRB-2026-0001",
                cif = "CIF-2026-0001",
                accountNumber = "7100123456",
                customerName = "Siti Aminah",
                product = FinancingProduct.MITRAGUNA_BERKAH,
                purpose = "Pengadaan Laptop & Perangkat Riset Akademik",
                costPrice = 12_000_000L,
                bankMargin = 1_800_000L,
                sellingPrice = 13_800_000L,
                tenorMonths = 12,
                monthlyInstallment = 1_150_000L,
                paidInstallments = 2,
                remainingReceivable = 11_500_000L,
                disbursedAt = "26 Nov 2026, 08:30:00 WIB",
                disbursedBy = "ao_inbi",
                bosmAuthorized = true
            )
        )

        val transactions = listOf(
            BankTransaction(
                refNo = "TRX-INBI-1003",
                timestamp = "26 Nov 2026, 08:30:00 WIB",
                type = TellerTxType.PENCAIRAN_MURABAHAH,
                accountNumber = "7100123456",
                customerName = "Siti Aminah",
                amount = 12_000_000L,
                description = "Pencairan Akad Murabahah (MRB-2026-0001) - BSI Mitraguna Berkah",
                processedBy = "ao_inbi",
                bosmAuthorized = true,
                bosmAuthorizer = "spv_inbi"
            ),
            BankTransaction(
                refNo = "TRX-INBI-1002",
                timestamp = "26 Nov 2026, 08:15:00 WIB",
                type = TellerTxType.PEMBUKAAN_REKENING,
                accountNumber = "7100654321",
                customerName = "Muhammad Rizky",
                amount = 8_750_000L,
                description = "Setoran Awal BSI Tabungan Easy Mudharabah (Nisbah 60:40)",
                processedBy = "cs_inbi"
            ),
            BankTransaction(
                refNo = "TRX-INBI-1001",
                timestamp = "26 Nov 2026, 08:00:00 WIB",
                type = TellerTxType.PEMBUKAAN_REKENING,
                accountNumber = "7100123456",
                customerName = "Siti Aminah",
                amount = 12_500_000L,
                description = "Setoran Awal BSI Tabungan Easy Wadiah",
                processedBy = "cs_inbi"
            )
        )

        val journals = listOf(
            // Pembukaan Rekening Siti Aminah
            JournalEntry(
                id = "JRN-0001",
                refNo = "TRX-INBI-1001",
                timestamp = "26 Nov 2026, 08:00:00 WIB",
                module = JournalModule.CS,
                accountCode = "1101",
                accountName = "Kas Teller KC Tangerang",
                description = "Setoran awal pembukaan Easy Wadiah a.n. Siti Aminah",
                debit = 12_500_000L,
                credit = 0L,
                createdBy = "cs_inbi"
            ),
            JournalEntry(
                id = "JRN-0002",
                refNo = "TRX-INBI-1001",
                timestamp = "26 Nov 2026, 08:00:00 WIB",
                module = JournalModule.CS,
                accountCode = "2101",
                accountName = "Simpanan Wadiah - Easy Wadiah",
                description = "Kewajiban simpanan Wadiah Yad Dhamanah a.n. Siti Aminah",
                debit = 0L,
                credit = 12_500_000L,
                createdBy = "cs_inbi"
            ),
            // Pembukaan Rekening Muhammad Rizky
            JournalEntry(
                id = "JRN-0003",
                refNo = "TRX-INBI-1002",
                timestamp = "26 Nov 2026, 08:15:00 WIB",
                module = JournalModule.CS,
                accountCode = "1101",
                accountName = "Kas Teller KC Tangerang",
                description = "Setoran awal pembukaan Easy Mudharabah a.n. Muhammad Rizky",
                debit = 8_750_000L,
                credit = 0L,
                createdBy = "cs_inbi"
            ),
            JournalEntry(
                id = "JRN-0004",
                refNo = "TRX-INBI-1002",
                timestamp = "26 Nov 2026, 08:15:00 WIB",
                module = JournalModule.CS,
                accountCode = "3101",
                accountName = "Dana Syirkah Temporer - Easy Mudharabah",
                description = "Penghimpunan Dana Syirkah Temporer (60:40) a.n. Muhammad Rizky",
                debit = 0L,
                credit = 8_750_000L,
                createdBy = "cs_inbi"
            ),
            // Pencairan Akad Murabahah MRB-2026-0001 (PSAK 102)
            JournalEntry(
                id = "JRN-0005",
                refNo = "TRX-INBI-1003",
                timestamp = "26 Nov 2026, 08:30:00 WIB",
                module = JournalModule.PEMBIAYAAN,
                accountCode = "1301",
                accountName = "Piutang Murabahah",
                description = "Pengakuan Piutang Murabahah (Pokok + Margin) MRB-2026-0001",
                debit = 13_800_000L,
                credit = 0L,
                createdBy = "ao_inbi"
            ),
            JournalEntry(
                id = "JRN-0006",
                refNo = "TRX-INBI-1003",
                timestamp = "26 Nov 2026, 08:30:00 WIB",
                module = JournalModule.PEMBIAYAAN,
                accountCode = "1102",
                accountName = "Kas / Persediaan Aset Murabahah",
                description = "Realisasi Harga Pokok pengadaan aset Murabahah MRB-2026-0001",
                debit = 0L,
                credit = 12_000_000L,
                createdBy = "ao_inbi"
            ),
            JournalEntry(
                id = "JRN-0007",
                refNo = "TRX-INBI-1003",
                timestamp = "26 Nov 2026, 08:30:00 WIB",
                module = JournalModule.PEMBIAYAAN,
                accountCode = "1302",
                accountName = "Margin Murabahah Tangguhan",
                description = "Pengakuan Margin Murabahah tangguhan sesuai PSAK 102",
                debit = 0L,
                credit = 1_800_000L,
                createdBy = "ao_inbi"
            ),
            // 2 Angsuran awal yang sudah dibayar (2 x 1.150.000 = 2.300.000; margin = 2 x 150.000 = 300.000)
            JournalEntry(
                id = "JRN-0008",
                refNo = "TRX-INBI-1004",
                timestamp = "26 Nov 2026, 08:45:00 WIB",
                module = JournalModule.PEMBIAYAAN,
                accountCode = "1101",
                accountName = "Kas Teller KC Tangerang",
                description = "Penerimaan angsuran ke 1-2 Murabahah MRB-2026-0001",
                debit = 2_300_000L,
                credit = 0L,
                createdBy = "teller_inbi"
            ),
            JournalEntry(
                id = "JRN-0009",
                refNo = "TRX-INBI-1004",
                timestamp = "26 Nov 2026, 08:45:00 WIB",
                module = JournalModule.PEMBIAYAAN,
                accountCode = "1301",
                accountName = "Piutang Murabahah",
                description = "Pelunasan sebagian Piutang Murabahah MRB-2026-0001",
                debit = 0L,
                credit = 2_300_000L,
                createdBy = "teller_inbi"
            ),
            JournalEntry(
                id = "JRN-0010",
                refNo = "TRX-INBI-1004",
                timestamp = "26 Nov 2026, 08:45:00 WIB",
                module = JournalModule.PEMBIAYAAN,
                accountCode = "1302",
                accountName = "Margin Murabahah Tangguhan",
                description = "Amortisasi Margin Murabahah tangguhan (PSAK 102)",
                debit = 300_000L,
                credit = 0L,
                createdBy = "teller_inbi"
            ),
            JournalEntry(
                id = "JRN-0011",
                refNo = "TRX-INBI-1004",
                timestamp = "26 Nov 2026, 08:45:00 WIB",
                module = JournalModule.PEMBIAYAAN,
                accountCode = "4101",
                accountName = "Pendapatan Margin Murabahah",
                description = "Pengakuan pendapatan margin Murabahah terealisasi",
                debit = 0L,
                credit = 300_000L,
                createdBy = "teller_inbi"
            )
        )

        val defaultClassConfig = ClassSecurityHelper.buildConfig(
            classCode = DEFAULT_CLASS_CODE,
            sessionTitle = "Praktikum Lab Mini Bank Syariah INBI",
            lecturerName = "Dr. Ahmad Fauzi, M.E.Sy",
            rawPassword = DEFAULT_CLASS_PASSWORD,
            isDefault = true
        )

        return BankLabSnapshot(
            customers = customers,
            transactions = transactions,
            financings = financings,
            journalEntries = journals,
            nextCifSeq = 3,
            nextAccountSeq = 7100800101L,
            nextTxSeq = 1005,
            nextContractSeq = 2,
            classAccessConfig = defaultClassConfig,
            studentSessions = emptyList()
        )
        }

        data class ConvLabSeed(
            val customers: List<com.example.model.ConvCustomerAccount>,
            val transactions: List<com.example.model.ConvBankTransaction>,
            val credits: List<com.example.model.ConvCreditFacility>,
            val journals: List<com.example.model.ConvJournalEntry>,
            val nextCifSeq: Int,
            val nextAccountSeq: Long,
            val nextTxSeq: Int,
            val nextContractSeq: Int
        )

        fun createInitialConvSeed(): ConvLabSeed {
            val customers = listOf(
                com.example.model.ConvCustomerAccount(
                    cif = "CIF-KONV-0001",
                    accountNumber = "1100123456",
                    fullName = "Budi Santoso",
                    nik = "3671021105920002",
                    phone = "0813-7700-2211",
                    email = "budi.santoso@inbi.ac.id",
                    address = "Jl. Jenderal Sudirman Kav. 12, Tangerang",
                    occupation = "Wirausaha Kuliner",
                    product = com.example.model.ConvSavingsProduct.TABUNGAN_REGULER,
                    annualInterestRatePct = 1.50,
                    balance = 15_000_000L,
                    createdAt = "26 Nov 2026, 08:05:00 WIB"
                ),
                com.example.model.ConvCustomerAccount(
                    cif = "CIF-KONV-0002",
                    accountNumber = "1100654321",
                    fullName = "Dewi Lestari",
                    nik = "3671086407950008",
                    phone = "0819-4455-8899",
                    email = "dewi.lestari@inbi.ac.id",
                    address = "BSD City Sektor VII, Tangerang Selatan",
                    occupation = "Manajer Keuangan",
                    product = com.example.model.ConvSavingsProduct.TABUNGAN_BISNIS,
                    annualInterestRatePct = 2.75,
                    balance = 22_500_000L,
                    createdAt = "26 Nov 2026, 08:20:00 WIB"
                )
            )

            // KMK 10.000.000, Bunga 12% flat/thn (1.200.000), Provisi 1% (100.000)
            val credits = listOf(
                com.example.model.ConvCreditFacility(
                    contractNo = "KRD-2026-0001",
                    cif = "CIF-KONV-0001",
                    accountNumber = "1100123456",
                    customerName = "Budi Santoso",
                    product = com.example.model.ConvCreditProduct.KMK,
                    purpose = "Penambahan Modal Kerja & Stok Bahan Baku",
                    principalAmount = 10_000_000L,
                    annualInterestRatePct = 12.0,
                    provisionFee = 100_000L,
                    totalInterestAmount = 1_200_000L,
                    totalRepayment = 11_200_000L,
                    tenorMonths = 12,
                    monthlyInstallment = 933_333L,
                    paidInstallments = 1,
                    remainingPrincipal = 9_166_667L,
                    disbursedAt = "26 Nov 2026, 08:35:00 WIB",
                    disbursedBy = "ao_konv",
                    supervisorAuthorized = true
                )
            )

            val transactions = listOf(
                com.example.model.ConvBankTransaction(
                    refNo = "TRX-KONV-2003",
                    timestamp = "26 Nov 2026, 08:35:00 WIB",
                    type = com.example.model.ConvTellerTxType.PENCAIRAN_KREDIT,
                    accountNumber = "1100123456",
                    customerName = "Budi Santoso",
                    amount = 10_000_000L,
                    adminFee = 100_000L,
                    description = "Pencairan KMK (KRD-2026-0001) • Bunga 12% p.a. • Provisi 1%",
                    processedBy = "Credit Officer",
                    supervisorAuthorized = true,
                    supervisorAuthorizer = "Kepala Cabang"
                ),
                com.example.model.ConvBankTransaction(
                    refNo = "TRX-KONV-2002",
                    timestamp = "26 Nov 2026, 08:20:00 WIB",
                    type = com.example.model.ConvTellerTxType.PEMBUKAAN_REKENING,
                    accountNumber = "1100654321",
                    customerName = "Dewi Lestari",
                    amount = 22_500_000L,
                    description = "Setoran Awal Tabungan Bisnis Prioritas (Bunga 2.75% p.a.)",
                    processedBy = "CS Konvensional"
                ),
                com.example.model.ConvBankTransaction(
                    refNo = "TRX-KONV-2001",
                    timestamp = "26 Nov 2026, 08:05:00 WIB",
                    type = com.example.model.ConvTellerTxType.PEMBUKAAN_REKENING,
                    accountNumber = "1100123456",
                    customerName = "Budi Santoso",
                    amount = 15_000_000L,
                    description = "Setoran Awal Tabungan Umum Reguler (Bunga 1.50% p.a.)",
                    processedBy = "CS Konvensional"
                )
            )

            val journals = listOf(
                com.example.model.ConvJournalEntry(
                    id = "JKV-0001",
                    refNo = "TRX-KONV-2001",
                    timestamp = "26 Nov 2026, 08:05:00 WIB",
                    module = JournalModule.CS,
                    accountCode = "1111",
                    accountName = "Kas Teller Unit Konvensional",
                    description = "Setoran awal Tabungan Umum Reguler a.n. Budi Santoso",
                    debit = 15_000_000L,
                    credit = 0L,
                    createdBy = "CS Konvensional"
                ),
                com.example.model.ConvJournalEntry(
                    id = "JKV-0002",
                    refNo = "TRX-KONV-2001",
                    timestamp = "26 Nov 2026, 08:05:00 WIB",
                    module = JournalModule.CS,
                    accountCode = "2111",
                    accountName = "Simpanan Tabungan Konvensional",
                    description = "Kewajiban tabungan nasabah a.n. Budi Santoso",
                    debit = 0L,
                    credit = 15_000_000L,
                    createdBy = "CS Konvensional"
                ),
                com.example.model.ConvJournalEntry(
                    id = "JKV-0003",
                    refNo = "TRX-KONV-2002",
                    timestamp = "26 Nov 2026, 08:20:00 WIB",
                    module = JournalModule.CS,
                    accountCode = "1111",
                    accountName = "Kas Teller Unit Konvensional",
                    description = "Setoran awal Tabungan Bisnis Prioritas a.n. Dewi Lestari",
                    debit = 22_500_000L,
                    credit = 0L,
                    createdBy = "CS Konvensional"
                ),
                com.example.model.ConvJournalEntry(
                    id = "JKV-0004",
                    refNo = "TRX-KONV-2002",
                    timestamp = "26 Nov 2026, 08:20:00 WIB",
                    module = JournalModule.CS,
                    accountCode = "2112",
                    accountName = "Tabungan Bisnis Konvensional",
                    description = "Kewajiban tabungan bisnis a.n. Dewi Lestari",
                    debit = 0L,
                    credit = 22_500_000L,
                    createdBy = "CS Konvensional"
                ),
                // Pencairan Kredit KMK KRD-2026-0001 (Pokok 10 Jt + Provisi 100rb)
                com.example.model.ConvJournalEntry(
                    id = "JKV-0005",
                    refNo = "TRX-KONV-2003",
                    timestamp = "26 Nov 2026, 08:35:00 WIB",
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = "1311",
                    accountName = "Kredit Modal Kerja Yang Diberikan",
                    description = "Realisasi pokok kredit KMK KRD-2026-0001 a.n. Budi Santoso",
                    debit = 10_000_000L,
                    credit = 0L,
                    createdBy = "Credit Officer"
                ),
                com.example.model.ConvJournalEntry(
                    id = "JKV-0006",
                    refNo = "TRX-KONV-2003",
                    timestamp = "26 Nov 2026, 08:35:00 WIB",
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = "1111",
                    accountName = "Kas Teller Unit Konvensional",
                    description = "Pencairan dana kredit bersih (dipotong provisi 1%) KRD-2026-0001",
                    debit = 0L,
                    credit = 9_900_000L,
                    createdBy = "Credit Officer"
                ),
                com.example.model.ConvJournalEntry(
                    id = "JKV-0007",
                    refNo = "TRX-KONV-2003",
                    timestamp = "26 Nov 2026, 08:35:00 WIB",
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = "4202",
                    accountName = "Pendapatan Provisi & Administrasi Kredit",
                    description = "Penerimaan provisi kredit 1% atas fasilitas KRD-2026-0001",
                    debit = 0L,
                    credit = 100_000L,
                    createdBy = "Credit Officer"
                ),
                // Angsuran ke-1 (Pokok 833.333 + Bunga 100.000 = 933.333)
                com.example.model.ConvJournalEntry(
                    id = "JKV-0008",
                    refNo = "TRX-KONV-2004",
                    timestamp = "26 Nov 2026, 08:50:00 WIB",
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = "1111",
                    accountName = "Kas Teller Unit Konvensional",
                    description = "Penerimaan angsuran ke-1 KRD-2026-0001 (Pokok + Bunga)",
                    debit = 933_333L,
                    credit = 0L,
                    createdBy = "Teller Konvensional"
                ),
                com.example.model.ConvJournalEntry(
                    id = "JKV-0009",
                    refNo = "TRX-KONV-2004",
                    timestamp = "26 Nov 2026, 08:50:00 WIB",
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = "1311",
                    accountName = "Kredit Modal Kerja Yang Diberikan",
                    description = "Pelunasan porsi pokok angsuran ke-1 KRD-2026-0001",
                    debit = 0L,
                    credit = 833_333L,
                    createdBy = "Teller Konvensional"
                ),
                com.example.model.ConvJournalEntry(
                    id = "JKV-0010",
                    refNo = "TRX-KONV-2004",
                    timestamp = "26 Nov 2026, 08:50:00 WIB",
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = "4111",
                    accountName = "Pendapatan Bunga Kredit",
                    description = "Pengakuan pendapatan bunga kredit angsuran ke-1 KRD-2026-0001",
                    debit = 0L,
                    credit = 100_000L,
                    createdBy = "Teller Konvensional"
                )
            )

            return ConvLabSeed(
                customers = customers,
                transactions = transactions,
                credits = credits,
                journals = journals,
                nextCifSeq = 3,
                nextAccountSeq = 1100800101L,
                nextTxSeq = 2005,
                nextContractSeq = 2
            )
        }
    }

    private fun serialize(snapshot: BankLabSnapshot): String {
        val root = JSONObject()
        root.put("nextCifSeq", snapshot.nextCifSeq)
        root.put("nextAccountSeq", snapshot.nextAccountSeq)
        root.put("nextTxSeq", snapshot.nextTxSeq)
        root.put("nextContractSeq", snapshot.nextContractSeq)

        val customersArr = JSONArray()
        snapshot.customers.forEach { c ->
            customersArr.put(JSONObject().apply {
                put("cif", c.cif)
                put("accountNumber", c.accountNumber)
                put("fullName", c.fullName)
                put("nik", c.nik)
                put("phone", c.phone)
                put("email", c.email)
                put("address", c.address)
                put("occupation", c.occupation)
                put("product", c.product.name)
                put("nisbahCustomer", c.nisbahCustomer)
                put("nisbahBank", c.nisbahBank)
                put("balance", c.balance)
                put("createdAt", c.createdAt)
            })
        }
        root.put("customers", customersArr)

        val txArr = JSONArray()
        snapshot.transactions.forEach { t ->
            txArr.put(JSONObject().apply {
                put("refNo", t.refNo)
                put("timestamp", t.timestamp)
                put("type", t.type.name)
                put("accountNumber", t.accountNumber)
                put("customerName", t.customerName)
                put("targetAccountNumber", t.targetAccountNumber ?: "")
                put("targetCustomerName", t.targetCustomerName ?: "")
                put("amount", t.amount)
                put("description", t.description)
                put("processedBy", t.processedBy)
                put("bosmAuthorized", t.bosmAuthorized)
                put("bosmAuthorizer", t.bosmAuthorizer ?: "")
            })
        }
        root.put("transactions", txArr)

        val finArr = JSONArray()
        snapshot.financings.forEach { f ->
            finArr.put(JSONObject().apply {
                put("contractNo", f.contractNo)
                put("cif", f.cif)
                put("accountNumber", f.accountNumber)
                put("customerName", f.customerName)
                put("product", f.product.name)
                put("purpose", f.purpose)
                put("costPrice", f.costPrice)
                put("bankMargin", f.bankMargin)
                put("sellingPrice", f.sellingPrice)
                put("tenorMonths", f.tenorMonths)
                put("monthlyInstallment", f.monthlyInstallment)
                put("paidInstallments", f.paidInstallments)
                put("remainingReceivable", f.remainingReceivable)
                put("disbursedAt", f.disbursedAt)
                put("disbursedBy", f.disbursedBy)
                put("bosmAuthorized", f.bosmAuthorized)
            })
        }
        root.put("financings", finArr)

        val jrnArr = JSONArray()
        snapshot.journalEntries.forEach { j ->
            jrnArr.put(JSONObject().apply {
                put("id", j.id)
                put("refNo", j.refNo)
                put("timestamp", j.timestamp)
                put("module", j.module.name)
                put("accountCode", j.accountCode)
                put("accountName", j.accountName)
                put("description", j.description)
                put("debit", j.debit)
                put("credit", j.credit)
                put("createdBy", j.createdBy)
            })
        }
        root.put("journalEntries", jrnArr)

        root.put("classAccessConfig", JSONObject().apply {
            val cfg = snapshot.classAccessConfig
            put("classCode", cfg.classCode)
            put("sessionTitle", cfg.sessionTitle)
            put("lecturerName", cfg.lecturerName)
            put("passwordSalt", cfg.passwordSalt)
            put("passwordHash", cfg.passwordHash)
            put("updatedAt", cfg.updatedAt)
            put("inviteToken", cfg.inviteToken)
            put("isDefaultPassword", cfg.isDefaultPassword)
        })

        val stuArr = JSONArray()
        snapshot.studentSessions.forEach { s ->
            stuArr.put(JSONObject().apply {
                put("email", s.email)
                put("role", s.role.name)
                put("classCode", s.classCode)
                put("loggedInAt", s.loggedInAt)
            })
        }
        root.put("studentSessions", stuArr)

        return root.toString()
    }

    private fun deserialize(raw: String): BankLabSnapshot {
        val root = JSONObject(raw)
        val customers = mutableListOf<CustomerAccount>()
        val customersArr = root.getJSONArray("customers")
        for (i in 0 until customersArr.length()) {
            val o = customersArr.getJSONObject(i)
            customers.add(
                CustomerAccount(
                    cif = o.getString("cif"),
                    accountNumber = o.getString("accountNumber"),
                    fullName = o.getString("fullName"),
                    nik = o.getString("nik"),
                    phone = o.getString("phone"),
                    email = o.getString("email"),
                    address = o.getString("address"),
                    occupation = o.getString("occupation"),
                    product = SavingsProduct.valueOf(o.getString("product")),
                    nisbahCustomer = o.getInt("nisbahCustomer"),
                    nisbahBank = o.getInt("nisbahBank"),
                    balance = o.getLong("balance"),
                    createdAt = o.getString("createdAt")
                )
            )
        }

        val transactions = mutableListOf<BankTransaction>()
        val txArr = root.getJSONArray("transactions")
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            transactions.add(
                BankTransaction(
                    refNo = o.getString("refNo"),
                    timestamp = o.getString("timestamp"),
                    type = TellerTxType.valueOf(o.getString("type")),
                    accountNumber = o.getString("accountNumber"),
                    customerName = o.getString("customerName"),
                    targetAccountNumber = o.optString("targetAccountNumber").ifBlank { null },
                    targetCustomerName = o.optString("targetCustomerName").ifBlank { null },
                    amount = o.getLong("amount"),
                    description = o.getString("description"),
                    processedBy = o.getString("processedBy"),
                    bosmAuthorized = o.optBoolean("bosmAuthorized", false),
                    bosmAuthorizer = o.optString("bosmAuthorizer").ifBlank { null }
                )
            )
        }

        val financings = mutableListOf<MurabahahFinancing>()
        val finArr = root.getJSONArray("financings")
        for (i in 0 until finArr.length()) {
            val o = finArr.getJSONObject(i)
            financings.add(
                MurabahahFinancing(
                    contractNo = o.getString("contractNo"),
                    cif = o.getString("cif"),
                    accountNumber = o.getString("accountNumber"),
                    customerName = o.getString("customerName"),
                    product = FinancingProduct.valueOf(o.getString("product")),
                    purpose = o.getString("purpose"),
                    costPrice = o.getLong("costPrice"),
                    bankMargin = o.getLong("bankMargin"),
                    sellingPrice = o.getLong("sellingPrice"),
                    tenorMonths = o.getInt("tenorMonths"),
                    monthlyInstallment = o.getLong("monthlyInstallment"),
                    paidInstallments = o.getInt("paidInstallments"),
                    remainingReceivable = o.getLong("remainingReceivable"),
                    disbursedAt = o.getString("disbursedAt"),
                    disbursedBy = o.getString("disbursedBy"),
                    bosmAuthorized = o.optBoolean("bosmAuthorized", true)
                )
            )
        }

        val journals = mutableListOf<JournalEntry>()
        val jrnArr = root.getJSONArray("journalEntries")
        for (i in 0 until jrnArr.length()) {
            val o = jrnArr.getJSONObject(i)
            journals.add(
                JournalEntry(
                    id = o.getString("id"),
                    refNo = o.getString("refNo"),
                    timestamp = o.getString("timestamp"),
                    module = JournalModule.valueOf(o.getString("module")),
                    accountCode = o.getString("accountCode"),
                    accountName = o.getString("accountName"),
                    description = o.getString("description"),
                    debit = o.getLong("debit"),
                    credit = o.getLong("credit"),
                    createdBy = o.getString("createdBy")
                )
            )
        }

        val cfgObj = root.optJSONObject("classAccessConfig")
        val classConfig = if (cfgObj != null) {
            ClassAccessConfig(
                classCode = cfgObj.getString("classCode"),
                sessionTitle = cfgObj.getString("sessionTitle"),
                lecturerName = cfgObj.getString("lecturerName"),
                passwordSalt = cfgObj.getString("passwordSalt"),
                passwordHash = cfgObj.getString("passwordHash"),
                updatedAt = cfgObj.getString("updatedAt"),
                inviteToken = cfgObj.getString("inviteToken"),
                isDefaultPassword = cfgObj.optBoolean("isDefaultPassword", false)
            )
        } else {
            ClassSecurityHelper.buildConfig(
                classCode = DEFAULT_CLASS_CODE,
                sessionTitle = "Praktikum Lab Mini Bank Syariah INBI",
                lecturerName = "Dr. Ahmad Fauzi, M.E.Sy",
                rawPassword = DEFAULT_CLASS_PASSWORD,
                isDefault = true
            )
        }

        val studentSessions = mutableListOf<StudentSessionLog>()
        val stuArr = root.optJSONArray("studentSessions")
        if (stuArr != null) {
            for (i in 0 until stuArr.length()) {
                val o = stuArr.getJSONObject(i)
                studentSessions.add(
                    StudentSessionLog(
                        email = o.getString("email"),
                        role = DemoRole.valueOf(o.getString("role")),
                        classCode = o.getString("classCode"),
                        loggedInAt = o.getString("loggedInAt")
                    )
                )
            }
        }

        return BankLabSnapshot(
            customers = customers,
            transactions = transactions,
            financings = financings,
            journalEntries = journals,
            nextCifSeq = root.getInt("nextCifSeq"),
            nextAccountSeq = root.getLong("nextAccountSeq"),
            nextTxSeq = root.getInt("nextTxSeq"),
            nextContractSeq = root.getInt("nextContractSeq"),
            classAccessConfig = classConfig,
            studentSessions = studentSessions
        )
    }
}
