# Senlin Slick2D → LibGDX 迁移说明

本文档记录从 `ghmin/Senlin-RE`（Slick2D + LWJGL 2 + Gradle 4.8.1）迁移到
libGDX 1.13.1 + LWJGL 3 + Gradle 8.10.2 的完整技术方案、执行结果与注意事项。

## 1. 迁移范围概览

| 项 | 原项目 | 新项目 |
|---|---|---|
| 渲染框架 | Slick2D (2013, `org.newdawn.slick`) | libGDX 1.13.1 |
| 底层 | LWJGL 2.9.x（Java 8 封顶） | LWJGL 3.3.3（JDK 17/21 完全支持） |
| 构建 | Gradle 4.8.1, 单模块 fat-jar | Gradle 8.10.2, core/lwjgl3 双模块 |
| 字体 | AWT Font → TrueTypeFont | gdx-freetype → BitmapFont |
| TMX 地图 | slick.tiled.TiledMap | libGDX TmxMapLoader |
| 音频 | slick Sound/Music (openal+ibxm/jorbis) | gdx Sound/Music（mp3/ogg/wav） |
| natives/ | 手工分发 .dll/.so | 平台 jar 自动解包 natives |
| 源码规模 | 266 个 .java（133 个引用 slick） | 266 个 .java + 20 个 engine 类 |

**执行结果: core 模块 0 编译错误，lwjgl3 模块 0 编译错误。**
全仓库源码已无任何 `org.newdawn.slick` 引用。

## 2. 新目录结构

```
Senlin-GDX/
├── core/    游戏源码 + engine/ 桥接层（无后端依赖, 理论可接任何 libGDX 后端）
├── lwjgl3/  DesktopLauncher（窗口/分辨率/图标/全屏由 game.conf 读取）
└── assets/  data/(aData/gData/modules/lang...) + game.conf + icon.png
```

标准 LibGDX(gdx-liftoff)布局。原 `lib/`（12 个 jar）、`natives/`、`doc/`、
`screenshots/` 全部不再需要：依赖来自 Maven（阿里云镜像），natives 由
`gdx-platform:natives-desktop` 自动提供。

## 3. engine/ 桥接层 API 映射表

游戏代码的 Slick2D 调用面（实测统计）→ engine 实现（全部基于 libGDX）:

| Slick2D | 用量 | engine 类 | libGDX 实现 |
|---|---|---|---|
| Image | 28 文件/342 次 draw | `engine.Image` | TextureRegion（加载时预翻转 v 坐标适配 y-down 相机） |
| GameContainer | 108 | `engine.GameContainer` | 持有 GameInput+Painter 的上下文令牌 |
| SlickException | 128 | `engine.GameException` | Exception |
| Input / KEY_* | 41/35 | `engine.Keys` + `engine.GameInput` | InputProcessor + Input.Keys |
| MouseListener | 34 | `engine.MouseListener`（签名一致, 含 clickCount） | GameInput 统一分发 |
| TrueTypeFont | 30 | `engine.TextFont` | gdx-freetype BitmapFont（SIMSUN 全字符集, flip=true） |
| java.awt.Font | 35 处 deriveFont | `engine.GameFont` | 文件+尺寸描述符 |
| Graphics | 14 | `engine.Painter` | SpriteBatch + 矩阵变换（scale/translate/resetTransform/clear） |
| MouseOverArea | 10 | `engine.MouseOverArea` | 矩形命中测试 |
| StateBasedGame/BasicGameState | 9/8 | engine 同名类 | com.badlogic.gdx.Game/Screen |
| Sound/Music | 6/3 | engine 同名类 | gdx Sound/Music（流→临时文件→加载） |
| Animation/SpriteSheet | 3/2 | engine 同名类 | TextureRegion[] 逐帧 |
| tiled.TiledMap | 5 | `engine.TiledMap` | TmxMapLoader + 逐 tile 绘制（getTileId 碰撞层语义一致） |
| gui.TextField | 2 | `engine.TextField` | 自绘文本框（焦点/光标/回车回调） |
| imageout.ImageOut | 1 | `engine.Screenshot` | glReadPixels + PixmapIO (PNG) |
| Color | 6 | `engine.Color` | gdx Color + slick 风格 8bit 构造器 |

### 关键设计决策

1. **y-down 相机**: `camera.setToOrtho(true, W, H)` 完整保留 Slick 坐标语义，
   游戏内所有坐标/缩放（Coords.getScale 等）零改动。代价: 所有纹理加载时
   `region.flip(false, true)`（TextureLoader 统一处理, 含 TMX tileset）。
2. **立即模式自绘**: slick 的 `img.draw(x,y)` 是立即绘制；libGDX 必须
   batch.begin/end。Painter 提供"每帧单批次"管理: `beginFrame()` → 各对象
   draw() → `endFrame()`，Image.draw 内部转发到 `Painter.active()`。
3. **文本基线换算**: slick drawString(x,y) 的 y 是文字顶部；BitmapFont 的 y
   是基线。TextFont.drawString 内部加 `capHeight` 对齐。
4. **中文字体**: SIMSUN.ttf 由 FreeType 现场生成, 字符集 = 拉丁默认 +
   扫描 data/lang 与 data/modules 全部文本文件收集到的非 ASCII 字符（含中文）。
5. **状态机**: addState = 注册+初始化（slick 语义一致）；enterState(id) 后注册
   者优先（原游戏动态 addState(LoadingScreen/GameWorld) 的语义）; 事件只派发给
   当前活动状态（isAcceptingInput 判断当前 screen）。

## 4. 资源与 I/O

- `aData`（音频 ZIP）/`gData`（图形 ZIP）保持原样, 运行时 `ZipFile` 直接读取
  （相对路径, dev 运行目录=assets/, 分发包从程序根目录运行）。
- **AIF 格式**: libGDX 不支持 .aif。`firebCast.aif`/`spellHit.aif` 已转换为
  .ogg 并入 aData 包, 源码引用同步更新（ABase/EffectType）。
- `data/graphic/`（5.3MB 松散目录）确认无代码引用, 是历史残留，保留在
  assets 中未动（可安全删除以减包体）。
- game.conf/存档/截图: 写在工作目录（dev=assets/, 发行=程序目录）。

## 5. 构建与运行

```bash
./gradlew runDesktop             # 开发运行
./gradlew :lwjgl3:installDist    # 发行目录
./gradlew :lwjgl3:distZip        # 发行 zip
```

- Gradle 8.10.2（wrapper 自动下载）, 依赖走阿里云镜像 + Maven Central
- JDK: 编译目标 17, 在 17/21 上均可运行
- `runDesktop` 工作目录固定为 assets/, 保证 game.conf 读写与资源相对路径

## 6. 已知行为差异（有意为之或需首跑验证）

| # | 差异 | 说明 |
|---|---|---|
| 1 | Music 不支持变速 | slick Music.play(pitch, volume) 的 pitch 在 libGDX 无对应 API，音量生效、音调忽略（仅影响 AudioPlayer.play(pitch,...) 的 pitch 参数） |
| 2 | Sound.playing() 为近似值 | libGDX Sound 无"是否在播"查询，返回"曾播放且未 stop" |
| 3 | 截图格式 jpg→png | PixmapIO 仅支持 PNG；文件名含时间戳 |
| 4 | 鼠标坐标缩放 | 按窗口/设计分辨率比例换算；若窗口长宽比与 game.conf 不一致，UI 命中可能有少量偏差（原 ScalableGame 有 letterbox 逻辑） |
| 5 | 文字度量差异 | FreeType 与 AWT 度量存在 1-2px 级差异, UI 文本基线用 capHeight 对齐, 首跑如发现偏移可微调 TextFont.drawString |
| 6 | GWT/Android 未包含 | 游戏代码大量使用 ZipFile/File/相对路径 I/O，GWT 兼容需要额外重构；core 无后端依赖，未来可加 Android 模块 |
| 7 | 未做运行时验证 | 本迁移在无显示器的构建环境中完成，编译 0 错误 + API 逐点核对；**首次运行如遇问题，优先排查第 1-5 条** |

## 7. 建议的后续工作

1. `./gradlew runDesktop` 首跑冒烟: 主菜单 → 新游戏 → arena 模块 → 战斗/背包/地图/控制台/存档
2. 验证音频: BGM 播放（Playlist）、音效（含转换后的 spellHit/firebCast）
3. 验证 TMX 地图渲染与碰撞（getTileId 层 2-6）
4. 如需发布: `./gradlew :lwjgl3:distZip` 产出即分发包
5. 清理: assets/data/graphic 残留目录可删除（-5.3MB）
