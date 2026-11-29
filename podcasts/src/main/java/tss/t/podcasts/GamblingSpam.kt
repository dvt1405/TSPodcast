package tss.t.podcasts

/**
 * Casino / "game bài" spam that the Remote Config lists miss: PodcastIndex keeps receiving
 * Vietnamese gambling feeds under ever-new brands and domains (go88, 68 Game Bài, jun88, kuwin,
 * rikvip, b52club, 789bet, 123b…). Matches brand names and gambling phrases in a title, author or
 * owner name (Vietnamese diacritics removed) and brand names in a feed/website host.
 *
 * Ported from the retired web app (`web/src/lib/blacklist.ts`, removed in eabd900), a copy of the
 * shared/iOS `tss.t.shared.blacklist.GamblingSpam` (keep both in sync; Android does not depend on
 * `:shared`). Changes from the web, because the
 * apps list shows in 15 languages:
 * - phrases "bet", "lo de" (Spanish "lo de siempre"), "ca do" and "cado" dropped;
 * - "debet" (Indonesian/Polish "debit") only as a whole host label, never in titles.
 *
 * Applied to titles and names only, never to descriptions (a news show may mention a casino).
 */
object GamblingSpam {

    /** Brands only casinos use: matched anywhere, also inside a domain name. */
    private val BRANDS = listOf(
        "go88", "sunwin", "hitclub", "b52club", "789club", "789bet", "789win", "rikvip", "kuwin", "jun88",
        "new88", "hi88", "f8bet", "shbet", "8xbet", "fb88", "kubet", "mb66", "okvip", "33win", "nohu88",
        "sv388", "v9bet", "vn88", "8kbet", "ae888", "man88", "five88", "bong88", "188bet",
        "typhu88", "tf88", "yo88", "gemwin", "may88", "98win", "ok365", "abc8", "qh88", "vin777",
        "68gamebai", "68gb", "gamebai", "keonhacai", "nhacai", "cacuoc", "cakhiatv", "taixiu", "xocdia",
        "nohu", "soikeo", "doithuong", "dafabet", "12bet", "m88", "w88", "zbet", "bk8", "123bet", "123b", "b52",
    )

    /**
     * Short or ambiguous brands ("Interview 123b", "B-52 bomber"): only at the very start of a
     * title or name ("123B - Link…", "NOHU CAT") or as a whole host label.
     */
    private val WORD_ONLY = setOf("nohu", "m88", "w88", "zbet", "bk8", "123b", "b52", "abc8", "12bet")

    /** Whole host labels only: "debet" is also Indonesian/Polish for "debit" in titles. */
    private val HOST_LABELS = WORD_ONLY + "debet"

    /** Gambling phrases, diacritics removed, matched as whole words. */
    private val PHRASES = listOf(
        "game bai", "doi thuong", "tai xiu", "no hu", "xoc dia", "danh de", "soi keo", "keo nha cai",
        "nha cai", "ca cuoc", "casino", "baccarat", "slot game", "ban ca doi thuong", "cong game",
        "link vao", "link trang chu", "dang ky nhan", "khuyen mai nap",
    )

    private val brandAnywhere = BRANDS.filterNot { it in WORD_ONLY }
    // Brands and phrase words are plain [a-z0-9], so they need no regex escaping.
    private val brandAtStart = WORD_ONLY.map { Regex("^\\s*$it([^a-z0-9]|$)") }
    private val phraseWords = PHRASES.map { phrase ->
        val body = phrase.split(' ').joinToString("[\\s._-]+")
        Regex("(^|[^a-z0-9])$body([^a-z0-9]|$)")
    }

    /** Whether a title, author or owner name looks like casino spam. */
    fun looksLikeGambling(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val folded = fold(text)
        val compact = folded.filter { it in 'a'..'z' || it in '0'..'9' }
        return brandAnywhere.any { compact.contains(it) } ||
            brandAtStart.any { it.containsMatchIn(folded) } ||
            phraseWords.any { it.containsMatchIn(folded) }
    }

    /** Whether the host of [url] (feed or website) belongs to a casino brand. */
    fun hostLooksLikeGambling(url: String?): Boolean {
        val host = hostOf(url) ?: return false
        val compact = host.filter { it in 'a'..'z' || it in '0'..'9' }
        return brandAnywhere.any { compact.contains(it) } || host.split('.').any { it in HOST_LABELS }
    }

    /** Lowercase host of an http(s) URL, or null. */
    internal fun hostOf(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val rest = url.trim().substringAfter("://", missingDelimiterValue = "")
        if (rest.isEmpty()) return null
        val host = rest.substringBefore('/').substringBefore('?').substringBefore('#')
            .substringAfterLast('@').substringBefore(':').lowercase()
        return host.takeIf { it.isNotEmpty() }
    }

    /** Lowercase, Vietnamese diacritics removed (đ → d), combining marks dropped. */
    internal fun fold(text: String): String {
        val out = StringBuilder(text.length)
        for (c in text.lowercase()) {
            if (c in '̀'..'ͯ') continue
            out.append(FOLD[c] ?: c)
        }
        return out.toString()
    }

    private val FOLD: Map<Char, Char> = buildMap {
        mapOf(
            'a' to "àáạảãâầấậẩẫăằắặẳẵ",
            'e' to "èéẹẻẽêềếệểễ",
            'i' to "ìíịỉĩ",
            'o' to "òóọỏõôồốộổỗơờớợởỡ",
            'u' to "ùúụủũưừứựửữ",
            'y' to "ỳýỵỷỹ",
            'd' to "đ",
        ).forEach { (base, marked) -> marked.forEach { put(it, base) } }
    }
}
