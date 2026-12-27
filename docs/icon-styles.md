# 系统图标

糯米纸只分发一个 APK。打开 **图标 → 系统图标**，点一个系统文件夹，再点底部的应用按钮。每个文件夹预览 1 至 9 个原图标，点击只选择整套系统。预览数量与本机需要替换的数量可能不同。桌面调起的单图选择器和搜索结果保留原来的图标列表。

## 在手机上验证

1. 在 Nova 里先选一次「糯米纸」或「糯米纸预览版」。如果快捷方式曾经手工指定图标，用应用抽屉做对照。
2. 在糯米纸里选「小米」。页面下方会显示本机匹配数量。滑到末尾点 **查看匹配详情**，核对适配入口、本机入口和资源名。比如小米时钟匹配 `com.android.deskclock/.DeskClockTabActivity`，普通 `.DeskClock` 保留原有动态时钟。小米和锤子都可以替换 `com.android.browser/.BrowserActivity`，同包的 `.MainActivity` 保持原样。
3. 点 **应用小米图标**。首次需要时，按提示允许糯米纸安装应用并返回。授权只用于安装包内同签名的自身资源，可在系统设置中撤销。取消确认后保留原图。
4. 回到桌面检查时钟、浏览器和应用抽屉。再切换到「锤子」和「通用」。测试自动刷新期间保持当前主题，避免重选图标包或清除缓存。桌面有自己的图标缓存，刷新时机可能不同。
5. 如果图标没变，用 **复制详情** 记录匹配情况，再记录桌面版本、系统提示和桌面实际显示的图标。只在主动复制时写入剪贴板。留存结果后可重新选择一次主题，排查桌面缓存。

**按设备推荐** 根据手机品牌或厂商选择文件夹，需要再点应用才会生效。没有匹配品牌时选通用。正在预约时更换文件夹会更新预约，也可以取消。

## 哪些图标会切换

[系统清单](../app/src/main/res/xml/blueprint_icon_variants.xml) 记录了 17 个系统和 1 个通用选项。已经具有专属启动项的图标继续按原有 `appfilter.xml` 自动匹配。下表列出需要根据系统切换资源的 14 个启动项，其中浏览器和录音机各有两种品牌替代图。

| 系统 | 按完整启动项切换的图标 |
| --- | --- |
| 通用 Android | 恢复全部 14 个启动项的通用图标 |
| 小米 HyperOS / MIUI | 时钟、浏览器、SIM 卡工具 |
| OPPO ColorOS | 录音机 |
| 华为 EMUI | 录音机、计算器 |
| 一加 OxygenOS | 设置、短信 |
| 锤子 Smartisan OS | 文件管理、应用商店、浏览器 |
| 努比亚 | 录音机 |
| 联想 ZUI | 文件管理、应用商店 |
| Google Pixel | 电话、相机 |

三星、索尼、诺基亚、魔趣、vivo、荣耀、Nothing、黑莓和 LineageOS 共用通用映射。选择这些系统时会撤销上一套的替换项。它们之间互切只记录选择，无需安装资源。

## 维护与构建原理

- 在清单中添加一个 `system` 即可生成一个文件夹。`preview` 使用现有图标资源名。只有需要替换的完整组件才添加 `icon`。同一组件跨系统共用同一别名和通用图。原始映射只有通用图时，显式写入 `source="standard"`。目前 SIM 卡工具、华为计算器、OPPO 与华为共用的录音机、一加设置和短信、Pixel 电话和相机使用该规则，锤子浏览器也复用已有的小米浏览器入口。新增替代图要在对应机型上核实实际 Activity。
- [构建脚本](../scripts/icon_variants.py) 只在构建目录合并已登记组件的缩写、全名和重复映射，输出到资源和 assets。其他组件、动态时钟规则、原图和选图清单保持不变。发现意外的原图或特殊规则会中止构建。Blueprint 将每个别名对应的所有原图加入应用名和商店入口查询。
- 主包中的别名默认指向通用图。每个资源分包都提供完整的 14 个引用，防止跨系统切换时残留上一套。共 9 种资源配置 × 6 层，内置 54 个分包。每次需要变更资源时只写入其中一个。分包不含图片、代码和私钥。手机只提交安装会话，完成后重新读取实际资源。
- Android 12 起在满足[系统条件](https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams#setRequireUserAction(int))时请求免确认更新，厂商仍可能要求确认。连续切换预留约 32 秒间隔，可预约下一次，后台任务受系统调度影响。Android 11 及更早版本需要通过安装界面确认。
- Android 14 起增加分包时请求[保留运行进程](https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams#setDontKillApp(boolean))。前六次逐层追加，第七次回收旧层。回收、旧版系统安装和覆盖升级可能关闭页面。重新打开后以系统实际解析到的图标为准。
- **升级后自动恢复** 默认关闭。开启后，覆盖安装更高版本时会尝试恢复上次成功的整套选择。若系统需要确认，回到页面手动应用。从原双开关版升级时，只有两项都选了小米才自动迁移整套，单独选过一项时保留手动确认。选择记录排除在云备份和设备迁移之外。

## 构建与签名

需要 JDK 17、Python 3、Android SDK Platform 37.0（`platforms;android-37.0`）和 Build Tools 37.0.0。默认用 `python3`，可设置 `PYTHON` 指向本地解释器。在糯米纸仓库根目录执行以下命令。

```sh
python3 -B -m unittest discover -s scripts/tests
./gradlew -PoblatumPreview=true :app:testDebugUnitTest :Blueprint:library:testDebugUnitTest :app:assembleRelease
python3 scripts/icon_variants.py verify --tools "$ANDROID_HOME/build-tools/37.0.0" app/build/outputs/apk/release/*.apk
```

默认通过 Gradle 联合构建同级的 `../Blueprint`，也可用 `-PblueprintPath=/path/to/Blueprint` 指定目录。糯米纸分支在 `2.5.1.0-oblatum` 基础上合入了 [Blueprint 2.6.0](https://github.com/jahirfiquitiva/Blueprint/releases/tag/2.6.0) 和[官方主线修复](https://github.com/jahirfiquitiva/Blueprint/commit/63e9024d92fd7caa5ae73b529d14cb7c91249c7c)，最低支持 Android 7.0。联合构建需要同时包含本次的 `IconSystem`、`IconVariant` 和 `createIconsHeader()`。如已发布包含本次改动的 JitPack 标签，可用 `-PblueprintVersion=<新标签>` 替代本地依赖。这时独立执行 Blueprint 的库测试。

预览使用 `com.oblatum.iconpack.preview` 和本机调试签名。用同一证书、递增的 `-PoblatumPreviewCode=<整数>` 测覆盖升级。正式发布保留 `com.oblatum.iconpack`，按原流程递增 [MyApp.kt](../buildSrc/src/main/java/MyApp.kt) 的版本码。避免安装带 `testOnly` 标记的 IDE 临时包。

正式构建在可信环境提供 `OBLATUM_KEYSTORE` 绝对路径、`SIGNING_KEY_ALIAS`、`SIGNING_STORE_PASSWORD` 和 `SIGNING_KEY_PASSWORD`。执行 `./gradlew :app:assembleRelease` 并运行上述 `verify`。分包先签，主包后签。缺失签名材料时构建会停止。发布前同步两仓改动，建议把 CI 变量 `OBLATUM_BLUEPRINT_REF` 固定到已审查的 Blueprint 提交，默认读取 `master-oblatum`。不要将密钥或口令提交到仓库。

只分发校验通过的外层 APK。渠道重签、拆分或重新优化资源可能导致分包失效，需复检实际分发文件并在目标系统验证。当前实现使用安装权限自更新资源，受 [Google Play 安装权限政策](https://support.google.com/googleplay/android-developer/answer/16558241?hl=en) 和[设备及网络政策](https://support.google.com/googleplay/android-developer/answer/16559646?hl=en)限制，不适合直接发布到 Google Play。其他渠道需单独核实。
