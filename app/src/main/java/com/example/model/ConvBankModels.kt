package com.example.model

enum class ConvSavingsProduct(
    val productName: String,
    val scheme: String,
    val defaultAnnualRatePct: Double,
    val minInitialDeposit: Long,
    val coaCode: String,
    val coaName: String
) {
    TABUNGAN_REGULER(
        productName = "Tabungan Umum Reguler",
        scheme = "Bunga Efektif 1.50% p.a.",
        defaultAnnualRatePct = 1.50,
        minInitialDeposit = 50_000L,
        coaCode = "2111",
        coaName = "Simpanan Tabungan Konvensional"
    ),
    TABUNGAN_BISNIS(
        productName = "Tabungan Bisnis Prioritas",
        scheme = "Bunga Berjenjang 2.75% p.a.",
        defaultAnnualRatePct = 2.75,
        minInitialDeposit = 1_000_000L,
        coaCode = "2112",
        coaName = "Tabungan Bisnis Konvensional"
    ),
    GIRO_KONVENSIONAL(
        productName = "Giro Rupiah (Cek / Bilyet Giro)",
        scheme = "Jasa Giro 1.00% p.a.",
        defaultAnnualRatePct = 1.00,
        minInitialDeposit = 500_000L,
        coaCode = "2113",
        coaName = "Simpanan Giro Konvensional"
    ),
    DEPOSITO_KONVENSIONAL(
        productName = "Deposito Berjangka Konvensional",
        scheme = "Bunga Tetap 4.75% p.a. (PPh 20%)",
        defaultAnnualRatePct = 4.75,
        minInitialDeposit = 5_000_000L,
        coaCode = "2114",
        coaName = "Deposito Berjangka Konvensional"
    )
}

enum class ConvCreditProduct(
    val productName: String,
    val interestMethod: String,
    val defaultAnnualRatePct: Double,
    val provisionRatePct: Double,
    val description: String,
    val coaCode: String,
    val coaName: String
) {
    KMK(
        productName = "Kredit Modal Kerja (KMK)",
        interestMethod = "Bunga Efektif / Menurun",
        defaultAnnualRatePct = 11.5,
        provisionRatePct = 1.0,
        description = "Fasilitas kredit modal kerja perusahaan/UMKM berbasis suku bunga tahunan & biaya provisi.",
        coaCode = "1311",
        coaName = "Kredit Modal Kerja Yang Diberikan"
    ),
    KTA_MULTIGUNA(
        productName = "Kredit Multiguna / KTA",
        interestMethod = "Bunga Flat Konvensional",
        defaultAnnualRatePct = 12.0,
        provisionRatePct = 1.5,
        description = "Kredit konsumtif tanpa agunan dengan perhitungan bunga flat per tahun dan provisi 1.5%.",
        coaCode = "1312",
        coaName = "Kredit Multiguna Yang Diberikan"
    ),
    KPR_UMUM(
        productName = "Kredit Pemilikan Rumah (KPR)",
        interestMethod = "Bunga Anuitas",
        defaultAnnualRatePct = 9.5,
        provisionRatePct = 1.0,
        description = "Fasilitas kredit pemilikan properti/rumah dengan suku bunga tetap & biaya administrasi.",
        coaCode = "1313",
        coaName = "Kredit Pemilikan Rumah (KPR)"
    ),
    KREDIT_INVESTASI(
        productName = "Kredit Investasi (KI)",
        interestMethod = "Bunga Efektif Jangka Panjang",
        defaultAnnualRatePct = 10.5,
        provisionRatePct = 1.0,
        description = "Kredit pengadaan barang modal, mesin, atau ekspansi usaha jangka menengah/panjang.",
        coaCode = "1314",
        coaName = "Kredit Investasi Yang Diberikan"
    )
}

enum class ConvTellerTxType(val label: String) {
    PEMBUKAAN_REKENING("Pembukaan Rekening Konvensional"),
    SETOR_TUNAI("Setor Tunai Konvensional"),
    TARIK_TUNAI("Tarik Tunai Konvensional"),
    TRANSFER_KLIRING("Transfer / Kliring / RTGS"),
    POSTING_BUNGA("Posting Bunga & Pajak 20%"),
    PENCAIRAN_KREDIT("Pencairan Kredit Konvensional"),
    BAYAR_ANGSURAN_KREDIT("Pembayaran Angsuran Kredit")
}

data class ConvCustomerAccount(
    val cif: String,
    val accountNumber: String,
    val fullName: String,
    val nik: String,
    val phone: String,
    val email: String,
    val address: String,
    val occupation: String,
    val product: ConvSavingsProduct,
    val annualInterestRatePct: Double,
    val balance: Long,
    val createdAt: String
)

data class ConvBankTransaction(
    val refNo: String,
    val timestamp: String,
    val type: ConvTellerTxType,
    val accountNumber: String,
    val customerName: String,
    val targetAccountNumber: String? = null,
    val targetCustomerName: String? = null,
    val amount: Long,
    val adminFee: Long = 0L,
    val description: String,
    val processedBy: String,
    val supervisorAuthorized: Boolean = false,
    val supervisorAuthorizer: String? = null
)

data class ConvCreditFacility(
    val contractNo: String,
    val cif: String,
    val accountNumber: String,
    val customerName: String,
    val product: ConvCreditProduct,
    val purpose: String,
    val principalAmount: Long,
    val annualInterestRatePct: Double,
    val provisionFee: Long,
    val totalInterestAmount: Long,
    val totalRepayment: Long,
    val tenorMonths: Int,
    val monthlyInstallment: Long,
    val paidInstallments: Int,
    val remainingPrincipal: Long,
    val disbursedAt: String,
    val disbursedBy: String,
    val supervisorAuthorized: Boolean
) {
    val isPaidOff: Boolean get() = paidInstallments >= tenorMonths || remainingPrincipal <= 0L
}

data class ConvJournalEntry(
    val id: String,
    val refNo: String,
    val timestamp: String,
    val module: JournalModule,
    val accountCode: String,
    val accountName: String,
    val description: String,
    val debit: Long,
    val credit: Long,
    val createdBy: String
)
