package com.tiktoklite.tv;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.InputEvent;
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

    /**
     * Phải chặn ở dispatchKeyEvent, vì WebView ăn hết phím D-pad trước khi tới onKeyDown.
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (handleKey(event.getKeyCode(), event.getRepeatCount())) {
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private boolean handleKey(int keyCode, int repeat) {
        boolean pointer = VirtualMouse.isVisible();

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                if (pointer) { VirtualMouse.move(0, -step()); return true; }
                return false;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (pointer) { VirtualMouse.move(0, step()); return true; }
                return false;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (pointer) { VirtualMouse.move(-step(), 0); return true; }
                return false;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (pointer) { VirtualMouse.move(step(), 0); return true; }
                return false;

            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (pointer && repeat == 0) { VirtualMouse.click(); return true; }
                return false;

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
                        ? "Chuột: BẬT (D-pad di chuyển, OK click)"
                        : "Chuột: TẮT (D-pad điều hướng trang)");
                return true;

            default:
                return false;
        }
    }

    private int step() {
        return (int) (22 * getResources().getDisplayMetrics().density + 0.5f);
    }

    /** Chuột thật: lăn bánh xe = chuyển video (chặn trước WebView). */
    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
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
        return super.dispatchGenericMotionEvent(event);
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
