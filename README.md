> [!NOTE]
> **本分支 = 上游 2.1.0 全部功能 + PC 多窗口「Windows 11 风格贴靠布局」增强**（`feat/pc-desktop-snap`，2026-12-28）。已完整合并上游 2.1.0（含外接大屏鼠标修复），并保留原有的贴靠布局、任务栏、任务管理器与动态设备托盘。详见下方 [本分支更新](#本分支更新pc-多窗口-windows-11-风格贴靠布局) 章节；AI 接手规则见 [AGENTS.md](AGENTS.md) 顶部交接说明；上游讨论见 [Issue #70](https://github.com/businiaoyo/paperfly-stage/issues/70)。

<div align="center">

<h1><img src="docs/showcase/mark.png" width="40" align="absmiddle" alt="" /> 纸飞工作台 2.0</h1>

安卓通用的多任务工作台，手机和平板都能用，完全免费。

<p>
  <a href="https://github.com/difaandailisi/paperfly-stage/releases/latest"><img src="https://img.shields.io/github/v/release/difaandailisi/paperfly-stage?style=flat-square&label=%E6%9C%AC%E5%88%86%E6%94%AF%E7%89%88%E6%9C%AC&color=1b2029" alt="本分支版本" /></a>
  <img src="https://img.shields.io/badge/Android-10%2B-3ddc84?style=flat-square&logo=android&logoColor=white" alt="Android 10 及以上" />
  <img src="https://img.shields.io/badge/%E6%97%A0%E9%9C%80_Root-ADB_%2F_Shizuku-4b5563?style=flat-square" alt="无需 Root" />
  <a href="https://github.com/difaandailisi/paperfly-stage/releases/latest"><img src="https://img.shields.io/github/downloads/difaandailisi/paperfly-stage/total?style=flat-square&label=%E6%9C%AC%E5%88%86%E6%94%AF%E4%B8%8B%E8%BD%BD&color=2563eb" alt="GitHub 累计下载" /></a>
</p>

[2.0 演示视频](https://www.bilibili.com/video/BV1kn2GzgECa/) · [码云下载](https://gitee.com/judydragon/paperfly-stage/releases/latest) · [GitHub 下载（本分支安装包）](https://github.com/difaandailisi/paperfly-stage/releases/latest) · [本分支更新](#本分支更新pc-多窗口-windows-11-风格贴靠布局) · [安装与激活](#安装与激活) · [English](README_EN.md)

<br />

![台前调度、多任务平铺、连排分屏、全景屏、PC 多窗口、无限屏和怀旧服七种模式演示](docs/showcase/overview.gif)

<sub>以下动图均按 2.1.0 界面与交互模拟制作，无实拍素材。</sub>

</div>

1.0 的 **台前调度** 和 **四分屏（多任务平铺）** 都保留了下来，也比之前顺手了不少。2.0 又加了五种模式：**连排分屏、全景屏、PC 多窗口、无限屏、怀旧服**，再加上自定义快捷胶囊、跨窗拖拽和外接显示器触控板。手机和平板都是同一套功能。

日常切模式很简单：从屏幕边缘拉出快捷胶囊，点菜单键，再点一下顶部的当前模式名称就能换。

<details>
<summary>多任务平铺的 12 种布局（含原来的四分屏）</summary>

<br />

切到「多任务平铺」默认就是四宫格，点空位里的「＋」加应用，拖分隔条就能调每扇窗的大小。只开两三个应用时，也可以从布局按钮里选别的排法：

![多任务平铺共 12 种布局，覆盖双窗、三窗与四窗组合](docs/showcase/layouts.png)

</details>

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
- **动态设备托盘**：右下角蓝牙与鼠标按钮合并为一个动态图标——未连接任何外设显示蓝牙，连接鼠标显示鼠标，连接蓝牙键盘显示键盘，连接手写笔显示手写笔；同时连接时手写笔优先（手写笔 > 键盘 > 鼠标 > 蓝牙）。点击弹出非模态设备菜单，显示连接状态与设备电量；手写笔电量通过标准 BLE GATT Battery Service（`0x180F` / `0x2A19`）按需直读真实百分比，读成功缓存 60 秒，失败 15 秒内不重试，读完即断开。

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

安装包见本仓库 [Releases](https://github.com/difaandailisi/paperfly-stage/releases/latest)（`pc-snap-v21`）。可以直接把 APK 传到平板安装并分享给别人，无需电脑：

1. 安装后打开应用，点「开始首次配对」。
2. 进入「开发者选项 → 无线调试」，开启无线调试并选「使用配对码配对」，保持弹窗打开。
3. 下拉通知，在激活通知中输入系统显示的 6 位配对码；返回应用点「连接并继续」完成激活。

Android 10 不支持免电脑配对码无线调试，需通过电脑 USB 脚本或已启动的 Shizuku / Root 激活；部分品牌还需开启「USB 调试（安全设置）」。本包为 **debug 签名**，与上游官方发布包签名不同：已安装上游正式版需先卸载再安装（配置不迁移）；本包未配置应用内更新源，不会自动拉取上游安装包。再分发请保留 [LICENSE](LICENSE)（MITNC-1.0）中的版权与 NO CLAUDE 条款。

### 7. 已验证范围与已知限制

- **自动检查**：相关单测全绿，`scripts/check-architecture.py` 架构守卫与公开仓脱敏检查通过。
- **实机验证**（荣耀平板 MagicPad 3 / Android 17，连续看屏）：拖顶贴靠、Snap Assist 空位补窗、布局选择器顶部居中触发与显示、任务管理器结束进程、手写笔电量直读、托盘菜单与状态显示。
- **已知限制**：鼠标与触控板坐标偏移未修——AOSP 公开 `input-port-associations.xml` 仅覆盖触摸屏，系统光标是单例且留在物理屏，而事件经 `setDisplayId` 注入另一套虚拟屏坐标系；ADB/无线调试拿不到官方 `VirtualMouse` 所需的 `signature` 权限与 OEM 角色，公开方案均需系统/Root/ROM 权限，按约定不引入系统层权限。完整根因、官方与第三方说法见上游 [Issue #71](https://github.com/businiaoyo/paperfly-stage/issues/71)（关联 #62/#65/#66）。
- **与上游同步**：本分支已完整合并上游 2.1.0（含外接大屏 `DesktopMouse` / `MousePointer` 等全部功能）并保留全部 PC 贴靠增强；若需贡献回上游，请先读 [Issue #70](https://github.com/businiaoyo/paperfly-stage/issues/70) 与 [AGENTS.md](AGENTS.md) 顶部交接说明。

## 台前调度

左边放待切换的后台卡片，右边是当前主应用，这也是大家平时用得最多的模式。

很多人关心的「侧栏到底是不是实时活跃」，默认做成了**省电模式**（Android 11 及以上默认暂停侧栏应用，Android 10 常开）：视频退到侧栏后会暂停在当前画面，避免后台一直跑导致发热掉电。如果想让某个应用在侧栏里继续播，长按它的卡片单独点一下 **闪电** 就行，别的应用依然保持暂停；也可以在主菜单把「应用栏活跃」整栏打开。持续活跃确实会增加功耗和发热，视频能否继续播放也取决于播放应用本身。

![视频退到侧栏后默认暂停，长按侧卡点闪电可单独恢复后台播放](docs/showcase/stage.gif)

- **自由调布局**：应用栏可以放到左侧、右侧、顶部、底部或隐藏（手机竖屏默认在顶部）。觉得 3D 倾斜不方便看字，可以改成平面平放；拖主窗左下角的浅色圆弧就能直接拉宽或收窄侧栏。
- **遇到密码页黑屏**：系统出于安全限制不会让虚拟屏读取密码界面，在 Android 11 及以上点「切回原屏」，就能回到系统正常界面完成输入。

相关视频片段：[侧栏活跃实验 (00:28)](https://www.bilibili.com/video/BV1kn2GzgECa/?t=28) · [切回原屏 (01:16)](https://www.bilibili.com/video/BV1kn2GzgECa/?t=76) · [调整侧栏布局 (01:36)](https://www.bilibili.com/video/BV1kn2GzgECa/?t=96)

## 连排分屏

把几个应用沿屏幕排成一长排，放不下的留在画面外，点旁边露出的窗边就能切过去。连排本身没有硬限制窗口数量，只要设备性能撑得住就可以继续加，三窗起每个应用的宽度也都能单独调；横屏还可以在「整理连排」里切换为上下连排。

对照看中英文资料或者同时操作两个页面时，让相邻两窗完整显示，点中间的分隔条可以分别打开 **同步滑动** 和 **同步点击**。开了同步滑动之后，单指滑一边另一边会跟着一起滚动，需要微调其中一页时用双指滑就行。

![连排分屏下点窗边切换应用，并在分隔条开启同步滑动实现双窗联动滚动](docs/showcase/ribbon.gif)

> 同步功能要求两个窗口属于同一 Android 用户；同步点击需要 Android 11 及以上，软键盘弹出时会自动暂停。

相关视频片段：[调整各窗宽度 (02:16)](https://www.bilibili.com/video/BV1kn2GzgECa/?t=136) · [同步滑动与同步点击 (02:37)](https://www.bilibili.com/video/BV1kn2GzgECa/?t=157)

## 全景屏

适合在三个常用应用之间来回切。横屏平板选「全景排布 → 左二右一」后，三个应用同时摆在眼前，点左上或左下任意一个小窗就会平滑放大，点右边露出的边缘又回到三窗同屏。

![平板横屏左二右一全景屏，点左侧任意小窗即可放大，点右侧边缘恢复三窗](docs/showcase/panorama.gif)

相关视频片段：[全景屏三窗切换 (02:55)](https://www.bilibili.com/video/BV1kn2GzgECa/?t=175)

## PC 多窗口与无限屏

![左侧展示 PC 多窗口切换 9:16 比例与自由拖移，右侧展示无限屏双指缩放与局部拼装选区](docs/showcase/pc-infinite.gif)

- **PC 多窗口**（[视频 03:08](https://www.bilibili.com/video/BV1kn2GzgECa/?t=188)）：接近熟悉的桌面窗口体验，拖标题栏移动、拖边角调大小，底部任务栏显示应用、时间和状态，桌面也能自由添加快捷方式。点标题栏的三点可以把窗口一键切成手机常用的 `9:16`、`3:4` 等比例，或者锁定比例、置顶窗口。本机能直接用，外接显示器后更顺手。
- **无限屏**（[视频 03:39](https://www.bilibili.com/video/BV1kn2GzgECa/?t=219)）：一块可缩放、可平移的大画布，双指捏合可以看到屏幕外摆着的其他应用，拖动右上角小地图能快速移动视野。只想保留某个应用里的局部区域时，点窗口顶部 `··· → 拼装` 框选后完成即可，随时可以「还原窗」。说实话，无限屏最初是给 AR 眼镜准备的，在手机和平板上怎么玩得更顺手，欢迎大家一起发掘。

## 手机上的用法

2.0 的模式在手机上同样可用，竖屏日常推荐先试试这三种：

![手机竖屏展示连排分屏、顶部卡片栏台前调度，以及怀旧服顶部钉视频](docs/showcase/phones.gif)

- **连排分屏**（[视频 04:07](https://www.bilibili.com/video/BV1kn2GzgECa/?t=247)）：手机上最顺手的模式之一。主窗宽度几乎不受挤压，点左右露出的窗边就能在三个应用间来回切，比切后台轻松很多。
- **台前调度**（[视频 04:28](https://www.bilibili.com/video/BV1kn2GzgECa/?t=268)）：竖屏默认把卡片栏放在顶部，轻点换主窗、向下拖就能上下分屏；习惯单手操作也可以把应用栏改到侧面。
- **怀旧服**（[视频 03:57](https://www.bilibili.com/video/BV1kn2GzgECa/?t=237)）：致敬经典竖屏效率工具，从顶栏快速切应用，还支持 **钉视频**——把正在播放的视频固定在顶部，下面随便切聊天、笔记或其他应用，退出怀旧服会自动解除置顶。

## 快捷胶囊与跨窗拖放

![左侧演示快捷胶囊一键在台前调度和连排分屏间切换，右侧演示将视频标题跨窗拖入笔记粘贴](docs/showcase/capsule-drag.gif)

- **快捷胶囊自定义**（[视频 04:39](https://www.bilibili.com/video/BV1kn2GzgECa/?t=279)）：长按侧边胶囊原地松手就能进入编辑，最多放四个常用按钮，支持自动避让、固定角落或自由贴边。把「切换模式」设成「一键切换」并勾上常用的两个模式（比如台前调度和连排分屏），以后点一下就能直接把同一组应用切换形态。2.1.0 还支持把底部 Dock 设为「跟随胶囊」，拉出胶囊时同步呼出、收起时一起隐藏。
- **跨窗拖拽内容**（[视频 05:25](https://www.bilibili.com/video/BV1kn2GzgECa/?t=325)）：长按窗口里可选中的文字或图片，出现浮卡后拖到另一扇窗口亮起绿边松手，选择粘贴或分享即可；暂时不想发可以先放进顶部「暂存架」（退出工作台会清空）。需要说明的是，跨窗拖放非常依赖各应用自身对系统的支持，笔记、文档这类大多没问题，像微信这类未开放可读内容的应用则不支持直接拖放。

## 外接显示器

如果手机或平板支持视频输出，连上显示器后在设置里选择「外接显示器 → 扩展大屏」，把工作台切到 **PC 多窗口**，就能直接在大屏上办公或看资料。

显示器本身不支持触控也没关系，连接后手机或平板会自动变成一块专门调过手感的触控板，默认适配 Mac 风格的 **单指移动、双指滚动、三指拖移窗口**，点外屏输入框时直接用本机输入法就能打字，相关手势和分辨率刷新率也可以在设置里细调。

![外接显示器显示 PC 多窗口，右下角手机作为触控板使用三指平滑拖动大屏窗口](docs/showcase/external-display.gif)

相关视频片段：[连接外接显示器 (05:53)](https://www.bilibili.com/video/BV1kn2GzgECa/?t=353) · [三指拖移演示 (06:39)](https://www.bilibili.com/video/BV1kn2GzgECa/?t=399)

更多细节操作（保存应用组合与桌面快捷方式、分辨率与刷新率调节、2.1.0 新增设置）见 [完整操作指南](docs/workspace-guide.md) 和 [2.1.0 新增操作](docs/workspace-guide.md#210-新增操作)。

## 安装与激活

> [!WARNING]
> **从 1.x 或 2.0.3 升级请保留原应用，直接覆盖安装。** 首次打开会自动迁移原有的应用组合和设置，按提示重新激活即可。1.x 无法读取迁移后的配置，早期独立测试包（包名以 `.v2` 结尾）的数据不会合并。2.x 初期在部分设备上仍可能出现闪退、显示、输入或激活异常，日常重度依赖工作台的用户建议先保存数据或暂缓升级。

1. **下载安装**：前往 [码云发行版](https://gitee.com/judydragon/paperfly-stage/releases/latest) 的附件或 [GitHub Releases](https://github.com/difaandailisi/paperfly-stage/releases/latest) 的 Assets，下载 `OpenWorkbench-*-public-debug.apk`（例如 `OpenWorkbench-2.1.0-public-debug.apk`）。页面里的 Source code 压缩包是源码，无法直接安装。
2. **激活服务**：Android 11 及以上可以直接在激活页点「开始首次配对」，去系统「开发者选项 → 无线调试 → 使用配对码配对设备」，保持弹窗不要关，下拉通知栏在工作台的配对通知里回复 6 位配对码即可。Android 10 请用下面的电脑 USB 或 Shizuku 激活。
3. **开始使用**：连接成功后点「＋」添加应用即可进入工作台。需要回首页管理组合时，在菜单里点「回到主页面」。设备重启或更新后按提示重新激活一次。

<details>
<summary>电脑 USB、Shizuku 与 Root 激活方式</summary>

- **电脑 USB**：电脑装好 ADB，手机打开 USB 调试，仅连接当前设备并允许调试授权。macOS 可直接运行 [activate-usb.command](scripts/activate-usb.command)；Windows 请把 [activate-usb.bat](scripts/activate-usb.bat) 和 [activate-usb.ps1](scripts/activate-usb.ps1) 放在同一目录后双击运行，或在 `platform-tools` 目录打开 PowerShell 执行激活页复制的命令。
- **Shizuku**：主用户下先用 ADB 启动 Shizuku 13+，回到工作台选择 Shizuku 激活并授权。
- **Root**：直接使用已有 Root 管理器，或使用 Root 启动的 Shizuku，均要求 Android 14 及以上且位于系统主用户。

</details>

<details>
<summary>常见问题：解析失败、找不到端口、能看不能点</summary>

- **下载或解析失败**：换另一个发布源重新下载完整 APK，确认系统支持 Android 10 及以上应用。遇到签名冲突请先核对来源和包名，别急着卸载，避免丢失本地组合。
- **无线配对找不到端口**：在配对通知里回复「配对端口 空格 六位配对码」。注意端口要看配对码弹窗里的那一个，无线调试主页上显示的是连接端口。
- **能显示画面但点不动**：小米 / Redmi 使用无线、USB 或非 Root Shizuku 激活时，请打开开发者选项里的「USB 调试（安全设置）」。荣耀 / 华为连接异常可检查「仅充电模式下允许 ADB 调试」。

</details>

## 免费声明、更新与反馈

- **完全免费**：纸飞工作台一直免费提供，如果遇到任何倒卖或收费渠道，直接举报即可。
- **软件更新**：在「帮助与设置 → 软件更新」里可以手动或自动查新，支持码云与 GitHub 双源，自动检查可随时关闭。自动查新通过 Cloudflare 拉取公开版本信息，仅统计汇总请求量，不采集设备标识或 IP，详情见 [自动查新与隐私](docs/github-update.md#自动查新与隐私)。
- **问题反馈**：不同机型、系统和第三方应用对输入法、旋转、受保护画面的表现差异很大。遇到问题可以在应用内「帮助与设置 → 意见反馈」提交，去 [GitHub Issues](https://github.com/businiaoyo/paperfly-stage/issues/new/choose) 提单，或者直接在 [2.0 发布视频评论区](https://www.bilibili.com/video/BV1kn2GzgECa/) 留言。反馈时尽量附上设备型号、系统版本、所用模式和复现步骤，公开提交前注意隐去个人信息。

## 从源码构建

正式版从 `main` 发布，日常开发合入 `dev`。如果你想自己改界面或加功能，完全可以按协议条款 fork 这份仓库自由折腾。本地准备好 JDK 17 和 Android SDK Platform 34，配好 `ANDROID_HOME` 后在仓库根目录运行：

```sh
python3 scripts/check-architecture.py
./gradlew :app:testDebugUnitTest :wireless-adb:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

编译出的调试包在 `app/build/outputs/apk/debug/app-debug.apk`。更多开发说明见 [架构设计](docs/architecture.md)、[开发约定](AGENTS.md) 与 [更新说明](docs/github-update.md)。

<details>
<summary>核心代码目录</summary>

| 路径 | 说明 |
| --- | --- |
| [model](app/src/main/java/cn/paperfly/workbench/model) · [data](app/src/main/java/cn/paperfly/workbench/data) | 纯 Java 配置模型、稳定 ID、草稿与组合持久化及迁移 |
| [StageLayout.java](app/src/main/java/cn/paperfly/workbench/StageLayout.java) · [CardSession.java](app/src/main/java/cn/paperfly/workbench/CardSession.java) | 主窗与侧栏几何布局、卡片分屏合并与焦点切换 |
| [WorkbenchService.java](app/src/main/java/cn/paperfly/workbench/WorkbenchService.java) | 虚拟显示器生命周期、任务归属与输入事件投递 |
| [libadb-android-bc](third_party/libadb-android-bc/UPSTREAM.md) | 无线 ADB 配对、连接实现与上游许可说明 |

</details>

## 许可协议

项目自有源码与文档采用 [MIT + NO CLAUDE License (MITNC-1.0)](LICENSE)（SPDX：`LicenseRef-MITNC-1.0`）。该协议属于源码可见协议，不符合 OSI 开源定义；除协议中定义的排除方（Anthropic 及其关联实体与自动化系统）外，其他个人和组织均可按协议条款使用、修改、分发和商用。

`third_party/` 与 `app/src/main/assets/` 中的第三方组件继续沿用各自的原始许可协议。
