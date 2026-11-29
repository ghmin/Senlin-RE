# Senlin 启动到渲染的完整流程 & 黑屏排查报告

> 本文档回答两个问题：
> 1. 从 `main()` 到第一帧画面，代码到底做了哪些事（按时间顺序，含每一步加载的资源）；
> 2. 2026-11-28 版本"窗口全黑 + 一个红点 + 反复报 ui.lang / effects.base"的根本原因与修复。

---

## 1. 启动到第一帧画面的完整流程

### 1.1 阶段 A：JVM 与窗口创建（lwjgl3 模块）

```
DesktopLauncher.main()                          ← lwjgl3/src/.../DesktopLauncher.java
 ├─ System.setOut(UTF-8)                        控制台输出转 UTF-8（Windows 中文乱码修复）
 ├─ Settings.getResolution()                    触发 Settings 类静态初始化（见 1.2）
 ├─ Lwjgl3ApplicationConfiguration
 │   ├─ setTitle("Senlin")
 │   ├─ setWindowIcon("icon.png")               相对运行工作目录（dev = assets/icon.png）
 │   └─ setWindowedMode(w,h) / setFullscreenMode(...)
 └─ new Lwjgl3Application(new SenlinGame(...), config)
     └─ 创建 GLFW 窗口 + OpenGL 上下文 → 此刻窗口已可见（黑色，因为还没画任何东西）
```

**关键点**：窗口创建成功 ≠ 游戏初始化成功。此刻画面就是纯黑，如果后续 `create()` 或首帧 `render()` 抛异常，窗口会一直保持黑色——这正是本次黑屏的形态。

### 1.2 阶段 B：Settings 静态初始化（最早发生的游戏逻辑）

`Settings` 类被 `DesktopLauncher` 第一次引用时执行 `static {}` 块：

- 逐项读 `game.conf`（`TConnector.getSetting` → `Fs.local("game.conf")`，即工作目录下的 game.conf）：
  language / resolution / effectsVol / musicVol / fogOfWar / mapRenderType / module / hwCursor / fullscreen
- **game.conf 缺失或某项缺失不会崩溃**：每一项都有 try-catch，缺省回退默认值
  （english / 1980x1080 / 1.0 / 1.0 / off / light / senlin / false / false）。
  缺失时仅在 stderr 打印 `settings_module_param_not_found`。

### 1.3 阶段 C：libGDX create() —— 引擎子系统构建

`Lwjgl3Application` 在 GL 上下文就绪后回调 `SenlinGame.create()`（实际逻辑在
`engine.StateBasedGame.create()`）：

```
StateBasedGame.create()
 ├─ Gdx.app.setLogLevel(3)                      打开 debug 日志
 ├─ Settings.getResolution()                    取设计分辨率（game.conf 的 resolution）
 ├─ OrthographicCamera.setToOrtho(true, W, H)   y 轴向下相机（完整保留 Slick2D 坐标语义）
 ├─ new SpriteBatch() + Painter(batch, camera)  绘制层（scale/translate/文本/清屏）
 ├─ new GameInput(...) + setInputProcessor      鼠标键盘统一分发（slick Input 替代）
 ├─ container = new GameContainer(input, painter)
 └─ initStatesList(container)
     ├─ addState(new MainMenu())     → 注册 + 立即调 MainMenu.init(container, game)
     ├─ addState(new NewGameMenu())  → 同上（初始化加载较重，见 1.4）
     ├─ addState(new SettingsMenu()) / addState(new LoadMenu())
     └─ enterState(0)                → setScreen(MainMenu)（主菜单成为当前屏）
```

### 1.4 阶段 D：各状态 init() —— 资源加载（黑屏的事发地）

`addState` 时每个状态立即 `init()`。**MainMenu.init() 依次做：**

| 步骤 | 调用 | 加载的资源（assets/ 下） | 失败时 |
|---|---|---|---|
| 1 | `GBase.load()` | graphic/ui/slot.png、slotB.png、field/infoWindowBG.png、field/textBg.png、field/cBgS.png、button/buttonS.png、buttonUp/Next/Down/Back.png、object/exit.png、icon/unknown.png（共 13 张 UI 贴图进缓存）+ font/SIMSUN.ttf | IOException |
| 2 | `ABase.load()` | 音效句柄 | IOException |
| 3 | `GameCursor`（若非 hwCursor） | 光标贴图 | IOException |
| 4 | `new Sprite(GConnector.getInput("field/mainMenuBg.png"))` | graphic/field/mainMenuBg.png | IOException |
| 5 | `new Sprite(... "field/logox3green.png")` | graphic/field/logox3green.png | IOException |
| 6 | 4× `new Button(...)` | graphic/button/menuButtonLongG.png ×4 + **TConnector.getText("menu", …) → lang/english/menu.lang** | IOException |
| 7 | `menuMusic.add/addAll("special")` | audio/music/special/playlist、audio/music/special/mainTheme.ogg 等 | IOException |
| 8 | 启动 BGM 线程 `menuMusic.play("mainTheme.ogg")` | — | 线程内 |

**历史上最关键的缺陷在这里**：整个 init 只有一个
`catch (IOException | FontFormatException e) { System.err.println(e.toString()); }`——
**任何一步失败都被吞掉**，`background / logo / buttNewGame…` 全部保持 null，
`initStatesList` 照常返回，`enterState(0)` 照常切换到 MainMenu。

### 1.5 阶段 E：每帧渲染循环

libGDX 每帧回调（经 `BasicGameState.render` 桥接）：

```
每帧:
 ├─ glClear(黑)                                  ← 清屏为黑色（默认 clearColor）
 ├─ state.update(delta)                          MainMenu：只处理按钮点击 flag
 └─ state.render(container, game, painter)
     ├─ background.drawFullScreen()              ← background == null ? NPE!
     ├─ logo.draw(0, 0, true)                    ← NPE
     ├─ 4× butt*.draw(...)                       ← NPE
     └─ 调试代码: 打印 4 个按钮的 X/Y/W/H 日志
```

LWJGL3 后端对 render() 抛出的异常的处理是：**打印堆栈 → 不退出 → 下一帧继续**。
于是形成"死循环黑屏"：每帧 glClear 涂黑 → render 第一行 NPE → 后面什么都不画 →
窗口永远黑色且程序不退出。

### 1.6 启动顺序总览图

```
main() ──► 窗口+GL(黑) ──► Settings(static) ──► create() ──► 4×state.init()
                                                                 │
        ┌────────────────────────────────────────────────────────┘
        │ init 里任何资源缺失 → 异常被吞 → 字段=null
        ▼
   enterState(0) ──► 每帧 render ──► background.drawFullScreen() ──► NPE
                          ▲                                        │
                          └────── libGDX 打印堆栈后继续下一帧 ◄────┘
                                    结果：永久黑屏
```

---

## 2. 黑屏根因排查（2026-11-28 版本）

### 2.1 现象

- 窗口 "Senlin" 正常出现，内容全黑，仅上部一个小红点；
- 控制台反复打印 `data\lang\english\ui.lang` 读取失败；
- `data\modules\arena\skills\effects.base (系统找不到指定的路径)`；
- `BUILD SUCCESSFUL in 5s`（构建本身成功）。

### 2.2 根因一：`.gitignore` 的 `data/` 规则误伤了源码包（最隐蔽）

旧 `.gitignore` 末尾的规则写的是 `data/`。gitignore 中**不带前导斜杠的目录规则
匹配任意层级**，因此它同时命中了：

| 被忽略的路径 | 后果 |
|---|---|
| `data/`（仓库根资源目录） | audio/、lang/、skills/ 等大部分资源从未提交进 git |
| `core/src/main/java/pl/isangeles/senlin/data/` | **GBase、ABase、SkillsBase、Scenario、全部 pattern 类等 37 个源码文件从未进 git！** |

实测验证（git add -n）：在 `.gitignore` 只有 `data/` 的仓库里，
`core/src/main/java/pl/isangeles/senlin/data/GBase.java` **不会被 git 跟踪**。

这解释了你观察到的一切：
- 你本地 F 盘是完整目录（含 data 包源码与旧资源），所以 `BUILD SUCCESSFUL`、游戏能启动；
- 而 GitHub 仓库、任何新 clone（以及推送到远端的内容）都缺这 37 个源码文件 +
  data/ 下大部分资源；两边一对比，就像"补丁把文件删了"。
- **不是补丁删除了文件，是 git 从一开始就没有跟踪它们。**

缺失清单（已全部恢复）：

```
core/src/main/java/pl/isangeles/senlin/data/            12 个（GBase/ABase/SkillsBase/ScenariosBase…）
core/src/main/java/pl/isangeles/senlin/data/area/        6 个（Area/Scenario/SpawnArea…）
core/src/main/java/pl/isangeles/senlin/data/load/        2 个（GameDataLoader/GameWorldLoader）
core/src/main/java/pl/isangeles/senlin/data/pattern/    13 个（AttackPattern/EffectPattern…）
core/src/main/java/pl/isangeles/senlin/data/save/        4 个（SaveEngine/SavedGame…）
core/src/main/java/pl/isangeles/senlin/core/out/CharacterOut.java
                                                       —— 共 38 个文件
```

### 2.3 根因二：代码仍按 `data/` 布局找资源（assets/data 并存期未完成迁移）

你在【002】里指出的问题完全成立：`new ZipFile("data/gData")`、
`new File("data/lang/english/ui.lang")` 这类**工作目录相对路径**：

- 开发期 runDesktop 工作目录 = assets/，于是实际读 `assets/data/...`——不存在；
- 打包发行后工作目录变了，路径又会失效；
- 既不跨平台也不跨打包形式。

而当时 assets/ 里资源是完整的（skills/、lang/、audio/ 都在），代码却在读
data/ → `TConnector.getText` 反复失败（ui.lang 报错）、`DConnector` 读模块失败
（effects.base 报错）→ `MainMenu.init` 的 GBase/Sprite/Button 全部加载失败 →
异常被吞 → 字段为 null → render NPE → 永久黑屏。

### 2.4 红点是什么

红点大概率是 `GameCursor`（自定义软件光标）或窗口系统光标——UI 贴图全部加载
失败时它是唯一"画上去"的东西；配合底部那条红色控制台溢出文字（IDE 窗口边缘），
与"只有光标在黑屏上移动"的体验一致。资源修复后主菜单背景/按钮/文字会正常出现，
红点现象自然消失。

### 2.5 修复内容（本次已全部完成）

| # | 修复 | 说明 |
|---|---|---|
| 1 | 恢复 38 个丢失源码文件 | data 包 37 个（取自迁移备份 Senlin-GDX，已是 libGDX 版）+ core/out/CharacterOut.java |
| 2 | `.gitignore`：`data/` → `/data/` | 只忽略仓库根的 data/，不再误伤 Java 包目录 |
| 3 | 全部资源路径迁移到 assets 布局 | Fs 统一解析：`Gdx.files.internal` → 安装布局回退 → 工作目录回退；Module/TConnector/DConnector/Settings/GConnector/gui×14/CharacterAvatar 共 20 个文件改造 |
| 4 | assets 补全 game.conf、icon.png | 窗口图标与设置文件在 dev 运行目录下可直接命中 |
| 5 | aif→ogg 收尾 | Playlist 过滤改为 ogg/mp3/wav；EffectType 已引用 .ogg（assets/audio/effects/ 内两个 ogg 已就位） |
| 6 | gradle wrapper 指回可公开获取的地址 | 原 `file:///E:/software/gradle-8.7-bin.zip` 换成腾讯云镜像 gradle-8.10.2 |

### 2.6 验证结果

- `./gradlew build`（JDK 21 + Gradle 8.10.2）：**core、lwjgl3 全部 0 error**；
- 资源冒烟检查（模拟 dev 运行工作目录 = assets/）：代码引用的全部 50+ 个关键路径
  （ui.lang、menu.lang、13 张 UI 贴图、SIMSUN.ttf、mainTheme.ogg、playlist、
  spellHit/firebCast.ogg、两个 module 的 mod.conf/skills/*.base/chapters/area/…）
  **全部存在，0 缺失**。

### 2.7 如果以后再遇黑屏：排查三板斧

1. **看 init 异常**：MainMenu.init 的 catch 现在只打印一行；可临时把
   `System.err.println(e.toString())` 改成 `e.printStackTrace()` 看完整堆栈；
2. **查工作目录**：dev 运行的工作目录必须是 `assets/`（runDesktop 已配置）。
   验证：启动日志 `Container is W:…` 前后应有 Gdx.files 解析成功的 debug 日志；
3. **跑资源冒烟**：按 2.6 的清单 `test -f <path>`（在 assets/ 目录下），
   缺哪个补哪个——黑屏 99% 是"资源路径或文件"问题，因为窗口都创建成功了。
