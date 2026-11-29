# Senlin 模块(mod)系统解构文档

> 回答三个问题：原系统是不是 mod 系统？它是怎么工作的？如何适配 assets 目录、
> 以及未来如何演进为真正的 mod 系统。

---

## 1. 结论：是的，这是一个"目录即模块"的内容包系统

原版 `pl.isangeles.senlin.core.Module`（静态类）+ `data/modules/` 目录约定
构成了游戏的模块系统。但要注意它的层次：

| 能力 | 原系统是否具备 | 说明 |
|---|---|---|
| 内容隔离（一套完整玩法内容=一个目录） | ✔ | senlin（战役）、arena（竞技场）即两个内置模块 |
| 模块发现（列出可选模块） | ✔ | `Settings.getModulesNames()` 扫描目录，"新游戏"菜单据此列选项 |
| 模块元数据（名称/起始章节） | ✔ | `mod.conf` 的 `startChapter` |
| 多章节切换 | ✔ | `chapters.list` + `Module.nextChapter()` |
| 热插拔/第三方安装（丢进目录即生效） | 半 | 目录放进去 + 设置里选 module 理论上即可，无校验无清单 |
| 代码扩展（脚本 API 之外的类/事件注入） | ✘ | mod 只能提供数据（XML/.lang/.base/TMX/贴图/音频），不能注入 Java 代码 |
| 依赖管理/版本/多模块叠加 | ✘ | 无 |

所以准确地说：这是一个**静态内容包（content pack）系统**，类似"Bethesda 的
esp 目录约定"而不是"Forge 式 mod loader"。游戏启动时只加载一个 active module，
由 `game.conf` 的 `module:` 或新游戏菜单选择决定。

## 2. 原系统目录契约（解构）

```
data/modules/                       ← 原根（现已迁移为 assets/modules/）
└── [moduleName]/                   ← 一个模块 = 一个目录，如 senlin、arena
    ├── mod.conf                    ← 模块元数据：startChapter:[chapterId];
    ├── chapters/
    │   ├── chapters.list           ← 章节链：[当前章节ID]:[下一章节ID];
    │   └── [chapterId]/
    │       ├── chapter.conf        ← startScenario:[scenarioId];
    │       ├── area/
    │       │   ├── maps/*.tmx      ← TMX 地图（engine.TiledMap 读取）
    │       │   └── scenarios/
    │       │       ├── scenarios.list  ← 场景清单：[ID]:[文件名];
    │       │       └── *.scen       ← 场景 XML（出生点/出口/对象/怪物）
    │       ├── npc/npc.base        ← NPC 基础 XML
    │       ├── npc/guilds          ← 行会清单
    │       ├── dialogues/dialogues ← 对话 XML 基
    │       ├── quests/quests       ← 任务 XML 基
    │       ├── objects/            ← 章节级物件 XML
    │       └── lang/[lang]/        ← 章节文本：dialogues.lang、random.lang…
    ├── items/*.base                ← 物品模版（武器/护甲/饰品/杂项）
    ├── skills/{attacks,buffs,passives,effects}.base
    ├── objects/*.base              ← 模块级物件模版
    ├── scripts/*.xml               ← 触发脚本（ScriptParser）
    ├── lang/[lang]/*.lang          ← 模块级文本（item.lang、ui.lang…）
    └── portraits/                  ← portraits.txt + 头像 png
```

## 3. 原 API 面与语义（15 个公开方法）

`Module` 是全局单例状态机（static 字段 + File.separator 拼串）：

| 方法 | 语义 | 原实现 |
|---|---|---|
| `setDir(name, chapter)` | 激活模块+章节 | `new File("data/modules/"+name).isDirectory()` 校验 → 记住 modulePath |
| `setDir(name)` | 同上，startChapter 从 mod.conf 读 | 同上 |
| `getChapter(id, gc)` | 构造章节对象 | 读 `data/modules/[n]/chapters/[id]/chapter.conf` → new Chapter |
| `nextChapter()` | 章节推进 | 读 chapters.list，替换 activeChapterName |
| `getName()` / `getActiveChapterName()` | 当前模块/章节名 | static 字段 |
| `getDBasePath()` | 对话基 | `data/modules/[n]/chapters/[c]/dialogues/dialogues` |
| `getQuestsPath()` | 任务基 | …/quests/quests |
| `getNpcsPath()` | NPC 基 | …/npc/npc |
| `getGuildPath()` | 行会 | …/npc/guilds |
| `getAreaPath()` | 场景目录根 | …/area |
| `getAreaMapsPath()` | TMX 地图目录 | …/area/maps |
| `getScriptsPath()` | 脚本目录 | `[n]/scripts` |
| `getItemsPath()` | 物品目录 | `[n]/items` |
| `getSkillsPath()` | 技能目录 | `[n]/skills` |
| `getChapterObjectsPath()` / `getModuleObjectsPath()` | 章节级/模块级物件 | 两级 objects |
| `getLangPath()` / `getGlobalLangPath()` | 章节/模块文本目录 | …/lang/[当前语言] |

**消费方**：`TConnector`（文本）、`DConnector`（XML base 解析）、`ScenariosBase`、
`Chapter/Scenario/GameWorld`（世界构建）、`GConnector`（portraits）。

## 4. 本次改造：从 data/ 根迁到 assets/ 根

设计原则：**内容布局一字不动，只换定位根与解析层**。这样 mod 制作方式、
目录约定、全部消费方代码保持稳定。

### 4.1 改造点

| 改造 | 位置 |
|---|---|
| 路径根 `data/modules/…` → `modules/…`（相对 assets 根） | `Module` 全部 14 处、`DConnector`、`GConnector`(portraits×3)、`TConnector.getText`（`data/lang` → `lang`）、`Settings.getModulesNames` |
| 存在性校验 `new File(...)` → `Fs.module(name).isDirectory()` | `Module.setDir` ×2 |
| 文件定位统一走 `Fs`（`Gdx.files.internal` 优先，详见 Fs.java 注释） | Module/TConnector/DConnector/Settings/GConnector + gui×14 + CharacterAvatar（SIMSUN.ttf）+ 13 处 `db.parse(Fs.internal(...))` |
| 可写文件（game.conf、savegames）走 `Fs.local` | TConnector.getSetting、Settings.saveSettings、DConnector.getScenarioFromSSG |

### 4.2 改造后的解析链

```
代码路径(相对 assets 根): "modules/arena/skills/effects.base"
        │
        ▼
Fs.internal(path)
 ├─ ① Gdx.files.internal(path)   dev: 工作目录=assets/ → 直接命中磁盘文件
 │                              发行: classpath（jar 内）命中
 ├─ ② <工作目录>/assets/<path>   发行布局回退（assets/ 与启动器同根）
 └─ ③ <工作目录>/<path>          headless 工具/测试回退
```

对 mod 的意义：**mod 制作不需要关心开发/发行/未来平台差异**，只要把内容放进
`assets/modules/<name>/` 并符合第 2 节目录契约即可。未来接 HTML/Android 后端时，
只需替换 Fs 的实现层（GWT 下 Fs 改为资源句柄流式读取），Module 及所有 mod 内容零改动。

### 4.3 与本次修复的关系

原系统同时踩了两个坑（详见 BOOT-RENDER-FLOW.md）：
1. `.gitignore` 的 `data/` 规则把 Java 包 `pl/isangeles/senlin/data/` 一并忽略
   （Module 的消费方 SkillsBase/ScenariosBase 等根本没进 git）；
2. `data/modules/arena/skills/` 等资源同样被 `data/` 规则忽略，新环境必缺文件。

迁移到 assets/ 并修复 .gitignore（`/data/`）后这两个坑一起消除。

## 5. 未来路线图（真正的 mod 系统建议）

按投入从低到高，供后续迭代参考：

1. **mod.conf 扩展**：加 `name:`、`version:`、`author:`、`description:`
   （多语言可用 lang 文件引用），`Settings.getModulesNames()` 升级为读取
   元数据并在"新游戏"菜单展示（替代裸目录名）。
2. **模块校验**：`Module.setDir` 时做结构完整性检查（mod.conf 存在、
   chapters.list 存在、startChapter 的目录存在），缺失项给明确日志。
3. **用户模块目录**：读取顺序改为
   `<工作目录>/modules/`（可写，玩家自装 mod）→ `assets/modules/`（内置）。
   玩家 mod 可覆盖同名资源（mod 层叠加），Fs 已具备两级解析的雏形。
4. **多模块叠加（load order）**：mod.conf 增加 `requires:`、`loadAfter:`，
   合并多个模块的 base 文件（SkillBase 等 Map 天然支持后加载覆盖先加载）。
5. **跨平台（GWT/Android）**：DConnector 的 `DocumentBuilder`+`File` 全部换成
   `Gdx.files.internal(...).read()` 流式解析（XML 可以吃 InputStream），
   这也是 GWT 兼容的先决条件（MIGRATION.md 差异表第 6 条）。
6. **脚本 API 固化**：`scripts/*.xml` 的触发脚本目前由 ScriptParser 白名单解析，
   若开放第三方 mod，需要把可用动作集合文档化并做沙箱校验。
