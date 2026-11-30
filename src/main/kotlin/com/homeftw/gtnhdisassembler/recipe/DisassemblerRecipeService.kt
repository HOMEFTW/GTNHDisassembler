package com.homeftw.gtnhdisassembler.recipe

import com.homeftw.gtnhdisassembler.GTNHDisassembler
import com.homeftw.gtnhdisassembler.machine.MTEDisassembler
import gregtech.api.enums.GTValues
import gregtech.api.enums.ItemList
import gregtech.api.enums.Materials
import gregtech.api.enums.Mods
import gregtech.api.enums.OrePrefixes
import gregtech.api.items.MetaGeneratedTool
import gregtech.api.objects.GTItemStack
import gregtech.api.objects.ItemData
import gregtech.api.recipe.RecipeMaps
import gregtech.api.util.GTModHandler
import gregtech.api.util.GTOreDictUnificator
import gregtech.api.util.GTRecipe
import gregtech.api.util.GTUtility
import ic2.api.item.IC2Items
import kotlin.math.min
import net.minecraft.init.Blocks
import net.minecraft.init.Items
import net.minecraft.item.ItemStack
import net.minecraftforge.oredict.OreDictionary

object DisassemblerRecipeService {
  internal data class AssemblerRecipe(
      val inputs: Array<ItemStack>,
      val outputs: Array<ItemStack>,
      val duration: Int,
      val eut: Int,
  )

  internal data class ReversedCraftingRecipe(
      val inputs: Array<ItemStack>,
      val outputs: Array<ItemStack>,
  )

  internal data class GeneratedRecipe(
      val input: ItemStack,
      val outputs: List<ItemStack>,
      val duration: Int,
      val eut: Int,
      val description: String,
  )

  internal data class BatchStats(val generated: Int, val filtered: Int, val failed: Int)

  internal enum class StandardStackKey {
    TRAPPED_CHEST,
    CHEST,
    PLANKS,
    COBBLESTONE,
    DIAMOND,
    LOG,
    STICK,
    SAPLING,
    TORCH,
    CIRCUIT_NAND_CHIP,
    CIRCUIT_MICROPROCESSOR,
    CIRCUIT_GOOD,
    CIRCUIT_ADVANCED,
    CIRCUIT_DATA,
    CIRCUIT_MASTER,
    CIRCUIT_QUANTUM_MAINFRAME,
    CIRCUIT_CRYSTAL_MAINFRAME,
    CIRCUIT_WETWARE_MAINFRAME,
    CIRCUIT_BIO_MAINFRAME,
    COIL_SUPERCONDUCTOR,
    GRAPHENE_DUST,
    VACUUM_TUBE,
    SCHEMATIC,
    RAIL_TRACK_0,
    RAIL_TRACK_736,
    RAIL_TRACK_816,
    RAIL_MACHINE_ALPHA_14,
    IC2_MIXED_METAL_INGOT,
    TRANSFORMER_MV_LV,
    IC2_BLOCK_ELECTRIC_3,
    TRANSFORMER_HV_MV,
    IC2_BLOCK_ELECTRIC_4,
    TRANSFORMER_EV_HV,
    IC2_BLOCK_ELECTRIC_5,
    TRANSFORMER_IV_EV,
    IC2_BLOCK_ELECTRIC_6,
    AE2_MULTIPART_36,
    AE2_MULTIPART_536,
    GOODGEN_RADIATION_PLATE,
  }

  internal interface RecipeRuntime {
    fun isStackValid(stack: ItemStack?): Boolean

    fun stacksEqual(first: ItemStack?, second: ItemStack?, ignoreNbt: Boolean = false): Boolean

    fun stackKey(stack: ItemStack): Any

    fun itemData(stack: ItemStack): ItemData?

    fun unified(prefix: OrePrefixes, material: Materials, amount: Long): ItemStack?

    fun standardStack(key: StandardStackKey): ItemStack?

    fun isTool(stack: ItemStack): Boolean

    fun associationPrefix(stack: ItemStack): OrePrefixes?

    fun oreNames(stack: ItemStack): Iterable<String>

    fun hasUnpackerRecipe(stack: ItemStack): Boolean

    fun unificationLookup(stack: ItemStack?): ItemStack?

    fun reverse(recipe: ReversedRecipeRegistry.CapturedRecipe): ReversedCraftingRecipe?
  }

  private enum class RecipeResult {
    GENERATED,
    FILTERED,
    FAILED,
  }

  private val alwaysReplace = listOf(StandardStackKey.TRAPPED_CHEST to StandardStackKey.CHEST)

  private val oreDictReplace =
      listOf(
          "plankWood" to StandardStackKey.PLANKS,
          "stoneCobble" to StandardStackKey.COBBLESTONE,
          "gemDiamond" to StandardStackKey.DIAMOND,
          "logWood" to StandardStackKey.LOG,
          "stickWood" to StandardStackKey.STICK,
          "treeSapling" to StandardStackKey.SAPLING,
      )

  private val inputBlacklist =
      listOf(
          StandardStackKey.COIL_SUPERCONDUCTOR,
          StandardStackKey.GRAPHENE_DUST,
          StandardStackKey.VACUUM_TUBE,
          StandardStackKey.SCHEMATIC,
          StandardStackKey.RAIL_TRACK_0,
          StandardStackKey.RAIL_TRACK_736,
          StandardStackKey.RAIL_TRACK_816,
          StandardStackKey.RAIL_MACHINE_ALPHA_14,
          StandardStackKey.IC2_MIXED_METAL_INGOT,
          StandardStackKey.TRANSFORMER_MV_LV,
          StandardStackKey.IC2_BLOCK_ELECTRIC_3,
          StandardStackKey.TRANSFORMER_HV_MV,
          StandardStackKey.IC2_BLOCK_ELECTRIC_4,
          StandardStackKey.TRANSFORMER_EV_HV,
          StandardStackKey.IC2_BLOCK_ELECTRIC_5,
          StandardStackKey.TRANSFORMER_IV_EV,
          StandardStackKey.IC2_BLOCK_ELECTRIC_6,
          StandardStackKey.AE2_MULTIPART_36,
          StandardStackKey.AE2_MULTIPART_536,
          StandardStackKey.GOODGEN_RADIATION_PLATE,
      )

  private const val OVERRIDE_EUT = 30
  private const val OVERRIDE_DURATION = 600
  private const val CRAFTING_EUT = 30
  private const val CRAFTING_DURATION = 300

  private object ProductionRuntime : RecipeRuntime {
    override fun isStackValid(stack: ItemStack?): Boolean = GTUtility.isStackValid(stack)

    override fun stacksEqual(
        first: ItemStack?,
        second: ItemStack?,
        ignoreNbt: Boolean,
    ): Boolean = GTUtility.areStacksEqual(first, second, ignoreNbt)

    override fun stackKey(stack: ItemStack): Any = GTItemStack(stack)

    override fun itemData(stack: ItemStack): ItemData? = GTOreDictUnificator.getItemData(stack)

    override fun unified(prefix: OrePrefixes, material: Materials, amount: Long): ItemStack? =
        GTOreDictUnificator.get(prefix, material, amount)

    override fun standardStack(key: StandardStackKey): ItemStack? =
        when (key) {
          StandardStackKey.TRAPPED_CHEST ->
              ItemStack(Blocks.trapped_chest, 1, OreDictionary.WILDCARD_VALUE)
          StandardStackKey.CHEST -> ItemStack(Blocks.chest, 1, OreDictionary.WILDCARD_VALUE)
          StandardStackKey.PLANKS -> ItemStack(Blocks.planks)
          StandardStackKey.COBBLESTONE -> ItemStack(Blocks.cobblestone)
          StandardStackKey.DIAMOND -> ItemStack(Items.diamond)
          StandardStackKey.LOG -> ItemStack(Blocks.log)
          StandardStackKey.STICK -> ItemStack(Items.stick)
          StandardStackKey.SAPLING -> ItemStack(Blocks.sapling)
          StandardStackKey.TORCH -> ItemStack(Blocks.torch, 6)
          StandardStackKey.CIRCUIT_NAND_CHIP -> ItemList.NandChip.get(1)
          StandardStackKey.CIRCUIT_MICROPROCESSOR -> ItemList.Circuit_Microprocessor.get(1)
          StandardStackKey.CIRCUIT_GOOD -> ItemList.Circuit_Good.get(1)
          StandardStackKey.CIRCUIT_ADVANCED -> ItemList.Circuit_Advanced.get(1)
          StandardStackKey.CIRCUIT_DATA -> ItemList.Circuit_Data.get(1)
          StandardStackKey.CIRCUIT_MASTER -> ItemList.Circuit_Master.get(1)
          StandardStackKey.CIRCUIT_QUANTUM_MAINFRAME -> ItemList.Circuit_Quantummainframe.get(1)
          StandardStackKey.CIRCUIT_CRYSTAL_MAINFRAME -> ItemList.Circuit_Crystalmainframe.get(1)
          StandardStackKey.CIRCUIT_WETWARE_MAINFRAME -> ItemList.Circuit_Wetwaremainframe.get(1)
          StandardStackKey.CIRCUIT_BIO_MAINFRAME -> ItemList.Circuit_Biomainframe.get(1)
          StandardStackKey.COIL_SUPERCONDUCTOR -> ItemList.Casing_Coil_Superconductor.get(1)
          StandardStackKey.GRAPHENE_DUST -> Materials.Graphene.getDust(1)
          StandardStackKey.VACUUM_TUBE -> ItemList.Circuit_Parts_Vacuum_Tube.get(1)
          StandardStackKey.SCHEMATIC -> ItemList.Schematic.get(1)
          StandardStackKey.RAIL_TRACK_0 -> railcraftStack("track", 0)
          StandardStackKey.RAIL_TRACK_736 -> railcraftStack("track", 736)
          StandardStackKey.RAIL_TRACK_816 -> railcraftStack("track", 816)
          StandardStackKey.RAIL_MACHINE_ALPHA_14 -> railcraftStack("machine.alpha", 14)
          StandardStackKey.IC2_MIXED_METAL_INGOT ->
              if (Mods.IndustrialCraft2.isModLoaded) IC2Items.getItem("mixedMetalIngot") else null
          StandardStackKey.TRANSFORMER_MV_LV -> ItemList.Transformer_MV_LV.get(1L)
          StandardStackKey.IC2_BLOCK_ELECTRIC_3 -> industrialCraftStack(3)
          StandardStackKey.TRANSFORMER_HV_MV -> ItemList.Transformer_HV_MV.get(1L)
          StandardStackKey.IC2_BLOCK_ELECTRIC_4 -> industrialCraftStack(4)
          StandardStackKey.TRANSFORMER_EV_HV -> ItemList.Transformer_EV_HV.get(1L)
          StandardStackKey.IC2_BLOCK_ELECTRIC_5 -> industrialCraftStack(5)
          StandardStackKey.TRANSFORMER_IV_EV -> ItemList.Transformer_IV_EV.get(1L)
          StandardStackKey.IC2_BLOCK_ELECTRIC_6 -> industrialCraftStack(6)
          StandardStackKey.AE2_MULTIPART_36 -> appliedEnergisticsStack(36)
          StandardStackKey.AE2_MULTIPART_536 -> appliedEnergisticsStack(536)
          StandardStackKey.GOODGEN_RADIATION_PLATE ->
              if (Mods.GoodGenerator.isModLoaded) {
                GTModHandler.getModItem(Mods.GoodGenerator.ID, "radiationProtectionPlate", 1L, 0)
              } else {
                null
              }
        }

    override fun isTool(stack: ItemStack): Boolean = stack.item is MetaGeneratedTool

    override fun associationPrefix(stack: ItemStack): OrePrefixes? =
        GTOreDictUnificator.getAssociation(stack)?.mPrefix

    override fun oreNames(stack: ItemStack): Iterable<String> =
        OreDictionary.getOreIDs(stack).map(OreDictionary::getOreName)

    override fun hasUnpackerRecipe(stack: ItemStack): Boolean =
        RecipeMaps.unpackagerRecipes.findRecipeQuery().items(stack).find() != null

    override fun unificationLookup(stack: ItemStack?): ItemStack? = GTOreDictUnificator.get(stack)

    override fun reverse(recipe: ReversedRecipeRegistry.CapturedRecipe): ReversedCraftingRecipe? =
        recipe.toReversed().orElse(null)?.let { ReversedCraftingRecipe(it.mInputs, it.mOutputs) }

    private fun railcraftStack(name: String, metadata: Int): ItemStack? =
        if (Mods.Railcraft.isModLoaded) {
          GTModHandler.getModItem(Mods.Railcraft.ID, name, 1L, metadata)
        } else {
          null
        }

    private fun industrialCraftStack(metadata: Int): ItemStack? =
        if (Mods.IndustrialCraft2.isModLoaded) {
          GTModHandler.getModItem(Mods.IndustrialCraft2.ID, "blockElectric", 1L, metadata)
        } else {
          null
        }

    private fun appliedEnergisticsStack(metadata: Int): ItemStack? =
        if (Mods.AppliedEnergistics2.isModLoaded) {
          GTModHandler.getModItem(Mods.AppliedEnergistics2.ID, "item.ItemMultiPart", 1L, metadata)
        } else {
          null
        }
  }

  fun loadAll(): RecipeLoadStats {
    val assembler = loadAssemblerRecipesToDisassembler()
    val crafting =
        loadCapturedRecipes(ReversedRecipeRegistry.drain(), ::addGeneratedRecipe, ProductionRuntime)
    return RecipeLoadStats(
        assemblerGenerated = assembler.generated,
        craftingGenerated = crafting.generated,
        filtered = assembler.filtered + crafting.filtered,
        failed = assembler.failed + crafting.failed,
    )
  }

  internal fun loadAll(
      assemblerRecipes: Collection<AssemblerRecipe>,
      capturedRecipes: List<ReversedRecipeRegistry.CapturedRecipe>,
      recipeSink: (GeneratedRecipe) -> Boolean,
      runtime: RecipeRuntime,
  ): RecipeLoadStats {
    val assembler = loadAssemblerRecipesToDisassembler(assemblerRecipes, recipeSink, runtime)
    val crafting = loadCapturedRecipes(capturedRecipes, recipeSink, runtime)
    return RecipeLoadStats(
        assemblerGenerated = assembler.generated,
        craftingGenerated = crafting.generated,
        filtered = assembler.filtered + crafting.filtered,
        failed = assembler.failed + crafting.failed,
    )
  }

  internal fun loadAssemblerRecipesToDisassembler(): BatchStats =
      loadRawAssemblerRecipesToDisassembler(
          RecipeMaps.assemblerRecipes.allRecipes,
          ::addGeneratedRecipe,
          ProductionRuntime,
      )

  internal fun loadRawAssemblerRecipesToDisassembler(
      sourceRecipes: Iterable<GTRecipe>,
      recipeSink: (GeneratedRecipe) -> Boolean,
      runtime: RecipeRuntime,
  ): BatchStats {
    var conversionFailures = 0
    val convertedRecipes =
        sourceRecipes.mapNotNull { recipe ->
          try {
            recipe.toAssemblerRecipe()
          } catch (exception: Exception) {
            if (exception is ArrayIndexOutOfBoundsException) throw exception
            conversionFailures++
            GTNHDisassembler.LOGGER.warn("failed to convert raw assembler recipe", exception)
            null
          }
        }
    val stats = loadAssemblerRecipesToDisassembler(convertedRecipes, recipeSink, runtime)
    return stats.copy(failed = stats.failed + conversionFailures)
  }

  internal fun loadAssemblerRecipesToDisassembler(
      sourceRecipes: Collection<AssemblerRecipe>,
      recipeSink: (GeneratedRecipe) -> Boolean,
      runtime: RecipeRuntime,
  ): BatchStats {
    var filtered = 0
    var generated = 0
    var failed = 0
    val assemblerRecipes =
        sourceRecipes
            .filter {
              val accepted =
                  it.outputs.size == 1 &&
                      runtime.isStackValid(it.outputs[0]) &&
                      shouldDisassemble(it.outputs, runtime)
              if (!accepted) filtered++
              accepted
            }
            .groupBy { runtime.stackKey(it.outputs[0]) }
            .mapValues { (_, recipes) -> recipes.map(::getReversedRecipe) }

    GTNHDisassembler.LOGGER.info(
        "loading reversed assembler recipes, total: {}", assemblerRecipes.size)

    for (recipes in assemblerRecipes.values) {
      try {
        val first = recipes.first()
        val reversedInput = first.inputs.single()
        val hardOverride = hardOverrideFor(reversedInput, runtime)
        val generatedRecipe =
            if (hardOverride != null) {
              GeneratedRecipe(
                  input = reversedInput,
                  outputs = hardOverride,
                  duration = OVERRIDE_DURATION,
                  eut = OVERRIDE_EUT,
                  description = "Generated from Assembler Recipe (Hard-overriden)",
              )
            } else {
              GeneratedRecipe(
                  input = reversedInput,
                  outputs =
                      discardInvalidOutputs(
                          handleRecipeTransformation(
                              first.outputs, recipes.drop(1).map { it.outputs }.toSet(), runtime),
                          runtime),
                  duration = first.duration,
                  eut = first.eut,
                  description = "Generated from Assembler Recipe",
              )
            }

        if (generatedRecipe.outputs.isEmpty()) {
          filtered++
          continue
        }
        if (recipeSink(generatedRecipe)) generated++ else filtered++
      } catch (exception: Exception) {
        failed++
        logAssemblerFailure(recipes, exception)
        if (exception is ArrayIndexOutOfBoundsException) throw exception
      }
    }

    return BatchStats(generated, filtered, failed)
  }

  fun handleGTCraftingRecipe(recipe: ReversedRecipeRegistry.CapturedRecipe): Boolean =
      handleGTCraftingRecipe(recipe, ::addGeneratedRecipe) == RecipeResult.GENERATED

  fun handleRecipeTransformation(
      outputs: Array<out ItemStack?>,
      outputsInOtherRecipes: Set<Array<ItemStack>>?,
  ): List<ItemStack> = handleRecipeTransformation(outputs, outputsInOtherRecipes, ProductionRuntime)

  internal fun handleRecipeTransformation(
      outputs: Array<out ItemStack?>,
      outputsInOtherRecipes: Set<Array<ItemStack>>?,
      runtime: RecipeRuntime,
  ): List<ItemStack> {
    val transformed = arrayOfNulls<ItemStack>(outputs.size)

    outputSlots@ for ((index, itemInSlot) in outputs.withIndex()) {
      if (!runtime.isStackValid(itemInSlot)) continue
      val itemData: ItemData? = runtime.itemData(itemInSlot!!)
      if (itemData == null ||
          itemData.mMaterial == null ||
          itemData.mMaterial.mMaterial == null ||
          itemData.mPrefix == null) {
        transformed[index] = itemInSlot
        continue
      }

      val material = itemData.mMaterial.mMaterial
      if (outputsInOtherRecipes != null) {
        for (otherOutputs in outputsInOtherRecipes) {
          if (index !in otherOutputs.indices) continue
          if (!runtime.isStackValid(otherOutputs[index])) continue
          val otherData = runtime.itemData(otherOutputs[index])
          if (otherData != null &&
              otherData.mMaterial != null &&
              otherData.mMaterial.mMaterial != null &&
              otherData.mPrefix == itemData.mPrefix) {
            val cheaper = cheaperMaterial(material, otherData.mMaterial.mMaterial)
            if (cheaper != null) {
              transformed[index] =
                  runtime.unified(
                      itemData.mPrefix,
                      cheaper,
                      itemInSlot!!.stackSize.toLong(),
                  )
              continue@outputSlots
            }

            val nonAny = nonAnyMaterial(material)
            if (nonAny != null) {
              transformed[index] =
                  runtime.unified(
                      itemData.mPrefix,
                      nonAny,
                      itemInSlot!!.stackSize.toLong(),
                  )
              continue@outputSlots
            }
          }
        }
      }

      val unprocessed = unprocessedMaterial(material)
      if (unprocessed != null) {
        transformed[index] =
            runtime.unified(
                itemData.mPrefix,
                unprocessed,
                itemInSlot!!.stackSize.toLong(),
            )
      }

      if (itemData.mPrefix == OrePrefixes.circuit) {
        val circuit = getCheapestCircuitOrNull(material, runtime)
        if (circuit != null) {
          circuit.stackSize = itemInSlot!!.stackSize
          transformed[index] = circuit
        }
      }
    }

    for ((index, itemInSlot) in outputs.withIndex()) {
      if (!runtime.isStackValid(itemInSlot)) continue
      if (transformed[index] == null) transformed[index] = itemInSlot

      if (runtime.stacksEqual(transformed[index], itemInSlot)) {
        transformed[index]!!.stackSize = min(transformed[index]!!.stackSize, itemInSlot!!.stackSize)
      }

      alwaysReplacement(transformed[index]!!, runtime)?.let { transformed[index] = it }

      transformed[index] = handleUnification(transformed[index], runtime)
      transformed[index] = handleWildcard(transformed[index])
      transformed[index] = handleContainerItem(transformed[index])
    }

    return transformed.filterNotNull()
  }

  internal fun cheaperMaterial(first: Materials, second: Materials): Materials? {
    if (first == second) return null
    return when {
      first == Materials.Aluminium && second == Materials.Iron -> second
      first == Materials.Steel && second == Materials.Iron -> second
      first == Materials.WroughtIron && second == Materials.Iron -> second
      first == Materials.Aluminium && second == Materials.WroughtIron -> Materials.Iron
      first == Materials.Aluminium && second == Materials.Steel -> second
      first == Materials.Polytetrafluoroethylene && second == Materials.Polyethylene -> second
      first == Materials.Polybenzimidazole && second == Materials.Polyethylene -> second
      first == Materials.Polystyrene && second == Materials.Polyethylene -> second
      first == Materials.RubberSilicone && second == Materials.Polyethylene -> second
      (first == Materials.NetherQuartz || first == Materials.CertusQuartz) &&
          second == Materials.Quartzite -> second
      first == Materials.Polyethylene && second == Materials.Wood -> second
      first == Materials.Diamond && second == Materials.Glass -> second
      else -> null
    }
  }

  internal fun nonAnyMaterial(first: Materials): Materials? =
      when {
        first.mOreReRegistrations.stream().anyMatch { it == Materials.AnyIron } -> Materials.Iron
        first.mOreReRegistrations.stream().anyMatch { it == Materials.AnyCopper } ->
            Materials.Copper
        first.mOreReRegistrations.stream().anyMatch { it == Materials.AnyRubber } ->
            Materials.Rubber
        first.mOreReRegistrations.stream().anyMatch { it == Materials.AnyBronze } ->
            Materials.Bronze
        first.mOreReRegistrations.stream().anyMatch { it == Materials.AnySyntheticRubber } ->
            Materials.Rubber
        else -> null
      }

  internal fun unprocessedMaterial(first: Materials): Materials? =
      when (first) {
        Materials.SteelMagnetic -> Materials.Steel
        Materials.IronMagnetic -> Materials.Iron
        Materials.NeodymiumMagnetic -> Materials.Neodymium
        Materials.SamariumMagnetic -> Materials.Samarium
        Materials.AnnealedCopper -> Materials.Copper
        else -> null
      }

  internal fun isOrePrefixBlocked(prefix: OrePrefixes?): Boolean =
      prefix == OrePrefixes.ore ||
          prefix == OrePrefixes.crushed ||
          prefix == OrePrefixes.crushedCentrifuged ||
          prefix == OrePrefixes.crushedPurified

  internal fun hardOverrideFor(input: ItemStack, runtime: RecipeRuntime): List<ItemStack>? {
    if (!matchesStandardStack(input, StandardStackKey.TORCH, runtime)) return null
    val replacement = runtime.standardStack(StandardStackKey.STICK)
    return if (runtime.isStackValid(replacement)) listOf(replacement!!.copy()) else null
  }

  internal fun discardInvalidOutputs(
      outputs: Iterable<ItemStack?>,
      runtime: RecipeRuntime = ProductionRuntime,
  ): List<ItemStack> =
      outputs.filterNotNull().filter { runtime.isStackValid(it) && it.stackSize > 0 }

  internal fun copyRawItemStacks(stacks: Array<out ItemStack?>): Array<ItemStack> =
      stacks.mapNotNull { it?.copy() }.toTypedArray()

  private fun getCheapestCircuitOrNull(
      material: Materials,
      runtime: RecipeRuntime,
  ): ItemStack? =
      when (material) {
        Materials.ULV -> StandardStackKey.CIRCUIT_NAND_CHIP
        Materials.LV -> StandardStackKey.CIRCUIT_MICROPROCESSOR
        Materials.MV -> StandardStackKey.CIRCUIT_GOOD
        Materials.HV -> StandardStackKey.CIRCUIT_ADVANCED
        Materials.EV -> StandardStackKey.CIRCUIT_DATA
        Materials.LuV -> StandardStackKey.CIRCUIT_MASTER
        Materials.ZPM -> StandardStackKey.CIRCUIT_QUANTUM_MAINFRAME
        Materials.UV -> StandardStackKey.CIRCUIT_CRYSTAL_MAINFRAME
        Materials.UHV -> StandardStackKey.CIRCUIT_WETWARE_MAINFRAME
        Materials.UEV -> StandardStackKey.CIRCUIT_BIO_MAINFRAME
        else -> null
      }?.let(runtime::standardStack)

  private fun handleUnification(stack: ItemStack?, runtime: RecipeRuntime): ItemStack? {
    if (stack != null) {
      for (oreName in runtime.oreNames(stack)) {
        val replacementKey = oreDictReplace.firstOrNull { it.first == oreName }?.second ?: continue
        val replacement = runtime.standardStack(replacementKey)
        if (runtime.isStackValid(replacement)) {
          return replacement!!.copy().also { it.stackSize = stack.stackSize }
        }
      }
    }
    return runtime.unificationLookup(stack)
  }

  private fun alwaysReplacement(stack: ItemStack, runtime: RecipeRuntime): ItemStack? =
      alwaysReplace.firstNotNullOfOrNull { (matcherKey, replacementKey) ->
        if (matchesStandardStack(stack, matcherKey, runtime)) {
          runtime.standardStack(replacementKey)?.takeIf(runtime::isStackValid)?.copy()?.also {
            it.stackSize = stack.stackSize
          }
        } else {
          null
        }
      }

  private fun matchesStandardStack(
      stack: ItemStack,
      key: StandardStackKey,
      runtime: RecipeRuntime,
  ): Boolean {
    val standardStack = runtime.standardStack(key)
    return runtime.isStackValid(standardStack) && runtime.stacksEqual(stack, standardStack, true)
  }

  private fun handleWildcard(stack: ItemStack?): ItemStack? {
    if (stack != null &&
        stack.itemDamage == OreDictionary.WILDCARD_VALUE &&
        !stack.item.isDamageable) {
      stack.itemDamage = 0
    }
    return stack
  }

  private fun handleContainerItem(stack: ItemStack?): ItemStack? {
    if (stack != null && stack.item.hasContainerItem(stack)) return null
    return stack
  }

  private fun shouldDisassemble(stacks: Array<ItemStack>, runtime: RecipeRuntime): Boolean =
      stacks.size == 1 && shouldDisassembleItemStack(stacks[0], runtime)

  internal fun shouldDisassembleItemStack(
      stack: ItemStack?,
      runtime: RecipeRuntime = ProductionRuntime,
  ): Boolean {
    if (stack == null || !runtime.isStackValid(stack)) return false
    if (runtime.isTool(stack)) return false
    if (runtime.associationPrefix(stack) == OrePrefixes.circuit) return false
    if (isOrePrefixBlocked(runtime.associationPrefix(stack))) return false
    if (runtime.hasUnpackerRecipe(stack)) return false
    if (inputBlacklist.any { matchesStandardStack(stack, it, runtime) }) return false
    return true
  }

  internal fun getReversedRecipe(recipe: AssemblerRecipe): AssemblerRecipe =
      AssemblerRecipe(
          inputs = recipe.outputs,
          outputs = recipe.inputs,
          duration = recipe.duration,
          eut = recipe.eut,
      )

  private fun loadCapturedRecipes(
      recipes: List<ReversedRecipeRegistry.CapturedRecipe>,
      recipeSink: (GeneratedRecipe) -> Boolean,
      runtime: RecipeRuntime,
  ): BatchStats {
    var generated = 0
    var filtered = 0
    var failed = 0
    for (recipe in recipes) {
      when (handleGTCraftingRecipe(recipe, recipeSink, runtime)) {
        RecipeResult.GENERATED -> generated++
        RecipeResult.FILTERED -> filtered++
        RecipeResult.FAILED -> failed++
      }
    }
    return BatchStats(generated, filtered, failed)
  }

  private fun handleGTCraftingRecipe(
      recipe: ReversedRecipeRegistry.CapturedRecipe,
      recipeSink: (GeneratedRecipe) -> Boolean,
      runtime: RecipeRuntime = ProductionRuntime,
  ): RecipeResult {
    return try {
      val reversedRecipe = runtime.reverse(recipe) ?: return RecipeResult.FILTERED
      if (!shouldDisassemble(reversedRecipe.inputs, runtime)) return RecipeResult.FILTERED
      val generatedRecipe =
          GeneratedRecipe(
              input = reversedRecipe.inputs.single(),
              outputs =
                  discardInvalidOutputs(
                      handleRecipeTransformation(reversedRecipe.outputs, null, runtime), runtime),
              duration = CRAFTING_DURATION,
              eut = CRAFTING_EUT,
              description = "Generated from GT Crafting Recipe",
          )
      if (generatedRecipe.outputs.isEmpty()) return RecipeResult.FILTERED
      if (recipeSink(generatedRecipe)) RecipeResult.GENERATED else RecipeResult.FILTERED
    } catch (exception: Exception) {
      GTNHDisassembler.LOGGER.warn("failed to process captured crafting recipe", exception)
      RecipeResult.FAILED
    }
  }

  private fun addGeneratedRecipe(recipe: GeneratedRecipe): Boolean =
      GTValues.RA.stdBuilder()
          .itemInputs(recipe.input)
          .itemOutputs(*recipe.outputs.toTypedArray())
          .duration(recipe.duration)
          .eut(recipe.eut)
          .setNEIDesc(recipe.description)
          .addTo(MTEDisassembler.RECIPE_MAP)
          .isNotEmpty()

  private fun GTRecipe.toAssemblerRecipe() =
      AssemblerRecipe(
          copyRawItemStacks(mInputs),
          copyRawItemStacks(mOutputs),
          mDuration,
          mEUt,
      )

  private fun logAssemblerFailure(recipes: List<AssemblerRecipe>, exception: Exception) {
    GTNHDisassembler.LOGGER.warn(
        "failed to process assembler recipe; inputs={}, outputs={}",
        recipes.firstOrNull()?.inputs?.contentToString(),
        recipes.firstOrNull()?.outputs?.contentToString(),
        exception,
    )
  }
}
