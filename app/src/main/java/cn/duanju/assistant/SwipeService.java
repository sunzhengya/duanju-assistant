package cn.duanju.assistant;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

public final class SwipeService extends AccessibilityService {
    static final String TARGET = "com.phoenix.read";
    static final String PREFS = "assistant";
    static final String ENABLED = "enabled";
    static final String LAST = "last";
    static final String TIME = "time";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SwipeGate gate = new SwipeGate();
    private SharedPreferences prefs;
    private boolean scheduled;
    private boolean inFlight;
    private final Runnable check = this::checkScreen;

    private final SharedPreferences.OnSharedPreferenceChangeListener listener = (p, key) -> {
        if (ENABLED.equals(key)) {
            stopChecking();
            schedule(0);
        }
    };

    @Override protected void onServiceConnected() {
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        prefs.registerOnSharedPreferenceChangeListener(listener);
        schedule(0);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (TARGET.equals(String.valueOf(event.getPackageName()))) {
            schedule(80);
        }
    }

    private void schedule(long delay) {
        if (scheduled || prefs == null || !prefs.getBoolean(ENABLED, false)) return;
        scheduled = true;
        handler.postDelayed(check, delay);
    }

    private boolean active() {
        return prefs.getBoolean(ENABLED, false)
                && getSystemService(PowerManager.class).isInteractive()
                && !getSystemService(KeyguardManager.class).isKeyguardLocked();
    }

    private void checkScreen() {
        scheduled = false;
        if (!active()) {
            gate.interrupt();
            return;
        }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || !TARGET.equals(String.valueOf(root.getPackageName()))) {
            gate.interrupt();
            return;
        }

        Point screen = screenSize();
        Rect bounds = new Rect();
        root.getBoundsInScreen(bounds);
        // Skip landscape, floating windows and split screen.
        if (screen.x >= screen.y || bounds.width() < screen.x * 0.92
                || bounds.height() < screen.y * 0.85) {
            gate.interrupt();
            return;
        }

        Prompt prompt = readPrompt(root, screen);
        if (prompt == Prompt.COUNTDOWN) record("已识别倒计时，等待上滑提示");
        if (!inFlight && gate.observe(prompt, root.getWindowId(), SystemClock.elapsedRealtime())) {
            // Recheck foreground ownership immediately before the global touch gesture.
            AccessibilityNodeInfo current = getRootInActiveWindow();
            if (active() && current != null && current.getWindowId() == root.getWindowId()
                    && TARGET.equals(String.valueOf(current.getPackageName()))
                    && readPrompt(current, screen) == Prompt.READY) {
                swipe(screen);
            } else {
                record("界面已变化，取消上滑");
            }
        }
        // Text changes in video players do not always emit accessibility events.
        schedule(prompt == Prompt.NONE ? 1000 : 350);
    }

    @SuppressWarnings("deprecation")
    private Point screenSize() {
        WindowManager manager = getSystemService(WindowManager.class);
        if (Build.VERSION.SDK_INT >= 30) {
            Rect bounds = manager.getMaximumWindowMetrics().getBounds();
            return new Point(bounds.width(), bounds.height());
        }
        Point size = new Point();
        manager.getDefaultDisplay().getRealSize(size);
        return size;
    }

    private Prompt readPrompt(AccessibilityNodeInfo root, Point screen) {
        Prompt result = Prompt.NONE;
        Rect rect = new Rect();
        for (AccessibilityNodeInfo node : root.findAccessibilityNodeInfosByText("短剧")) {
            if (!node.isVisibleToUser() || !TARGET.equals(String.valueOf(node.getPackageName()))) continue;
            node.getBoundsInScreen(rect);
            if (rect.isEmpty() || rect.centerX() < 0 || rect.centerX() >= screen.x) continue;
            result = result.merge(Prompt.classify(node.getText(), rect.centerY(), screen.y))
                    .merge(Prompt.classify(node.getContentDescription(), rect.centerY(), screen.y));
        }
        return result;
    }

    private void swipe(Point screen) {
        Path path = new Path();
        path.moveTo(screen.x * 0.5f, screen.y * 0.68f);
        path.lineTo(screen.x * 0.5f, screen.y * 0.26f);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 320)).build();
        inFlight = dispatchGesture(gesture, new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription description) {
                inFlight = false;
                record("已完成一次上滑手势");
            }

            @Override public void onCancelled(GestureDescription description) {
                inFlight = false;
                record("上滑被中断，请手动继续");
            }
        }, handler);
        if (!inFlight) record("系统未执行手势，请手动继续");
    }

    private void record(String status) {
        if (status.equals(prefs.getString(LAST, "")) &&
                System.currentTimeMillis() - prefs.getLong(TIME, 0) < 15000) return;
        prefs.edit().putString(LAST, status).putLong(TIME, System.currentTimeMillis()).apply();
    }

    private void stopChecking() {
        handler.removeCallbacks(check);
        scheduled = false;
        gate.interrupt();
    }

    @Override public void onInterrupt() {
        stopChecking();
    }

    @Override public void onDestroy() {
        if (prefs != null) prefs.unregisterOnSharedPreferenceChangeListener(listener);
        stopChecking();
        super.onDestroy();
    }
}
