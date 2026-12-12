# GEMINI.md

## 1. 项目概览
- **模组名称 / ID:** `tuanzi's_mod` / `tuanzis_mod`（License: CC0-1.0）
- **运行平台:** Minecraft 26.4 / Fabric Loader / Fabric API / Java 25 / Gradle (Fabric Loom)
- **核心入口:** 主入口 `me.tuanzi.Tuanzis_mod#onInitialize`；数据生成 `me.tuanzi.Tuanzis_modDataGenerator`
- **关键路径:**
  - `src/main/java`: 模组源码
  - `src/main/resources`: 资源与配置（资源目录 `assets/tuanzis_mod/`，Mixin 配置 `tuanzis_mod.mixins.json`）
  - `src/test/java`: 单元测试（Fabric Loader JUnit）与 GameTest
  - `gradle.properties`: 版本号（`mod_version`）与 JDK 环境配置
  - `fabric.mod.json` / `build.gradle`: 模组元数据与构建配置
  - `Update_log/`: 中英文版本更新报告与日志

---

## 2. 环境、工具与安全红线
- **输出语言:** 始终使用中文回复。
- **Shell 与编译环境:**
  - 始终处于 **PowerShell** 环境，严禁使用 bash 语法。
  - `gradle.properties` 已全局配置 `org.gradle.java.home=C:\\Program Files\\Zulu\\zulu-25`，直接运行 `./gradlew <任务名>` 即可。
- **工具使用优先级:**
  1. **代码检索/符号分析:** 优先使用 **Serena MCP**；仅在无法检出时降级使用内置搜索工具（`grep_search`、`find_by_name` 等），尽量避免使用命令行搜索。
  2. **文件读写:** 能用内置工具（`replace`、`write_file` 等）时，绝不使用命令行指令。
- **禁止删除文件:** 严禁通过任何方式（工具、命令、脚本等）删除文件。需移除时必须重命名并追加 `.bak` 后缀（如 `xxx.png` -> `xxx.png.bak`）。
- **源码前置阅读:** 编写或修改代码前，必须先查阅 `MinecraftSource26.4` 目录下的对应原版源码；若目录不存在，先运行 `./gradlew genSources` 并解压至该目录。

---

## 3. 模组开发规范
- **数据生成 (DataGen):** 语言（Lang）、合成（Recipe）、标签（Tag）、战利品表（Loot Table）等资源一律通过 `fabric-datagen` 生成，禁止手动编辑对应 JSON。
- **创造模式物品栏:** 所有新增物品、方块、附魔（含附魔书）均须加入对应创造模式物品栏。其中“拾荒回廊”系统的道具、方块及相关物品**必须统一注册到专属物品栏 `scavenger_corridor_tab`**，禁止混入通用物品栏。
- **JEI 集成:** 每个新增物品或附魔均须注册对应的 JEI 信息页，清晰说明用途与规则。
- **伤害计算:** 所有自定义伤害、受击计算与加成调整必须统一通过 `me.tuanzi.util.DamageCalculator`（加法累加模型）实现，禁止散落编写 ad-hoc 伤害逻辑。
- **日志规范:**
  - 常规系统日志使用 `Tuanzis_mod.LOGGER`。
  - 所有逻辑计算、效果获取、伤害计算与概率判定均须通过 `me.tuanzi.util.ModLog#debug` 输出，便于排查问题。

---

## 4. 美术资源规范（模型与贴图）
- **3D 模型 (Blockbench):**
  - 严格遵守项目根目录 `blockbench.md` 中的规范，**禁止使用无头模式**。
  - 严禁写实风格、平滑圆弧与高面数抛光，仅限原版低多边形阶梯状立方体构造。
  - 模型生成完毕后，必须调用 `ask_question` 询问用户是否满意。
- **贴图生成与处理:**
  - **风格与底色:** 使用图像生成工具生成贴近 Minecraft 原版的像素风格贴图（禁止天马行空），背景使用纯色（白/黑/红/绿/蓝等单色）便于抠图。
  - **工具/武器 45° 构图法则:** 工具与武器类贴图必须呈斜向 45° 朝上摆放，**握柄始终位于左下角，功能端（镐尖、斧刃、剑尖等）指向右上角**（参考钻石镐快捷栏图标），无论造型差异均须遵守该对角线方向。
  - **尺寸确认与脚本处理:** 最终尺寸限定为 `16x16` 或 `32x32`。缩放前必须先调用 `ask_question` 询问用户目标尺寸，随后**强制使用根目录 `process_texture.py`** 执行去背、紧贴边缘裁剪与高保真等比缩放，严禁填充杂色：
    ```powershell
    # 去除白底并缩放到 32x32（默认）
    python process_texture.py <输入路径> <输出路径> --size 32 --bg white

    # 去除黑底并缩放到 16x16
    python process_texture.py <输入路径> <输出路径> --size 16 --bg black
    ```

---

## 5. 测试、版本报告与交付流程
### 5.1 职责分工与 DSH 红线
- **主智能体:** 负责功能编码、编写带**明确测试目的与验收目标**的完整测试方案/计划、对 DSH 返回的测试报告与差异项进行最终评判，以及交付后的 Git 提交。
- **`dsh-taskbridge` (`/dsh-taskbridge`) 职责:** 全权负责执行测试、自检截图并输出完整测试报告，以及编写 `Update_log/` 下的中英文版本更新报告（版本号严格取自 `gradle.properties` 的 `mod_version`，禁止自创或臆测）。主智能体不得越权代跑测试。
- **严禁改动文件:** DSH 在测试期间**严禁改动任何文件**（仅允许修改更新日志等必需文档）。若遇源码问题导致无法测试或需修改源码后才能继续，**必须立即停止并向主智能体汇报现存问题**，严禁自行改代码或强行继续。
- **终端权限限制:** DSH 默认无法使用终端/命令行工具，**应尽量避免让 DSH 通过终端命令行执行操作**；若确有必要调用终端工具，主智能体派发任务时必须将其权限设为**自动审查**。

### 5.2 分层自动化测试与实机规范（DSH 执行细则）
按**由浅入深、先代码后真机**顺序执行，禁止凭空测试：
1. **JUnit 单元测试 (`src/test/java`):** 运行 `./gradlew test`，优先验证算法、公式、NBT 解析及 `DamageCalculator` 等纯逻辑。
2. **GameTest 机制测试:** 运行 `./gradlew runGametest`，验证方块状态、红石、掉落物、实体 AI 与结构生成等机制。
3. **MCTest MCP 端到端真机测试:** 使用 `mctest` 工具链（`mc_launch`、`mc_wait_ready`、`mc_world_create`/`mc_world_join`、`mc_teleport`、`mc_click_widget`、`mc_interact_entity`、`mc_screenshot` 等）验证交互、GUI、技能与渲染，并严格遵循：
  - **和平模式:** 除敌对生物专项测试外，一律保持和平难度（创建和平世界或 `/difficulty peaceful`）。
  - **全量 Tick 步进:** 测试**任何内容**时均须使用 `/tick freeze`（`mc_time_freeze`）暂停游戏，配合 `/tick step <ticks>`（`mc_time_step`）精确步进观测与核验。
  - **多方块结构实操:** 测试多方块结构时，**尽量让玩家手动放置**，而非使用指令（如 `/setblock`、`/fill`）直接放置。
  - **视角与高空飞行控制:** 截图前必须调整好玩家坐标与视角（Pitch/Yaw/Look At），确保目标清晰无遮挡；**将玩家传送至高空并需保持在高空时，必须赋予玩家飞行中状态，避免掉落**。
  - **截图自检与差异汇报:** 截图后，DSH 必须**自行对照测试目标核验截图**——与目标一致方可通过；若不一致，必须明确写出差异（格式：`期望: xxx，实际: xxxx`），并统一返回主智能体进行最终评判。
  - **进程清理:** 测试结束或异常中断时，**必须调用 `mc_close_all`** 释放游戏进程。

### 5.3 验收交付与 Git 提交
- **交付门禁:** JUnit 与 GameTest 零失败、MCTest 真机验证通过、DSH 截图自检并经主智能体评判无误、无未捕获异常或崩溃，且版本更新报告已同步完成，方可向用户交付。
- **Git 自动提交:** 每次修改任务结束后，必须执行 Git 提交。Commit 信息格式严格为 **`<版本号>-<更新的内容>`**（例如 `1.0.3-新增拾荒回廊专属物品栏与核心道具`），其中 `<版本号>` 必须严格取自 `gradle.properties` 的 `mod_version`。