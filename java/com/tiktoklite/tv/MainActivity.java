package com.tiktoklite.tv;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.TextView;

public class MainActivity extends Activity {
    static { System.loadLibrary("tiktoklite_tv"); }

    private native boolean nativeStart(Activity activity);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        try {
            if (!nativeStart(this)) {
                showError("nativeStart tra ve false");
            }
        } catch (Throwable t) {
            showError(android.util.Log.getStackTraceString(t));
        }
    }

    private void showError(String msg) {
        TextView tv = new TextView(this);
        tv.setText("Khong khoi dong duoc WebView:\n\n" + msg);
        tv.setTextColor(Color.WHITE);
        tv.setBackgroundColor(Color.BLACK);
        tv.setTextSize(12);
        tv.setPadding(48, 48, 48, 48);
        setContentView(tv);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_PAGE_DOWN:
            case KeyEvent.KEYCODE_MEDIA_NEXT:
                PolicyClient.scrollNext();
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_PAGE_UP:
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                PolicyClient.scrollPrev();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    /** Chuot: lan banh xe = chuyen video. */
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_SCROLL) {
            float v = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (v < 0) {
                PolicyClient.scrollNext();
                return true;
            } else if (v > 0) {
                PolicyClient.scrollPrev();
                return true;
            }
        }
        return super.onGenericMotionEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (PolicyClient.goBack()) {
            return;
        }
        super.onBackPressed();
    }
}
