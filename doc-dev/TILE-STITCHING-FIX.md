# 002 地图拼接错乱修复（TMX flipY / TmxMapLoader）

**状态：已修复并逐像素验证（探针渲染 vs Slick 参照渲染：0/5600 tile 差异）**
**日期：2026-11-29**
**涉及文件：`core/src/main/java/pl/isangeles/senlin/engine/TiledMap.java`**

## 用户症状

> "sprit 精灵图拼接的树以及建筑，屋子，全都是乱的，不成正常形状。"

缩放地图后（或正常游玩中），TMX 地图上的多行结构（帐篷、房屋、泥土地块）
碎裂成互不相连的水平条带，树木出现在错误的位置。

## 根因：libGDX TmxMapLoader 默认 flipY=true，把整层"垂直镜像"存储

`TmxMapLoader` 继承的 `BaseTmxMapLoader.loadLayer()`（libGDX 1.13.1 源码，第 235 行）：

```java
layer.setCell(x, flipY ? height - 1 - y : y, cell);
```

`flipY` 默认为 **true**（`BaseTmxMapLoader.Parameters.flipY = true`），目的是配合
libGDX 自带的 `OrthogonalTiledMapRenderer`（y 向上世界）。即 TMX 文件的第 r 行
被存到 layer 的第 `height-1-r` 行。

而迁移版 `engine.TiledMap.render()` 沿用 Slick2D 语义（y=0 是地图**顶部**行、
逐行向下画），等于把整张地图**上下镜像**后再绘制：

- 单块草地/噪点纹理看不出来；
- 多行拼接的帐篷/房屋被炸开成水平条带（每一行被镜像到远处的另一行）；
- 树木群整棵上下颠倒并被移到镜像行；
- **碰撞检测 `getTileId(x, y, layer)` 同样读错行**（水/障碍格位置全部错误）。

迁移版构造函数里对每个 tile region 做的 `region.flip(false, true)`（为 y 向下
相机保持贴图正立）与此**无关**，它是正确的、必须保留的（见
`FLIP-COORDINATE-SYSTEM.md`）。

### 证据

1. 层转储（MapProbe）：TMX 第 0 行的 tileId=703（帐篷块顶行）在修复前出现在
   layer 的 y=69 行；`getCell(40,0)` 为空。
2. 修复前的探针渲染底部出现**上下颠倒的树**、帐篷碎片条带。
3. 用 Python 按 Slick 语义（图片宽度推导网格、TMX 行序、无层翻转）写的参照
   渲染器（`scripts/render_tmx_reference.py`）与修复后探针
   （`lwjgl3/.../MapProbe.java`）逐 tile 对比：**0 / 5600 差异**。

## 修复

```java
TmxMapLoader.Parameters params = new TmxMapLoader.Parameters();
params.flipY = false;   // 层按 TMX 行序（y 向下）存储，与 Slick 原版一致
this.map = new TmxMapLoader().load(mapFile.getAbsolutePath(), params);
```

同时保持：

- 构造函数中逐 tile region 的 `flip(false, true)`（y 向下相机所需的贴图翻转）；
- `setFilter(Nearest, Nearest)`（像素风抗模糊）。

## 附带收益

- 碰撞层（layer 2-6 的 `getTileId`）恢复与原版完全一致；
- 对象层坐标（`flipY` 同时影响 object 的 y）恢复 TMX 顺序。

## 验证方法（可复现）

```bash
# 1. 参照渲染（Slick 语义）
python3 scripts/render_tmx_reference.py \
  assets/modules/arena/chapters/prologue/area/maps/arenaForest01.tmx /tmp/map-ref.png

# 2. 迁移渲染路径探针（cwd 必须是 assets/）
java -cp <game classpath> pl.isangeles.senlin.engine.MapProbe \
  modules/arena/chapters/prologue/area/maps/arenaForest01.tmx /tmp/map-probe.png

# 3. 逐 tile 对比 → 预期 0 差异
```

注意：探针的窗口尺寸必须与相机视口完全一致（探针已内置 TMX 头解析），
否则地图被缩放采样，所有像素对比失真（排查过程中曾因此误判 region 计算错误）。

## 证据截图

- `evidence/002-map-probe-before.png`（修复前：帐篷碎裂、树倒置）
- `evidence/002-map-ref-slick.png`（参照：Slick 语义正确渲染）
- `evidence/002-map-probe-fixed.png`（修复后：与参照 0/5600 差异）
- `evidence/002-gameworld-zoomout-fixed.png`（游戏内实拍：缩放后整图正常）
