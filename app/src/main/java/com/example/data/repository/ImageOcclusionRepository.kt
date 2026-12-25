package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.domain.model.OcclusionBox
import com.example.domain.model.OcclusionDeck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Persists Image Occlusion diagrams and normalized mask boxes 100% locally
 * inside `context.filesDir/occlusion/` using images supplied via Android's
 * zero-permission Photo Picker (`ActivityResultContracts.PickVisualMedia`).
 */
class ImageOcclusionRepository(private val context: Context) {

    private val baseDir: File
        get() = File(context.filesDir, "occlusion").apply { if (!exists()) mkdirs() }

    private val metaFile: File
        get() = File(baseDir, "decks.json")

    suspend fun loadDecks(): List<OcclusionDeck> = withContext(Dispatchers.IO) {
        if (!metaFile.exists()) return@withContext emptyList()
        runCatching { decodeDecksJson(metaFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
    }

    suspend fun copyPickedImageToLocal(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(baseDir, "img_${UUID.randomUUID()}.jpg")
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("تعذر قراءة الصورة المختارة.")
            input.use { ins ->
                destFile.outputStream().use { outs ->
                    ins.copyTo(outs)
                }
            }
            if (destFile.length() == 0L) {
                destFile.delete()
                throw IllegalStateException("ملف الصورة فارغ.")
            }
            destFile.absolutePath
        }
    }

    suspend fun saveDeck(deck: OcclusionDeck): List<OcclusionDeck> = withContext(Dispatchers.IO) {
        val current = loadDecks().toMutableList()
        val idx = current.indexOfFirst { it.id == deck.id }
        if (idx >= 0) current[idx] = deck else current.add(0, deck)
        metaFile.writeText(encodeDecksJson(current), Charsets.UTF_8)
        current
    }

    suspend fun deleteDeck(deckId: String): List<OcclusionDeck> = withContext(Dispatchers.IO) {
        val current = loadDecks()
        val target = current.firstOrNull { it.id == deckId }
        if (target != null) {
            runCatching { File(target.imagePath).delete() }
        }
        val updated = current.filterNot { it.id == deckId }
        metaFile.writeText(encodeDecksJson(updated), Charsets.UTF_8)
        updated
    }

    companion object {
        fun encodeDecksJson(decks: List<OcclusionDeck>): String {
            val arr = JSONArray()
            decks.forEach { d ->
                val boxesArr = JSONArray()
                d.boxes.forEach { b ->
                    boxesArr.put(
                        JSONObject().apply {
                            put("id", b.id)
                            put("left", b.left.toDouble())
                            put("top", b.top.toDouble())
                            put("right", b.right.toDouble())
                            put("bottom", b.bottom.toDouble())
                            put("label", b.label)
                        }
                    )
                }
                arr.put(
                    JSONObject().apply {
                        put("id", d.id)
                        put("title", d.title)
                        put("imagePath", d.imagePath)
                        put("createdAt", d.createdAt)
                        put("boxes", boxesArr)
                    }
                )
            }
            return arr.toString(2)
        }

        fun decodeDecksJson(json: String): List<OcclusionDeck> {
            val arr = JSONArray(json)
            val result = mutableListOf<OcclusionDeck>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val boxesArr = obj.optJSONArray("boxes") ?: JSONArray()
                val boxes = mutableListOf<OcclusionBox>()
                for (j in 0 until boxesArr.length()) {
                    val bo = boxesArr.getJSONObject(j)
                    val l = bo.optDouble("left", 0.0).toFloat().coerceIn(0f, 1f)
                    val t = bo.optDouble("top", 0.0).toFloat().coerceIn(0f, 1f)
                    val r = bo.optDouble("right", 0.0).toFloat().coerceIn(0f, 1f)
                    val b = bo.optDouble("bottom", 0.0).toFloat().coerceIn(0f, 1f)
                    if (r > l && b > t) {
                        boxes.add(
                            OcclusionBox(
                                id = bo.optString("id", UUID.randomUUID().toString()),
                                left = l,
                                top = t,
                                right = r,
                                bottom = b,
                                label = bo.optString("label", "")
                            )
                        )
                    }
                }
                result.add(
                    OcclusionDeck(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        title = obj.optString("title", "مخطط تعليمي"),
                        imagePath = obj.optString("imagePath", ""),
                        boxes = boxes,
                        createdAt = obj.optLong("createdAt", 0L)
                    )
                )
            }
            return result
        }
    }
}
