> [!NOTE]
> **本分支为 PC 多窗口「Windows 11 风格贴靠布局」的公开参考实现**（`feat/pc-desktop-snap`，2026-12-27），基于上游 2.0 较早快照增量开发，尚未与上游 `dev` 对齐。详见下方 [本分支更新](#本分支更新pc-多窗口-windows-11-风格贴靠布局) 章节；后续维护与接手规则见 [AGENTS.md](AGENTS.md) 顶部交接说明；上游讨论见 [Issue #70](https://github.com/businiaoyo/paperfly-stage/issues/70)。

<div align="center">

# 纸飞工作台 · PaperFly Stage

<p><strong>简体中文</strong> &nbsp;·&nbsp; <a href="README_EN.md">English</a></p>

**手机、平板和外接显示器上的 Android 多任务工作台**

把网课钉在笔记上方，把网页里的一段话拖进文档，或把几扇窗口移到外接大屏上。

<p>
  <a href="https://github.com/difaandailisi/paperfly-stage/releases/latest">
    <img src="https://img.shields.io/github/v/release/difaandailisi/paperfly-stage?style=flat-square&label=%E6%9C%AC%E5%88%86%E6%94%AF%E7%89%88%E6%9C%AC&color=1b2029" alt="本分支版本" />
  </a>
  <img src="https://img.shields.io/badge/Android-10%2B-3ddc84?style=flat-square&logo=android&logoColor=white" alt="Android 10+" />
  <img src="https://img.shields.io/badge/%E6%97%A0%E9%9C%80_Root-%E6%97%A0%E7%BA%BF_ADB_%2F_Shizuku-4b5563?style=flat-square" alt="无需 Root" />
  <a href="https://github.com/difaandailisi/paperfly-stage/releases/latest">
    <img src="https://img.shields.io/github/downloads/difaandailisi/paperfly-stage/total?style=flat-square&label=%E6%9C%AC%E5%88%86%E6%94%AF%E4%B8%8B%E8%BD%BD&color=2563eb" alt="本分支下载" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MITNC--1.0-dc2626?style=flat-square" alt="License: MITNC-1.0" />
  </a>
</p>

<p>
  <strong><a href="https://github.com/difaandailisi/paperfly-stage/releases/latest">下载本分支安装包（PC 贴靠增强版）</a></strong>
  &nbsp;·&nbsp;
  <a href="#本分支更新pc-多窗口-windows-11-风格贴靠布局">本分支 PC 贴靠布局更新</a>
  &nbsp;·&nbsp;
  <a href="#手机竖屏模式">手机竖屏模式</a>
  &nbsp;·&nbsp;
  <a href="#多任务布局">12 种多任务布局</a>
  &nbsp;·&nbsp;
  <a href="#3-步快速上手">3 步快速上手</a>
  &nbsp;·&nbsp;
  <a href="#兼容性与更新">兼容性</a>
</p>

<br />

<img src="docs/screens/default.webp" alt="纸飞工作台默认界面" width="92%" />

<sub>1.x 布局示例 · 小米平板 7S Pro · 左侧实时卡片栏，右侧全尺寸主应用，底部 Dock 快速切换与添加应用</sub>

</div>

<br />

## 本分支更新：PC 多窗口 Windows 11 风格贴靠布局

本分支在现有 `WorkspaceMode.PC_DESKTOP`（PC 多窗口）之上**增量**加入 Windows 11 风格的窗口贴靠、任务栏与任务管理器体验。设计原则是：**不重做 PC 模式、不改其它工作台、不破坏原有交互**；所有新能力都可在「帮助与设置 → 排列窗口」中按需开关，默认全部开启。

### 1. 布局选择器：顶部居中触发、顶部居中显示

| 入口 | 操作 |
| --- | --- |
| 拖窗口顶缘 | 把窗口拖到屏幕顶部居中区域，自动弹出九宫格布局选择器 |
| 最大化键长按 | 长按窗口右上角最大化键，弹出布局选择器（短按仍是原来的最大化/还原切换） |
| 快捷键 | 通过键盘/快捷入口触发同一套布局选择器 |

- **顶部居中几何**：触发区与选择器显示位置都在**顶部居中**（不是屏幕中央）。选择器按当前屏幕动态识别尺寸；触发带为顶部 24dp，中心触发区为屏幕中心 ±16%（34%–66%），不会侵占左右 1/6 区域对应的三分屏与四象限贴靠。
- **动态分辨率**：贴靠页直接显示当前屏幕的动态分辨率，随屏幕尺寸/旋转变化。
- **非模态浮层**：选择器是轻量瞬态浮层，不会全屏压暗、不抢占后续手势；点空白处或按下即释放，避免断触。

### 2. 九种贴靠模板与 Snap Assist

槽位统一由 `model/SnapTemplate.java` 定义，覆盖四象限、三分屏、半屏、最大化等九种模板：

- 拖到四角 → 四分之一屏；拖到左右边缘 → 半屏；拖到顶部 → 最大化；三分屏与「四分之一 + 半屏 + 四分之一」等组合均可直接选取。
- **Snap Assist 空位补窗**：主窗贴靠后，其余空位列出可补入的应用，点一下即填槽；支持共享分隔条调整相邻槽位比例、槽位高亮预览。
- **开关粒度**：布局选择器、三分屏/四象限、边沿贴靠各自独立可配。

### 3. 任务栏：Windows 11 风格对齐、单一开始入口与自定义状态

- **图标对齐可切换**：左对齐 / 居中对齐；两侧布局共用同一套几何公式，避免不对称。
- **单一开始入口**：删除原中间的大微软图标，左下迷你微软图标是唯一开始入口；图标放大、状态文字相应下移，移除"PC 模式"冗余字样。
- **左下状态可自定义**（三个独立开关）：
  - 桌面就绪 / 窗口数量
  - 功耗与温度
  - 实时网速（基于 `TrafficStats` 差值采样）
  - 全部关闭时只保留迷你微软图标。
- **蓝牙与键鼠托盘**：右下角新增蓝牙、鼠标/键盘托盘按钮，弹出非模态设备菜单，显示连接状态与设备电量；手写笔电量通过标准 BLE GATT Battery Service（`0x180F` / `0x2A19`）按需直读真实百分比，读成功缓存 60 秒，失败 15 秒内不重试，读完即断开。

### 4. 任务管理器与关闭窗口策略

- **任务管理器**：仿 Windows 11 三页签——「进程 / 性能 / 详细信息」。
  - 进程页：应用分组、后台进程、CPU/内存排序，选中后可点「结束任务」。
  - 性能页：CPU、内存、磁盘、网络实时概况（由特权 shell 进程采样 `top`、`ps`、`/proc/diskstats`，受限白名单，不开放任意命令执行）。
  - 详细信息页：进程明细列表。
  - 保护 root/system 关键进程、工作台自身、Shizuku 与 SystemUI，避免误杀宿主。
- **点叉关闭行为可配置**：「系统强停」（`am force-stop --user`，彻底销毁后台）或「交还系统原屏」（把任务交还系统后台）。两者共用同一条强停通道。

### 5. 原有交互全部保留

自由叠放窗口、**轻点三点**调比例或置顶、四边缩放、三点菜单、平铺/层叠/重载画面，均与更新前一致，未被贴靠布局替代。

### 6. 安装与激活（Android 11+ 无需电脑）

安装包见本仓库 [Releases](https://github.com/difaandailisi/paperfly-stage/releases/latest)（`pc-snap-v11`）。可以直接把 APK 传到平板安装并分享给别人，无需电脑：

1. 安装后打开应用，点「开始首次配对」。
2. 进入「开发者选项 → 无线调试」，开启无线调试并选「使用配对码配对」，保持弹窗打开。
3. 下拉通知，在激活通知中输入系统显示的 6 位配对码；返回应用点「连接并继续」完成激活。

Android 10 不支持免电脑配对码无线调试，需通过电脑 USB 脚本或已启动的 Shizuku / Root 激活；部分品牌还需开启「USB 调试（安全设置）」。本包为 **debug 签名**，与上游官方发布包签名不同：已安装上游正式版需先卸载再安装（配置不迁移）；本包未配置应用内更新源，不会自动拉取上游安装包。再分发请保留 [LICENSE](LICENSE)（MITNC-1.0）中的版权与 NO CLAUDE 条款。

### 7. 已验证范围与已知限制

- **自动检查**：106 项相关单测全绿，`scripts/check-architecture.py` 架构守卫与公开仓脱敏检查通过。
- **实机验证**（荣耀平板 MagicPad 3 / Android 17，连续看屏）：拖顶贴靠、Snap Assist 空位补窗、布局选择器顶部居中触发与显示、任务管理器结束进程、手写笔电量直读、托盘菜单与状态显示。
- **已知限制**：鼠标与触控板坐标偏移未修——AOSP 公开 `input-port-associations.xml` 仅覆盖触摸屏，系统光标是单例且留在物理屏，而事件经 `setDisplayId` 注入另一套虚拟屏坐标系；ADB/无线调试拿不到官方 `VirtualMouse` 所需的 `signature` 权限与 OEM 角色，公开方案均需系统/Root/ROM 权限，按约定不引入系统层权限。完整根因、官方与第三方说法见上游 [Issue #71](https://github.com/businiaoyo/paperfly-stage/issues/71)（关联 #62/#65/#66）。
- **未验证**：与上游当前 `dev` 分支的合并兼容性。本分支基于较早的上游快照，若需回到上游，请先读 [Issue #70](https://github.com/businiaoyo/paperfly-stage/issues/70) 与 [AGENTS.md](AGENTS.md) 顶部交接说明。

## 从 1.x 升级到 2.0.3

**请保留 1.x，直接覆盖安装。** 从 [本分支 GitHub Releases](https://github.com/difaandailisi/paperfly-stage/releases/latest) 下载新版 APK，打开后选「更新」，按提示重新激活。原有的应用组合和设置会自动迁移。后续只维护 2.x。

> [!WARNING]
> 2.0 初期可能不够稳定，部分设备上可能出现闪退、显示或输入异常、激活失败等问题。请先保存手头的工作。若每天依赖工作台办公或上课，建议暂缓升级。1.x 无法读取升级后的配置。早期独立测试包（包名以 `.v2` 结尾）的数据不会自动合并。

## 2.0 的七种工作台模式

打开工作台主菜单，点「切换模式」，就能用不同的方式摆放窗口。

| 模式 | 可以这样用 |
| --- | --- |
| 台前调度 | 轻点侧卡切换主窗，把卡片拖入主区组成分屏。 |
| 多任务平铺 | 同时操作两到四个应用，拖动分隔条调整大小。 |
| 连排分屏 | 左右滑动浏览一排窗口，横屏时还可以切换为上下连排。 |
| 全景屏 | 把三个应用放在一张大画布上，按需切换视野。 |
| PC 多窗口 | 自由缩放和置顶窗口，在桌面添加快捷方式，把常用应用固定到任务栏。 |
| 无限屏 | 从窗口菜单点「拼装」，框选每个应用里想保留的画面。点「还原窗」恢复完整窗口。 |
| 怀旧服 | 点「钉视频」把网课留在上方，在下方写笔记或查资料。 |

**跨窗拖放**　长按可拖动的文字或图片，拖给支持接收的应用。想分几次收集内容，可以先放进「暂存架」。退出工作台时暂存架会清空。

**外接显示器**　设备支持时，连接显示器后选择「扩展大屏」，就可以用手机或平板当触控板和键盘。可选分辨率和刷新率取决于设备、线材和显示器。

[查看 2.0 操作指南](docs/workspace-guide.md) · 下方截图沿用 1.x 的布局示例，2.0 的部分控件位置有所调整。

## 平板工作台

默认侧栏方便随时预览后台应用动态；横屏写作、阅读或追剧时，可将侧栏收紧为**紧凑**或**仅图标**，把更多宽度释放给主应用。

<table>
  <tr>
    <td align="center" width="50%">
      <a href="docs/screens/compact.webp"><img src="docs/screens/compact.webp" alt="紧凑侧栏" /></a><br />
      <sub><strong>紧凑侧栏</strong> · 缩小预览宽度，释放主区空间</sub>
    </td>
    <td align="center" width="50%">
      <a href="docs/screens/icons.webp"><img src="docs/screens/icons.webp" alt="仅图标侧栏" /></a><br />
      <sub><strong>仅图标侧栏</strong> · 仅保留快捷图标入口，视野最大化</sub>
    </td>
  </tr>
</table>

Dock 可按需隐藏或自动收起，所有常用开关（「侧栏保持活跃」「工作台全屏」「多任务」「多指手势」）均全局持久化记忆。关闭「侧栏保持活跃」后，侧卡会暂停后台活动并保留最后一帧画面，再次点按瞬间恢复。

<div align="center">
  <a href="docs/screens/hide-dock.webp"><img src="docs/screens/hide-dock.webp" alt="隐藏 Dock" width="90%" /></a><br />
  <sub>隐藏 Dock 后的沉浸主区体验</sub>
</div>

---

## 手机竖屏模式

在手机竖屏等窄屏场景下，工作台默认自动启用**顶部横向卡片栏**，彻底告别左右挤压：

- **全宽 1:1 主视野**：主应用占满屏幕宽度，隐藏 Dock 后纵向直达底部，几乎零多余留白。
- **直觉单手手势**：顶部卡片栏左右滑动切换、**轻点无感换主**、**向下拖入主区直接上下分屏**、**向上滑出移除卡片**；主卡顶缘正中提供紧凑的 `···` 菜单胶囊。
- **手动切换位置**　进入台前调度，在工作台主菜单的「应用栏 → 方向」里选择顶部、底部、左侧或右侧。

<div align="center">
<table>
  <tr>
    <td align="center" width="50%">
      <a href="docs/screens/phone-top-rail-full.webp"><img src="docs/screens/phone-top-rail-full.webp" alt="手机竖屏隐藏 Dock 满屏形态" width="300" /></a><br />
      <sub><strong>隐藏 Dock · 纵向满屏</strong></sub>
    </td>
    <td align="center" width="50%">
      <a href="docs/screens/phone-top-rail-dock.webp"><img src="docs/screens/phone-top-rail-dock.webp" alt="手机竖屏带 Dock 完整形态" width="300" /></a><br />
      <sub><strong>带 Dock · 多卡实时预览</strong></sub>
    </td>
  </tr>
</table>
</div>

---

## 在主区同时用几个应用

- **拖拽即分屏**：把侧卡或顶部卡片直接拖进主区即可合成分屏，拖动中间分隔条实时重分配宽度；切换其他应用时，整组分屏会一起退回卡片栏。
- **自由窗口**：切换到自由布局后，可像桌面系统一样分别移动、缩放与层叠多个应用窗口。
- **锁竖屏应用无黑边适配**：横屏下自动以 `9:16` / `3:4` 圆角竖窗居中呈现；长按 Dock 应用图标可随时调节四档窗口比例与三档内容大小。
- **跨应用跳转自动归位**：在一个应用里点击链接拉起工作台中的另一张卡片时，目标任务会自动归位并切为主窗口，原应用优雅退回侧栏。

<table>
  <tr>
    <td align="center" width="50%">
      <a href="docs/screens/split.webp"><img src="docs/screens/split.webp" alt="并排分屏" /></a><br />
      <sub><strong>并排分屏</strong> · 拖入主区即合为一组</sub>
    </td>
    <td align="center" width="50%">
      <a href="docs/screens/split-resized.webp"><img src="docs/screens/split-resized.webp" alt="拖动后重新分配宽度" /></a><br />
      <sub><strong>实时调比例</strong> · 拖动分隔条画面即时跟随</sub>
    </td>
  </tr>
</table>

<div align="center">
  <a href="docs/screens/freeform.webp"><img src="docs/screens/freeform.webp" alt="自由窗口布局" width="90%" /></a><br />
  <sub>自由窗口模式 · 多个应用独立移动与缩放</sub>
</div>

---

## 多任务布局

在工作台菜单中选择「切换模式 → 多任务平铺」。用布局按钮切换两窗、三窗或四窗的 **12 种网格布局**。

<table>
  <tr>
    <td align="center" width="33%"><a href="docs/screens/two-columns.webp"><img src="docs/screens/two-columns.webp" alt="左右双分" /></a><br /><sub>左右双分</sub></td>
    <td align="center" width="33%"><a href="docs/screens/three-left.webp"><img src="docs/screens/three-left.webp" alt="左一右二" /></a><br /><sub>左一右二</sub></td>
    <td align="center" width="33%"><a href="docs/screens/four-grid.webp"><img src="docs/screens/four-grid.webp" alt="四宫格" /></a><br /><sub>四宫格</sub></td>
  </tr>
</table>

<details>
<summary><strong>展开查看全部 12 种多任务布局预览</strong>（点击图片可放大）</summary>

<br />

| 左右双分 | 上下双分 |
| :---: | :---: |
| [![左右双分](docs/screens/two-columns.webp)](docs/screens/two-columns.webp) | [![上下双分](docs/screens/two-rows.webp)](docs/screens/two-rows.webp) |

| 左一右二 | 左二右一 | 三列并排 |
| :---: | :---: | :---: |
| [![左一右二](docs/screens/three-left.webp)](docs/screens/three-left.webp) | [![左二右一](docs/screens/three-right.webp)](docs/screens/three-right.webp) | [![三列并排](docs/screens/three-columns.webp)](docs/screens/three-columns.webp) |

| 上一下二 | 上二下一 | 四宫格 |
| :---: | :---: | :---: |
| [![上一下二](docs/screens/three-top.webp)](docs/screens/three-top.webp) | [![上二下一](docs/screens/three-bottom.webp)](docs/screens/three-bottom.webp) | [![四宫格](docs/screens/four-grid.webp)](docs/screens/four-grid.webp) |

| 上三下一 | 上一下三 | 左一右三 | 左三右一 |
| :---: | :---: | :---: | :---: |
| [![上三下一](docs/screens/four-top-three.webp)](docs/screens/four-top-three.webp) | [![上一下三](docs/screens/four-bottom-three.webp)](docs/screens/four-bottom-three.webp) | [![左一右三](docs/screens/four-right-three.webp)](docs/screens/four-right-three.webp) | [![左三右一](docs/screens/four-left-three.webp)](docs/screens/four-left-three.webp) |

</details>

---

## 应用组合与桌面快捷方式

把经常配合使用的应用（例如视频 + 笔记 + 聊天）保存为组合。下次在启动页点一下就能同时拉起整套工作区，还可以把常用组合固定到系统桌面快捷方式。

<div align="center">
  <a href="docs/screens/combinations.webp"><img src="docs/screens/combinations.webp" alt="应用组合与启动页" width="90%" /></a><br />
  <sub>启动页直接展示上次工作台与已保存的应用组合</sub>
</div>

---

## 3 步快速上手

1. 在 [本分支 GitHub Releases](https://github.com/difaandailisi/paperfly-stage/releases/latest) 下载并安装最新的 `app-debug.apk`。
2. **Android 11 及以上**可在激活页点「开始首次配对」，进入「开发者选项 → 无线调试 → 使用配对码配对设备」，在配对通知中输入 6 位配对码。**Android 10** 请使用 USB 或 Shizuku。
3. 连接成功后，添加应用或打开已保存的组合。更新应用、重启设备后，按提示重新激活。

**其他激活方式**　电脑安装 ADB 后，可运行 [macOS 脚本](scripts/activate-usb.command)。Windows 请把 [启动脚本](scripts/activate-usb.bat) 和 [PowerShell 脚本](scripts/activate-usb.ps1) 放在同一目录。主用户也可以用 ADB 启动的 Shizuku 13+ 激活。已有 Root 管理器的 Android 14 及以上设备还可在主用户下选择 Root 激活。

小米或 Redmi 设备上若能显示但无法触摸，请检查「USB 调试（安全设置）」。荣耀或华为设备可检查「仅充电模式下允许 ADB 调试」。

## 兼容性与更新

不同系统和应用对输入法、旋转和窗口尺寸的支持有差异，受保护的画面可能无法显示。支持应用内更新的版本可以在「帮助与设置 → 软件更新」查新。[反馈问题](https://github.com/businiaoyo/paperfly-stage/issues/new/choose)时请附上设备型号、系统版本、工作台模式和复现步骤。

## 从源码构建与项目结构

正式版从 `main` 打标签，日常开发在 `dev` 集成。参阅[架构设计](docs/architecture.md)、[开发约定](AGENTS.md)和[更新说明](docs/github-update.md)。

准备 **JDK 17** 与 **Android SDK Platform 34**，将 `ANDROID_HOME` 指向 SDK 目录，在项目根目录执行：

```sh
python3 scripts/check-architecture.py
./gradlew :app:testDebugUnitTest :wireless-adb:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

构建产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

| 核心入口 | 职责说明 |
| --- | --- |
| [`model`](app/src/main/java/cn/paperfly/workbench/model) · [`data`](app/src/main/java/cn/paperfly/workbench/data) | 纯 Java 配置模型、稳定身份、草稿与保存组合的持久化及 schema 迁移 |
| [`StageLayout.java`](app/src/main/java/cn/paperfly/workbench/StageLayout.java) · [`CardSession.java`](app/src/main/java/cn/paperfly/workbench/CardSession.java) | 工作台几何规则（侧栏 / 手机顶部栏 / 分屏）、卡片归属、焦点与合并拆分 |
| [`WorkbenchService.java`](app/src/main/java/cn/paperfly/workbench/WorkbenchService.java) | 自有虚拟显示器生命周期管理、任务归属校验与有序输入投递 |
| [`third_party/libadb-android-bc`](third_party/libadb-android-bc/UPSTREAM.md) | 本机无线 ADB 配对、连接与协议单测（含上游版本与许可说明） |

---

## 许可协议

本项目自有源码与文档采用 **[MIT + NO CLAUDE License (MITNC-1.0)](LICENSE)**（`SPDX-License-Identifier: LicenseRef-MITNC-1.0`），属于 Source-Available 协议（非 OSI 开源定义）。除协议中定义的 Excluded Party（Anthropic 及其关联实体与自动化系统）外，其他个人与组织可按 MIT 条款自由使用、修改、分发与商用。

`third_party/` 与 `app/src/main/assets/` 中的第三方开源组件继续保留并遵循其各自的原始开源许可协议（如 Apache-2.0、BSD-3-Clause、MIT）。
