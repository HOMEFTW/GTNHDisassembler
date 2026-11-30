package com.homeftw.gtnhdisassembler.recipe

import gregtech.api.enums.Materials
import gregtech.api.enums.OrePrefixes
import gregtech.api.objects.ItemData
import java.util.IdentityHashMap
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
  fun `nether quartz only replaces quartzite`() {
    assertEquals(
        Materials.Quartzite,
        DisassemblerRecipeService.cheaperMaterial(Materials.NetherQuartz, Materials.Quartzite))
    assertEquals(
        Materials.Quartzite,
        DisassemblerRecipeService.cheaperMaterial(Materials.CertusQuartz, Materials.Quartzite))
    assertNull(DisassemblerRecipeService.cheaperMaterial(Materials.NetherQuartz, Materials.Iron))
  }

  @Test
  fun `torch recipe uses service hard override`() {
    val torch = Item()
    val stick = Item()
    val runtime =
        TestRuntime().apply {
          standardStacks[DisassemblerRecipeService.StandardStackKey.TORCH] = ItemStack(torch)
          standardStacks[DisassemblerRecipeService.StandardStackKey.STICK] = ItemStack(stick)
        }

    val outputs =
        requireNotNull(DisassemblerRecipeService.hardOverrideFor(ItemStack(torch, 6), runtime))

    assertEquals(1, outputs.size)
    assertSame(stick, outputs.single().item)
  }

  @Test
  fun `always replacement policy stays in service`() {
    val trappedChest = Item()
    val chest = Item()
    val runtime =
        TestRuntime().apply {
          standardStacks[DisassemblerRecipeService.StandardStackKey.TRAPPED_CHEST] =
              ItemStack(trappedChest, 1, OreDictionary.WILDCARD_VALUE)
          standardStacks[DisassemblerRecipeService.StandardStackKey.CHEST] =
              ItemStack(chest, 1, OreDictionary.WILDCARD_VALUE)
        }

    val output =
        DisassemblerRecipeService.handleRecipeTransformation(
                arrayOf(ItemStack(trappedChest, 4)), null, runtime)
            .single()

    assertSame(chest, output.item)
    assertEquals(4, output.stackSize)
  }

  @Test
  fun `UV circuits become crystal mainframes with original quantity`() {
    val circuit = Item()
    val mainframe = Item()
    val runtime =
        TestRuntime().apply {
          itemData[circuit] = ItemData(OrePrefixes.circuit, Materials.UV)
          standardStacks[DisassemblerRecipeService.StandardStackKey.CIRCUIT_CRYSTAL_MAINFRAME] =
              ItemStack(mainframe)
        }
    val output =
        DisassemblerRecipeService.handleRecipeTransformation(
                arrayOf(ItemStack(circuit, 3)), null, runtime)
            .single()
    assertSame(mainframe, output.item)
    assertEquals(3, output.stackSize)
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
  fun `plankWood is unified to standard planks by service policy`() {
    val registeredPlank = Item()
    val standardPlank = Item()
    val runtime =
        TestRuntime().apply {
          oreNames[registeredPlank] = listOf("plankWood")
          standardStacks[DisassemblerRecipeService.StandardStackKey.PLANKS] =
              ItemStack(standardPlank)
        }

    val output =
        DisassemblerRecipeService.handleRecipeTransformation(
                arrayOf(ItemStack(registeredPlank, 3)), null, runtime)
            .single()

    assertSame(standardPlank, output.item)
    assertEquals(3, output.stackSize)
  }

  @Test
  fun `assembler reversal is explicit and preserves timings`() {
    val component = Item()
    val machine = Item()
    val source = recipe(arrayOf(ItemStack(component, 3)), arrayOf(ItemStack(machine)), 80, 24)

    val reversed = DisassemblerRecipeService.getReversedRecipe(source)

    assertSame(machine, reversed.inputs.single().item)
    assertSame(component, reversed.outputs.single().item)
    assertEquals(80, reversed.duration)
    assertEquals(24, reversed.eut)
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
  fun `raw assembler arrays discard null slots and copy valid stacks`() {
    val first = ItemStack(Item(), 2)
    val second = ItemStack(Item(), 3)

    val copied = DisassemblerRecipeService.copyRawItemStacks(arrayOf(first, null, second, null))

    assertEquals(2, copied.size)
    assertSame(first.item, copied[0].item)
    assertSame(second.item, copied[1].item)
    assertFalse(first === copied[0])
    assertFalse(second === copied[1])
  }

  @Test
  fun `tool circuit ore and unpacker recipes are blocked`() {
    val candidate = ItemStack(Item())
    assertFalse(DisassemblerRecipeService.shouldDisassembleItemStack(null, TestRuntime()))
    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStack(
            candidate, TestRuntime().apply { invalidItems += candidate.item }))
    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStack(
            candidate, TestRuntime().apply { tools += candidate.item }))
    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStack(
            candidate,
            TestRuntime().apply { associationPrefixes[candidate.item] = OrePrefixes.circuit }))
    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStack(
            candidate,
            TestRuntime().apply { associationPrefixes[candidate.item] = OrePrefixes.crushed }))
    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStack(
            candidate, TestRuntime().apply { unpackerOutputs += candidate.item }))
    assertFalse(
        DisassemblerRecipeService.shouldDisassembleItemStack(
            candidate,
            TestRuntime().apply {
              standardStacks[DisassemblerRecipeService.StandardStackKey.SCHEMATIC] = candidate
            }))
    assertTrue(DisassemblerRecipeService.shouldDisassembleItemStack(candidate, TestRuntime()))
  }

  @Test
  fun `cheapest circuit wins`() {
    val expensiveCircuit = Item()
    val cheapestCircuit = Item()
    val runtime =
        TestRuntime().apply {
          itemData[expensiveCircuit] = ItemData(OrePrefixes.circuit, Materials.LV)
          standardStacks[DisassemblerRecipeService.StandardStackKey.CIRCUIT_MICROPROCESSOR] =
              ItemStack(cheapestCircuit)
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
    val mixed = recipe(arrayOf(invalid, empty, valid), arrayOf(ItemStack(Item())), 20, 8)
    val invalidOnly = recipe(arrayOf(invalid, empty), arrayOf(ItemStack(Item())), 20, 8)
    val generated = arrayListOf<DisassemblerRecipeService.GeneratedRecipe>()

    val stats =
        DisassemblerRecipeService.loadAssemblerRecipesToDisassembler(
            listOf(mixed, invalidOnly),
            {
              generated += it
              true
            },
            TestRuntime(),
        )

    assertEquals(1, stats.generated)
    assertEquals(1, stats.filtered)
    assertEquals(1, generated.size)
    assertEquals(listOf(valid.item), generated.single().outputs.map { it.item })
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
    val shapedComponent = Item()
    val shapedMachine = Item()
    val shapelessComponent = Item()
    val shapelessMachine = Item()
    val shaped =
        ReversedRecipeRegistry.Shaped(
            arrayOf("I", 'I', ItemStack(shapedComponent, 2)), ItemStack(shapedMachine))
    val shapeless =
        ReversedRecipeRegistry.Shapeless(
            arrayOf(ItemStack(shapelessComponent, 3)), ItemStack(shapelessMachine))
    val empty = ReversedRecipeRegistry.Shaped(emptyArray(), ItemStack(Item()))
    val runtime =
        TestRuntime().apply {
          reverseResults[shaped] =
              DisassemblerRecipeService.ReversedCraftingRecipe(
                  arrayOf(shaped.output.copy()), arrayOf(ItemStack(shapedComponent, 2)))
          reverseResults[shapeless] =
              DisassemblerRecipeService.ReversedCraftingRecipe(
                  arrayOf(shapeless.output.copy()), arrayOf(ItemStack(shapelessComponent, 3)))
        }
    val generated = arrayListOf<DisassemblerRecipeService.GeneratedRecipe>()

    val stats =
        DisassemblerRecipeService.loadAll(
            assemblerRecipes = emptyList(),
            capturedRecipes = listOf(shaped, shapeless, empty),
            recipeSink = {
              generated += it
              true
            },
            runtime = runtime,
        )

    assertEquals(0, stats.assemblerGenerated)
    assertEquals(2, stats.craftingGenerated)
    assertEquals(1, stats.filtered)
    assertEquals(0, stats.failed)
    assertEquals(2, generated.size)
    assertEquals(listOf(shapedMachine, shapelessMachine), generated.map { it.input.item })
    assertEquals(
        listOf(shapedComponent, shapelessComponent), generated.map { it.outputs.single().item })
    assertTrue(generated.all { it.duration == 300 && it.eut == 30 })
  }

  @Test
  fun `load statistics count sink failures separately`() {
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

  @Test
  fun `load statistics count rejected assembler sinks as filtered`() {
    val source = recipe(arrayOf(ItemStack(Item())), arrayOf(ItemStack(Item())), 20, 8)

    val stats =
        DisassemblerRecipeService.loadAssemblerRecipesToDisassembler(
            listOf(source), recipeSink = { false }, runtime = TestRuntime())

    assertEquals(0, stats.generated)
    assertEquals(1, stats.filtered)
    assertEquals(0, stats.failed)
  }

  @Test(expected = ArrayIndexOutOfBoundsException::class)
  fun `assembler array index failures are rethrown`() {
    val source = recipe(arrayOf(ItemStack(Item())), arrayOf(ItemStack(Item())), 20, 8)

    DisassemblerRecipeService.loadAssemblerRecipesToDisassembler(
        listOf(source),
        recipeSink = { throw ArrayIndexOutOfBoundsException("synthetic processing failure") },
        runtime = TestRuntime(),
    )
  }

  private fun recipe(
      inputs: Array<ItemStack>,
      outputs: Array<ItemStack>,
      duration: Int,
      eut: Int,
  ) = DisassemblerRecipeService.AssemblerRecipe(inputs, outputs, duration, eut)

  private class TestRuntime : DisassemblerRecipeService.RecipeRuntime {
    val invalidItems = mutableSetOf<Item>()
    val itemData = mutableMapOf<Item, ItemData>()
    val unified = mutableMapOf<Pair<OrePrefixes, Materials>, ItemStack>()
    val standardStacks = mutableMapOf<DisassemblerRecipeService.StandardStackKey, ItemStack>()
    val associationPrefixes = mutableMapOf<Item, OrePrefixes>()
    val oreNames = mutableMapOf<Item, List<String>>()
    val tools = mutableSetOf<Item>()
    val unpackerOutputs = mutableSetOf<Item>()
    val reverseResults =
        IdentityHashMap<
            ReversedRecipeRegistry.CapturedRecipe,
            DisassemblerRecipeService.ReversedCraftingRecipe>()

    override fun isStackValid(stack: ItemStack?): Boolean =
        stack != null && stack.item != null && stack.item !in invalidItems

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

    override fun standardStack(key: DisassemblerRecipeService.StandardStackKey): ItemStack? =
        standardStacks[key]?.copy()

    override fun isTool(stack: ItemStack): Boolean = stack.item in tools

    override fun associationPrefix(stack: ItemStack): OrePrefixes? =
        associationPrefixes[stack.item] ?: itemData[stack.item]?.mPrefix

    override fun oreNames(stack: ItemStack): Iterable<String> = oreNames[stack.item].orEmpty()

    override fun hasUnpackerRecipe(stack: ItemStack): Boolean = stack.item in unpackerOutputs

    override fun unificationLookup(stack: ItemStack?): ItemStack? = stack

    override fun reverse(
        recipe: ReversedRecipeRegistry.CapturedRecipe
    ): DisassemblerRecipeService.ReversedCraftingRecipe? = reverseResults[recipe]

    private data class StackKey(val item: Item, val metadata: Int)
  }
}
