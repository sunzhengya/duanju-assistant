package cn.duanju.assistant;

import java.util.Locale;

/** All deadlines use elapsedRealtime, including time spent asleep. */
final class SleepTimer {
    enum Mode {
        STOP("仅停止上滑"), HOME("返回桌面"), LOCK("返回桌面并锁屏");

        final String label;
        Mode(String label) { this.label = label; }

        static Mode available(String saved, int api) {
            if (LOCK.name().equals(saved)) return api >= 28 ? LOCK : HOME;
            return HOME.name().equals(saved) ? HOME : STOP;
        }
    }

    static final int MAX_MINUTES = 720;
    static final long MINUTE = 60_000L;

    static long deadline(long now, int minutes) {
        if (minutes < 1 || minutes > MAX_MINUTES) throw new IllegalArgumentException();
        return now + minutes * MINUTE;
    }

    static long extend(long now, long end) {
        if (end <= now) return end;
        return Math.min(end + 15 * MINUTE, deadline(now, MAX_MINUTES));
    }

    static String remaining(long millis) {
        long seconds = Math.max(0, millis + 999) / 1000;
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }

    // Do not replay a global action after device sleep or a service restart.
    static Mode onExpiry(Mode mode, long lateBy, boolean playerVisible, boolean uninterrupted) {
        if (!playerVisible || !uninterrupted || lateBy < 0 || lateBy > 3000) return Mode.STOP;
        return mode;
    }

    enum LockDecision { WAIT, LOCK, CANCEL }

    static LockDecision afterHome(long now, long until, String launcher, String foreground) {
        if (now > until || launcher == null || launcher.isEmpty() || "android".equals(launcher)
                || Assistant.TARGET.equals(launcher)) return LockDecision.CANCEL;
        if (launcher.equals(foreground)) return LockDecision.LOCK;
        // A transition may briefly leave the player or no active window in front.
        if (foreground == null || Assistant.TARGET.equals(foreground)) return LockDecision.WAIT;
        return LockDecision.CANCEL;
    }
}
