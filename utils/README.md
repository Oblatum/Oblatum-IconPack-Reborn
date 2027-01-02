# 图标维护与构建脚本

所有命令都在**仓库根目录**执行，即包含 `gradlew`、`app/` 和 `utils/` 的目录。如果当前目录下有 `code/` 和 `content/`，先执行 `cd code`。下文用 `python` 指 Python 3，macOS 通常用 `python3`。`res/` 和 `assets/` 都位于 `app/src/main/` 下。

| 要做的事 | 执行顺序 |
| --- | --- |
| 只替换现有图标，资源名和组件都不变 | 替换 `app/src/main/res/drawable-nodpi/` 下的同名 PNG，构建检查 |
| 批量导入图标 | 准备输入 → `step1_getIconsXml.py` → 检查生成结果 → `step2_autoPack.py` → 检查改动 → 构建 |
| 比对待适配的应用 | 单独运行 `appfilter_compare.py`，只打印结果 |
| 补全多语言应用名 | 确认正式 `appfilter.xml` 已更新 → `auto_appname.py --dry-run --max 5` → 确认后正式运行 |
| 更新图标预览列表 | 核对 `res/xml/drawable.xml` 后运行 `drawable2iconpack.py` |

> **平台限制**　`step1`、`step2` 和 `appfilter_compare.py` 使用 Windows 路径，`step1` 还调用 `copy` 和 `rd`。在 macOS/Linux 上直接运行可能找不到文件或生成带反斜杠的错误目录。下文记录的是现有脚本的行为。

## 批量导入图标

### 1. 准备输入并生成待检查文件

将每个 PNG 命名为 `包名.png`，例如 `org.fdroid.fdroid.png`，放在 [utils/input/](input/) 下。建议提前准备好 192 × 192 像素的图片。

**先核对整个输入目录。** 脚本会处理所有以 `.png` 结尾的文件，包括仓库自带的样本。在 `c04ccf5` 中，31 个 PNG 有 27 个包名已出现在正式映射中。新增的 PNG 默认被 [input/.gitignore](input/.gitignore) 忽略，不能只靠 `git status` 判断本次输入。

[step1_getIconsXml.py](step1_getIconsXml.py) 依赖 `requests` 和 `pypinyin`。它按包名查询 AppTracker，查不到时从 [input/appfilter.xml](input/appfilter.xml) 取首条匹配记录。这里的 `drawable` 是应用显示名，脚本会把它转换成拼音资源名。遇到不支持的字符时，按提示修正名称。

> **运行前检查两个输出目录。** 脚本会删除 `utils/output/` 下旧的 XML 和更新说明。Windows 清理命令还会递归删除仓库根目录下的 `output\icons`，却会留下实际输出目录 `utils\output\icons` 中的旧图标。请先确认前者没有要保留的文件，后者没有上批次的图标。

```sh
python utils/step1_getIconsXml.py
```

检查 `utils/output/`，确认以下内容都属于本批次。

| 产物 | 检查内容 |
| --- | --- |
| `icons/*.png` | 图标和资源名一一对应，没有重名覆盖或上次遗留的文件 |
| `appfilter.xml` | 包名、启动 Activity 和资源名正确，未重复添加已有组件 |
| `drawable.xml` | 每个资源名都能找到对应的 PNG |
| `changelog.txt` | 应用名称和本次更新范围一致 |

两个 XML 都是待插入的片段。没有查到应用信息的包会被跳过。脚本末尾拼接统计信息时会触发 `TypeError`，此时文件可能已写出。请逐项核对后再继续。

### 2. 写入 Android 项目

[step2_autoPack.py](step2_autoPack.py) 需要可用的 `tkinter` 图形环境。非 192 × 192 的图片会在输出目录中被缩放，代码依赖旧版 Pillow 的 `Image.ANTIALIAS`。提前准备好目标尺寸可避免触发这段逻辑。

```sh
python utils/step2_autoPack.py
```

脚本按下列顺序直接写入，**中途报错不会回滚，重跑前先检查已有改动**。

1. 脚本提示输入版本名。直接回车保留版本，输入非空内容会更新 [MyApp.kt](../buildSrc/src/main/java/MyApp.kt) 中的 `versionName` 并把 `version` 加一。
2. [appfilter.xml](../app/src/main/res/xml/appfilter.xml) 在标记处追加组件映射。重复运行会重复追加。
3. [drawable.xml](../app/src/main/res/xml/drawable.xml) 替换 `New and Update` 标记区，合并并排序 `All` 列表。
4. [changelog.xml](../app/src/main/res/xml/changelog.xml) 更新版本标题并替换本次更新说明。
5. 将输出目录中的图标复制到 `app/src/main/res/drawable-nodpi/`，覆盖同名文件。

保留 XML 中的 `oblatum autoPack location` 注释和 `All` 分类标记。完成后用 `git status --short` 检查新增文件，用 `git diff -- app/src/main/res/xml buildSrc` 核对映射和版本。

### 3. 生成桌面映射

[app/build.gradle](../app/build.gradle) 在构建目录中生成 APK 使用的 XML，源文件保留在 `res/xml/`。构建时只合并[系统图标样式](../docs/icon-styles.md)登记的完整组件，生成的 `appfilter.xml` 同时进入资源和 assets。选图目录 `drawable.xml` 继续使用原图名称。

[step3_filecopy.py](step3_filecopy.py) 只在需要同步仓库中 `assets/` 的原始副本时手动运行。核对安装效果请用文档中的 `verify` 命令检查最终 APK。

## 独立工具

### 比对待适配应用

[appfilter_compare.py](appfilter_compare.py) 读取另行准备的 `utils/temp/appfilter.xml`，按包名在正式 `app/src/main/res/xml/appfilter.xml` 中搜索，打印 `finded` 和 `unfinded` 两组名称。该工具只读，不会自动使用 `utils/input/` 下的文件。

```sh
python utils/appfilter_compare.py
```

它按应用名合并条目，用子串匹配包名。名称相同、包名前缀相同或 XML 注释中的记录都可能影响结果。判断是否已适配时还要核对完整的 `包名/Activity`。

### 补全多语言应用名

[auto_appname.py](auto_appname.py) 从正式 `res/xml/appfilter.xml` 提取未被注释的映射。一个资源名对应多个包时取第一个包。脚本通过 AppTracker 查询应用名，优先使用 `requests`，未安装时可用标准库 `urllib`。

```sh
python utils/auto_appname.py --dry-run --max 5
```

预演仍会联网查询包名。确认统计结果后，执行 `python utils/auto_appname.py` 补齐缺失项。只有需要替换已有名称时才加 `--update`。

- 英文名称写入 `res/xml/appname.xml`，只取不含中文的 `en-US`。
- 中文名称写入 `res/xml-zh/appname.xml` 和 `res/xml-zh-rCN/appname.xml`，依次尝试 `zh-CN`、`zh-rCN`、`zh-Hans-CN`。
- 三份文件都必须已存在。正式运行会重新生成三份 XML，手写注释可能丢失。按 Ctrl+C 中断查询也可能写入部分结果。

### 同步更新日志与分类预览

[sync_changelog_drawable.py](sync_changelog_drawable.py) 以 `res/xml/changelog.xml` 最新 `<version>` 中的 `<icon drawable="..." />` 为单一数据源，自动同步 `res/xml/drawable.xml` 的 `New and Update` 区块、`assets/drawable.xml`、`assets/appfilter.xml` 与 `res/values/icon_pack.xml`（同时生成 `icons_preview` 与带包名冲突守卫的 ColorOS `icon_pack` 数组），并检查 `appname.xml` 中英文名称覆盖率。

```sh
python3 utils/sync_changelog_drawable.py
python3 utils/sync_changelog_drawable.py --check
```

### 重建图标预览列表

[drawable2iconpack.py](drawable2iconpack.py) 复用 [sync_changelog_drawable.py](sync_changelog_drawable.py) 的同一套逻辑，从 `app/src/main/res/xml/drawable.xml` 提取图标名并生成包含 `icons_preview` 与 `icon_pack` 的 [res/values/icon_pack.xml](../app/src/main/res/values/icon_pack.xml)。

```sh
python3 utils/drawable2iconpack.py
```

生成后可运行 `python3 utils/sync_changelog_drawable.py --check` 确认与 `appfilter.xml` 及变体配置保持同步。

## 构建与发布

项目使用 JDK 17、Python 3 和 Android SDK 36，默认与同级的 `Blueprint` 联合构建。macOS/Linux 使用 [gradlew](../gradlew)，Windows 使用 [gradlew.bat](../gradlew.bat)。在本地用 `./gradlew -PoblatumPreview=true :app:assembleDebug` 生成可与正式版共存的预览包。详见[构建与签名](../docs/icon-styles.md)。

| 工作流 | 执行内容 |
| --- | --- |
| [Build](../.github/workflows/build.yml) | 对 `sample`、`master` 的推送和目标为这两个分支的 PR 运行映射测试、两个工程的单元测试并检查预览 APK |
| [Release](../.github/workflows/release.yml) | 默认分支和版本标签使用发布证书同时签内置资源和主包。其他分支生成预览包。校验后上传单个 APK，仅版本标签发布 GitHub Release |

发布工作流在 Ubuntu 上调用 [scripts/inject-secrets.sh](../scripts/inject-secrets.sh)。它读取 `APPTRACKER_ACCESS_KEY` 和 `APPTRACKER_BASE_URL`，原地替换 [blueprint_setup.xml](../app/src/main/res/values/blueprint_setup.xml) 中的占位符。变量缺失时只会警告并继续替换。脚本使用 GNU `sed -i` 语法，macOS 自带的 `sed` 不兼容。普通图标维护无需运行此脚本，切勿提交含真实密钥的文件。
