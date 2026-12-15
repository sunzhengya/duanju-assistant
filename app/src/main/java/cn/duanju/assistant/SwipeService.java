package cn.duanju.assistant;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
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
    private static boolean connected;
    static boolean connected() { return connected; }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SwipeGate gate = new SwipeGate();
    private Assistant state;
    private FloatingControl control;
    private boolean scheduled, inFlight;
    private final Runnable check = this::checkScreen;
    private final Runnable expiry = () -> updateTimer(true);
    private final Runnable lock = this::lockIfHome;
    private long lockUntil;
    private String launcher;

    private final SharedPreferences.OnSharedPreferenceChangeListener listener = (prefs, key) -> {
        if (Assistant.ENABLED.equals(key) || Assistant.FLOATING.equals(key)) {
            handler.removeCallbacks(lock);
            stopChecking();
            schedule(0);
        }
        if (Assistant.DEADLINE.equals(key)) updateTimer(true);
    };

    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            stopChecking();
            handler.removeCallbacks(lock);
            updateTimer(false);
            if (!Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) schedule(100);
        }
    };

    @Override protected void onServiceConnected() {
        if (state != null) return;
        state = new Assistant(this);
        control = new FloatingControl(this, () -> {
            if (playerWindow() != null) state.enable(!state.enabled());
            else control.hide();
        });
        IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, filter, RECEIVER_NOT_EXPORTED);
        else registerReceiver(screen, filter);
        connected = true;
        state.prefs.registerOnSharedPreferenceChangeListener(listener);
        updateTimer(false);
        schedule(0);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (Assistant.TARGET.equals(String.valueOf(event.getPackageName()))) schedule(80);
    }

    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        stopChecking();
        schedule(350);
    }

    private void schedule(long delay) {
        if (scheduled || state == null || !(state.enabled() || state.floating())) return;
        scheduled = true;
        handler.postDelayed(check, delay);
    }

    private boolean unlocked() {
        return getSystemService(PowerManager.class).isInteractive()
                && !getSystemService(KeyguardManager.class).isKeyguardLocked();
    }

    private AccessibilityNodeInfo playerWindow() {
        if (!unlocked()) return null;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || !Assistant.TARGET.equals(String.valueOf(root.getPackageName()))) return null;
        Point size = screenSize();
        Rect bounds = new Rect();
        root.getBoundsInScreen(bounds);
        if (!SwipeGate.fullScreen(size.x, size.y, bounds.left, bounds.top, bounds.right, bounds.bottom)) {
            if (state.enabled()) state.record("请将红果切回全屏");
            return null;
        }
        return root;
    }

    private void checkScreen() {
        scheduled = false;
        if (state.end() != 0 && state.remaining() == 0) {
            updateTimer(true);
            return;
        }
        AccessibilityNodeInfo root = playerWindow();
        if (root == null) {
            stopChecking();
            return;
        }
        if (state.floating()) {
            if (!control.show(state.enabled(), screenSize())) {
                state.prefs.edit().putBoolean(Assistant.FLOATING, false).apply();
                state.record("系统未显示悬浮按钮，可改用下拉快捷开关");
            }
        } else control.hide();
        if (!state.enabled() || control.touching()) {
            gate.interrupt();
            schedule(500);
            return;
        }

        Point size = screenSize();
        gate.viewport(size.x, size.y);
        Prompt prompt = readPrompt(root, size);
        if (prompt == Prompt.COUNTDOWN) state.record("已识别倒计时，等待上滑提示");
        if (!inFlight && gate.observe(prompt, root.getWindowId(), SystemClock.elapsedRealtime())) {
            AccessibilityNodeInfo current = playerWindow();
            if (state.enabled() && current != null && current.getWindowId() == root.getWindowId()
                    && size.equals(screenSize()) && readPrompt(current, size) == Prompt.READY
                    && (state.end() == 0 || state.remaining() > 0)) {
                swipe(size);
            } else {
                gate.interrupt();
                state.record("界面已变化，取消上滑");
            }
        }
        // Some players never send an event when the hint changes.
        schedule(prompt == Prompt.NONE ? (state.floating() ? 500 : 1000) : 350);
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

    private Prompt readPrompt(AccessibilityNodeInfo root, Point size) {
        Prompt result = Prompt.NONE;
        Rect rect = new Rect();
        for (AccessibilityNodeInfo node : root.findAccessibilityNodeInfosByText(Prompt.SEARCH_TEXT)) {
            if (!node.isVisibleToUser() || !Assistant.TARGET.equals(String.valueOf(node.getPackageName()))) continue;
            node.getBoundsInScreen(rect);
            if (rect.isEmpty()) continue;
            int x = rect.centerX(), y = rect.centerY();
            result = result.merge(Prompt.classify(node.getText(), x, y, size.x, size.y))
                    .merge(Prompt.classify(node.getContentDescription(), x, y, size.x, size.y));
        }
        return result;
    }

    private void swipe(Point size) {
        Path path = new Path();
        // Landscape ads place the live-room button in the center and a detail card below it.
        boolean landscape = size.x > size.y;
        float x = size.x * (landscape ? 0.30f : 0.50f);
        path.moveTo(x, size.y * (landscape ? 0.56f : 0.68f));
        path.lineTo(x, size.y * (landscape ? 0.18f : 0.26f));
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 320)).build();
        inFlight = dispatchGesture(gesture, new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription description) {
                inFlight = false;
                state.completed();
            }
            @Override public void onCancelled(GestureDescription description) {
                inFlight = false;
                state.record("上滑被中断，请手动继续");
            }
        }, handler);
        if (!inFlight) {
            state.record(gate.rejected(SystemClock.elapsedRealtime())
                    ? "系统未执行手势，将重新确认" : "重试未成功，请手动上滑");
        }
    }

    private void updateTimer(boolean uninterrupted) {
        handler.removeCallbacks(expiry);
        long end = state.end();
        if (end == 0) return;
        long left = end - SystemClock.elapsedRealtime();
        if (state.sameBoot() && left > 0) {
            handler.postDelayed(expiry, Math.min(left, 30_000));
            return;
        }
        SleepTimer.Mode mode = SleepTimer.onExpiry(state.mode(), -left,
                state.enabled() && !control.touching() && playerWindow() != null,
                uninterrupted && state.sameBoot());
        state.enable(false);
        state.record("定时结束，已停止自动上滑");
        if (mode == SleepTimer.Mode.STOP) return;
        if (mode == SleepTimer.Mode.LOCK) {
            Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo home = getPackageManager().resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
            launcher = home == null || home.activityInfo == null ? null : home.activityInfo.packageName;
        }
        if (playerWindow() == null || !performGlobalAction(GLOBAL_ACTION_HOME)) {
            state.record("定时结束，未能返回桌面");
        } else if (mode == SleepTimer.Mode.LOCK && Build.VERSION.SDK_INT >= 28) {
            lockUntil = SystemClock.elapsedRealtime() + 1500;
            handler.postDelayed(lock, 450);
        } else state.record("定时结束，已请求返回桌面");
    }

    private void lockIfHome() {
        if (Build.VERSION.SDK_INT < 28 || !unlocked() || state.enabled()) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        String owner = root == null ? null : String.valueOf(root.getPackageName());
        switch (SleepTimer.afterHome(SystemClock.elapsedRealtime(), lockUntil, launcher, owner)) {
            case LOCK:
                state.record(performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                        ? "定时结束，已请求锁屏" : "已返回桌面，系统未执行锁屏");
                return;
            case WAIT:
                handler.postDelayed(lock, 150);
                return;
            case CANCEL:
                state.record("未确认处于桌面，已跳过锁屏");
        }
    }

    private void stopChecking() {
        handler.removeCallbacks(check);
        scheduled = false;
        gate.interrupt();
        if (control != null) control.hide();
    }

    @Override public void onInterrupt() {
        handler.removeCallbacks(lock);
        stopChecking();
    }

    @Override public void onDestroy() {
        connected = false;
        if (state != null) {
            state.prefs.unregisterOnSharedPreferenceChangeListener(listener);
            unregisterReceiver(screen);
        }
        stopChecking();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
