# UI 变暗与排版修复 + 全局汉化 实施报告

> 关联文档：[BLACKSCREEN-FIX.md](BLACKSCREEN-FIX.md)（黑屏根因 Painter 双重投影，本轮确认已由 transform 修复解决）
>
> 本轮四个问题：①点击 New game / Load game / Settings 后界面排版乱；②Back 返回主菜单后整体变暗；
> ③按钮等界面文案全英文；④沙盒内可视化实测复现与修复验证（全部完成，附帧缓冲截图证据）。

---

## 1. 排查方法（可视化实测，非代码推理）

本轮继续沿用黑屏排查时建立的方法论：**用自动导航（autopilot）在沙盒里真实运行游戏、模拟完整点击流程、
在每一步直接截取 OpenGL 帧缓冲**，用像素数据说话。

新增的 Diag 能力（`core/src/main/java/pl/isangeles/senlin/util/Diag.java`）：

| 能力 | 说明 |
| --- | --- |
| `Diag.at(frame, action)` | 自动导航脚本：在指定帧执行动作 |
| `Diag.shot(tag)` | 手动帧缓冲截图（GL 原点左下，已做 y 翻转） |
| `Diag.watchBatch(batch)` | 逐帧监视 SpriteBatch 颜色，变化时打日志 |

autopilot 注册在 `SenlinGame.initStatesList()`（`-Ddiag.autopilot=true` 启用），完整模拟用户操作路径：

```
主菜单 → 点击 Settings → 截图 → 点击 Back → 截图
       → 点击 New game → 截图 → 点击 Back
       → 点击 Load game → 截图 → 点击 Back → 截图 → 退出
```

点击通过 `GameInput.touchDown/touchUp`（设计坐标换算后的真实按钮矩形中心）注入，
Button 的 `mousePressed → isClicked → clickColor 着色` 路径与真人点击完全一致。

---

## 2. 问题一：界面变暗（点击按钮后所有界面变暗，返回主菜单也不恢复）

### 2.1 现象（用户截图 + 沙盒复现一致）

- 主菜单正常 → 点击 Settings 后：设置界面、New game、Load game、以及 Back 回来的主菜单全部变暗。
- 沙盒复现帧缓冲亮度（RGB 均值）：

| 截图 | 修复前 | 修复后 |
| --- | --- | --- |
| 01 主菜单（初始） | (40.5, 53.8, 73.2) 亮 | (40.5, 53.8, 73.2) 亮 |
| 02 设置界面 | **(11.8, 11.9, 20.3) 暗** | (40.8, 41.1, 70.4) 亮 |
| 03 主菜单（Back 后） | **(11.7, 15.5, 21.0) 暗** | (40.5, 53.8, 73.2) 亮，与初始逐值相同 |
| 04 新游戏界面 | **(11.6, 11.7, 20.0) 暗** | (39.7, 40.2, 69.4) 亮 |
| 05 读取存档界面 | **(10.4, 10.5, 17.3) 暗** | (36.1, 36.4, 60.4) 亮 |
| 06 主菜单（最终） | **(11.7, 15.5, 21.0) 暗** | (40.5, 53.8, 73.2) 亮 |

证据截图见 `doc-dev/evidence/before-*.png`（暗）与 `after-*.png`（亮）。

### 2.2 根因：libGDX `SpriteBatch` 颜色别名（aliasing）使"保存/恢复"完全失效

autopilot 逐帧颜色监视日志（修复前）：

```
[DIAG] batchColor @frame 1 changed to (1.000,1.000,1.000,1.000)   ← 初始白色
[DIAG] autopilot: touchDown at 180,660                            ← 按下 Settings 按钮
[DIAG] batchColor @frame 101 changed to (0.286,0.286,0.286,1.000) ← 永久变暗！
[DIAG] autopilot: touchUp at 180,660
```

`0.286 = 73/255`，正是 `Button.build()` 里的点击色 `clickColor = new Color(73, 73, 73)`。

机制拆解（libGDX 1.13.1，历代皆如此）：

```java
// libGDX SpriteBatch 内部
private final Color color = new Color();          // 一个内部实例
public Color getColor () { return color; }        // 返回的是同一个实例（不是副本！）
public void setColor (Color tint) { color.set(tint); }  // 就地修改这个实例
```

而 Painter.drawRegion 原来的恢复写法（Slick 时代惯用法）：

```java
Color old = batch.getColor();   // old 与 batch.color 是同一个对象
batch.setColor(color);          // color.set(tint) → old 也被一起改掉了！
batch.draw(...);
batch.setColor(old);            // 等价于 color.set(color)，什么都不做
```

于是**任何一次带 tint 的绘制都会把整个 SpriteBatch 的颜色永久改掉**。
触发链：按下菜单按钮 → Button 以 `clickColor`(73,73,73) 自绘一帧 → batch 颜色变暗灰且永不恢复 →
之后所有状态、所有帧、包括返回主菜单，全部以 73/255 的灰度调制渲染 → 整体变暗。
（图片内容仍然可见、只是变暗——与截图现象完全吻合；普通绘制 `draw(region,...)` 无恢复逻辑，
不受影响，因此此 bug 只在第一次 tint 后出现。）

全项目检索确认：除 Painter 外没有任何代码直接写 batch 颜色，
TextFont 的颜色是 BitmapFont 自身颜色（已正确保存/恢复），与 batch 颜色无关。

### 2.3 修复代码（`engine/Painter.java`，共 3 处）

修复 1：`drawRegion()` 恢复前**先拷贝颜色**：

```java
void drawRegion(TextureRegion region, float x, float y, float width, float height, Color color) {
    ensureBatch();
    if (color != null) {
      // IMPORTANT: SpriteBatch.getColor() returns its internal Color instance
      // and setColor(Color) mutates that SAME instance, so the classic
      //   old = batch.getColor(); batch.setColor(tint); draw; batch.setColor(old);
      // pattern restores nothing (old IS batch color). Copy the color first.
      com.badlogic.gdx.graphics.Color old =
          new com.badlogic.gdx.graphics.Color(batch.getColor());   // ← 关键：拷贝
      batch.setColor(color);
      batch.draw(region, x, y, width, height);
      batch.setColor(old);
    } else {
      batch.draw(region, x, y, width, height);
    }
}
```

修复 2：`drawSolidRect()` 同样的别名问题，同样拷贝（见源码 324 行）。

修复 3：`ensureBatch()` 每次 batch 开启时重置白色（纵深防御，即使将来某处再忘恢复，
最多污染当前帧剩余部分，不会跨帧扩散）：

```java
batch.begin();
// defense in depth: every batch start gets a clean white tint
batch.setColor(1f, 1f, 1f, 1f);
batchOpen = true;
```

修复后日志（整场运行 batch 颜色只在第 1 帧记录为白色，此后再无变化）：

```
[DIAG] batchColor @frame 1 changed to (1.000,1.000,1.000,1.000)
（无任何后续变化）
```

---

## 3. 问题二：三个子界面排版乱

### 3.1 排查结论（先说清"乱"的来源）

把 `states/NewGameMenu.java`、`states/SettingsMenu.java` 的绘制坐标与上游原版
（github.com/isangeles/senlin，Slick2D 版）逐一 diff：**坐标完全一致**（gui 类差异仅为
Slick→libGDX 迁移的 import/类型替换，绘制逻辑未动）。原版用
`ScalableGame(game, resX, resY)` 且 resX/resY 与窗口分辨率相同（1600x900），缩放系数 1:1，
即原版在同一分辨率下的排版公式与迁移版完全相同。因此排版"乱"由三个真实因素叠加：

1. **变暗 bug**（第 2 节）：暗灰调制让界面看起来支离破碎——修复后界面立即恢复可读性；
2. **坐标系错位**：菜单界面的 UI 坐标是"1920x1080 设计画布"坐标（`scaledPos=true`，
   乘以 `Coords.getScale()`=1600/1920≈0.8 后落在窗口内）。但 0.8 是四舍五入值，
   1920×0.8=1536 < 1600、1080×0.8=864 < 900，**整块 UI 只占窗口左上 1536x864**，
   右侧少 64px、底部少 36px，整体偏左上、偏小；
3. **个别元素本来就贴边/出界**：设置界面 `buttBack.draw(10, 900, true)` 落在窗口左缘
   被裁掉一半（用户截图中左边缘的红色半圆）；`effectsVol.draw(700, 1000, true)` 位于
   设计画布底边（y=800/900 窗口），视觉上"挤在最底部"；设置两列（x=700/1000）相对
   画布中心偏左，不成对称网格。

### 3.2 修复方案

**方案 A（控件层）**：`Switch` / `ObjectSwitch` / `TextSwitch` 的内部 +/− 按钮偏移
原来写死为设计画布语义（`x + getWidth() - getDis(35)`，只在 `scaledPos=true` 时正确），
补齐 `scaledPos=false`（窗口像素）模式，两种模式偏移都正确：

```java
// Switch.draw / ObjectSwitch.draw / TextSwitch.draw
float barW   = scaledPos ? getWidth()    : getScaledWidth();
float buttW  = scaledPos ? plus.getWidth() : plus.getScaledWidth();
float topGap = scaledPos ? 2f            : getDis(2);
plus.draw(x + barW - buttW, y + topGap, scaledPos);
minus.draw(x, y + topGap, scaledPos);
```

**方案 B（界面层）**：三个状态全部改用 **Coords 锚点 + 窗口像素坐标（scaledPos=false）**
布局，任何分辨率下自动居中、自动留边：

SettingsMenu（两列对称网格）：

```java
float colL = Coords.getX("CE", -300);  // 左列（窗口中心左移）
float colR = Coords.getX("CE", 40);    // 右列
float rowH = Coords.getDis(130);       // 行距随分辨率缩放
float topY = Coords.getY("TL", 300);
resolution.draw(colL, topY, false);
language.draw(colL, topY + rowH, false);
fow.draw(colL, topY + rowH * 2, false);
mapRender.draw(colL, topY + rowH * 3, false);
effectsVol.draw(colL, topY + rowH * 4, false);
musicVol.draw(colR, topY, false);
module.draw(colR, topY + rowH, false);
buttBack.draw(Coords.getX("BL", 40), Coords.getY("BL", 120), false); // 完整在窗口内
```

1600x900 下：左列 x=560、右列 x=832（两列整体 560..1039，中心 799.5 ≈ 窗口中心 800）；
行距 104；Back 按钮在 (32, 804)，完整可见。
1920x1080 下自动变为 660/1000、行距 130，同样居中。

NewGameMenu（横排属性行 + 纵向功能区）：

```java
// 名字输入框：顶部居中
float nameX = Coords.getX("CE", 0) - nameI.getScaledWidth() / 2;
nameI.draw(nameX, Coords.getY("TL", 80), false);
nameI.render(g);
// 五条属性：一行等距、整体居中
float barW = strS.getScaledWidth();
float gap  = Coords.getDis(40);
float rowW = barW * 5 + gap * 4;
float barX = (container.getWidth() - rowW) / 2;
strS.draw(barX, barY, false);            // 其余四条依次 +(barW+gap)
// 属性点（右端）/ 性别（左端）在属性行下方；肖像居中、翻页按钮两侧
attrPointsF.draw(barX + rowW - attrPointsF.getScaledWidth(), subY, false);
genS.draw(barX, subY, false);
portraits.get(imgId).draw(porX, porY, porW / Coords.getScale(), porH / Coords.getScale(), false);
prevPortraitB.draw(porX - prevPortraitB.getScaledWidth() - Coords.getDis(15), ...);
nextPortraitB.draw(porX + porW + Coords.getDis(15), ...);
// next / back：右下 / 左下角，完整在窗口内
nextB.draw(Coords.getX("BR", 80), Coords.getY("BR", 100), false);
backB.draw(Coords.getX("BL", 80), Coords.getY("BL", 100), false);
```

注意肖像那一行的坑：`InterfaceObject.draw(x, y, width, height)`（4 参版本）内部会把
**位置也乘 scale**，窗口坐标下必须改用 5 参版本 `draw(x, y, w, h, false)`（位置不缩放、
尺寸仍按 scale 缩放），否则肖像会被二次缩放挤到左上角（本轮实测踩到并已修正）。

LoadMenu：本就用 `Coords.getX("CE", ...)` 居中（上游即正确），保持不变。

### 3.3 修复效果

见 `doc-dev/evidence/after-02-settings-zh.png`（两列对称、Back 完整、全中文）与
`after-04-newgame-zh.png`（属性行居中、肖像真实显示且翻页按钮对称、角落按钮完整）。

---

## 4. 问题三：全局汉化

### 4.1 字体管线（中文字形为什么能/不能显示）

游戏文本由 `engine/TextFont` → gdx-freetype 从 `assets/font/SIMSUN.ttf`（宋体，含完整 CJK 字形）
**运行时**生成 BitmapFont。生成的字形集合来自 `FontStore.getCharset()`——它扫描
`assets/lang/` 与 `assets/modules/` 下的文本文件收集所有非 ASCII 字符。

**发现并修复的阻断点**：收集器只认 `.txt/.xml/.csv`，而语言包是 **`.lang` 扩展名**——
不修复的话中文包的字符一个也进不了字形集，界面中文全部空白。
修复（`engine/FontStore.java`）：过滤条件追加 `|| lower.endsWith(".lang")`。

### 4.2 编码与回退（`util/TConnector.java`）

1. **UTF-8 显式读取**：`new Scanner(file)` 用平台默认字符集，中文 Windows 上是 GBK，
   读 UTF-8 中文包必然乱码。三处扫描器（getTextFromFile / getValues / getSetting）全部
   改为 `new Scanner(file, "UTF-8")`。
2. **缺文件回退 english**：语言包缺某个文件时（如未来翻译不全）自动回退同名英文文件，
   而不是在界面显示 "Text file not found"：

```java
File textFile = Fs.internal(filePath);
if (!textFile.exists()) {
    String lang = Settings.getLang();
    if (lang != null && !lang.isEmpty() && !lang.equals("english")) {
        File englishFile = Fs.internal(filePath.replace(
            File.separator + lang + File.separator,
            File.separator + "english" + File.separator));
        if (englishFile.exists()) textFile = englishFile;
    }
}
```

### 4.3 语言包

新增 `assets/lang/chinese/`：

| 文件 | 内容 |
| --- | --- |
| `menu.lang` | 新游戏 / 读取游戏 / 保存游戏 / 继续游戏 / 退出游戏 / 游戏设置 / 分辨率 / 语言 / 部分改动需要重启游戏后生效 / 返回 / 读取存档 等 |
| `ui.lang` | 全量翻译（约 160 条）：属性（力量/体质/敏捷/智力/感知）、性别（男/女）、设置项、战斗日志、装备部位/材质、制造专业、时间/天气、系统消息等 |

同步修改：

- `assets/lang/english/ui.lang`：补 `attPtsName:Points`、`sValue_chinese:Chinese`；
- `assets/lang/english/menu.lang`：补 `backName:Back`、`loadName:Load`；
- `assets/modules/arena/lang/chinese/`：物品 34 条 / 技能 7 条 / 效果 7 条 / 物件 4 条 /
  书信 1 条全部翻译；
- `assets/modules/arena/chapters/{prologue,chapter1}/lang/chinese/`：任务、NPC、对话、
  随机台词、阵营、演讲 6 类文件全部翻译（chapter1 的对话给了全量键集，含原数据的
  `amD01_5` 拼写别名）；
- `game.conf`：`language:english` → `language:chinese`；
- `util/Settings.java`：`getLangList()` 由 `{english, polish}` 改为 `{english, chinese}`
  （仓库本无 polish 包，选了会全是报错文案）。

语言包格式约束（写包时必须遵守，TConnector 按 `:` 和 `;` 切分）：行格式 `键:文本;`，
**文本值内不能再出现 ASCII 冒号**（会被二次切分截断，中文长句用全角"："或逗号）。

### 4.4 硬编码文案改造（语言包之外的英文）

以下文案原来写死在 Java 里，不进语言包就无法汉化，已全部接入 TConnector：

| 位置 | 原文案 | 现引用 |
| --- | --- | --- |
| `NewGameMenu.init` 五条属性 | "Strenght"/"Constitution"/... | `ui.lang` 的 `attStrName`...`attWisName` |
| `NewGameMenu.init` 属性点框 | "Points" | `ui.lang` 的 `attPtsName`（新键） |
| `LoadMenu.init` 两按钮 | "back"/"load" | `menu.lang` 的 `backName`/`loadName`（新键） |

设置界面、主菜单等原本就走 `TConnector.getText(...)`，无需改动。
运行期切换语言（设置→语言）按原机制**重启后生效**（设置界面的提示语本身也已汉化）。

---

## 5. 修改/新增文件清单

**代码（11 个）**

| 文件 | 改动 |
| --- | --- |
| `engine/Painter.java` | 变暗根因修复：颜色拷贝恢复 ×2 + batch 开启白色重置 |
| `engine/FontStore.java` | 字符集收集纳入 `.lang`（中文字形前提） |
| `util/TConnector.java` | UTF-8 显式编码 ×3 + 缺文件回退 english |
| `util/Settings.java` | 语言列表 english/chinese |
| `util/Diag.java` | shot/at/watchBatch 诊断能力 |
| `SenlinGame.java` | autopilot 注册（诊断用，`-Ddiag.autopilot=true` 才激活，正常运行无副作用） |
| `gui/Switch.java` | +/− 按钮偏移支持窗口坐标模式 |
| `gui/ObjectSwitch.java` | 同上 |
| `gui/TextSwitch.java` | 同上 |
| `states/SettingsMenu.java` | 两列对称居中布局 + Back 完整可见 |
| `states/NewGameMenu.java` | 属性行/肖像/角落按钮重排 + 属性名接入语言包 |
| `states/LoadMenu.java` | back/load 文案接入语言包 |

**资源（新增 15 + 修改 3）**

```
assets/lang/chinese/menu.lang            新增
assets/lang/chinese/ui.lang              新增
assets/lang/english/menu.lang            修改（+backName/loadName）
assets/lang/english/ui.lang              修改（+attPtsName/sValue_chinese）
assets/modules/arena/lang/chinese/{books,effects,items,objects,skills}.lang        新增 5
assets/modules/arena/chapters/prologue/lang/chinese/{random,guilds,quests,speeches,npc,dialogues}.lang  新增 6
assets/modules/arena/chapters/chapter1/lang/chinese/{...同上6类}.lang               新增 6
game.conf                                修改（language:chinese）
```

---

## 6. 用户复验步骤（Windows 本地）

1. 用 zip 包内文件覆盖仓库同名文件（`core/src/...` 与 `assets/...` 保持相对路径一致）；
2. 确认 `game.conf` 中 `language:chinese;`（想先看英文可改回 `language:english;`）；
3. 直接运行 `:lwjgl3:DesktopLauncher.main()`；
4. 预期：主菜单按钮为"新游戏/读取游戏/游戏设置/退出游戏"；点击 Settings 后背景不再变暗；
   设置两列对称居中、返回按钮完整；New game 界面属性条居中、头像正常显示；
   Back 回主菜单亮度不变；
5. 若要在设置里切语言：改完重启游戏生效（原机制，提示语已汉化）。

## 7. 遗留事项

1. **`core/src/main/java/pl/isangeles/senlin/core/out/CharacterOut.java` 仍未提交到 GitHub**
   ——连续两次拉取仓库该文件都缺失（本轮已再次从旧副本补齐才能编译）。请在本地
   检查 `.gitignore`/提交状态并把它推上去，否则任何人 clone 后都无法编译。
2. 设置界面"游戏模块"的取值（arena）是模块目录名，属数据而非文案，保持原样；
3. 布局参数（列距 `getDis(130)`、行高、角边距等）都在三个状态类的 render() 里，
   全部带注释，可按口味微调；
4. autopilot 与 Diag 保留在代码中但默认关闭（不加 `-Ddiag.autopilot=true` 即不激活），
   后续回归排查可直接复用。
