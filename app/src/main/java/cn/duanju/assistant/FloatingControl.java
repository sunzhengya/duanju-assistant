package cn.duanju.assistant;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.Button;

/** A single edge control, attached only while the target app is visible. */
final class FloatingControl {
    private final WindowManager manager;
    private final WindowManager.LayoutParams layout;
    private final Button button;
    private final int slop, margin;
    private float startX, startY, fraction = 0.32f;
    private int originalY, maxY, width;
    private boolean dragged, left, attached, touching;

    boolean touching() { return touching; }

    FloatingControl(Context context, Runnable toggle) {
        manager = context.getSystemService(WindowManager.class);
        float density = context.getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        margin = Math.round(10 * density);
        layout = new WindowManager.LayoutParams(Math.round(66 * density), Math.round(48 * density),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        layout.gravity = Gravity.TOP | Gravity.START;
        layout.x = margin;
        button = new Button(context);
        button.setPadding(0, 0, 0, 0);
        button.setTextSize(14);
        button.setTextColor(0xFFFFFFFF);
        button.setOnClickListener(v -> toggle.run());
        button.setOnTouchListener((v, event) -> touch(event));
    }

    boolean show(boolean enabled, Point screen) {
        int limit = Math.max(0, screen.y - layout.height - 10 * margin);
        if (attached && maxY == limit && width == screen.x) return true;
        maxY = limit;
        width = screen.x;
        layout.y = Math.round(fraction * maxY);
        layout.gravity = Gravity.TOP | (left ? Gravity.START : Gravity.END);
        button.setText(enabled ? "暂停" : "继续");
        button.setContentDescription(enabled ? "暂停自动上滑并取消定时" : "继续自动上滑");
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(enabled ? 0xEE125CCB : 0xED253047);
        bg.setStroke(2, 0x99FFFFFF);
        bg.setCornerRadius(layout.height / 2f);
        button.setBackground(bg);
        try {
            if (attached) manager.updateViewLayout(button, layout);
            else manager.addView(button, layout);
            attached = true;
            return true;
        } catch (WindowManager.BadTokenException | WindowManager.InvalidDisplayException
                | SecurityException | IllegalArgumentException denied) {
            hide();
            return false;
        }
    }

    private boolean touch(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touching = true;
                startX = e.getRawX();
                startY = e.getRawY();
                originalY = layout.y;
                dragged = false;
                button.setPressed(true);
                break;
            case MotionEvent.ACTION_MOVE:
                if (Math.hypot(e.getRawX() - startX, e.getRawY() - startY) > slop) dragged = true;
                if (attached && dragged) {
                    button.setPressed(false);
                    layout.y = Math.max(0, Math.min(maxY, originalY + Math.round(e.getRawY() - startY)));
                    fraction = layout.y / (float) Math.max(1, maxY);
                    left = e.getRawX() < width / 2f;
                    layout.gravity = Gravity.TOP | (left ? Gravity.START : Gravity.END);
                    try {
                        manager.updateViewLayout(button, layout);
                    } catch (WindowManager.InvalidDisplayException | IllegalArgumentException detached) {
                        hide();
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
                touching = false;
                button.setPressed(false);
                if (!dragged && attached) button.performClick();
                break;
            case MotionEvent.ACTION_CANCEL:
                touching = false;
                button.setPressed(false);
                break;
        }
        return true;
    }

    void hide() {
        if (!attached) return;
        attached = false;
        touching = false;
        button.setPressed(false);
        try {
            manager.removeViewImmediate(button);
        } catch (IllegalArgumentException detached) {
            // The display can disappear while a foldable switches screens.
        }
    }
}
