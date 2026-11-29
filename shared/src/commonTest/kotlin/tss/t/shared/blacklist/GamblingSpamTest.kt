package tss.t.shared.blacklist

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamblingSpamTest {

    @Test
    fun foldRemovesVietnameseDiacritics() {
        assertEquals("game bai doi thuong", GamblingSpam.fold("Game Bài Đổi Thưởng"))
        // Decomposed input (base letter + combining mark) folds the same way.
        assertEquals("tai xiu", GamblingSpam.fold("Tài Xỉu"))
    }

    @Test
    fun blocksCasinoTitlesAndNames() {
        listOf(
            "68 Game Bài đổi thưởng uy tín",
            "GO88 - Cổng game quốc tế",
            "Link vào JUN88 mới nhất",
            "123B - Link trang chủ",
            "NOHU CAT nổ hũ",
            "Soi kèo nhà cái hôm nay",
            "Tài Xỉu online",
            "rikvip club",
            "Kubet Official",
            "Live Casino Việt Nam",
        ).forEach { assertTrue(GamblingSpam.looksLikeGambling(it), it) }
    }

    @Test
    fun keepsOrdinaryShowsInEveryLanguage() {
        listOf(
            "Lo de siempre",
            "Safe Bet",
            "B-52 bomber history",
            "Interview 123b with the founder",
            "Debet dan kredit untuk pemula",
            "Chuyện Cà Phê",
            "Tâm sự cùng người lạ",
            "Ngoài lề: nhà cửa và cuộc sống",
            "The Daily",
            "Thể thao 247",
            null,
            "",
        ).forEach { assertFalse(GamblingSpam.looksLikeGambling(it), it.toString()) }
    }

    @Test
    fun shortBrandsOnlyAtTheStart() {
        assertTrue(GamblingSpam.looksLikeGambling("M88 nhận thưởng"))
        assertFalse(GamblingSpam.looksLikeGambling("Podcast về xe M88"))
        // "debet" itself is ignored in titles; the spam is still caught by its phrases.
        assertTrue(GamblingSpam.looksLikeGambling("Debet: link vào"))
        assertTrue(GamblingSpam.hostLooksLikeGambling("https://debet.fun/feed"))
    }

    @Test
    fun blocksCasinoHosts() {
        assertTrue(GamblingSpam.hostLooksLikeGambling("https://jun88.zone/feed.xml"))
        assertTrue(GamblingSpam.hostLooksLikeGambling("https://www.go88vn.app/rss"))
        assertTrue(GamblingSpam.hostLooksLikeGambling("https://123b.community/podcast"))
        assertTrue(GamblingSpam.hostLooksLikeGambling("http://user@b52.club:8080/x"))
        assertFalse(GamblingSpam.hostLooksLikeGambling("https://feeds.megaphone.fm/abc123b"))
        assertFalse(GamblingSpam.hostLooksLikeGambling("https://anchor.fm/s/123b/podcast/rss"))
        assertFalse(GamblingSpam.hostLooksLikeGambling("not a url"))
        assertFalse(GamblingSpam.hostLooksLikeGambling(null))
    }
}
