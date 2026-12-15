package cn.duanju.assistant;

import java.util.Locale;

final class DeviceGuide {
    final String accessibility;
    final String battery;

    private DeviceGuide(String accessibility, String battery) {
        this.accessibility = accessibility;
        this.battery = battery;
    }

    static DeviceGuide forBrand(String brand, String manufacturer) {
        String name = (brand + " " + manufacturer).toLowerCase(Locale.ROOT);
        if (name.contains("xiaomi") || name.contains("redmi") || name.contains("poco")) {
            return new DeviceGuide("更多设置、无障碍、已下载的应用", "后台自启动、应用智能省电、无限制");
        }
        if (name.contains("huawei") || name.contains("honor")) {
            return new DeviceGuide("辅助功能、无障碍、已安装的服务", "应用启动管理、手动管理、允许后台活动");
        }
        if (name.contains("oppo") || name.contains("oneplus") || name.contains("realme")) {
            return new DeviceGuide("其他设置、无障碍、下载的应用", "自启动管理、应用耗电管理、允许后台运行");
        }
        if (name.contains("vivo") || name.contains("iqoo")) {
            return new DeviceGuide("快捷与辅助、无障碍、已下载的应用", "自启动、高耗电后台运行、后台耗电管理");
        }
        if (name.contains("samsung")) {
            return new DeviceGuide("辅助功能、已安装的应用程序", "后台使用限制、从不休眠的应用程序");
        }
        return new DeviceGuide("无障碍、已下载的应用、已安装的服务", "电池、应用电池用量、后台使用");
    }
}
