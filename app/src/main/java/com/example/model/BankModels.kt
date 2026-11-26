package com.example.model

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val INBI_HEADER_TEXT =
    "LABORATORIUM MINI BANK SYARIAH — PRODI S1 PERBANKAN SYARIAH, INSTITUT BINAMADANI INDONESIA (INBI) — KC TANGERANG"

const val BOSM_AUTHORIZATION_PASSWORD = "spv2026"
const val TELLER_BOSM_THRESHOLD = 5_000_000L

const val SHARED_APP_URL =
    "https://ais-pre-j64riot64as6a4mrqo7wln-902308588859.asia-northeast1.run.app"
const val DEFAULT_CLASS_CODE = "INBI-PBS-2026"
const val DEFAULT_CLASS_PASSWORD = "inbi2026"

enum class DemoRole(val label: String, val badge: String) {
    CS("Customer Service", "CS"),
    TELLER("Teller Operasional", "TLR"),
    AO("Account Officer", "AO"),
    SUPERVISOR("Supervisor (BOSM)", "BOSM"),
    DOSEN("Dosen Pengampu / Back Office", "DOSEN")
}

data class DemoAccount(
    val username: String,
    val password: String,
    val displayName: String,
    val role: DemoRole,
    val unit: String,
    val isStudentAccount: Boolean = false
)

val DEMO_ACCOUNTS = listOf(
    DemoAccount(
        username = "cs_inbi",
        password = "inbi123",
        displayName = "Aulia Rahmawati (CS)",
        role = DemoRole.CS,
        unit = "Layanan Nasabah & CIF"
    ),
    DemoAccount(
        username = "teller_inbi",
        password = "inbi123",
        displayName = "Fajar Pratama (Teller)",
        role = DemoRole.TELLER,
        unit = "Loket Kas & Validasi"
    ),
    DemoAccount(
        username = "ao_inbi",
        password = "inbi123",
        displayName = "Nadia Kusuma (AO)",
        role = DemoRole.AO,
        unit = "Pembiayaan Murabahah"
    ),
    DemoAccount(
        username = "spv_inbi",
        password = "spv2026",
        displayName = "Hendra Wijaya (BOSM)",
        role = DemoRole.SUPERVISOR,
        unit = "Branch Operations & Service Mgr"
    ),
    DemoAccount(
        username = "dosen_pbs",
        password = "admininbi",
        displayName = "Dr. Ahmad Fauzi, M.E.Sy",
        role = DemoRole.DOSEN,
        unit = "Dosen Pengampu & Audit PSAK"
    )
)

data class ClassAccessConfig(
    val classCode: String,
    val sessionTitle: String,
    val lecturerName: String,
    val passwordSalt: String,
    val passwordHash: String,
    val updatedAt: String,
    val inviteToken: String,
    val isDefaultPassword: Boolean = true
)

data class StudentSessionLog(
    val email: String,
    val role: DemoRole,
    val classCode: String,
    val loggedInAt: String
)

object ClassSecurityHelper {
    private const val TOKEN_PREFIX = "INBI1."
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private const val B64_URL_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(salt: String, rawPassword: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$rawPassword".toByteArray(StandardCharsets.UTF_8)
        return md.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(salt: String, rawPassword: String, expectedHash: String): Boolean {
        val candidate = hashPassword(salt, rawPassword)
        return MessageDigest.isEqual(
            candidate.toByteArray(StandardCharsets.UTF_8),
            expectedHash.toByteArray(StandardCharsets.UTF_8)
        )
    }

    fun buildConfig(
        classCode: String,
        sessionTitle: String,
        lecturerName: String,
        rawPassword: String,
        isDefault: Boolean = false
    ): ClassAccessConfig {
        val cleanCode = classCode.trim().uppercase(Locale.ROOT)
        val cleanTitle = sessionTitle.trim().ifBlank { "Praktikum Lab Mini Bank Syariah INBI" }
        val cleanLecturer = lecturerName.trim().ifBlank { "Dosen Pengampu Prodi S1 Perbankan Syariah" }
        val salt = generateSalt()
        val hash = hashPassword(salt, rawPassword)
        val updatedAt = BankFormatters.nowTimestamp()
        val token = encodeInviteToken(cleanCode, cleanTitle, cleanLecturer, salt, hash, updatedAt)
        return ClassAccessConfig(
            classCode = cleanCode,
            sessionTitle = cleanTitle,
            lecturerName = cleanLecturer,
            passwordSalt = salt,
            passwordHash = hash,
            updatedAt = updatedAt,
            inviteToken = token,
            isDefaultPassword = isDefault
        )
    }

    fun encodeInviteToken(
        classCode: String,
        sessionTitle: String,
        lecturerName: String,
        salt: String,
        hash: String,
        updatedAt: String
    ): String {
        val payload = buildString {
            append('{')
            append("\"c\":\"").append(escapeJson(classCode)).append("\",")
            append("\"t\":\"").append(escapeJson(sessionTitle)).append("\",")
            append("\"l\":\"").append(escapeJson(lecturerName)).append("\",")
            append("\"s\":\"").append(escapeJson(salt)).append("\",")
            append("\"h\":\"").append(escapeJson(hash)).append("\",")
            append("\"u\":\"").append(escapeJson(updatedAt)).append('"')
            append('}')
        }
        val encoded = base64UrlEncode(payload.toByteArray(StandardCharsets.UTF_8))
        return "$TOKEN_PREFIX$encoded"
    }

    fun decodeInviteToken(rawInput: String): ClassAccessConfig? {
        val trimmed = rawInput.trim()
        if (!trimmed.startsWith(TOKEN_PREFIX)) return null
        return try {
            val b64 = trimmed.removePrefix(TOKEN_PREFIX)
            val jsonBytes = base64UrlDecode(b64) ?: return null
            val fields = parseFlatJsonObject(String(jsonBytes, StandardCharsets.UTF_8)) ?: return null
            val code = fields["c"]?.trim().orEmpty()
            val title = fields["t"]?.trim().orEmpty()
            val lecturer = fields["l"]?.trim().orEmpty()
            val salt = fields["s"]?.trim().orEmpty()
            val hash = fields["h"]?.trim().orEmpty()
            val updatedAt = fields["u"]?.takeIf { it.isNotBlank() } ?: BankFormatters.nowTimestamp()
            if (code.isBlank() || title.isBlank() || lecturer.isBlank() || salt.length < 8 || hash.length != 64) {
                return null
            }
            ClassAccessConfig(
                classCode = code,
                sessionTitle = title,
                lecturerName = lecturer,
                passwordSalt = salt,
                passwordHash = hash,
                updatedAt = updatedAt,
                inviteToken = trimmed,
                isDefaultPassword = false
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun escapeJson(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
    }

    private fun parseFlatJsonObject(json: String): Map<String, String>? {
        var idx = 0
        fun skipWs() {
            while (idx < json.length && json[idx].isWhitespace()) idx++
        }
        fun readQuotedString(): String? {
            if (idx >= json.length || json[idx] != '"') return null
            idx++
            val sb = StringBuilder()
            while (idx < json.length) {
                val ch = json[idx++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (idx >= json.length) return null
                        when (val esc = json[idx++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (idx + 4 > json.length) return null
                                val code = json.substring(idx, idx + 4).toIntOrNull(16) ?: return null
                                sb.append(code.toChar())
                                idx += 4
                            }
                            else -> return null
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return null
        }

        skipWs()
        if (idx >= json.length || json[idx] != '{') return null
        idx++
        val result = LinkedHashMap<String, String>()
        skipWs()
        if (idx < json.length && json[idx] == '}') {
            idx++
            skipWs()
            return if (idx == json.length) result else null
        }
        while (idx < json.length) {
            skipWs()
            val key = readQuotedString() ?: return null
            skipWs()
            if (idx >= json.length || json[idx] != ':') return null
            idx++
            skipWs()
            val value = readQuotedString() ?: return null
            result[key] = value
            skipWs()
            if (idx >= json.length) return null
            when (json[idx]) {
                ',' -> idx++
                '}' -> {
                    idx++
                    skipWs()
                    return if (idx == json.length) result else null
                }
                else -> return null
            }
        }
        return null
    }

    private fun base64UrlEncode(data: ByteArray): String {
        val out = StringBuilder((data.size * 4 + 2) / 3)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val hasB1 = i + 1 < data.size
            val hasB2 = i + 2 < data.size
            val b1 = if (hasB1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) data[i + 2].toInt() and 0xFF else 0

            out.append(B64_URL_ALPHABET[b0 ushr 2])
            out.append(B64_URL_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) out.append(B64_URL_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            if (hasB2) out.append(B64_URL_ALPHABET[b2 and 0x3F])
            i += 3
        }
        return out.toString()
    }

    private fun base64UrlDecode(input: String): ByteArray? {
        if (input.isEmpty()) return ByteArray(0)
        val buffer = ArrayList<Byte>((input.length * 3) / 4)
        var acc = 0
        var bits = 0
        for (ch in input) {
            if (ch == '=') break
            val idx = B64_URL_ALPHABET.indexOf(ch)
            if (idx < 0) return null
            acc = (acc shl 6) or idx
            bits += 6
            if (bits >= 8) {
                bits -= 8
                buffer.add(((acc ushr bits) and 0xFF).toByte())
            }
        }
        return buffer.toByteArray()
    }
}

enum class BankSystemMode(val label: String, val badge: String, val subtitle: String) {
    SYARIAH("Unit Bank Syariah", "SYARIAH", "Akad BSI • PSAK Syariah (101–107)"),
    KONVENSIONAL("Unit Bank Konvensional", "KONVENSIONAL", "Sistem Bunga & Kredit • SAK / PAPI")
}

enum class SavingsProduct(
    val productName: String,
    val akad: String,
    val supportsNisbah: Boolean,
    val minInitialDeposit: Long,
    val coaCode: String,
    val coaName: String
) {
    EASY_WADIAH(
        productName = "BSI Tabungan Easy Wadiah",
        akad = "Wadiah Yad Dhamanah",
        supportsNisbah = false,
        minInitialDeposit = 50_000L,
        coaCode = "2101",
        coaName = "Simpanan Wadiah - Easy Wadiah"
    ),
    EASY_MUDHARABAH(
        productName = "BSI Tabungan Easy Mudharabah",
        akad = "Mudharabah Mutlaqah",
        supportsNisbah = true,
        minInitialDeposit = 100_000L,
        coaCode = "3101",
        coaName = "Dana Syirkah Temporer - Easy Mudharabah"
    ),
    TABUNGAN_HAJI(
        productName = "BSI Tabungan Haji Indonesia",
        akad = "Wadiah / Mudharabah Haji",
        supportsNisbah = false,
        minInitialDeposit = 100_000L,
        coaCode = "2102",
        coaName = "Simpanan Tabungan Haji Indonesia"
    ),
    DEPOSITO_MUDHARABAH(
        productName = "BSI Deposito Mudharabah",
        akad = "Mudharabah Berjangka (1/3/6/12 Bln)",
        supportsNisbah = true,
        minInitialDeposit = 1_000_000L,
        coaCode = "3102",
        coaName = "Dana Syirkah Temporer - Deposito"
    ),
    GIRO_WADIAH(
        productName = "BSI Giro Wadiah Korporasi",
        akad = "Wadiah Yad Dhamanah (Cek / BG)",
        supportsNisbah = false,
        minInitialDeposit = 500_000L,
        coaCode = "2103",
        coaName = "Giro Wadiah Korporasi"
    )
}

enum class FinancingProduct(
    val productName: String,
    val akad: String,
    val description: String,
    val coaAssetCode: String = "1301",
    val coaAssetName: String = "Piutang Murabahah",
    val usesDeferredMargin: Boolean = true
) {
    MITRAGUNA_BERKAH(
        productName = "BSI Mitraguna Berkah",
        akad = "Murabahah Multiguna",
        description = "Pembiayaan konsumtif berbasis akad jual-beli Murabahah dengan margin tetap (PSAK 102)."
    ),
    GRIYA_HASANAH(
        productName = "BSI Griya Hasanah",
        akad = "Murabahah Properti",
        description = "Pembiayaan kepemilikan rumah/properti syariah dengan margin tetap hingga lunas (PSAK 102)."
    ),
    MUDHARABAH_MODAL_KERJA(
        productName = "BSI Pembiayaan Mudharabah",
        akad = "Mudharabah / Musyarakah Modal Kerja",
        description = "Pembiayaan modal kerja produktif berbasis bagi hasil pendapatan usaha (PSAK 105/106).",
        coaAssetCode = "1303",
        coaAssetName = "Pembiayaan Mudharabah / Musyarakah",
        usesDeferredMargin = false
    ),
    IJARAH_MULTIJASA(
        productName = "BSI Ijarah Multijasa",
        akad = "Ijarah (Sewa Jasa / Pendidikan)",
        description = "Pembiayaan manfaat jasa pendidikan, kesehatan, dan sewa aset syariah (PSAK 107).",
        coaAssetCode = "1304",
        coaAssetName = "Piutang Sewa Ijarah"
    ),
    QARDHUL_HASAN(
        productName = "BSI Qardhul Hasan",
        akad = "Qardh (Dana Kebajikan 0% Margin)",
        description = "Pinjaman sosial kebajikan tanpa tambahan imbalan/margin untuk UMKM & mahasiswa.",
        coaAssetCode = "1305",
        coaAssetName = "Pinjaman Qardhul Hasan",
        usesDeferredMargin = false
    )
}

data class CustomerAccount(
    val cif: String,
    val accountNumber: String,
    val fullName: String,
    val nik: String,
    val phone: String,
    val email: String,
    val address: String,
    val occupation: String,
    val product: SavingsProduct,
    val nisbahCustomer: Int,
    val nisbahBank: Int,
    val balance: Long,
    val createdAt: String
)

enum class TellerTxType(val label: String) {
    SETOR_TUNAI("Setor Tunai"),
    TARIK_TUNAI("Tarik Tunai"),
    PEMINDAHBUKUAN("Pemindahbukuan"),
    PEMBUKAAN_REKENING("Pembukaan Rekening"),
    PENCAIRAN_MURABAHAH("Pencairan Pembiayaan"),
    BAYAR_ANGSURAN("Pembayaran Angsuran"),
    ZISWAF_ZAKAT("Penyaluran ZISWAF / Infaq"),
    DISTRIBUSI_BAGI_HASIL("Bagi Hasil Mudharabah")
}

data class BankTransaction(
    val refNo: String,
    val timestamp: String,
    val type: TellerTxType,
    val accountNumber: String,
    val customerName: String,
    val targetAccountNumber: String? = null,
    val targetCustomerName: String? = null,
    val amount: Long,
    val description: String,
    val processedBy: String,
    val bosmAuthorized: Boolean = false,
    val bosmAuthorizer: String? = null
)

data class MurabahahFinancing(
    val contractNo: String,
    val cif: String,
    val accountNumber: String,
    val customerName: String,
    val product: FinancingProduct,
    val purpose: String,
    val costPrice: Long,
    val bankMargin: Long,
    val sellingPrice: Long,
    val tenorMonths: Int,
    val monthlyInstallment: Long,
    val paidInstallments: Int,
    val remainingReceivable: Long,
    val disbursedAt: String,
    val disbursedBy: String,
    val bosmAuthorized: Boolean
) {
    val isPaidOff: Boolean get() = paidInstallments >= tenorMonths || remainingReceivable <= 0L
}

enum class JournalModule(val label: String) {
    SEMUA("Semua Modul"),
    CS("Customer Service"),
    TELLER("Teller"),
    PEMBIAYAAN("Pembiayaan / Kredit")
}

data class JournalEntry(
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

enum class BankUiModule(val label: String, val shortLabel: String) {
    DASHBOARD("Dashboard Lab", "Beranda"),
    CS("Customer Service", "CS & CIF"),
    TELLER("Teller & Validasi", "Teller"),
    AO("Pembiayaan / Kredit", "Pembiayaan"),
    BACK_OFFICE("Back Office & Jurnal", "Jurnal"),
    AI_ASSISTANT("Asisten Perbankan AI", "AI Lab")
}

object BankFormatters {
    private val rupiahLocale = Locale("id", "ID")
    private val numberFormat = NumberFormat.getNumberInstance(rupiahLocale)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", rupiahLocale)

    fun formatRupiah(amount: Long): String {
        return "Rp ${numberFormat.format(amount)}"
    }

    fun nowTimestamp(): String {
        return "${dateTimeFormat.format(Date())} WIB"
    }

    fun formatAccountNumber(acc: String): String {
        return if (acc.length == 10) {
            "${acc.substring(0, 4)}-${acc.substring(4, 7)}-${acc.substring(7, 10)}"
        } else acc
    }

    fun terbilang(angka: Long): String {
        if (angka == 0L) return "Nol Rupiah"
        val words = convertNumber(angka).trim().replace(Regex("\\s+"), " ")
        return "$words Rupiah"
    }

    private fun convertNumber(n: Long): String {
        val units = arrayOf(
            "", "Satu", "Dua", "Tiga", "Empat", "Lima",
            "Enam", "Tujuh", "Delapan", "Sembilan", "Sepuluh", "Sebelas"
        )
        return when {
            n < 12L -> units[n.toInt()]
            n < 20L -> "${convertNumber(n - 10L)} Belas"
            n < 100L -> "${convertNumber(n / 10L)} Puluh ${convertNumber(n % 10L)}"
            n < 200L -> "Seratus ${convertNumber(n - 100L)}"
            n < 1_000L -> "${convertNumber(n / 100L)} Ratus ${convertNumber(n % 100L)}"
            n < 2_000L -> "Seribu ${convertNumber(n - 1_000L)}"
            n < 1_000_000L -> "${convertNumber(n / 1_000L)} Ribu ${convertNumber(n % 1_000L)}"
            n < 1_000_000_000L -> "${convertNumber(n / 1_000_000L)} Juta ${convertNumber(n % 1_000_000L)}"
            n < 1_000_000_000_000L -> "${convertNumber(n / 1_000_000_000L)} Miliar ${convertNumber(n % 1_000_000_000L)}"
            else -> "${convertNumber(n / 1_000_000_000_000L)} Triliun ${convertNumber(n % 1_000_000_000_000L)}"
        }
    }
}
