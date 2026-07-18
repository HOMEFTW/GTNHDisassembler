package com.homeftw.gtnhdisassembler.recipe

import gregtech.api.enums.Materials
import gregtech.api.enums.OrePrefixes
import gregtech.api.objects.ItemData
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraftforge.oredict.OreDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DisassemblerRecipeServiceTest {
  @Test
  fun `material replacement policy matches upstream`() {
    assertEquals(
        Materials.Iron,
        DisassemblerRecipeService.cheaperMaterial(Materials.Aluminium, Materials.Iron))
    assertEquals(Materials.Iron, DisassemblerRecipeService.nonAnyMaterial(Materials.WroughtIron))
    assertEquals(
        Materials.Copper, DisassemblerRecipeService.unprocessedMaterial(Materials.AnnealedCopper))
    assertNull(DisassemblerRecipeService.unprocessedMaterial(Materials.Gold))
    assertTrue(DisassemblerRecipeService.isOrePrefixBlocked(OrePrefixes.ore))
    assertTrue(DisassemblerRecipeService.isOrePrefixBlocked(OrePrefixes.crushedPurified))
    assertFalse(DisassemblerRecipeService.isOrePrefixBlocked(OrePrefixes.plate))
  }

  @Test
  fun `torch recipe uses hard override`() {
    val torch = Item()
    val stick = Item()
    val runtime = TestRuntime().apply { hardOverrides += ItemStack(torch, 6) to ItemStack(stick) }

    val outputs =
        requireNotNull(DisassemblerRecipeService.hardOverrideFor(ItemStack(torch, 6), runtime))

    assertEquals(1, outputs.size)
    assertSame(stick, outputs.single().item)
  }

  @Test
  fun `container outputs are deleted`() {
    val containerItem =
        object : Item() {
          override fun hasContainerItem(stack: ItemStack): Boolean = true
        }

    val outputs =
        DisassemblerRecipeService.handleRecipeTransformation(
            arrayOf(ItemStack(containerItem)), null, TestRuntime())

    assertTrue(outputs.isEmpty())
  }

  @Test
  fun `plankWood is unified to vanilla planks`() {
    val registeredPlank = ItemStack(Item(), 3)
    val canonicalPlank = ItemStack(Item())

    val output =
        requireNotNull(
            DisassemblerRecipeService.oreDictionaryReplacement(
                registeredPlank,
                listOf("plankWood"),
                listOf("plankWood" to canonicalPlank),
            ))

    assertSame(canonicalPlank.item, output.item)
    assertEquals(3, output.stackSize)
  }

  @Test
  fun `single output assembler recipe is reversible`() {
    val component = Item()
    val machine = Item()
    val source =
        recipe(
            inputs = arrayOf(ItemStack(component, 3)),
            outputs = arrayOf(ItemStack(machine)),
            duration = 80,
            eut = 24,
        )
    val generated = arrayListOf<DisassemblerRecipeService.GeneratedRecipe>()

    val stats =
        DisassemblerRecipeService.loadAssemblerRecipesToDisassembler(
            listOf(source),
            {
              generated += it
              true
            },
            TestRuntime(),
        )

    assertEquals(1, stats.generated)
    assertEquals(0, stats.filtered)
    assertEquals(0, stats.failed)
    assertSame(machine, generated.single().input.item)
    assertEquals(3, generated.single().outputs.single().stackSize)
    assertEquals(80, generated.single().duration)
    assertEquals(24, generated.single().eut)
  }

  @Test
  fun `tool circuit ore and unpacker recipes are blocked`() {
    val candidate = ItemStack(Item())

    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStackForTests(
            candidate, isTool = true, prefix = null, hasUnpackerRecipe = false))
    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStackForTests(
            candidate, isTool = false, prefix = OrePrefixes.circuit, hasUnpackerRecipe = false))
    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStackForTests(
            candidate, isTool = false, prefix = OrePrefixes.crushed, hasUnpackerRecipe = false))
    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStackForTests(
            candidate, isTool = false, prefix = null, hasUnpackerRecipe = true))
  }

  @Test
  fun `cheapest circuit wins`() {
    val expensiveCircuit = Item()
    val cheapestCircuit = Item()
    val runtime =
        TestRuntime().apply {
          itemData[expensiveCircuit] = ItemData(OrePrefixes.circuit, Materials.LV)
          cheapestCircuits[Materials.LV] = ItemStack(cheapestCircuit)
        }

    val output =
        DisassemblerRecipeService.handleRecipeTransformation(
                arrayOf(ItemStack(expensiveCircuit, 2)), null, runtime)
            .single()

    assertSame(cheapestCircuit, output.item)
    assertEquals(2, output.stackSize)
  }

  @Test
  fun `wildcard metadata is normalized`() {
    val wildcard = ItemStack(Item(), 1, OreDictionary.WILDCARD_VALUE)

    val output =
        DisassemblerRecipeService.handleRecipeTransformation(arrayOf(wildcard), null, TestRuntime())
            .single()

    assertEquals(0, output.itemDamage)
  }

  @Test
  fun `invalid and empty outputs are discarded`() {
    val invalid = ItemStack(null as Item?)
    val empty = ItemStack(Item(), 0)
    val valid = ItemStack(Item(), 2)

    val outputs =
        DisassemblerRecipeService.discardInvalidOutputs(
            listOf(null, invalid, empty, valid), TestRuntime())

    assertEquals(1, outputs.size)
    assertSame(valid.item, outputs.single().item)
  }

  @Test
  fun `multiple assembler routes use the cheapest component set`() {
    val aluminium = Item()
    val iron = Item()
    val machine = Item()
    val runtime =
        TestRuntime().apply {
          itemData[aluminium] = ItemData(OrePrefixes.ingot, Materials.Aluminium)
          itemData[iron] = ItemData(OrePrefixes.ingot, Materials.Iron)
          unified[OrePrefixes.ingot to Materials.Iron] = ItemStack(iron)
        }
    val expensive = recipe(arrayOf(ItemStack(aluminium, 4)), arrayOf(ItemStack(machine)), 160, 96)
    val cheap = recipe(arrayOf(ItemStack(iron, 4)), arrayOf(ItemStack(machine)), 40, 8)
    val generated = arrayListOf<DisassemblerRecipeService.GeneratedRecipe>()

    val stats =
        DisassemblerRecipeService.loadAssemblerRecipesToDisassembler(
            listOf(expensive, cheap),
            {
              generated += it
              true
            },
            runtime,
        )

    assertEquals(1, stats.generated)
    val result = generated.single()
    assertSame(iron, result.outputs.single().item)
    assertEquals(160, result.duration)
    assertEquals(96, result.eut)
  }

  @Test
  fun `captured shaped and shapeless recipes reverse safely`() {
    val iron = Item()
    val redstone = Item()
    val reeds = Item()
    val compass = Item()
    val paper = Item()
    val apple = Item()
    val shaped =
        ReversedRecipeRegistry.Shaped(
            arrayOf(" I ", "IRI", " I ", 'I', ItemStack(iron), 'R', redstone),
            ItemStack(compass),
        )
    val shapeless = ReversedRecipeRegistry.Shapeless(arrayOf(ItemStack(reeds)), ItemStack(paper))
    val empty = ReversedRecipeRegistry.Shaped(emptyArray(), ItemStack(apple))
    val generated = arrayListOf<DisassemblerRecipeService.GeneratedRecipe>()

    val stats =
        DisassemblerRecipeService.loadAll(
            assemblerRecipes = emptyList(),
            capturedRecipes = listOf(shaped, shapeless, empty),
            recipeSink = {
              generated += it
              true
            },
            runtime = TestRuntime(),
        )

    assertEquals(0, stats.assemblerGenerated)
    assertEquals(2, stats.craftingGenerated)
    assertEquals(1, stats.filtered)
    assertEquals(0, stats.failed)
    assertEquals(2, generated.size)
    assertTrue(generated.all { it.input.stackSize == 1 })
    assertTrue(generated.all { it.duration == 300 && it.eut == 30 })
  }

  @Test
  fun `load statistics count add failures separately`() {
    val source = recipe(arrayOf(ItemStack(Item())), arrayOf(ItemStack(Item())), 20, 8)

    val stats =
        DisassemblerRecipeService.loadAll(
            assemblerRecipes = listOf(source),
            capturedRecipes = emptyList(),
            recipeSink = { throw IllegalStateException("synthetic add failure") },
            runtime = TestRuntime(),
        )

    assertEquals(0, stats.assemblerGenerated)
    assertEquals(0, stats.craftingGenerated)
    assertEquals(0, stats.filtered)
    assertEquals(1, stats.failed)
  }

  private fun recipe(
      inputs: Array<ItemStack>,
      outputs: Array<ItemStack>,
      duration: Int,
      eut: Int,
  ) = DisassemblerRecipeService.AssemblerRecipe(inputs, outputs, duration, eut)

  private class TestRuntime : DisassemblerRecipeService.RecipeRuntime {
    val itemData = mutableMapOf<Item, ItemData>()
    val unified = mutableMapOf<Pair<OrePrefixes, Materials>, ItemStack>()
    val cheapestCircuits = mutableMapOf<Materials, ItemStack>()
    val hardOverrides = mutableListOf<Pair<ItemStack, ItemStack>>()
    val alwaysReplacements = mutableListOf<Pair<ItemStack, ItemStack>>()
    val associationPrefixes = mutableMapOf<Item, OrePrefixes>()
    val tools = mutableSetOf<Item>()
    val unpackerOutputs = mutableSetOf<Item>()
    val blacklisted = mutableSetOf<Item>()

    override fun isStackValid(stack: ItemStack?): Boolean = stack != null && stack.item != null

    override fun stacksEqual(
        first: ItemStack?,
        second: ItemStack?,
        ignoreNbt: Boolean,
    ): Boolean =
        first != null &&
            second != null &&
            first.item === second.item &&
            (first.itemDamage == second.itemDamage ||
                first.itemDamage == OreDictionary.WILDCARD_VALUE ||
                second.itemDamage == OreDictionary.WILDCARD_VALUE) &&
            (ignoreNbt || first.tagCompound == second.tagCompound)

    override fun stackKey(stack: ItemStack): Any = StackKey(stack.item, stack.itemDamage)

    override fun itemData(stack: ItemStack): ItemData? = itemData[stack.item]

    override fun unified(prefix: OrePrefixes, material: Materials, amount: Long): ItemStack? =
        unified[prefix to material]?.copy()?.also { it.stackSize = amount.toInt() }

    override fun cheapestCircuit(material: Materials): ItemStack? =
        cheapestCircuits[material]?.copy()

    override fun alwaysReplacement(stack: ItemStack): ItemStack? =
        alwaysReplacements.firstOrNull { stacksEqual(stack, it.first, true) }?.second?.copy()

    override fun unify(stack: ItemStack?): ItemStack? = stack

    override fun hardOverride(input: ItemStack): List<ItemStack>? =
        hardOverrides
            .firstOrNull { stacksEqual(input, it.first, true) }
            ?.let { listOf(it.second.copy()) }

    override fun isTool(stack: ItemStack): Boolean = stack.item in tools

    override fun associationPrefix(stack: ItemStack): OrePrefixes? =
        associationPrefixes[stack.item] ?: itemData[stack.item]?.mPrefix

    override fun hasUnpackerRecipe(stack: ItemStack): Boolean = stack.item in unpackerOutputs

    override fun isBlacklisted(stack: ItemStack): Boolean = stack.item in blacklisted

    override fun reverse(
        recipe: ReversedRecipeRegistry.CapturedRecipe
    ): DisassemblerRecipeService.ReversedCraftingRecipe? {
      val outputs =
          recipe.inputs.mapNotNull {
            when (it) {
              is ItemStack -> it.copy()
              is Item -> ItemStack(it)
              else -> null
            }
          }
      if (outputs.isEmpty()) return null
      return DisassemblerRecipeService.ReversedCraftingRecipe(
          arrayOf(recipe.output.copy()), outputs.toTypedArray())
    }

    private data class StackKey(val item: Item, val metadata: Int)
  }
}
