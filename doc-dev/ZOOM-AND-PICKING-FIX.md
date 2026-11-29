# 003 + 004 缩放可见范围与鼠标点击坐标修复

**状态：已修复，实机数值+截图双验证**
**日期：2026-11-29**
**涉及文件：**
- `core/src/main/java/pl/isangeles/senlin/states/Global.java`
- `core/src/main/java/pl/isangeles/senlin/gui/tools/UserInterface.java`
- `core/src/main/java/pl/isangeles/senlin/states/GameWorld.java`（renderLightMap）
- `core/src/main/java/pl/isangeles/senlin/engine/Painter.java`（beginFrame 清屏）

## 用户症状

- 003："缩小放大整个地图的时候【鼠标滚轮】，只能看到一部分的地图？即使有迷雾，
  但也要看到迷雾遮住状态后的地图啊。"
- 004："鼠标点击了某个点作为人物移动位置，但是显示的点与点击的点位置有差距，
  并且人物移动到的位置并非我点击的位置。"
- （排查中新增发现）缩放后屏幕右缘出现一条"幽灵条带"：旧画面残留+密集竖线。

三者的共同点：**与 TextureLoader 的 flip 无关**，与缩放（zoom）和清屏有关。

## 世界坐标系与缩放的数学关系

渲染路径（`GameWorld.render`，与原版 Slick 完全一致）：

```java
g.translate(-camPos.x, -camPos.y);
g.scale(zoom, zoom);          // Painter: M = T(-cam) * S(zoom)
```

因此 世界点 p → 屏幕：`screen = (p - camPos) * zoom`，反解：

```
world = camPos + screen / zoom
```

原版 Slick 代码（`Global.worldX/worldY`）写的是 `world = camPos + screen`——
**只在 zoom=1.0 时成立**。原版同样存在此缺陷，只是原版 light 渲染窗口在
zoom≠1 时同样只覆盖固定 1600x900，点击目标多半落在已渲染窗口内、且缩放使用
频率低，所以未暴露。

## 修复 1：点击换算纳入 zoom（004）

`Global` 增加 `cameraZoom` 状态（`setCameraZoom/getCameraZoom`）：

```java
public static float worldX(float x) {
    return ((x / cameraZoom) + cameraPos[0]) - GameCursor.WIDTH;
}
public static float worldY(float y) {
    return ((y / cameraZoom) + cameraPos[1]) - GameCursor.HEIGHT;
}
```

同步点（两处，保证任何 zoom 变化后立刻生效）：
- `UserInterface.mouseWheelMoved()`——滚轮缩放后立即同步；
- `UserInterface.keyDown()`（每帧 update 调用）——兜底。

落点标记（DestinationPoint）与 `player.moveTo()` 使用同一换算，因此标记与
移动目标自动回到光标下（剩余恒定偏差 = GameCursor.WIDTH/HEIGHT 的准星偏移，
与原版语义一致）。

**实机数值验证**（autopilot 点击 screen=(1200,500)）：

| zoom | 修复前 codeWorldX | 正确值 | 修复后 codeWorldX | 正确值 |
|------|------------------|--------|------------------|--------|
| 0.5  | 2014（差 1250px）| 3214*  | 3214             | 3214*  |
| 1.0  | 2014（正确）     | 2014*  | 2014             | 2014*  |

\* 正确值 = camPos + screen/zoom - GameCursor.WIDTH(50)。修复后与正确值恒等，
仅保留原版固有的 50/40px 准星偏移。

## 修复 2：light 渲染窗口与迷雾范围纳入 zoom（003）

`GameWorld.renderLightMap`：

```java
float zoom = ui.getCamera().getZoom();
int fTileX = Math.floorDiv(camX, 32);
int fTileY = Math.floorDiv(camY, 32);
int drawX = fTileX * 32;          // 网格对齐：tile(fTile) 应画在世界 fTile*32
int drawY = fTileY * 32;
int tilesW = (int) Math.ceil(camSize.width  / zoom / 32f) + 1;
int tilesH = (int) Math.ceil(camSize.height / zoom / 32f) + 1;
map.render(drawX, drawY, fTileX, fTileY, tilesW, tilesH);
```

- 旧代码恒画 1600x900 世界窗口 → zoom<1 时屏幕右侧/下方全黑（"只能看到一部分"）；
- 同时修正了原实现"tile 块画在相机原点而非 fTile*32"的亚 32px 网格错位
  （相机坐标为负时错位可达数十像素）。

迷雾：`Global.getCameraEndPos()` 改为 `camPos + res/zoom`（可视世界矩形），
zoom 缩小后迷雾覆盖整个可见范围——正是用户要求的"看到迷雾遮住状态后的地图"。

滚轮缩放下限从 0.5 放宽到 **0.25**（`UserInterface.mouseWheelMoved`）：
arenaForest01 地图为 80x70 tile（2560x2240px），zoom 0.4 即可整图入屏，
0.25 为更大地图留余量。

## 修复 3：帧缓冲清屏（排查中发现的"幽灵条带"根因）

症状：缩放后屏幕右缘出现一条 64px 宽的旧画面（旧 zoom=1 的房子/树 + 上百帧
累积的雨痕）。

根因：**除三个加载屏外，没有任何代码清帧缓冲**。每个状态只重画自己覆盖的
像素；缩放后地图不再铺满屏幕，未被覆盖区域持续显示历史帧内容
（`Painter.clear()` 存在但无人调用）。Slick 原版在 zoom=1 时 light 窗口恰好
铺满窗口，残影被每帧覆盖，故原版未暴露。

修复：`Painter.beginFrame()` 统一执行 `glClear`（批处理尚未开启，安全；
加载屏自己的 clear 变为无害的重复）。

**验证**：autopilot 二分（跳过地图/迷雾/昼夜/UI/stage 各渲染层）确认条带在
清屏后于所有变体中消失（条带均值 130 → 0.9）。

## 证据

- `evidence/003-zoomout-before.png`（修复前：只有左上角一块地图，其余黑）
- `evidence/003-zoomout-after-fullmap.png`（修复后：整图+迷雾+无残影条带）
- `evidence/004-click-log.png`（autopilot 数值对照日志）
