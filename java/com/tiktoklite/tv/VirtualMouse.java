package com.tiktoklite.tv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.FrameLayout;

/**
 * Chuot ao kieu may tinh: con tro hien tren man hinh, di chuyen bang D-pad,
 * bam OK de click. Lăn banh xe chuot that van chay binh thuong.
 */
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
            int size = dp(activity, 44);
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
    }

    static void click() {
        CursorView c = sCursor;
        if (c == null) return;
        float x = c.getX() + c.getWidth() * CursorView.TIP_X;
        float y = c.getY() + c.getHeight() * CursorView.TIP_Y;
        long now = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(now, now + 60, MotionEvent.ACTION_UP, x, y, 0);

        WebView w = PolicyClient.getWebView();
        if (w != null) {
            w.dispatchTouchEvent(down);
            w.dispatchTouchEvent(up);
        } else if (sActivity != null) {
            sActivity.dispatchTouchEvent(down);
            sActivity.dispatchTouchEvent(up);
        }
        down.recycle();
        up.recycle();
    }

    private static int dp(Context ctx, int v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density + 0.5f);
    }

    static class CursorView extends View {
        static final float TIP_X = 0.08f;
        static final float TIP_Y = 0.04f;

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
            path.moveTo(w * 0.08f, h * 0.04f);
            path.lineTo(w * 0.08f, h * 0.78f);
            path.lineTo(w * 0.28f, h * 0.60f);
            path.lineTo(w * 0.44f, h * 0.94f);
            path.lineTo(w * 0.58f, h * 0.87f);
            path.lineTo(w * 0.42f, h * 0.55f);
            path.lineTo(w * 0.68f, h * 0.55f);
            path.close();
            canvas.drawPath(path, fill);
            canvas.drawPath(path, stroke);
        }
    }
}
