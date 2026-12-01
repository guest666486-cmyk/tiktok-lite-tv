package com.tiktoklite.tv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.FrameLayout;

/** Chuột ảo kiểu máy tính: con trỏ trên màn hình, D-pad di chuyển, OK click. */
public class VirtualMouse {
    private static CursorView sCursor;
    private static Activity sActivity;
    private static boolean sVisible = true;

    public static void install(Activity activity) {
        try {
            ViewGroup root = (ViewGroup) activity.findViewById(android.R.id.content);
            if (root == null) return;
            CursorView c = new CursorView(activity);
            c.setClickable(false);
            c.setFocusable(false);
            c.setFocusableInTouchMode(false);
            c.setSoundEffectsEnabled(false);
            int size = dp(activity, 40);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
            root.addView(c, lp);
            sCursor = c;
            sActivity = activity;
            final ViewGroup r = root;
            root.post(new Runnable() {
                @Override
                public void run() {
                    if (sCursor == null) return;
                    sCursor.setX((r.getWidth() - sCursor.getWidth()) / 2f);
                    sCursor.setY((r.getHeight() - sCursor.getHeight()) / 2f);
                }
            });
        } catch (Throwable ignored) {
        }
    }

    static boolean isVisible() {
        return sCursor != null && sCursor.getVisibility() == View.VISIBLE;
    }

    static void toggle() {
        if (sCursor == null) return;
        sVisible = !sVisible;
        sCursor.setVisibility(sVisible ? View.VISIBLE : View.GONE);
    }

    static void move(float dx, float dy) {
        CursorView c = sCursor;
        if (c == null || c.getParent() == null) return;
        View parent = (View) c.getParent();
        float x = c.getX() + dx;
        float y = c.getY() + dy;
        float maxX = parent.getWidth() - c.getWidth();
        float maxY = parent.getHeight() - c.getHeight();
        if (x < 0) x = 0;
        if (y < 0) y = 0;
        if (x > maxX) x = maxX;
        if (y > maxY) y = maxY;
        c.setX(x);
        c.setY(y);
        c.invalidate();
    }

    static void click() {
        CursorView c = sCursor;
        if (c == null) return;
        WebView w = PolicyClient.getWebView();

        if (w != null) {
            int[] cl = new int[2];
            int[] wl = new int[2];
            c.getLocationOnScreen(cl);
            w.getLocationOnScreen(wl);
            float x = cl[0] + c.getWidth() * CursorView.TIP_X - wl[0];
            float y = cl[1] + c.getHeight() * CursorView.TIP_Y - wl[1];
            long now = SystemClock.uptimeMillis();
            MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
            down.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            final MotionEvent up = MotionEvent.obtain(now, now + 60, MotionEvent.ACTION_UP, x, y, 0);
            up.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            w.requestFocus();
            w.dispatchTouchEvent(down);
            final WebView v = w;
            w.postDelayed(new Runnable() {
                @Override
                public void run() {
                    v.dispatchTouchEvent(up);
                    up.recycle();
                }
            }, 60);
            down.recycle();
        } else if (sActivity != null) {
            float x = c.getX() + c.getWidth() * CursorView.TIP_X;
            float y = c.getY() + c.getHeight() * CursorView.TIP_Y;
            long now = SystemClock.uptimeMillis();
            MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
            MotionEvent up = MotionEvent.obtain(now, now + 60, MotionEvent.ACTION_UP, x, y, 0);
            sActivity.dispatchTouchEvent(down);
            sActivity.dispatchTouchEvent(up);
            down.recycle();
            up.recycle();
        }
    }

    private static int dp(Context ctx, int v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density + 0.5f);
    }

    static class CursorView extends View {
        static final float TIP_X = 0.10f;
        static final float TIP_Y = 0.06f;

        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        CursorView(Context ctx) {
            super(ctx);
            fill.setColor(Color.WHITE);
            fill.setStyle(Paint.Style.FILL);
            stroke.setColor(Color.BLACK);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(3f);
            stroke.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            path.reset();
            path.moveTo(w * 0.10f, h * 0.06f);
            path.lineTo(w * 0.10f, h * 0.80f);
            path.lineTo(w * 0.30f, h * 0.62f);
            path.lineTo(w * 0.46f, h * 0.96f);
            path.lineTo(w * 0.60f, h * 0.89f);
            path.lineTo(w * 0.44f, h * 0.57f);
            path.lineTo(w * 0.70f, h * 0.57f);
            path.close();
            canvas.drawPath(path, fill);
            canvas.drawPath(path, stroke);
        }
    }
}
