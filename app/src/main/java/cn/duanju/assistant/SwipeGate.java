package cn.duanju.assistant;

/** One instance per service. All timestamps use the monotonic clock. */
final class SwipeGate {
    private static final long CONFIRM_MS = 300;
    private static final long MAX_SAMPLE_GAP_MS = 1500;
    private static final long CLEAR_MS = 3000;

    private boolean consumed;
    private int window = -1;
    private long readySince = -1;
    private long clearSince = -1;
    private long lastSample = -1;

    // A package change or unreadable window is not proof that the ad has gone.
    void interrupt() {
        readySince = clearSince = lastSample = -1;
    }

    boolean observe(Prompt prompt, int windowId, long now) {
        if (window != windowId || now - lastSample > MAX_SAMPLE_GAP_MS) interrupt();
        lastSample = now;
        window = windowId;
        if (prompt != Prompt.READY) readySince = -1;
        if (prompt != Prompt.NONE) clearSince = -1;

        if (prompt == Prompt.COUNTDOWN) {
            consumed = false;
        } else if (prompt == Prompt.NONE) {
            if (clearSince < 0) clearSince = now;
            if (now - clearSince >= CLEAR_MS) consumed = false;
        } else if (!consumed) {
            if (readySince < 0) readySince = now;
            if (now - readySince >= CONFIRM_MS) {
                consumed = true;
                return true;
            }
        }
        return false;
    }
}
