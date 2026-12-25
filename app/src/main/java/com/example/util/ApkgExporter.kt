package com.example.util

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.example.data.local.db.DeckEntity
import com.example.domain.model.CardWithReview
import com.example.domain.model.RecallStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates a real Anki `.apkg` package (ZIP archive containing a valid
 * Anki2 SQLite `collection.anki2` database and `media` manifest JSON)
 * with zero external libraries.
 */
object ApkgExporter {

    private const val FIELD_SEPARATOR = "\u001F"
    private const val DEFAULT_MODEL_ID = 1607392319L

    fun exportToApkgBytes(
        context: Context,
        deck: DeckEntity,
        cards: List<CardWithReview>
    ): ByteArray {
        val tempDbFile = File(context.cacheDir, "anki_export_${UUID.randomUUID()}.anki2")
        return try {
            buildCollectionDatabase(tempDbFile, deck, cards)
            val dbBytes = tempDbFile.readBytes()
            val out = ByteArrayOutputStream()
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry("collection.anki2"))
                zip.write(dbBytes)
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("media"))
                zip.write("{}".toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            out.toByteArray()
        } finally {
            runCatching { tempDbFile.delete() }
            runCatching { File("${tempDbFile.path}-journal").delete() }
        }
    }

    private fun buildCollectionDatabase(
        dbFile: File,
        deck: DeckEntity,
        cards: List<CardWithReview>
    ) {
        val nowMs = System.currentTimeMillis()
        val nowSec = nowMs / 1000L
        val deckId = (deck.id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(2L) + 1_700_000_000L
        val modelId = DEFAULT_MODEL_ID

        val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            db.execSQL(
                """
                CREATE TABLE col (
                    id integer primary key,
                    crt integer not null,
                    mod integer not null,
                    scm integer not null,
                    ver integer not null,
                    dty integer not null,
                    usn integer not null,
                    ls integer not null,
                    conf text not null,
                    models text not null,
                    decks text not null,
                    dconf text not null,
                    tags text not null
                );
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE notes (
                    id integer primary key,
                    guid text not null,
                    mid integer not null,
                    mod integer not null,
                    usn integer not null,
                    tags text not null,
                    flds text not null,
                    sfld integer not null,
                    csum integer not null,
                    flags integer not null,
                    data text not null
                );
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE cards (
                    id integer primary key,
                    nid integer not null,
                    did integer not null,
                    ord integer not null,
                    mod integer not null,
                    usn integer not null,
                    type integer not null,
                    queue integer not null,
                    due integer not null,
                    ivl integer not null,
                    factor integer not null,
                    reps integer not null,
                    lapses integer not null,
                    left integer not null,
                    odue integer not null,
                    odid integer not null,
                    flags integer not null,
                    data text not null
                );
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE revlog (
                    id integer primary key,
                    cid integer not null,
                    usn integer not null,
                    ease integer not null,
                    ivl integer not null,
                    lastIvl integer not null,
                    factor integer not null,
                    time integer not null,
                    type integer not null
                );
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE graves (
                    usn integer not null,
                    oid integer not null,
                    type integer not null
                );
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX ix_notes_usn ON notes (usn);")
            db.execSQL("CREATE INDEX ix_cards_usn ON cards (usn);")
            db.execSQL("CREATE INDEX ix_revlog_usn ON revlog (usn);")
            db.execSQL("CREATE INDEX ix_cards_nid ON cards (nid);")
            db.execSQL("CREATE INDEX ix_cards_sched ON cards (did, queue, due);")
            db.execSQL("CREATE INDEX ix_revlog_cid ON revlog (cid);")
            db.execSQL("CREATE INDEX ix_notes_csum ON notes (csum);")

            val confJson = JSONObject().apply {
                put("nextPos", cards.size + 1)
                put("estTimes", true)
                put("activeDecks", JSONArray().put(deckId))
                put("sortType", "noteFld")
                put("timeLim", 0)
                put("sortBackwards", false)
                put("addToCur", true)
                put("curDeck", deckId)
                put("newBury", true)
                put("newSpread", 0)
                put("dueCounts", true)
                put("curModel", modelId.toString())
                put("collapseTime", 1200)
            }.toString()

            val modelsJson = JSONObject().apply {
                put(
                    modelId.toString(),
                    JSONObject().apply {
                        put("id", modelId)
                        put("name", "بطاقاتي الأساسي")
                        put("type", 0)
                        put("mod", nowSec)
                        put("usn", -1)
                        put("sortf", 0)
                        put("did", deckId)
                        put(
                            "flds",
                            JSONArray()
                                .put(makeFieldObj("Front", 0))
                                .put(makeFieldObj("Back", 1))
                                .put(makeFieldObj("Source", 2))
                        )
                        put(
                            "tmpls",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("name", "بطاقة 1")
                                    put("ord", 0)
                                    put("qfmt", "<div dir=\"auto\">{{Front}}</div>")
                                    put(
                                        "afmt",
                                        "<div dir=\"auto\">{{FrontSide}}<hr id=answer>{{Back}}" +
                                            "{{#Source}}<br><small style=\"color:#666\">{{Source}}</small>{{/Source}}</div>"
                                    )
                                    put("bqfmt", "")
                                    put("bafmt", "")
                                    put("did", JSONObject.NULL)
                                }
                            )
                        )
                        put(
                            "css",
                            ".card { font-family: sans-serif; font-size: 20px; text-align: center; color: #182222; background-color: #ffffff; padding: 16px; }"
                        )
                        put("tags", JSONArray())
                        put("req", JSONArray().put(JSONArray().put(0).put("any").put(JSONArray().put(0))))
                    }
                )
            }.toString()

            val decksJson = JSONObject().apply {
                put("1", makeDeckObj(1L, "Default", nowSec))
                put(deckId.toString(), makeDeckObj(deckId, deck.title.ifBlank { "بطاقاتي" }, nowSec))
            }.toString()

            val dconfJson = JSONObject().apply {
                put(
                    "1",
                    JSONObject().apply {
                        put("id", 1)
                        put("name", "Default")
                        put("mod", nowSec)
                        put("usn", 0)
                        put("maxTaken", 60)
                        put("autoplay", true)
                        put("timer", 0)
                        put("replayq", true)
                        put(
                            "new",
                            JSONObject().apply {
                                put("bury", true)
                                put("delays", JSONArray().put(1).put(10))
                                put("initialFactor", 2500)
                                put("ints", JSONArray().put(1).put(4).put(7))
                                put("order", 1)
                                put("perDay", 20)
                            }
                        )
                        put(
                            "rev",
                            JSONObject().apply {
                                put("bury", true)
                                put("ease4", 1.3)
                                put("fuzz", 0.05)
                                put("ivlFct", 1)
                                put("maxIvl", 36500)
                                put("perDay", 100)
                            }
                        )
                        put(
                            "lapse",
                            JSONObject().apply {
                                put("delays", JSONArray().put(10))
                                put("leechAction", 0)
                                put("leechFails", 8)
                                put("minInt", 1)
                                put("mult", 0)
                            }
                        )
                    }
                )
            }.toString()

            db.execSQL(
                "INSERT INTO col VALUES (1, ?, ?, ?, 11, 0, 0, 0, ?, ?, ?, ?, '{}')",
                arrayOf<Any>(nowSec, nowMs, nowMs, confJson, modelsJson, decksJson, dconfJson)
            )

            db.beginTransaction()
            try {
                cards.forEachIndexed { idx, card ->
                    val noteId = nowMs + idx * 2L
                    val cardId = noteId + 1L
                    val sourceParts = buildList {
                        add(deck.originalFileName)
                        add("ص ${card.sourcePage}")
                        if (!card.sourceSection.isNullOrBlank()) add(card.sourceSection)
                    }.joinToString(" • ")

                    val flds = listOf(
                        escapeHtmlBasic(card.front),
                        escapeHtmlBasic(card.back),
                        escapeHtmlBasic(sourceParts)
                    ).joinToString(FIELD_SEPARATOR)

                    val tagList = buildList {
                        add("bataqati")
                        add(card.type.key)
                        add(card.difficulty.key)
                        if (card.isFavorite) add("favorite")
                    }
                    val tags = " " + tagList.joinToString(" ") + " "
                    val guid = sha1Short("${deck.id}:${card.id}")
                    val csum = fieldChecksum(card.front)

                    db.execSQL(
                        "INSERT INTO notes VALUES (?, ?, ?, ?, -1, ?, ?, ?, ?, 0, '')",
                        arrayOf<Any>(noteId, guid, modelId, nowSec, tags, flds, card.front, csum)
                    )

                    val isKnown = card.recallStatus == RecallStatus.KNOWN
                    val cardType = if (isKnown) 2 else 0
                    val cardQueue = if (isKnown) 2 else 0
                    val ivl = if (isKnown) (card.reviewCount.coerceAtLeast(1) * 3) else 0
                    db.execSQL(
                        "INSERT INTO cards VALUES (?, ?, ?, 0, ?, -1, ?, ?, ?, ?, 2500, ?, 0, 0, 0, 0, 0, '')",
                        arrayOf<Any>(cardId, noteId, deckId, nowSec, cardType, cardQueue, idx + 1, ivl, card.reviewCount)
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } finally {
            db.close()
        }
    }

    private fun makeFieldObj(name: String, ord: Int): JSONObject = JSONObject().apply {
        put("name", name)
        put("ord", ord)
        put("sticky", false)
        put("rtl", true)
        put("font", "Arial")
        put("size", 20)
        put("media", JSONArray())
    }

    private fun makeDeckObj(id: Long, name: String, modSec: Long): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("mod", modSec)
        put("usn", -1)
        put("lrnToday", JSONArray().put(0).put(0))
        put("revToday", JSONArray().put(0).put(0))
        put("newToday", JSONArray().put(0).put(0))
        put("timeToday", JSONArray().put(0).put(0))
        put("collapsed", false)
        put("browserCollapsed", false)
        put("desc", "تم التصدير من تطبيق بطاقاتي المحلي")
        put("dyn", 0)
        put("conf", 1)
        put("extendNew", 0)
        put("extendRev", 0)
    }

    private fun escapeHtmlBasic(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\r\n", "<br>")
            .replace("\n", "<br>")
    }

    private fun fieldChecksum(field: String): Long {
        val digest = MessageDigest.getInstance("SHA-1").digest(field.toByteArray(Charsets.UTF_8))
        var result = 0L
        for (i in 0 until 4) {
            result = (result shl 8) or (digest[i].toLong() and 0xFFL)
        }
        return result
    }

    private fun sha1Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.take(6).joinToString("") { "%02x".format(it) }
    }
}
