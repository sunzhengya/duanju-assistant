package cn.duanju.assistant;

/** One instance per service. All timestamps use the monotonic clock. */
final class SwipeGate {
    private static final long CONFIRM_MS = 300;
    private static final long MAX_SAMPLE_GAP_MS = 1500;
    private static final long CLEAR_MS = 3000;
    private static final long RETRY_MS = 1000;

    private boolean consumed;
    private boolean retried;
    private long retryAt = -1;
    private int window = -1;
    private int screenWidth, screenHeight;
    private long readySince = -1;
    private long clearSince = -1;
    private long lastSample = -1;

    static boolean fullScreen(int width, int height, int left, int top, int right, int bottom) {
        if (width <= 0 || height <= 0) return false;
        int visibleWidth = Math.min(right, width) - Math.max(0, left);
        int visibleHeight = Math.min(bottom, height) - Math.max(0, top);
        return visibleWidth >= width * 0.92 && visibleHeight >= height * 0.85;
    }

    void viewport(int width, int height) {
        if (screenWidth != width || screenHeight != height) interrupt();
        screenWidth = width;
        screenHeight = height;
    }

    // A package change or unreadable window is not proof that the ad has gone.
    void interrupt() {
        readySince = clearSince = lastSample = retryAt = -1;
    }

    // Called exclusively when dispatchGesture returned false, never on cancellation.
    boolean rejected(long now) {
        if (!consumed || retried) return false;
        retried = true;
        retryAt = now + RETRY_MS;
        readySince = -1;
        return true;
    }

    boolean observe(Prompt prompt, int windowId, long now) {
        if (window != windowId || now - lastSample > MAX_SAMPLE_GAP_MS) interrupt();
        lastSample = now;
        window = windowId;
        if (prompt != Prompt.READY) readySince = retryAt = -1;
        if (prompt != Prompt.NONE) clearSince = -1;

        if (prompt == Prompt.COUNTDOWN) {
            consumed = retried = false;
        } else if (prompt == Prompt.NONE) {
            if (clearSince < 0) clearSince = now;
            if (now - clearSince >= CLEAR_MS) consumed = retried = false;
        } else if (!consumed || retryAt >= 0) {
            if (readySince < 0) readySince = now;
            if (now - readySince >= CONFIRM_MS && now >= retryAt) {
                consumed = true;
                retryAt = -1;
                return true;
            }
        }
        return false;
    }
}
