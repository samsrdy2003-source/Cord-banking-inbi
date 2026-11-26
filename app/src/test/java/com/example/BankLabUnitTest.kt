package com.example

import com.example.data.BankLabRepository
import com.example.model.BOSM_AUTHORIZATION_PASSWORD
import com.example.model.BankFormatters
import com.example.model.ClassSecurityHelper
import com.example.model.ConvCreditProduct
import com.example.model.ConvSavingsProduct
import com.example.model.DEFAULT_SYARIAH_REGULATIONS
import com.example.model.DEMO_ACCOUNTS
import com.example.model.RegulationCategory
import com.example.model.RemoteBosmRequest
import com.example.model.SavingsProduct
import com.example.model.TELLER_BOSM_THRESHOLD
import com.example.ui.ConvCoreBankingEngine
import com.example.ui.CoreBankingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankLabUnitTest {

    @Test
    fun `initial Syariah and Konvensional seeds are separated and balanced`() {
        val seed = BankLabRepository.createInitialSeed()
        val convSeed = BankLabRepository.createInitialConvSeed()

        assertEquals(2, seed.customers.size)
        assertTrue(seed.customers.any { it.accountNumber == "7100123456" && it.fullName == "Siti Aminah" })
        assertTrue(seed.customers.any { it.accountNumber == "7100654321" && it.fullName == "Muhammad Rizky" })
        assertEquals(seed.journalEntries.sumOf { it.debit }, seed.journalEntries.sumOf { it.credit })

        assertEquals(2, convSeed.customers.size)
        assertTrue(convSeed.customers.any { it.accountNumber == "1100123456" })
        assertEquals(convSeed.journals.sumOf { it.debit }, convSeed.journals.sumOf { it.credit })
    }

    @Test
    fun `demo accounts and BOSM threshold match BSI lab SOP`() {
        assertEquals(5, DEMO_ACCOUNTS.size)
        val usernames = DEMO_ACCOUNTS.map { it.username }.toSet()
        assertEquals(setOf("cs_inbi", "teller_inbi", "ao_inbi", "spv_inbi", "dosen_pbs"), usernames)
        DEMO_ACCOUNTS.forEach { account ->
            val salt = ClassSecurityHelper.generateSalt()
            val hash = ClassSecurityHelper.hashPassword(salt, account.password)
            assertTrue(ClassSecurityHelper.verifyPassword(salt, account.password, hash))
            assertFalse(ClassSecurityHelper.verifyPassword(salt, "wrong_pass", hash))
        }
        assertTrue(com.example.model.INBI_HEADER_TEXT.contains("INSTITUT BINAMADANI INDONESIA (INBI)"))
        assertEquals("spv2026", BOSM_AUTHORIZATION_PASSWORD)
        assertEquals(5_000_000L, TELLER_BOSM_THRESHOLD)
    }

    @Test
    fun `student email validation and salted password hash verification work`() {
        assertTrue(ClassSecurityHelper.isValidEmail("mahasiswa1@mhs.inbi.ac.id"))
        assertFalse(ClassSecurityHelper.isValidEmail("invalid-email"))

        val salt = ClassSecurityHelper.generateSalt()
        val hash = ClassSecurityHelper.hashPassword(salt, "syariah2026")
        assertTrue(ClassSecurityHelper.verifyPassword(salt, "syariah2026", hash))
        assertFalse(ClassSecurityHelper.verifyPassword(salt, "salah", hash))
    }

    @Test
    fun `class invite token round-trips without exposing raw password`() {
        val config = ClassSecurityHelper.buildConfig(
            classCode = "inbi-pbs-4a",
            sessionTitle = "Praktikum \"Murabahah\" Kelas 4A",
            lecturerName = "Dr. Ahmad Fauzi, M.E.Sy",
            rawPassword = "kelas4a2026"
        )

        assertEquals("INBI-PBS-4A", config.classCode)
        assertTrue(config.inviteToken.startsWith("INBI1."))
        assertFalse(config.inviteToken.contains("kelas4a2026"))

        val decoded = ClassSecurityHelper.decodeInviteToken(config.inviteToken)
        assertNotNull(decoded)
        assertTrue(ClassSecurityHelper.verifyPassword(decoded!!.passwordSalt, "kelas4a2026", decoded.passwordHash))
    }

    @Test
    fun `terbilang formats Indonesian Rupiah accurately`() {
        assertEquals("Lima Juta Rupiah", BankFormatters.terbilang(5_000_000L))
        assertEquals("Dua Belas Juta Lima Ratus Ribu Rupiah", BankFormatters.terbilang(12_500_000L))
    }

    @Test
    fun `CoreBankingEngine Syariah operations keep balanced PSAK journals`() {
        val seed = BankLabRepository.createInitialSeed()
        val convSeed = BankLabRepository.createInitialConvSeed()
        var ledger = com.example.model.ClassLedgerState(
            classId = "INBI-PBS-2026",
            classOwnerId = "dosen-uid",
            customers = seed.customers,
            transactions = seed.transactions,
            financings = seed.financings,
            journalEntries = seed.journalEntries,
            nextCifSeq = seed.nextCifSeq,
            nextAccountSeq = seed.nextAccountSeq,
            nextTxSeq = seed.nextTxSeq,
            nextContractSeq = seed.nextContractSeq,
            convCustomers = convSeed.customers,
            convTransactions = convSeed.transactions,
            convCredits = convSeed.credits,
            convJournals = convSeed.journals
        )

        ledger = CoreBankingEngine.openCustomerAccount(
            state = ledger,
            operatorLabel = "Aulia (CS)",
            operatorEmail = "cs@inbi.ac.id",
            operatorRole = "CS",
            fullName = "Ahmad Zaki",
            nik = "3671051234567890",
            phone = "081234567890",
            email = "zaki@mhs.inbi.ac.id",
            address = "Tangerang",
            occupation = "Mahasiswa",
            product = SavingsProduct.EASY_MUDHARABAH,
            nisbahCustomer = 65,
            initialDeposit = 2_000_000L
        ).nextState

        ledger = CoreBankingEngine.executeZiswafDonation(
            state = ledger,
            operatorLabel = "Fajar (TLR)",
            operatorEmail = "teller@inbi.ac.id",
            operatorRole = "TLR",
            accountNumber = "7100123456",
            amount = 250_000L,
            description = "Zakat Maal"
        ).nextState

        ledger = CoreBankingEngine.executeDistributeBagiHasil(
            state = ledger,
            operatorLabel = "Fajar (TLR)",
            operatorEmail = "teller@inbi.ac.id",
            operatorRole = "TLR",
            accountNumber = "7100654321",
            grossYieldPool = 1_000_000L
        ).nextState

        val pendingReq = RemoteBosmRequest(
            requestId = "BOSM-TEST-1",
            actionType = "TARIK_TUNAI",
            requestedByName = "Fajar (TLR)",
            requestedByEmail = "teller@inbi.ac.id",
            summary = "Tarik Tunai 6 Jt",
            amount = 6_000_000L,
            status = "PENDING",
            accountNumber = "7100123456",
            customerName = "Siti Aminah",
            description = "Tarik Tunai BOSM"
        )
        ledger = ledger.copy(bosmRequests = listOf(pendingReq))
        ledger = CoreBankingEngine.approveRemoteBosmRequest(
            state = ledger,
            requestId = "BOSM-TEST-1",
            approverLabel = "Hendra (BOSM)",
            approverEmail = "spv@inbi.ac.id",
            approverRole = "BOSM"
        ).nextState

        assertEquals(ledger.journalEntries.sumOf { it.debit }, ledger.journalEntries.sumOf { it.credit })
        // Konvensional untouched by Syariah mutations
        assertEquals(2, ledger.convCustomers.size)
    }

    @Test
    fun `ConvCoreBankingEngine operations maintain balanced SAK journals separately`() {
        val convSeed = BankLabRepository.createInitialConvSeed()
        var ledger = com.example.model.ClassLedgerState(
            classId = "INBI-PBS-2026",
            classOwnerId = "dosen-uid",
            convCustomers = convSeed.customers,
            convTransactions = convSeed.transactions,
            convCredits = convSeed.credits,
            convJournals = convSeed.journals,
            convNextCifSeq = convSeed.nextCifSeq,
            convNextAccountSeq = convSeed.nextAccountSeq,
            convNextTxSeq = convSeed.nextTxSeq,
            convNextContractSeq = convSeed.nextContractSeq
        )

        ledger = ConvCoreBankingEngine.openConvCustomerAccount(
            state = ledger,
            operatorLabel = "CS Konv",
            operatorEmail = "cs@inbi.ac.id",
            operatorRole = "CS",
            fullName = "Dewi Lestari",
            nik = "3671059988776655",
            phone = "081299887766",
            email = "dewi@mhs.inbi.ac.id",
            address = "Tangerang",
            occupation = "Karyawan",
            product = ConvSavingsProduct.DEPOSITO_KONVENSIONAL,
            annualInterestRatePct = 5.0,
            initialDeposit = 10_000_000L
        ).nextState
        assertEquals(3, ledger.convCustomers.size)

        ledger = ConvCoreBankingEngine.executeTransferKliring(
            state = ledger,
            operatorLabel = "Teller Konv",
            operatorEmail = "teller@inbi.ac.id",
            operatorRole = "TLR",
            sourceAccountNumber = "1100123456",
            targetAccountNumber = "1100654321",
            amount = 1_000_000L,
            adminFee = 2_500L,
            description = "BI-FAST"
        ).nextState

        ledger = ConvCoreBankingEngine.executePostMonthlyInterest(
            state = ledger,
            operatorLabel = "Teller Konv",
            operatorEmail = "teller@inbi.ac.id",
            operatorRole = "TLR",
            accountNumber = "1100123456"
        ).nextState

        ledger = ConvCoreBankingEngine.executeCreditDisbursement(
            state = ledger,
            operatorLabel = "AO Konv",
            operatorEmail = "ao@inbi.ac.id",
            operatorRole = "AO",
            accountNumber = "1100123456",
            product = ConvCreditProduct.KMK,
            purpose = "Modal Kerja UMKM",
            principalAmount = 12_000_000L,
            annualInterestRatePct = 12.0,
            tenorMonths = 12,
            supervisorAuthorizer = "Kepala Cabang"
        ).nextState

        val contractNo = ledger.convCredits.first().contractNo
        ledger = ConvCoreBankingEngine.executePayCreditInstallment(
            state = ledger,
            operatorLabel = "AO Konv",
            operatorEmail = "ao@inbi.ac.id",
            operatorRole = "AO",
            contractNo = contractNo,
            deductFromAccount = false
        ).nextState

        assertTrue(ledger.convJournals.sumOf { it.debit } > 0L)
        assertEquals(ledger.convJournals.sumOf { it.debit }, ledger.convJournals.sumOf { it.credit })
    }

    @Test
    fun `Syariah regulation knowledge base seeds and search filtering work accurately`() {
        assertEquals(8, DEFAULT_SYARIAH_REGULATIONS.size)
        assertTrue(DEFAULT_SYARIAH_REGULATIONS.all { it.regId.isNotBlank() && it.code.isNotBlank() && it.title.isNotBlank() })

        val psakOnly = DEFAULT_SYARIAH_REGULATIONS.filter {
            it.matchesSearch("", RegulationCategory.PSAK_SYARIAH)
        }
        assertEquals(5, psakOnly.size)

        val murabahahResults = DEFAULT_SYARIAH_REGULATIONS.filter {
            it.matchesSearch("murabahah", RegulationCategory.SEMUA)
        }
        assertTrue(murabahahResults.any { it.code == "PSAK 102" })

        val bosmResults = DEFAULT_SYARIAH_REGULATIONS.filter {
            it.matchesSearch("5000000", RegulationCategory.SOP_OJK)
        }
        assertEquals(1, bosmResults.size)
        assertEquals("SOP BSI & POJK", bosmResults.first().code)

        val noMatch = DEFAULT_SYARIAH_REGULATIONS.filter {
            it.matchesSearch("tidak_ada_kueri_xyz", RegulationCategory.SEMUA)
        }
        assertTrue(noMatch.isEmpty())
    }
}
