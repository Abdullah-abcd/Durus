package com.durus.app.data.translate

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.durus.app.net.Http
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.FormBody
import org.json.JSONArray

/**
 * Video titles in French or English, for every video (new ones too), as they appear on screen.
 *
 * - Free: Google Translate's public web endpoint (good quality for Arabic).
 * - Fast and light: titles are sent in groups, and every translation is kept on the phone forever,
 *   so a title is translated only once.
 * - Never breaks the app: if the service fails, the original title is shown and we try again later.
 */
object TitleTranslator {
    /** null = original titles. */
    private val _language = MutableStateFlow<String?>(null)
    val language: StateFlow<String?> = _language.asStateFlow()

    /** original title -> translated title, for the current language. */
    private val _translations = MutableStateFlow<Map<String, String>>(emptyMap())
    val translations: StateFlow<Map<String, String>> = _translations.asStateFlow()

    private lateinit var db: SQLiteDatabase
    private lateinit var scope: CoroutineScope
    private val pending = LinkedHashSet<String>()
    private var job: Job? = null
    private var pauseUntil = 0L

    fun init(database: SQLiteDatabase, io: CoroutineScope, lang: String?) {
        db = database
        scope = io
        // Translations made before the glossary (names translated word for word): made again once.
        cleaned = io.launch { forgetOldTranslations() }
        _language.value = lang
    }

    private var cleaned: Job? = null

    private fun forgetOldTranslations() {
        runCatching {
            val v = db.rawQuery("SELECT v FROM kv WHERE k = 'tr_glossary'", null).use { if (it.moveToFirst()) it.getString(0) else null }
            if (v != "1") {
                db.delete("translations", null, null)
                db.execSQL("INSERT OR REPLACE INTO kv(k, v) VALUES('tr_glossary', '1')")
            }
        }
    }

    fun setLanguage(lang: String?) {
        if (lang == _language.value) return
        synchronized(pending) { pending.clear() }
        _translations.value = emptyMap()
        _language.value = lang
    }

    private val _retry = kotlinx.coroutines.flow.MutableStateFlow(0)
    /** Changes when titles that failed may be asked again (by the screens still showing them). */
    val retry: kotlinx.coroutines.flow.StateFlow<Int> = _retry

    /** Asks for the translation of a title shown on screen (cheap to call often). */
    fun request(title: String) {
        if (_language.value == null || title.isBlank() || title in _translations.value) return
        synchronized(pending) { if (!pending.add(title)) return }
        if (job?.isActive != true) job = scope.launch {
            cleaned?.join()
            delay(250) // gather the titles of the whole screen into one request
            while (true) {
                val lang = _language.value ?: break
                val batch = synchronized(pending) {
                    val list = ArrayList<String>()
                    var chars = 0
                    val it = pending.iterator()
                    while (it.hasNext() && list.size < 40 && chars < 3500) {
                        val t = it.next(); list += t; chars += t.length; it.remove()
                    }
                    list
                }
                if (batch.isEmpty()) break
                // Service busy: drop them for now; a bit later, only the titles still on screen ask again
                // (no use translating what the user scrolled past).
                val ok = runCatching { process(batch, lang) }.getOrDefault(false)
                if (!ok) {
                    synchronized(pending) { pending.clear() }
                    scope.launch {
                        delay((pauseUntil - System.currentTimeMillis()).coerceIn(15_000, 90_000))
                        _retry.value++
                    }
                    break
                }
            }
        }
    }

    private fun process(batch: List<String>, lang: String): Boolean {
        val found = HashMap<String, String>()
        batch.forEach { t -> cached(lang, t)?.let { found[t] = it } }
        val missing = batch.filter { it !in found }
        var ok = true
        if (missing.isNotEmpty()) {
            val result = if (System.currentTimeMillis() > pauseUntil) runCatching { translate(missing, lang) }.getOrNull() else null
            if (result == null) {
                if (System.currentTimeMillis() > pauseUntil) pauseUntil = System.currentTimeMillis() + 60_000
                ok = false
            }
            result?.forEach { (src, dst) -> store(lang, src, dst); found[src] = dst }
        }
        if (found.isNotEmpty() && _language.value == lang) _translations.value = _translations.value + found
        return ok
    }

    /** Translates lines in one request (same order), or null if the service failed. */
    fun translateLines(lines: List<String>, lang: String): List<String>? = runCatching {
        val got = call(lines.joinToString("\n"), lang).split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        if (got.size == lines.size) got else lines.map { call(it, lang).trim() }
    }.getOrNull()

    private fun translate(titles: List<String>, lang: String): Map<String, String> {
        // Names of books and scholars are put in Latin letters before translating, so the translator keeps
        // them ("an-Nawawi", "Ibn 'Uthaymin") instead of translating them word for word.
        val glossary = Glossary.forLang(lang)
        val clean = titles.map { Glossary.apply(it.replace('\n', ' ').trim(), glossary) }
        val lines = call(clean.joinToString("\n"), lang).split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size == titles.size) return titles.zip(lines).toMap()
        // The lines did not come back one for one: translate them one by one instead.
        return titles.zip(clean).mapNotNull { (t, c) -> runCatching { t to call(c, lang).trim().ifEmpty { t } }.getOrNull() }.toMap()
            .ifEmpty { throw java.io.IOException("no translation") }
    }

    private fun call(text: String, lang: String): String {
        val request = okhttp3.Request.Builder()
            .url("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$lang&dt=t")
            .header("User-Agent", Http.USER_AGENT)
            .post(FormBody.Builder().add("q", text).build())
            .build()
        val body = Http.client.newCall(request).execute().use { r ->
            if (!r.isSuccessful) throw java.io.IOException("HTTP ${r.code}")
            r.body?.string().orEmpty()
        }
        val parts = JSONArray(body).getJSONArray(0)
        return buildString { for (i in 0 until parts.length()) append(parts.getJSONArray(i).optString(0)) }
    }

    private fun cached(lang: String, src: String): String? =
        db.rawQuery("SELECT dst FROM translations WHERE lang = ? AND src = ?", arrayOf(lang, src))
            .use { if (it.moveToFirst()) it.getString(0) else null }

    private fun store(lang: String, src: String, dst: String) {
        db.insertWithOnConflict("translations", null,
            ContentValues().apply { put("lang", lang); put("src", src); put("dst", dst) },
            SQLiteDatabase.CONFLICT_REPLACE)
    }
}

/** Arabic proper names → their usual Latin form, applied to titles before machine translation. */
object Glossary {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, List<Pair<String, String>>>()

    fun forLang(lang: String): List<Pair<String, String>> = cache.getOrPut(lang) {
        val out = ArrayList<Pair<String, String>>()
        // Books: the whole name, in the user's language (e.g. "Les quarante hadiths de an-Nawawi").
        com.durus.app.data.islamic.Book.entries.forEach { b ->
            val name = when (lang) { "fr" -> b.title.fr; "en" -> b.title.en; else -> null } ?: return@forEach
            out += b.arabic to "« $name »"
        }
        // Scholars: their Arabic name → the short Latin name everybody knows.
        val dir = com.durus.app.core.AppGraph.scholars
        dir.all.forEach { latin ->
            val ar = dir.get(latin)?.nameAr?.trim() ?: return@forEach
            if (ar.length < 6) return@forEach
            val short = if ("(" in latin) latin.substringAfter("(").substringBefore(")") else latin
            out += ar to short
        }
        // Words that are names, never to be translated.
        out += listOf("النووية" to "an-Nawawi", "النووي" to "an-Nawawi", "ابن تيمية" to "Ibn Taymiyya", "ابن القيم" to "Ibn al-Qayyim",
            "البخاري" to "al-Bukhari", "مسلم" to "Muslim", "ابن باز" to "Ibn Baz", "ابن عثيمين" to "Ibn 'Uthaymin", "العثيمين" to "al-'Uthaymin",
            "الألباني" to "al-Albani", "الفوزان" to "al-Fawzan", "السعدي" to "as-Sa'di", "محمد بن عبد الوهاب" to "Muhammad ibn 'Abd al-Wahhab")
        // Longest first, so a full name wins over a part of it.
        out.sortedByDescending { it.first.length }
    }

    fun apply(text: String, glossary: List<Pair<String, String>>): String {
        var t = text
        for ((ar, latin) in glossary) if (ar in t) t = t.replace(Regex("(?<![\\p{L}])" + Regex.escape(ar) + "(?![\\p{L}])"), " $latin ")
        return t.replace(Regex("\\s+"), " ").trim()
    }
}
