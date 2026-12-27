package com.dsh.circlewords

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Rect
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class DictEntry(
    val word: String,
    val zh: String,
    val tag: String,
    val bnc: Int,
    val frq: Int,
    val zipf: Double
)

data class WordCandidate(
    val display: String,
    val base: String,
    val box: Rect,
    val lineText: String,
    val entry: DictEntry,
    val score: Double
)

data class Pick(
    val word: String,
    val base: String,
    val box: Rect,
    val label: String,
    val gloss: String,
    val score: Double
)

/**
 * 选词策略接口。
 *
 * 现在的实现是 RuleWordPicker（离线词频/考试标签规则）。
 * 之后接 AI 时，实现一个 AiWordPicker：
 *   - 用 engine.collectCandidates() 拿候选词、所在行文本和词典信息；
 *   - 调用在线/本地模型挑选并生成 label/gloss；
 *   - 失败时回退到 engine.rulePick(candidates)。
 */
interface WordPicker {
    suspend fun pick(
        engine: WordEngine,
        candidates: List<WordCandidate>,
        wordCount: Int
    ): List<Pick>
}

object RuleWordPicker : WordPicker {
    override suspend fun pick(
        engine: WordEngine,
        candidates: List<WordCandidate>,
        wordCount: Int
    ): List<Pick> = engine.rulePick(candidates, wordCount)
}

class WordEngine(context: Context) {
    private val db: SQLiteDatabase

    init {
        val target = File(context.filesDir, "ecdict.db")
        val versionFile = File(context.filesDir, "ecdict.version")
        val version = if (versionFile.exists()) versionFile.readText() else ""
        if (!target.exists() || version != DB_VERSION) {
            context.assets.open("ecdict.db").use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            versionFile.writeText(DB_VERSION)
        }
        db = SQLiteDatabase.openDatabase(
            target.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
    }

    fun close() {
        db.close()
    }

    fun select(tokens: List<OcrToken>): List<Pick> {
        return rulePick(collectCandidates(tokens))
    }

    fun collectCandidates(tokens: List<OcrToken>): List<WordCandidate> {
        val heights = tokens.map { it.box.height() }.filter { it in 8..80 }.sorted()
        val lineHeight = if (heights.isEmpty()) 0f else heights[heights.size / 2].toFloat()

        val bestByBase = HashMap<String, WordCandidate>()
        for (token in tokens) {
            val display = cleanDisplay(token.text) ?: continue
            if (display.length < 4) continue
            var lower = display.lowercase(Locale.ROOT)
            if (lower.endsWith("'s")) lower = lower.dropLast(2)
            if (lower.length < 4) continue
            if (STOP_WORDS.contains(lower)) continue

            val entry = lookup(lower) ?: continue
            if (entry.zipf <= 0.0) continue
            if (entry.zipf > MAX_ZIPF) continue
            if (display.length <= 4 && entry.tag.isBlank()) continue
            if (display.firstOrNull()?.isUpperCase() == true && entry.tag.isBlank()) continue

            val box = token.box
            if (lineHeight > 0f) {
                if (box.height() > lineHeight * 1.9f) continue
                val maxWidth = max(lineHeight * 4.2f, display.length * lineHeight * 1.05f)
                if (box.width() > maxWidth) continue
            }

            val score = score(display, entry)
            val candidate = WordCandidate(
                display = display,
                base = entry.word,
                box = Rect(box),
                lineText = token.lineText,
                entry = entry,
                score = score
            )
            val old = bestByBase[entry.word]
            if (old == null || score > old.score) {
                bestByBase[entry.word] = candidate
            }
        }

        return bestByBase.values.sortedByDescending { it.score }
    }

    fun rulePick(
        candidates: List<WordCandidate>,
        wordCount: Int = TARGET_WORDS
    ): List<Pick> {
        return candidates
            .take(wordCount.coerceIn(1, MAX_WORDS))
            .sortedWith(compareBy<WordCandidate> { it.box.top }.thenBy { it.box.left })
            .map { c ->
                val (label, gloss) = makeLabelAndGloss(c.display, c.entry)
                Pick(
                    word = c.display,
                    base = c.base,
                    box = c.box,
                    label = label,
                    gloss = gloss,
                    score = c.score
                )
            }
    }

    fun applyLevel(candidates: List<WordCandidate>, level: VocabLevel): List<WordCandidate> {
        val tag = level.tag ?: return candidates
        val matching = ArrayList<WordCandidate>()
        val others = ArrayList<WordCandidate>()
        for (candidate in candidates) {
            val tags = candidate.entry.tag.split(' ').filter { it.isNotBlank() }.toSet()
            if (tag in tags) matching.add(candidate) else others.add(candidate)
        }
        matching.sortByDescending { it.score }
        others.sortByDescending { it.score }
        return matching + others
    }

    private fun cleanDisplay(raw: String): String? {
        var s = raw.trim().replace('’', '\'')
        s = s.trimStart { !it.isLetter() }.trimEnd { !it.isLetter() }
        if (s.isEmpty() || !WORD_RE.matches(s)) return null
        return s
    }

    private fun score(word: String, entry: DictEntry): Double {
        val ranks = listOf(entry.bnc, entry.frq).filter { it > 0 }
        val rankPart = if (ranks.isEmpty()) {
            0.0
        } else {
            ((ranks.minOrNull()!! - 1500) / 40000.0).coerceIn(0.0, 1.0)
        }
        val tags = entry.tag.split(' ').filter { it.isNotBlank() }.toSet()
        val tagBonus = TAG_BONUS.filterKeys { it in tags }.values.sum()
        return max(0.0, 5.2 - entry.zipf) * 1.8 +
            rankPart +
            min(word.length, 14) * 0.06 +
            tagBonus
    }

    private fun lookup(lower: String): DictEntry? {
        db.rawQuery(
            "SELECT word, zh, bnc, frq, tag, zipf FROM words WHERE word = ? LIMIT 1",
            arrayOf(lower)
        ).use { c ->
            if (c.moveToFirst()) {
                return DictEntry(
                    word = c.getString(0),
                    zh = c.getString(1) ?: "",
                    bnc = c.getInt(2),
                    frq = c.getInt(3),
                    tag = c.getString(4) ?: "",
                    zipf = c.getDouble(5)
                )
            }
        }

        var base: String? = null
        var formZipf = 0.0
        db.rawQuery(
            "SELECT base, zipf FROM forms WHERE form = ? LIMIT 1",
            arrayOf(lower)
        ).use { c ->
            if (c.moveToFirst()) {
                base = c.getString(0)
                formZipf = c.getDouble(1)
            }
        }
        val baseWord = base ?: return null
        db.rawQuery(
            "SELECT word, zh, bnc, frq, tag, zipf FROM words WHERE word = ? LIMIT 1",
            arrayOf(baseWord)
        ).use { c ->
            if (c.moveToFirst()) {
                val baseZipf = c.getDouble(5)
                return DictEntry(
                    word = c.getString(0),
                    zh = c.getString(1) ?: "",
                    bnc = c.getInt(2),
                    frq = c.getInt(3),
                    tag = c.getString(4) ?: "",
                    zipf = if (formZipf > 0.0) formZipf else baseZipf
                )
            }
        }
        return null
    }

    private fun makeLabelAndGloss(word: String, entry: DictEntry): Pair<String, String> {
        val cleaned = entry.zh
            .replace(Regex("\\[[^\\]]*\\]"), "")
            .replace("\n", "；")
            .replace("；；", "；")
            .trim()
        if (cleaned.isEmpty()) return Pair(word, entry.tag)

        val groups = LinkedHashMap<String, MutableList<String>>()
        var lastPos: String? = null
        for (rawSegment in cleaned.split('；', ';')) {
            val segment = rawSegment.trim()
            if (segment.isEmpty()) continue
            val match = POS_RE.find(segment)
            if (match != null) {
                val pos = normalizePos(match.groupValues[1])
                val meanings = match.groupValues[2]
                    .split(',', '，', '、')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (meanings.isNotEmpty()) {
                    groups.getOrPut(pos) { mutableListOf() }.addAll(meanings)
                    lastPos = pos
                }
            } else {
                val meanings = segment
                    .split(',', '，', '、')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (meanings.isNotEmpty()) {
                    groups.getOrPut(lastPos ?: "") { mutableListOf() }.addAll(meanings)
                }
            }
        }

        if (groups.isEmpty()) {
            return Pair(cleaned.take(6), cleaned.take(80))
        }

        val posList = groups.keys.toList()
        val firstPos = posList[0]
        val firstMeanings = groups[firstPos] ?: emptyList()
        val label = (firstMeanings.firstOrNull() ?: word).take(6)

        val glossParts = ArrayList<String>()
        val firstTake = firstMeanings.take(3)
        if (firstTake.isNotEmpty()) {
            val prefix = if (firstPos.isNotBlank()) "$firstPos " else ""
            glossParts.add(prefix + firstTake.joinToString("；"))
        }
        if (posList.size > 1) {
            val secondPos = posList[1]
            val secondTake = groups[secondPos]?.take(2) ?: emptyList()
            if (secondTake.isNotEmpty()) {
                val prefix = if (secondPos.isNotBlank()) "$secondPos " else ""
                glossParts.add(prefix + secondTake.joinToString("；"))
            }
        }
        var gloss = glossParts.joinToString("；").trim()
        if (gloss.length > 80) gloss = gloss.take(79) + "…"
        return Pair(label, gloss.ifBlank { word })
    }

    private fun normalizePos(pos: String): String = when (pos.lowercase(Locale.ROOT)) {
        "a." -> "adj."
        "ad." -> "adv."
        "adj." -> "adj."
        "adv." -> "adv."
        "v.", "vt.", "vi." -> "v."
        "n." -> "n."
        else -> pos
    }

    companion object {
        private const val DB_VERSION = "1"
        private const val MAX_ZIPF = 5.2
        private const val TARGET_WORDS = 12
        private const val MAX_WORDS = 30
        private val WORD_RE = Regex("[A-Za-z]+(?:['-][A-Za-z]+)*")
        private val POS_RE = Regex("^([A-Za-z]+\\.)\\s*(.*)$")
        private val TAG_BONUS = mapOf(
            "zk" to 0.3,
            "gk" to 0.45,
            "cet4" to 0.2,
            "cet6" to 0.45,
            "ky" to 0.2,
            "toefl" to 0.12,
            "ielts" to 0.12,
            "gre" to 0.2
        )
        private val STOP_WORDS = setOf(
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
            "january", "february", "march", "april", "may", "june", "july", "august",
            "september", "october", "november", "december",
            "moscow", "chicago", "munich", "london", "paris", "beijing", "shanghai",
            "china", "america", "english", "charles", "lucia"
        )
    }
}
