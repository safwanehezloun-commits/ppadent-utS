package com.example.ai

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.StatFs
import com.example.data.local.prefs.SettingsRepository
import com.example.domain.model.ModelState
import com.example.domain.model.ModelStatusInfo
import com.example.domain.model.ModelVariant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class ModelManager(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val modelsDir: File = File(context.filesDir, "models").apply { mkdirs() }
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private var downloadJob: Job? = null
    @Volatile
    private var activeCall: Call? = null

    private val _status = MutableStateFlow(
        queryRamInfo().let { (totalRam, availRam) ->
            ModelStatusInfo(
                freeStorageBytes = queryFreeStorageBytes(),
                totalRamBytes = totalRam,
                availableRamBytes = availRam,
                nativeRuntimeLinked = NativeLlamaBridge.isLinked
            )
        }
    )
    val status: StateFlow<ModelStatusInfo> = _status.asStateFlow()

    suspend fun refreshStatus() = withContext(Dispatchers.IO) {
        val settings = settingsRepository.settingsFlow.first()
        val variant = settings.selectedModelVariant
        val finalFile = File(modelsDir, variant.fileName)
        val partFile = File(modelsDir, "${variant.fileName}.part")
        val freeBytes = queryFreeStorageBytes()
        val (totalRam, availRam) = queryRamInfo()

        val state = when {
            finalFile.exists() && finalFile.length() > 1024L * 1024L -> ModelState.FILE_READY_NEEDS_NATIVE_RUNTIME
            partFile.exists() && partFile.length() > 0L -> ModelState.PAUSED
            else -> ModelState.NOT_DOWNLOADED
        }

        val downloaded = when (state) {
            ModelState.FILE_READY_NEEDS_NATIVE_RUNTIME -> finalFile.length()
            ModelState.PAUSED -> partFile.length()
            else -> 0L
        }

        _status.value = ModelStatusInfo(
            variant = variant,
            state = state,
            downloadedBytes = downloaded,
            totalBytes = maxOf(variant.expectedSizeBytes, downloaded),
            sha256Hash = if (state == ModelState.FILE_READY_NEEDS_NATIVE_RUNTIME) settings.modelHash else null,
            freeStorageBytes = freeBytes,
            totalRamBytes = totalRam,
            availableRamBytes = availRam,
            localPath = if (finalFile.exists()) finalFile.absolutePath else null,
            lastUpdatedAt = System.currentTimeMillis(),
            nativeRuntimeLinked = NativeLlamaBridge.isLinked
        )
    }

    suspend fun selectVariant(variant: ModelVariant) {
        settingsRepository.setSelectedModelVariant(variant)
        refreshStatus()
    }

    fun getAvailableBytes(): Long = queryFreeStorageBytes()

    suspend fun startOrResumeDownload(variant: ModelVariant) = withContext(Dispatchers.IO) {
        downloadJob = coroutineContext[Job]
        val freeBytes = queryFreeStorageBytes()
        val requiredBytes = variant.expectedSizeBytes + (100L * 1024L * 1024L) // +100MB safety margin
        val partFile = File(modelsDir, "${variant.fileName}.part")
        val finalFile = File(modelsDir, variant.fileName)
        val existingBytes = if (partFile.exists()) partFile.length() else 0L

        if (freeBytes + existingBytes < requiredBytes) {
            _status.value = _status.value.copy(
                variant = variant,
                state = ModelState.ERROR,
                freeStorageBytes = freeBytes,
                errorMessage = "المساحة الحرة غير كافية لتنزيل النموذج بأمان. المطلوب نحو ${formatMb(requiredBytes)}."
            )
            return@withContext
        }

        _status.value = _status.value.copy(
            variant = variant,
            state = ModelState.DOWNLOADING,
            downloadedBytes = existingBytes,
            totalBytes = variant.expectedSizeBytes,
            freeStorageBytes = freeBytes,
            errorMessage = null
        )

        try {
            val requestBuilder = Request.Builder().url(variant.downloadUrl)
            if (existingBytes > 0L) {
                requestBuilder.addHeader("Range", "bytes=$existingBytes-")
            }
            val call = httpClient.newCall(requestBuilder.build())
            activeCall = call
            call.execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    _status.value = _status.value.copy(
                        state = ModelState.ERROR,
                        errorMessage = "تعذر تنزيل النموذج (رمز الاستجابة: ${response.code}). تحقق من الاتصال بالإنترنت."
                    )
                    return@withContext
                }
                val body = response.body ?: run {
                    _status.value = _status.value.copy(
                        state = ModelState.ERROR,
                        errorMessage = "استجابة فارغة من خادم التنزيل."
                    )
                    return@withContext
                }

                val isResumed = response.code == 206
                val contentLength = body.contentLength()
                val totalBytes = when {
                    contentLength > 0 && isResumed -> existingBytes + contentLength
                    contentLength > 0 -> contentLength
                    else -> variant.expectedSizeBytes
                }

                var downloaded = if (isResumed) existingBytes else 0L
                val outputStream = FileOutputStream(partFile, isResumed)
                outputStream.use { out ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(32 * 1024)
                        var lastEmit = 0L
                        while (coroutineContext.isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 250L) {
                                lastEmit = now
                                _status.value = _status.value.copy(
                                    state = ModelState.DOWNLOADING,
                                    downloadedBytes = downloaded,
                                    totalBytes = maxOf(totalBytes, downloaded),
                                    freeStorageBytes = queryFreeStorageBytes()
                                )
                            }
                        }
                    }
                }

                if (!coroutineContext.isActive) {
                    _status.value = _status.value.copy(
                        state = ModelState.PAUSED,
                        downloadedBytes = partFile.length(),
                        totalBytes = totalBytes
                    )
                    return@withContext
                }

                // Verify file completeness & SHA-256 locally
                val finalSize = partFile.length()
                val minValidSize = (variant.expectedSizeBytes * 0.90).toLong()
                if (finalSize < minValidSize) {
                    _status.value = _status.value.copy(
                        state = ModelState.ERROR,
                        downloadedBytes = finalSize,
                        errorMessage = "الملف غير مكتمل (${formatMb(finalSize)} من أصل ${formatMb(variant.expectedSizeBytes)}). يرجى استئناف التنزيل."
                    )
                    return@withContext
                }
                _status.value = _status.value.copy(
                    state = ModelState.VERIFYING,
                    downloadedBytes = finalSize,
                    totalBytes = finalSize
                )
                val sha256 = computeSha256(partFile)
                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                settingsRepository.saveVerifiedModelMetadata(
                    variant = variant,
                    path = finalFile.absolutePath,
                    sha256 = sha256,
                    sizeBytes = finalFile.length()
                )
                val (totalRam, availRam) = queryRamInfo()
                _status.value = ModelStatusInfo(
                    variant = variant,
                    state = ModelState.FILE_READY_NEEDS_NATIVE_RUNTIME,
                    downloadedBytes = finalFile.length(),
                    totalBytes = finalFile.length(),
                    sha256Hash = sha256,
                    freeStorageBytes = queryFreeStorageBytes(),
                    totalRamBytes = totalRam,
                    availableRamBytes = availRam,
                    localPath = finalFile.absolutePath,
                    lastUpdatedAt = System.currentTimeMillis(),
                    nativeRuntimeLinked = NativeLlamaBridge.isLinked
                )
            }
        } catch (_: CancellationException) {
            _status.value = _status.value.copy(
                state = if (partFile.exists() && partFile.length() > 0L) ModelState.PAUSED else ModelState.NOT_DOWNLOADED,
                downloadedBytes = if (partFile.exists()) partFile.length() else 0L
            )
            throw CancellationException()
        } catch (e: Exception) {
            val pausedBytes = if (partFile.exists()) partFile.length() else 0L
            _status.value = _status.value.copy(
                state = ModelState.ERROR,
                downloadedBytes = pausedBytes,
                errorMessage = "انقطع التنزيل: ${e.localizedMessage ?: "خطأ في الشبكة"}. يمكنك الاستئناف من حيث توقفت."
            )
        } finally {
            activeCall = null
            downloadJob = null
        }
    }

    suspend fun importLocalModelFromUri(uri: Uri, variant: ModelVariant): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(modelsDir, variant.fileName)
            val temp = File(modelsDir, "${variant.fileName}.import_tmp")
            val (totalRam, availRam) = queryRamInfo()
            _status.value = _status.value.copy(
                variant = variant,
                state = ModelState.VERIFYING,
                totalRamBytes = totalRam,
                availableRamBytes = availRam,
                errorMessage = null
            )
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("تعذر فتح ملف النموذج المحلي.")

            if (temp.length() < 1024L * 1024L) {
                temp.delete()
                throw IllegalArgumentException("حجم ملف النموذج صغير جداً أو غير صالح.")
            }
            // Validate GGUF magic header ("GGUF")
            val header = ByteArray(4)
            FileInputStream(temp).use { it.read(header) }
            if (String(header, Charsets.US_ASCII) != "GGUF") {
                temp.delete()
                throw IllegalArgumentException("الملف المختار ليس بصيغة GGUF صالحة.")
            }

            val sha256 = computeSha256(temp)
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            settingsRepository.saveVerifiedModelMetadata(
                variant = variant,
                path = target.absolutePath,
                sha256 = sha256,
                sizeBytes = target.length()
            )
            _status.value = ModelStatusInfo(
                variant = variant,
                state = ModelState.FILE_READY_NEEDS_NATIVE_RUNTIME,
                downloadedBytes = target.length(),
                totalBytes = target.length(),
                sha256Hash = sha256,
                freeStorageBytes = queryFreeStorageBytes(),
                totalRamBytes = totalRam,
                availableRamBytes = availRam,
                localPath = target.absolutePath,
                lastUpdatedAt = System.currentTimeMillis(),
                nativeRuntimeLinked = NativeLlamaBridge.isLinked
            )
            sha256
        }.onFailure { e ->
            _status.value = _status.value.copy(
                state = ModelState.ERROR,
                errorMessage = e.localizedMessage ?: "فشل استيراد ملف GGUF المحلي."
            )
        }
    }

    fun pauseDownload() {
        activeCall?.cancel()
        activeCall = null
        downloadJob?.cancel()
        downloadJob = null
    }

    suspend fun deleteModel(variant: ModelVariant) = withContext(Dispatchers.IO) {
        downloadJob?.cancel()
        downloadJob = null
        File(modelsDir, variant.fileName).delete()
        File(modelsDir, "${variant.fileName}.part").delete()
        settingsRepository.clearModelMetadata()
        refreshStatus()
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = fis.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun queryFreeStorageBytes(): Long {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        } catch (_: Exception) {
            0L
        }
    }

    private fun queryRamInfo(): Pair<Long, Long> {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return 0L to 0L
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            info.totalMem to info.availMem
        } catch (_: Exception) {
            0L to 0L
        }
    }

    companion object {
        fun formatMb(bytes: Long): String {
            if (bytes <= 0L) return "—"
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            return if (mb >= 1024.0) {
                String.format("%.2f GB", mb / 1024.0)
            } else {
                String.format("%.0f MB", mb)
            }
        }
    }
}
