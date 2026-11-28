# Senlin-GDX

Senlin 2D cRPG —— 从 Slick2D 完整迁移到 **libGDX 1.13.1** 的版本。
原项目: https://github.com/ghmin/Senlin-RE (上游: Isangeles/Senlin)

## 项目结构（标准 LibGDX 布局）

```
Senlin-GDX/
├── build.gradle            根构建脚本（gdx 1.13.1, 阿里云镜像）
├── settings.gradle         core + lwjgl3 双模块
├── gradle.properties
├── gradlew / gradlew.bat   Gradle 8.10.2 wrapper
├── core/                   游戏代码 + 引擎层（纯 libGDX 实现）
│   └── src/main/java/pl/isangeles/senlin/
│       ├── engine/         ★ 引擎桥接层（替代 Slick2D 的 20 个类）
│       ├── states/ gui/ core/ data/ audio/ cli/ graphic/ util/ parser/
│       └── SenlinGame.java 游戏状态注册（入口在 lwjgl3 模块）
├── lwjgl3/                 桌面启动器（LWJGL 3 后端）
│   └── src/main/java/pl/isangeles/senlin/lwjgl3/DesktopLauncher.java
└── assets/                 游戏资源（data/ 归档、game.conf、icon.png）
```

## 构建 & 运行

要求: **JDK 17 或 21**（编译目标 17），Gradle 由 wrapper 自动提供（8.10.2）。

```bash
./gradlew runDesktop      # 开发运行（工作目录 = assets/）
./gradlew build           # 构建两个模块 jar
./gradlew :lwjgl3:installDist   # 产出 build/install/Senlin-GDX/ 可运行目录
```

分发包注意: `installDist` 产物中 assets/ 内容在程序目录下，
请从程序根目录启动（与旧版 senlin.sh 用法一致），game.conf/存档/截图
均写在当前工作目录。

## 核心概念

- **engine/ 桥接层**: 原游戏 266 个源文件中 133 个直接依赖 Slick2D API。
  迁移采用"引擎层"方案 —— engine 包用纯 libGDX（SpriteBatch / TextureRegion /
  FreeTypeBitmapFont / InputProcessor / TmxMapLoader / gdx-freetype）重新实现
  游戏用到的 Slick2D API 面（20 个类），游戏代码改为依赖 engine 包，
  全仓库不再有任何 `org.newdawn.slick` 引用。坐标系统保持 Slick 语义
  （y 轴向下、1600x900 设计分辨率、对象自绘立即模式）。
- 详见 [MIGRATION.md](MIGRATION.md)。

## 与上游的关系

- 资源、模块（XML 脚本）、玩法逻辑与原版完全一致
- 仅渲染/音频/输入框架由 Slick2D+LWJGL2 换为 libGDX+LWJGL3
- 支持 JDK 21（原版 LWJGL2 栈无法在新 JDK 上运行）

## 许可证

GPL v2+（与上游 Senlin 相同，见 LICENSE）
