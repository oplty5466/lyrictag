package com.xjcheng.musictageditor.glass

import com.xjcheng.musictageditor.glass.data.FuzzyMatch
import com.xjcheng.musictageditor.glass.ui.LyricProcessor
import com.xjcheng.musictageditor.glass.data.MusicWeb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Internal4FeatureTest {
    @Test
    fun fuzzyMatch_5123_hits_51223() {
        assertTrue(FuzzyMatch.matches("5123", "51223"))
        assertTrue(FuzzyMatch.score("5123", "51223") > 0)
        assertTrue(FuzzyMatch.matches("雨爱", "雨爱 - 杨丞琳"))
        assertFalse(FuzzyMatch.matches("5123", "完全无关的歌曲"))
    }

    @Test
    fun musicWeb_qualityAndPageType() {
        assertEquals("a", MusicWeb.pageType("netease", 0))
        assertEquals("c", MusicWeb.pageType("netease", 1))
        assertEquals("b", MusicWeb.pageType("qq", 2))
        assertEquals("24bit 192kHz", MusicWeb.qualityLabel(0))
        assertEquals("24bit 96kHz", MusicWeb.qualityLabel(1))
        assertEquals("16bit 44kHz", MusicWeb.qualityLabel(2))
        assertEquals("https://www.24bit.net/music/a/123", MusicWeb.pageUrl("a", "123"))
    }

    @Test
    fun searchHistory_keepsLatestEight() {
        val ctx = RuntimeEnvironment.getApplication()
        Prefs.clearSearchHistory(ctx)
        for (i in 1..10) Prefs.addSearchHistory(ctx, "keyword-$i")
        val list = Prefs.searchHistory(ctx)
        assertEquals(8, list.size)
        assertEquals("keyword-10", list.first())
        assertFalse(list.contains("keyword-1"))
        Prefs.clearSearchHistory(ctx)
    }

    @Test
    fun lyricProcessor_mergeTranslationAndPrefs() {
        val merged = LyricProcessor.mergeTranslation(
            "[00:01.00]Hello\n[00:02.00]World",
            "[00:01.00]你好\n[00:02.00]世界",
        )
        assertTrue(merged.contains("Hello"))
        assertTrue(merged.contains("你好"))
        assertTrue(merged.contains("世界"))

        val ctx = RuntimeEnvironment.getApplication()
        val oldRemoveHeader = Prefs.lyricsRemoveHeader(ctx)
        val oldRemoveEmpty = Prefs.lyricsRemoveEmpty(ctx)
        val oldRemoveTs = Prefs.lyricsRemoveTimestamp(ctx)
        try {
            Prefs.setLyricsRemoveHeader(ctx, true)
            Prefs.setLyricsRemoveEmpty(ctx, true)
            Prefs.setLyricsRemoveTimestamp(ctx, true)
            val processed = LyricProcessor.applyPrefs(ctx, "[ti:雨爱]\n[00:01.00]第一句\n[00:02.00]\n[00:03.00]第二句")
            assertFalse(processed.contains("[ti:"))
            assertTrue(processed.contains("第一句"))
            assertFalse(processed.contains("[00:02.00]"))
            assertFalse(processed.contains("[00:03.00]"))
        } finally {
            Prefs.setLyricsRemoveHeader(ctx, oldRemoveHeader)
            Prefs.setLyricsRemoveEmpty(ctx, oldRemoveEmpty)
            Prefs.setLyricsRemoveTimestamp(ctx, oldRemoveTs)
        }
    }
}
