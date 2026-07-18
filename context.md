# 项目上下文

## 基本信息

- 模组名：`GTNH Disassembler`
- Mod ID：`gtnhdisassembler`
- 包名：`com.homeftw.gtnhdisassembler`
- 目标：Minecraft `1.7.10` + GTNH `2.9.0-beta-1`
- 当前状态：12 级拆解机、配方捕获 Mixin 和动态拆解配方服务已实现；客户端烟雾测试与发布 JAR 尚未完成。

## 已实现内容

### 机器

| 名称 | Meta ID | 类型 | 状态 |
|---|---|---|---|
| LV–UIV 拆解机（12 级） | 由 `mteIdBase` 决定，默认 `31900–31911` | `MTEBasicMachineWithRecipe` | 已定义并注册 |

### 物品

尚未实现。

### 方块

尚未实现。

### 材料

无自定义材料。

### 配方

| RecipeMap | 输入 | 输出 | 流体 IO | 状态 |
|---|---:|---:|---:|---|
| `gtnhdisassembler.recipe.disassembler` | 1 | 9 | 0 / 0 | 已定义，动态配方生成服务已实现，客户端导入验证待完成 |

- `ReversedRecipeRegistry` 已实现 shaped/shapeless 配方暂存、输入输出快照和原子 `drain()`；GT/BW Mixin 会按 `aRemovable` 捕获并注册配方。
- `DisassemblerRecipeService` 会读取 GT 装配机配方和已捕获的合成配方，生成 `MTEDisassembler.RECIPE_MAP` 使用的反向配方。
- 服务内保留上游策略及顺序：材料降级与去 Any、磁化/退火材料还原、电路等级映射、矿辞标准栈替换、陷阱箱替换、火把硬覆盖、通配 metadata 和容器物品处理，以及有效性、工具、电路、矿物、拆包机配方和黑名单过滤。
- `RecipeLoadStats` 分别记录 `assemblerGenerated`、`craftingGenerated`、`filtered` 和 `failed`；接收器返回 `false` 计入过滤，普通处理异常计入失败，`ArrayIndexOutOfBoundsException` 重抛。
- 原始装配机 `GTRecipe` 按条转换；Java 输入/输出数组中的 null 槽会被跳过并复制其余有效 `ItemStack`，单条普通转换异常不会中止后续配方处理。

### 配置项

| 配置键 | 默认值 | 说明 |
|---|---:|---|
| `general.enableDisassembler` | `true` | 启用全部拆解机。 |
| `machine.mteIdBase` | `31900` | 12 个连续 GregTech MTE ID 的起始值。 |

`mteIdBase` 的合法范围为 `1–32754`；默认生成 `31900–31911`，合法最大范围为 `32754–32765`。

### Mixin

- `DisassemblerGTModHandlerMixin`：捕获 GT shaped（boolean ordinal `3`）与 shapeless（ordinal `2`）的 `aRemovable`。
- `DisassemblerBWUtilMixin`：捕获 BW shaped（boolean ordinal `3`）的 `aRemovable`。
- `mixins.gtnhdisassembler.late.json`：required late Mixin 配置，使用独立 `mixin` source set。
- ASM 契约测试锁定构造点数量 `2 / 2 / 1`、构造器描述符和 LVT slot；运行时 smoke test 尚未完成。

## 依赖

- 已配置 GTNH `2.9.0-beta-1` 清单和 GT5-Unofficial `5.09.52.594` 开发依赖。
- 已配置 Forgelin、NewHorizonsCoreMod、GTNHLib、UniMixins 基础设施和 JUnit `4.13.2`。
- 测试运行时包含 JvmDowngrader Java API 的 `downgraded-8` 分类器，以满足 GTNHLib 在 Java 8 测试 JVM 上的 API 依赖。

## 架构说明

- 已确认采用最小忠实提取方案。
- 已确认不保留旧 GTNN 存档兼容。
- 已确认 2.9 Mixin 捕获 `aRemovable`：shaped/BW 使用 boolean ordinal 3，shapeless 使用 boolean ordinal 2。
- 已启用独立 `mixin` source set、强制 Mixin 和 Mixin 调试配置。
- `DisassemblerConfig.mteIds` 使用无整数溢出的上界比较，公开调用也会拒绝非法范围。
- `MTEDisassembler` 使用 GTNH 2.9 双流体槽构造器参数，机器配方采用 GregTech `X` token。
- `DisassemblerMachineRegistry` 在构造机器前预检全部 12 个 ID，避免碰撞路径产生部分注册。
- 反向配方注册表只接受 `removable=true`，并对共享缓冲区使用统一同步锁。
- `RecipeRuntime` 只抽象物品栈比较/标识、矿辞关联、标准栈解析、GT 配方查询、统一化查询和捕获配方反转等外部原语；替换表、电路等级、硬覆盖、黑名单和处理顺序由 `DisassemblerRecipeService` 单独拥有。
- `ProductionRuntime` 直接调用 `CapturedRecipe.toReversed()`；plain JUnit 加入 `ForestryMC` 后仍会因 `MetaGeneratedTool` 的 Railcraft 可选接口缺失而失败，说明真实链路依赖 LaunchClassLoader 的可选接口剥离，保留到 Task 9 客户端烟雾测试验证。
- `DisassemblerRecipeServiceTest` 当前有 17 个测试，已通过 Spotless、`compileKotlin`、规格审查和两轮质量审查；这些结果不等同于客户端运行验证。
- BartWorks API 位于 GT5-Unofficial `5.09.52.594`，无需单独依赖或加载判断。
- 构建使用项目内 `gtnhShared/spotless.gradle`，避免 Gradle 配置阶段依赖 GitHub Raw DNS。
- Gradle Wrapper 使用腾讯镜像，并固定官方 `8.14.3` 分发包 SHA-256。
- 详细设计位于 `docs/superpowers/specs/2026-07-18-gtnh-disassembler-design.md`。
- 详细实施计划位于 `docs/superpowers/plans/2026-07-18-gtnh-disassembler.md`。
