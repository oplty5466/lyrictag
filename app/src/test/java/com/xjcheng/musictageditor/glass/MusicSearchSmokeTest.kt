package com.xjcheng.musictageditor.glass

import com.xjcheng.musictageditor.glass.data.DirectMusicSearch
import com.xjcheng.musictageditor.glass.data.MusicScanner
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MusicSearchSmokeTest {
    @Test
    fun neteaseSearchReturnsResults() {
        val list = DirectMusicSearch.search("netease", "雨爱", 0, 5)
        assertNotNull("netease search returned null", list)
        assertTrue("netease search returned empty", list!!.isNotEmpty())
    }

    @Test
    fun qqSearchReturnsResults() {
        val list = DirectMusicSearch.search("qq", "雨爱", 0, 5)
        assertNotNull("qq search returned null", list)
        assertTrue("qq search returned empty", list!!.isNotEmpty())
    }

    @Test
    fun mediaStoreScanReturnsWithoutCrash() {
        val result = MusicScanner.scanMediaStore(RuntimeEnvironment.getApplication(), 30)
        assertNotNull(result)
        assertNotNull(result.songs)
        assertNotNull(MusicScanner.scanFilesystemOnly(RuntimeEnvironment.getApplication(), 30, HashSet()))
    }
}
