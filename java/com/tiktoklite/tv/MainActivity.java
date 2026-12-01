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
        boolean ok;
        try {
            ok = nativeStart(this);
        } catch (Throwable t) {
            showError(android.util.Log.getStackTraceString(t));
            return;
        }
        if (!ok) {
            showError("nativeStart tra ve false");
            return;
        }
        ChromeClient.attach(this);
        Status.init(this);
        VirtualMouse.install(this);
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
        boolean pointer = VirtualMouse.isVisible();

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                if (pointer) { VirtualMouse.move(0, -step()); return true; }
                return super.onKeyDown(keyCode, event);
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (pointer) { VirtualMouse.move(0, step()); return true; }
                return super.onKeyDown(keyCode, event);
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (pointer) { VirtualMouse.move(-step(), 0); return true; }
                return super.onKeyDown(keyCode, event);
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (pointer) { VirtualMouse.move(step(), 0); return true; }
                return super.onKeyDown(keyCode, event);

            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (pointer) { VirtualMouse.click(); return true; }
                return super.onKeyDown(keyCode, event);

            case KeyEvent.KEYCODE_PAGE_DOWN:
            case KeyEvent.KEYCODE_MEDIA_NEXT:
            case KeyEvent.KEYCODE_CHANNEL_DOWN:
                PolicyClient.scrollNext();
                return true;
            case KeyEvent.KEYCODE_PAGE_UP:
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
            case KeyEvent.KEYCODE_CHANNEL_UP:
                PolicyClient.scrollPrev();
                return true;

            case KeyEvent.KEYCODE_MENU:
            case KeyEvent.KEYCODE_INFO:
                VirtualMouse.toggle();
                Status.show(VirtualMouse.isVisible()
                        ? "Chuột: BẬT (D-pad di chuyển, OK để click)"
                        : "Chuột: TẮT (D-pad điều hướng trang)");
                return true;

            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    private int step() {
        return (int) (22 * getResources().getDisplayMetrics().density + 0.5f);
    }

    /** Chuột thật: lăn bánh xe = chuyển video. */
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
        if (ChromeClient.isFullscreen()) {
            ChromeClient.exitFullscreen();
            return;
        }
        if (PolicyClient.goBack()) {
            return;
        }
        super.onBackPressed();
    }
}
