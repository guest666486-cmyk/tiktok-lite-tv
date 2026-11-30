package com.tiktoklite.tv;

import android.net.http.SslError;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class PolicyClient extends WebViewClient {
    static { System.loadLibrary("tiktoklite_tv"); }

    private static WebView sWebView;

    public native boolean shouldAllow(String url);

    /** Goi tu Rust ngay sau khi tao WebView. */
    public static void enableCookies(WebView w) {
        try {
            CookieManager cm = CookieManager.getInstance();
            cm.setAcceptCookie(true);
            cm.setAcceptThirdPartyCookies(w, true);
        } catch (Throwable ignored) {
        }
    }

    static void scrollNext() { run("window.__ttScroll && window.__ttScroll(1);"); }

    static void scrollPrev() { run("window.__ttScroll && window.__ttScroll(-1);"); }

    private static void run(String js) {
        WebView w = sWebView;
        if (w != null) {
            w.evaluateJavascript(js, null);
        }
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        String url = request.getUrl().toString();
        return !shouldAllow(url);
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        sWebView = view;
        view.evaluateJavascript(JS, null);
    }

    @Override
    public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
        handler.cancel();
    }

    private static final String JS =
        "(function(){" +
        "  if (window.__ttLite) return;" +
        "  window.__ttLite = true;" +
        "  window.__ttScroll = function(dir){" +
        "    try {" +
        "      var step = (window.innerHeight || 800) * 0.9 * dir;" +
        "      var d = document.scrollingElement || document.documentElement;" +
        "      var before = d ? d.scrollTop : 0;" +
        "      window.scrollBy(0, step);" +
        "      if (d && d.scrollTop === before) {" +
        "        var el = document.elementFromPoint((window.innerWidth||800)/2, (window.innerHeight||800)/2);" +
        "        while (el && el !== document.body && el !== document.documentElement) {" +
        "          if (el.scrollHeight > el.clientHeight + 20) { el.scrollBy(0, step); return; }" +
        "          el = el.parentElement;" +
        "        }" +
        "        var ev = new KeyboardEvent('keydown', {key: dir > 0 ? 'ArrowDown' : 'ArrowUp'," +
        "          code: dir > 0 ? 'ArrowDown' : 'ArrowUp', keyCode: dir > 0 ? 40 : 38," +
        "          which: dir > 0 ? 40 : 38, bubbles: true});" +
        "        document.dispatchEvent(ev);" +
        "      }" +
        "    } catch(e){}" +
        "  };" +
        "  setInterval(function(){ window.__ttScroll(1); }, 9000);" +
        "  var obs = new MutationObserver(function(){" +
        "    document.querySelectorAll('a[href*=\"/live\"],a[href*=\"/shop\"]').forEach(function(e){ e.remove(); });" +
        "  });" +
        "  obs.observe(document.body || document.documentElement, {childList:true, subtree:true});" +
        "})();";
}
