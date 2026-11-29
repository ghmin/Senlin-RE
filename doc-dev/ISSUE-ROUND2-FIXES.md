# 问题排查与修复报告（第二轮）：头像颠倒 / 地图单位不渲染 / 雨效异常 / 游戏内窗口 vis-ui 化

> 日期：2026-11-29　分支：main　对应补丁：`senlin-issue-round2-fixes.patch`
>
> 任务来源（用户原话摘要）：
> 1. "在进入游戏【新建游戏】，选择人物时候，人物头像为什么颠倒的？"
> 2. "在正式游戏界面中，为什么还是那么模糊……原版的截图中是会显示建筑物……现在都没有人物显示。我需要你排查地图上面的单位显示具体逻辑……将原因写入开发文档中。"
> 3. "请看其他截图，我需要你尽可能将界面中的弹窗以及表单都用 vis-ui【只要是符合条件的话】进行重置。"
> 4. "我认为这张地图上面是有下雨的动画的，因为我听到有雨声的背景音——但是你排查一下为什么下雨的动画会这么别扭，甚至都看不出是下雨？"
>
> 排查方法：沿用既定"实测优先"方法论——Xvfb + Mesa llvmpipe 沙盒真实运行游戏，
> autopilot 全流程驱动（主菜单 → 新建游戏 → 游戏世界 → 开菜单/任务/等待窗口 → 设置/读档），
> `Diag` 帧缓冲截图 + 渲染探针（region/UV/坐标插桩）取证。

---

## 1. 头像颠倒（新建游戏）

### 1.1 根因（代码级证实 + 实测复现）

引擎所有纹理在 `TextureLoader.loadFile()` 里都做了 **flipY**（`region.flip(false, true)`），
因为游戏 Painter 用 **y-down 相机**（`setToOrtho(true, 1600, 900)`，模拟 Slick2D 坐标系）。

而 vis-ui（scene2d Stage）用的是 libGDX 标准 **y-up 相机**。同一个预翻转的 region 交给
scene2d 控件（`TextureRegionDrawable` → `VisImage`）绘制时，y-up 相机把翻转再"翻回去"，
结果就是**上下颠倒**。

```
TextureLoader.loadFile()        → region v/v2 交换（为 y-down Painter 准备）
NewGameMenu.buildForm()
  └ new VisImage(new TextureRegionDrawable(portrait.getRegion()))   ← 颠倒入口
VisUi 渲染（scene2d, y-up 相机） → 翻转被"还原" → 头像上下颠倒
```

沙盒实测（`evidence/senlin-shot-11-newgame-visui.png`）复现了颠倒的头像；
修复后（`evidence/senlin-shot-11-fixed-newgame-visui.png`）头像正立。

### 1.2 修复

`engine/Image.java` 新增 **`getScene2dRegion()`**：返回一份 v/v2 换回的副本
（`flip` 是对合运算，副本上再翻一次即恢复 y-up 正向），引擎自身 region 不受影响。

`states/NewGameMenu.java` 两处 `TextureRegionDrawable(... getRegion())` 改为
`getScene2dRegion()`。

> 规约：今后任何引擎 Image 交给 scene2d/vis-ui 控件显示，一律用 `getScene2dRegion()`；
> 交给 Painter 绘制，用 `getRegion()`。

---

## 2. 地图单位不渲染（NPC / 玩家 / 怪物全部隐形）

### 2.1 渲染逻辑梳理（回答"排查整个渲染逻辑"）

与原版 Isangeles/Senlin 逐行核对过（原版 `GameWorld.render()`：translate/scale → 地图 →
指示点 → objects（`isNearby` 才画）→ exits → npcs（`isNearby` 才画）→ player → FOW →
resetTransform → day/ui）——RE 版结构完全一致：

| 层 | 内容 | 数据来源 | 当前状态 |
| --- | --- | --- | --- |
| 1. 地形/树木/农田 | TMX 瓦片层（含 flora/camp/ruins 等 tileset） | `area*.tmx` | ✅ 正常（Nearest 过滤后清晰锐利） |
| 2. 点击指示 | 目的地/目标点 | `ui.drawPointners()` | ✅ |
| 3. 静态对象 | 篝火/宝箱/草药/门牌等 | `area.getObjects()`（scenario XML `<objects>`） | ✅ 逻辑正常，受 400px `isNearby` 距离裁剪（**与原版一致**，走近才画；实测 census：对象 7 个，400px 内 0 个属正常距离） |
| 4. 区域出口 | signPost 等 | `area.getExits()` | ✅ 同上 |
| 5. NPC/怪物/玩家 | 精灵动画人形 | `npc.base` + scenario `<npcs>` + spawn 区 | ❌ **全部隐形（本轮修复）** |
| 6. 战争迷雾 | fow 瓦片 | `fogOfWar` 设置 | ✅ |
| 7. 天气/时段遮罩 | 雨/夜 | `day.draw()` | ⚠ 顺序问题（见 §4） |
| 8. HUD | 头像框/快捷栏/日志 | `ui.draw(g)` | ✅ |

建筑/农舍（house01.tmx、inn01.tmx 等）是**子区域地图**，通过出口进入——与原版一致。

### 2.2 隐形根因：SpriteSheet 切片 UV 越界（证据链完整）

实测探针输出（修复前）：

```
[DIAG] avatar.torso.han01 region | pos=(0.0,630.0) size=80.0x90.0   ← 纹理只有 360 高，regionY=630 越界！
[DIAG] avatar.torso.han01 uv=[u=0.0 v=1.75 u2=0.0909 v2=1.5] flipY=true
[DIAG] gameworld | objects=7 npcs=14 exits=3 ... nearby(drawn) npcs=4  ← NPC 加载/距离判定全部正常
```

推理链：

1. `TextureLoader.flip()` 在加载时把 sheet region 翻转：`v=1.0, v2=0.0`；
2. libGDX 1.13.1 `TextureRegion.getRegionY()` 实现 = `round(v * texHeight)` ——
   对翻转 region 返回的是**图像空间底边**（=360），不是顶边 0；
3. `SpriteSheet.tileAt()` 用 `sheet.getRegionY() + row*90` 做切片 y → 每帧都从
   **纹理外**（360..720 / 纹理高 360）切 → 切片 region `v=1.5~1.75`，全部 > 1.0；
4. 纹理 wrap 默认 `CLAMP_TO_EDGE` → 采样钳制到纹理**最底一行 texel**
   （精灵表底边缘透明填充）→ **画出来的是完全透明的像素**；
5. 而角色名（`ttf.drawString`）不走 sprite，所以"只有名字没有人"。

列方向 u 没被 flip 影响（`getRegionX()=round(u*W)=0`），所以 x 正常、y 全崩。

顺带说明：为什么部分对象（树木）看得见——树木是 TMX 瓦片层，不走 SpriteSheet；
受影响的只有所有走 SpriteSheet 切帧的东西：角色/怪物/玩家/特效动画（SimpleAnim）。

### 2.3 修复

`engine/SpriteSheet.tileAt()` 改为在**图像空间**切片（对 flip 不变量）：

```java
int sheetX = Math.round(Math.min(sheet.getU(), sheet.getU2()) * tex.getWidth());
int sheetY = Math.round(Math.min(sheet.getV(), sheet.getV2()) * tex.getHeight());
TextureRegion region = new TextureRegion(tex, sheetX + x*tileWidth, sheetY + y*tileHeight, tileWidth, tileHeight);
return new Image(TextureLoader.flip(region));   // 引擎规范：flipY 一次，y-down painter 正立
```

修复后探针：`uv=[u=0.0 v=0.75 u2=0.0909 v2=0.5]`（图像空间第 2 行 = idleDown 帧，正确）。
实测截图 `evidence/senlin-shot-21-fixed-gameworld.png`：玩家与全部附近 NPC 正常显示。

### 2.4 "还是那么模糊"的残余来源（非 bug 项，说明+建议）

- 单位全部隐形时画面空洞诡异 + 雾 tiles 灰蒙蒙，是"模糊感"的主要错觉来源（修复单位后正常）；
- 夜间时段有 45% 黑色全屏遮罩（`graphic/day/night.png`，原版素材如此）；
- 滚轮缩放（0.5~1.5 步进 0.1）：**非整数倍缩小**下 Nearest 采样会产生颗粒/闪动感，
  Linear 则发虚——像素艺术缩放的固有现象。建议 100% 缩放（zoom=1.0）游玩，
  或后续为瓦片纹理生成 mipmap（`MipMapLinearNearest`）改善缩小画质（列为后续项）；
- 实测 1600x900、zoom=1.0 下树木/草地 1:1 裁剪是锐利的（`evidence/crop-tree-fixed.png`）。

---

## 3. 雨效"看不出是下雨"

### 3.1 排查结论（三个因素叠加）

1. **绘制顺序**：`Day.draw()` 先画雨、再画夜幕（45% 黑全屏遮罩）——
   半透明雨丝（素材平均 alpha≈30%）被夜幕再压一层，夜间几乎不可见；
   而且雨只在地图外的黑色虚空带里能被辨认出来（亮草地上对比不足），
   这正是"地图上面有一条别扭的东西、但看不出是雨"的观感。
2. **帧率**：雨动画 4 帧循环，原素材每帧 300ms → **3.3 FPS 幻灯片式闪烁**。
3. **覆盖范围**：雨帧素材 1920x1080，按原始尺寸画在 (0,0)；若窗口 > 1920x1080
   （全屏 2560x1440 等）雨不会铺满屏幕。

### 3.2 修复

| 文件 | 修改 |
| --- | --- |
| `core/day/Day.java` | 绘制顺序：先时段遮罩，**后天气**——雨在夜幕之上保持清晰 |
| `core/day/Weather.java` | 帧时长 300ms → **120ms**（8 FPS，连贯雨丝）；绘制尺寸改为铺满当前窗口分辨率 |

实测：`day.setWeather(RAIN)` 强制下雨后截屏（`evidence/senlin-shot-28-fixed-rain.png`），
雨丝铺满全屏；像素差分显示草地区域 19% 像素被雨丝覆盖（平均亮度差 114，明显可辨）。

---

## 4. 游戏内弹窗/表单 vis-ui 化（阶段一：窗口层 + 3 个试点）

### 4.1 改造清单（全部/部分需要 vis-ui 的游戏内窗口）

| 窗口 | 现状 | 价值 | 本轮 |
| --- | --- | --- | --- |
| InGameMenu 游戏菜单(ESC) | 手绘 5 按钮 + Warning 弹窗轮询 | 高（高频弹窗，纯表单） | ✅ 已迁移 |
| JournalMenu 任务日志 | ScrollableList + TextBlock 手绘 | 高（用户截图中的"任务"窗口） | ✅ 已迁移 |
| WaitWindow 等待/休息 | 手绘 [- h:m +] 表单 | 高（纯表单） | ✅ 已迁移 |
| SaveGameWindow/LoadGameWindow | 手绘存档槽列表 + 文本框 | 高 | 下轮 |
| InventoryMenu 物品栏 | 网格+拖拽，最复杂 | 高 | 下轮（需拖拽方案） |
| CraftingMenu 制造 | 配方列表+材料 | 中 | 下轮 |
| SkillsMenu/CharacterWindow | 技能/属性面板 | 中 | 下轮 |
| DialogBox 对话 | 分支对话树 | 中 | 下轮 |
| LootWindow/TradeWindow/TrainingWindow/ReadWindow/MapWindow | 各类窗口 | 中 | 下轮 |
| BottomBar 快捷栏/CastBar/CharacterFrame 等 HUD | 常驻部件 | 低（暂保持手绘） | 后续 |

### 4.2 新增基础设施

`gui/visui/GameWindows.java` —— 游戏世界 vis-ui 窗口层：

- `GameWorld.visUiRoot()` 返回该层根表 → 挂到共享 Stage；
- 窗口通过 `GameWindows.show/hide` 挂到 Stage（直接子节点，`centerWindow()` 居中有效）；
- 透明全屏 **BLOCKER**：有窗口打开时吞掉窗口外的点击（替代旧 `isMouseOver()` 锁，
  地图不再"透过"弹窗收到点击）；
- 状态切换（`setActiveRoot` → `stage.getRoot().clear()`）自动关掉所有游戏窗口。

### 4.3 三个试点窗口（对外契约不变）

| 类 | 外部契约（未变） | 内部实现 |
| --- | --- | --- |
| `InGameMenu` | open/close/isOpenReq/isResumeReq/isSaveReq/isLoadReq/isSettingsReq/isExitReq/isMouseOver | VisWindow + 5 个 VisTextButton + VisDialog 退出确认（替代 Warning 轮询） |
| `JournalMenu` | open/close/reset/isOpenReq/draw/update/isMouseOver | VisWindow + VisScrollPane 任务按钮列表 + 换行描述 VisLabel |
| `WaitWindow` | open(rest)/close/reset/isOpenReq/setFocus/update/isMouseOver | VisWindow + [- 值 +] 选择行 + 确认按钮 |

`draw(x, y)` 变为空实现（由 vis-ui Stage 统一渲染）；点击由 widget listener 处理，
`mouseReleased()` 轮询全部删除。BottomBar 的 ESC 开关、UserInterface 的 req 标志
全部保持原语义（菜单打开时游戏暂停 = 原版行为）。

### 4.4 实测证据

autopilot：ESC 打开菜单 → 截图（`senlin-shot-29-igmenu-visui.png`：居中、对齐、
按钮统一尺寸）→ 点击"Resume"（真实输入链）→ 菜单关闭（像素差分 57645 px）；
`31-journal-visui.png` / `32-waitwindow-visui.png`：任务与等待窗口均居中正常渲染。
全程 0 异常。

---

## 5. 修复文件清单

| 文件 | 修改 |
| --- | --- |
| `engine/SpriteSheet.java` | ★单位隐形修复：图像空间切片 |
| `engine/Image.java` | 新增 `getScene2dRegion()` |
| `states/NewGameMenu.java` | 头像 drawable 改用 scene2d region |
| `core/day/Day.java` | 时段遮罩在雨层之下 |
| `core/day/Weather.java` | 120ms/帧 + 铺满窗口 |
| `gui/visui/GameWindows.java` | **新增**：游戏世界 vis-ui 窗口层 |
| `gui/tools/InGameMenu.java` | vis-ui 重写（契约不变） |
| `gui/tools/JournalMenu.java` | vis-ui 重写（契约不变） |
| `gui/tools/WaitWindow.java` | vis-ui 重写（契约不变） |
| `gui/tools/UserInterface.java` | diag 钩子（autopilot 用） |
| `states/GameWorld.java` | visUiRoot() + diag 钩子 + 渲染探针 |
| `graphic/DynamicAvatar.java` | 诊断探针（Diag.ON 门控，每角色仅一次） |
| `SenlinGame.java` | autopilot 扩展：雨效/游戏内菜单/任务/等待窗口验证 |

## 6. 遗留与建议

1. 游戏内窗口剩余部分按 §4.1 顺序迁移（存/读档 → 物品栏 → 制造/技能/对话…）；
2. 瓦片 mipmap（改善滚轮缩小画质）列为后续优化项；
3. `getScene2dRegion()` 规约需在后续所有 vis-ui 迁移中遵守（否则颠倒问题会重现）；
4. 汉化（lang/chinese）与字号联动在前一轮已完成，本轮未改动。
