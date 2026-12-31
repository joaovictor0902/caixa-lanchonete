package com.lanchonete.caixa.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String
)

sealed interface InstallOutcome {
    data object InstallerLaunched : InstallOutcome
    data object NeedsUnknownSourcesPermission : InstallOutcome
    data class Failed(val message: String) : InstallOutcome
}

class AppUpdater(private val context: Context) {

    val currentVersionCode: Int
        get() = try {
            @Suppress("DEPRECATION")
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode
            }
        } catch (_: Exception) {
            FALLBACK_VERSION_CODE
        }

    val currentVersionName: String
        get() = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                ?.takeIf { it.isNotBlank() }
                ?: FALLBACK_VERSION_NAME
        } catch (_: Exception) {
            FALLBACK_VERSION_NAME
        }

    suspend fun checkForUpdate(ignoreErrors: Boolean = true): AppUpdateInfo? =
        withContext(Dispatchers.IO) {
            val candidates = listOf(
                UpdateEndpoint(
                    url = PRIMARY_VERSION_URL,
                    headers = mapOf(
                        "Accept" to "application/vnd.github.raw+json",
                        "Cache-Control" to "no-cache",
                        "User-Agent" to USER_AGENT
                    )
                ),
                UpdateEndpoint(
                    url = "$FALLBACK_VERSION_URL?t=${System.currentTimeMillis()}",
                    headers = mapOf(
                        "Cache-Control" to "no-cache",
                        "User-Agent" to USER_AGENT
                    )
                )
            )

            var hadValidResponse = false
            var lastError: Exception? = null

            for (candidate in candidates) {
                try {
                    val info = fetchVersionInfo(candidate.url, candidate.headers)
                    hadValidResponse = true
                    if (info.versionCode > currentVersionCode && info.apkUrl.startsWith("https://")) {
                        return@withContext info
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                }
            }

            if (hadValidResponse) {
                return@withContext null
            }

            if (ignoreErrors) {
                null
            } else {
                throw IOException(
                    "Não foi possível verificar atualizações. Verifique sua conexão com a internet e tente novamente.",
                    lastError
                )
            }
        }

    suspend fun downloadUpdateApk(
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!info.apkUrl.startsWith("https://")) {
            throw IOException("URL de atualização inválida.")
        }

        val updatesDir = File(context.cacheDir, UPDATES_DIR_NAME)
        if (!updatesDir.exists() && !updatesDir.mkdirs()) {
            throw IOException("Não foi possível criar a pasta temporária de atualização.")
        }

        val partFile = File(updatesDir, PART_APK_FILE_NAME)
        val targetFile = File(updatesDir, FINAL_APK_FILE_NAME)
        if (partFile.exists()) {
            partFile.delete()
        }

        var connection: HttpURLConnection? = null
        try {
            connection = openHttpsFollowingRedirects(
                initialUrl = info.apkUrl,
                headers = mapOf(
                    "Cache-Control" to "no-cache",
                    "User-Agent" to USER_AGENT
                ),
                connectTimeoutMs = DOWNLOAD_CONNECT_TIMEOUT_MS,
                readTimeoutMs = DOWNLOAD_READ_TIMEOUT_MS
            )

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("Falha ao baixar atualização (HTTP $responseCode).")
            }

            val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                connection.contentLengthLong
            } else {
                @Suppress("DEPRECATION")
                connection.contentLength.toLong()
            }

            var lastReportedProgress = 0
            onProgress(0)

            var downloadedBytes = 0L
            val buffer = ByteArray(8192)
            val coroutineCtx = currentCoroutineContext()

            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        coroutineCtx.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read

                        if (totalBytes > 0L) {
                            val percent = ((downloadedBytes * 100L) / totalBytes)
                                .toInt()
                                .coerceIn(0, 99)
                            if (percent != lastReportedProgress) {
                                lastReportedProgress = percent
                                onProgress(percent)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (!isValidApkZip(partFile)) {
                partFile.delete()
                throw IOException("Arquivo de atualização inválido.")
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            val renamed = partFile.renameTo(targetFile)
            if (!renamed) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            if (!targetFile.exists() || !isValidApkZip(targetFile)) {
                targetFile.delete()
                throw IOException("Arquivo de atualização inválido.")
            }

            onProgress(100)
            targetFile
        } catch (e: CancellationException) {
            partFile.delete()
            throw e
        } catch (e: Exception) {
            partFile.delete()
            throw if (e is IOException) {
                e
            } else {
                IOException("Falha ao baixar o arquivo de atualização.", e)
            }
        } finally {
            connection?.disconnect()
        }
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun installApk(apkFile: File): InstallOutcome {
        if (!apkFile.exists()) {
            return InstallOutcome.Failed("Arquivo APK não encontrado.")
        }
        if (!canInstallPackages()) {
            return InstallOutcome.NeedsUnknownSourcesPermission
        }
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallOutcome.InstallerLaunched
        } catch (e: Exception) {
            InstallOutcome.Failed(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível abrir o instalador do Android."
            )
        }
    }

    private fun fetchVersionInfo(
        urlString: String,
        headers: Map<String, String>
    ): AppUpdateInfo {
        var connection: HttpURLConnection? = null
        return try {
            connection = openHttpsFollowingRedirects(
                initialUrl = urlString,
                headers = headers,
                connectTimeoutMs = CHECK_CONNECT_TIMEOUT_MS,
                readTimeoutMs = CHECK_READ_TIMEOUT_MS
            )
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("Resposta inesperada ao verificar atualização (HTTP $responseCode).")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseVersionJson(body)
                ?: throw IOException("Formato de versão inválido no servidor.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun openHttpsFollowingRedirects(
        initialUrl: String,
        headers: Map<String, String>,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): HttpURLConnection {
        if (!initialUrl.startsWith("https://")) {
            throw IOException("Apenas conexões HTTPS são permitidas.")
        }

        var currentUrl = URL(initialUrl)
        var redirectCount = 0

        while (true) {
            if (!currentUrl.protocol.equals("https", ignoreCase = true)) {
                throw IOException("Redirecionamento inseguro bloqueado.")
            }

            val connection = (currentUrl.openConnection() as? HttpURLConnection)
                ?: throw IOException("Não foi possível abrir conexão HTTPS.")

            try {
                connection.requestMethod = "GET"
                connection.instanceFollowRedirects = false
                connection.connectTimeout = connectTimeoutMs
                connection.readTimeout = readTimeoutMs
                for ((key, value) in headers) {
                    connection.setRequestProperty(key, value)
                }

                val status = connection.responseCode
                if (status in REDIRECT_STATUS_CODES) {
                    val location = connection.getHeaderField("Location")?.trim()
                    connection.disconnect()
                    if (location.isNullOrEmpty()) {
                        throw IOException("Redirecionamento inválido ao acessar atualização.")
                    }
                    if (redirectCount >= MAX_REDIRECTS) {
                        throw IOException("Número máximo de redirecionamentos excedido.")
                    }
                    val nextUrl = URL(currentUrl, location)
                    if (!nextUrl.protocol.equals("https", ignoreCase = true) ||
                        !nextUrl.toString().startsWith("https://")
                    ) {
                        throw IOException("Redirecionamento para endereço não HTTPS bloqueado.")
                    }
                    currentUrl = nextUrl
                    redirectCount++
                    continue
                }

                return connection
            } catch (e: Exception) {
                connection.disconnect()
                throw e
            }
        }
    }

    private fun isValidApkZip(file: File): Boolean {
        if (!file.exists() || file.length() <= MIN_APK_SIZE_BYTES) {
            return false
        }
        val header = ByteArray(4)
        val bytesRead = try {
            FileInputStream(file).use { it.read(header) }
        } catch (_: Exception) {
            return false
        }
        return bytesRead == 4 &&
            header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
    }

    private data class UpdateEndpoint(
        val url: String,
        val headers: Map<String, String>
    )

    companion object {
        private const val FALLBACK_VERSION_CODE = 2
        private const val FALLBACK_VERSION_NAME = "1.1.0"
        private const val PRIMARY_VERSION_URL =
            "https://api.github.com/repos/joaovictor0902/caixa-lanchonete/contents/releases/version.json"
        private const val FALLBACK_VERSION_URL =
            "https://raw.githubusercontent.com/joaovictor0902/caixa-lanchonete/main/releases/version.json"
        private const val USER_AGENT = "CaixaLanchonete-Android"
        private const val CHECK_CONNECT_TIMEOUT_MS = 7000
        private const val CHECK_READ_TIMEOUT_MS = 8000
        private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 10000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 30000
        private const val MAX_REDIRECTS = 5
        private const val MIN_APK_SIZE_BYTES = 100_000L
        private const val UPDATES_DIR_NAME = "updates"
        private const val PART_APK_FILE_NAME = "CaixaLanchonete-update.apk.part"
        private const val FINAL_APK_FILE_NAME = "CaixaLanchonete-update.apk"
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        private val REDIRECT_STATUS_CODES = setOf(301, 302, 303, 307, 308)

        fun parseVersionJson(jsonText: String): AppUpdateInfo? {
            val cleaned = jsonText.removePrefix("\uFEFF")
            val parsed = PureJsonParser(cleaned).parseRootObject() ?: return null

            val versionCodeNumber = parsed["versionCode"] as? PureJsonNumber ?: return null
            if (!versionCodeNumber.isInteger) return null
            val versionCode = versionCodeNumber.raw.toIntOrNull() ?: return null
            if (versionCode <= 0) return null

            val versionName = (parsed["versionName"] as? String)?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return null

            val apkUrl = (parsed["apkUrl"] as? String)?.trim()
                ?.takeIf {
                    it.startsWith("https://") &&
                        it.length > "https://".length &&
                        it.none { ch -> ch.isWhitespace() }
                }
                ?: return null

            val changelog = when (val rawChangelog = parsed["changelog"]) {
                null -> ""
                is String -> rawChangelog
                else -> return null
            }

            return AppUpdateInfo(
                versionCode = versionCode,
                versionName = versionName,
                apkUrl = apkUrl,
                changelog = changelog
            )
        }
    }
}

private data class PureJsonNumber(
    val raw: String,
    val isInteger: Boolean
)

/**
 * Minimal pure-Kotlin RFC 8259 JSON parser so unit tests running against the
 * Android JVM stub jar never hit unmocked org.json methods.
 */
private class PureJsonParser(private val text: String) {
    private var index: Int = 0

    fun parseRootObject(): Map<String, Any?>? {
        return try {
            skipWhitespace()
            if (peek() != '{') return null
            val result = parseObject(depth = 0)
            skipWhitespace()
            if (index != text.length) return null
            result
        } catch (_: JsonParseException) {
            null
        }
    }

    private fun parseObject(depth: Int): Map<String, Any?> {
        if (depth > MAX_DEPTH) throw JsonParseException()
        expect('{')
        skipWhitespace()
        val map = LinkedHashMap<String, Any?>()
        if (peek() == '}') {
            index++
            return map
        }
        while (true) {
            skipWhitespace()
            if (peek() != '"') throw JsonParseException()
            val key = parseString()
            skipWhitespace()
            expect(':')
            skipWhitespace()
            val value = parseValue(depth + 1)
            map[key] = value
            skipWhitespace()
            when (nextChar()) {
                ',' -> continue
                '}' -> return map
                else -> throw JsonParseException()
            }
        }
    }

    private fun parseArray(depth: Int): List<Any?> {
        if (depth > MAX_DEPTH) throw JsonParseException()
        expect('[')
        skipWhitespace()
        val list = ArrayList<Any?>()
        if (peek() == ']') {
            index++
            return list
        }
        while (true) {
            skipWhitespace()
            list.add(parseValue(depth + 1))
            skipWhitespace()
            when (nextChar()) {
                ',' -> continue
                ']' -> return list
                else -> throw JsonParseException()
            }
        }
    }

    private fun parseValue(depth: Int): Any? {
        return when (peek()) {
            '"' -> parseString()
            '{' -> parseObject(depth)
            '[' -> parseArray(depth)
            't' -> {
                expectLiteral("true")
                true
            }
            'f' -> {
                expectLiteral("false")
                false
            }
            'n' -> {
                expectLiteral("null")
                null
            }
            '-', in '0'..'9' -> parseNumber()
            else -> throw JsonParseException()
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (index < text.length) {
            val ch = text[index++]
            when {
                ch == '"' -> return sb.toString()
                ch == '\\' -> {
                    if (index >= text.length) throw JsonParseException()
                    when (val esc = text[index++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (index + 4 > text.length) throw JsonParseException()
                            val hex = text.substring(index, index + 4)
                            val codeUnit = hex.toIntOrNull(16) ?: throw JsonParseException()
                            if (hex.any { !it.isHexDigit() }) throw JsonParseException()
                            sb.append(codeUnit.toChar())
                            index += 4
                        }
                        else -> throw JsonParseException()
                    }
                }
                ch.code < 0x20 -> throw JsonParseException()
                else -> sb.append(ch)
            }
        }
        throw JsonParseException()
    }

    private fun parseNumber(): PureJsonNumber {
        val start = index
        var isInteger = true

        if (peek() == '-') {
            index++
        }
        when (val firstDigit = nextChar()) {
            '0' -> Unit
            in '1'..'9' -> {
                while (index < text.length && text[index] in '0'..'9') {
                    index++
                }
            }
            else -> throw JsonParseException()
        }
        if (peek() == '.') {
            isInteger = false
            index++
            if (index >= text.length || text[index] !in '0'..'9') throw JsonParseException()
            while (index < text.length && text[index] in '0'..'9') {
                index++
            }
        }
        val expChar = peek()
        if (expChar == 'e' || expChar == 'E') {
            isInteger = false
            index++
            val sign = peek()
            if (sign == '+' || sign == '-') {
                index++
            }
            if (index >= text.length || text[index] !in '0'..'9') throw JsonParseException()
            while (index < text.length && text[index] in '0'..'9') {
                index++
            }
        }
        return PureJsonNumber(raw = text.substring(start, index), isInteger = isInteger)
    }

    private fun skipWhitespace() {
        while (index < text.length) {
            when (text[index]) {
                ' ', '\t', '\r', '\n' -> index++
                else -> return
            }
        }
    }

    private fun expect(expected: Char) {
        if (nextChar() != expected) throw JsonParseException()
    }

    private fun expectLiteral(literal: String) {
        if (!text.startsWith(literal, startIndex = index)) throw JsonParseException()
        index += literal.length
    }

    private fun peek(): Char? = if (index < text.length) text[index] else null

    private fun nextChar(): Char {
        if (index >= text.length) throw JsonParseException()
        return text[index++]
    }

    private fun Char.isHexDigit(): Boolean =
        this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

    private class JsonParseException : RuntimeException()

    companion object {
        private const val MAX_DEPTH = 64
    }
}
