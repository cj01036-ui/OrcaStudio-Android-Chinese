# OrcaStudio-Android-Chinese 汉化维护指南

> 用途：下次上游更新后，尽量少踩坑地重新汉化、构建并发布本仓库。
> 最近核实：2026-12-16。当前上游基线：`5ca6cec`（`BaIanced/OrcaStudio-Android`）。
> 本文件只描述本汉化 Fork 的约定；上游行为以原仓库为准。

## 0. 下次上游更新：最短安全路径

不要在本地直接改 `main` 后再慢慢测试。按下面的顺序做：

1. 从 `main` 建同步分支：`git switch main` → `git fetch upstream --no-tags` → `git switch -c sync/upstream-YYYYMMDD` → `git merge --no-ff upstream/main`。
2. 解决共享文件冲突，重点看第 3 节的改动触点。
3. 对比中英文资源：补齐新增字符串、检查变更过的英文、核对占位符和复数。
4. 在同步分支手动触发 `Android APK` 构建，先下载 **Actions Artifact** 真机测试。
5. 分支验证通过后，才把同步分支合入 `main`。
6. 合入 `main` 的 push 若包含 Android 改动，会触发构建并自动发布预发行版；确认新 Release 是中文版、签名正确后再通知用户安装。

**最重要的一条：** 不要在中文改动尚未合并时，在 `main` 上跑 APK 工作流。它会自动发布当前 `main` 的预发行版。之前 `android-v0.1.2-r1` 就是这样产生的英文基线包；它不是汉化版。

## 1. 仓库、分支与远程

| 项目 | 值 |
|---|---|
| 本仓库（origin） | `https://github.com/cj01036-ui/OrcaStudio-Android-Chinese` |
| 上游（upstream） | `https://github.com/BaIanced/OrcaStudio-Android` |
| 默认分支 | `main`（当前包含汉化代码和中文文档） |
| 初始汉化分支 | `i18n/zh-cn`（已合入 `main`；新工作请从 `main` 开分支） |
| 上游基线 | `5ca6cec`，2026-12-15 |
| 当前签名 | 本仓库自有签名，不使用也无法获得原作者私钥 |

原则：

- `origin` 是开发仓库；绝不向 `upstream` 推送。
- 上游同步使用合并提交，保留历史，不做 force push。
- 不在本机做 Android/C++ 原生构建；继续用现有 GitHub Actions。
- 不修改 `src-orca` 内的引擎源码，也不修改打印机通信协议。
- GitHub Actions 的 Fork 工作流必须启用过一次；若重建 Fork，需在 Actions 页点击启用。
- 上游 tag 与本 Fork 的历史 tag（`r1`、`r3`、`r4`）可能有同名；拉取上游时用 `git fetch upstream --no-tags`，避免本地 tag 混淆。
- 本机 Git 如果连不上 GitHub，而 `gh api` 正常，常见原因是 Git 没有走系统代理。临时设置代理后抓取即可，不要把本机代理配置提交到仓库。

## 2. 签名与发布硬性要求

- 密钥/证书/密码不入库，不写进聊天，不提交到 Issue/PR。
- 本 Fork 的发布签名密钥保存在 GitHub Environment **`release`** 的 Secrets：
  - `ANDROID_KEYSTORE_B64`
  - `ANDROID_KEYSTORE_PASSWORD`
  - `ANDROID_KEY_ALIAS`
  - `ANDROID_KEY_PASSWORD`
- 仓库 Variable `RELEASE_CERT_SHA256` 保存当前签名证书的 SHA-256，`main` 构建会用它核对 APK 签名者。
- 当前密钥是自建的 RSA 4096 自签名证书，PKCS12 容器；工作流会把它写成 `android/release.jks`，AGP 9.4 能读取。升级 Android Gradle 插件后要留意 keystore 类型兼容性。
- **`main` 的 Gradle 构建有硬性检查**：
  ```kotlin
  if (System.getenv("GITHUB_REF") == "refs/heads/main" && keystoreProperties.isEmpty) {
      throw GradleException("release key missing on main")
  }
  ```
  缺密钥时 `main` 发布构建会直接失败，而不是自动改用 debug 密钥；非 `main` 分支才可回退 debug 签名。工作流注释里“无密钥就用 debug”的说法对 `main` 不成立。
- 私钥丢失的后果：已安装用户无法用新密钥覆盖升级，只能卸载重装并丢失数据。密钥必须有安全、独立于仓库的备份，但不能放在这个公开仓库里。
- `release` 环境目前用于所有分支的构建；如果以后给它加分支保护规则，分支测试包可能因拿不到密钥而改用 debug 签名，需要重新确认“测试包能否覆盖正式安装”。
- manifest 中的默认签名证书来自作者和上游；本 Fork 发布的 APK 一律使用本仓库自己的签名。不要索取/复制作者的私钥。
- 手机里如果还装着上游原版或由不同密钥签名的版本，先卸载才能安装本 Fork 的 APK；使用同一自有密钥的后续版本可以直接覆盖升级。
- 验证签名：
  - `main` 的 `Verify release signer` 步骤会比较 `RELEASE_CERT_SHA256`。
  - 若本机已有 `apksigner` 可额外检查；没有就以 CI 的签名步骤为准，不需要为此安装本地 Android SDK。

## 3. 汉化改动的文件和冲突触点

新增文件（上游一般不会碰）：

- `android/app/src/main/res/values-zh-rCN/strings.xml`：应用自身文案的简体中文资源。
- `android/app/src/main/java/app/orcaandroid/core/AppLanguage.kt`：清单驱动的语言项、偏好和 Locale 包装。
- `android/app/src/main/assets/languages.json`：应用支持语言清单（语言 ID、标签、Android 目录、桌面目录、HMS、plural 类别）。
- `android/app/src/main/java/app/orcaandroid/core/LanguageRegistry.kt`：读取清单、按 ID/Locale 解析语言。
- `android/scripts/check_i18n.py`：语言清单、Android 资源和桌面翻译目录的一致性检查。
- `README.zh-CN.md`：完整中文 README。
- `docs/zh-CN-maintenance.md`：本维护指南。

会被上游同时修改的共享文件（每次合入上游后都要检查）：

| 文件/组 | 本 Fork 的改动 |
|---|---|
| `android/app/build.gradle.kts` | 从语言清单生成 Android `localeFilters`；把同一清单传给资源打包任务；`sourceUrl` 默认指向本仓库 |
| `android/scripts/pack_resources.py` | 支持 `--i18n-manifest` 按清单选目录；保留 `--i18n-lang` 兼容和缺目录校验 |
| `android/app/src/main/java/app/orcaandroid/core/Translator.kt` | 通过清单映射桌面目录，不再按语言前缀猜测；中文术语规范化 |
| `AppSettings.kt`、`AppState.kt`、`Store.kt`、`AppViewModel.kt`、`MainActivity.kt`、`MoreScreen.kt` | 语言偏好、切换入口、切换重启与活动任务保护 |
| `OrcaApp.kt`、`SliceService.kt`、`PrintMonitorService.kt`、`PrintWidget.kt`、`ScadService.kt` | 给 Application/Service/Widget 包上所选 Locale |
| `android/app/src/main/res/values/strings.xml` | 6 个语言相关字符串 + `about_localization` |
| `README.md` | 顶部中英切换、指向本仓库的下载/反馈链接、关于语言能力的说明、翻译署名 |
| `android/app/build.gradle.kts` 的 `sourceUrl` | 默认值指向本仓库，确保 About 的“源代码”链接不会指向不存在的上游提交 |

没有修改的：

  - `.github/workflows/*` 只在现有 PR/APK 工作流中增加语言检查步骤
- `src-orca/` 子模块
- 切片算法、打印机通信、设备认证、打印启动逻辑

冲突处理建议：只保留本 Fork 的小改动，不把上游共享文件整体“本地化”。遇到不确定的上游重构，先读上游新代码，再把小钩子重新应用。

## 4. 应用文字资源更新流程

- 2026-12-16 时：英文有 **1,567 条字符串 + 21 组 plurals**；中文文件必须覆盖同样的 key。
- 缺中文 key 时 Android 会回退英文；这会破坏“完整中文界面”，发布前不能留。
- 使用 `git diff upstream/main -- android/app/src/main/res/values/strings.xml` 查看上游新增/改动的英文；只看 key 数量不够，英文文本改了但 key 没变，中文也可能过时。
- 检查占位符与转义：`%s`、`%d`、`%.2f`、`%1$s`、`%1$d`、`\n`、`\"`、`\'` 必须成对保留，顺序和编号不要变。
- 中文 plurals 目前每组只保留 `quantity="other"`；新增复数资源时同样处理，但不要丢掉 `%1$d` 等参数。
- `languages.json` 的 `plurals` 字段声明该语言需要的 plural 类别；当前英文是 `one`/`other`，简体中文是 `other`。新增语言时同时填写该字段，检查脚本会逐组核对。
- 不要翻译品牌名、协议名、文件扩展名、命令、路径、快捷键、代码样例和纯技术标识。
- “更多 → 调整”的相机/放大镜滑杆标签来自 `android/app/src/main/java/app/orcaandroid/core/Tuning.kt` 的字符串资源，不要写回硬编码英文；新增滑杆时同时补 `values/strings.xml` 和 `values-zh-rCN/strings.xml`。
- 改完后先运行 `python3 android/scripts/check_i18n.py --mode ui`，检查缺失 key、格式占位符、plural 类别和资源目录；`PR check` 会自动运行这一步。检出 `src-orca` 子模块时再运行 `--mode full`，`Android APK` 工作流也会自动运行。
- 应用层用户可见错误使用 `LocalizedIOException`、`LocalizedOrcaException`、`LocalizedIllegalStateException`、`LocalizedUnsupportedOperationException` 或 `LocalizedScadUnavailable`（见 `core/UserMessage.kt`）：异常携带字符串资源 ID，原英文 message 继续供日志和错误分类使用，UI 通过 `Throwable.userMessage(context)` 显示。新增错误不要直接写英文异常字符串。
- 检查网格报告在界面中由 `core/MeshReport.kt` 根据 `mesh_report_*` 资源生成；无 Context 的重载仍输出英文，供 JVM 单元测试和 MCP 工具使用。新增报告字段时同时补英文、中文和复数资源，并同步两个文案实现。
- 应用层术语继续用以下固定译法：

  | 英文 | 中文 |
  |---|---|
  | Slice / Slicer | 切片 / 切片器 |
  | Build Plate（物理打印板） | 打印板 |
  | Plate（项目中的盘） | 盘 |
  | Bed type / Plate type | 打印板类型 |
  | Heated bed | 热床 |
  | Engineering Plate | 工程材料打印板 |
  | High Temp Plate | 高温打印板 |
  | Cool Plate | 低温打印板 |
  | Textured PEI Plate | 纹理 PEI 打印板 |
  | Smooth PEI Plate | 光面 PEI 打印板 |
  | Cool Plate SuperTack / Supertack Plate | 增稳低温打印板 |
  | 3D Effect Plate | 转印板 |
  | Layer Height | 层高 |
  | Infill | 填充 |
  | Support | 支撑 |
  | Filament | 耗材 |
  | Nozzle | 喷嘴 |
  | Bed Temperature | 热床温度 |
  | Print Profile | 打印配置 |
  | Brim | 裙边 |
  | Raft | 筏层 |
  | Retraction | 回抽 |
  | Z-hop | Z 轴抬升 |
  | Flow Ratio | 流量比 |
  | Seam | 接缝 |
  | Prime tower | 擦料塔 |
  | Flushing volumes | 冲刷体积 |
  | Print doctor | 打印诊断 |
  | Variable layer height | 可变层高 |
  | Pressure advance | 压力提前 |
  | Input shaping | 输入整形 |
  | VFA | VFA（垂直细纹） |
  | Fuzzy skin | 毛绒表面 |

- 打印板术语以 Bambu Studio 官方 zh_CN 语言包为准（2026-12-16 核对；物理板型用“打印板”，项目内的多盘用“盘”，加热床本身用“热床”）。不要再把物理板型写成“热床”或“打印平台”。
- 官方语言包路径：`bambulab/BambuStudio` 仓库的 `resources/i18n/zh_CN/BambuStudio.mo`（2026-12-16 核对 master `e80c5de`）。官方 PEI 板型原文不带中英文之间的空格（例如“纹理PEI打印板”）；本仓库为与现有界面排版一致，显示为“纹理 PEI 打印板”。
- 官方语言包本身存在变体：例如 Filament 同时使用“耗材丝”和“耗材”，Flow ratio / Flow Ratio 分别出现“流量比例”和“流量比”，Brim 甚至保留英文，Slicer 出现“切片软件”写法，Print Profile 出现“打印配置文件”写法。本仓库继续沿用维护者已确认的“耗材 / 流量比 / 裙边 / 切片器 / 打印配置”，不要在上游同步时来回切换。
- 本地化检查脚本已经覆盖语言清单、缺失 key、格式占位符、plural 和桌面目录；但“英文源哈希 → 上次核对版本”的基线还没有实现，所以英文文本变了但 key 没变时仍需人工对比。
- 改完资源后仍必须走完整 APK 构建；`PR check` 现在会跑 Android/清单语言检查，但不会构建最终 APK、验证签名或真机效果。

## 5. OrcaSlicer 引擎文案

- 不修改 `src-orca` 的 PO 文件。构建时从子模块的 `localization/i18n/<engine>/OrcaSlicer_<engine>.po` 解析出 `assets/i18n/<engine>.json`。
- `languages.json` 是唯一清单；`packOrcaAssets` 传入 `--i18n-manifest`，按每个已登记语言的 `engine` 字段打包。当前只登记 `zh_CN`，因此不会把全部 20 个语言目录（约 6 MB）带进 APK。
- `Translator.load` 先通过清单把当前 Locale 映射成 `engine` 目录，再加载对应 JSON，不再扫描 asset 目录前缀猜测；英文默认语言没有桌面目录。
- 应用 Android 资源也由清单的 `android` 字段驱动 Gradle `localeFilters`。清单里没有登记的 `values-*`（包括现有的半成品 `values-de`）不会进入 APK，源文件可以保留待以后补全。
- 应用侧统一术语的替换规则集中在 `Translator.kt`：
  - 耗材丝 → 耗材
  - 打印配置文件 / 工艺预设 → 打印配置
  - 流量比例 → 流量比
  - Brim / brim → 裙边
  - 工程材料热床 / 高温打印热床 / 低温打印热床 / 纹理PEI热床 / 光滑PEI热床 → 对应的“打印板”官方名称
  - 热床类型 → 打印板类型
  - 擦拭塔 → 擦料塔
  - 冲洗体积 → 冲刷体积
- `Translator.plate()` 另外按英文板型名直接映射官方中文板型名（例如 `High Temp Plate → 高温打印板`、`Textured PEI Plate → 纹理 PEI 打印板`、`Supertack Plate → 增稳低温打印板`）。这一步必须保留：OrcaSlicer 的 zh_CN 目录里没有 `High Temp Plate` 和 `Smooth PEI Plate` 这两个键，而且把多块物理板型译成了“热床”。
- 如果上游自己的中文翻译改用了这些词，替换规则可能变得多余或需要调整；同步后要抽查。不要把项目内的“盘”误改成“打印板”，也不要把物理板型改回“热床”。
- `parse_po` 目前只处理单数、非 fuzzy 条目；96 组复数形式的引擎文案不会加载，部分动态警告可能保持英文。这不是应用 UI 的缺口，但验收时要知道。
- 清单已替代 `Translator` 的语言前缀回退：没有匹配的语言会统一回退到默认英文，Android 资源和桌面目录使用同一次解析结果。系统 `zh_TW`/`zh_HK` 在没有登记对应语言时不会再出现“界面英文、引擎简体中文”的混合。
- 新增语言必须同时补 Android 资源和桌面目录，并登记到 `languages.json`；缺任一项时 `check_i18n.py --mode full` 会失败。不要只登记引擎或只登记 UI。
- 如果上游移动了 PO 路径、改变文件命名或改成新的翻译格式，需要改 `build.gradle.kts` 的 `i18n` 输入和 `pack_resources.py` 的查找逻辑。
- 不要手工把生成的 `zh_CN.json` 提交进仓库，也不要改 `android/app/src/main/assets/i18n` 来绕过构建。

## 6. 语言切换实现

- 入口在 **更多 → 外观 → 语言**。选择器由 `AppLanguage.options(context)` 从 `languages.json` 生成；`跟随系统` 是代码中的合成项，其余语言按清单顺序排列。不要再把语言列表或按钮数量写死在 `MoreScreen`。
- 当前清单顺序是“跟随系统 / 简体中文 / English”（合成项在最前，清单本身先列简体中文再列 English）。
- 手动选择直接使用清单中的语言项；“跟随系统”用 `LanguageRegistry.match` 按语言/书写系统匹配清单里的 BCP-47 tag，没有匹配时回退清单的 `default`（必须是英文）。Android UI、桌面目录和 HMS 目录共用这次解析结果。
- 跟随系统时传入完整的 `Configuration.locales` 列表，不只取第一个；这样系统首选语言不支持、次选语言支持时，界面和引擎不会各选一种。
- 偏好保存在 `app_settings` 的 `language` key（`system`、`zh_CN`、`en`），写入使用同步提交，避免重启前丢失。
- 手动切换会保存会话、通过现有 `RestartActivity` 重启进程；**不要删除会话保存和重启逻辑**。
- 正在切片、发送文件、或打印机正在打印/暂停时禁止切换（提示 `language_task_running`），避免后台任务被重启中断。
- Application、MainActivity、SliceService、PrintMonitorService、ScadService、PrintWidget 都通过 `AppLanguage.wrap` 读取应用语言。上游新增任何显示文字的 Activity/Service/Receiver 时，需要补同样的 Locale 包装，否则会出现混合语言。
- 跟随系统时，系统语言变化会重建 Activity；`MainActivity` 调用 `AppViewModel.refreshTranslator` 重新加载桌面翻译目录。如果上游改 ViewModel 生命周期，重新测试这条路径。
- 打印历史中的日期/质量/费用、Translator、HMS 打印机告警目录和 Python 插件运行时都通过 `AppLanguage.localeOf(context)` 取当前应用语言；新增日期/数字显示也应使用它，不要改用 `Locale.getDefault()`，纯技术数值继续用 `Locale.ROOT`。HMS 目录代码来自清单的 `hms` 字段，未配置时回退英语 `en`。
- 一定要保留默认英文资源 `values/strings.xml`；简体中文只放进 `values-zh-rCN`，兼容 English 切换和系统英文。
- 新增语言的标准步骤：补全 `values-<qualifier>` → 补全 `src-orca/localization/i18n/<engine>/`（不改子模块内已有 PO）→ 在 `languages.json` 增加 `id/label/tag/android/engine/hms/plurals` → 运行 `check_i18n.py --mode full` → 构建并测试系统跟随与手动切换。正常新增不需要改 Kotlin 或 Gradle 代码。

## 7. README、About 与仓库元数据

- `README.md` 开头保留语言切换：
  ```html
  <p align="center">
    <a href="README.zh-CN.md">简体中文</a> ·
    <a href="README.md"><b>English</b></a>
  </p>
  ```
- `README.zh-CN.md` 是完整中文版；每次上游修改英文 README 后，先合并英文内容，再更新中文版，并检查顶部语言切换、章节完整性、内部 `#install` 锚点。
- 中文 README 的 APK/Releases 下载链接必须指向本仓库：
  `https://github.com/cj01036-ui/OrcaStudio-Android-Chinese/releases`
  不得指向上游 Releases。当前锚点 `#install` 前有 `<a id="install"></a>`。
- 英文 README 中的下载和问题反馈链接也已改为本仓库；上游同步时不要改回上游地址。
- GitHub 仓库页的 About 简介不在 Git 中，是仓库设置；当前内容为：
  `OrcaSlicer Android/ChromeOS 简体中文版：在手机或平板上使用真正的 OrcaSlicer 引擎切片、建模、修复零件并发送打印，无需电脑或云端切片。汉化由 cj01036 和 DeepSeek v4.1 Flash 完成。`
  如果仓库改名或重建，需要手动恢复。
- About 页面的英文基础文案在 `values/strings.xml`，中文在 `values-zh-rCN/strings.xml`；其中新增的 `about_localization` 必须保留中文署名。
- README / About 的汉化署名由维护者指定为 **cj01036 和 DeepSeek v4.1 Flash**；上游同步时不要误删。
- 应用“源代码”链接默认指向本仓库，位于 `android/app/build.gradle.kts` 的 `sourceUrl`。上游若改这个默认值，要重新改回，否则链接的 commit 在上游不存在。

## 8. GitHub Actions、缓存和构建

- 现有工作流足够，不需要改构建架构，也不要在本机装 Android Studio/JDK/NDK。
- 版本与标签约定：`versionName` 为 `<上游版本>-zh-r<N>`（本次为 `0.1.2-zh-r5`），Release tag 为 `android-v<上游版本>-zh-r<N>`，APK 文件名为 `OrcaStudio-Android-<上游版本>-zh-r<N>.apk`。`N` 是本仓库 Actions 的运行编号（分支构建也会占用，所以会有跳号），它与上游的 `<上游版本>-rN` 不是同一套编号；不要去掉 `zh-`。本 Fork 的旧版本 `r1/r3/r4` 仍保留旧命名。
- 上述约定也让 About 中“tag 为 `android-v` 加上方版本号”的说明继续成立。这次只改版本名和发布标签，`versionCode` 仍为 `3`、签名不变。
- 触发方式：
  - `Android APK`：推送到 `main` 且改动命中 `android/**`、`.github/workflows/android-apk.yml`、`.gitmodules`、`src-orca`，或手动 `workflow_dispatch`。
  - `Android OpenSCAD core`：手动触发或 `claude/**` 推送；它依赖 APK 流程先建立 Android deps 缓存。
  - PR check：PR 到 `main`、`claude/**` push、手动触发；只做 Kotlin 编译/测试。
  - 只有 `main` 上的 APK 构建会创建 Release；分支构建只产出 Actions Artifact。
- 下载测试 APK：
  - 分支/测试：对应 run 的 Artifacts → `OrcaStudio-Android-apk`。
  - `main` 正式预发行版：Releases 页面。不要把分支 Artifact 和 Release 混淆。
- 首次/缓存失效时：
  - 先用现有缓存验证 APK 流程本身是否正常；`android/scripts` 任一改动会改变 native core 的 cache key，导致 native core 重新编译。
  - 若缺少 OpenSCAD 缓存，APK 工作流会在 `Stage OpenSCAD core` 失败。临时可用 `allow_no_openscad=true` 先出测试包，但正式发布不要勾选。
  - 完整流程：先让 APK 流程运行并保存 Android deps 缓存，再手动跑 `Android OpenSCAD core`，最后重新跑 APK。
- 历史教训：
  - 不要在中文改动尚未合并时从 `main` 跑基线 APK；那会发布英文基线 `r1`。发布前确认 `main` 的 commit 已含中文资源、语言切换代码和 `README.zh-CN.md`。
  - 如果依赖下载插件超时，构建可能一次失败、重跑即可；先看日志确认是不是网络/插件解析问题，不要立刻改源码。
  - 项目有 `allow_no_openscad` 可用，但最终发布不能依赖它。
- Fork 的 `OrcaSlicer upstream watch` 状态为 `disabled_fork`，且源码注释要求只在原作者仓库运行；不要依赖它自动同步。要么手动同步，要么另建一个只开 PR、不自动合并/不自动发布的 Fork 专用工作流。
- 手动构建命令（在本地已登录 `gh` 的前提下）：
  ```bash
  gh workflow run "Android APK" -R cj01036-ui/OrcaStudio-Android-Chinese --ref <branch>
  gh workflow run "Android OpenSCAD core" -R cj01036-ui/OrcaStudio-Android-Chinese --ref <branch>
  ```
- 参考资料：
  - `.github/workflows/android-apk.yml`
  - `.github/workflows/android-openscad.yml`
  - `android/scripts/pack_resources.py`
  - `android/app/build.gradle.kts`

如果仓库再次改名，需要同步检查：`origin` 地址、README/README.zh-CN 中指向本仓库的下载与问题链接、`build.gradle.kts` 的 `sourceUrl`、GitHub 仓库 About 描述，以及本文件中的仓库命令。

## 9. 发布前检查清单

- [ ] `main` 已包含最新中文资源和语言切换代码
- [ ] `git diff upstream/main...main` 中没有意外改动到引擎/协议
- [ ] 英文、中文 README 顶部切换链接存在且能打开
- [ ] 中文 README 的 3 处 Releases 链接都指向本仓库
- [ ] `values` 与 `values-zh-rCN` 的 key 数量一致，无缺失/多余
- [ ] 所有占位符、转义、plurals 校验通过
- [ ] About 页面显示中文署名
- [ ] Actions 构建成功，签名来自本仓库自有密钥
- [ ] Release 的 tag/commit 是包含汉化的 `main` 提交
- [ ] Release tag 使用 `android-v<上游版本>-zh-r<N>`（不是上游的 `-rN` 命名）
- [ ] 新版本能覆盖安装旧版本（同包名、同签名）
- [ ] 至少完成第 10 节的设备检查
- [ ] 不是英文基线 `r1`，不是 `allow_no_openscad` 的临时包

## 10. 真机测试清单

编译成功不等于功能正常。每次给用户发包前至少确认：

1. 系统语言为中文时，首次启动显示中文；系统为英文时可手动切换到简体中文并重启。
2. “更多 → 外观 → 语言”能显示清单中的语言（含跟随系统）；切换时正在进行的切片/发送/打印会被拦截。
3. STL 导入、3MF 导入。
4. 模型移动/旋转/缩放/编辑。
5. 切片、切片预览与层滑块。
6. A1 局域网发现。
7. Access Code 认证。
8. 文件发送。
9. 打印启动（需真机与打印机，不能只靠模拟）。
10. 中英文切换后 About、README 链接、“源代码”链接正常。

## 11. 让下次同步干扰最小的建议

按优先级：

1. **语言一致性检查已加入**：`android/scripts/check_i18n.py` 检查语言清单、缺失 key、格式占位符、plural 类别、桌面目录覆盖度以及未登记的 Android 资源目录；`PR check` 跑 UI 模式，`Android APK` 工作流跑完整模式。后续还可以加入“英文源文本哈希”基线，自动列出上游新增/改动的条目。
2. **固定“同步分支 → 测试 → 合入 main”**：每个上游批次单独开 `sync/upstream-YYYYMMDD`，不要在 `main` 上边合并边测。只合入通过真机验证的版本。
3. **保持本 Fork 的改动面最小**：继续新增独立文件（`AppLanguage.kt`、`LanguageRegistry.kt`、`languages.json`、`check_i18n.py`、`values-zh-rCN`、`README.zh-CN.md`），共享文件里只留小钩子；合并前用 `git diff --name-status` 检查新增触点。
4. **不要把中文翻译复制进 `src-orca`**：始终使用上游 PO 和一小层术语覆盖；上游更新翻译时自动受益。
5. **README 作为派生文档**：`README.zh-CN.md` 每次跟随英文 README 更新，保留语言切换、下载链接和署名；不要把中文内容写进英文 README，也不要用中文替换英文原文。
6. **打包过滤与上游共享脚本的冲突面要复查**：目前 `pack_resources.py` 新增 `--i18n-manifest`，`Translator` 和 Gradle 也从清单读取。上游如果重写打包、语言回退或资源构建逻辑，需要重新对照；这比把 `zh_CN` 写死在脚本里更容易扩展，但仍会增加合并成本。
7. **可选：Fork 专用同步机器人**：定时检查上游差异，只打开 PR/Issue，不自动合并、不自动发布；任何自动流程都必须尊重“main 发布 = 对用户可见”的约定。
8. **密钥和备份分离**：签名材料只放 GitHub Secrets + 维护者离线安全备份，绝不入库或进公开文档。

## 12. 当前已知未完成项

- 应用层网络/认证/发送异常、插件、SCAD 的已知英文硬编码以及打印机测试成功提示已迁移到本地化资源；仍可能残留的主要是原生引擎/插件返回的动态文本、打印机/协议返回的状态值以及外部 WebView 内容。新增应用层错误请继续走 `UserMessage`。
- MakerWorld、Printables、Thingiverse、Bambu/Orca Cloud 登录页、插件页面等外部 WebView 内容不受本仓库控制，不能保证中文。
- 上游 `OrcaSlicer upstream watch` 在 Fork 中禁用，当前没有自动同步。
- 语言清单、Android 资源、桌面目录已有静态检查；还没有运行中切换、系统 Locale 变化和引擎界面一致性的自动化真机测试，每次改语言相关运行时代码仍要走完整 APK + 真机验证。
- 现有半成品 `values-de` 未登记，`localeFilters` 会把它排除出 APK；补全德语资源和桌面目录后再在 `languages.json` 登记，才能启用德语界面。
- `PR check` 不覆盖完整 APK 打包、签名和真机功能。
- 历史上自动发布的英文基线 `android-v0.1.2-r1` 不应作为中文版分发；新中文版发布确认后，应清理或明确标注它，避免用户误下载。
