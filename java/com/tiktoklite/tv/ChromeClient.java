package com.tiktoklite.tv;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.widget.FrameLayout;

/** Hỗ trợ video HTML5 toàn màn hình - thiếu cái này nhiều TV bị đen khi video phát. */
public class ChromeClient extends WebChromeClient {
    private static ViewGroup sRoot;
    private static View sCustomView;
    private static CustomViewCallback sCallback;

    public static void attach(Activity a) {
        try {
            sRoot = (ViewGroup) a.findViewById(android.R.id.content);
        } catch (Throwable ignored) {
        }
    }

    public static boolean isFullscreen() {
        return sCustomView != null;
    }

    public static void exitFullscreen() {
        if (sCustomView == null || sRoot == null) return;
        sRoot.removeView(sCustomView);
        sCustomView = null;
        if (sCallback != null) {
            sCallback.onCustomViewHidden();
            sCallback = null;
        }
    }

    @Override
    public void onShowCustomView(View view, CustomViewCallback callback) {
        if (sRoot == null || sCustomView != null) {
            callback.onCustomViewHidden();
            return;
        }
        sCustomView = view;
        sCallback = callback;
        sRoot.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    @Override
    public void onHideCustomView() {
        exitFullscreen();
    }
}
