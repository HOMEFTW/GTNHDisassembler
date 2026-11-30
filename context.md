# 项目上下文

## 基本信息

- 模组名：`GTNH Disassembler`
- Mod ID：`gtnhdisassembler`
- 包名：`com.homeftw.gtnhdisassembler`
- 首个发布版本：`0.1.0-dev`，标记为预发布。
- 目标：Minecraft `1.7.10` + GTNH `2.9.2`，GT5 `5.09.54.277`、GTNHLib `0.11.58`、CoreMod `2.9.106`
- 当前状态：12 级拆解机、配方捕获 Mixin、动态拆解配方服务、完整 FML 入口与发布资源已实现；依赖元数据与产物替换问题已修复，非客户端构建与 36 个自动化测试通过，客户端运行期验证按用户要求取消。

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
| `gtnhdisassembler.recipe.disassembler` | 1 | 9 | 0 / 0 | 已定义，动态配方生成服务已实现；客户端运行期导入未验证 |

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

- `DisassemblerGTModHandlerMixin`：在 GT `5.09.54.277` 中，GT shaped 和 shapeless 的 `aRemovable` 均为 boolean ordinal `3`；shapeless 构造器新增的输入校验回调原样转发。
- `DisassemblerBWUtilMixin`：捕获 BW shaped（boolean ordinal `3`）的 `aRemovable`。
- `mixins.gtnhdisassembler.json`：required 标准空配置，满足 convention 注入的 bootstrap 配置名。
- `GTNHDisassemblerLateMixin` 与 `mixins.gtnhdisassembler.late.json`：在目标模组就绪后加载两项实际 Mixin，使用独立 `mixin` source set。
- ASM 契约测试锁定构造点数量 `2 / 2 / 1`、构造器描述符和 LVT slot；客户端运行期 apply 按用户要求未验证。

### 自动化测试

- GTNH `2.9.2` 基线的离线 `build` 通过，含 Spotless 和 11 个测试套件的 36 项测试，0 failures、0 errors、0 skipped。
- `MixinResourceTest` 验证 convention 要求的 `mixins.gtnhdisassembler.json` 已进入运行时 classpath 且是有效 JSON。

### 发布产物

- `build/libs` 仅包含 `gtnhdisassembler-0.1.0-dev.jar`、`gtnhdisassembler-0.1.0-dev-dev.jar` 与 `gtnhdisassembler-0.1.0-dev-sources.jar`。
- 发布主 JAR 包含 `com/homeftw/gtnhdisassembler`、标准与 late Mixin 配置、refmap、双语语言文件、`mcmod.info`、Access Transformer、Manifest 和 `META-INF/LICENSE`，不含 `cn/elytra/mod/gtnn`。
- 根 `LICENSE`、上游 `LICENSE` 与主 JAR `META-INF/LICENSE` 的 SHA-256 均为 `3416aca708bf9d5a768fcb207be687a3dc1c3ddcd415a68e3ed892e634052022`。

## 依赖

- 使用 GTNH `2.9.2` 清单和 GT5-Unofficial `5.09.54.277` 开发依赖。
- 已配置 Forgelin、NewHorizonsCoreMod、GTNHLib、UniMixins 基础设施和 JUnit `4.13.2`。
- FML 元数据要求 `forgelin` 与 `gregtech`，并由 `net.shadowfacts.forgelin.KotlinAdapter` 加载唯一 Kotlin 入口。
- 测试运行时包含 JvmDowngrader Java API 的 `downgraded-8` 分类器，以及新版 GT 使用的 `fastutil 8.5.18` 和 `joml 1.10.8`。

## 架构说明

- 已确认采用最小忠实提取方案。
- 已确认不保留旧 GTNN 存档兼容。
- `GTNHDisassembler` 是唯一 FML 入口；`preInit` 先拒绝与 GTNH-NO-NERF（`gtnn`）同载，再读取 `DisassemblerConfig`。
- `init` 仅在 `enableDisassembler=true` 时注册 12 台机器；`loadComplete` 在启用时加载动态配方，并记录 assembler、crafting、filtered、failed 四项统计；禁用时会原子 `drain()` `ReversedRecipeRegistry`，释放 Mixin 捕获的配方快照以避免常驻内存。
- `assets/gtnhdisassembler/lang/` 已提供 `en_US.lang` 与 `zh_CN.lang`，`mcmod.info` 已记录独立提取说明、HOMEFTW 作者及 Taskeren / ElytraServers 归属。
- 根目录 `LICENSE` 与上游 MIT 许可证逐字一致，保留 `Copyright (c) 2025 Taskeren`；`README.md` 记录目标版本、安装、配置、默认 ID、兼容限制、上游与许可证。
- `GTNHDisassemblerMetadataTest` 以反射验证真实 `@Mod` 元数据并完成 RED→GREEN；未为 Forge 生命周期添加测试专用生产接口。
- fresh `spotlessCheck`、`cleanTest test` 与 `build` 已通过；发布主 JAR 的资源路径、禁止包路径、三类产物数量和 LICENSE 一致性检查已通过。
- 已启用独立 `mixin` source set、强制 Mixin 和 Mixin 调试配置。
- `DisassemblerConfig.mteIds` 使用无整数溢出的上界比较，公开调用也会拒绝非法范围。
- `MTEDisassembler` 使用 GTNH 2.9 双流体槽构造器参数，机器配方采用 GregTech `X` token。
- `MTEDisassembler` 的机器配方模板通过 `copyOf()` 为每个实例提供独立数组，避免 GT 原地替换 `X` token 时污染后续机器。
- `DisassemblerMachineRegistry` 在构造机器前预检全部 12 个 ID，避免碰撞路径产生部分注册。
- 反向配方注册表只接受 `removable=true`，并对共享缓冲区使用统一同步锁。
- `RecipeRuntime` 只抽象物品栈比较/标识、矿辞关联、标准栈解析、GT 配方查询、统一化查询和捕获配方反转等外部原语；替换表、电路等级、硬覆盖、黑名单和处理顺序由 `DisassemblerRecipeService` 单独拥有。
- `ProductionRuntime` 直接调用 `CapturedRecipe.toReversed()`；plain JUnit 不替代 LaunchClassLoader 环境，真实链路的客户端验证因用户取消 smoke test 而未执行。
- `DisassemblerRecipeServiceTest` 有 19 个聚焦测试；项目全量自动化测试共 36 个，全部通过。这些结果不等同于客户端运行期验证。
- `MachineLanguageResourceTest` 验证中英文资源均包含 12 个完整机器 `.name` 键；`GTNHDisassemblerMetadataTest` 验证必需依赖注解和打包元数据不覆盖注解依赖。`gtnn` 互斥由 `preInit` 检查实施。
- UV 电路使用 `Materials.UV` 匹配晶体主机替换，陷阱箱到普通箱子的替换保留原数量。
- BartWorks API 位于 GT5-Unofficial，无需单独声明依赖。
- 构建使用项目内 `gtnhShared/spotless.gradle`，避免 Gradle 配置阶段依赖 GitHub Raw DNS。
- Gradle Wrapper 使用腾讯镜像，并固定官方 `8.14.3` 分发包 SHA-256。
- 详细设计位于 `docs/superpowers/specs/2026-07-18-gtnh-disassembler-design.md`。
- 详细实施计划位于 `docs/superpowers/plans/2026-07-18-gtnh-disassembler.md`。
