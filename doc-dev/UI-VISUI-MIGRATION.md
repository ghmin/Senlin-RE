# UI 改造：vis-ui 布局化界面 + 全局字体大小配置

> 日期：2026-11-29　分支：main　对应仓库补丁：`senlin-visui-ui.patch`
>
> 任务来源：菜单类型 / 配置形式的界面普遍排版错乱（文字不对齐、不垂直居中、
> 字号过小且无法配置）；新增界面需要手写坐标计算，维护成本过高。

---

## 1. 排查结论：旧界面的布局方式（回答"是不是都是这种模式"）

**是的，全部菜单/表单界面都是手写坐标 + update() 轮询模式**，逐界面勘察结果：

| 界面（StateBasedGame 状态） | 旧布局方式 | 点击处理 |
| --- | --- | --- |
| MainMenu (0) | `buttNewGame.draw(0,500); buttLoadGame.draw(0,650); buttOptions.draw(0,800); buttExit.draw(0,950)` 硬编码 y | `mouseReleased()` 里逐个 `isMouseOver()` + boolean 标志位 → `update()` 里 enterState |
| NewGameMenu (1) | `strS.draw(barX + (barW + gap) * N, barY)` 手动算 5 个横条；头像/按钮全部手算偏移（约 30 行坐标代码） | 同上；按钮激活状态在 `update()` 每帧检查 |
| SettingsMenu (3) | `colL/colR/topY/rowH` 手算两列 7 行 | 同上 + Message 弹窗轮询 `isOpenReq()` |
| LoadMenu (7) | 固定 10 个 SaveSlot + 手动 `((slotH + 10) * row)` 定位 + up/down 翻页按钮 | 同上 |

结论：新增一个菜单项需要 ① 手算坐标 ② mouseReleased 里加 isMouseOver ③ update 里加标志位——三处缺一不可，这正是排版问题频发、加界面困难的根因。

## 2. 需要改造的界面清单（全部/部分）

### 本次已改造为 vis-ui 表单布局（4 个）

1. **MainMenu** — 4 个菜单按钮改为 VisTable 垂直列（自动间距/对齐/垂直居中）
2. **NewGameMenu（新建游戏）** — 整表单：角色名 VisTextField、5 个属性 [− 值 +] 列、
   性别 VisSelectBox、剩余属性点标签、头像 + 翻页按钮、返回/开始按钮
3. **SettingsMenu（游戏设置）** — 双列表单：分辨率/语言/战争迷雾/地图渲染/模块
   （VisSelectBox）+ 音效/音乐/字体大小（VisSlider，字体大小为新增设置项）
4. **LoadMenu（读取游戏）** — VisScrollPane 滚动存档列表（替代固定 10 槽 + 上下翻页）

### 后续候选（phase 2，游戏内 HUD，本次仅受益于全局字体缩放）

游戏内窗口（gui/tools/）依然是手绘 InterfaceObject 体系，按"表单化价值"排序：

| 组件 | 价值 | 说明 |
| --- | --- | --- |
| InventoryMenu 物品栏 | 高 | 网格+拖拽，最复杂的手绘窗口 |
| CharacterWindow 角色 | 高 | 属性列表表单 |
| SkillsMenu/JournalMenu/CraftingMenu | 高 | 列表+详情布局 |
| TradeWindow/LootWindow | 中 | 双栏列表 |
| SaveGameWindow/LoadGameWindow | 中 | 表单+列表 |
| DialogBox/Console/ReadWindow | 中 | 文本框类 |
| BottomBar/CharacterFrame/TargetFrame | 低 | 固定 HUD，手绘可接受 |
| LoadingScreen/ReloadScreen/ChapterLoadingScreen | 低 | 进度条，无表单 |

> HUD 改造涉及 MouseOverArea/Global 相机坐标联动，工程量大，建议单独立项。

## 3. 技术方案

### 3.1 vis-ui 集成（`gui/visui/VisUi.java`，新增）

- 依赖：`com.kotcrab.vis:vis-ui:1.5.5`（build.gradle，core 模块 `api`）
- 皮肤：vis-ui 默认 atlas（jar 内 `com/kotcrab/vis/ui/skin/x1/uiskin.atlas`）
  + **gdx-freetype 现场生成的 CJK 字体**（NotoSansSC-Regular.ttf，回退 SIMSUN），
  皮肤 json 使用去字体段的 `assets/visui/uiskin-cjk.json`（字体由代码注入，
  尺寸 = `Settings.getUiFontSize()`）
- Stage：单个共享 `Stage(StretchViewport(1600,900))`，与游戏相机同分辨率
- 输入：`InputMultiplexer(visStage, gameInput)` —— vis-ui 控件优先吃事件，
  未命中的点击落回原 GameInput 监听链（游戏世界不受影响）
- 生命周期：`BasicGameState.show()/hide()` 挂载/卸载各状态的根 Table；
  `BasicGameState.render(delta)` 在 painter 收尾后调用 `VisUi.renderFrame(delta)`

### 3.2 全局字体大小配置（新设置项 uiFontSize）

- `Settings.getUiFontSize()`（12–28，默认 16），存 game.conf `uiFontSize:16;`
- vis-ui 皮肤字体直接用该尺寸生成（重启后生效，与分辨率同策略）
- **旧控件 35 处硬编码 `deriveFont(9~18f)` 全部乘 `Settings.getUiFontScale()`
  （= uiFontSize/12）**——所有界面（含游戏 HUD、对话框、物品栏）等比例放大
- 主 UI 字体改用 NotoSansSC（assets/font/ 新增），宋体在 12px 的"发虚难认"
  问题一并解决；GBase.load() 保留 SIMSUN 回退
- 设置界面新增"字体大小"滑杆（12–28 px），设置界面可直接调整

### 3.3 点击事件模式（回答"点击事件都是在 render/update 里判断？"）

- 旧模式确认属实：`mouseReleased → isMouseOver → boolean 标志位 → update() 执行`
- 新模式：控件直接挂 `ChangeListener`（见 `gui/visui/UiAction.java`），
  `button.addListener(new UiAction(() -> game.enterState(1)))`——不再需要
  标志位与 update 轮询。状态切换现在在监听器内直接调用（libGDX 支持输入
  事件中切换 Screen，与 Slick2D 的限制不同）

## 4. 顺带修复的真实 bug（实测发现）

1. **状态 ID 冲突**：LoadMenu 与 LoadingScreen 同用 ID 4。开局一次后
   `enterState(4)` 命中过期的 LoadingScreen（最近注册者胜出），
   "读取游戏"按钮直接进游戏世界。→ LoadMenu 改为 ID 7。
2. **设置返回语言丢失**：语言下拉显示"中文"，applySettings 却把显示名
   "中文"存进 langId（迷雾/地图渲染同理）→ 引入 显示名→id 映射表修复。
3. **Toolkit.getDefaultToolkit().sync()**（GameWorld）：Slick2D 时代 X11 刷新
   hack，LWJGL3 下多余，且 Linux 无 libXtst 时必崩 → 移除。
4. **FogOfWar 未使用的 AWT BufferedImage 字段**：类初始化即加载 awt 原生库，
   同样在 Linux 无 libXtst 时崩溃 → 移除。

## 5. 实测证据（Xvfb + llvmpipe + autopilot 真实输入链注入）

`-Ddiag.autopilot=true` 自动执行：主菜单 →(真实点击)新游戏 → 填表 → 开始 →
游戏世界 → 返回主菜单 → 设置 → 返回 → 读取游戏 → 返回，每步帧缓冲截图
（`doc-dev/evidence/`）：

| 证据 | 结论 |
| --- | --- |
| `visui-10-mainmenu.png` | 4 按钮等距对齐、中文 16px 清晰 |
| `visui-11-newgame.png` | 属性行/性别/头像/按钮全部表单对齐 |
| `visui-23-settings.png` | 双列设置 + 字体大小滑杆（16px） |
| `visui-25-loadmenu.png` | 空存档提示 + Back/Load 禁用态正确 |
| `visui-24/26-mainmenu-after-back.png` | **返回后无变暗**（多轮往返验证） |
| `visui-27-gameworld.png` | 世界清晰（见 GAMEWORLD-BLUR-FIX.md） |

## 6. 迁移使用说明

- 新界面模板：状态里 `private VisTable menuRoot;` → init 中 `buildForm()`
  构建 Table → override `visUiRoot()` 返回它；控件回调一律 `new UiAction(...)`
- 诊断工具：`VisUi.register("名称", widget)` 注册后，autopilot 可按名点击
  （坐标由 widget bounds 自动计算，不依赖手写像素位置）
