# 《赫拉克勒斯的 12 试炼》团队 IDE 开发环境搭建指南（单 JDK 17 一键运行）

> **适用环境**：Minecraft `1.20.1` · Forge `47.4.32` · ForgeGradle `6` · Gradle `8.8` · **仅需 JDK 17**  
> **目标**：让所有团队成员拉取仓库后，**5 分钟内直接在 IntelliJ IDEA 里一键启动 Minecraft 客户端（`runClient`）并支持断点调试与热重载**，不再需要反复手动打包丢进 `.minecraft/mods/`。

---

## 一、仓库目录说明（已精简整理）

```text
twelvetrials/
├── mod_project/    ★ 程序员开发入口！在 IDE 中直接打开这个文件夹即可
├── docs/           设计文档与本环境搭建指南
├── art/            美术资产（概念图、材质母版、Blockbench 建模脚本、预览图）
├── distribution/   整合包配置、FTB Quests、成品 Release Jar
└── .agents/        内置 AI 美术与材质烘焙 Skill
```

> **核心避坑**：用 IDE 打开工程时，**请直接打开 `mod_project/` 目录，不要打开最外层的仓库根目录**，这样项目树干净清爽，IDE 也能第一时间识别 Gradle 配置。

---

## 二、准备软件（只需装两样）

1. **JDK 17**（MC 1.20.1 唯一需要的 Java 版本，无需装 JDK 8 或 JDK 25）
   - 推荐下载 **Eclipse Temurin JDK 17 (LTS)**：<https://adoptium.net/temurin/releases/?version=17>
   - 安装时勾选 **Set `JAVA_HOME` variable**。
2. **IntelliJ IDEA Community Edition**（免费版即可，写 MC Forge Mod 最省心）
   - 下载地址：<https://www.jetbrains.com/idea/download/>
   - 打开后可在 `Settings → Plugins` 搜索安装 **`Minecraft Development`** 插件（可选，提供代码补全与翻译键高亮）。

---

## 三、IntelliJ IDEA 导入并一键启动（4 步搞定）

### 第 1 步：克隆仓库并用 IDEA 打开 `mod_project/`
```bash
git clone https://github.com/Mustard02/twelvetrials.git
```
打开 IntelliJ IDEA → 点击 **`Open`** → 选中 **`twelvetrials/mod_project`** 目录 → 确认打开。

### 第 2 步：确认 Gradle 使用 JDK 17（国内网络建议顺手配代理）
1. 进入 **`File → Settings → Build, Execution, Deployment → Build Tools → Gradle`**：
   - **Gradle JVM**：选择你安装的 **JDK 17**（如 `temurin-17`）。
2. *(国内网络可选)* 若首次同步依赖较慢，进入 **`Settings → Appearance & Behavior → System Settings → HTTP Proxy`**，勾选 **`Auto-detect proxy settings`** 或填入本地代理端口。
3. 点击右侧 **Gradle 面板** 顶部的 **刷新图标（Reload All Gradle Projects）**，等待底部进度条首次下载 Minecraft 1.20.1、Forge 47.4.32 与 GeckoLib 4.8.6（首次约 2–5 分钟，后续启动秒开）。

### 第 3 步：生成 IDEA 运行配置
同步完成后，在右侧 **Gradle 面板** 依次展开：
- **`twelvetrials → Tasks → fg_runs`** → 双击 **`genIntellijRuns`**
*(或在 IDEA 底部终端直接运行 `.\gradlew.bat genIntellijRuns`)*。

### 第 4 步：一键启动 / 断点调试 Minecraft！
1. 查看 IDEA 右上角的 **运行配置下拉框**，选择 **`runClient`**（如果列表未刷新，重启一次 IDEA 即可看到）。
2. 点击：
   - **绿色播放键（Run）**：直接启动带本 Mod（含 GeckoLib 与 CustomNPCs）的 Minecraft 1.20.1 测试客户端；
   - **绿色小虫子（Debug）**：以调试模式启动！可以直接在任意 `*Entity.java` / `*Screen.java` 代码行左侧点红点打断点；修改方法内部逻辑后按 **`Ctrl + F9`（Build Project）** 即可在游戏运行中热重载，无需重启客户端！

---

## 四、常用命令速查（在 `mod_project/` 目录下执行）

```powershell
# 1. 在命令行直接启动 MC 1.20.1 测试客户端
.\gradlew.bat runClient

# 2. 启动本地测试服务端（方便双开测试联机混队 / 气泡同步）
.\gradlew.bat runServer

# 3. 打包正式版 Mod Jar（自动重混淆，产物在 mod_project/build/libs/twelvetrials-0.6.1.jar）
.\gradlew.bat build
```

> **提示**：开发期的测试存档、日志与临时配置会自动生成在 `mod_project/run/`（已加入 `.gitignore`，不会污染 Git 仓库）。

---

## 五、常见问题排查

| 现象 | 解决方法 |
| :--- | :--- |
| IDEA 左侧看不到源码高亮、右侧没有 Gradle 面板 | 打开错了目录——请关闭项目，重新用 `File → Open` 直接打开 **`mod_project/`**（包含 `build.gradle` 的目录） |
| 报错 `Unsupported class file major version` 或找不到 Java 17 | 检查 `Settings → Build Tools → Gradle → Gradle JVM` 与 `File → Project Structure → Project SDK` 是否均已设为 **JDK 17** |
| 首次同步卡在下载依赖 / 超时 | 在 IDEA `Settings → HTTP Proxy` 开启系统代理，或在终端先配置 `HTTP_PROXY` / `HTTPS_PROXY` 环境变量后再执行 `.\gradlew.bat genIntellijRuns` |
| `runClient` 启动后进游戏找不到 Mod 物品/生物 | 确认运行配置用的是 **`runClient`**，不是旧缓存；执行一次 `.\gradlew.bat genIntellijRuns` 后重启 IDEA |
| 想用 VS Code 而不是 IntelliJ IDEA | 安装 **Extension Pack for Java** 与 **Gradle for Java** 插件，直接用 VS Code 打开 `mod_project/` 目录，在终端执行 `.\gradlew.bat runClient` 即可运行 |
