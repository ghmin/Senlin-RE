# 游戏世界画面模糊修复（Nearest 过滤 + 字体可配置）

> 日期：2026-11-29　分支：main　对应补丁：`senlin-visui-ui.patch`（同一补丁）
>
> 任务来源："进入的游戏正式界面根本看不清楚了""为什么会有这种模糊的效果""文本也非常难以看清楚"。

## 1. 根因（三因叠加，均已代码级证实 + 实测对照）

### 1.1 纹理过滤：libGDX 默认 Linear vs Slick2D 默认 Nearest（主因）

- Slick2D `Image` 默认纹理过滤 = **GL_NEAREST**；迁移到 libGDX 后
  `new Texture(...)` 默认 = **GL_LINEAR**——每一次缩放绘制都会被双线性插值"抹糊"。
- 游戏内所有精灵都以 `GameObject.scale` 绘制。该 scale 按分辨率比例取值
  （`GameObject.setScale()`：min(res/1920, res/1080)，1600x900 → **0.8**），
  即每个精灵都在做一次 0.8 倍**非整数降采样**：Linear 下树木、角色、HUD
  图标全部糊成一片；Nearest 下是硬像素阶梯（Slick2D 时代原貌）。
- 修复：`TextureLoader.loadFile()` 与 `TiledMap` 构造器（TmxMapLoader 瓦片
  贴图）统一 `setFilter(Nearest, Nearest)`。

### 1.2 字体：SIMSUN 12px + 无法配置（可读性差因）

- 35 处 GUI 控件硬编码 `deriveFont(9~18f)`，主 UI 字体 SIMSUN（衬线宋体），
  12px 下笔画粘连、中文几乎不可读。
- 修复：见 `UI-VISUI-MIGRATION.md` §3.2——NotoSansSC + uiFontSize 全局缩放
  （默认 16，设置界面可调 12–28）。

### 1.3 迷雾遮罩放大暗区（视觉印象）

- `mapRenderType:light` + `fogOfWar:light` 下，玩家视野圈外由 0.8 倍缩放的
  fowTile 铺满 + 半透明黑罩，加上 Linear 模糊后整屏"灰蒙蒙"。过滤修复后
  遮罩边界同样变实。

## 2. 修复文件

| 文件 | 修改 |
| --- | --- |
| `engine/TextureLoader.java` | `loadFile()/load()` 设置 Nearest/Nearest |
| `engine/TiledMap.java` | TmxMapLoader 全部 tileset 纹理设 Nearest |
| `data/GBase.java` | mainUiFont → NotoSansSC-Regular.ttf（回退 SIMSUN） |
| `util/Settings.java` + `assets/font/NotoSansSC-Regular.ttf`（新增二进制） | uiFontSize 设置 + 全局字体缩放 |
| 28 个 GUI 控件文件 | `deriveFont(xf)` → `deriveFont(xf * Settings.getUiFontScale())` |

> 注意：`NotoSansSC-Regular.ttf` 是二进制文件，无法走 git patch ——
> 需将交付文件 `NotoSansSC-Regular.ttf` 手动放入 `assets/font/`
> （约 10MB，SIL OFL 开源协议，可随仓库分发）。

## 3. 实测证据

autopilot 帧缓冲截图（1600x900，Xvfb+llvmpipe）：

- `evidence/visui-27-gameworld.png`：修复后全景
- 局部 1:1 裁剪（见仓库外交付，未入库）：树木边缘呈硬像素阶梯、
  NPC 名"竞技场大师"、HUD 图标与"等级:1"均清晰

对照（用户截图）：树木/地面糊成一片、战斗日志文字无法辨认。

## 4. 遗留说明

- 世界精灵仍按 0.8 缩放绘制（Slick2D 原设计 parity）。Nearest 降采样会出现
  个别像素宽度不均（像素艺术的正常表现），如需"绝对整数缩放"需把设计基准
  从 1920x1080 改为随分辨率浮动——影响所有 UI 坐标，不建议现在做。
- 相机 zoom（滚轮）会引入非整数倍缩放，Nearest 下表现为像素阶梯更明显，
  属预期行为。
