package cn.duanju.assistant;

import java.util.regex.Pattern;

/** Match only the bottom playback hint, never ad copy or a general "swipe" label. */
enum Prompt {
    NONE, READY, COUNTDOWN;

    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}\\u200b]+");
    private static final Pattern WAIT = Pattern.compile("[0-9０-９]*秒后可继续上滑(?:观看|播放)短剧");

    static Prompt classify(CharSequence label, int centerY, int screenHeight) {
        if (label == null || label.length() > 64 || centerY < screenHeight * 0.80
                || centerY >= screenHeight) return NONE;
        String text = SPACES.matcher(label).replaceAll("");
        if (WAIT.matcher(text).matches()) return COUNTDOWN;
        return text.equals("上滑继续观看短剧") || text.equals("上滑继续播放短剧") ? READY : NONE;
    }

    Prompt merge(Prompt other) {
        if (this == COUNTDOWN || other == COUNTDOWN) return COUNTDOWN;
        if (this == READY || other == READY) return READY;
        return NONE;
    }
}
