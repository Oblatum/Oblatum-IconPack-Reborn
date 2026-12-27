# Miuix 与 Blueprint

糯米纸使用 [Miuix 0.9.5-rc03](https://github.com/compose-miuix-ui/miuix) 的 `miuix-ui`、`miuix-preference`、`miuix-blur`、`miuix-glass` 与 `miuix-icons-symbol`。Compose 编译器与 Kotlin 共用 [Versions.kotlin](../buildSrc/src/main/java/Versions.kt)，各 Miuix 模块共用 `Versions.miuix`。只有 [app 模块](../app/build.gradle) 应用 Compose 插件，`Blueprint` 库零 Compose/Miuix 依赖。Miuix 的 [Apache 2.0 许可](../app/src/main/assets/licenses/miuix.txt) 随 APK 分发。

## 平行三风格架构（界面风格切换）

设置中的「界面风格」（`HyperOsStyle.current()` / `AppStyle`）控制主应用与子页的呈现模式，采用 **「1 套 Blueprint XML + 1 套 Miuix 交互骨架 × 2 套材质皮肤」** 架构，业务页面零分叉：

- **糯米纸艺（`AppStyle.OBLATUM_PAPER`，默认）**：基于同一套 Miuix 导航与滚动骨架，在 `Theme`、`Chrome` 与基础原语三个薄层切换为 `@oblatum/ui` 现代纸艺设计语言：
  - [OblatumTheme](../app/src/main/kotlin/com/oblatum/iconpack/ui/miuix/OblatumTheme.kt) 注入宣纸桌布画布（`#E5E8EE` 柔光底纸画布 / `#F6F6F4` 棉卡纸 / 源自糯米纸图标 `#41C6F0` 的天青主色 `#0A88B4`）与暗室 V4 组合 ④ 防融冷曜石（`#12151B` 或 OLED `#000000` 画布 / `#222630` 冷曜石卡纸 + `#384052` 未选中轨道 + 矿物天青 `#4AB4DA`）。
  - [OblatumPaperOptics](../app/src/main/kotlin/com/oblatum/iconpack/ui/miuix/OblatumPaperOptics.kt) 与 [OblatumVellum](../app/src/main/kotlin/com/oblatum/iconpack/ui/miuix/OblatumVellum.kt) 复用 `miuix-blur` 的实时 `Backdrop`，在 Android 13+ 通过 64×64 Ulichney 蓝噪声秩矩阵与级联 AGSL `RuntimeShader` 渲染 **渐进模糊 × 渐进喷砂顶栏**（底图模糊半径、Ulichney 双频喷砂微粒密度与局部磨砂散射同步由密到疏五次平滑收敛至 0），浮空底栏/按钮/弹层则保持 **细腻棉纸（默认）** 360° 有机纸浆光学；并提供画纸底纹画布（`oblatumPaperCanvas`）、L0 平铺/凸起/叠纸露边棉卡纸（`OblatumSurfaceCard`）、L2 凸起单层胶囊（`OblatumSurfacePill`）、L3 金标准 v2 贴合糯米纸 + OKLCH 自动喷砂主按钮（`OblatumPrimaryButton`）、`<ob-switch>` 纸艺圆扣开关（`OblatumSwitchPreference`）、浮空宣纸底栏（`OblatumVellumDock`）、浮空宣纸弹层与弹窗（`OblatumVellumBottomSheet` / `OblatumOverlayDialog`）；Android 7–12 自动降级为渐进喷砂 / 哑光宣纸。
  - 设置页在糯米纸艺模式下额外提供「浮空宣纸质感」（细腻棉纸默认 / 宣纸粗浆 / 柔雾薄纸）与「深色模式纯黑画布（OLED）」两项实时调节。
- **HyperOS（`AppStyle.HYPEROS`）**：使用原生 Miuix 浅/深色板与 `miuix-glass` 液态玻璃外壳（`GlassTopAppBar` / `GlassNavigationBar` / `GlassBottomSheet` / `GlassIconButton`，API 24–32 自动回退标准 Miuix 组件）。
- **Material（`AppStyle.MATERIAL`）**：[MainActivity](../app/src/main/kotlin/com/oblatum/iconpack/MainActivity.kt) 与 [OblatumSettingsActivity](../app/src/main/kotlin/com/oblatum/iconpack/ui/miuix/OblatumSettingsActivity.kt) 运行完整原版 Blueprint / Frames Material 3 XML 界面；外部启动器选图（`pickerKey != 0`）始终保留 Blueprint 原生选择器路由。

## 页面分工

| 位置 | 糯米纸接入点 | 沿用的行为 |
| --- | --- | --- |
| 主壳（HyperOS 开启） | [MiuixMainShell](../app/src/main/kotlin/com/oblatum/iconpack/ui/miuix/MiuixMainShell.kt) + 五个 Tab 内容页 | 数据全部由 Blueprint / Frames / Kuper 现有 ViewModel 提供，应用、申请、快捷方式扫描、壁纸查看器直接复用 Blueprint/Frames 核心逻辑。 |
| 设置页（HyperOS 开启） | [MiuixSettingsScreen](../app/src/main/kotlin/com/oblatum/iconpack/ui/miuix/MiuixSettingsScreen.kt) | 读写 Frames `Preferences`、`LocalesViewModel`、`clearDataAndCache()` 与 `HyperOsStyle`。 |
| 图标页首行（经典模式） | [IconStylesHeader](../app/src/main/kotlin/com/oblatum/iconpack/variants/IconStylesHeader.kt) 通过 `createIconsHeader()` 返回一行 | 分类、搜索和外部桌面选图由 Blueprint 处理。搜索期间或从桌面选单图时隐藏入口。 |
| 系统图标 | [IconStylesActivity](../app/src/main/kotlin/com/oblatum/iconpack/variants/IconStylesActivity.kt) + [SystemIcons](../app/src/main/kotlin/com/oblatum/iconpack/ui/miuix/SystemIcons.kt) | 点击文件夹选择整套。安装、预约、恢复由 `IconUpdates` 处理。 |
| 首次启动与弹窗 | [OblatumDialog](../app/src/main/kotlin/com/oblatum/iconpack/ui/miuix/OblatumDialog.kt) | 隐私正文从 `assets/privacy.txt` 读取，沿用原同意记录。 |
| 更新日志图示 | [ChangelogRelease](../../Blueprint/library/src/main/kotlin/dev/jahir/blueprint/data/models/ChangelogRelease.kt) + [OblatumChangelog](../app/src/main/kotlin/com/oblatum/iconpack/ui/miuix/OblatumChangelog.kt) + [ChangelogBottomSheetDialogFragment](../../Blueprint/library/src/main/kotlin/dev/jahir/blueprint/ui/fragments/dialogs/ChangelogBottomSheetDialogFragment.kt) | `changelog.xml` 支持 `<image src="changelog/xxx.webp" darkSrc="..." caption="..." aspect="16:9" />` 与 `<item>` 任意混排，三种风格（糯米纸艺 / HyperOS / Material 3）均支持 WebP 异步解码、深色变体切换与点击全屏查看。 |

## 同步上游

1. 在 Blueprint 仓库按原流程同步官方代码。保留 `IconSystem`、`IconVariant`、`createIconsHeader()`、`RequestsViewModel` 的公开选择方法以及 `BlueprintActivity` 的 `useCustomContentShell` / `protected` 桥接辅助方法。无需在 Blueprint 添加任何 Compose 或 Miuix 依赖。
2. 验证命令：

```sh
./gradlew -PoblatumPreview=true :app:testDebugUnitTest :Blueprint:library:testDebugUnitTest :app:assembleDebug
./gradlew :Blueprint:library:dependencies --configuration releaseRuntimeClasspath
```

最后一条命令输出 Blueprint 库自身的依赖，确认 `top.yukonga.miuix.kmp` 仅出现在 `app` 模块中。
