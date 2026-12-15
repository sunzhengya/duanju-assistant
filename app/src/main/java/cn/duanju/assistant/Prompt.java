package cn.duanju.assistant;

import java.util.regex.Pattern;

/** Match the player's resume hint, never ad copy or a general "swipe" label. */
enum Prompt {
    NONE, READY, COUNTDOWN;

    static final String SEARCH_TEXT = "上滑";
    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}\\u200b]+");
    private static final Pattern WAIT = Pattern.compile(
            "[0-9０-９]*(?:秒|[sS])后可继续上滑(?:观看|播放|看)(?:短剧|剧集)?");

    static Prompt classify(CharSequence label, int x, int y, int width, int height) {
        if (label == null || label.length() > 64 || x < 0 || x >= width || y < 0 || y >= height) {
            return NONE;
        }
        if (width > height) {
            if (x < width * 0.50 || y > height * 0.25) return NONE;
        } else if (y < height * 0.80) return NONE;
        String text = SPACES.matcher(label).replaceAll("");
        if (WAIT.matcher(text).matches()) return COUNTDOWN;
        switch (text) {
            case "上滑继续观看短剧":
            case "上滑继续播放短剧":
            case "上滑继续看短剧":
            case "上滑继续观看剧集":
                return READY;
            default:
                return NONE;
        }
    }

    Prompt merge(Prompt other) {
        if (this == COUNTDOWN || other == COUNTDOWN) return COUNTDOWN;
        if (this == READY || other == READY) return READY;
        return NONE;
    }
}
