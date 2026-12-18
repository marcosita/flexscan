package br.com.isol.flexscan.data.obd

import br.com.isol.flexscan.domain.model.DtcDictionary
import br.com.isol.flexscan.domain.model.DtcInfo
import br.com.isol.flexscan.domain.model.DtcSeverity

/**
 * Parser de respostas hexadecimais do adaptador ELM327 conforme padrão OBD2 SAE J1979.
 */
object ObdPidParser {

    fun cleanResponse(raw: String): String {
        return raw
            .replace("SEARCHING...", "", ignoreCase = true)
            .replace(">", "")
            .replace("\r", " ")
            .replace("\n", " ")
            .trim()
    }

    fun isErrorResponse(cleaned: String): Boolean {
        val upper = cleaned.uppercase()
        return upper.isEmpty() ||
            upper.contains("NO DATA") ||
            upper.contains("UNABLE TO CONNECT") ||
            upper.contains("BUS INIT") ||
            upper.contains("ERROR") ||
            upper.contains("?") ||
            upper.contains("STOPPED")
    }

    /**
     * Converte resposta com espaços ("41 0C 1A F8") ou sem espaços (ATS0: "410C1AF8")
     * em lista de bytes hexadecimais de 2 dígitos.
     */
    private fun tokenizeHex(cleaned: String): List<String> {
        val hexOnly = cleaned.replace(Regex("[^0-9A-Fa-f]"), "")
        if (hexOnly.length < 2) return emptyList()
        return hexOnly.chunked(2).filter { it.length == 2 }
    }

    /**
     * Extrai os bytes de dados após o cabeçalho de resposta (ex: "41 0C 1A F8" ou "410C1AF8" -> [0x1A, 0xF8]).
     */
    fun extractPidBytes(raw: String, expectedMode: String, expectedPid: String): List<Int>? {
        val cleaned = cleanResponse(raw)
        if (isErrorResponse(cleaned)) return null

        val tokens = tokenizeHex(cleaned)
        val modeIdx = tokens.indexOfFirst {
            it.equals(expectedMode, ignoreCase = true)
        }
        if (modeIdx == -1 || modeIdx + 1 >= tokens.size) return null
        if (!tokens[modeIdx + 1].equals(expectedPid, ignoreCase = true)) return null

        return tokens.drop(modeIdx + 2).mapNotNull { it.toIntOrNull(16) }
    }

    fun parseRpm(raw: String): Int? {
        val bytes = extractPidBytes(raw, "41", "0C") ?: return null
        if (bytes.size < 2) return null
        return ((bytes[0] * 256) + bytes[1]) / 4
    }

    fun parseSpeed(raw: String): Int? {
        val bytes = extractPidBytes(raw, "41", "0D") ?: return null
        return bytes.firstOrNull()
    }

    fun parseEngineLoad(raw: String): Float? {
        val bytes = extractPidBytes(raw, "41", "04") ?: return null
        val a = bytes.firstOrNull() ?: return null
        return (a * 100f) / 255f
    }

    fun parseCoolantTemp(raw: String): Int? {
        val bytes = extractPidBytes(raw, "41", "05") ?: return null
        val a = bytes.firstOrNull() ?: return null
        return a - 40
    }

    fun parseMapKpa(raw: String): Float? {
        val bytes = extractPidBytes(raw, "41", "0B") ?: return null
        return bytes.firstOrNull()?.toFloat()
    }

    fun parseIntakeAirTemp(raw: String): Int? {
        val bytes = extractPidBytes(raw, "41", "0F") ?: return null
        val a = bytes.firstOrNull() ?: return null
        return a - 40
    }

    fun parseMaf(raw: String): Float? {
        val bytes = extractPidBytes(raw, "41", "10") ?: return null
        if (bytes.size < 2) return null
        return ((bytes[0] * 256) + bytes[1]) / 100f
    }

    fun parseThrottle(raw: String): Float? {
        val bytes = extractPidBytes(raw, "41", "11") ?: return null
        val a = bytes.firstOrNull() ?: return null
        return (a * 100f) / 255f
    }

    fun parseFuelLevel(raw: String): Float? {
        val bytes = extractPidBytes(raw, "41", "2F") ?: return null
        val a = bytes.firstOrNull() ?: return null
        return (a * 100f) / 255f
    }

    fun parseBatteryVoltage(raw: String): Float? {
        val cleaned = cleanResponse(raw)
        if (cleaned.isBlank() || isErrorResponse(cleaned)) return null
        val match = Regex("(\\d{1,2}[.,]\\d{1,2})\\s*V?", RegexOption.IGNORE_CASE).find(cleaned)
            ?: return null
        val value = match.groupValues[1].replace(",", ".").toFloatOrNull() ?: return null
        return value.takeIf { it in 6.0f..18.0f }
    }

    /**
     * Decodifica códigos DTC de respostas Mode 03 ("43 ...") ou Mode 07 ("47 ...").
     * Trata o byte de contagem presente em respostas CAN (ISO 15765-4).
     */
    fun parseDtcResponse(raw: String, severity: DtcSeverity): List<DtcInfo> {
        val cleaned = cleanResponse(raw)
        if (isErrorResponse(cleaned)) return emptyList()

        val expectedHeader = if (severity == DtcSeverity.ACTIVE) "43" else "47"
        val tokens = tokenizeHex(cleaned)
        val headerIdx = tokens.indexOfFirst { it.equals(expectedHeader, ignoreCase = true) }
        if (headerIdx == -1) return emptyList()

        val rawDataBytes = tokens.drop(headerIdx + 1).mapNotNull { it.toIntOrNull(16) }
        // Em protocolo CAN, o byte logo após 43/47 indica a quantidade de DTCs (tamanho ímpar de bytes)
        val dataBytes = if (rawDataBytes.size >= 3 && rawDataBytes.size % 2 == 1 &&
            rawDataBytes[0] in 0..((rawDataBytes.size - 1) / 2)
        ) {
            rawDataBytes.drop(1)
        } else {
            rawDataBytes
        }
        val result = mutableListOf<DtcInfo>()

        var i = 0
        while (i + 1 < dataBytes.size) {
            val b1 = dataBytes[i]
            val b2 = dataBytes[i + 1]
            i += 2
            if (b1 == 0 && b2 == 0) continue

            val prefix = when ((b1 shr 6) and 0x03) {
                0 -> 'P'
                1 -> 'C'
                2 -> 'B'
                else -> 'U'
            }
            val secondDigit = (b1 shr 4) and 0x03
            val thirdDigit = (b1 and 0x0F).toString(16).uppercase()
            val fourthFifth = b2.toString(16).uppercase().padStart(2, '0')
            val code = "$prefix$secondDigit$thirdDigit$fourthFifth"
            result.add(DtcDictionary.lookup(code, severity))
        }
        return result.distinctBy { it.code }
    }
}

