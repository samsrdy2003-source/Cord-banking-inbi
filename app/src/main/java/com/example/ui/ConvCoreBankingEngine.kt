package com.example.ui

import com.example.model.BankFormatters
import com.example.model.ClassLedgerState
import com.example.model.ConvBankTransaction
import com.example.model.ConvCreditFacility
import com.example.model.ConvCreditProduct
import com.example.model.ConvCustomerAccount
import com.example.model.ConvJournalEntry
import com.example.model.ConvSavingsProduct
import com.example.model.ConvTellerTxType
import com.example.model.JournalModule
import kotlin.math.roundToLong

data class ConvMutationResult(
    val nextState: ClassLedgerState,
    val generatedConvReceipt: ConvBankTransaction? = null,
    val successMessage: String
)

object ConvCoreBankingEngine {

    fun openConvCustomerAccount(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        fullName: String,
        nik: String,
        phone: String,
        email: String,
        address: String,
        occupation: String,
        product: ConvSavingsProduct,
        annualInterestRatePct: Double,
        initialDeposit: Long
    ): ConvMutationResult {
        val cleanName = fullName.trim()
        val now = BankFormatters.nowTimestamp()
        val cif = "CIF-KONV-%04d".format(state.convNextCifSeq)
        val accountNumber = state.convNextAccountSeq.toString()
        val refNo = "TRX-KONV-${state.convNextTxSeq}"

        val customer = ConvCustomerAccount(
            cif = cif,
            accountNumber = accountNumber,
            fullName = cleanName,
            nik = nik.trim(),
            phone = phone.trim(),
            email = email.trim().ifBlank { "${cleanName.lowercase().replace(" ", ".")}@nasabah.konv.id" },
            address = address.trim().ifBlank { "Kota Tangerang, Banten" },
            occupation = occupation.trim().ifBlank { "Nasabah Umum" },
            product = product,
            annualInterestRatePct = annualInterestRatePct,
            balance = initialDeposit,
            createdAt = now
        )

        val tx = ConvBankTransaction(
            refNo = refNo,
            timestamp = now,
            type = ConvTellerTxType.PEMBUKAAN_REKENING,
            accountNumber = accountNumber,
            customerName = cleanName,
            amount = initialDeposit,
            description = "Pembukaan ${product.productName} (Bunga ${String.format("%.2f%%", annualInterestRatePct)} p.a.) - $cif",
            processedBy = operatorLabel
        )

        val jSeq = state.convJournals.size
        val newJournals = listOf(
            ConvJournalEntry(
                id = "JKV-%04d".format(jSeq + 1),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.CS,
                accountCode = "1111",
                accountName = "Kas Teller Unit Konvensional",
                description = "Setoran awal pembukaan ${product.productName} a.n. $cleanName",
                debit = initialDeposit,
                credit = 0L,
                createdBy = operatorLabel
            ),
            ConvJournalEntry(
                id = "JKV-%04d".format(jSeq + 2),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.CS,
                accountCode = product.coaCode,
                accountName = product.coaName,
                description = "Pembentukan saldo simpanan bunga ${String.format("%.2f%%", annualInterestRatePct)} a.n. $cleanName",
                debit = 0L,
                credit = initialDeposit,
                createdBy = operatorLabel
            )
        )

        val next = state.copy(
            convCustomers = listOf(customer) + state.convCustomers,
            convTransactions = listOf(tx) + state.convTransactions,
            convJournals = newJournals + state.convJournals,
            convNextCifSeq = state.convNextCifSeq + 1,
            convNextAccountSeq = state.convNextAccountSeq + 173,
            convNextTxSeq = state.convNextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return ConvMutationResult(
            nextState = next,
            generatedConvReceipt = tx,
            successMessage = "CIF Konvensional $cif & Rekening $accountNumber berhasil dibuka!"
        )
    }

    fun executeSetorTunai(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        accountNumber: String,
        amount: Long,
        description: String
    ): ConvMutationResult {
        val source = state.convCustomers.find { it.accountNumber == accountNumber }
            ?: throw IllegalStateException("Rekening konvensional tidak ditemukan.")
        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-KONV-${state.convNextTxSeq}"

        val tx = ConvBankTransaction(
            refNo = refNo,
            timestamp = now,
            type = ConvTellerTxType.SETOR_TUNAI,
            accountNumber = source.accountNumber,
            customerName = source.fullName,
            amount = amount,
            description = description,
            processedBy = operatorLabel
        )

        val jSeq = state.convJournals.size
        val newJournals = listOf(
            ConvJournalEntry(
                id = "JKV-%04d".format(jSeq + 1),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = "1111",
                accountName = "Kas Teller Unit Konvensional",
                description = "Penerimaan setor tunai a.n. ${source.fullName} (${source.accountNumber})",
                debit = amount,
                credit = 0L,
                createdBy = operatorLabel
            ),
            ConvJournalEntry(
                id = "JKV-%04d".format(jSeq + 2),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = source.product.coaCode,
                accountName = source.product.coaName,
                description = "Penambahan saldo ${source.product.productName} a.n. ${source.fullName}",
                debit = 0L,
                credit = amount,
                createdBy = operatorLabel
            )
        )

        val updatedCustomers = state.convCustomers.map {
            if (it.accountNumber == source.accountNumber) it.copy(balance = it.balance + amount) else it
        }
        val next = state.copy(
            convCustomers = updatedCustomers,
            convTransactions = listOf(tx) + state.convTransactions,
            convJournals = newJournals + state.convJournals,
            convNextTxSeq = state.convNextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return ConvMutationResult(
            nextState = next,
            generatedConvReceipt = tx,
            successMessage = "Setor tunai konvensional ${BankFormatters.formatRupiah(amount)} berhasil!"
        )
    }

    fun executeTarikTunai(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        accountNumber: String,
        amount: Long,
        description: String,
        supervisorAuthorized: Boolean,
        supervisorAuthorizer: String?
    ): ConvMutationResult {
        val source = state.convCustomers.find { it.accountNumber == accountNumber }
            ?: throw IllegalStateException("Rekening konvensional tidak ditemukan.")
        require(amount <= source.balance) {
            "Saldo tidak mencukupi. Saldo tersedia: ${BankFormatters.formatRupiah(source.balance)}."
        }
        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-KONV-${state.convNextTxSeq}"

        val tx = ConvBankTransaction(
            refNo = refNo,
            timestamp = now,
            type = ConvTellerTxType.TARIK_TUNAI,
            accountNumber = source.accountNumber,
            customerName = source.fullName,
            amount = amount,
            description = description,
            processedBy = operatorLabel,
            supervisorAuthorized = supervisorAuthorized,
            supervisorAuthorizer = supervisorAuthorizer
        )

        val jSeq = state.convJournals.size
        val tag = if (supervisorAuthorized) " [ACC Supervisor]" else ""
        val newJournals = listOf(
            ConvJournalEntry(
                id = "JKV-%04d".format(jSeq + 1),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = source.product.coaCode,
                accountName = source.product.coaName,
                description = "Penarikan tunai ${source.product.productName} a.n. ${source.fullName}$tag",
                debit = amount,
                credit = 0L,
                createdBy = operatorLabel
            ),
            ConvJournalEntry(
                id = "JKV-%04d".format(jSeq + 2),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = "1111",
                accountName = "Kas Teller Unit Konvensional",
                description = "Pengeluaran kas tarik tunai (${source.accountNumber})$tag",
                debit = 0L,
                credit = amount,
                createdBy = operatorLabel
            )
        )

        val updatedCustomers = state.convCustomers.map {
            if (it.accountNumber == source.accountNumber) it.copy(balance = it.balance - amount) else it
        }
        val next = state.copy(
            convCustomers = updatedCustomers,
            convTransactions = listOf(tx) + state.convTransactions,
            convJournals = newJournals + state.convJournals,
            convNextTxSeq = state.convNextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return ConvMutationResult(
            nextState = next,
            generatedConvReceipt = tx,
            successMessage = "Tarik tunai konvensional ${BankFormatters.formatRupiah(amount)} berhasil!"
        )
    }

    fun executeTransferKliring(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        sourceAccountNumber: String,
        targetAccountNumber: String,
        amount: Long,
        adminFee: Long,
        description: String
    ): ConvMutationResult {
        val source = state.convCustomers.find { it.accountNumber == sourceAccountNumber }
            ?: throw IllegalStateException("Rekening pengirim konvensional tidak ditemukan.")
        val target = state.convCustomers.find { it.accountNumber == targetAccountNumber }
            ?: throw IllegalStateException("Rekening tujuan konvensional tidak ditemukan.")
        val totalDeduct = amount + adminFee
        require(source.balance >= totalDeduct) {
            "Saldo pengirim tidak cukup untuk transfer + biaya admin (${BankFormatters.formatRupiah(totalDeduct)})."
        }

        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-KONV-${state.convNextTxSeq}"

        val tx = ConvBankTransaction(
            refNo = refNo,
            timestamp = now,
            type = ConvTellerTxType.TRANSFER_KLIRING,
            accountNumber = source.accountNumber,
            customerName = source.fullName,
            targetAccountNumber = target.accountNumber,
            targetCustomerName = target.fullName,
            amount = amount,
            adminFee = adminFee,
            description = description,
            processedBy = operatorLabel
        )

        val jSeq = state.convJournals.size
        val newJournals = buildList {
            add(
                ConvJournalEntry(
                    id = "JKV-%04d".format(jSeq + 1),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.TELLER,
                    accountCode = source.product.coaCode,
                    accountName = source.product.coaName,
                    description = "Debet transfer + biaya admin dari ${source.fullName} (${source.accountNumber})",
                    debit = totalDeduct,
                    credit = 0L,
                    createdBy = operatorLabel
                )
            )
            add(
                ConvJournalEntry(
                    id = "JKV-%04d".format(jSeq + 2),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.TELLER,
                    accountCode = target.product.coaCode,
                    accountName = target.product.coaName,
                    description = "Kredit transfer masuk ke ${target.fullName} (${target.accountNumber})",
                    debit = 0L,
                    credit = amount,
                    createdBy = operatorLabel
                )
            )
            if (adminFee > 0L) {
                add(
                    ConvJournalEntry(
                        id = "JKV-%04d".format(jSeq + 3),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.TELLER,
                        accountCode = "4201",
                        accountName = "Pendapatan Administrasi & Komisi Transfer",
                        description = "Fee biaya transfer / BI-FAST ($refNo)",
                        debit = 0L,
                        credit = adminFee,
                        createdBy = operatorLabel
                    )
                )
            }
        }

        val updatedCustomers = state.convCustomers.map {
            when (it.accountNumber) {
                source.accountNumber -> it.copy(balance = it.balance - totalDeduct)
                target.accountNumber -> it.copy(balance = it.balance + amount)
                else -> it
            }
        }
        val next = state.copy(
            convCustomers = updatedCustomers,
            convTransactions = listOf(tx) + state.convTransactions,
            convJournals = newJournals + state.convJournals,
            convNextTxSeq = state.convNextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return ConvMutationResult(
            nextState = next,
            generatedConvReceipt = tx,
            successMessage = "Transfer konvensional ke ${target.fullName} berhasil!"
        )
    }

    /**
     * Posting bunga tabungan/deposito bulanan dengan pemotongan PPh Final 20% (sesuai ketentuan perbankan umum Indonesia).
     */
    fun executePostMonthlyInterest(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        accountNumber: String
    ): ConvMutationResult {
        val customer = state.convCustomers.find { it.accountNumber == accountNumber }
            ?: throw IllegalStateException("Rekening nasabah konvensional tidak ditemukan.")
        val grossInterest = ((customer.balance * (customer.annualInterestRatePct / 100.0)) / 12.0).roundToLong()
            .coerceAtLeast(1_000L)
        val taxPph20 = if (customer.balance > 7_500_000L) (grossInterest * 20L) / 100L else 0L
        val netInterest = (grossInterest - taxPph20).coerceAtLeast(1L)

        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-KONV-${state.convNextTxSeq}"

        val tx = ConvBankTransaction(
            refNo = refNo,
            timestamp = now,
            type = ConvTellerTxType.POSTING_BUNGA,
            accountNumber = customer.accountNumber,
            customerName = customer.fullName,
            amount = netInterest,
            adminFee = taxPph20,
            description = "Posting Bunga ${String.format("%.2f%%", customer.annualInterestRatePct)} p.a. (Bruto ${BankFormatters.formatRupiah(grossInterest)}, PPh 20% ${BankFormatters.formatRupiah(taxPph20)})",
            processedBy = operatorLabel
        )

        val jSeq = state.convJournals.size
        val newJournals = buildList {
            add(
                ConvJournalEntry(
                    id = "JKV-%04d".format(jSeq + 1),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.TELLER,
                    accountCode = "5111",
                    accountName = "Beban Bunga Simpanan Nasabah",
                    description = "Beban bunga simpanan bulanan a.n. ${customer.fullName}",
                    debit = grossInterest,
                    credit = 0L,
                    createdBy = operatorLabel
                )
            )
            add(
                ConvJournalEntry(
                    id = "JKV-%04d".format(jSeq + 2),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.TELLER,
                    accountCode = customer.product.coaCode,
                    accountName = customer.product.coaName,
                    description = "Kredit bunga bersih ke rekening ${customer.accountNumber}",
                    debit = 0L,
                    credit = netInterest,
                    createdBy = operatorLabel
                )
            )
            if (taxPph20 > 0L) {
                add(
                    ConvJournalEntry(
                        id = "JKV-%04d".format(jSeq + 3),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.TELLER,
                        accountCode = "2210",
                        accountName = "Utang Pajak PPh Pasal 4(2) Bunga 20%",
                        description = "Pemotongan PPh 20% atas bunga simpanan > Rp 7,5 Jt",
                        debit = 0L,
                        credit = taxPph20,
                        createdBy = operatorLabel
                    )
                )
            }
        }

        val updatedCustomers = state.convCustomers.map {
            if (it.accountNumber == customer.accountNumber) it.copy(balance = it.balance + netInterest) else it
        }
        val next = state.copy(
            convCustomers = updatedCustomers,
            convTransactions = listOf(tx) + state.convTransactions,
            convJournals = newJournals + state.convJournals,
            convNextTxSeq = state.convNextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return ConvMutationResult(
            nextState = next,
            generatedConvReceipt = tx,
            successMessage = "Bunga bersih ${BankFormatters.formatRupiah(netInterest)} berhasil diposting!"
        )
    }

    fun executeCreditDisbursement(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        accountNumber: String,
        product: ConvCreditProduct,
        purpose: String,
        principalAmount: Long,
        annualInterestRatePct: Double,
        tenorMonths: Int,
        supervisorAuthorizer: String
    ): ConvMutationResult {
        val customer = state.convCustomers.find { it.accountNumber == accountNumber }
            ?: throw IllegalStateException("Debitur konvensional tidak ditemukan.")
        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-KONV-${state.convNextTxSeq}"
        val contractNo = "KRD-2026-%04d".format(state.convNextContractSeq)

        val totalInterest = (principalAmount * (annualInterestRatePct / 100.0) * (tenorMonths / 12.0)).roundToLong()
        val provisionFee = (principalAmount * (product.provisionRatePct / 100.0)).roundToLong()
        val totalRepayment = principalAmount + totalInterest
        val monthlyInstallment = totalRepayment / tenorMonths
        val netCashDisbursed = (principalAmount - provisionFee).coerceAtLeast(0L)

        val credit = ConvCreditFacility(
            contractNo = contractNo,
            cif = customer.cif,
            accountNumber = customer.accountNumber,
            customerName = customer.fullName,
            product = product,
            purpose = purpose,
            principalAmount = principalAmount,
            annualInterestRatePct = annualInterestRatePct,
            provisionFee = provisionFee,
            totalInterestAmount = totalInterest,
            totalRepayment = totalRepayment,
            tenorMonths = tenorMonths,
            monthlyInstallment = monthlyInstallment,
            paidInstallments = 0,
            remainingPrincipal = principalAmount,
            disbursedAt = now,
            disbursedBy = operatorLabel,
            supervisorAuthorized = true
        )

        val tx = ConvBankTransaction(
            refNo = refNo,
            timestamp = now,
            type = ConvTellerTxType.PENCAIRAN_KREDIT,
            accountNumber = customer.accountNumber,
            customerName = customer.fullName,
            amount = principalAmount,
            adminFee = provisionFee,
            description = "Pencairan ${product.productName} ($contractNo) • Bunga ${String.format("%.2f%%", annualInterestRatePct)} p.a. • Provisi ${BankFormatters.formatRupiah(provisionFee)}",
            processedBy = operatorLabel,
            supervisorAuthorized = true,
            supervisorAuthorizer = supervisorAuthorizer
        )

        val jSeq = state.convJournals.size
        val newJournals = buildList {
            add(
                ConvJournalEntry(
                    id = "JKV-%04d".format(jSeq + 1),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = product.coaCode,
                    accountName = product.coaName,
                    description = "Realisasi plafon kredit $contractNo a.n. ${customer.fullName}",
                    debit = principalAmount,
                    credit = 0L,
                    createdBy = operatorLabel
                )
            )
            add(
                ConvJournalEntry(
                    id = "JKV-%04d".format(jSeq + 2),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = "1111",
                    accountName = "Kas Teller Unit Konvensional",
                    description = "Pencairan dana bersih kredit (dipotong provisi) $contractNo",
                    debit = 0L,
                    credit = netCashDisbursed,
                    createdBy = operatorLabel
                )
            )
            if (provisionFee > 0L) {
                add(
                    ConvJournalEntry(
                        id = "JKV-%04d".format(jSeq + 3),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.PEMBIAYAAN,
                        accountCode = "4202",
                        accountName = "Pendapatan Provisi & Administrasi Kredit",
                        description = "Pendapatan provisi ${product.provisionRatePct}% fasilitas $contractNo",
                        debit = 0L,
                        credit = provisionFee,
                        createdBy = operatorLabel
                    )
                )
            }
        }

        val next = state.copy(
            convCredits = listOf(credit) + state.convCredits,
            convTransactions = listOf(tx) + state.convTransactions,
            convJournals = newJournals + state.convJournals,
            convNextTxSeq = state.convNextTxSeq + 1,
            convNextContractSeq = state.convNextContractSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return ConvMutationResult(
            nextState = next,
            generatedConvReceipt = tx,
            successMessage = "Fasilitas Kredit $contractNo berhasil dicairkan!"
        )
    }

    fun executePayCreditInstallment(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        contractNo: String,
        deductFromAccount: Boolean
    ): ConvMutationResult {
        val credit = state.convCredits.find { it.contractNo == contractNo }
            ?: throw IllegalStateException("Kontrak kredit tidak ditemukan.")
        require(!credit.isPaidOff) { "Fasilitas kredit ini sudah lunas." }

        val nextNum = credit.paidInstallments + 1
        val isLast = nextNum >= credit.tenorMonths
        val basePrincipal = credit.principalAmount / credit.tenorMonths
        val principalPortion = if (isLast) credit.remainingPrincipal else minOf(basePrincipal, credit.remainingPrincipal)
        val baseInterest = credit.totalInterestAmount / credit.tenorMonths
        val interestPortion = if (isLast) {
            (credit.totalInterestAmount - baseInterest * (credit.tenorMonths - 1)).coerceAtLeast(0L)
        } else baseInterest
        val totalDue = principalPortion + interestPortion

        val customer = state.convCustomers.find { it.accountNumber == credit.accountNumber }
        if (deductFromAccount) {
            val cust = customer ?: throw IllegalStateException("Rekening debitur konvensional tidak ditemukan.")
            require(cust.balance >= totalDue) {
                "Saldo rekening ${cust.accountNumber} (${BankFormatters.formatRupiah(cust.balance)}) tidak cukup untuk autodebet ${BankFormatters.formatRupiah(totalDue)}."
            }
        }

        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-KONV-${state.convNextTxSeq}"
        val sourceCode = if (deductFromAccount && customer != null) customer.product.coaCode else "1111"
        val sourceName = if (deductFromAccount && customer != null) "${customer.product.coaName} (Autodebet)" else "Kas Teller Unit Konvensional"

        val tx = ConvBankTransaction(
            refNo = refNo,
            timestamp = now,
            type = ConvTellerTxType.BAYAR_ANGSURAN_KREDIT,
            accountNumber = credit.accountNumber,
            customerName = credit.customerName,
            amount = totalDue,
            description = "Angsuran ke-$nextNum/${credit.tenorMonths} $contractNo (Pokok ${BankFormatters.formatRupiah(principalPortion)} + Bunga ${BankFormatters.formatRupiah(interestPortion)})",
            processedBy = operatorLabel
        )

        val jSeq = state.convJournals.size
        val newJournals = buildList {
            add(
                ConvJournalEntry(
                    id = "JKV-%04d".format(jSeq + 1),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = sourceCode,
                    accountName = sourceName,
                    description = "Penerimaan angsuran kredit ke-$nextNum $contractNo",
                    debit = totalDue,
                    credit = 0L,
                    createdBy = operatorLabel
                )
            )
            add(
                ConvJournalEntry(
                    id = "JKV-%04d".format(jSeq + 2),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = credit.product.coaCode,
                    accountName = credit.product.coaName,
                    description = "Pelunasan pokok kredit angsuran ke-$nextNum $contractNo",
                    debit = 0L,
                    credit = principalPortion,
                    createdBy = operatorLabel
                )
            )
            if (interestPortion > 0L) {
                add(
                    ConvJournalEntry(
                        id = "JKV-%04d".format(jSeq + 3),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.PEMBIAYAAN,
                        accountCode = "4111",
                        accountName = "Pendapatan Bunga Kredit",
                        description = "Pendapatan bunga kredit angsuran ke-$nextNum $contractNo",
                        debit = 0L,
                        credit = interestPortion,
                        createdBy = operatorLabel
                    )
                )
            }
        }

        val updatedCustomers = if (deductFromAccount) {
            state.convCustomers.map {
                if (it.accountNumber == credit.accountNumber) it.copy(balance = it.balance - totalDue) else it
            }
        } else state.convCustomers

        val updatedCredits = state.convCredits.map {
            if (it.contractNo == contractNo) {
                it.copy(
                    paidInstallments = nextNum,
                    remainingPrincipal = (it.remainingPrincipal - principalPortion).coerceAtLeast(0L)
                )
            } else it
        }

        val next = state.copy(
            convCustomers = updatedCustomers,
            convCredits = updatedCredits,
            convTransactions = listOf(tx) + state.convTransactions,
            convJournals = newJournals + state.convJournals,
            convNextTxSeq = state.convNextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return ConvMutationResult(
            nextState = next,
            generatedConvReceipt = tx,
            successMessage = "Angsuran kredit ke-$nextNum $contractNo berhasil dibayar!"
        )
    }
}
