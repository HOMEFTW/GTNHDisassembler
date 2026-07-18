# GTNH Disassembler 设计规格

## 目标

从已归档的 `ElytraServers/gtnh-no-nerf` 中完整提取拆解机玩法，建立只包含拆解机的新模组，并明确适配 GTNH `2.9.0-beta-1`。新模组保留上游动态生成拆解配方的行为，但不包含 GTNN 的其他机器、回滚功能、模块框架、通用命令或 CoreMod。

## 项目标识

- 模组名：`GTNH Disassembler`
- Mod ID：`gtnhdisassembler`
- Java/Kotlin 根包：`com.homeftw.gtnhdisassembler`
- 主类：`GTNHDisassembler`
- 项目目录：`D:\Code\GTNHDisassembler`
- 目标平台：Minecraft `1.7.10`、GTNH `2.9.0-beta-1`
- 目标 GregTech：GT5-Unofficial `5.09.52.594`
- 实现语言：Kotlin 负责机器和配方逻辑，Java 负责 Mixin

## 范围

### 包含

- LV 至 UIV 共 12 个电压等级的单方块拆解机。
- 独立的拆解机 `RecipeMap`，规格为 1 个物品输入、最多 9 个物品输出、无流体输入输出。
- 从装配机配方动态生成拆解配方。
- 捕获并反转 GT5-Unofficial 2.9 调用点允许移除的有序与无序合成配方。
- 上游的输入过滤、材料替换、矿辞统一、容器物品过滤、黑名单和硬覆盖规则。
- 可配置的启用开关与 MTE ID 起始值。
- 中英文名称、说明和配方界面文本。
- 构建、单元测试、Mixin 目标签名验证和开发客户端启动验证。

### 不包含

- GTNN 的其他功能或机器。
- GTNN 的模块发现与版本分支框架。
- GTNN 的 `/gtnn` 命令和 `DEBUG_DISASSEMBLER` 调试索引。
- 与旧 GTNN 拆解机存档的兼容迁移。
- 对 GTNH `2.9.0-beta-1` 以外版本的兼容承诺。

## 许可证与兼容关系

上游采用 MIT 许可证。新仓库的 `LICENSE` 必须保留 `Copyright (c) 2025 Taskeren` 和完整 MIT 条款；README 必须注明拆解逻辑来源于 `ElytraServers/gtnh-no-nerf` 并经过 GTNH 2.9 适配。

新模组不与原 GTNN 同时加载。FML 依赖声明包含 `required-after:gregtech`、`required-after:forgelin` 和 `incompatible:gtnn`。仅在完整的 GTNH `2.9.0-beta-1` 环境中提供运行支持。

## 总体架构

### 模组入口

`GTNHDisassembler` 只负责生命周期调度：

- `preInit`：读取配置，验证启用状态与 MTE ID 范围。
- `init`：注册 12 个拆解机 MTE。
- `loadComplete`：导入装配机配方，再处理 Mixin 捕获的 GT 合成配方。

不引入通用模块扫描、反射发现或插件框架。

### 配置

配置文件提供两个选项：

- `general.enableDisassembler`，默认 `true`。
- `machine.mteIdBase`，默认 `31900`。

12 台机器使用连续 ID `mteIdBase` 至 `mteIdBase + 11`。默认范围 `31900–31911` 已在 GT5-Unofficial 5.09.52.594、Programmable Hatches 2.9、Twist Space Technology 和 GT Not Leisure 的参考源码中做过文字级碰撞扫描，未发现占用。注册前仍需检查 GregTech MTE 注册表；任何冲突都以包含具体 ID 的错误中止启动，不进行部分注册。

### 机器与配方图

`DisassemblerRecipeMap` 使用唯一键 `gtnhdisassembler.recipe.disassembler`。`MTEDisassembler` 适配 2.9 的 `MTEBasicMachineWithRecipe` 构造器，明确声明无输入流体槽和输出流体槽，并复用 GregTech 的装配机风格覆盖纹理和进度条。

各等级机器按电压等级生成名称与合成表。合成表保持上游结构：机器人手臂、电路、导线和对应等级机器外壳。机器注册结果集中保存在电压到 `ItemStack` 的映射中，供测试和后续配方注册使用。

## 配方数据流

### 合成配方捕获

GT5-Unofficial 5.09.52.594 已移除旧 `GTShapedRecipe` 和 `GTShapelessRecipe` 构造器中的拆解参数，因此不使用上游为旧版本保留的构造器注入 Mixin。

新模组只保留两个 2.9 调用点：

- `GTModHandler` 创建 `GTShapedRecipe` 和 `GTShapelessRecipe` 的位置。
- `BWUtil.createGTCraftingRecipe` 创建 `GTShapedRecipe` 的位置。

GT5-Unofficial 5.09.52.594 的无序配方注册路径不再携带 `aReversible`，上游适配在两个路径中均使用 `aRemovable` 作为拆解资格。Mixin 必须捕获 shaped/BW 路径中 ordinal 3 的 `aRemovable`，以及 shapeless 路径中 ordinal 2 的 `aRemovable`；只有该值为 `true` 时才把原始输出与配方参数写入 `ReversedRecipeRegistry`。构建测试必须检查目标方法、构造器描述符和布尔参数位置，避免升级依赖后 Mixin 静默失效。

### 装配机配方反转

`loadComplete` 时遍历 `RecipeMaps.assemblerRecipes`：

1. 只处理仅有一个有效输出的配方。
2. 以输出物品为键分组，收集同一物品的不同装配方案。
3. 把原输出作为拆解输入，把原输入作为候选拆解输出。
4. 使用同组配方比较材料，避免通过高成本配方拆出高价值材料。
5. 生成后的时长和 EU/t 继承被反转装配机配方的值。

### GT 合成配方反转

Mixin 捕获的配方在 `loadComplete` 阶段通过 `GTUtility.reverseShapedRecipe` 或 `GTUtility.reverseShapelessRecipe` 转换。成功转换后使用固定的 `300 tick` 和 `30 EU/t` 写入拆解机 RecipeMap；无效配方记录警告并跳过。

### 输入过滤

以下物品不能成为拆解输入：

- `MetaGeneratedTool` 工具。
- 矿辞前缀为电路的物品。
- 原矿、粉碎矿、离心粉碎矿和纯净粉碎矿。
- 已存在拆包机配方的物品。
- 上游黑名单中的超导线圈外壳、石墨烯粉、真空管、蓝图、特定铁轨、混合金属锭、变压器、AE2 部件和防辐射板。

引用其他 GTNH 模组物品时按模组存在状态构建黑名单，避免空 `ItemStack`。在完整 GTNH 2.9 beta1 中，行为与上游黑名单一致。

### 输出变换

按下列顺序处理拆解输出：

1. 比较同一物品的其他装配方案，选择更便宜的等价材料。
2. 把 `AnyIron`、`AnyCopper`、`AnyRubber`、`AnyBronze` 和 `AnySyntheticRubber` 归一到基础材料。
3. 把磁化钢、磁化铁、磁化钕、磁化钐和退火铜还原为未加工材料。
4. 把电路替换为同电压等级的最低成本代表电路。
5. 应用木板、圆石、钻石、原木、木棍和树苗的矿辞替换。
6. 处理通配 metadata、矿辞统一和容器物品过滤。
7. 应用上游硬覆盖：6 个火把拆解为 1 根木棍。
8. 删除无效、空或数量不大于 0 的输出。

## 错误处理与日志

- 单条装配机或合成配方转换失败时，记录来源输入、输出和异常后继续处理其他配方。
- 配方数组结构损坏等会破坏全局结果可信度的错误直接中止加载。
- MTE ID 冲突直接中止加载，并指出冲突范围和配置键。
- Mixin 目标缺失或注入数不符合预期时由 required Mixin 配置使启动失败。
- `loadComplete` 结束时记录装配机来源、合成台来源、过滤和失败的配方数量，供客户端烟雾测试核对。

## 构建与依赖

- 使用 GTNH 2.9 对应的 Gradle conventions 和 `elytra-conventions`。
- `elytra.manifest.version` 与依赖清单固定为 `2.9.0-beta-1`。
- 使用独立 Mixin source set。
- Kotlin 运行时由 GTNH 已包含的 Forgelin 提供，不把 Kotlin 或 Forgelin 打入成品 JAR。
- 编译依赖包括 GT5-Unofficial 和 Mixin 所需 API；运行依赖由 2.9 beta1 清单提供。
- 构建 JDK 从 `JAVA_HOME` 读取，默认使用 Zulu 21。
- 成品为单一可安装 JAR，不包含上游 GTNN 的无关类或资源。

## 测试策略

### 单元测试

- 12 个连续 MTE ID 的映射与边界检查。
- 单输出、工具、电路、矿石和拆包机配方过滤。
- 便宜材料、Any 材料、未加工材料和最低成本电路替换。
- 矿辞、通配 metadata、容器物品及无效输出处理。
- 火把硬覆盖。
- 有序和无序合成配方注册、反转和失败跳过。
- 同一输出存在多个装配方案时的选择行为。

### Mixin 契约测试

从 2.9 beta1 的开发依赖中读取目标类，验证 `GTModHandler`、`BWUtil`、`GTShapedRecipe` 和 `GTShapelessRecipe` 所需方法与构造器描述符存在。Mixin 本身使用 required 配置和明确的注入约束。

### 构建与烟雾测试

依次执行：

1. `gradlew spotlessCheck`
2. `gradlew test`
3. `gradlew build`
4. `gradlew runClient`

开发客户端需启动到主菜单。日志中不得出现 Mixin 注入错误、MTE ID 冲突或拆解配方加载异常，并应打印两类动态配方的生成计数。最终确认 `build/libs` 下存在可安装 JAR。

## 完成标准

- 所有计划内源文件、资源、配置和许可证齐全。
- 自动化测试、格式检查和完整构建通过。
- 开发客户端启动到主菜单且 Mixin 正常应用。
- 拆解机 RecipeMap 已从装配机与 GT 合成配方生成内容。
- 产出单一可安装 JAR。
- `log.md`、`ToDOLIST.md` 和 `context.md` 与实际项目状态一致。
