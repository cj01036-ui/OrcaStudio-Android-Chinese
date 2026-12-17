<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.zh-CN.md"><b>简体中文</b></a>
</p>

<div align="center">
  <img src="docs/icon.svg" alt="徽标" width="80" height="80">
  <h1>OrcaStudio for Android</h1>
  <p><b>在手机、平板或 Chromebook 上运行真正的 OrcaSlicer 引擎，并配备触控优先的工具，用于制作和修复零件。</b></p>
  <p>
    <a href="https://github.com/cj01036-ui/OrcaStudio-Android-Chinese/releases">下载 APK</a>
    ·
    <a href="#install">安装</a>
    ·
    <a href="https://github.com/cj01036-ui/OrcaStudio-Android-Chinese/issues">报告问题</a>
  </p>
  <img src="docs/media/hero-zh.gif" alt="在手机上添加示例模型、切片并打开层预览" width="320">
</div>

> 简体中文汉化由 [cj01036](https://github.com/cj01036-ui) 和 DeepSeek v4.1 Flash 完成。

## 你可以用它做什么

- **无需 PC 即可切片。** OrcaSlicer 引擎直接在设备上运行，使用与桌面版相同的打印机、耗材和工艺配置，并得到与桌面版相同的结果。无需服务器，也无需云端切片。
- **修复下载的模型。** 扩大孔洞、加厚壁面、延长凸耳、加宽零件的一侧，以及切割、抽壳和修复。
- **制作简单零件。** 拖动形状进行组合，切出孔，倒圆边，添加文字。需要时可以直接输入数值。
- **打印。** 发送到 Bambu Lab 打印机以及 Klipper（Moonraker）、OctoPrint、PrusaLink 和其他主机；在设备标签页中查看打印进度和摄像头画面。
- **使用大屏幕。** 在 Chromebook 和平板电脑上支持键盘、鼠标和手写笔。

| 准备并切片 | 制作和修复零件 | 拖动重塑 |
|---|---|---|
| <img src="docs/media/prepare.png" width="240" alt="带模型和切片设置的打印板"> | <img src="docs/media/build.png" width="240" alt="形状构建器中的支架"> | <img src="docs/media/reshape.png" width="240" alt="抓取工具拖动模型并显示毫米标签"> |

## 与其他工具对比

| | 本应用 | OrcaSlicer 桌面版 | 打印机厂商手机应用 | 云端切片器 |
|---|---|---|---|---|
| 在设备上切片 | 是 | 是（PC） | 否 | 否（服务器） |
| OrcaSlicer 配置和设置 | 是 | 是 | 否 | 视情况而定 |
| 离线可用 | 是 | 是 | 否 | 否 |
| 制作和编辑模型 | 是，通过触控 | 单独的 CAD 程序 | 否 | 否 |
| 手机、平板、Chromebook | 是 | 否 | 手机 | 浏览器 |

<a id="install"></a>

## 安装

1. 从 [发行版](https://github.com/cj01036-ui/OrcaStudio-Android-Chinese/releases) 下载最新的 APK 并打开。出现提示时，允许从该来源安装应用。
2. 需要 **Android 10 或更高版本的 arm64 设备**。
3. 首次启动时选择打印机。如需发送打印任务，打开**设备**标签页并添加打印机。

更新：将此仓库添加到 [Obtainium](https://github.com/ImranR98/Obtainium)（开启“包含预发行版”）即可获知新版本。

## 状态

这是一个个人项目，按原样分享：预发行版本，不承诺提供支持，也不提供任何担保。长时间打印前请检查 G-code。

- 开发者已在手机、Chromebook 和其他 Android 设备上测试过，主要使用脚本化检查。较新的功能还没有经过其他人的测试。
- Bambu Lab 签名打印已在真实打印机上使用过。Moonraker 和 MKS 主机仅针对模拟主机进行了测试。其他主机尚未在真实硬件上测试。
- **招募测试者：** 如果你尝试使用，提交一个问题说明在哪个设备上哪些功能可用，这比什么都更有帮助。

> 基于 SoftFever 和 OrcaSlicer 贡献者开发的 [OrcaSlicer](https://github.com/OrcaSlicer/OrcaSlicer) 构建（AGPL-3.0）。切片引擎、配置和设置模型都是他们的成果，这里使用了五个小补丁（见 `android/patches/src-orca/`）。本应用与 OrcaSlicer 或任何打印机制造商均无关联：本应用的问题请在这里报告，而不要报告给上游。确切的上游提交见 [android/UPSTREAM.md](android/UPSTREAM.md)。

## 功能

### 打印机、配置和设置

- **包含 OrcaSlicer 的全部打印机、耗材和工艺配置。** 按厂商、型号和喷嘴选择打印机；只解包所选厂商的配置。配置更新只下载发生更改的文件。
- **完整的设置编辑器**，包含与桌面版相同的页面和分组、搜索、简单/高级/专家模式、桌面版对选项置灰和隐藏的规则、逐项帮助、“仅已更改”视图、比较、导入/导出（`.orca_printer`、`.orca_filament` 配置包）以及用户预设。
- 支持多种耗材及其颜色、冲刷体积、擦料塔和打印板类型；提供耗材磁贴、颜色选择器、Bambu Studio 风格的耗材混合器以及批量耗材编辑。
- 设置问题（例如耗材槽位的类型与已加载的料盘不符）会显示徽标，点击可跳转到该槽位；切片器错误会显示在 3D 视图上，并附有修复链接。

### 准备

- 加载 **STL、3MF（包含盘和设置的项目）、OBJ、STEP、AMF、DRC 和 SVG**，也支持通过“打开方式”和“分享”加载。添加形状、浮雕文字、SVG 以及 OrcaSlicer 示例模型。
- 多盘、排列、自动摆放、贴合面放置、移动/旋转/缩放/镜像（带操纵器和吸附）、副本、切割、拆分、简化、修复、测量、撤销/重做，以及网格检查，并用标记指出开放边和自相交。
- 部件、修改器、支撑阻挡器/支撑强制器以及负体积；按对象、按部件和按高度范围的设置。
- **涂装工坊**，用于支撑、接缝、毛绒表面和颜色，可控制涂装深度（对引擎应用了一处小补丁，见*构建*）。
- 可变层高；可在任意高度暂停、换色和插入自定义 G-code。
- 桌面版的全部校准测试（温度塔、流量、压力提前、回抽、最大体积速度、VFA、输入整形、转角）。
- 一套适合触控的网格编辑工具（雕刻、抽壳、居中/对齐、推/拉、弯曲/扭曲/锥化、平滑混合、凸包），以及显示尺寸、孔和槽的**尺寸叠加层**。

### 建模（CAD）

- 设备上的**形状构建器、草图编辑器和 OpenSCAD**：支持参数化形状、带拉伸/扭曲/放样/扫掠的草图、素材库（销钉与孔、铰链、齿轮等），以及带实时预览的 OpenSCAD 编辑器，OpenSCAD 在应用内以原生方式运行。
- 可选的 **AI 工具**：本地 MCP 服务器（默认关闭，使用令牌保护）可让 AI 客户端检查盘、编辑设计并切片；每个有风险的操作都会在屏幕上请求确认。

### 预览与打印

- 后台切片，支持通知、取消和“切片所有盘”；编辑后自动重新切片（可选）。
- 工具路径预览，带层滑块和移动滑块、配色方案、空驶、回抽、接缝、当前移动的 G-code、统计信息以及外部 G-code 文件；逼真渲染，呈现耗材表面效果并支持剖视图。
- **打印诊断**：检查盘和设置，找出导致打印失败的常见原因。
- 向 **Klipper/Moonraker、OctoPrint、PrusaLink、Duet、Repetier、ESP3D、MKS 和 Bambu Lab** 上传并开始打印；发现网络中的打印机；在设备标签页中使用打印机自带的 Web 界面（Mainsail、Fluidd、OctoPrint 等）；提供进度通知、主屏幕小组件和打印历史。
- **Bambu Lab，包括关闭局域网模式和开发者模式的打印机：** 通过已编译进应用的 [open-bamboo-networking](https://github.com/ClusterM/open-bamboo-networking)（AGPL-3.0）进行签名打印。你需要导入自己的切片器凭据（`slicer_cert.pem`、`slicer_key.pem`、`slicer_crl.pem`）；它们只保存在设备上，绝不会成为本仓库或 APK 的一部分。登录前可在账号区域选择国际版或中国大陆版。Bambu 账号地区与界面语言相互独立；切换地区会退出账号并重启应用。设备标签页：温度、点动/归零、风扇、灯光、AMS 状态和耗材同步、摄像头。
- **模型标签页：** 在应用内浏览 MakerWorld、Printables 和 Thingiverse 并从中导入模型；内置 3D 耗材配置页面，提供“记录打印”功能。
- 提供 Orca Cloud 登录以及 OrcaSlicer 插件运行时（Python，登录后按需启动）。

### 应用

- 平板布局带侧面板，手机布局带底部面板；支持键盘、鼠标、触控和手写笔输入；提供首次运行的引导条和启动器快捷方式。
- 关闭应用后，盘、预设和设置更改仍会保留。
- 浅色和深色主题，可选 Material You 配色。支持英文和简体中文界面（跟随系统语言，或在“更多 > 外观 > 语言”中切换）；中文选项名称和工具提示使用 OrcaSlicer 的 zh_CN 翻译目录。

### 未包含

SLA 打印、桌面版的 CAD 标签页，以及任何需要桌面版网络插件的功能。

## 安装与更新

从 [发行版](https://github.com/cj01036-ui/OrcaStudio-Android-Chinese/releases) 下载 APK（目前为预发行版）并打开；出现提示时，允许从此来源安装应用。需要 **Android 10 或更高版本的 arm64 设备**。

首次启动时选择打印机。如需发送打印任务，打开**设备**标签页并添加打印机（Android 17 会请求本地网络访问权限）。

更新：将此仓库添加到 [Obtainium](https://github.com/ImranR98/Obtainium)（开启“包含预发行版”）即可获知新版本。

## 构建

发行版由 CI 构建；没有本地原生构建。

- **CI：** `.github/workflows/android-apk.yml` 使用 NDK 交叉编译原生库（首次运行后缓存），编译应用、签名并发布预发行版。它在推送到 `main` 或手动触发时运行。发布签名密钥存放在受保护的 GitHub 环境中；若没有这些密钥，APK 会使用调试密钥签名。
- **OrcaSlicer 保持不修改。** `src-orca/` 是一个 git 子模块。原生更改以补丁形式保存在 `android/patches/src-orca/*.patch` 中，并由构建前的一个 CI 步骤应用；如果上游更新后补丁无法应用，构建就会失败。`android/obn/`（open-bamboo-networking）和 `android/openscad/` 也是如此。
- **仅 Kotlin（快速迭代）：** 在原生库的调试构建可用的情况下，运行 `cd android && ./gradlew assembleDebug`。完整的本地原生构建需要 Linux、带 NDK 28 的 Android SDK、CMake、Ninja、JDK 17+、Python 3、autotools 和 perl（`android/scripts/build.sh`；首次运行约需一小时）。
- **测试：** `cd android && ./gradlew testDebugUnitTest`（JVM）和 `./gradlew connectedDebugAndroidTest`（设备）。

延伸阅读：[docs/porting-notes.md](docs/porting-notes.md)（移植的工作原理）、[android/UPSTREAM.md](android/UPSTREAM.md)（更新 OrcaSlicer）、[docs/mcp-tool-layer.md](docs/mcp-tool-layer.md)、[docs/PERFORMANCE.md](docs/PERFORMANCE.md) 和 [CHANGELOG.md](CHANGELOG.md)。

## 架构简述

| 路径 | 内容 |
|---|---|
| `src-orca/` | OrcaSlicer，未修改（git 子模块） |
| `android/patches/` | CI 应用于 OrcaSlicer 的补丁 |
| `android/deps/` | Android arm64 原生依赖的 CMake superbuild |
| `android/core/` | 构建 `libslic3r` 和 JNI 桥接库 `liborca_jni.so` |
| `android/obn/`, `android/openscad/` | 为 Android 构建的 Bambu 签名打印库和 OpenSCAD |
| `android/app/` | 应用：Kotlin、Jetpack Compose、OpenGL ES 3（`core`、`net`、`render`、`scad`、`ui`、`ai`、`plugins`） |
| `android/scripts/` | 构建、资源打包和提取辅助脚本 |
| `docs/` | 设计说明 |

应用通过 JNI 桥（`OrcaEngine.cpp`）与引擎通信；设置布局和选项置灰规则在构建时从 OrcaSlicer 自身源码中提取，因此编辑器与上游保持一致。

## 安全提示

- 先切片，然后在进行任何长时间打印前检查 G-code 和预览；新配置请先用小零件测试。
- 打印机凭据（访问码、API 密钥、证书）仅存储在设备上，绝不能分享或提交。
- 切勿在未经测试的设置下让打印机无人值守运行。

## 来源与致谢

本项目起源于 cl1x 的 **[Orca-Android](https://github.com/cl1x/Orca-Android)**，这是 OrcaSlicer 的一个 Android 移植版（一个小应用：平板界面、设置编辑器、预览和通过网络打印，AGPL-3.0）。该应用提供了原生库的 Android 构建和最初的界面；此后本仓库的发展已远远超出它（新的渲染与编辑层、建模工具、打印机集成等），但基础和最初的构想都是 cl1x 的成果。

**[OrcaSlicer](https://github.com/OrcaSlicer/OrcaSlicer)** 是它的核心：SoftFever 和贡献者们构建了 Arachne 墙、树状和有机支撑、接缝、校准测试、数百个经过调校的配置，以及翻译。OrcaSlicer 构建在 Alessandro Ranellucci 及贡献者的 **[Bambu Studio](https://github.com/bambulab/BambuStudio)**、**[PrusaSlicer](https://github.com/prusa3d/PrusaSlicer)** 和 **[Slic3r](https://github.com/slic3r/Slic3r)** 之上。此外还有用于 Bambu 签名打印的 [open-bamboo-networking](https://github.com/ClusterM/open-bamboo-networking)，以及 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 中列出的库。如果你想支持切片器本身，请支持上游：
[OrcaSlicer](https://github.com/OrcaSlicer/OrcaSlicer) ·
[orcaslicer.com](https://www.orcaslicer.com) ·
[赞助 SoftFever](https://github.com/sponsors/SoftFever)。

**简体中文汉化：** [cj01036](https://github.com/cj01036-ui) 和 DeepSeek v4.1 Flash（界面和文档）。

## 贡献

欢迎提交拉取请求，但请不要期待快速审核。也欢迎你 fork 本仓库。切片本身的问题（工具路径错误、配置问题）最好在确认桌面版也会出现后，[向上游报告](https://github.com/OrcaSlicer/OrcaSlicer/issues)。

本汉化仓库的上游同步、文字更新与发布维护流程见 [docs/zh-CN-maintenance.md](docs/zh-CN-maintenance.md)。

## 许可证

本程序与 OrcaSlicer 一样，采用 [GNU Affero General Public License v3.0](LICENSE) 许可证。本程序包含 OrcaSlicer 2.5.0-dev，使用了 `android/patches/src-orca` 中的补丁，并与 Android 用户界面和构建系统结合。捆绑组件及其许可证列于 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

发布本程序是希望它有用，但**不提供任何担保**；甚至不提供适销性或特定用途适用性的默示担保。详情请参见许可证。

“OrcaSlicer”和各打印机品牌名称归其各自所有者所有。
