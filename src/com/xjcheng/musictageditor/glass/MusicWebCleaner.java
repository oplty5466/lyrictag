package com.xjcheng.musictageditor.glass;

import android.webkit.WebView;

/** 内置网页的展示清理逻辑：音乐详情页移除多余区块，登录/注册页隐藏回首页入口。 */
public final class MusicWebCleaner {
    private static final String HIDE_HOME_JS = "(function(){try{var o=location.origin;var as=document.querySelectorAll('a');for(var i=0;i<as.length;i++){var a=as[i];var t=(a.textContent||'').replace(/\\s+/g,'');var h=a.getAttribute('href')||'';if(t.indexOf('回首页')>=0||t.indexOf('返回首页')>=0){a.style.display='none';}if(h==='/'||h==='/index'||h===o+'/'||h.indexOf(o+'/?')===0){a.addEventListener('click',function(e){e.preventDefault();e.stopPropagation();},true);}}}catch(e){}})();";

    private static final String CLEAN_MUSIC_JS = "(function(){try{if(window.__ltMusicClean){window.__ltMusicClean();return;}window.__ltMusicClean=clean;function hide(el){if(!el||!el.style)return;el.style.setProperty('display','none','important');el.style.setProperty('visibility','hidden','important');el.style.setProperty('height','0','important');el.style.setProperty('min-height','0','important');el.style.setProperty('margin','0','important');el.style.setProperty('padding','0','important');el.style.setProperty('border','0','important');}function clean(){try{var i,el,t;var divs=document.querySelectorAll('div,a,h1,header,section');for(i=0;i<divs.length;i++){el=divs[i];if(el.children.length===0&&(el.textContent||'').trim()==='24bit无损'){var box=el.closest('.mb-30x')||el.parentElement;hide(box||el);}}var inp=document.querySelector(\"input[placeholder*='歌曲']\");if(inp){var b=inp.closest('.border')||inp.parentElement;if(b){var par=b.parentElement;hide(b);if(par&&par.children.length<=2)hide(par);}}var chicken=document.querySelectorAll(\"img[src*='chicken']\");for(i=0;i<chicken.length;i++)hide(chicken[i]);var badges=document.querySelectorAll('div.absolute.top-10x.left-10x');for(i=0;i<badges.length;i++){if(/无损|母带|FLAC|MP3|MB|品质|Hires/i.test(badges[i].textContent||''))hide(badges[i]);}var nodes=document.querySelectorAll('div,span,p,a');for(i=0;i<nodes.length;i++){el=nodes[i];if(el.children.length>0)continue;t=(el.textContent||'').replace(/\\s+/g,'');if(!t)continue;if(t.indexOf('无需网盘')>=0||t.indexOf('点击立即在线下载')>=0){hide(el);continue;}if(t.indexOf('点击下载歌曲后')>=0||t.indexOf('请更换浏览器或下载到本地测试')>=0){hide(el.parentElement||el);continue;}if(/^(无损音质|母带音质|至臻母带|高品质音质|高清环绕声|沉浸环绕声)/.test(t)||/^\\d+(\\.\\d+)?MB$/i.test(t)||/^(FLAC|APE|WAV|ALAC|MP3)$/i.test(t)){hide(el);}}}catch(e){}}clean();var iv=setInterval(clean,500);setTimeout(function(){clearInterval(iv);},6000);if(window.MutationObserver){try{new MutationObserver(function(){clean();}).observe(document.body,{childList:true,subtree:true});}catch(e){}}}catch(e){}})();";

    private MusicWebCleaner() {
    }

    public static void applyForMusic(WebView view, String url) {
        if (view == null || url == null) {
            return;
        }
        if (!url.contains("/music/") || url.contains("/login") || url.contains("/register")) {
            return;
        }
        try {
            view.evaluateJavascript(CLEAN_MUSIC_JS, null);
        } catch (Throwable ignored) {
        }
    }

    public static void applyForAuth(WebView view) {
        if (view == null) {
            return;
        }
        try {
            view.evaluateJavascript(HIDE_HOME_JS, null);
        } catch (Throwable ignored) {
        }
    }
}
