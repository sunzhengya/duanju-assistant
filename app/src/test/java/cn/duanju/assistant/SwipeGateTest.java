package cn.duanju.assistant;

import org.junit.Test;
import static cn.duanju.assistant.Prompt.*;
import static org.junit.Assert.*;

public class SwipeGateTest {
    private final SwipeGate gate = new SwipeGate();

    @Test public void screenshotSequence() {
        for (int second = 7; second >= 0; second--) {
            Prompt hint = classify(second + "秒后可继续上滑观看短剧", 2510, 2670);
            assertEquals(COUNTDOWN, hint);
            assertFalse(gate.observe(hint, 1, 7000 - second * 1000));
        }
        Prompt hint = classify("上滑继续观看短剧", 2510, 2670);
        assertEquals(READY, hint);
        assertFalse(gate.observe(hint, 1, 8000));
        assertTrue(gate.observe(hint, 1, 8350));
        for (int i = 1; i <= 60; i++) assertFalse(gate.observe(hint, 1, 8350 + i * 500));
    }

    @Test public void rejectsUnrelatedLabelsAndPositions() {
        assertEquals(NONE, classify(null, 2510, 2670));
        assertEquals(NONE, classify("上滑继续观看短剧", 1200, 2670));
        assertEquals(NONE, classify("上滑继续观看短剧", 2800, 2670));
        assertEquals(NONE, classify("广告", 2510, 2670));
        assertEquals(NONE, classify("查看详情", 2510, 2670));
        assertEquals(NONE, classify("7秒后上滑继续观看短剧", 2510, 2670));
        assertEquals(READY, classify(" 上滑 继续\n观看短剧 ", 2510, 2670));
        assertEquals(COUNTDOWN, classify("７ 秒后可继续上滑观看短剧", 2510, 2670));
    }

    @Test public void countdownAlwaysWins() {
        assertEquals(COUNTDOWN, READY.merge(COUNTDOWN));
        assertEquals(COUNTDOWN, COUNTDOWN.merge(READY));
        assertFalse(gate.observe(READY, 1, 0));
        assertFalse(gate.observe(COUNTDOWN, 1, 400));
        assertFalse(gate.observe(READY, 1, 800));
    }

    @Test public void invalidatesStaleConfirmation() {
        assertFalse(gate.observe(READY, 1, 0));
        gate.interrupt();
        assertFalse(gate.observe(READY, 1, 500));
        assertFalse(gate.observe(READY, 2, 1000));
        assertFalse(gate.observe(READY, 2, 6000));
        assertFalse(gate.observe(READY, 2, 6100));
        assertFalse(gate.observe(NONE, 2, 6500));
        assertFalse(gate.observe(READY, 2, 6900));
    }

    @Test public void shortDisappearanceDoesNotRepeatSwipe() {
        assertFalse(gate.observe(READY, 1, 0));
        assertTrue(gate.observe(READY, 1, 350));
        gate.interrupt();
        assertFalse(gate.observe(NONE, 1, 1000));
        assertFalse(gate.observe(READY, 1, 2000));
        assertFalse(gate.observe(READY, 1, 2400));
        for (int i = 3; i <= 6; i++) assertFalse(gate.observe(NONE, 1, i * 1000));
        assertFalse(gate.observe(READY, 1, 7000));
        assertTrue(gate.observe(READY, 1, 7350));
    }

    @Test public void freshCountdownRearms() {
        assertFalse(gate.observe(READY, 1, 0));
        assertTrue(gate.observe(READY, 1, 350));
        assertFalse(gate.observe(COUNTDOWN, 1, 12000));
        assertFalse(gate.observe(READY, 1, 13000));
        assertTrue(gate.observe(READY, 1, 13350));
    }
}
