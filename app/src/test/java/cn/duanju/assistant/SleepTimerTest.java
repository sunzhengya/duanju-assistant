package cn.duanju.assistant;

import org.junit.Test;
import static cn.duanju.assistant.SleepTimer.*;
import static cn.duanju.assistant.SleepTimer.Mode.*;
import static org.junit.Assert.*;

public class SleepTimerTest {
    @Test public void lockWaitsForHomeAndStopsWhenAnotherAppOpens() {
        assertEquals(LockDecision.WAIT, afterHome(450, 1500, "home", Assistant.TARGET));
        assertEquals(LockDecision.WAIT, afterHome(600, 1500, "home", null));
        assertEquals(LockDecision.CANCEL, afterHome(750, 1500, "home", "messaging"));
        assertEquals(LockDecision.LOCK, afterHome(750, 1500, "home", "home"));
    }

    @Test public void neverLocksAnUnresolvedOrStaleLauncher() {
        assertEquals(LockDecision.CANCEL, afterHome(450, 1500, null, null));
        assertEquals(LockDecision.CANCEL, afterHome(450, 1500, "android", "android"));
        assertEquals(LockDecision.CANCEL, afterHome(1501, 1500, "home", "home"));
        assertEquals(LockDecision.CANCEL, afterHome(450, 1500, Assistant.TARGET, Assistant.TARGET));
    }

    @Test public void remainingRoundsUpWithoutEndingEarly() {
        assertEquals("01:00", remaining(59_001));
        assertEquals("00:01", remaining(1));
        assertEquals("00:00", remaining(-1));
        assertEquals("90:00", remaining(deadline(98765, 90) - 98765));
    }

    @Test public void extendsRunningTimerWithoutRevivingExpiredTimer() {
        assertEquals(30 * MINUTE, extend(1000, 15 * MINUTE));
        assertEquals(2000, extend(2000, 2000));
        assertEquals(0, extend(2000, 0));
        assertEquals(MAX_MINUTES * MINUTE, extend(0, deadline(0, MAX_MINUTES)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsZeroDuration() { deadline(500, 0); }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsExcessiveDuration() { deadline(500, 721); }

    @Test public void lockRequiresSupportedDeviceAndExplicitSelection() {
        assertEquals(STOP, Mode.available("", 35));
        assertEquals(STOP, Mode.available("unknown", 28));
        assertEquals(HOME, Mode.available("LOCK", 27));
        assertEquals(LOCK, Mode.available("LOCK", 28));
    }

    @Test public void foregroundAndTimingChecksGuardGlobalActions() {
        for (Mode mode : Mode.values()) {
            assertEquals(STOP, onExpiry(mode, 0, false, true));
            assertEquals(STOP, onExpiry(mode, 0, true, false));
            assertEquals(STOP, onExpiry(mode, 3001, true, true));
            assertEquals(mode, onExpiry(mode, 42, true, true));
        }
    }
}
