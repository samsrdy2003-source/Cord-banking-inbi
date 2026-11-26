package com.example.ui

import com.example.model.BankFormatters
import com.example.model.BankTransaction
import com.example.model.ClassLedgerState
import com.example.model.CustomerAccount
import com.example.model.FinancingProduct
import com.example.model.JournalEntry
import com.example.model.JournalModule
import com.example.model.MurabahahFinancing
import com.example.model.RemoteBosmRequest
import com.example.model.SavingsProduct
import com.example.model.TellerTxType

data class LedgerMutationResult(
    val nextState: ClassLedgerState,
    val generatedReceipt: BankTransaction? = null,
    val successMessage: String
)

object CoreBankingEngine {

    fun openCustomerAccount(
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
        product: SavingsProduct,
        nisbahCustomer: Int,
        initialDeposit: Long
    ): LedgerMutationResult {
        val cleanName = fullName.trim()
        val now = BankFormatters.nowTimestamp()
        val cif = "CIF-2026-%04d".format(state.nextCifSeq)
        val accountNumber = state.nextAccountSeq.toString()
        val refNo = "TRX-INBI-${state.nextTxSeq}"
        val nisbahCust = if (product.supportsNisbah) nisbahCustomer else 0
        val nisbahBnk = if (product.supportsNisbah) 100 - nisbahCustomer else 0

        val newCustomer = CustomerAccount(
            cif = cif,
            accountNumber = accountNumber,
            fullName = cleanName,
            nik = nik.trim(),
            phone = phone.trim(),
            email = email.trim().ifBlank { "${cleanName.lowercase().replace(" ", ".")}@nasabah.inbi.ac.id" },
            address = address.trim().ifBlank { "Kota Tangerang, Banten" },
            occupation = occupation.trim().ifBlank { "Nasabah Umum" },
            product = product,
            nisbahCustomer = nisbahCust,
            nisbahBank = nisbahBnk,
            balance = initialDeposit,
            createdAt = now
        )

        val nisbahSuffix = if (product.supportsNisbah) " (Nisbah $nisbahCust:$nisbahBnk)" else ""
        val tx = BankTransaction(
            refNo = refNo,
            timestamp = now,
            type = TellerTxType.PEMBUKAAN_REKENING,
            accountNumber = accountNumber,
            customerName = cleanName,
            amount = initialDeposit,
            description = "Pembukaan ${product.productName}$nisbahSuffix - CIF $cif",
            processedBy = operatorLabel
        )

        val jSeq = state.journalEntries.size
        val newJournals = listOf(
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 1),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.CS,
                accountCode = "1101",
                accountName = "Kas Teller KC Tangerang",
                description = "Setoran awal pembukaan ${product.productName} a.n. $cleanName",
                debit = initialDeposit,
                credit = 0L,
                createdBy = operatorLabel
            ),
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 2),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.CS,
                accountCode = product.coaCode,
                accountName = product.coaName,
                description = "Pembentukan saldo ${product.akad} a.n. $cleanName ($accountNumber)",
                debit = 0L,
                credit = initialDeposit,
                createdBy = operatorLabel
            )
        )

        val next = state.copy(
            customers = listOf(newCustomer) + state.customers,
            transactions = listOf(tx) + state.transactions,
            journalEntries = newJournals + state.journalEntries,
            nextCifSeq = state.nextCifSeq + 1,
            nextAccountSeq = state.nextAccountSeq + 173,
            nextTxSeq = state.nextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return LedgerMutationResult(
            nextState = next,
            generatedReceipt = tx,
            successMessage = "CIF $cif & Rekening $accountNumber berhasil dibuka!"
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
    ): LedgerMutationResult {
        val source = state.customers.find { it.accountNumber == accountNumber }
            ?: throw IllegalStateException("Rekening sumber tidak ditemukan.")
        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-INBI-${state.nextTxSeq}"

        val tx = BankTransaction(
            refNo = refNo,
            timestamp = now,
            type = TellerTxType.SETOR_TUNAI,
            accountNumber = source.accountNumber,
            customerName = source.fullName,
            amount = amount,
            description = description,
            processedBy = operatorLabel
        )

        val jSeq = state.journalEntries.size
        val newJournals = listOf(
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 1),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = "1101",
                accountName = "Kas Teller KC Tangerang",
                description = "Penerimaan setor tunai a.n. ${source.fullName} (${source.accountNumber})",
                debit = amount,
                credit = 0L,
                createdBy = operatorLabel
            ),
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 2),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = source.product.coaCode,
                accountName = source.product.coaName,
                description = "Penambahan saldo ${source.product.akad} a.n. ${source.fullName}",
                debit = 0L,
                credit = amount,
                createdBy = operatorLabel
            )
        )

        val updatedCustomers = state.customers.map {
            if (it.accountNumber == source.accountNumber) it.copy(balance = it.balance + amount) else it
        }
        val next = state.copy(
            customers = updatedCustomers,
            transactions = listOf(tx) + state.transactions,
            journalEntries = newJournals + state.journalEntries,
            nextTxSeq = state.nextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return LedgerMutationResult(
            nextState = next,
            generatedReceipt = tx,
            successMessage = "Setor tunai ${BankFormatters.formatRupiah(amount)} berhasil divalidasi!"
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
        bosmAuthorized: Boolean,
        bosmAuthorizer: String?
    ): LedgerMutationResult {
        val source = state.customers.find { it.accountNumber == accountNumber }
            ?: throw IllegalStateException("Rekening nasabah tidak ditemukan.")
        require(amount <= source.balance) {
            "Saldo tidak mencukupi. Saldo tersedia: ${BankFormatters.formatRupiah(source.balance)}."
        }
        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-INBI-${state.nextTxSeq}"

        val tx = BankTransaction(
            refNo = refNo,
            timestamp = now,
            type = TellerTxType.TARIK_TUNAI,
            accountNumber = source.accountNumber,
            customerName = source.fullName,
            amount = amount,
            description = description,
            processedBy = operatorLabel,
            bosmAuthorized = bosmAuthorized,
            bosmAuthorizer = bosmAuthorizer
        )

        val jSeq = state.journalEntries.size
        val authTag = if (bosmAuthorized) " [Otorisasi BOSM]" else ""
        val newJournals = listOf(
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 1),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = source.product.coaCode,
                accountName = source.product.coaName,
                description = "Penarikan tunai ${source.product.akad} a.n. ${source.fullName}$authTag",
                debit = amount,
                credit = 0L,
                createdBy = operatorLabel
            ),
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 2),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = "1101",
                accountName = "Kas Teller KC Tangerang",
                description = "Pengeluaran kas tarik tunai (${source.accountNumber})$authTag",
                debit = 0L,
                credit = amount,
                createdBy = operatorLabel
            )
        )

        val updatedCustomers = state.customers.map {
            if (it.accountNumber == source.accountNumber) it.copy(balance = it.balance - amount) else it
        }
        val next = state.copy(
            customers = updatedCustomers,
            transactions = listOf(tx) + state.transactions,
            journalEntries = newJournals + state.journalEntries,
            nextTxSeq = state.nextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return LedgerMutationResult(
            nextState = next,
            generatedReceipt = tx,
            successMessage = "Tarik tunai ${BankFormatters.formatRupiah(amount)} berhasil!"
        )
    }

    fun executePemindahbukuan(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        sourceAccountNumber: String,
        targetAccountNumber: String,
        amount: Long,
        description: String
    ): LedgerMutationResult {
        val source = state.customers.find { it.accountNumber == sourceAccountNumber }
            ?: throw IllegalStateException("Rekening asal tidak ditemukan.")
        val target = state.customers.find { it.accountNumber == targetAccountNumber }
            ?: throw IllegalStateException("Rekening tujuan tidak ditemukan.")
        require(source.balance >= amount) {
            "Saldo rekening pengirim tidak mencukupi (${BankFormatters.formatRupiah(source.balance)})."
        }

        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-INBI-${state.nextTxSeq}"

        val tx = BankTransaction(
            refNo = refNo,
            timestamp = now,
            type = TellerTxType.PEMINDAHBUKUAN,
            accountNumber = source.accountNumber,
            customerName = source.fullName,
            targetAccountNumber = target.accountNumber,
            targetCustomerName = target.fullName,
            amount = amount,
            description = description,
            processedBy = operatorLabel
        )

        val jSeq = state.journalEntries.size
        val newJournals = listOf(
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 1),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = source.product.coaCode,
                accountName = source.product.coaName,
                description = "Debet pemindahbukuan dari ${source.fullName} (${source.accountNumber})",
                debit = amount,
                credit = 0L,
                createdBy = operatorLabel
            ),
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 2),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = target.product.coaCode,
                accountName = target.product.coaName,
                description = "Kredit pemindahbukuan ke ${target.fullName} (${target.accountNumber})",
                debit = 0L,
                credit = amount,
                createdBy = operatorLabel
            )
        )

        val updatedCustomers = state.customers.map {
            when (it.accountNumber) {
                source.accountNumber -> it.copy(balance = it.balance - amount)
                target.accountNumber -> it.copy(balance = it.balance + amount)
                else -> it
            }
        }
        val next = state.copy(
            customers = updatedCustomers,
            transactions = listOf(tx) + state.transactions,
            journalEntries = newJournals + state.journalEntries,
            nextTxSeq = state.nextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return LedgerMutationResult(
            nextState = next,
            generatedReceipt = tx,
            successMessage = "Pemindahbukuan ke ${target.fullName} berhasil!"
        )
    }

    fun executeMurabahahDisbursement(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        accountNumber: String,
        product: FinancingProduct,
        purpose: String,
        costPrice: Long,
        bankMargin: Long,
        tenorMonths: Int,
        bosmAuthorizer: String
    ): LedgerMutationResult {
        val customer = state.customers.find { it.accountNumber == accountNumber }
            ?: throw IllegalStateException("Nasabah pemohon tidak ditemukan.")
        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-INBI-${state.nextTxSeq}"
        val contractNo = "MRB-2026-%04d".format(state.nextContractSeq)
        val sellingPrice = costPrice + bankMargin
        val monthlyInstallment = sellingPrice / tenorMonths

        val financing = MurabahahFinancing(
            contractNo = contractNo,
            cif = customer.cif,
            accountNumber = customer.accountNumber,
            customerName = customer.fullName,
            product = product,
            purpose = purpose,
            costPrice = costPrice,
            bankMargin = bankMargin,
            sellingPrice = sellingPrice,
            tenorMonths = tenorMonths,
            monthlyInstallment = monthlyInstallment,
            paidInstallments = 0,
            remainingReceivable = sellingPrice,
            disbursedAt = now,
            disbursedBy = operatorLabel,
            bosmAuthorized = true
        )

        val tx = BankTransaction(
            refNo = refNo,
            timestamp = now,
            type = TellerTxType.PENCAIRAN_MURABAHAH,
            accountNumber = customer.accountNumber,
            customerName = customer.fullName,
            amount = costPrice,
            description = "Pencairan ${product.productName} ($contractNo) - $purpose",
            processedBy = operatorLabel,
            bosmAuthorized = true,
            bosmAuthorizer = bosmAuthorizer
        )

        val jSeq = state.journalEntries.size
        val newJournals = buildList {
            if (product.usesDeferredMargin) {
                add(
                    JournalEntry(
                        id = "JRN-%04d".format(jSeq + 1),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.PEMBIAYAAN,
                        accountCode = product.coaAssetCode,
                        accountName = product.coaAssetName,
                        description = "Pengakuan ${product.coaAssetName} $contractNo a.n. ${customer.fullName}",
                        debit = sellingPrice,
                        credit = 0L,
                        createdBy = operatorLabel
                    )
                )
                add(
                    JournalEntry(
                        id = "JRN-%04d".format(jSeq + 2),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.PEMBIAYAAN,
                        accountCode = "1102",
                        accountName = "Kas / Persediaan Aset Syariah",
                        description = "Realisasi Harga Pokok / Modal ${product.akad} $contractNo",
                        debit = 0L,
                        credit = costPrice,
                        createdBy = operatorLabel
                    )
                )
                if (bankMargin > 0L) {
                    add(
                        JournalEntry(
                            id = "JRN-%04d".format(jSeq + 3),
                            refNo = refNo,
                            timestamp = now,
                            module = JournalModule.PEMBIAYAAN,
                            accountCode = "1302",
                            accountName = "Margin Murabahah / Ijarah Tangguhan",
                            description = "Pengakuan margin/ujrah tangguhan $contractNo",
                            debit = 0L,
                            credit = bankMargin,
                            createdBy = operatorLabel
                        )
                    )
                }
            } else {
                add(
                    JournalEntry(
                        id = "JRN-%04d".format(jSeq + 1),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.PEMBIAYAAN,
                        accountCode = product.coaAssetCode,
                        accountName = product.coaAssetName,
                        description = "Penyaluran dana ${product.akad} $contractNo a.n. ${customer.fullName}",
                        debit = sellingPrice,
                        credit = 0L,
                        createdBy = operatorLabel
                    )
                )
                add(
                    JournalEntry(
                        id = "JRN-%04d".format(jSeq + 2),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.PEMBIAYAAN,
                        accountCode = "1102",
                        accountName = "Kas / Dana Pembiayaan Syariah",
                        description = "Pencairan modal pokok ${product.akad} $contractNo",
                        debit = 0L,
                        credit = sellingPrice,
                        createdBy = operatorLabel
                    )
                )
            }
        }

        val next = state.copy(
            financings = listOf(financing) + state.financings,
            transactions = listOf(tx) + state.transactions,
            journalEntries = newJournals + state.journalEntries,
            nextTxSeq = state.nextTxSeq + 1,
            nextContractSeq = state.nextContractSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return LedgerMutationResult(
            nextState = next,
            generatedReceipt = tx,
            successMessage = "Akad ${product.akad} ($contractNo) berhasil dicairkan!"
        )
    }

    fun executePayInstallment(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        contractNo: String,
        deductFromAccount: Boolean
    ): LedgerMutationResult {
        val contract = state.financings.find { it.contractNo == contractNo }
            ?: throw IllegalStateException("Kontrak pembiayaan tidak ditemukan.")
        require(!contract.isPaidOff) { "Pembiayaan ini sudah lunas." }

        val nextInstallmentNum = contract.paidInstallments + 1
        val isFinalInstallment = nextInstallmentNum >= contract.tenorMonths
        val installmentAmount = if (isFinalInstallment) {
            contract.remainingReceivable
        } else {
            minOf(contract.monthlyInstallment, contract.remainingReceivable)
        }

        val customer = state.customers.find { it.accountNumber == contract.accountNumber }
        if (deductFromAccount) {
            val cust = customer ?: throw IllegalStateException("Rekening tabungan nasabah tidak ditemukan.")
            require(cust.balance >= installmentAmount) {
                "Saldo rekening ${cust.accountNumber} (${BankFormatters.formatRupiah(cust.balance)}) tidak cukup untuk autodebet ${BankFormatters.formatRupiah(installmentAmount)}."
            }
        }

        val baseMarginPerMonth = contract.bankMargin / contract.tenorMonths
        val marginPortion = if (!contract.product.usesDeferredMargin) {
            0L
        } else if (isFinalInstallment) {
            (contract.bankMargin - (baseMarginPerMonth * (contract.tenorMonths - 1))).coerceAtLeast(0L)
        } else {
            baseMarginPerMonth
        }

        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-INBI-${state.nextTxSeq}"
        val paymentSourceCode = if (deductFromAccount && customer != null) customer.product.coaCode else "1101"
        val paymentSourceName = if (deductFromAccount && customer != null) {
            "${customer.product.coaName} (Autodebet)"
        } else {
            "Kas Teller KC Tangerang"
        }

        val tx = BankTransaction(
            refNo = refNo,
            timestamp = now,
            type = TellerTxType.BAYAR_ANGSURAN,
            accountNumber = contract.accountNumber,
            customerName = contract.customerName,
            amount = installmentAmount,
            description = "Angsuran ke-$nextInstallmentNum/${contract.tenorMonths} Akad $contractNo (${if (deductFromAccount) "Autodebet Rekening" else "Tunai"})",
            processedBy = operatorLabel
        )

        val jSeq = state.journalEntries.size
        val newJournals = buildList {
            add(
                JournalEntry(
                    id = "JRN-%04d".format(jSeq + 1),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = paymentSourceCode,
                    accountName = paymentSourceName,
                    description = "Penerimaan angsuran ke-$nextInstallmentNum $contractNo a.n. ${contract.customerName}",
                    debit = installmentAmount,
                    credit = 0L,
                    createdBy = operatorLabel
                )
            )
            add(
                JournalEntry(
                    id = "JRN-%04d".format(jSeq + 2),
                    refNo = refNo,
                    timestamp = now,
                    module = JournalModule.PEMBIAYAAN,
                    accountCode = contract.product.coaAssetCode,
                    accountName = contract.product.coaAssetName,
                    description = "Pengurangan ${contract.product.coaAssetName} angsuran ke-$nextInstallmentNum $contractNo",
                    debit = 0L,
                    credit = installmentAmount,
                    createdBy = operatorLabel
                )
            )
            if (marginPortion > 0L) {
                add(
                    JournalEntry(
                        id = "JRN-%04d".format(jSeq + 3),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.PEMBIAYAAN,
                        accountCode = "1302",
                        accountName = "Margin Murabahah / Ijarah Tangguhan",
                        description = "Amortisasi margin/ujrah (PSAK Syariah) angsuran ke-$nextInstallmentNum",
                        debit = marginPortion,
                        credit = 0L,
                        createdBy = operatorLabel
                    )
                )
                add(
                    JournalEntry(
                        id = "JRN-%04d".format(jSeq + 4),
                        refNo = refNo,
                        timestamp = now,
                        module = JournalModule.PEMBIAYAAN,
                        accountCode = "4101",
                        accountName = "Pendapatan Margin / Ujrah Syariah",
                        description = "Pengakuan pendapatan margin syariah angsuran ke-$nextInstallmentNum",
                        debit = 0L,
                        credit = marginPortion,
                        createdBy = operatorLabel
                    )
                )
            }
        }

        val updatedCustomers = if (deductFromAccount) {
            state.customers.map {
                if (it.accountNumber == contract.accountNumber) {
                    it.copy(balance = it.balance - installmentAmount)
                } else it
            }
        } else state.customers

        val updatedFinancings = state.financings.map {
            if (it.contractNo == contractNo) {
                it.copy(
                    paidInstallments = nextInstallmentNum,
                    remainingReceivable = (it.remainingReceivable - installmentAmount).coerceAtLeast(0L)
                )
            } else it
        }

        val next = state.copy(
            customers = updatedCustomers,
            financings = updatedFinancings,
            transactions = listOf(tx) + state.transactions,
            journalEntries = newJournals + state.journalEntries,
            nextTxSeq = state.nextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return LedgerMutationResult(
            nextState = next,
            generatedReceipt = tx,
            successMessage = "Angsuran ke-$nextInstallmentNum $contractNo berhasil dibayarkan!"
        )
    }

    fun executeZiswafDonation(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        accountNumber: String,
        amount: Long,
        description: String
    ): LedgerMutationResult {
        val source = state.customers.find { it.accountNumber == accountNumber }
            ?: throw IllegalStateException("Rekening nasabah tidak ditemukan.")
        require(source.balance >= amount) {
            "Saldo rekening ${source.accountNumber} tidak mencukupi untuk ZISWAF."
        }
        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-INBI-${state.nextTxSeq}"

        val tx = BankTransaction(
            refNo = refNo,
            timestamp = now,
            type = TellerTxType.ZISWAF_ZAKAT,
            accountNumber = source.accountNumber,
            customerName = source.fullName,
            amount = amount,
            description = description.ifBlank { "Penyaluran Zakat / Infaq / Wakaf via BSI Maslahat" },
            processedBy = operatorLabel
        )

        val jSeq = state.journalEntries.size
        val newJournals = listOf(
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 1),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = source.product.coaCode,
                accountName = source.product.coaName,
                description = "Debet rekening untuk ZISWAF a.n. ${source.fullName}",
                debit = amount,
                credit = 0L,
                createdBy = operatorLabel
            ),
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 2),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = "2190",
                accountName = "Dana Kebajikan / ZISWAF Titipan (PSAK 109)",
                description = "Penerimaan titipan ZISWAF dari ${source.fullName}",
                debit = 0L,
                credit = amount,
                createdBy = operatorLabel
            )
        )

        val updatedCustomers = state.customers.map {
            if (it.accountNumber == source.accountNumber) it.copy(balance = it.balance - amount) else it
        }
        val next = state.copy(
            customers = updatedCustomers,
            transactions = listOf(tx) + state.transactions,
            journalEntries = newJournals + state.journalEntries,
            nextTxSeq = state.nextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return LedgerMutationResult(
            nextState = next,
            generatedReceipt = tx,
            successMessage = "Penyaluran ZISWAF ${BankFormatters.formatRupiah(amount)} berhasil dicatat!"
        )
    }

    fun executeDistributeBagiHasil(
        state: ClassLedgerState,
        operatorLabel: String,
        operatorEmail: String,
        operatorRole: String,
        accountNumber: String,
        grossYieldPool: Long
    ): LedgerMutationResult {
        val customer = state.customers.find { it.accountNumber == accountNumber }
            ?: throw IllegalStateException("Rekening nasabah syariah tidak ditemukan.")
        require(customer.product.supportsNisbah) {
            "Distribusi bagi hasil hanya untuk produk Akad Mudharabah (Easy Mudharabah / Deposito Mudharabah)."
        }
        val customerShare = ((grossYieldPool * customer.nisbahCustomer) / 100L).coerceAtLeast(1_000L)
        val now = BankFormatters.nowTimestamp()
        val refNo = "TRX-INBI-${state.nextTxSeq}"

        val tx = BankTransaction(
            refNo = refNo,
            timestamp = now,
            type = TellerTxType.DISTRIBUSI_BAGI_HASIL,
            accountNumber = customer.accountNumber,
            customerName = customer.fullName,
            amount = customerShare,
            description = "Distribusi Bagi Hasil Mudharabah (Nisbah ${customer.nisbahCustomer}:${customer.nisbahBank}) dari pool ${BankFormatters.formatRupiah(grossYieldPool)}",
            processedBy = operatorLabel
        )

        val jSeq = state.journalEntries.size
        val newJournals = listOf(
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 1),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = "4190",
                accountName = "Hak Pihak Ketiga Atas Bagi Hasil (PSAK 105)",
                description = "Distribusi bagi hasil Mudharabah ${customer.nisbahCustomer}% untuk ${customer.fullName}",
                debit = customerShare,
                credit = 0L,
                createdBy = operatorLabel
            ),
            JournalEntry(
                id = "JRN-%04d".format(jSeq + 2),
                refNo = refNo,
                timestamp = now,
                module = JournalModule.TELLER,
                accountCode = customer.product.coaCode,
                accountName = customer.product.coaName,
                description = "Penambahan saldo bagi hasil ke ${customer.accountNumber}",
                debit = 0L,
                credit = customerShare,
                createdBy = operatorLabel
            )
        )

        val updatedCustomers = state.customers.map {
            if (it.accountNumber == customer.accountNumber) it.copy(balance = it.balance + customerShare) else it
        }
        val next = state.copy(
            customers = updatedCustomers,
            transactions = listOf(tx) + state.transactions,
            journalEntries = newJournals + state.journalEntries,
            nextTxSeq = state.nextTxSeq + 1,
            lastUpdatedByEmail = operatorEmail,
            lastUpdatedByRole = operatorRole
        )
        return LedgerMutationResult(
            nextState = next,
            generatedReceipt = tx,
            successMessage = "Bagi hasil Mudharabah ${BankFormatters.formatRupiah(customerShare)} berhasil dikreditkan!"
        )
    }

    fun approveRemoteBosmRequest(
        state: ClassLedgerState,
        requestId: String,
        approverLabel: String,
        approverEmail: String,
        approverRole: String
    ): LedgerMutationResult {
        val req = state.bosmRequests.find { it.requestId == requestId && it.status == "PENDING" }
            ?: throw IllegalStateException("Permintaan otorisasi sudah diproses atau tidak ditemukan.")

        when (req.actionType) {
            "TARIK_TUNAI" -> {
                val applied = executeTarikTunai(
                    state = state,
                    operatorLabel = req.requestedByName.ifBlank { req.requestedByEmail },
                    operatorEmail = approverEmail,
                    operatorRole = approverRole,
                    accountNumber = req.accountNumber,
                    amount = req.amount,
                    description = req.description.ifBlank { "Tarik Tunai (Otorisasi BOSM Online)" },
                    bosmAuthorized = true,
                    bosmAuthorizer = approverLabel
                )
                val updatedReqs = applied.nextState.bosmRequests.map {
                    if (it.requestId == requestId) it.copy(status = "APPROVED", reviewedBy = approverLabel) else it
                }.take(60)
                return applied.copy(
                    nextState = applied.nextState.copy(bosmRequests = updatedReqs),
                    successMessage = "Otorisasi BOSM Syariah disetujui oleh $approverLabel!"
                )
            }
            "PENCAIRAN_MURABAHAH" -> {
                val prod = FinancingProduct.entries.firstOrNull { it.name == req.financingProduct }
                    ?: FinancingProduct.MITRAGUNA_BERKAH
                val applied = executeMurabahahDisbursement(
                    state = state,
                    operatorLabel = req.requestedByName.ifBlank { req.requestedByEmail },
                    operatorEmail = approverEmail,
                    operatorRole = approverRole,
                    accountNumber = req.accountNumber,
                    product = prod,
                    purpose = req.purpose,
                    costPrice = req.costPrice,
                    bankMargin = req.bankMargin,
                    tenorMonths = req.tenorMonths,
                    bosmAuthorizer = approverLabel
                )
                val updatedReqs = applied.nextState.bosmRequests.map {
                    if (it.requestId == requestId) it.copy(status = "APPROVED", reviewedBy = approverLabel) else it
                }.take(60)
                return applied.copy(
                    nextState = applied.nextState.copy(bosmRequests = updatedReqs),
                    successMessage = "Otorisasi Pembiayaan Syariah disetujui oleh $approverLabel!"
                )
            }
            "CONV_TARIK_TUNAI" -> {
                val applied = ConvCoreBankingEngine.executeTarikTunai(
                    state = state,
                    operatorLabel = req.requestedByName.ifBlank { req.requestedByEmail },
                    operatorEmail = approverEmail,
                    operatorRole = approverRole,
                    accountNumber = req.accountNumber,
                    amount = req.amount,
                    description = req.description.ifBlank { "Tarik Tunai Konvensional (ACC Supervisor)" },
                    supervisorAuthorized = true,
                    supervisorAuthorizer = approverLabel
                )
                val updatedReqs = applied.nextState.bosmRequests.map {
                    if (it.requestId == requestId) it.copy(status = "APPROVED", reviewedBy = approverLabel) else it
                }.take(60)
                return LedgerMutationResult(
                    nextState = applied.nextState.copy(bosmRequests = updatedReqs),
                    successMessage = "Otorisasi Tarik Tunai Konvensional disetujui oleh $approverLabel!"
                )
            }
            "PENCAIRAN_KREDIT" -> {
                val prod = com.example.model.ConvCreditProduct.entries.firstOrNull { it.name == req.financingProduct }
                    ?: com.example.model.ConvCreditProduct.KMK
                val applied = ConvCoreBankingEngine.executeCreditDisbursement(
                    state = state,
                    operatorLabel = req.requestedByName.ifBlank { req.requestedByEmail },
                    operatorEmail = approverEmail,
                    operatorRole = approverRole,
                    accountNumber = req.accountNumber,
                    product = prod,
                    purpose = req.purpose,
                    principalAmount = req.costPrice,
                    annualInterestRatePct = req.annualRatePct,
                    tenorMonths = req.tenorMonths,
                    supervisorAuthorizer = approverLabel
                )
                val updatedReqs = applied.nextState.bosmRequests.map {
                    if (it.requestId == requestId) it.copy(status = "APPROVED", reviewedBy = approverLabel) else it
                }.take(60)
                return LedgerMutationResult(
                    nextState = applied.nextState.copy(bosmRequests = updatedReqs),
                    successMessage = "Otorisasi Kredit Konvensional disetujui oleh $approverLabel!"
                )
            }
            else -> throw IllegalStateException("Tipe otorisasi tidak dikenali.")
        }
    }
}
