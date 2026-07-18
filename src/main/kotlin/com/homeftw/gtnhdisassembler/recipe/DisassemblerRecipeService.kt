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

  internal interface RecipeRuntime {
    fun isStackValid(stack: ItemStack?): Boolean

    fun stacksEqual(first: ItemStack?, second: ItemStack?, ignoreNbt: Boolean = false): Boolean

    fun stackKey(stack: ItemStack): Any

    fun itemData(stack: ItemStack): ItemData?

    fun unified(prefix: OrePrefixes, material: Materials, amount: Long): ItemStack?

    fun cheapestCircuit(material: Materials): ItemStack?

    fun alwaysReplacement(stack: ItemStack): ItemStack?

    fun unify(stack: ItemStack?): ItemStack?

    fun hardOverride(input: ItemStack): List<ItemStack>?

    fun isTool(stack: ItemStack): Boolean

    fun associationPrefix(stack: ItemStack): OrePrefixes?

    fun hasUnpackerRecipe(stack: ItemStack): Boolean

    fun isBlacklisted(stack: ItemStack): Boolean

    fun reverse(recipe: ReversedRecipeRegistry.CapturedRecipe): ReversedCraftingRecipe?
  }

  private enum class RecipeResult {
    GENERATED,
    FILTERED,
    FAILED,
  }

  private val alwaysReplace by lazy {
    listOf(
        ItemStack(Blocks.trapped_chest, 1, OreDictionary.WILDCARD_VALUE) to
            ItemStack(Blocks.chest, 1, OreDictionary.WILDCARD_VALUE))
  }

  private val oreDictReplace by lazy {
    listOf(
        "plankWood" to ItemStack(Blocks.planks),
        "stoneCobble" to ItemStack(Blocks.cobblestone),
        "gemDiamond" to ItemStack(Items.diamond),
        "logWood" to ItemStack(Blocks.log),
        "stickWood" to ItemStack(Items.stick),
        "treeSapling" to ItemStack(Blocks.sapling),
    )
  }

  private val inputBlacklist by lazy {
    buildList {
      addIfValid(ItemList.Casing_Coil_Superconductor.get(1))
      addIfValid(Materials.Graphene.getDust(1))
      addIfValid(ItemList.Circuit_Parts_Vacuum_Tube.get(1))
      addIfValid(ItemList.Schematic.get(1))

      if (Mods.Railcraft.isModLoaded) {
        addIfValid(GTModHandler.getModItem(Mods.Railcraft.ID, "track", 1L, 0))
        addIfValid(GTModHandler.getModItem(Mods.Railcraft.ID, "track", 1L, 736))
        addIfValid(GTModHandler.getModItem(Mods.Railcraft.ID, "track", 1L, 816))
        addIfValid(GTModHandler.getModItem(Mods.Railcraft.ID, "machine.alpha", 1L, 14))
      }

      if (Mods.IndustrialCraft2.isModLoaded) {
        addIfValid(IC2Items.getItem("mixedMetalIngot"))
      }

      addIfValid(ItemList.Transformer_MV_LV.get(1L))
      if (Mods.IndustrialCraft2.isModLoaded) {
        addIfValid(GTModHandler.getModItem(Mods.IndustrialCraft2.ID, "blockElectric", 1L, 3))
      }
      addIfValid(ItemList.Transformer_HV_MV.get(1L))
      if (Mods.IndustrialCraft2.isModLoaded) {
        addIfValid(GTModHandler.getModItem(Mods.IndustrialCraft2.ID, "blockElectric", 1L, 4))
      }
      addIfValid(ItemList.Transformer_EV_HV.get(1L))
      if (Mods.IndustrialCraft2.isModLoaded) {
        addIfValid(GTModHandler.getModItem(Mods.IndustrialCraft2.ID, "blockElectric", 1L, 5))
      }
      addIfValid(ItemList.Transformer_IV_EV.get(1L))
      if (Mods.IndustrialCraft2.isModLoaded) {
        addIfValid(GTModHandler.getModItem(Mods.IndustrialCraft2.ID, "blockElectric", 1L, 6))
      }

      if (Mods.AppliedEnergistics2.isModLoaded) {
        addIfValid(
            GTModHandler.getModItem(Mods.AppliedEnergistics2.ID, "item.ItemMultiPart", 1L, 36))
        addIfValid(
            GTModHandler.getModItem(Mods.AppliedEnergistics2.ID, "item.ItemMultiPart", 1L, 536))
      }

      if (Mods.GoodGenerator.isModLoaded) {
        addIfValid(
            GTModHandler.getModItem(Mods.GoodGenerator.ID, "radiationProtectionPlate", 1L, 0))
      }
    }
  }

  private val outputHardOverride by lazy {
    buildList {
      val matcher = ItemStack(Blocks.torch, 6)
      val replacement = ItemStack(Items.stick)
      if (GTUtility.isStackValid(matcher) && GTUtility.isStackValid(replacement)) {
        add(GTItemStack(matcher) to replacement)
      }
    }
  }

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

    override fun cheapestCircuit(material: Materials): ItemStack? =
        getCheapestCircuitOrNull(material)

    override fun alwaysReplacement(stack: ItemStack): ItemStack? =
        alwaysReplace
            .firstOrNull { (matcher, _) -> stacksEqual(stack, matcher, true) }
            ?.second
            ?.copy()

    override fun unify(stack: ItemStack?): ItemStack? = handleUnification(stack)

    override fun hardOverride(input: ItemStack): List<ItemStack>? =
        outputHardOverride
            .firstOrNull { (matcher, _) -> matcher.isStackEqual(input) }
            ?.let { listOf(it.second.copy()) }

    override fun isTool(stack: ItemStack): Boolean = stack.item is MetaGeneratedTool

    override fun associationPrefix(stack: ItemStack): OrePrefixes? =
        GTOreDictUnificator.getAssociation(stack)?.mPrefix

    override fun hasUnpackerRecipe(stack: ItemStack): Boolean =
        RecipeMaps.unpackagerRecipes.findRecipeQuery().items(stack).find() != null

    override fun isBlacklisted(stack: ItemStack): Boolean =
        inputBlacklist.any { stacksEqual(it.toStack(), stack, true) }

    override fun reverse(recipe: ReversedRecipeRegistry.CapturedRecipe): ReversedCraftingRecipe? =
        recipe.toReversed().orElse(null)?.let { ReversedCraftingRecipe(it.mInputs, it.mOutputs) }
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
      loadAssemblerRecipesToDisassembler(
          RecipeMaps.assemblerRecipes.allRecipes.map { it.toAssemblerRecipe() },
          ::addGeneratedRecipe,
          ProductionRuntime,
      )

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

    GTNHDisassembler.LOGGER.info(
        "loading reversed assembler recipes, total: {}", assemblerRecipes.size)

    for (recipes in assemblerRecipes.values) {
      try {
        val first = recipes.first()
        val reversedInput = first.outputs.single()
        val hardOverride = runtime.hardOverride(reversedInput)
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
                              first.inputs, recipes.drop(1).map { it.inputs }.toSet(), runtime),
                          runtime),
                  duration = first.duration,
                  eut = first.eut,
                  description = "Generated from Assembler Recipe",
              )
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
        val circuit = runtime.cheapestCircuit(material)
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

      runtime.alwaysReplacement(transformed[index]!!)?.let { transformed[index] = it }

      transformed[index] = runtime.unify(transformed[index])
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
      first == Materials.NetherQuartz ||
          first == Materials.CertusQuartz && second == Materials.Quartzite -> second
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

  internal fun hardOverrideFor(input: ItemStack, runtime: RecipeRuntime): List<ItemStack>? =
      runtime.hardOverride(input)

  internal fun discardInvalidOutputs(
      outputs: Iterable<ItemStack?>,
      runtime: RecipeRuntime = ProductionRuntime,
  ): List<ItemStack> =
      outputs.filterNotNull().filter { runtime.isStackValid(it) && it.stackSize > 0 }

  internal fun shouldDisassembleItemStackForTests(
      stack: ItemStack?,
      isTool: Boolean,
      prefix: OrePrefixes?,
      hasUnpackerRecipe: Boolean,
  ): Boolean {
    if (stack == null) return false
    if (isTool) return false
    if (prefix == OrePrefixes.circuit) return false
    if (isOrePrefixBlocked(prefix)) return false
    if (hasUnpackerRecipe) return false
    return true
  }

  private fun getCheapestCircuitOrNull(first: Materials): ItemStack? =
      when (first) {
        Materials.ULV -> ItemList.NandChip.get(1)
        Materials.LV -> ItemList.Circuit_Microprocessor.get(1)
        Materials.MV -> ItemList.Circuit_Good.get(1)
        Materials.HV -> ItemList.Circuit_Advanced.get(1)
        Materials.EV -> ItemList.Circuit_Data.get(1)
        Materials.LuV -> ItemList.Circuit_Master.get(1)
        Materials.ZPM -> ItemList.Circuit_Quantummainframe.get(1)
        Materials.SuperconductorUHV -> ItemList.Circuit_Crystalmainframe.get(1)
        Materials.UHV -> ItemList.Circuit_Wetwaremainframe.get(1)
        Materials.UEV -> ItemList.Circuit_Biomainframe.get(1)
        else -> null
      }

  private fun handleUnification(stack: ItemStack?): ItemStack? {
    if (stack != null) {
      oreDictionaryReplacement(
              stack,
              OreDictionary.getOreIDs(stack).map(OreDictionary::getOreName),
              oreDictReplace,
          )
          ?.let {
            return it
          }
    }
    return GTOreDictUnificator.get(stack)
  }

  internal fun oreDictionaryReplacement(
      stack: ItemStack,
      oreNames: Iterable<String>,
      replacements: List<Pair<String, ItemStack>>,
  ): ItemStack? {
    for (oreName in oreNames) {
      for ((matcher, replacement) in replacements) {
        if (oreName == matcher) {
          return replacement.copy().also { it.stackSize = stack.stackSize }
        }
      }
    }
    return null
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

  private fun shouldDisassembleItemStack(stack: ItemStack?, runtime: RecipeRuntime): Boolean {
    if (stack == null || !runtime.isStackValid(stack)) return false
    if (runtime.isTool(stack)) return false
    if (runtime.associationPrefix(stack) == OrePrefixes.circuit) return false
    if (isOrePrefixBlocked(runtime.associationPrefix(stack))) return false
    if (runtime.hasUnpackerRecipe(stack)) return false
    if (runtime.isBlacklisted(stack)) return false
    return true
  }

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

  private fun MutableList<GTItemStack>.addIfValid(stack: ItemStack?) {
    if (GTUtility.isStackValid(stack)) add(GTItemStack(stack))
  }

  private fun GTRecipe.toAssemblerRecipe() =
      AssemblerRecipe(
          mInputs.map(ItemStack::copy).toTypedArray(),
          mOutputs.map(ItemStack::copy).toTypedArray(),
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
