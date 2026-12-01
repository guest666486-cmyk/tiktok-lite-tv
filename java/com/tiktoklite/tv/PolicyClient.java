package com.tiktoklite.tv;

import android.graphics.Bitmap;
import android.net.http.SslError;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;

public class PolicyClient extends WebViewClient {
    static { System.loadLibrary("tiktoklite_tv"); }

    private static WebView sWebView;
    private int errorCount = 0;

    public native boolean shouldAllow(String url);

    /** Gọi từ Rust ngay sau khi tạo WebView. */
    public static void enableCookies(WebView w) {
        try {
            CookieManager cm = CookieManager.getInstance();
            cm.setAcceptCookie(true);
            cm.setAcceptThirdPartyCookies(w, true);
        } catch (Throwable ignored) {
        }
    }

    static WebView getWebView() {
        return sWebView;
    }

    static void scrollNext() { run("window.__ttScroll && window.__ttScroll(1);"); }

    static void scrollPrev() { run("window.__ttScroll && window.__ttScroll(-1);"); }

    static boolean goBack() {
        WebView w = sWebView;
        if (w != null && w.canGoBack()) {
            w.goBack();
            return true;
        }
        return false;
    }

    private static void run(String js) {
        WebView w = sWebView;
        if (w != null) {
            w.evaluateJavascript(js, null);
        }
    }

    /** Chặn quảng cáo / theo dõi (chỉ host quảng cáo, không chặn TikTok). */
    private static final String[] AD_HOSTS = {
        "googleadservices.com",
        "googlesyndication.com",
        "google-analytics.com",
        "googletagmanager.com",
        "googleadserver.com",
        "crashlytics.com",
        "connect.facebook.net",
    };

    private static boolean blocked(String u) {
        for (String h : AD_HOSTS) {
            if (u.contains(h)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        try {
            String u = request.getUrl().toString().toLowerCase();
            if (blocked(u)) {
                return new WebResourceResponse("text/plain", "utf-8",
                        new ByteArrayInputStream(new byte[0]));
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        String url = request.getUrl().toString();
        return !shouldAllow(url);
    }

    @Override
    public void onPageStarted(WebView view, String url, Bitmap favicon) {
        Status.show("Đang tải...\n" + url);
    }

    @Override
    public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
        // TV Android 7 hay thiếu chứng chỉ gốc mới -> cho qua với TikTok
        String url = (error != null && error.getUrl() != null) ? error.getUrl() : "";
        if (url.contains("tiktok") || url.contains("tiktokcdn") || url.contains("byteoversea")) {
            handler.proceed();
        } else {
            handler.cancel();
            Status.show("Lỗi chứng chỉ SSL:\n" + url);
        }
    }

    @Override
    public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
        if (request.isForMainFrame()) {
            errorCount++;
            Status.show("Lỗi mạng (" + error.getErrorCode() + "): " + error.getDescription()
                    + (errorCount <= 2 ? "\nĐang thử lại..." : "\nNhấn Back rồi mở lại app."));
            if (errorCount <= 2) {
                final WebView v = view;
                view.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        v.reload();
                    }
                }, 2500);
            }
        }
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        errorCount = 0;
        sWebView = view;
        Status.hide();
        view.evaluateJavascript(JS, null);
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
        "  setInterval(function(){ try {" +
        "    document.querySelectorAll('a[href*=\"/live\"],a[href*=\"/shop\"]').forEach(function(e){ e.remove(); });" +
        "  } catch(e){} }, 10000);" +
        "  function watch(){ try {" +
        "    var vids = document.querySelectorAll('video');" +
        "    for (var i=0; i<vids.length; i++) {" +
        "      var v = vids[i];" +
        "      if (v.__ttWatch) continue;" +
        "      v.__ttWatch = true;" +
        "      v.addEventListener('ended', function(){ window.__ttScroll(1); });" +
        "    }" +
        "  } catch(e){} }" +
        "  setInterval(watch, 2000);" +
        "})();";
}
