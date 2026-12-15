package cn.duanju.assistant;

import android.content.SharedPreferences;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public final class SwipeTile extends TileService {
    private Assistant state;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener =
            (p, key) -> { if (Assistant.ENABLED.equals(key)) refresh(); };

    @Override public void onCreate() {
        super.onCreate();
        state = new Assistant(this);
    }

    @Override public void onStartListening() {
        state.prefs.registerOnSharedPreferenceChangeListener(listener);
        refresh();
    }

    @Override public void onStopListening() {
        state.prefs.unregisterOnSharedPreferenceChangeListener(listener);
    }

    @Override public void onClick() {
        if (!isLocked() && SwipeService.connected()) state.enable(!state.enabled());
        refresh();
    }

    private void refresh() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean ready = SwipeService.connected();
        tile.setState(!ready ? Tile.STATE_UNAVAILABLE :
                state.enabled() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(ready ? getString(R.string.tile_label) : "请开启短剧助手");
        tile.updateTile();
    }
}
