# 黑屏排查与修复报告（BLACKSCREEN-FIX）

日期：2026-11-29
状态：已修复，并经可视化实测验证（帧截图确认主菜单完整渲染）

---

## 1. 现象

- 游戏窗口正常打开，标题 `Senlin`，尺寸 1600x900，画面全黑；
- 控制台无任何异常堆栈，`BUILD SUCCESSFUL`，`[Container is] W:1600 H:900` 正常打印；
- 用户反驳"create() 异常被吞"的假设——反驳成立：日志证明初始化阶段无异常，
  render() 每帧都在正常执行，窗口存活。

## 2. 排查方法（可视化实测，非纯代码推理）

按用户要求，本轮采用"实测优先"：

1. 沙盒内部署 JDK 21 + Xvfb 虚拟显示 + Mesa llvmpipe 软件 OpenGL 4.5；
2. 真实运行 `DesktopLauncher`（与用户本地同一启动路径）；
3. 新增 `Diag` 诊断工具（`pl.isangeles.senlin.util.Diag`）：
   - 纹理完整性检查（null / 0 尺寸 / 未托管）；
   - UI 元素 visible / x / y / w / h 合法性检查（自动标记出屏与 0 尺寸）；
   - **投影矩阵审计**：把设计分辨率四角与中心点乘以实际使用的投影矩阵，
     验证是否映射回裁剪空间 [-1,1]；
   - **帧缓冲截图**（第 5 帧自动保存 PNG）：OpenGL 实际渲染出来的内容，
     与窗口合成器无关，是"画面里到底有没有东西"的金标准证据。

实测日志关键行（修复后）：

```
[DIAG] menu.background | tex 1920x1080 managed=true
[DIAG] menu.buttNewGame | tex 468x60 managed=true        （全部素材加载成功）
[DIAG] painter | design 1600x900 -> clip corners (-1.000,1.000)-(1.000,-1.000) center (0.000,0.000)
[DIAG] painter | projection OK: design space covers full window
[DIAG] >>> framebuffer snapshot saved: /tmp/senlin-diag-frame-5.png
```

帧截图显示：星空背景、SENLIN 龙 logo、New game / Load game / Settings / Exit
四个按钮全部正常渲染。

### 修复前后对照铁证（同一沙盒、同一启动路径、仅 Painter 差异）

| | 帧缓冲截图 | 结果 |
| --- | --- | --- |
| 修复前（bug 版） | `doc-dev/verified-blackscreen-before.png` | **100% 全黑**——全部 UI 内容被压缩成左下角约 2x2 像素的一点（截图中左下角微小白点即是），与用户看到的现象完全一致 |
| 修复后 | `doc-dev/verified-mainmenu-render.png` | 主菜单完整渲染：背景 + logo + 四个按钮 |

bug 版运行日志中同样没有任何异常——证明黑屏不需要"异常"也能发生，
投影矩阵错误就是沉默的。

## 3. 根因：投影矩阵被双重叠加（Painter 双重投影 bug）

`engine/Painter.java` 修复前的绘制链路：

```java
// ensureBatch() 修复前
batch.begin();
batch.setTransformMatrix(transform());   // transform() 返回 camera.combined * translate * scale
```

两个问题叠加：

1. **从未调用 `batch.setProjectionMatrix(camera.combined)`** —— SpriteBatch 一直使用
   构造时的默认投影矩阵（y-up、窗口像素坐标）；
2. **`transform()` 把 `camera.combined`（本应是投影矩阵）塞进了变换矩阵位置**。

### 数学后果（为什么是全黑而不是"画歪"）

世界坐标 P 要连续穿过两个矩阵才到屏幕：先 transformMatrix，再 projectionMatrix。

- 修复前：P → camera.combined（把 1600x900 y-down 空间压到 NDC [-1,1]）
  → 默认投影（又把 [-1,1] 当作 1600x900 空间再压一次 NDC）。
  两步连乘后，屏幕中心 (800,450) 被映射到 NDC (-1,-1)，即**窗口左下角**；
  整个设计空间被压缩成约 **2x2 像素的一个点**，缩在窗口左下角。
- 于是：清屏色（黑）覆盖 99.99% 的窗口，所有 UI 内容缩成不可见的一点——
  这正是"无异常、日志正常、纯黑"的完整解释。

### 修复（Painter.java）

```java
void ensureBatch() {
    if (!batchOpen) {
        // 投影必须来自游戏相机（y-down、设计分辨率）
        batch.setProjectionMatrix(camera.combined);
        // 变换矩阵只携带 Slick 风格的 translate/scale，绝不再混入相机矩阵
        batch.setTransformMatrix(transform());
        Diag.auditProjection("painter", camera.combined, designWidth, designHeight);
        batch.begin();
        batchOpen = true;
    }
}

// transform() 只返回 translate * scale，不含 camera.combined
```

## 4. 排查过程中的附带发现

### 4.1 仓库缺文件：`core/out/CharacterOut`（编译期阻断）

GitHub 最新代码（commit `b3746f0`）`core/src` 缺少 `pl/isangeles/senlin/core/out/`
包，11 个类 import 它导致 `core:compileJava` 失败。旧版仓库根目录的 Slick 结构
`src/main/java/.../core/out/CharacterOut.java` 中有该文件，但最新 commit 已删除
整个根 `src/` 且该类从未提交到 `core/src`。

处理：按源码原文重建 `CharacterOut.java`（纯 Java 枚举，仅依赖 TConnector）放入
`core/src/main/java/pl/isangeles/senlin/core/out/`。**请将此文件提交到 GitHub**，
否则任何从仓库拉取的环境都无法编译。

这印证了此前的"资源丢失"模式：**用户本地存在的文件未提交到 GitHub**。
建议本地核对 `.gitignore` 与提交状态，重点检查：
`core/src/.../core/out/`、`assets/modules/arena/skills/`、`assets/lang/english/ui.lang`。

### 4.2 Diag 元素检查的两条"出屏"警告均为口径问题，非渲染 bug

- `menu.background size=1920x1080 partially out of window`：
  1920x1080 是纹理**原始尺寸**；`GameObject.drawFullScreen()` 实际把它拉伸到
  设计分辨率 1600x900 绘制（见 `GameObject.java:184`），背景是铺满的；
- `menu.buttExit pos=(0,950) COMPLETELY OUT OF WINDOW`：
  950 是 `draw(0,950)` 的**原始参数**；Button/InterfaceObject 内部按
  `Settings.getScale()` 缩放后实际绘制位置在窗口内（帧截图可见 Exit 按钮）。
  埋点打印的是调用参数口径，读日志时注意区分。

### 4.3 按钮布局建议（非必须）

`MainMenu.render()` 中四个按钮 draw y 间距 150px、Exit 原始 y=950 已贴着
900 高度的设计边界，叠加内部缩放后可用，但如后续调整布局，
建议四按钮 y 依 500/640/780/920 内缩一档，给底部留余量。

## 5. 诊断工具使用说明（Diag.java）

文件：`core/src/main/java/pl/isangeles/senlin/util/Diag.java`

| 方法 | 用途 | 埋点位置 |
| --- | --- | --- |
| `Diag.context(tag)` | GL 版本 + 窗口尺寸，一次性 | `SenlinGame.initStatesList` 末尾 |
| `Diag.frame()` | 帧计数 + 第 5 帧自动帧缓冲截图（`/tmp/senlin-diag-frame-5.png`） | `BasicGameState.render(float)` 首行 |
| `Diag.tex(tag, texture)` | 纹理完整性（null/0 尺寸） | 资源加载完成后 |
| `Diag.uiOnce(tag, visible, x, y, w, h)` | 元素状态检查，每 tag 只打一次 | render 中 draw 调用前 |
| `Diag.auditProjection(...)` | 投影矩阵映射审计，一次性 | `Painter.ensureBatch()` |
| `Diag.guard(tag, runnable)` | 包住可疑加载块，异常全堆栈输出 | 任何 try-catch 吞异常处 |
| `Diag.ON = false` | 总开关，排查结束后静默 | 任意位置 |

截图输出路径由 `Diag.shotDir` 控制（默认 `/tmp/`），帧号由 `Diag.SHOT_AT_FRAME` 控制。

## 6. 修改文件清单

| 文件 | 变更 |
| --- | --- |
| `core/src/main/java/pl/isangeles/senlin/engine/Painter.java` | **黑屏根因修复**：投影矩阵归位 + transform 只含 translate/scale |
| `core/src/main/java/pl/isangeles/senlin/util/Diag.java` | 新增：诊断工具（本报告第 5 节） |
| `core/src/main/java/pl/isangeles/senlin/core/out/CharacterOut.java` | 新增：从旧 `src/` 结构补齐（编译阻断修复） |
| `core/src/main/java/pl/isangeles/senlin/engine/BasicGameState.java` | 埋点：`Diag.frame()` |
| `core/src/main/java/pl/isangeles/senlin/SenlinGame.java` | 埋点：`Diag.context("create-end")` |
| `core/src/main/java/pl/isangeles/senlin/states/MainMenu.java` | 埋点：6 个纹理完整性检查 + 6 个元素状态检查 |

## 7. 复验步骤（用户本地）

1. 将上述 6 个文件按相同相对路径覆盖/放入 `F:\git-projects\Senlin-RE`；
2. 运行 `:lwjgl3:DesktopLauncher.main()`；
3. 预期日志：`projection OK: design space covers full window`；
4. 预期画面：主菜单完整显示（星空背景 + logo + 四个按钮）；
5. 如仍有问题，把控制台全部 `DIAG` 行与 `senlin-diag-frame-5.png` 回传。
