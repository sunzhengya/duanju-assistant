package cn.duanju.assistant;

import org.junit.Test;
import static cn.duanju.assistant.Prompt.*;
import static org.junit.Assert.*;

public class SwipeGateTest {
    private final SwipeGate gate = new SwipeGate();

    @Test public void fullScreenChecksVisibleAreaOnPhonesAndFoldables() {
        assertTrue(SwipeGate.fullScreen(1080, 2400, 0, 84, 1080, 2290));
        assertTrue(SwipeGate.fullScreen(1920, 1920, 0, 0, 1920, 1920));
        assertTrue(SwipeGate.fullScreen(2670, 1200, 0, 0, 2670, 1200));
        assertFalse(SwipeGate.fullScreen(2670, 1200, 0, 0, 1335, 1200));
        assertFalse(SwipeGate.fullScreen(2670, 1200, 0, 240, 2670, 1440));
        assertFalse(SwipeGate.fullScreen(1080, 2400, 0, 0, 1080, 1200));
        assertFalse(SwipeGate.fullScreen(1080, 2400, 500, 0, 1580, 2400));
        assertFalse(SwipeGate.fullScreen(0, 0, 0, 0, 0, 0));
    }

    @Test public void landscapeLiveAdWaitsForUpperRightEpisodeHint() {
        for (int second = 4; second >= 0; second--) {
            Prompt hint = classify(second + "s 后可继续上滑观看", 1975, 132, 2670, 1200);
            assertEquals(COUNTDOWN, hint);
            assertFalse(gate.observe(hint, 1, (4 - second) * 1000));
        }
        Prompt hint = classify("上滑继续观看剧集", 2006, 132, 2670, 1200);
        assertEquals(READY, hint);
        assertFalse(gate.observe(hint, 1, 5000));
        assertTrue(gate.observe(hint, 1, 5350));
        assertFalse(gate.observe(hint, 1, 5700));
        assertFalse(gate.observe(hint, 1, 6050));
    }

    @Test public void ignoresLiveRoomGameAndRewardControls() {
        assertEquals(NONE, classify("点击进入直播间", 1335, 774, 2670, 1200));
        assertEquals(NONE, classify("观看40s后可多领300金币", 2010, 132, 2670, 1200));
        assertEquals(NONE, classify("倒计时结束后即可滑动", 1335, 251, 2670, 1200));
        assertEquals(NONE, classify("点击进入游戏", 600, 1920, 1200, 2670));
        assertEquals(NONE, classify("上滑继续观看剧集", 200, 132, 2670, 1200));
        assertEquals(NONE, classify("上滑继续观看剧集", 2000, 980, 2670, 1200));
        assertEquals(NONE, classify("上滑继续观看剧集", 2700, 132, 2670, 1200));
        assertEquals(NONE, classify("上滑继续观看", 2006, 132, 2670, 1200));
        assertEquals(NONE, classify("上滑继续观看剧集领金币", 2006, 132, 2670, 1200));
    }

    @Test public void portraitGameAndLiveAdHints() {
        assertEquals(READY, classify("上滑继续看短剧", 632, 2476, 1200, 2670));
        assertEquals(COUNTDOWN, classify("4秒后可继续上滑观看短剧", 638, 2512, 1200, 2670));
        assertEquals(READY, classify("上滑继续观看短剧", 638, 2512, 1200, 2670));
        assertEquals(NONE, classify("上滑继续看短剧", 630, 1200, 1200, 2670));
    }

    @Test public void rotationRequiresFreshConfirmationWithoutReplayingConsumedGesture() {
        gate.viewport(1200, 2670);
        assertFalse(gate.observe(READY, 1, 0));
        gate.viewport(2670, 1200);
        assertFalse(gate.observe(READY, 1, 350));
        gate.viewport(2670, 1200);
        assertTrue(gate.observe(READY, 1, 700));
        gate.viewport(1200, 2670);
        assertFalse(gate.observe(READY, 1, 1050));
        assertFalse(gate.observe(READY, 1, 1400));
    }

    @Test public void screenshotSequence() {
        for (int second = 7; second >= 0; second--) {
            Prompt hint = classify(second + "秒后可继续上滑观看短剧", 600, 2510, 1200, 2670);
            assertEquals(COUNTDOWN, hint);
            assertFalse(gate.observe(hint, 1, 7000 - second * 1000));
        }
        Prompt hint = classify("上滑继续观看短剧", 600, 2510, 1200, 2670);
        assertEquals(READY, hint);
        assertFalse(gate.observe(hint, 1, 8000));
        assertTrue(gate.observe(hint, 1, 8350));
        for (int i = 1; i <= 60; i++) assertFalse(gate.observe(hint, 1, 8350 + i * 500));
    }

    @Test public void rejectsUnrelatedLabelsAndPositions() {
        assertEquals(NONE, classify(null, 600, 2510, 1200, 2670));
        assertEquals(NONE, classify("上滑继续观看短剧", 600, 1200, 1200, 2670));
        assertEquals(NONE, classify("上滑继续观看短剧", 600, 2800, 1200, 2670));
        assertEquals(NONE, classify("广告", 600, 2510, 1200, 2670));
        assertEquals(NONE, classify("查看详情", 600, 2510, 1200, 2670));
        assertEquals(NONE, classify("7秒后上滑继续观看短剧", 600, 2510, 1200, 2670));
        assertEquals(READY, classify(" 上滑 继续\n观看短剧 ", 600, 2510, 1200, 2670));
        assertEquals(COUNTDOWN, classify("７ 秒后可继续上滑观看短剧", 600, 2510, 1200, 2670));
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

    @Test public void recognizesPlaybackOnlyAtBottomAndAfterCountdown() {
        assertEquals(READY, classify("上滑继续播放短剧", 240, 850, 480, 1000));
        assertEquals(COUNTDOWN, classify("０ 秒后可继续上滑播放短剧", 240, 820, 480, 1000));
        assertEquals(NONE, classify("上滑继续播放短剧", 240, 799, 480, 1000));
        assertEquals(NONE, classify("上滑继续播放短剧并领取奖励", 240, 880, 480, 1000));
        assertEquals(NONE, classify("上滑继续播放", 240, 880, 480, 1000));
    }

    private void refuseFirstGesture() {
        assertFalse(gate.observe(READY, 1, 0));
        assertTrue(gate.observe(READY, 1, 350));
        assertTrue(gate.rejected(350));
    }

    @Test public void rejectedDispatchRetriesOnceAfterConfirmation() {
        refuseFirstGesture();
        assertFalse(gate.observe(READY, 1, 700));
        assertFalse(gate.observe(READY, 1, 1050));
        assertTrue(gate.observe(READY, 1, 1400));
        assertFalse(gate.rejected(1400));
        for (int i = 5; i <= 40; i++) assertFalse(gate.observe(READY, 1, i * 350));
    }

    @Test public void retryStillRequiresTwoFreshSamples() {
        refuseFirstGesture();
        assertFalse(gate.observe(READY, 1, 1400));
        assertTrue(gate.observe(READY, 1, 1750));
    }

    @Test public void interruptionCancelsPendingRetry() {
        refuseFirstGesture();
        gate.interrupt();
        assertFalse(gate.observe(READY, 1, 900));
        assertFalse(gate.observe(READY, 1, 1600));
    }

    @Test public void otherWindowCannotReceiveRetry() {
        refuseFirstGesture();
        assertFalse(gate.observe(READY, 2, 900));
        assertFalse(gate.observe(READY, 2, 1600));
    }

    @Test public void lostPromptCancelsRetryButNextCountdownRearms() {
        refuseFirstGesture();
        assertFalse(gate.observe(NONE, 1, 700));
        assertFalse(gate.observe(READY, 1, 1000));
        assertFalse(gate.observe(READY, 1, 1350));
        assertFalse(gate.observe(COUNTDOWN, 1, 1700));
        assertFalse(gate.observe(READY, 1, 2000));
        assertTrue(gate.observe(READY, 1, 2350));
        assertTrue(gate.rejected(2350));
    }
}
