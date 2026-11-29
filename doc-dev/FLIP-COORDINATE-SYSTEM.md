# flip 疑问解答：TextureLoader 为什么要翻转、能不能不翻转

**日期：2026-11-29**
**结论先行：flip 必须保留；本轮四个问题的根因都不是它。**

## 1. 为什么要有 flip

本引擎刻意保持 Slick2D 的坐标语义：**y=0 在屏幕顶部，y 向下增长**
（所有游戏逻辑——鼠标输入、tile 行号、NPC 位置、存档——都按此语义写）。

libGDX 的 `SpriteBatch` 默认面向 **y 向上** 世界。同一张贴图直接画在
"y 向下相机"下会上下颠倒。`TextureLoader.flip(region)` 在加载时对每个
region 做一次 `flip(false, true)`（交换 v/v2），把贴图内容预先翻转，
使它在 y 向下相机下正立显示。

即：**相机翻转（y-down）+ 贴图翻转 = 画面正立**。两者必须成对出现。

## 2. 会不会把精灵图弄成奇形怪状？会不会影响缩放/点击？——不会

本轮实测结论（全部有探针/日志证据，见下）：

| 疑虑 | 结论 |
|------|------|
| 精灵图拼接错乱（问题002） | 与 flip **无关**。根因是 TmxMapLoader 默认 `flipY=true` 把**层**垂直镜像存储（见 `TILE-STITCHING-FIX.md`）。逐 tile 的 region flip 在修复后与 Slick 参照渲染逐像素一致（0/5600 差异） |
| 精灵表（SpriteSheet）切帧 | 引擎已按**图像空间**切片（`SpriteSheet.tileAt` 取 min(u,u2)/min(v,v2)），翻转不干扰帧定位；角色 880x360 表 11x4 帧切片经日志 UV 验证正确 |
| 缩放后可见范围（问题003） | 与 flip **无关**。根因：light 渲染窗口/迷雾范围未按 zoom 换算 + 帧缓冲不清屏（见 `ZOOM-AND-PICKING-FIX.md`） |
| 点击坐标偏移（问题004） | 与 flip **无关**。根因：`Global.worldX/Y` 未除以 zoom（见 `ZOOM-AND-PICKING-FIX.md`） |
| 头像颠倒（此前会话问题） | 根因是 vis-ui（scene2d）用 **y 向上** Stage 绘制引擎 region，双重翻转；已由 `Image.getScene2dRegion()` 还原，flip 本身不动 |

flip 的不变量只有一条：**每个 region 恰好翻转一次**。当前链路满足：

- 普通贴图：`TextureLoader.loadFile` 翻一次；
- TMX tile：`engine.TiledMap` 构造函数翻一次（flipY=false 后层内容即 TMX 行序）；
- 精灵表帧：从翻转过的整表 region 按图像空间切片后再翻一次（等效单次）；
- scene2d/vis-ui：`getScene2dRegion()` 复制并反转回 y 向上（引擎 region 不动）。

## 3. 不进行 flip 行不行？——技术上行，代价大、收益为零

替代方案是"标准 y 向上相机 + 不翻转贴图 + 在所有绘制边界反转 y"：

- `Painter` 每个绘制调用要做 `y' = worldHeight - y - height`；
- 相机跟随、`centerAt`、`MouseOverArea`、迷雾循环、FOW、点击换算、
  Slick 存档里的所有坐标全部要反；
- 与原版 Slick 的对位验证（坐标逐一对表）会被打破，回归风险高。

而 flip 方案把"翻转"限定在**贴图采样**这一层，游戏逻辑坐标与原版 1:1，
且本轮已用探针证明修复后渲染与 Slick 参照逐像素一致。因此维持现状。

## 4. 相关文件索引

- `engine/TextureLoader.java`——flip 定义与贴图加载（NEAREST 过滤）
- `engine/Image.java`——`getScene2dRegion()`（vis-ui 用 y 向上副本）
- `engine/SpriteSheet.java`——图像空间切片（flip 不变量说明）
- `engine/TiledMap.java`——TMX 层 flipY=false + tile region flip
- `TILE-STITCHING-FIX.md`——问题002 根因与证据
- `ZOOM-AND-PICKING-FIX.md`——问题003/004 根因与证据
