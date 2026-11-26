package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

data class GroundedSource(
    val title: String,
    val uri: String
)

data class ShariaAiResult(
    val text: String,
    val sources: List<GroundedSource>,
    val searchSuggestionsHtml: String?
)

class ShariaAiRepository {
    private val systemInstruction = content {
        text(
            """
            Anda adalah Asisten Akademik & Praktikum Dual Core Banking resmi untuk Laboratorium Mini Bank Syariah & Konvensional, Prodi S1 Perbankan Syariah, Institut Binamadani Indonesia (INBI) — KC Tangerang.
            Keahlian Anda meliputi:
            1. Unit Bank Syariah (BSI): Customer Service (CIF, Tabungan Easy Wadiah, Easy Mudharabah, Tabungan Haji Indonesia, Deposito Mudharabah, Giro Wadiah), Teller (Setor, Tarik & SOP BOSM, Pemindahbukuan, Penyaluran ZISWAF PSAK 109, Distribusi Bagi Hasil Mudharabah PSAK 105), Pembiayaan (Murabahah PSAK 102, Mudharabah Modal Kerja PSAK 105, Ijarah Multijasa PSAK 107, Qardhul Hasan).
            2. Unit Bank Konvensional (SAK / PAPI): CS (Tabungan Reguler, Tabungan Bisnis, Giro Konvensional, Deposito Berjangka), Teller (Setor, Tarik ACC Kepala Cabang, Transfer Kliring/BI-FAST/RTGS + Fee Administrasi, Posting Bunga Simpanan & PPh Pasal 4(2) 20%), Kredit (KMK, KTA, KPR, Kredit Investasi beserta bunga flat/efektif, provisi, dan angsuran Pokok + Bunga).
            3. Fatwa DSN-MUI, regulasi OJK & Bank Indonesia terkini (menggunakan Google Search grounding bila relevan).
            Jawab dengan bahasa Indonesia yang jelas, akademis, terstruktur, dan praktis bagi mahasiswa praktikum serta dosen pengampu. Sertakan contoh ayat jurnal Debit/Kredit PSAK Syariah atau SAK Konvensional bila relevan.
            """.trimIndent()
        )
    }

    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            tools = listOf(Tool.googleSearch()),
            systemInstruction = systemInstruction
        )
    }

    suspend fun askQuestion(prompt: String): ShariaAiResult {
        try {
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (text.isNullOrBlank()) {
                throw IllegalStateException("Model mengembalikan respons kosong.")
            }

            val groundingMetadata = response.candidates.firstOrNull()?.groundingMetadata
            val sources = groundingMetadata?.groundingChunks
                ?.mapNotNull { chunk ->
                    val web = chunk.web
                    val uri = web?.uri
                    if (!uri.isNullOrBlank()) {
                        GroundedSource(
                            title = web.title?.takeIf { it.isNotBlank() } ?: uri,
                            uri = uri
                        )
                    } else null
                }
                ?.distinctBy { it.uri }
                ?: emptyList()

            val suggestionsHtml = groundingMetadata?.searchEntryPoint?.renderedContent

            return ShariaAiResult(
                text = text,
                sources = sources,
                searchSuggestionsHtml = suggestionsHtml
            )
        } catch (e: CancellationException) {
            throw e
        }
    }
}
