package cn.duanju.assistant;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.Date;

public final class MainActivity extends Activity {
    private SharedPreferences prefs;
    private Switch automatic;
    private TextView status, instruction, recent;
    private Button action, settings;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);
        prefs = getSharedPreferences(SwipeService.PREFS, MODE_PRIVATE);
        automatic = findViewById(R.id.automatic);
        status = findViewById(R.id.status);
        instruction = findViewById(R.id.instruction);
        recent = findViewById(R.id.recent);
        action = findViewById(R.id.action);
        settings = findViewById(R.id.settings);
        automatic.setOnClickListener(v -> setEnabled(automatic.isChecked()));
        settings.setOnClickListener(v -> openSettings());
    }

    private void setEnabled(boolean enabled) {
        prefs.edit().putBoolean(SwipeService.ENABLED, enabled).apply();
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private boolean authorized() {
        AccessibilityManager manager = getSystemService(AccessibilityManager.class);
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            ServiceInfo service = info.getResolveInfo().serviceInfo;
            if (getPackageName().equals(service.packageName)
                    && SwipeService.class.getName().equals(service.name)) return true;
        }
        return false;
    }

    private void render() {
        boolean granted = authorized();
        boolean enabled = granted && prefs.getBoolean(SwipeService.ENABLED, false);
        automatic.setEnabled(granted);
        automatic.setChecked(enabled);
        settings.setVisibility(granted ? View.VISIBLE : View.GONE);
        if (!granted) {
            status.setText("需要无障碍权限");
            instruction.setText("在系统无障碍设置中找到「短剧助手」，允许服务后回到这里开启自动上滑。");
            action.setText("去无障碍设置");
            action.setOnClickListener(v -> openSettings());
        } else if (!enabled) {
            status.setText("自动上滑已关闭");
            instruction.setText("无障碍服务已授权，开启后仅对红果短剧生效。");
            action.setText("开启自动上滑");
            action.setOnClickListener(v -> setEnabled(true));
        } else {
            status.setText("已开启，等待红果提示");
            instruction.setText("正常播放时不会操作。需要暂停时，回到这里关闭上方开关。");
            action.setText("打开红果短剧");
            action.setOnClickListener(v -> openPlayer());
        }
        long time = prefs.getLong(SwipeService.TIME, 0);
        if (time == 0) {
            recent.setText("还没有识别到广告底部的提示");
        } else {
            recent.setText(getString(R.string.recent_format, prefs.getString(SwipeService.LAST, ""),
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(new Date(time))));
        }
    }

    private void openSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "请在系统设置中搜索「无障碍」", Toast.LENGTH_LONG).show();
        }
    }

    private void openPlayer() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(SwipeService.TARGET);
        if (launch != null) {
            try {
                startActivity(launch);
                return;
            } catch (ActivityNotFoundException ignored) {
                // Fall back to a manual launch if the launcher entry changed.
            }
        }
        Toast.makeText(this, "未找到红果短剧，请确认已安装并手动打开", Toast.LENGTH_LONG).show();
    }
}
