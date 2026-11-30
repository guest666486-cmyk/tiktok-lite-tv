package com.tiktoklite.tv;

import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class TikTokWebViewClient extends WebViewClient {
    public native boolean shouldAllowUrl(String url);

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        String url = request.getUrl().toString();
        if (!shouldAllowUrl(url)) {
            return true;
        }
        return super.shouldOverrideUrlLoading(view, request);
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        super.onPageFinished(view, url);
        String js = "javascript:(function(){"
            + "try{"
            + "var s=document.createElement('script');"
            + "s.textContent='setInterval(function(){window.scrollBy({top:window.innerHeight,behavior:\"smooth\"});},15000);';"
            + "document.head.appendChild(s);"
            + "}catch(e){}"
            + "})();";
        view.evaluateJavascript(js, null);
    }
}
