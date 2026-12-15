# 短剧助手 · 红果短剧自动上滑工具（Android）

**短剧助手**是一款为红果短剧听剧用户设计的第三方安卓应用。广告播完后，屏幕底部出现「上滑继续观看短剧」时，助手会通过无障碍服务自动上滑一次，省去拿起手机手动上滑的步骤。

适用于 **Android 8.0 及以上**手机。使用时请保持屏幕亮起、手机解锁，并让红果短剧在前台竖屏全屏播放。

*Duanju Assistant is an unofficial Android accessibility app for Hongguo Duanju. It swipes up once when the prompt to resume playback appears after an ad.*

## 下载安装

**[下载最新版 APK](https://github.com/sunzhengya/duanju-assistant/releases/latest/download/duanju-assistant.apk)** · [更新说明与校验信息](https://github.com/sunzhengya/duanju-assistant/releases/latest) · [从源码构建](#从源码构建-apk)

在安卓手机上打开下载的 `.apk` 文件，按系统提示安装。如果之前安装过调试版，因签名不同无法覆盖安装，请先卸载旧版短剧助手。卸载会清除本地设置，安装后需要重新授权。

## 如何开启红果短剧自动上滑

1. 打开「短剧助手」，点「去无障碍设置」。
2. 在系统的已安装服务或已下载的应用中找到「短剧助手」，阅读权限提示，确认后开启服务。
3. 回到助手，开启「自动上滑」，点「打开红果短剧」。首次使用请在方便看屏幕时测试一轮。
4. 需要暂停时，回到助手关闭「自动上滑」。要取消授权，点「管理无障碍权限」，在系统设置中关闭服务。

## 常见问题

### 能跳过广告或自动连播下一集吗？

助手不会跳过广告，也不会点击广告或「查看详情」。即使倒计时到了 0 秒，它也会等到出现上滑提示才执行手势。「已完成一次上滑手势」只表示系统执行了手势，是否播放下一集取决于红果短剧。

### 可以息屏或切到后台听剧吗？

锁屏、息屏或切到其他应用后，助手会停止上滑。它不提供后台播放功能。

### 为什么看到了提示，却没有自动上滑？

助手只识别屏幕底部 20% 区域内可见控件的文字或内容描述。如果提示直接画在视频里、文字被拆成多个控件，或新版红果更改了文案，助手可能读不到完整提示。此时请手动上滑。

可以回到助手查看「最近一次识别」。如需[反馈问题](https://github.com/sunzhengya/duanju-assistant/issues)，请附上手机型号、Android 版本、红果短剧版本、实际提示文字和识别结果。

## 无障碍权限与隐私

系统的无障碍授权允许读取界面和执行手势。应用只订阅红果短剧（`com.phoenix.read`）的事件，读取提示前会检查活动窗口，手势前会再次确认。应用没有网络权限，不截屏、不记录页面文字，仅在本地保存开关、最近一次识别或手势结果及时间。

## 真机验证清单

| 看到的画面 | 应有行为 |
| --- | --- |
| 正常剧集、广告商品、查看详情 | 无操作 |
| 7秒后可继续上滑观看短剧 | 等待，即使到了 0 秒也不凭计时器上滑 |
| 上滑继续观看短剧 | 两次确认后，从屏幕中下方向上滑动一次 |
| 同一提示一直停留 | 不重复滑动 |
| 进入下一集，后面再次出现广告 | 重新识别 |
| 确认期间切出红果、锁屏或暂停 | 取消待执行动作 |

## 从源码构建 APK

项目使用 Java 开发。准备好 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0 后，可以用 Android Studio 打开项目根目录，或设置 `ANDROID_HOME` 后在命令行运行以下命令。

```sh
git clone https://github.com/sunzhengya/duanju-assistant.git
cd duanju-assistant
./gradlew testDebugUnitTest assembleDebug
```

调试包位于 `app/build/outputs/apk/debug/app-debug.apk`。测试使用用户截图中的提示文字和相对位置，不包含截图或广告素材。真机验证还需在安装红果的手机上进行。

## 发布新版（维护者）

将应用代码、资源或构建配置合入 `main` 即可发版。[Auto Tag](https://github.com/sunzhengya/duanju-assistant/actions/workflows/auto-tag.yml) 自动递增补丁号（如 `v0.1.0` → `v0.1.1`），为该提交创建标签并启动 [Android Release](https://github.com/sunzhengya/duanju-assistant/actions/workflows/release.yml)。只改文档、单元测试或工作流不会触发发布。

测试、构建和签名校验通过后，GitHub 会发布 APK、SHA-256 校验文件和更新说明。首页下载链接自动指向最新版。如果构建失败，标签会保留，可在 Actions 中重跑失败的任务。

- 标签格式为 `v主版本.次版本.修订号`，必须高于最新正式版。工作流从标签生成 `versionName` 和 `versionCode`，无需手改 Gradle。后两段各为 0–999，不带前导零。
- 在 `main` 上手动运行 **Auto Tag** 可演练版本计算、构建和临时签名，不会创建标签或 Release。
- 正式签名使用 `android-release` 环境中的 `ANDROID_KEYSTORE_BASE64` 和 `ANDROID_KEYSTORE_PASSWORD`。保留原密钥的离线备份，切勿提交密钥或密码。

## 开源协议

短剧助手采用 [MIT 许可证](LICENSE)。允许使用、修改、分发和商用，请保留版权声明和许可声明。
