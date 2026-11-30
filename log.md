# 开发日志

## 2026-11-30：v0.1.0-dev 首次预发布构建

- README 补齐功能、下载、安装、配置、构建和 MIT 归属说明。
- 完整构建和 36 项测试通过，核对主 JAR 内嵌版本、Mixin 配置和许可证。首版包含此前验证的机器配方、拆解产物与语言资源修复。游戏内加载待实测。

## 2026-11-30：升级 GTNH 2.9.2 基线

- 依赖跟随官方 2.9.2 清单：GT5 `5.09.54.277`、GTNHLib `0.11.58`、NewHorizonsCoreMod `2.9.106`。
- 更新 GT 有序和无序配方的 Mixin 目标；无序配方将输入校验回调原样传给构造器，并按新版参数位置读取 `aRemovable`。BartWorks 目标通过原有契约检查。
- 测试运行时补齐 `fastutil` 和 `joml`。离线 `build` 含 Spotless，通过 11 个测试套件的 36 项测试；Mixin 编译未再报告找不到目标方法。
- 主产物为 `build/libs/gtnhdisassembler-0.1.0-dev.jar`。未启动整合包，游戏中的 Mixin 应用和动态配方加载尚未实测。

## 2026-09-10：修复加载依赖与拆解产物问题

- 将 `mcmod.info` 的 `useDependencyInformation` 设为 `false`，让 Forge 使用注解中的必需依赖与加载顺序。
- 移除 Forge 1.7.10 不支持的 `incompatible:gtnn`；保留 `preInit` 中的同载拒绝检查。此前加入该依赖语法的修复判断有误，本次纠正。
- UV 电路替换改用 `Materials.UV`；陷阱箱替换保留原堆叠数量。
- 四项针对性断言在修改前失败，修改后全量 36 个测试通过，0 failures、0 errors、0 skipped；格式检查与构建通过，未启动客户端。

---

## 2026-08-13：修复代码审查发现的问题

### 已完成

- 修复 `MTEDisassembler` 机器配方数组共享变异：每个机器构造调用独立数组副本，并添加隔离回归测试。
- 修复 `NetherQuartz`/`CertusQuartz` 条件优先级，只有与 `Quartzite` 配对时才执行材料替换，并添加正反例测试。
- 在 FML `@Mod` 元数据中声明 `incompatible:gtnn`，同步更新元数据契约测试。
- 补齐 12 级拆解机中英文完整 `.name` 语言键，添加资源完整性测试。
- 更正 `ToDOLIST.md` 的自动化测试数量记录为 34。

### 验证

- 聚焦回归测试、元数据测试和语言资源测试均通过；全量 `cleanTest test` 共 11 个测试套件、34 个测试，0 failures、0 errors、0 skipped；未启动 Minecraft 客户端。

---

## 2026-07-18：修复禁用拆解机时的配方快照释放

### 已完成

- `enableDisassembler=false` 时，`GTNHDisassembler.loadComplete` 会通过原子 `drain()` 释放 Mixin 捕获的配方快照，避免注册表常驻内存。
- 生命周期回归测试先取得 `expected:<0> but was:<1>` 的 RED，再取得 GREEN；focused 测试、`spotlessCheck`、`cleanTest test` 与 `build` 全部通过，全量结果为 9 个测试套件共 31 个测试，0 failures、0 errors、0 skipped。
- 最终 Minor 修复通过规格与质量双审，均为 Approved。

### 遇到的问题

- **禁用分支遗留捕获配方**：`loadComplete` 原先在禁用时直接返回，未消费 `ReversedRecipeRegistry` → 在返回前原子 `drain()`，并由真实生命周期事件行为测试锁定清理结果。

### 已做决定

- 禁用拆解机时只释放已捕获的配方快照，不加载动态配方；客户端 smoke 测试仍按用户要求取消。

---

## 2026-07-18：完成非客户端构建与 JAR 验证

### 已完成

- fresh 运行 `spotlessCheck`、`cleanTest test` 与 `build`；8 个测试套件共 30 个测试，0 failures、0 errors、0 skipped，`reobfJar` 成功生成发布主 JAR。
- 核验 `build/libs` 仅包含预期的主 JAR、dev JAR 与 sources JAR；主 JAR `gtnhdisassembler-0.1.0-dev.jar` 仅包含本模组类、Mixin 配置与 refmap、双语资源、`mcmod.info` 和 `META-INF` 元数据，不含 `cn/elytra/mod/gtnn`。
- 将根目录 `LICENSE` 打包为 `META-INF/LICENSE`；根文件、上游文件与 JAR 条目的 SHA-256 均为 `3416aca708bf9d5a768fcb207be687a3dc1c3ddcd415a68e3ed892e634052022`。
- Task 9 的 Mixin bootstrap 修复通过规格与质量审查，均无 Critical、Important 或 Minor 问题。

### 遇到的问题

- **Mixin bootstrap 缺少标准配置**：首次 `runClient` 在进入主菜单前报告 `mixins.gtnhdisassembler.json` 无法读取 → 先添加资源契约测试取得 RED，再加入 required 的标准空配置并取得 GREEN；实际 GT/BW Mixin 仍由 late loader 和 `mixins.gtnhdisassembler.late.json` 加载。
- **全局 `--rerun-tasks` 触发 Spotless 内部状态异常**：强制重跑内部依赖注册任务时 `spotlessKotlin` 失败 → 改用正常任务路径，fresh `spotlessCheck` 成功。

### 已做决定

- 用户明确取消客户端测试，因此未验证主菜单、Mixin 运行期 apply、真实 `GTUtility` 反转链路或 assembler/crafting 动态配方计数；本里程碑只声明非客户端构建、自动化测试和发布 JAR 验证完成。
- `mixins.gtnhdisassembler.json` 只满足 convention 注入的标准 bootstrap 配置名，`GTNHDisassemblerLateMixin` 继续负责在目标模组就绪后加载两项实际 Mixin。

---

## 2026-07-18：完成独立拆解机生命周期与发布元数据

### 已完成

- 将 `GTNHDisassembler` 扩展为唯一 FML 入口，加入 `gtnn` 互斥门控，并按 `preInit` 配置加载、`init` 机器注册、`loadComplete` 动态配方加载与四项统计日志组织生命周期。
- 添加英文与中文语言资源，补齐 `mcmod.info`、安装与配置说明 `README.md`，并逐字复制上游 MIT `LICENSE`，保留 Taskeren 版权归属。
- 为真实 `@Mod` 注解元数据添加反射契约测试，完成预期 RED 到 GREEN。
- 完成 Spotless、`compileMixinJava`、JAR 资源路径、README/元数据关键字段和 LICENSE 逐字一致性检查。
- Task 8 规格审查与质量审查均通过，质量审查无 Critical、Important 或 Minor 问题。

### 遇到的问题

- **全量 `test` 未取得成功退出码**：在线解析 Minecraft Libraries、GTNH Nexus 与 Google Maven 时发生 TLS 握手失败；离线验证又分别缺少 LWJGL 或 Kotlin stdlib 缓存 → 未修改项目构建配置，保留给 Task 9 在完整环境中继续验证，不声明全量测试或客户端成功。
- **Gradle problems report 被外部进程锁定**：`build/reports/problems/problems-report.html` 无法覆盖 → 验证命令使用 Gradle 官方 `--no-problems-report` 绕过，未修改构建脚本。

### 已做决定

- 生命周期事件无法在 plain JUnit 中忠实实例化且不应为测试增加生产 seam，因此只为真实入口注解编写最小契约测试；运行时生命周期与客户端行为留给 Task 9 烟雾测试。
- 保持独立模组与 GTNH-NO-NERF（`gtnn`）互斥，也不兼容旧 GTNN 拆解机存档。

---

## 2026-07-18：完成动态拆解配方服务

### 已完成

- 实现 `DisassemblerRecipeService`，将装配机配方和已捕获的 GT shaped/shapeless 合成配方转换为拆解机配方。
- 将 `alwaysReplace`、矿辞替换、火把到木棍硬覆盖、电路等级映射、输入黑名单和变换顺序集中在服务中；`RecipeRuntime` 只提供物品栈、矿辞、GT 查询、统一化和反转等外部原语。
- 实现 `RecipeLoadStats` 与批次统计，分别记录装配机生成数、合成生成数、过滤数和失败数；配方接收器拒绝计入过滤，普通异常计入失败，`ArrayIndexOutOfBoundsException` 保持重抛。
- 增加原始 `GTRecipe` 批次转换边界，逐条隔离普通转换异常，并用 `mapNotNull { it?.copy() }` 跳过 Java 物品输入/输出数组中的真实 null 槽，避免单条稀疏配方中止整批处理。
- 完成 17 个聚焦测试、Spotless 和 `compileKotlin`；规格审查与两轮质量审查均通过。

### 遇到的问题

- **原始 GT 配方数组可含 null 槽**：旧实现对整表先执行 `map(ItemStack::copy)`，会在单条配方进入批次容错前抛出 NPE → 改为逐条转换，并由可测试的 nullable-array copier 过滤 null 后复制有效栈。
- **plain JUnit 无法完整执行真实 `GTUtility` 反转链路**：首次缺少 `forestry.api.arboriculture.IToolGrafter`；临时加入精准 `ForestryMC` 测试运行依赖后，又缺少 `mods.railcraft.api.core.items.IToolCrowbar`，两者都源于加载 `MetaGeneratedTool` 的可选接口 → 确认为缺少 LaunchClassLoader 可选接口剥离的测试环境边界，未使用 Unsafe、伪造真实反转结果或完整 Forge bootstrap。

### 已做决定

- 生产 `ProductionRuntime` 继续直接调用 `CapturedRecipe.toReversed()`；普通单元测试只替换反转原语以覆盖服务统计和策略路径。
- `ForestryMC` 不能单独形成可运行的真实反转测试，因此未保留无用途的测试依赖；真实 GTUtility/Forge 合同留给 Task 9 客户端烟雾测试。
- 当前验证只证明 JVM 单元测试、格式、编译和静态契约通过，不声明客户端 Mixin 应用或动态配方导入已经通过。

---

## 2026-07-18：实现 GT 2.9 配方调用点 Mixin

### 已完成

- 为 GT shaped、GT shapeless 和 BW shaped 配方创建调用点实现 `@WrapOperation` 捕获。
- 捕获 2.9 的 `aRemovable`：shaped/BW 使用 boolean ordinal `3`，shapeless 使用 ordinal `2`，全部 `require=1`。
- 添加 required late Mixin loader、配置 JSON、refmap 和独立 Mixin source set 编译。
- 添加 ASM 契约测试，锁定方法描述符、`NEW`/`<init>`、构造点数量和 LVT 参数 ordinal。
- 完成 Spotless、契约测试、`compileMixinJava`、`compileKotlin`，规格与质量审查均通过。

### 遇到的问题

- **resolved ASM 的 `InsnList` 不实现 `Iterable`**：计划测试的 enhanced-for 无法编译 → 改用 `getFirst()/getNext()` 顺序遍历，不改变断言语义。
- **GT 方法存在两个构造分支**：shaped/shapeless 分别有缓冲与直接注册构造点 → 契约锁定实际数量 `2/2`，BW 锁定 `1`，无 ordinal 的 WrapOperation 覆盖互斥分支。
- **初版契约未锁定 Local ordinal**：方法描述符不变时布尔参数重排可能静默捕获错误标志 → 基于 LVT 名称、`Z` 类型、参数 slot 和 boolean ordinal 增强测试。

### 已做决定

- BartWorks 已合并在目标 GT5 产物中，BW Mixin 不使用独立 mod ID gating。
- 编译和 ASM 测试只证明静态契约；真实 Mixin apply 与捕获计数保留到客户端烟雾测试验证。

---

## 2026-07-18：实现可测试的反向配方捕获注册表

### 已完成

- 实现 shaped 与 shapeless 合成配方的暂存类型，并调用 GT 2.9 `GTUtility` 反向配方 API。
- 只捕获 `removable=true` 的配方，支持 `size`、原子 `drain()` 和测试清理。
- 在注册时复制输出、输入数组和直接包含的 `ItemStack`，隔离数量与 NBT 后续变更。
- 完成 TDD、Spotless、聚焦测试和 `compileKotlin`，规格与质量审查均通过。

### 遇到的问题

- **输入只做数组浅复制**：调用方修改原 `ItemStack` 后会污染 loadComplete 阶段的反向配方 → 添加快照行为测试，并复制直接 `ItemStack` 元素。
- **注册与 drain 存在竞态窗口**：`toList()` 与 `clear()` 之间的新增配方可能被静默删除 → 所有共享列表操作统一使用 `synchronized(recipes)`。

### 已做决定

- 只复制实际确认的直接 `ItemStack` 配方值，不擅自转换未知嵌套集合或数组类型。
- 保留计划内的 captured recipe `data class`；数组 equality/hashCode 风险当前没有实际调用方。

---

## 2026-07-18：实现碰撞安全的拆解机注册

### 已完成

- 实现 12 个连续 MTE ID 的完整预检，任何 ID 碰撞都在构造第一台机器前失败。
- 注册 LV–UIV 共 12 台 `MTEDisassembler`，并提供结构只读的 tier 到 `ItemStack` 映射。
- 完成注册器 TDD、Spotless、聚焦测试和 `compileKotlin`，规格与质量审查均通过。
- 修正 GregTech MTE 注册表的真实最大有效 ID 为 `32765`，最大合法 base 为 `32754`。

### 遇到的问题

- **配置上界高于 GT 注册表**：先前按 `Short.MAX_VALUE` 允许到 `32767`，但 GT 2.9 的 `METATILEENTITIES` 长度为 `32766` → 改用 `GregTechAPI.MAXIMUM_METATILE_IDS`，补测 `32754` 合法、`32755` 和 `Int.MAX_VALUE` 非法。
- **审查要求任意构造异常回滚**：MTE 构造器可能已写入数组和合成配方，无法安全局部回滚全部外部副作用 → 明确本任务契约是 ID 碰撞安全，并以构造前完整预检保证该路径无部分注册。

### 已做决定

- 注册器只承诺可预见的 ID 碰撞在所有构造前失败，不实现无法保证完整性的半事务回滚。
- Forge 注册生命周期为单线程，本阶段不增加并发同步。

---

## 2026-07-18：定义 12 级拆解机与 RecipeMap

### 已完成

- 实现 LV–UIV 共 12 个等级的拆解机英文名和命名空间翻译键。
- 定义独立 `gtnhdisassembler.recipe.disassembler` RecipeMap，设置 1 个物品输入、9 个物品输出和无流体 IO。
- 实现 `MTEDisassembler`，使用 GTNH 2.9 双流体槽构造器和 GregTech 机器配方 token。
- 完成命名 TDD、Spotless、聚焦测试和 `compileKotlin`，规格与质量审查均通过。

### 遇到的问题

- **Kotlin daemon 临时目录权限不足**：沙箱无法写入 daemon 标记文件 → Gradle 自动回退到进程内 Kotlin 编译，测试和生产编译结果均成功。

### 已做决定

- 当前机器没有实例专属运行行为，沿用 `MTEBasicMachineWithRecipe` 的克隆实现；如将来增加实例 override，需同步实现专用 `newMetaEntity`。
- `MachineNames` 测试保持计划内的代表性名称断言，不扩展本阶段功能范围。

---

## 2026-07-18：实现拆解机 MTE ID 配置

### 已完成

- 实现 `enableDisassembler` 与 `mteIdBase` 配置读取。
- 固定默认 MTE ID 范围为 `31900–31911`，并验证 12 个连续 ID 的合法边界。
- 按 TDD 取得缺少 `DisassemblerConfig` 的 RED，再完成 2 个测试、0 失败的 GREEN。
- 运行 Spotless 和格式后强制复测，规格审查与代码质量审查均通过。

### 遇到的问题

- **首次 GTNH 测试环境生成耗时**：RFG 需要下载、反编译、补丁和重映射 Minecraft/Forge 源码 → 分阶段预热缓存，最终进入 `compileTestKotlin` 并取得有效 RED。
- **公开范围函数存在整数溢出**：`base + 11` 对 `Int.MAX_VALUE` 会溢出并错误通过 → 先测试真实溢出和合法最大值 `32756`，再改为预先比较安全上限。

### 已做决定

- `mteIds` 对所有公开调用都执行无溢出的边界验证，不只依赖 Forge `getInt` 的配置范围。
- Forge 1.7.10 不把钳制后的越界配置值写回文件属于非阻断行为，本阶段保持最小实现。

---

## 2026-07-18：完成 GTNH 2.9 工程脚手架

### 已完成

- 搭建 GTNH `2.9.0-beta-1` 的 Kotlin 与独立 Mixin source set 工程。
- 固定 GT5-Unofficial、Forgelin、NewHorizonsCoreMod、GTNHLib 和 JUnit 依赖。
- 添加 Gradle Wrapper、模组元数据、Access Transformer 占位文件和可提交的包目录占位文件。
- 运行 `.\gradlew.bat help --no-daemon --no-configuration-cache --console=plain`，确认构建可配置。

### 遇到的问题

- **Gradle JVM 无法解析 `raw.githubusercontent.com`**：GTNH convention 的 `CodeStyleModule` 通过 Blowdryer 下载 `ExampleMod1.7.10` 标签 `0.2.2` 的 `spotless.gradle` 时稳定抛出 `UnknownHostException` → 使用 convention 官方支持的 `LOCAL` 模式，并随项目提供自包含的同版本 Spotless 配置。
- **空工程无法解析 `modGroup` 和 `mixinsPackage`**：convention 要求对应源码目录存在 → 在 Kotlin 根包和 Java Mixin 包中加入 `.gitkeep`，后续源码加入后可删除。
- **Wrapper 镜像缺少内容校验**：代码质量审查指出 `validateDistributionUrl` 不校验下载内容 → 加入 Gradle 官方发布的 `8.14.3` SHA-256，固定腾讯镜像下载结果。

### 已做决定

- 保留 Spotless 检查，不修改系统 hosts，也不依赖机器临时 Blowdryer 缓存。
- 本地 Spotless 配置保持官方 `0.2.2` 的目标、import 顺序和 Kotlin/Scala 格式器版本。

---

## 2026-07-18：完成详细实施计划

### 已完成

- 编写从工程脚手架到客户端烟雾测试的分步实施计划。
- 将每个阶段拆分为失败测试、最小实现、验证命令和提交检查点。
- 完成规格覆盖、占位符、类型与方法签名自审。

### 遇到的问题

- **清单中不存在 `GTNHMixins` 依赖**：`2.9.0-beta-1` 清单无法解析该名称 → 改用 `NewHorizonsCoreMod` 和 `GTNHLib`，由 `usesMixins = true` 提供 UniMixins 基础设施。
- **Mixin `NEW` 与 ASM 构造器描述符格式不同**：共用常量会导致目标匹配错误 → 拆分 `*_INIT` 和 `*_NEW` 常量，并补齐完整 ASM 契约测试。
- **2.9 单方块机器构造器增加参数**：旧调用不匹配当前 API → 明确传入输入/输出流体槽标志和 `0` 容量。

### 已做决定

- 实施计划固定使用 GTNH `2.9.0-beta-1` 清单和 GT5-Unofficial `5.09.52.594` 的实际签名。
- 烟雾测试用明确正则验证生成计数，不保留文字占位符。

---

## 2026-07-18：核对 GT 2.9 配方捕获参数

### 已完成

- 对照 GT5-Unofficial `5.09.52.594` 的 `GTModHandler` 与 `BWUtil` 方法签名。
- 确认 2.9 适配应捕获 `aRemovable`，而不是已从无序配方路径移除的 `aReversible`。

### 遇到的问题

- **设计中的布尔参数名称不准确**：无序配方没有 `aReversible` → 修正规格，明确 shaped/BW 使用 ordinal 3、shapeless 使用 ordinal 2 的 `aRemovable`。

### 已做决定

- Mixin 契约测试同时验证方法描述符、构造器调用和 `aRemovable` 的局部变量位置。

---

## 2026-07-18：确认独立拆解机模组设计

### 已完成

- 检查归档上游 `ElytraServers/gtnh-no-nerf` 的拆解机源码、构建配置、许可证和相关历史。
- 核对 GTNH `2.9.0-beta-1` 使用 GT5-Unofficial `5.09.52.594`。
- 确认完整保留动态拆解玩法，移除 GTNN 其他功能。
- 确认项目标识、Kotlin 实现、MTE ID 策略和验收标准。
- 写入完整设计规格。

### 遇到的问题

- **GT 2.9 已移除旧拆解参数**：旧构造器注入不再适用 → 设计改为只适配 `GTModHandler` 与 `BWUtil` 的 2.9 调用点。
- **新 MTE ID 可能与大型附属冲突**：对主要 2.9 参考源码执行碰撞扫描 → 选择可配置的 `31900–31911`，并要求启动时再次验证。

### 已做决定

- 采用最小忠实提取，不复制 GTNN 的模块框架和 CoreMod。
- 保留 Kotlin 配方核心和 Java Mixin，降低行为转换风险。
- 不兼容旧 GTNN 拆解机存档，也不允许两个模组同时加载。

---
