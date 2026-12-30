package com.xjcheng.musictageditor.glass;

import android.webkit.WebView;

/** 内置网页的展示清理逻辑：音乐详情页移除多余区块，登录/注册页隐藏并拦截所有回首页入口。 */
public final class MusicWebCleaner {
    private static final String HIDE_HOME_JS = "(function(){try{"
            + "var o=location.origin;"
            + "function hide(el){if(!el||!el.style)return;try{el.style.setProperty('display','none','important');el.style.setProperty('visibility','hidden','important');el.style.setProperty('pointer-events','none','important');el.setAttribute('data-lt-hidden','1');}catch(e){}}"
            + "function block(e){e.preventDefault();e.stopPropagation();e.stopImmediatePropagation();return false;}"
            + "function isRoot(h){if(!h)return false;h=String(h).trim();if(h===''||h==='#')return false;try{var u=new URL(h,location.href);if(u.origin!==o)return false;var p=u.pathname.replace(/\\/+$/,'');return p===''||p==='/index'||p==='/index.html'||p==='/home'||p==='/';}catch(e){return h==='/'||h==='/index';}}"
            + "function run(){try{"
            + "var nodes=document.querySelectorAll('a,button,[role=button],[onclick]');"
            + "for(var i=0;i<nodes.length;i++){var a=nodes[i];var t=(a.textContent||'').replace(/\\s+/g,'');"
            + "var h=a.getAttribute('href')||a.getAttribute('data-href')||'';"
            + "if(t.indexOf('回首页')>=0||t.indexOf('返回首页')>=0||t.indexOf('网站首页')>=0||t.indexOf('回到首页')>=0||t==='首页'||isRoot(h)){hide(a);a.addEventListener('click',block,true);}"
            + "}"
            + "var plain=document.querySelectorAll('span,div,p,li');for(var q=0;q<plain.length;q++){var el=plain[q];if(el.children.length>0)continue;var tt=(el.textContent||'').replace(/\\s+/g,'');if(tt==='首页'||tt==='回首页'||tt==='返回首页'||tt==='网站首页'||tt==='回到首页'){var p=el.closest('a,button,[onclick]');var target=p||el;hide(target);target.addEventListener('click',block,true);}}"
            + "var links=document.querySelectorAll('a');for(var j=0;j<links.length;j++){var l=links[j];try{if(isRoot(l.getAttribute('href'))||l.getAttribute('href')===o||l.getAttribute('href')===o+'/'){hide(l);l.addEventListener('click',block,true);}}catch(e){}}"
            + "var logo=document.querySelectorAll('header a,nav a,[class*=logo i],[class*=brand i]');for(var k=0;k<logo.length;k++){try{var lh=logo[k].getAttribute('href')||'';if(logo[k].tagName==='A'&&(isRoot(lh)||logo[k].querySelector('img'))){hide(logo[k]);logo[k].addEventListener('click',block,true);}}catch(e){}}"
            + "}catch(e){}}"
            + "run();try{var iv=setInterval(run,400);setTimeout(function(){clearInterval(iv);},15000);}catch(e){}"
            + "try{if(window.MutationObserver){new MutationObserver(function(){run();}).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['href','style']});}}catch(e){}"
            + "document.addEventListener('click',function(ev){try{var el=ev.target;while(el&&el!==document){if(el.tagName==='A'){var h=el.getAttribute('href')||'';var t=(el.textContent||'').replace(/\\s+/g,'');if(isRoot(h)||t.indexOf('回首页')>=0||t.indexOf('返回首页')>=0||t==='首页'){block(ev);return;}}el=el.parentElement;}}catch(e){}},true);"
            + "}catch(e){}})();";

    private static final String CLEAN_MUSIC_JS = "(function(){try{if(window.__ltMusicClean){window.__ltMusicClean();return;}window.__ltMusicClean=clean;function hide(el){if(!el||!el.style)return;el.style.setProperty('display','none','important');el.style.setProperty('visibility','hidden','important');el.style.setProperty('height','0','important');el.style.setProperty('min-height','0','important');el.style.setProperty('margin','0','important');el.style.setProperty('padding','0','important');el.style.setProperty('border','0','important');}function clean(){try{var i,el,t;var divs=document.querySelectorAll('div,a,h1,header,section');for(i=0;i<divs.length;i++){el=divs[i];if(el.children.length===0&&(el.textContent||'').trim()==='24bit无损'){var box=el.closest('.mb-30x')||el.parentElement;hide(box||el);}}var inp=document.querySelector(\"input[placeholder*='歌曲']\");if(inp){var b=inp.closest('.border')||inp.parentElement;if(b){var par=b.parentElement;hide(b);if(par&&par.children.length<=2)hide(par);}}var anyIn=document.querySelectorAll('input,textarea,form,[role=search]');for(i=0;i<anyIn.length;i++){el=anyIn[i];var b=el.closest('form')||el.closest('[role=search]')||el.parentElement;if(b){var pp=b.parentElement;if(pp&&pp!==document.body&&!pp.querySelector('img,audio,video,canvas')&&(pp.textContent||'').length<90){b=pp;}}hide(b||el);}var srch=document.querySelectorAll('button,a,span,div');for(i=0;i<srch.length;i++){el=srch[i];if(el.children.length>0)continue;t=(el.textContent||'').replace(/\\s+/g,'');if(t==='搜索'||t==='搜索歌曲'||t==='搜一下'||t==='搜歌'){var sb=el.closest('button,a')||el.parentElement;hide(sb||el);}}var sBoxes=document.querySelectorAll('[class*=search i],[id*=search i],[contenteditable=true]');for(i=0;i<sBoxes.length;i++){el=sBoxes[i];if(el.children&&el.children.length>12)continue;if(el.querySelector&&el.querySelector('img,audio,video,canvas'))continue;var sh=el.offsetHeight||0;if(sh===0||sh<240)hide(el);}var chicken=document.querySelectorAll(\"img[src*='chicken']\");for(i=0;i<chicken.length;i++)hide(chicken[i]);var badges=document.querySelectorAll('div.absolute.top-10x.left-10x');for(i=0;i<badges.length;i++){if(/无损|母带|FLAC|MP3|MB|品质|Hires/i.test(badges[i].textContent||''))hide(badges[i]);}var nodes=document.querySelectorAll('div,span,p,a');for(i=0;i<nodes.length;i++){el=nodes[i];if(el.children.length>0)continue;t=(el.textContent||'').replace(/\\s+/g,'');if(!t)continue;if(t.indexOf('无需网盘')>=0||t.indexOf('点击立即在线下载')>=0){hide(el);continue;}if(t.indexOf('点击下载歌曲后')>=0||t.indexOf('请更换浏览器或下载到本地测试')>=0){hide(el.parentElement||el);continue;}if(/^(无损音质|母带音质|至臻母带|高品质音质|高清环绕声|沉浸环绕声)/.test(t)||/^\\d+(\\.\\d+)?MB$/i.test(t)||/^(FLAC|APE|WAV|ALAC|MP3)$/i.test(t)){hide(el);}}}catch(e){}}clean();var iv=setInterval(clean,500);setTimeout(function(){clearInterval(iv);},8000);if(window.MutationObserver){try{new MutationObserver(function(){clean();}).observe(document.body,{childList:true,subtree:true});}catch(e){}}}catch(e){}})();";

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
