package com.tiktoklite.tv;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Dòng trạng thái nhỏ ở góc màn hình để biết app đang tải hay lỗi gì. */
public class Status {
    private static TextView sText;

    public static void init(Activity a) {
        try {
            ViewGroup root = (ViewGroup) a.findViewById(android.R.id.content);
            TextView tv = new TextView(a);
            tv.setTextColor(Color.WHITE);
            tv.setBackgroundColor(0xAA000000);
            tv.setTextSize(15);
            tv.setPadding(28, 16, 28, 16);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.LEFT);
            root.addView(tv, lp);
            sText = tv;
            show("Đang tải TikTok...\nMENU: bật/tắt chuột   OK: click   Back: quay lại");
            tv.postDelayed(new Runnable() {
                @Override
                public void run() {
                    hide();
                }
            }, 20000);
        } catch (Throwable ignored) {
        }
    }

    public static void show(String s) {
        if (sText == null) return;
        sText.setText(s);
        sText.setVisibility(View.VISIBLE);
        sText.bringToFront();
    }

    public static void hide() {
        if (sText != null) sText.setVisibility(View.GONE);
    }
}
