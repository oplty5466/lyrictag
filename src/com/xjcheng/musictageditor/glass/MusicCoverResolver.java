package com.xjcheng.musictageditor.glass;

import android.net.Uri;
import android.widget.ImageView;
import com.xjcheng.musictageditor.glass.data.CardStore;
import com.xjcheng.musictageditor.glass.ui.Thumb;

/** 音乐搜索结果封面加载策略：优先临时代理封面，失败时回退原专辑图片代理。 */
public final class MusicCoverResolver {
    private static final String PROXY_COVER = CardStore.BASE + "/api/music/cover?url=";

    private MusicCoverResolver() {
    }

    public static String fallbackProxy(String rawCover) {
        if (rawCover == null || rawCover.length() == 0) {
            return "";
        }
        String coverUrl = rawCover;
        if (coverUrl.contains("music.126.net")) {
            coverUrl = coverUrl + (coverUrl.contains("?") ? "&" : "?") + "param=120y120";
        }
        return PROXY_COVER + Uri.encode(coverUrl);
    }

    public static void load(ImageView view, String pageCover, String rawCover) {
        if (view == null) {
            return;
        }
        String fallback = fallbackProxy(rawCover);
        if (pageCover != null && pageCover.length() > 0) {
            Thumb.loadUrlWithFallback(view, pageCover, fallback);
        } else if (fallback.length() > 0) {
            Thumb.loadUrl(view, fallback);
        }
    }
}
