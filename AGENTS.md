# 开放工作台开发约定

> [!IMPORTANT]
> **本分支交接说明（2026-12-28 · 已合并上游 2.1.0 + PC 多窗口 Windows 11 风格扩展）**：本仓库是 `difaandailisi/paperfly-stage` 的公开 fork 分支 `feat/pc-desktop-snap`，已完整合并上游 2.1.0（含外接大屏 `DesktopMouse` / `MousePointer` 等全部功能）并保留全部 PC 贴靠、任务栏、任务管理器与动态设备托盘增强。原作者后续不再维护本分支，任何 AI 或开发者接手时请先读本节，再读下方上游原始约定。上游功能建议与许可确认见 [Issue #70](https://github.com/businiaoyo/paperfly-stage/issues/70)。

## 本分支定位与接手入口

- **目标**：在 `WorkspaceMode.PC_DESKTOP` 上增量实现 Windows 11 风格贴靠布局、任务栏与任务管理器，**不重做 PC 模式、不改其它工作台、不破坏原有交互**；同时同步上游 2.1.0 的所有功能与修复。
- **基线**：上游 2.1.0 完整源码 + 13 个修改文件 + 21 个新增文件（三方合并，9 个重叠文件已逐处解冲突）；上游 2.1.0 的 `DesktopMouse` / `MousePointer` / `ExternalCursorOverlay` 等外接大屏链路全部保留。
- **上游协作规则**（来自 `businiaoyo/paperfly-stage` Issue #32 / #53 / #37）：**PR 前先提 Issue**；获作者认可后基于上游 `dev` 切特性分支；小步 PR + 测试；作者会逐条审查架构边界与性能开销。本分支目前仅作参考实现，未与上游合并。
- **许可注意**：上游 LICENSE 为 MITNC-1.0（NO CLAUDE），第 2 条排除 Anthropic 及其关联实体与自动化系统（含 Claude / Claude Code）。向任何上游贡献前须确认许可接受度；本 fork 的公开 hosting 与独立使用遵循 MIT 条款及第 2(c) 条。

## 单一事实源与不可变设计不变量

1. `model/SnapTemplate.java`：九种贴靠模板的槽位表是唯一槽位定义；`DesktopSession` 的 `slotBounds()` / `setSnappedBounds()` 只从它派生，禁止在 View 或 Controller 里另写一套坐标。
2. `DesktopSnapTrigger.java`：`inTopCenterZone()` / `reservesTopCenter()` / `topBarOrigin()` 是顶部居中几何的唯一来源。`CENTER_HALF_FRACTION = 0.16f`（窗口中心 ±16%，即 34%–66% 触发；顶部带 24dp，不侵占左右 1/6 的三分屏与四象限）。**"顶部居中"指触发区和选择器显示都在屏幕顶部居中，不是屏幕中央。**
3. `DesktopSnapOverlay.java`：非模态瞬态浮层，禁止改回 `WorkbenchDialog` / `HostModalSurface` 全屏压暗；`ACTION_DOWN` 立即 `dismiss(); return false;`，不得吞掉下一次手势（曾导致断触）。
4. `DesktopTaskbarLayout.java` / `DesktopTaskbarAlignment.java`：任务栏左/居中对齐、状态区、托盘预算、固定控件统一走共享纯几何公式，禁止左右两套不对称计算。
5. `DesktopStatusPreferences.java`：左下状态（桌面就绪/窗数、功耗温度、实时网速）拼接的唯一配置入口，全关时只留迷你微软图标；禁止在 `DesktopTaskbar` 中另拼字符串。
6. `WorkbenchService.java` / `IWorkbenchService.aidl`：特权进程仅暴露受限白名单 `desktopProcessSnapshot() = 60`、`desktopForceStop(packageName,userId) = 61`，两个方法均须 `checkCaller()`，强停须校验包名正则、禁止自身包与 `userId >= 0`；**禁止在宿主 App 进程直接跑 `top` / `ps`（`/proc` 隔离导致只看到 2 个进程），也禁止开放任意命令执行**。任务管理器仅在面板打开时于 worker 线程节流采样（2500ms），绘制/触控热路径禁止同步 IPC 或磁盘读。
7. `DesktopPencilBattery.java`：手写笔电量按需直读标准 BLE GATT Battery Service `0x180F` / Battery Level `0x2A19`，成功缓存 60s、失败 15s 不重试、3s 超时、读完 `disconnect() + close()`；`BATTERY_PENDING` 不算有效电量；排除 `Magic-Pencil 2 Mouse` 误判为手写笔。系统蓝牙栈未透传电量，不要退回 `getBatteryLevel()`。**只对已连接设备发起 GATT 读取**，缓存窗口与失败退避由纯函数 `isCacheFresh` / `shouldRetryRead` 决定并配拟真时间线测试。
8. `StageActivity.java`：匿名 Host 回调必须显式转发 `StageActivity.this.dismissSnapOverlay()`，禁止无参同名自递归（曾引发 `StackOverflowError` 闪退回系统桌面）；`connect()` 断连先自动重激活再 `leave()`；`remove(AppWindow)` 经 `DesktopClosePolicy`。
9. `DesktopDeviceInventory.java`：右下角蓝牙与鼠标合并为**单一动态托盘按钮**；图标选择 `trayIcon(bluetoothEnabled, devices)` 与设备分类 `deviceKind(...)` 是唯一纯函数来源，优先级固定为 **手写笔 > 蓝牙键盘 > 鼠标 > 蓝牙**（仅统计已连接设备，蓝牙关闭或未连接则显示蓝牙）。`Device` 构造时经 `trayIconForKind` 一次性派生类型化 `TrayIcon`，优先级由显式 `priority()` 比较，禁止在优先级逻辑里解析中文文案。新增设备类型必须同时补 `WorkbenchIcon`、`DesktopTaskbar.iconForTray/labelForTray` 与单测，禁止在 `DesktopTaskbar` 中另写分类或优先级判断。`BLUETOOTH_CONNECT` 权限被拒时 `onRequestPermissionsResult` 须提示并刷新托盘；GATT 异步回调不得写回旧 `snapshot`，须重读实时状态。

## 本分支文件地图（相对上游的 34 个文件）

- **贴靠核心**：`model/SnapTemplate.java`、`DesktopSnapTrigger.java`、`DesktopSnapOverlay.java`、`DesktopSnapAssist.java`、`DesktopSnapLayoutPicker.java`、`DesktopSnapPreferences.java`、`DesktopSession.java`、`DesktopModeController.java`
- **任务栏与托盘**：`DesktopTaskbar.java`、`DesktopTaskbarLayout.java`、`DesktopTaskbarAlignment.java`、`DesktopStatusPreferences.java`、`DesktopTrayMenu.java`、`DesktopTrayPopover.java`、`DesktopTrayDevices.java`、`DesktopDeviceInventory.java`、`DesktopPencilBattery.java`、`WorkbenchIcon.java`
- **关闭与任务管理**：`DesktopClosePolicy.java`、`LiveTaskTermination.java`、`DesktopTaskManager.java`、`DesktopTaskManagerPanel.java`、`IWorkbenchService.aidl`、`WorkbenchService.java`、`AndroidManifest.xml`（新增 `BLUETOOTH_CONNECT`）
- **防回归**：`scripts/check-architecture.py`（新增单一开始入口、共享布局公式、托盘禁模态、顶部居中几何、禁宿主进程跑 `top`、状态拼接走统一配置、GATT UUID/超时/释放、无参同名自递归守卫，以及 `BLUETOOTH_CONNECT` 权限降级、Shizuku 白名单固定事务号与鉴权、热路径禁同步 IPC/轮询节流、类型化图标优先级、拒绝后刷新与禁陈旧快照写回守卫）、`DesktopTrayEvidenceTest`（2152 项单测全绿，其中 7 项拟真证据覆盖实机设备名分类、权限拒绝降级、白名单契约、GATT 缓存/退避时间线与热路径预算）、`DesktopSessionTest`、`DesktopModeControllerTest`、`DesktopSnapTriggerTest`、`DesktopClosePolicyTest`、`DesktopTaskbarLayoutTest`、`DesktopDeviceInventoryTest`、`DesktopTaskManagerTest`、`DesktopStatusPreferencesTest`

## 保留的原交互与已知限制

- **保留**：自由叠放、轻点三点调比例/置顶、四边缩放、三点菜单、平铺/层叠/重载画面。术语是"轻点三点"，不是"长按/点击三指"。
- **已否决 / 不修**：鼠标与触控板坐标偏移（AOSP 公开 `input-port-associations.xml` 仅触摸屏，系统光标是单例且留在物理屏，事件却经 `setDisplayId` 注入另一套虚拟屏坐标系；官方 `VirtualMouse` 需 `signature` 权限与 OEM 角色，ADB 不可得，第三方根治方案需系统/Root/ROM），按约定不修；不要为此在本分支引入系统层权限。完整根因、官方与第三方说法及权限边界见上游 [Issue #71](https://github.com/businiaoyo/paperfly-stage/issues/71)（关联 #62/#65/#66）。
- **已验证**：相关单测全绿、架构守卫通过；实机（荣耀平板 MagicPad 3，Android 17）连续操作验证了拖顶贴靠、Snap Assist、空位补窗、顶部居中触发与显示、任务管理器结束进程、手写笔电量直读。
- **已同步**：上游 2.1.0（含外接大屏 `DesktopMouse` 鼠标修复）；`dev` 分支若后续有新提交，需再次对比合并。

## 接手后的推荐工作流程（Shift Left）

1. 先跑 `python3 scripts/check-architecture.py` 与 `:app:testDebugUnitTest`；本分支架构守卫已把上述不变量编码为自动检查，任何改动先让它拦截。
2. 改几何或触发区必须同时改 `DesktopSnapTrigger`、`DesktopSnapLayoutPicker` 与对应单测，并实机连续看屏确认顶部居中、左右对称、不侵占四象限与三分屏。
3. 改任务栏对齐或状态拼接必须走 `DesktopTaskbarLayout` / `DesktopStatusPreferences` 的共享公式，禁止复制出第二套几何或文案。
4. 公开仓提交前执行脱敏检查（无序列号、内网 IP、本机绝对路径、令牌、未脱敏截图），保持 `public_hygiene.py` 通过。
5. 若需回到上游：先在上游 Issue #70 确认作者态度与许可，再基于上游当前 `dev` 逐文件移植、拆成小 PR、补全单测与拟真测试记录，不要在旧基线上直接发 PR。

---

以下为上游原始开发约定，仍然适用；与本分支交接说明冲突时以本分支交接说明为准。

本项目要持续扩展工作台组合、侧栏样式、背景、比例、桌面快捷方式和多应用卡片。修改前阅读 `docs/architecture.md` 与对应验证记录；优先保证可持续开发。

首次接手先读 [Agent 开发交接手册](docs/agent-handoff.md)，其中包含源码入口、已确认交互、回归排查、现场保全和发布流程。手册中的版本与设备状态带日期，不能替代本轮核实。

## 专题规则索引（改对应领域前必读）

详细设计、像素数值、白名单与设备步骤已按领域拆入 `docs/rules/`，改动相关代码前**必须先阅读对应文件**：

| 改动领域 | 必读文档 |
| :--- | :--- |
| 启动恢复、侧栏三档样式、主菜单、Dock/文件夹/选择器、分屏与自由模式手势、全屏与壁纸 | [docs/rules/ui-interactions.md](docs/rules/ui-interactions.md) |
| VirtualDisplay、稳定画布白名单、焦点与 IME、4000 万像素预算与密度、懒加载暂停、暂离交还、单应用兼容 | [docs/rules/canvas-ime-and-perf.md](docs/rules/canvas-ime-and-perf.md) |
| 无线/USB/Root/Shizuku 激活、小米安全调试预警、分身 `userId` 跨用户边界、NAS 更新权限 | [docs/rules/activation-and-security.md](docs/rules/activation-and-security.md) |
| 机型适配要点、实机操作流程（本机序列号见 `.local/devices.md`） | [docs/rules/devices.md](docs/rules/devices.md) |

## 模块边界

- `model/` 是纯 Java 配置模型，不依赖 Android、UI、数据库或 Binder。工作台 → 卡片 → 应用，不能把“卡片永远等于一个应用”写成数据格式的前提。
- `data/` 是配置唯一读写入口。Activity 不直接保存应用列表；`SharedPreferences/workspace` 仅保留旧数据迁移源和诊断字段。修改持久化字段必须提升 schema 并提供迁移、失败保护测试。
- `StageLayout` 负责几何规则。样式使用 dp/比例等设备无关值；布局、点击区域、画布尺寸必须遵循同一规则。
- `StageSlots` / `StageMotion` 管当前会话槽位和运动；`LiveWindowEngine` / `WorkbenchService` 管真实应用显示器及权限边界。不能把配置存储、主题或快捷方式逻辑加到 shell 服务。
- 当前 `StageActivity` 仍负责 View、生命周期、渲染与交互编排。新功能优先放到对应独立类；组合调度已抽为 `CardSession`；外观、组合管理、背景与快捷方式已有独立 UI/适配类，继续沿相应边界开发。

## 数据身份与持久化红线

- 每个工作台、卡片都有稳定 ID；名称、排序、临时 displayId 不作为持久身份。快捷方式引用保存组合的 ID，不能携带整份易过期的应用列表。
- 当前自动保存草稿与用户明确保存的组合分开；运行中的主次交换不能偷偷改写已保存组合，也不要把多应用卡片扁平化后覆盖保存组合。
- 暂时缺失、停用或启动失败的应用不能因加载时过滤而从配置中消失；只有用户移除才删除。
- 持久层、PSS 采样与显示器操作分别排队，禁止在动画/输入路径同步进行磁盘 I/O。保存不可包含 Surface、Binder、displayId、像素坐标、实时内存和动画进度。

## 不可回退的产品与运行红线

- **统一虚拟显示器架构（2026-11-15 定案）**：第三方任务统一使用服务自有的 VirtualDisplay/TextureView；不得为 IME 将主任务迁入 display 0、在物理屏创建任务区域或引入物理/虚拟换主迁移。
- **实时画面与 Surface 复用**：保留真实持续画面、稳定主次交换、动画可中途转向、弹窗关闭及旋转后的 Surface 恢复；主次交换不能触发应用 resize 或重建任务，不得用“弹窗关闭重建所有 TextureView”作恢复方案。
- **焦点与任务交还**：自有 VirtualDisplay 使用共享输入焦点、不声明 `OWN_FOCUS`；承载窗口保持可聚焦并使用 `FLAG_ALT_FOCUSABLE_IM`（禁止 `FLAG_NOT_FOCUSABLE`）。移除窗口、暂离与会话退出均按所属显示器交还任务到后台，再同步释放；禁止先把成员应用置顶再强拉宿主。
- **用户已否决的交互（禁止重新引入）**：
  - 无窗口总览（2026-11-13）：不恢复 Dock 田字格、总览菜单、手势及快捷键。
  - 平铺应用内容上不放常驻关闭叉号（2026-11-13）：通过分隔条轻点或 Dock 菜单关闭。
  - 主菜单精简（2026-11-16）：不恢复应用全屏、最小化、侧栏隐藏及 `F/M/R` 快捷键；只保留整个工作台全屏。
  - 侧栏上下边缘保持直接截断（2026-11-15），不添加整卡渐隐或透明遮罩。
  - 无限屏（2026-12-26）是 `SPATIAL_CANVAS` 的统一名称。拼装、调整裁切及还原窗口仅在无限屏内提供，其他模式不展示入口、不应用选区，切换模式保留已保存的选区。

## 应用组合与分屏卡片的含义（2026-11-08 用户澄清）

- “应用组合”是一次工作台使用的应用列表与顺序，例如浏览器、笔记、聊天。保存后下次一次性打开这些应用，省去逐个加入。
- 启动页直接展示可一键打开的应用组合；新建组合时只做选择和保存，不启动应用、不改当前工作台。新选择的应用分别成为独立卡片。
- “分屏卡片”指一张主卡片内同时摆放多个应用，是独立保留的功能。不要因保存应用组合而自动把成员合并成分屏，也不要拆散用户原有的分屏配置。

## 性能开销变更前置提醒（2026-12-05 用户明确要求）

- 凡是可能影响性能开销的修改——包括但不限于：动画/布局/绘制/触控等高频热路径新增计算、对象分配或系统 API / Binder 调用；主线程同步像素读回、磁盘 I/O 或同步 IPC；新增后台轮询、定时器或常驻监听；新增模糊、复杂 `Path` 裁剪、离屏渲染层或明显增加显存/内存占用——**在实现或合入前必须主动提醒用户**说明潜在性能影响，必要时在真机做修改前后 `dumpsys gfxinfo framestats` 同条件 A/B 对照，严禁静默引入帧率或触控回归。

## 验证与实机安全底线

### 拟真测试（用户能感知的改动必做）

- 交付前按[拟真测试流程](docs/realistic-use-validation.md)从正常入口实际使用并查看屏幕。除非用户另有要求，只走本次更新功能的日常使用路径，按自然节奏操作，不做快速连点、压力测试或全功能巡检。
- 动态操作要连续看屏或回看短录屏、连续帧，不能只看首尾截图、代码、日志或断言。发现变形、闪烁、误触、入口难找等问题，**当场告诉用户操作、现象和影响**，即使只出现一次或最终操作成功也要反馈。
- 交付时单列拟真测试结果，没看到的部分标明未验证。以下自动检查和专项回归仍按原要求执行，分开记录。

### 评估与改动边界（防越界红线）

- 用户要求**评估 / 判断 / 确定要不要修**时，只输出证据与结论，**不修改源码、不构建、不覆盖安装**。同一条消息里即使同时出现"打吧 / 推一下"等授权词，只要末尾带质疑（如"你确定这样是对的吗"）或已取得否定该假设的反证，一律视为**待确认评估**，先给出判断并等用户单独明确确认后再动手。
- 任何会覆盖平板上已装包的动作前，先把当前 APK 备份到 `.runtime/`，并记录 sha256；回退时直接重装备份包并核对哈希，保证源码与设备包一致。

### 自动检查、专项回归与现场保全

- 必跑 `python3 scripts/check-architecture.py`、`:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:lintDebug`；模型/存储修改验证迁移、稳定身份、已保存组合隔离、损坏/未来版本保护、失败重试。
- UI 或布局修改验证横竖屏、普通/整个工作台全屏、侧栏末尾加号、主次交换；涉及存储时验证退出重入和进程重启。
- 所有 ADB 命令必须指定序列号（设备清单与安装要点见 [docs/rules/devices.md](docs/rules/devices.md)）；实机操作前重新快照用户当前状态，结束后恢复并移除临时测试应用；不得操作账号、同意首次使用协议或改第三方数据；交付说明区分已实现、仅模型支持与尚待验证。

## Git 分支、公开仓脱敏与提交约定

- 本仓库远端 `origin` 直接指向公开 GitHub 仓库（`businiaoyo/paperfly-stage`）：正式版本从 `main` 发布，日常开发合入 `dev`，1.x 留存历史标签，原 2.0 集成分支仅保留历史，保持随时可编译通过、工作区干净且**全量满足公开仓脱敏要求**。
- **公开仓脱敏红线（严禁触碰）**：禁止将真实设备序列号、内网私网 IP（如 RFC 1918 地址）、个人本机绝对路径（如 `/Users/...`）、SSH 私钥/主机公钥、NAS 同步脚本、发布凭据或未脱敏设备现场/截图提交进 Git；个人设备清单、本机防泄露词库及私密配置统一放在 `.local/` 与 `.env.deploy.local`（已被 `.gitignore` 忽略）。每次运行 `python3 scripts/check-architecture.py` 会自动执行 `scripts/public_hygiene.py` 防泄露检查。
- 具体开发任务优先在独立分支与独立 worktree 中进行（基于 `dev` 切出），按任务类型命名前缀：`fix/<主题>`（Bug 修复）、`feat/<主题>`（功能新增）、`refactor/<主题>`（架构优化）。架构优化严禁与 Bug 修复或新功能混在同一分支。
- 开工前先检查 `git status`。若当前位于 `dev` 且工作区不干净，禁止直接叠加新改动，先提醒用户处理或切出独立 worktree。
- 代码改动在通过 `python3 scripts/check-architecture.py`（含公开仓防泄露检查）、`:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:lintDebug`（以及必要实机验证与独立审阅）后，由 Agent **主动完成本地 commit**（仅暂存本任务涉及的文件，禁止 `git add -A` 混入无关改动）。
- **合入 `dev` 后自动推送开发分支**：当特性/修复分支验收通过并成功合入本地 `dev`（且 `dev` 已通过上述全部自动检查及 `python3 scripts/public_hygiene.py --rev-range origin/dev..dev` 历史审计）后，由 Agent **自动执行快进推送 `git push origin dev`**（仅推送源码分支，不打包、不打 tag、不创建 Release，严禁 `--force`；若因另一台设备已有新提交导致非快进拒绝，停止推送并提示用户先 `git pull --rebase` 处理分歧）。未合入 `dev` 的特性分支，除非用户明确要求，不自动推送。
- 独立分支的临时验证记录与流水证据留存在 `.runtime/`（不进 git）；需要保留的公开说明写明脱敏后的型号/系统与验证结论，避免多分支并行修改 `docs/agent-handoff.md` 顶部导致合并冲突，`agent-handoff.md` 摘要在合入 `dev` 时统一补齐。

## 官方 Android 包与本地发布环境

- 用户要求发布正式版时，先按 [公开渠道发布说明](docs/github-update.md) 核对版本与签名，再从干净的 `main` 执行 `python3 scripts/build_official.py package`。只上传该次校验通过的产物。普通 `assembleDebug`、候选包和 NAS 构建不得直接作为公开正式包上传。
- 同一 Git 仓库的各工作区使用 `check` 预检或 `candidate` 联调，自动从主工作区读取本机发布配置。若缺失配置、签名不符或成品渠道有误，先修正本机环境，不得用新密钥、空地址或其他渠道绕过。不要提交配置、打印管理凭据或复制密钥到工作区。打包本身不执行上传。

## 独立代码审阅

- 改代码后须先按 `.agents/skills/cross-model-review/SKILL.md` 委派独立的只读审阅任务，默认使用 Codex Astra（`gpt-6.3-astra`，`medium`），执笔方也是 Astra 时同样执行。仅在用户明确指定时更换审阅模型。
- 执笔方独立核实意见，修正并复验后再提交交付。审阅子任务、纯文档注释或用户明确跳过审阅的情况除外。
