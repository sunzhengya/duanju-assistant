package cn.duanju.assistant;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.StatusBarManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.text.format.DateUtils;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.Date;

public final class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Assistant state;
    private Switch automatic, floating;
    private Button action;
    private boolean authorized, connected;
    private String playerVersion;

    private final SharedPreferences.OnSharedPreferenceChangeListener listener = (prefs, key) -> render();
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (connected != SwipeService.connected()) render();
            else renderClock();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        state = new Assistant(this);
        setContentView(R.layout.main);
        View content = findViewById(R.id.content);
        int width = getResources().getConfiguration().screenWidthDp;
        if (width > 560) {
            int inset = Math.round((width - 560) * getResources().getDisplayMetrics().density / 2);
            content.setPadding(inset, content.getPaddingTop(), inset, content.getPaddingBottom());
        }
        automatic = findViewById(R.id.automatic);
        floating = findViewById(R.id.floating);
        action = findViewById(R.id.action);
        automatic.setOnClickListener(v -> state.enable(automatic.isChecked()));
        floating.setOnClickListener(v -> {
            state.prefs.edit().putBoolean(Assistant.FLOATING, floating.isChecked()).apply();
            if (floating.isChecked()) toast("在红果全屏播放时可拖动按钮，轻点暂停或继续");
        });
        findViewById(R.id.settings).setOnClickListener(v -> openSettings());
        findViewById(R.id.checks).setOnClickListener(v -> checks());
        findViewById(R.id.help).setOnClickListener(v -> help());
        findViewById(R.id.tile).setOnClickListener(v -> tileGuide());
        findViewById(R.id.mode).setOnClickListener(v -> chooseMode());
        findViewById(R.id.min15).setOnClickListener(v -> startTimer(15));
        findViewById(R.id.min30).setOnClickListener(v -> startTimer(30));
        findViewById(R.id.min60).setOnClickListener(v -> startTimer(60));
        findViewById(R.id.min90).setOnClickListener(v -> startTimer(90));
        findViewById(R.id.custom).setOnClickListener(v -> customTimer());
        findViewById(R.id.extend).setOnClickListener(v -> state.extendTimer());
        findViewById(R.id.cancel).setOnClickListener(v -> state.cancelTimer());
    }

    @Override protected void onResume() {
        super.onResume();
        playerVersion = playerVersion();
        if (!SwipeService.connected() && state.end() != 0 && state.remaining() == 0) state.enable(false);
        state.prefs.registerOnSharedPreferenceChangeListener(listener);
        render();
        handler.postDelayed(tick, 1000);
    }

    @Override protected void onPause() {
        state.prefs.unregisterOnSharedPreferenceChangeListener(listener);
        handler.removeCallbacks(tick);
        super.onPause();
    }

    private TextView label(int id) { return findViewById(id); }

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

    @SuppressWarnings("deprecation")
    private String playerVersion() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(Assistant.TARGET, 0);
            return info.versionName == null ? "已安装" : info.versionName;
        } catch (PackageManager.NameNotFoundException missing) {
            return null;
        }
    }

    private void render() {
        authorized = authorized();
        connected = SwipeService.connected();
        boolean ready = authorized && connected;
        automatic.setEnabled(ready);
        automatic.setChecked(ready && state.enabled());
        floating.setChecked(state.floating());
        findViewById(R.id.settings).setVisibility(authorized ? View.VISIBLE : View.GONE);
        if (!authorized) {
            hero("需要无障碍权限", "授权后，助手可在红果出现继续观看提示时，替你上滑一次。", "去无障碍设置", this::openSettings);
        } else if (!connected) {
            hero("服务尚未连接", "系统已授权。若一直未连接，请检查后台限制，或尝试重新开启服务。", "检查设备", this::checks);
        } else if (playerVersion == null) {
            hero("未找到红果短剧", "请先安装红果短剧，再回到这里开启自动上滑。", "查看设备信息", this::checks);
        } else if (!state.enabled()) {
            hero("已暂停", "开启后仅对前台的红果短剧生效，广告倒计时期间不会上滑。", "开启自动上滑", () -> state.enable(true));
        } else {
            hero("已开启", "保持亮屏、解锁并全屏播放。横竖屏都能识别继续提示，自动上滑一次。", "打开红果短剧", this::openPlayer);
        }
        String result = !authorized ? "待授权" : !connected ? "未连接" : playerVersion == null ? "未安装红果" : "服务已连接";
        label(R.id.check_label).setText(result);
        label(R.id.check_label).setTextColor(getColor(ready && playerVersion != null ? R.color.good : R.color.bad));
        long time = state.prefs.getLong("time", 0);
        String when = time == 0 ? "" : "  " + (DateUtils.isToday(time)
                ? DateFormat.getTimeInstance(DateFormat.SHORT) : DateFormat.getDateInstance(DateFormat.SHORT))
                .format(new Date(time));
        label(R.id.last_time).setText("最近状态" + when);
        label(R.id.recent).setText(state.prefs.getString("last", "暂无识别记录"));
        label(R.id.mode_label).setText(state.mode().label);
        renderClock();
    }

    private void hero(String status, String instruction, String text, Runnable onClick) {
        label(R.id.status).setText(status);
        label(R.id.status).setTextColor(getColor(connected && state.enabled() && playerVersion != null
                ? R.color.good : R.color.link));
        label(R.id.instruction).setText(instruction);
        action.setText(text);
        action.setOnClickListener(v -> onClick.run());
    }

    private void renderClock() {
        String count = state.today() + " 次";
        if (!count.contentEquals(label(R.id.count).getText())) label(R.id.count).setText(count);
        long left = state.remaining();
        boolean active = left > 0;
        findViewById(R.id.running).setVisibility(active ? View.VISIBLE : View.GONE);
        findViewById(R.id.presets).setVisibility(active ? View.GONE : View.VISIBLE);
        findViewById(R.id.custom).setVisibility(active ? View.GONE : View.VISIBLE);
        if (active) {
            label(R.id.remaining).setText(SleepTimer.remaining(left));
            boolean canExtend = left <= (SleepTimer.MAX_MINUTES - 15) * SleepTimer.MINUTE;
            findViewById(R.id.extend).setEnabled(canExtend);
            findViewById(R.id.extend).setAlpha(canExtend ? 1f : .4f);
        }
    }

    private void startTimer(int minutes) {
        if (!SwipeService.connected() || !state.enabled()) {
            toast("请先开启自动上滑");
            return;
        }
        state.startTimer(minutes);
        toast(minutes + " 分钟后" + state.mode().label);
    }

    private void customTimer() {
        Sheets sheet = new Sheets(this, "自定义时长");
        EditText minutes = new EditText(this);
        minutes.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutes.setTextColor(getColor(R.color.ink));
        minutes.setHintTextColor(getColor(R.color.secondary));
        minutes.setHint("1 到 720 分钟");
        sheet.add(minutes);
        Button start = sheet.button("开始定时", () -> {});
        start.setOnClickListener(v -> {
            int value;
            try {
                value = Integer.parseInt(minutes.getText().toString());
            } catch (NumberFormatException invalid) {
                value = 0;
            }
            if (value < 1 || value > SleepTimer.MAX_MINUTES) {
                minutes.setError("请输入 1 到 720 之间的整数");
                return;
            }
            sheet.dismiss();
            startTimer(value);
        });
        sheet.show();
    }

    private void chooseMode() {
        Sheets sheet = new Sheets(this, "定时结束时");
        sheet.note("到时会停止自动上滑。仅当红果仍在前台全屏时才返回桌面。其他应用、分屏或锁屏时不会操作。");
        sheet.note("返回桌面后，红果可能继续播放声音。手动暂停自动上滑会取消定时。");
        if (Build.VERSION.SDK_INT < 28) sheet.note("Android 9 及以上可选择自动锁屏。");
        else sheet.note("选择锁屏后，助手会先确认已到达系统桌面，再锁定手机。");
        for (SleepTimer.Mode mode : SleepTimer.Mode.values()) {
            if (mode == SleepTimer.Mode.LOCK && Build.VERSION.SDK_INT < 28) continue;
            sheet.button(mode.label + (state.mode() == mode ? "   ✓" : ""),
                    () -> state.prefs.edit().putString(Assistant.MODE, mode.name()).apply());
        }
        sheet.show();
    }

    private void checks() {
        DeviceGuide guide = DeviceGuide.forBrand(Build.BRAND, Build.MANUFACTURER);
        PowerManager power = getSystemService(PowerManager.class);
        boolean exempt = power.isIgnoringBatteryOptimizations(getPackageName());
        Sheets sheet = new Sheets(this, "设备检查");
        sheet.note(Build.BRAND + "  " + Build.MODEL + "  ·  Android " + Build.VERSION.RELEASE);
        sheet.check("无障碍权限", authorized, authorized ? "已授权" : "请在系统设置中开启");
        sheet.check("服务连接", connected, connected ? "已连接" : "尚未连接");
        sheet.check("红果短剧", playerVersion != null, playerVersion == null ? "未检测到" : playerVersion);
        sheet.note("系统电池优化" + (exempt ? "已豁免" : "未豁免") + (power.isPowerSaveMode() ? "，省电模式已开启" : ""));
        sheet.note("授权时可在系统设置中搜索\n" + guide.accessibility + "，找到「短剧助手」。");
        sheet.note("若服务经常断开，请手动检查\n" + guide.battery + "。菜单名称随系统版本变化，运行正常时无需调整。");
        sheet.button("管理无障碍权限", this::openSettings);
        sheet.button("应用信息与后台设置", () -> open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName()))));
        sheet.button("系统电池优化", () -> open(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        sheet.show();
    }

    private void help() {
        Sheets sheet = new Sheets(this, "使用说明");
        sheet.note("1   在无障碍设置中启用短剧助手，返回这里打开自动上滑。");
        sheet.note("2   打开红果短剧，保持亮屏、解锁并全屏播放。助手会在竖屏底部或横屏右上角识别继续提示，不跳过广告。");
        sheet.note("3   可开启悬浮开关，拖动到屏幕边缘，轻点暂停或继续。暂停会取消定时。");
        sheet.note("4   先选择定时结束时的操作，再点时长开始。若系统关闭了服务，返回桌面或锁屏可能无法执行。");
        sheet.note("今日上滑只计已完成的手势，不代表播放集数。文字无法识别时请手动上滑。");
        sheet.note("无障碍权限允许读取界面并执行手势。助手不保存页面文字，只在本地保存设置、今日次数和最近状态。");
        sheet.show();
    }

    private void tileGuide() {
        Sheets sheet = new Sheets(this, "下拉快捷开关");
        sheet.note("下拉通知栏，进入快捷开关编辑，把「" + getString(R.string.tile_label)
                + "」拖到常用区域。轻点可暂停或继续。");
        sheet.note("请先开启无障碍服务。暂停会取消定时，锁屏时不能切换。");
        if (Build.VERSION.SDK_INT >= 33) {
            sheet.button("添加快捷开关", () -> getSystemService(StatusBarManager.class).requestAddTileService(
                    new ComponentName(this, SwipeTile.class), getString(R.string.tile_label),
                    Icon.createWithResource(this, R.drawable.ic_swipe), getMainExecutor(),
                    result -> toast(result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED
                            || result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                            ? "快捷开关已添加" : "未添加，可下拉通知栏手动编辑")));
        }
        sheet.show();
    }

    private void openSettings() { open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }

    private void openPlayer() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(Assistant.TARGET);
        if (launch != null) open(launch);
        else toast("请确认已安装红果短剧并手动打开");
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            toast("系统未提供此入口，请手动打开");
        }
    }

    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }
}
