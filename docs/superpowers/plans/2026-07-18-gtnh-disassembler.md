# GTNH Disassembler Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建一个只包含完整拆解机玩法、可安装到 GTNH `2.9.0-beta-1` 的独立模组。

**Architecture:** 使用最小 FML 入口直接调度配置、机器注册和 `loadComplete` 配方生成；Kotlin 保留上游配方算法，Java Mixin 在 GT5-Unofficial 2.9 的配方创建调用点捕获 `aRemovable`。所有 2.9 相关方法描述符由契约测试固定，运行期再由 required late Mixin 和客户端烟雾测试验证。

**Tech Stack:** Minecraft 1.7.10、Forge 10.13.4.1614、GTNH `2.9.0-beta-1`、GT5-Unofficial `5.09.52.594`、RetroFuturaGradle、GTNH conventions、Kotlin/Forgelin、NewHorizonsCoreMod/UniMixins、GTNHLib、MixinExtras、JUnit 4。

---

## 文件结构

### 构建与元数据

- `build.gradle`：GTNH conventions、Kotlin 插件、JUnit 配置。
- `settings.gradle`：GTNH 2.9 插件仓库与 settings convention。
- `gradle.properties`：模组标识、Mixin source set、Zulu 21、固定清单版本。
- `dependencies.gradle`：GTNH `2.9.0-beta-1` 开发依赖和测试依赖。
- `repositories.gradle`：项目级 Maven 镜像。
- `src/main/resources/mcmod.info`：模组说明与依赖信息。
- `LICENSE`：保留 Taskeren 的 MIT 许可全文。
- `README.md`：安装、来源、兼容范围与配置说明。

### 运行代码

- `src/main/kotlin/com/homeftw/gtnhdisassembler/GTNHDisassembler.kt`：唯一 FML 入口和生命周期调度。
- `src/main/kotlin/com/homeftw/gtnhdisassembler/GTNHDisassemblerLateMixin.kt`：向 GTNH late Mixin 基础设施提供配置和类列表。
- `src/main/kotlin/com/homeftw/gtnhdisassembler/config/DisassemblerConfig.kt`：配置读取和 MTE ID 范围验证。
- `src/main/kotlin/com/homeftw/gtnhdisassembler/machine/MachineNames.kt`：12 个等级的内部名与英文名。
- `src/main/kotlin/com/homeftw/gtnhdisassembler/machine/MTEDisassembler.kt`：拆解机 RecipeMap 和 MTE 定义。
- `src/main/kotlin/com/homeftw/gtnhdisassembler/machine/DisassemblerMachineRegistry.kt`：碰撞检查和 12 台机器注册。
- `src/main/kotlin/com/homeftw/gtnhdisassembler/recipe/ReversedRecipeRegistry.kt`：暂存 Mixin 捕获的 GT 合成配方。
- `src/main/kotlin/com/homeftw/gtnhdisassembler/recipe/DisassemblerRecipeService.kt`：输入过滤、输出变换和动态配方生成。
- `src/main/kotlin/com/homeftw/gtnhdisassembler/recipe/RecipeLoadStats.kt`：生成、过滤和失败计数。
- `src/main/java/com/homeftw/gtnhdisassembler/mixin/MixinTargets.java`：供主测试和独立 Mixin source set 共用的描述符单一来源。
- `src/mixin/java/com/homeftw/gtnhdisassembler/mixin/DisassemblerGTModHandlerMixin.java`：捕获 GT 有序与无序配方。
- `src/mixin/java/com/homeftw/gtnhdisassembler/mixin/DisassemblerBWUtilMixin.java`：捕获 BartWorks 有序配方。
- `src/main/resources/mixins.gtnhdisassembler.late.json`：required late Mixin 配置。
- `src/main/resources/assets/gtnhdisassembler/lang/en_US.lang`：英文文本。
- `src/main/resources/assets/gtnhdisassembler/lang/zh_CN.lang`：中文文本。

### 测试

- `src/test/kotlin/com/homeftw/gtnhdisassembler/config/DisassemblerConfigTest.kt`：MTE ID 边界。
- `src/test/kotlin/com/homeftw/gtnhdisassembler/machine/MachineNamesTest.kt`：等级命名与连续 ID。
- `src/test/kotlin/com/homeftw/gtnhdisassembler/recipe/ReversedRecipeRegistryTest.kt`：`aRemovable` 门控。
- `src/test/kotlin/com/homeftw/gtnhdisassembler/recipe/DisassemblerRecipeServiceTest.kt`：过滤、替换、硬覆盖和多方案比较。
- `src/test/java/com/homeftw/gtnhdisassembler/mixin/MixinTargetContractTest.java`：2.9 目标描述符和构造器调用。

## Task 1：搭建 GTNH 2.9 Kotlin/Mixin 工程

**Files:**
- Create: `build.gradle`
- Create: `settings.gradle`
- Create: `gradle.properties`
- Create: `dependencies.gradle`
- Create: `repositories.gradle`
- Create: `gradlew`
- Create: `gradlew.bat`
- Create: `gradle/wrapper/gradle-wrapper.jar`
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `src/main/resources/mcmod.info`
- Create: `src/main/resources/META-INF/accesstransformer.cfg`

- [ ] **Step 1：用 gtnh-addon-generator 生成基础文件**

使用以下固定参数调用 `gtnh-addon-generator`，不要生成示例机器、材料或配方池：

```text
MOD_NAME=GTNH Disassembler
MOD_ID=gtnhdisassembler
MOD_ID_LOWER=gtnhdisassembler
ROOT_PACKAGE=com.homeftw.gtnhdisassembler
MOD_CLASS_NAME=GTNHDisassembler
TARGET_DIR=D:/Code/GTNHDisassembler/.worktrees/implementation-plan
GTNH_VERSION=2.9.0-beta-1
DEPENDENCIES=GT5-Unofficial,Forgelin,NewHorizonsCoreMod,GTNHLib
```

保留 Tencent Gradle/Maven 镜像、`org.gradle.java.installations.fromEnv = JAVA_HOME`、`modVersion = 0.1.0-dev` 和 `gtnh.modules.gitVersion = false`。

- [ ] **Step 2：启用 Kotlin 与独立 Mixin source set**

确保 `build.gradle` 的插件和测试块包含：

```groovy
plugins {
    id 'com.github.ElytraServers.elytra-conventions' version 'v1.1.2'
    id 'com.gtnewhorizons.gtnhconvention'
    id 'org.jetbrains.kotlin.jvm'
}

test {
    useJUnit()
}
```

确保 `gradle.properties` 包含：

```properties
modName = GTNH Disassembler
modVersion = 0.1.0-dev
modId = gtnhdisassembler
modGroup = com.homeftw.gtnhdisassembler
gtnh.modules.gitVersion = false
usesMixins = true
separateMixinSourceSet = mixin
usesMixinDebug = true
mixinsPackage = mixin
coreModClass =
containsMixinsAndOrCoreModOnly = false
forceEnableMixins = true
elytra.manifest.version = 2.9.0-beta-1
org.gradle.java.installations.fromEnv = JAVA_HOME
```

- [ ] **Step 3：声明 2.9 beta1 依赖**

`dependencies.gradle` 使用：

```groovy
elytraModpackVersion {
    gtnhVersion = "2.9.0-beta-1"
    manifestNoCache = true
    attachManifestVersionToJar = false
}

dependencies {
    runtimeOnly(gtnhDev("Forgelin"))
    implementation(gtnhDev("GT5-Unofficial"))
    implementation(gtnhDev("NewHorizonsCoreMod"))
    implementation(gtnhDev("GTNHLib"))

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.hamcrest:hamcrest-core:1.3")
}

String gtnhDev(String name, String classifier = "dev") {
    return elytraModpackVersion.gtnh(name, classifier)
}
```

- [ ] **Step 4：验证基础构建可配置**

Run:

```powershell
.\gradlew.bat help --no-configuration-cache
```

Expected: `BUILD SUCCESSFUL`，无缺失插件或 manifest 错误。

- [ ] **Step 5：提交脚手架**

```powershell
git add build.gradle settings.gradle gradle.properties dependencies.gradle repositories.gradle gradlew gradlew.bat gradle src
git commit -m "chore: scaffold GTNH disassembler mod"
```

## Task 2：配置与 MTE ID 验证

**Files:**
- Create: `src/main/kotlin/com/homeftw/gtnhdisassembler/config/DisassemblerConfig.kt`
- Create: `src/test/kotlin/com/homeftw/gtnhdisassembler/config/DisassemblerConfigTest.kt`

- [ ] **Step 1：编写失败测试**

```kotlin
package com.homeftw.gtnhdisassembler.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DisassemblerConfigTest {
    @Test
    fun `default range is 31900 through 31911`() {
        assertEquals(31900..31911, DisassemblerConfig.mteIds(31900))
    }

    @Test
    fun `range rejects zero and overflow`() {
        assertThrows(IllegalArgumentException::class.java) { DisassemblerConfig.mteIds(0) }
        assertThrows(IllegalArgumentException::class.java) { DisassemblerConfig.mteIds(32757) }
    }
}
```

- [ ] **Step 2：运行测试确认失败**

Run: `.\gradlew.bat test --tests "*.DisassemblerConfigTest" --no-configuration-cache`

Expected: FAIL，原因是 `DisassemblerConfig` 尚不存在。

- [ ] **Step 3：实现最小配置对象**

```kotlin
package com.homeftw.gtnhdisassembler.config

import java.io.File
import net.minecraftforge.common.config.Configuration

object DisassemblerConfig {
    const val DEFAULT_MTE_ID_BASE = 31900
    const val MACHINE_COUNT = 12

    var enabled = true
        private set
    var mteIdBase = DEFAULT_MTE_ID_BASE
        private set

    fun load(file: File) {
        val config = Configuration(file)
        enabled = config.getBoolean("enableDisassembler", "general", true, "Enable all disassembler machines.")
        mteIdBase = config.getInt(
            "mteIdBase",
            "machine",
            DEFAULT_MTE_ID_BASE,
            1,
            Short.MAX_VALUE.toInt() - MACHINE_COUNT + 1,
            "First of twelve consecutive GregTech MTE IDs.",
        )
        mteIds(mteIdBase)
        if(config.hasChanged()) config.save()
    }

    fun mteIds(base: Int): IntRange {
        require(base >= 1) { "mteIdBase must be at least 1" }
        require(base + MACHINE_COUNT - 1 <= Short.MAX_VALUE) {
            "mteIdBase must leave room for twelve machines"
        }
        return base until base + MACHINE_COUNT
    }
}
```

- [ ] **Step 4：运行测试确认通过**

Run: `.\gradlew.bat test --tests "*.DisassemblerConfigTest" --no-configuration-cache`

Expected: 2 tests PASS。

- [ ] **Step 5：提交配置**

```powershell
git add src/main/kotlin/com/homeftw/gtnhdisassembler/config src/test/kotlin/com/homeftw/gtnhdisassembler/config
git commit -m "feat: configure disassembler MTE range"
```

## Task 3：等级命名、RecipeMap 与机器定义

**Files:**
- Create: `src/main/kotlin/com/homeftw/gtnhdisassembler/machine/MachineNames.kt`
- Create: `src/main/kotlin/com/homeftw/gtnhdisassembler/machine/MTEDisassembler.kt`
- Create: `src/test/kotlin/com/homeftw/gtnhdisassembler/machine/MachineNamesTest.kt`

- [ ] **Step 1：编写命名失败测试**

```kotlin
package com.homeftw.gtnhdisassembler.machine

import org.junit.Assert.assertEquals
import org.junit.Test

class MachineNamesTest {
    @Test
    fun `tier names match extracted GTNN behavior`() {
        assertEquals("Basic Disassembler", MachineNames.englishName(1))
        assertEquals("Advanced Disassembler III", MachineNames.englishName(4))
        assertEquals("Elite Deconstructor", MachineNames.englishName(6))
        assertEquals("Epic Deconstructor IV", MachineNames.englishName(12))
    }

    @Test
    fun `translation key is namespaced and padded`() {
        assertEquals(
            "basicmachine.gtnhdisassembler.disassembler.tier.01",
            MachineNames.translationKey(1),
        )
    }
}
```

- [ ] **Step 2：运行测试确认失败**

Run: `.\gradlew.bat test --tests "*.MachineNamesTest" --no-configuration-cache`

Expected: FAIL，原因是 `MachineNames` 尚不存在。

- [ ] **Step 3：实现命名规则**

```kotlin
package com.homeftw.gtnhdisassembler.machine

object MachineNames {
    fun translationKey(tier: Int): String =
        "basicmachine.gtnhdisassembler.disassembler.tier.${tier.toString().padStart(2, '0')}"

    fun englishName(tier: Int): String = when(tier) {
        1 -> "Basic Disassembler"
        2 -> "Advanced Disassembler"
        3 -> "Advanced Disassembler II"
        4 -> "Advanced Disassembler III"
        5 -> "Advanced Disassembler IV"
        6 -> "Elite Deconstructor"
        7 -> "Elite Deconstructor I"
        8 -> "Ultimate Deconstructor"
        9 -> "Epic Deconstructor"
        10 -> "Epic Deconstructor II"
        11 -> "Epic Deconstructor III"
        12 -> "Epic Deconstructor IV"
        else -> throw IllegalArgumentException("unsupported disassembler tier $tier")
    }
}
```

- [ ] **Step 4：实现 RecipeMap 和 MTE**

`MTEDisassembler.kt` 必须使用 2.9 的双流体槽构造器参数：

```kotlin
package com.homeftw.gtnhdisassembler.machine

import gregtech.api.enums.SoundResource
import gregtech.api.gui.modularui.GTUITextures
import gregtech.api.metatileentity.implementations.MTEBasicMachineWithRecipe
import gregtech.api.recipe.BasicUIProperties.SlotOverlayGetter
import gregtech.api.recipe.RecipeMap
import gregtech.api.recipe.RecipeMapBackend
import gregtech.api.recipe.RecipeMapBuilder
import net.minecraft.item.ItemStack

class MTEDisassembler(id: Int, tier: Int) : MTEBasicMachineWithRecipe(
    id,
    MachineNames.translationKey(tier),
    MachineNames.englishName(tier),
    tier,
    arrayOf("Disassembles items into their components"),
    RECIPE_MAP,
    1,
    9,
    false,
    false,
    0,
    SoundResource.NONE,
    SpecialEffects.NONE,
    "ASSEMBLER",
    MACHINE_RECIPE,
) {
    companion object {
        @JvmField
        val RECIPE_MAP: RecipeMap<RecipeMapBackend> = RecipeMapBuilder.of("gtnhdisassembler.recipe.disassembler")
            .maxIO(1, 9, 0, 0)
            .minInputs(1, 0)
            .slotOverlays(SlotOverlayGetter { _, isFluid, isOutput, _ ->
                if(!isFluid && !isOutput) GTUITextures.OVERLAY_SLOT_CIRCUIT else null
            })
            .progressBar(GTUITextures.PROGRESSBAR_ASSEMBLE)
            .build()

        private val MACHINE_RECIPE = arrayOf<Any>(
            "ACA", "WHW", "ACA",
            'A', X.ROBOT_ARM,
            'C', X.CIRCUIT,
            'W', X.WIRE,
            'H', X.HULL,
        )
    }

    override fun addAdditionalTooltipInformation(stack: ItemStack, tooltip: MutableList<String>) {
        tooltip.add("Restored as a standalone machine")
    }
}
```

- [ ] **Step 5：运行测试和编译**

Run:

```powershell
.\gradlew.bat test --tests "*.MachineNamesTest" --no-configuration-cache
.\gradlew.bat compileKotlin --no-configuration-cache
```

Expected: tests PASS，Kotlin 编译成功。

- [ ] **Step 6：提交机器定义**

```powershell
git add src/main/kotlin/com/homeftw/gtnhdisassembler/machine src/test/kotlin/com/homeftw/gtnhdisassembler/machine
git commit -m "feat: define tiered disassembler machines"
```

## Task 4：碰撞安全的机器注册

**Files:**
- Create: `src/main/kotlin/com/homeftw/gtnhdisassembler/machine/DisassemblerMachineRegistry.kt`
- Create: `src/test/kotlin/com/homeftw/gtnhdisassembler/machine/DisassemblerMachineRegistryTest.kt`

- [ ] **Step 1：编写碰撞失败测试**

```kotlin
package com.homeftw.gtnhdisassembler.machine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DisassemblerMachineRegistryTest {
    @Test
    fun `preflight returns all twelve ids`() {
        assertEquals((31900..31911).toList(), DisassemblerMachineRegistry.preflight(31900) { false })
    }

    @Test
    fun `preflight fails before partial registration`() {
        val error = assertThrows(IllegalStateException::class.java) {
            DisassemblerMachineRegistry.preflight(31900) { it == 31905 }
        }
        assert(error.message!!.contains("31905"))
    }
}
```

- [ ] **Step 2：运行测试确认失败**

Run: `.\gradlew.bat test --tests "*.DisassemblerMachineRegistryTest" --no-configuration-cache`

Expected: FAIL，注册器尚不存在。

- [ ] **Step 3：实现预检和注册**

```kotlin
package com.homeftw.gtnhdisassembler.machine

import com.homeftw.gtnhdisassembler.config.DisassemblerConfig
import gregtech.api.GregTechAPI
import java.util.Collections
import net.minecraft.item.ItemStack

object DisassemblerMachineRegistry {
    private val mutableMachines = linkedMapOf<Int, ItemStack>()
    val machines: Map<Int, ItemStack> = Collections.unmodifiableMap(mutableMachines)

    fun preflight(base: Int, isOccupied: (Int) -> Boolean): List<Int> {
        val ids = DisassemblerConfig.mteIds(base).toList()
        val collision = ids.firstOrNull(isOccupied)
        check(collision == null) {
            "GregTech MTE ID $collision is already occupied; change machine.mteIdBase"
        }
        return ids
    }

    fun register(base: Int) {
        check(mutableMachines.isEmpty()) { "disassembler machines already registered" }
        val ids = preflight(base) { GregTechAPI.METATILEENTITIES[it] != null }
        ids.forEachIndexed { index, id ->
            val tier = index + 1
            mutableMachines[tier] = MTEDisassembler(id, tier).getStackForm(1)
        }
    }
}
```

- [ ] **Step 4：运行测试确认通过**

Run: `.\gradlew.bat test --tests "*.DisassemblerMachineRegistryTest" --no-configuration-cache`

Expected: 2 tests PASS。

- [ ] **Step 5：提交机器注册器**

```powershell
git add src/main/kotlin/com/homeftw/gtnhdisassembler/machine src/test/kotlin/com/homeftw/gtnhdisassembler/machine
git commit -m "feat: register disassemblers without ID collisions"
```

## Task 5：可测试的反向合成配方注册表

**Files:**
- Create: `src/main/kotlin/com/homeftw/gtnhdisassembler/recipe/ReversedRecipeRegistry.kt`
- Create: `src/test/kotlin/com/homeftw/gtnhdisassembler/recipe/ReversedRecipeRegistryTest.kt`

- [ ] **Step 1：编写 `aRemovable` 门控失败测试**

```kotlin
package com.homeftw.gtnhdisassembler.recipe

import net.minecraft.init.Items
import net.minecraft.item.ItemStack
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class ReversedRecipeRegistryTest {
    @After fun clear() = ReversedRecipeRegistry.clearForTests()

    @Test
    fun `only removable shaped recipes are captured`() {
        val output = ItemStack(Items.compass)
        val recipe = arrayOf<Any?>(" I ", "IRI", " I ", 'I', ItemStack(Items.iron_ingot), 'R', Items.redstone)
        ReversedRecipeRegistry.registerShaped(output, recipe, false)
        ReversedRecipeRegistry.registerShaped(output, recipe, true)
        assertEquals(1, ReversedRecipeRegistry.size)
    }

    @Test
    fun `only removable shapeless recipes are captured`() {
        val output = ItemStack(Items.stick)
        val recipe = arrayOf<Any?>(ItemStack(Items.reeds))
        ReversedRecipeRegistry.registerShapeless(output, recipe, false)
        ReversedRecipeRegistry.registerShapeless(output, recipe, true)
        assertEquals(1, ReversedRecipeRegistry.size)
    }
}
```

- [ ] **Step 2：运行测试确认失败**

Run: `.\gradlew.bat test --tests "*.ReversedRecipeRegistryTest" --no-configuration-cache`

Expected: FAIL，注册表尚不存在。

- [ ] **Step 3：实现注册表**

实现下列完整公共契约；`toReversed()` 的函数体直接调用 2.9 保留的 `GTUtility.reverseShapedRecipe` 和 `reverseShapelessRecipe`：

```kotlin
package com.homeftw.gtnhdisassembler.recipe

import gregtech.api.util.GTRecipe
import gregtech.api.util.GTUtility
import java.util.Optional
import net.minecraft.item.ItemStack

object ReversedRecipeRegistry {
    sealed interface CapturedRecipe {
        val inputs: Array<Any?>
        val output: ItemStack
        fun toReversed(): Optional<GTRecipe>
    }

    data class Shaped(override val inputs: Array<Any?>, override val output: ItemStack) : CapturedRecipe {
        override fun toReversed(): Optional<GTRecipe> = GTUtility.reverseShapedRecipe(output, *inputs)
    }

    data class Shapeless(override val inputs: Array<Any?>, override val output: ItemStack) : CapturedRecipe {
        override fun toReversed(): Optional<GTRecipe> = GTUtility.reverseShapelessRecipe(output, *inputs)
    }

    private val recipes = arrayListOf<CapturedRecipe>()
    val size: Int get() = recipes.size

    @JvmStatic fun registerShaped(output: ItemStack, inputs: Array<Any?>, removable: Boolean) {
        if(removable) recipes += Shaped(inputs.copyOf(), output.copy())
    }

    @JvmStatic fun registerShapeless(output: ItemStack, inputs: Array<Any?>, removable: Boolean) {
        if(removable) recipes += Shapeless(inputs.copyOf(), output.copy())
    }

    fun drain(): List<CapturedRecipe> = recipes.toList().also { recipes.clear() }
    internal fun clearForTests() = recipes.clear()
}
```

- [ ] **Step 4：运行测试确认通过**

Run: `.\gradlew.bat test --tests "*.ReversedRecipeRegistryTest" --no-configuration-cache`

Expected: 2 tests PASS。

- [ ] **Step 5：提交注册表**

```powershell
git add src/main/kotlin/com/homeftw/gtnhdisassembler/recipe src/test/kotlin/com/homeftw/gtnhdisassembler/recipe
git commit -m "feat: capture removable GT crafting recipes"
```

## Task 6：2.9 专用 late Mixin 与契约测试

**Files:**
- Create: `src/main/java/com/homeftw/gtnhdisassembler/mixin/MixinTargets.java`
- Create: `src/mixin/java/com/homeftw/gtnhdisassembler/mixin/DisassemblerGTModHandlerMixin.java`
- Create: `src/mixin/java/com/homeftw/gtnhdisassembler/mixin/DisassemblerBWUtilMixin.java`
- Create: `src/main/kotlin/com/homeftw/gtnhdisassembler/GTNHDisassemblerLateMixin.kt`
- Create: `src/main/resources/mixins.gtnhdisassembler.late.json`
- Create: `src/test/java/com/homeftw/gtnhdisassembler/mixin/MixinTargetContractTest.java`

- [ ] **Step 1：编写目标契约失败测试**

```java
package com.homeftw.gtnhdisassembler.mixin;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.io.InputStream;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import bartworks.util.BWUtil;
import gregtech.api.util.GTModHandler;

public class MixinTargetContractTest {

    @Test
    public void targetMethodsStillConstructExpectedRecipeTypes() throws IOException {
        assertMethodCallsConstructor(
            GTModHandler.class,
            MixinTargets.GT_ADD_CRAFTING_RECIPE,
            "gregtech/api/util/GTShapedRecipe",
            MixinTargets.GT_SHAPED_INIT);
        assertMethodCallsConstructor(
            GTModHandler.class,
            MixinTargets.GT_ADD_SHAPELESS_RECIPE,
            "gregtech/api/util/GTShapelessRecipe",
            MixinTargets.GT_SHAPELESS_INIT);
        assertMethodCallsConstructor(
            BWUtil.class,
            MixinTargets.BW_CREATE_CRAFTING_RECIPE,
            "gregtech/api/util/GTShapedRecipe",
            MixinTargets.GT_SHAPED_INIT);
    }

    private static void assertMethodCallsConstructor(
        Class<?> targetClass,
        String methodTarget,
        String constructorOwner,
        String constructorDescriptor) throws IOException {
        int descriptorStart = methodTarget.indexOf('(');
        String methodName = methodTarget.substring(0, descriptorStart);
        String methodDescriptor = methodTarget.substring(descriptorStart);
        String resource = "/" + targetClass.getName().replace('.', '/') + ".class";

        ClassNode classNode = new ClassNode();
        try (InputStream input = targetClass.getResourceAsStream(resource)) {
            assertNotNull("Missing class resource " + resource, input);
            new ClassReader(input).accept(classNode, 0);
        }

        MethodNode targetMethod = null;
        for (MethodNode method : classNode.methods) {
            if (method.name.equals(methodName) && method.desc.equals(methodDescriptor)) {
                targetMethod = method;
                break;
            }
        }
        assertNotNull("Missing target method " + targetClass.getName() + "." + methodTarget, targetMethod);

        for (AbstractInsnNode instruction : targetMethod.instructions) {
            if (instruction.getOpcode() != Opcodes.INVOKESPECIAL || !(instruction instanceof MethodInsnNode)) {
                continue;
            }
            MethodInsnNode call = (MethodInsnNode) instruction;
            if (call.owner.equals(constructorOwner)
                && call.name.equals("<init>")
                && call.desc.equals(constructorDescriptor)) {
                return;
            }
        }

        fail(
            "Target method " + targetClass.getName() + "." + methodTarget
                + " does not call " + constructorOwner + ".<init>" + constructorDescriptor);
    }
}
```

- [ ] **Step 2：运行测试确认失败**

Run: `.\gradlew.bat test --tests "*.MixinTargetContractTest" --no-configuration-cache`

Expected: FAIL，`MixinTargets` 尚不存在。

- [ ] **Step 3：添加描述符常量**

```java
package com.homeftw.gtnhdisassembler.mixin;

public final class MixinTargets {
    public static final String GT_ADD_CRAFTING_RECIPE = "addCraftingRecipe(Lnet/minecraft/item/ItemStack;[Lnet/minecraft/enchantment/Enchantment;[IZZZZZZZZZZZZ[Ljava/lang/Object;)Z";
    public static final String GT_ADD_SHAPELESS_RECIPE = "addShapelessCraftingRecipe(Lnet/minecraft/item/ItemStack;[Lnet/minecraft/enchantment/Enchantment;[IZZZZ[Ljava/lang/Object;)Z";
    public static final String BW_CREATE_CRAFTING_RECIPE = "createGTCraftingRecipe(Lnet/minecraft/item/ItemStack;[Lnet/minecraft/enchantment/Enchantment;[IZZZZZZZZZZZZ[Ljava/lang/Object;)Lnet/minecraftforge/oredict/ShapedOreRecipe;";
    public static final String GT_SHAPED_INIT = "(Lnet/minecraft/item/ItemStack;ZZ[Lnet/minecraft/enchantment/Enchantment;[I[Ljava/lang/Object;)V";
    public static final String GT_SHAPED_NEW = "(Lnet/minecraft/item/ItemStack;ZZ[Lnet/minecraft/enchantment/Enchantment;[I[Ljava/lang/Object;)Lgregtech/api/util/GTShapedRecipe;";
    public static final String GT_SHAPELESS_INIT = "(Lnet/minecraft/item/ItemStack;ZZZ[Lnet/minecraft/enchantment/Enchantment;[I[Ljava/lang/Object;)V";
    public static final String GT_SHAPELESS_NEW = "(Lnet/minecraft/item/ItemStack;ZZZ[Lnet/minecraft/enchantment/Enchantment;[I[Ljava/lang/Object;)Lgregtech/api/util/GTShapelessRecipe;";

    private MixinTargets() {}
}
```

- [ ] **Step 4：实现两个调用点 Mixin**

`DisassemblerGTModHandlerMixin.java`：

```java
package com.homeftw.gtnhdisassembler.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.homeftw.gtnhdisassembler.recipe.ReversedRecipeRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTShapedRecipe;
import gregtech.api.util.GTShapelessRecipe;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;

@Mixin(value = GTModHandler.class, remap = false)
public abstract class DisassemblerGTModHandlerMixin {

    @WrapOperation(
        method = MixinTargets.GT_ADD_CRAFTING_RECIPE,
        at = @At(value = "NEW", target = MixinTargets.GT_SHAPED_NEW),
        require = 1)
    private static GTShapedRecipe gtnhdisassembler$captureShaped(
        ItemStack result,
        boolean removableByGT,
        boolean keepNBT,
        Enchantment[] enchantments,
        int[] enchantmentLevels,
        Object[] recipe,
        Operation<GTShapedRecipe> original,
        @Local(ordinal = 3, argsOnly = true) boolean removable) {
        GTShapedRecipe created = original.call(
            result,
            removableByGT,
            keepNBT,
            enchantments,
            enchantmentLevels,
            recipe);
        ReversedRecipeRegistry.registerShaped(result, recipe, removable);
        return created;
    }

    @WrapOperation(
        method = MixinTargets.GT_ADD_SHAPELESS_RECIPE,
        at = @At(value = "NEW", target = MixinTargets.GT_SHAPELESS_NEW),
        require = 1)
    private static GTShapelessRecipe gtnhdisassembler$captureShapeless(
        ItemStack result,
        boolean removableByGT,
        boolean keepNBT,
        boolean overwriteNBT,
        Enchantment[] enchantments,
        int[] enchantmentLevels,
        Object[] recipe,
        Operation<GTShapelessRecipe> original,
        @Local(ordinal = 2, argsOnly = true) boolean removable) {
        GTShapelessRecipe created = original.call(
            result,
            removableByGT,
            keepNBT,
            overwriteNBT,
            enchantments,
            enchantmentLevels,
            recipe);
        ReversedRecipeRegistry.registerShapeless(result, recipe, removable);
        return created;
    }
}
```

`DisassemblerBWUtilMixin.java`：

```java
package com.homeftw.gtnhdisassembler.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.homeftw.gtnhdisassembler.recipe.ReversedRecipeRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import bartworks.util.BWUtil;
import gregtech.api.util.GTShapedRecipe;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;

@Mixin(value = BWUtil.class, remap = false)
public abstract class DisassemblerBWUtilMixin {

    @WrapOperation(
        method = MixinTargets.BW_CREATE_CRAFTING_RECIPE,
        at = @At(value = "NEW", target = MixinTargets.GT_SHAPED_NEW),
        require = 1)
    private static GTShapedRecipe gtnhdisassembler$captureShaped(
        ItemStack result,
        boolean removableByGT,
        boolean keepNBT,
        Enchantment[] enchantments,
        int[] enchantmentLevels,
        Object[] recipe,
        Operation<GTShapedRecipe> original,
        @Local(ordinal = 3, argsOnly = true) boolean removable) {
        GTShapedRecipe created = original.call(
            result,
            removableByGT,
            keepNBT,
            enchantments,
            enchantmentLevels,
            recipe);
        ReversedRecipeRegistry.registerShaped(result, recipe, removable);
        return created;
    }
}
```

三个注入都捕获 2.9 私有方法的 `aRemovable` 参数并设置 `require = 1`；不得保留旧构造器注入 Mixin。

- [ ] **Step 5：配置 late Mixin 加载**

```kotlin
package com.homeftw.gtnhdisassembler

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader
import com.gtnewhorizon.gtnhmixins.LateMixin

@LateMixin
class GTNHDisassemblerLateMixin : ILateMixinLoader {
    override fun getMixinConfig() = "mixins.gtnhdisassembler.late.json"
    override fun getMixins(loadedMods: Set<String>) = listOf(
        "DisassemblerGTModHandlerMixin",
        "DisassemblerBWUtilMixin",
    )
}
```

```json
{
  "required": true,
  "minVersion": "0.8.5-GTNH",
  "package": "com.homeftw.gtnhdisassembler.mixin",
  "refmap": "mixins.gtnhdisassembler.refmap.json",
  "target": "@env(DEFAULT)",
  "compatibilityLevel": "JAVA_8",
  "mixins": [],
  "client": [],
  "server": []
}
```

- [ ] **Step 6：运行契约测试和 Mixin 编译**

Run:

```powershell
.\gradlew.bat test --tests "*.MixinTargetContractTest" --no-configuration-cache
.\gradlew.bat compileMixinJava --no-configuration-cache
```

Expected: 契约测试 PASS，所有 `@WrapOperation` 目标解析成功。

- [ ] **Step 7：提交 Mixin**

```powershell
git add src/main/java/com/homeftw/gtnhdisassembler/mixin/MixinTargets.java src/mixin src/main/kotlin/com/homeftw/gtnhdisassembler/GTNHDisassemblerLateMixin.kt src/main/resources/mixins.gtnhdisassembler.late.json src/test/java/com/homeftw/gtnhdisassembler/mixin
git commit -m "feat: capture GT 2.9 crafting call sites"
```

## Task 7：移植配方策略与加载统计

**Files:**
- Create: `src/main/kotlin/com/homeftw/gtnhdisassembler/recipe/RecipeLoadStats.kt`
- Create: `src/main/kotlin/com/homeftw/gtnhdisassembler/recipe/DisassemblerRecipeService.kt`
- Create: `src/test/kotlin/com/homeftw/gtnhdisassembler/recipe/DisassemblerRecipeServiceTest.kt`

- [ ] **Step 1：编写策略失败测试**

测试必须至少包含以下断言：

```kotlin
assertEquals(Materials.Iron, DisassemblerRecipeService.cheaperMaterial(Materials.Aluminium, Materials.Iron))
assertEquals(Materials.Iron, DisassemblerRecipeService.nonAnyMaterial(Materials.WroughtIron))
assertEquals(Materials.Copper, DisassemblerRecipeService.unprocessedMaterial(Materials.AnnealedCopper))
assertNull(DisassemblerRecipeService.unprocessedMaterial(Materials.Gold))
assertTrue(DisassemblerRecipeService.isOrePrefixBlocked(OrePrefixes.ore))
assertTrue(DisassemblerRecipeService.isOrePrefixBlocked(OrePrefixes.crushedPurified))
assertFalse(DisassemblerRecipeService.isOrePrefixBlocked(OrePrefixes.plate))
```

另用 `ItemStack(Blocks.torch, 6)` 验证硬覆盖结果为一个木棍；用带容器物品的测试 Item 验证输出被删除；手动向 OreDictionary 注册 `plankWood` 后验证归一为 `Blocks.planks`。

再添加下列命名测试用例并固定预期：

- `single output assembler recipe is reversible`：单输出、非工具、非矿石、无拆包机配方时返回可生成结果。
- `tool circuit ore and unpacker recipes are blocked`：四类输入分别被 `shouldDisassembleItemStack` 拒绝。
- `cheapest circuit wins`：同等级多个电路候选只保留材料成本最低者。
- `wildcard metadata is normalized`：通配 metadata 输出被展开或统一为有效的具体堆栈。
- `invalid and empty outputs are discarded`：`null`、无效堆栈及 `stackSize <= 0` 不进入 RecipeMap。
- `multiple assembler routes use the cheapest component set`：同一输出的两个装配方案传入 `handleRecipeTransformation` 后选取较便宜材料，且保留首个反向配方的时长与 EU/t。
- `captured shaped and shapeless recipes reverse safely`：两种 `CapturedRecipe.toReversed()` 均产生单输入反向配方；`Optional.empty()` 计入过滤而不计入失败。

- [ ] **Step 2：运行测试确认失败**

Run: `.\gradlew.bat test --tests "*.DisassemblerRecipeServiceTest" --no-configuration-cache`

Expected: FAIL，服务尚不存在。

- [ ] **Step 3：移植上游算法**

以 `D:/Code/gtnh-no-nerf-upstream/src/main/kotlin/cn/elytra/mod/gtnn/modules/disassembler/DisassemblerHelper.kt` 为唯一算法来源，移植以下函数及常量，包名改为 `com.homeftw.gtnhdisassembler.recipe`：

```text
alwaysReplace
oreDictReplace
handleRecipeTransformation
replaceCheaperOrNull -> cheaperMaterial
replaceAnyOrNull -> nonAnyMaterial
getUnprocessedMaterials -> unprocessedMaterial
getCheapestCircuitOrNull
handleUnification
handleWildcard
handleContainerItem
inputBlacklist
outputHardOverride
shouldDisassemble
shouldDisassembleItemStack
isCircuit
hasUnpackerRecipe
isOre
getReversedRecipe
handleGTCraftingRecipe
loadAssemblerRecipesToDisassembler
```

删除 `DEBUG_DISASSEMBLER`、`GeneratedRecipeInfo`、NEI debug index 和 GTNN command 所需映射。日志改用 `GTNHDisassembler.LOGGER`。所有其他判断顺序、材料映射、黑名单条目、`300 tick/30 EUt`、装配机配方时长与 EU/t 继承必须保持不变。

对可选模组黑名单使用 `Mods.X.isModLoaded()` 守卫；只有 `GTUtility.isStackValid(stack)` 时才构造 `GTItemStack`。输出 RecipeMap 改为 `MTEDisassembler.RECIPE_MAP`。

- [ ] **Step 4：添加统计返回值**

```kotlin
package com.homeftw.gtnhdisassembler.recipe

data class RecipeLoadStats(
    val assemblerGenerated: Int,
    val craftingGenerated: Int,
    val filtered: Int,
    val failed: Int,
)
```

`loadAll()` 依次执行装配机导入和 `ReversedRecipeRegistry.drain()`，返回 `RecipeLoadStats`；每次成功 `addTo` 后递增对应计数，过滤和异常分别递增 `filtered`、`failed`。

- [ ] **Step 5：运行策略测试**

Run: `.\gradlew.bat test --tests "*.DisassemblerRecipeServiceTest" --no-configuration-cache`

Expected: 所有过滤、替换和硬覆盖断言 PASS。

- [ ] **Step 6：提交配方服务**

```powershell
git add src/main/kotlin/com/homeftw/gtnhdisassembler/recipe src/test/kotlin/com/homeftw/gtnhdisassembler/recipe
git commit -m "feat: generate safe disassembler recipes"
```

## Task 8：生命周期、语言、许可证和 README

**Files:**
- Create: `src/main/kotlin/com/homeftw/gtnhdisassembler/GTNHDisassembler.kt`
- Modify: `src/main/resources/mcmod.info`
- Create: `src/main/resources/assets/gtnhdisassembler/lang/en_US.lang`
- Create: `src/main/resources/assets/gtnhdisassembler/lang/zh_CN.lang`
- Create: `LICENSE`
- Create: `README.md`

- [ ] **Step 1：实现唯一 FML 入口**

```kotlin
package com.homeftw.gtnhdisassembler

import com.homeftw.gtnhdisassembler.config.DisassemblerConfig
import com.homeftw.gtnhdisassembler.machine.DisassemblerMachineRegistry
import com.homeftw.gtnhdisassembler.recipe.DisassemblerRecipeService
import cpw.mods.fml.common.Loader
import cpw.mods.fml.common.Mod
import cpw.mods.fml.common.event.FMLInitializationEvent
import cpw.mods.fml.common.event.FMLLoadCompleteEvent
import cpw.mods.fml.common.event.FMLPreInitializationEvent
import org.apache.logging.log4j.LogManager

@Mod(
    modid = GTNHDisassembler.MOD_ID,
    name = GTNHDisassembler.MOD_NAME,
    version = Tags.VERSION,
    dependencies = "required-after:forgelin;required-after:gregtech;",
    modLanguageAdapter = "net.shadowfacts.forgelin.KotlinAdapter",
)
object GTNHDisassembler {
    const val MOD_ID = "gtnhdisassembler"
    const val MOD_NAME = "GTNH Disassembler"
    @JvmField val LOGGER = LogManager.getLogger(MOD_NAME)

    @Mod.EventHandler
    fun preInit(event: FMLPreInitializationEvent) {
        check(!Loader.isModLoaded("gtnn")) {
            "GTNH Disassembler cannot be loaded together with GTNH-NO-NERF (gtnn)"
        }
        DisassemblerConfig.load(event.suggestedConfigurationFile)
    }

    @Mod.EventHandler
    fun init(event: FMLInitializationEvent) {
        if(DisassemblerConfig.enabled) {
            DisassemblerMachineRegistry.register(DisassemblerConfig.mteIdBase)
        }
    }

    @Mod.EventHandler
    fun loadComplete(event: FMLLoadCompleteEvent) {
        if(!DisassemblerConfig.enabled) return
        val stats = DisassemblerRecipeService.loadAll()
        LOGGER.info(
            "loaded disassembler recipes: assembler={}, crafting={}, filtered={}, failed={}",
            stats.assemblerGenerated,
            stats.craftingGenerated,
            stats.filtered,
            stats.failed,
        )
    }
}
```

- [ ] **Step 2：添加资源文本**

`en_US.lang`：

```properties
gtnhdisassembler.recipe.disassembler=GTNH Disassembler
```

`zh_CN.lang`：

```properties
gtnhdisassembler.recipe.disassembler=GTNH 拆解机
```

- [ ] **Step 3：补齐元数据与许可证**

`mcmod.info` 描述必须是 `Standalone GTNH disassemblers extracted and adapted from GTNH-NO-NERF.`，作者列表包含 `HOMEFTW`，credits 包含 `Taskeren / ElytraServers`。

`LICENSE` 原样复制上游 MIT 文件 `D:/Code/gtnh-no-nerf-upstream/LICENSE`，不得删除 `Copyright (c) 2025 Taskeren`。

README 必须列出目标版本、安装方法、`enableDisassembler`、`mteIdBase`、默认 ID `31900–31911`、不兼容 `gtnn`、上游链接和 MIT 归属。

- [ ] **Step 4：编译和运行全部单元测试**

Run:

```powershell
.\gradlew.bat spotlessApply --no-configuration-cache
.\gradlew.bat test --no-configuration-cache
```

Expected: Spotless 无剩余改动；全部测试 PASS。

- [ ] **Step 5：提交完整模组入口和文档**

```powershell
git add src LICENSE README.md
git commit -m "feat: wire standalone disassembler lifecycle"
```

## Task 9：完整构建与客户端烟雾测试

**Files:**
- Modify: `log.md`
- Modify: `ToDOLIST.md`
- Modify: `context.md`

- [ ] **Step 1：运行格式检查**

Run: `.\gradlew.bat spotlessCheck --no-configuration-cache`

Expected: `BUILD SUCCESSFUL`。

- [ ] **Step 2：运行全部测试**

Run: `.\gradlew.bat test --no-configuration-cache`

Expected: 所有配置、命名、注册、配方策略和 Mixin 契约测试 PASS。

- [ ] **Step 3：构建发布 JAR**

Run: `.\gradlew.bat build --no-configuration-cache`

Expected: `BUILD SUCCESSFUL`，`build/libs` 中只有主 JAR、sources JAR 和 dev JAR；主 JAR 文件名包含 `0.1.0-dev`。

- [ ] **Step 4：启动开发客户端**

Run: `.\gradlew.bat runClient --no-configuration-cache`

Expected: 客户端到达主菜单。`run/logs/latest.log` 中至少一行匹配以下正则（装配机和合成来源都必须生成至少一条配方，过滤数允许为零，失败数必须为零）：

```text
loaded disassembler recipes: assembler=[1-9][0-9]*, crafting=[1-9][0-9]*, filtered=[0-9]+, failed=0
```

并且不得包含：

```text
MixinApplyError
InjectionError
Critical injection failure
GregTech MTE ID 319
```

- [ ] **Step 5：检查 JAR 内容**

Run:

```powershell
jar tf (Get-ChildItem build\libs\*0.1.0-dev*.jar | Where-Object { $_.Name -notmatch 'dev|sources' } | Select-Object -First 1).FullName
```

Expected: 只包含 `com/homeftw/gtnhdisassembler/`、Mixin 配置、语言文件、`mcmod.info` 和许可证元数据；不包含 `cn/elytra/mod/gtnn`。

- [ ] **Step 6：同步三份中文记录**

在 `log.md` 顶部添加构建与客户端验证结果；把 `ToDOLIST.md` 当前计划移动到已完成；把 `context.md` 更新为 12 台机器、MTE ID、RecipeMap、配置、Mixin、测试和最终 JAR 的事实清单。使用 UTF-8 无 BOM，并执行：

```powershell
rg -n "锛|鐨|閿|�|\?\?" log.md ToDOLIST.md context.md
```

Expected: 无输出。

- [ ] **Step 7：最终检查和提交**

Run:

```powershell
git diff --check
git status --short
```

只暂存实现相关源码、资源和三份记录，不提交 `run/`、截图、Gradle 缓存或临时日志。

```powershell
git add log.md ToDOLIST.md context.md
git commit -m "docs: record verified disassembler build"
```

Expected: 工作区干净，最近提交对应每个独立任务，`build/libs` 中存在已验证的可安装 JAR。
