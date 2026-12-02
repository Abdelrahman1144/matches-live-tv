package com.abdo.livetv;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/* Loads Yallakora matches-center in a hidden real WebView (passes Cloudflare like a browser),
   then extracts the matches with JS and returns them as a JSON string. */
public class YkWeb {
    public interface StrCb { void got(String jsonArrayText); }

    static final String JS =
      "(function(){var html=document.documentElement.outerHTML;"
      + "var clean=function(s){return (s||'').replace(/<[^>]+>/g,' ').replace(/\\s+/g,' ').trim();};"
      + "var text=function(s,from,to){var i=s.indexOf(from);if(i<0)return '';var j=s.indexOf(to,i+from.length);return j<0?'':s.substring(i+from.length,j);};"
      + "var all=function(s,from,to){var r=[];var i=0;while(true){i=s.indexOf(from,i);if(i<0)break;var j=s.indexOf(to,i+from.length);if(j<0)break;r.push(s.substring(i+from.length,j));i=j+to.length;}return r;};"
      + "var attr=function(s,key){var i=s.indexOf(key);if(i<0)return '';var j=s.indexOf('\"',i+key.length);return j<0?'':s.substring(i+key.length,j);};"
      + "var heads=[];var hp=0;"
      + "while(true){hp=html.indexOf('tourTitle',hp);if(hp<0)break;var h2=html.indexOf('<h2>',hp);if(h2>=0&&h2-hp<1500){var h2e=html.indexOf('</h2>',h2);if(h2e>0){heads.push({pos:hp,name:clean(html.substring(h2+4,h2e))});}}hp+=9;}"
      + "var out=[];var mp=0;"
      + "while(true){mp=html.indexOf('livescorematchid=\"',mp);if(mp<0)break;var end=html.indexOf('livescorematchid=\"',mp+18);if(end<0)end=Math.min(html.length,mp+6000);var blk=html.substring(mp,end);"
      + "var ta=blk.indexOf('teams teamA');var tb=blk.indexOf('teams teamB');"
      + "if(ta<0||tb<0){mp+=18;continue;}"
      + "var status=text(blk,'matchStatus','</span>');var sp=status.indexOf('<span>');if(sp>=0)status=clean(status.substring(sp+6));"
      + "var lg='';for(var hi=0;hi<heads.length;hi++){if(heads[hi].pos<mp)lg=heads[hi].name;else break;}"
      + "var mr=blk.indexOf('MResult');var scoreH='';var scoreA='';var time='';"
      + "if(mr>=0){var seg=blk.substring(mr,Math.min(blk.length,mr+800));var sc=all(seg,'class=\"score\">','</span>');if(sc.length>=2){scoreH=clean(sc[0]);scoreA=clean(sc[1]);}time=clean(text(seg,'class=\"time\">','</span>'));}"
      + "var hl=attr(blk.substring(ta),'src=\"').replace(/\\\\/g,'/');var al=attr(blk.substring(tb),'src=\"').replace(/\\\\/g,'/');"
      + "out.push({league:lg,channel:clean(text(blk,'channel icon-channel\">','</div>')),round:clean(text(blk,'class=\"date\">','</div>')),status:status,home:clean(text(blk.substring(ta),'<p>','</p>')),away:clean(text(blk.substring(tb),'<p>','</p>')),homeLogo:hl,awayLogo:al,scoreH:scoreH,scoreA:scoreA,time:time});"
      + "mp+=18;}"
      + "return JSON.stringify(out);})()";

    public static void fetch(Activity a, String url, StrCb cb) {
        Handler h = new Handler(Looper.getMainLooper());
        final boolean[] fired = {false};
        final WebView w = new WebView(a);
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setUserAgentString(Net.UA);
        w.setVisibility(View.GONE);
        a.addContentView(w, new ViewGroup.LayoutParams(1, 1));
        Runnable timeout = () -> { if (!fired[0]) { fired[0] = true; try { w.destroy(); } catch (Exception ignored) {} cb.got(""); } };
        h.postDelayed(timeout, 8000);
        w.setWebViewClient(new WebViewClient() {
            int runs = 0;
            public void onPageFinished(WebView v, String u) {
                h.postDelayed(() -> {
                    if (fired[0]) return;
                    v.evaluateJavascript(JS, val -> {
                        String arr = unquote(val);
                        if (!fired[0] && (arr == null || arr.equals("[]")) && runs++ < 2) {
                            h.postDelayed(() -> { if (!fired[0]) v.evaluateJavascript(JS, this::consume); }, 2500);
                            return;
                        }
                        consume(val);
                    });
                }, 1500);
            }
            void consume(String val) {
                if (fired[0]) return;
                fired[0] = true;
                h.removeCallbacksAndMessages(null);
                try { w.destroy(); } catch (Exception ignored) {}
                cb.got(unquote(val));
            }
        });
        w.loadUrl(url);
    }

    static String unquote(String val) {
        if (val == null || val.equals("null")) return "";
        try { return new org.json.JSONTokener(val).nextValue().toString(); }
        catch (Exception e) { return val; }
    }
}
