package com.homeftw.gtnhdisassembler.recipe

import net.minecraft.init.Items
import net.minecraft.item.ItemStack
import net.minecraft.nbt.NBTTagCompound
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class ReversedRecipeRegistryTest {
  @After fun clear() = ReversedRecipeRegistry.clearForTests()

  @Test
  fun `only removable shaped recipes are captured`() {
    val output = ItemStack(Items.compass)
    val recipe =
        arrayOf<Any?>(" I ", "IRI", " I ", 'I', ItemStack(Items.iron_ingot), 'R', Items.redstone)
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

  @Test
  fun `captured recipes snapshot mutable stacks and drain clears registry`() {
    val input =
        ItemStack(Items.iron_ingot, 2).apply {
          tagCompound = NBTTagCompound().apply { setString("state", "captured") }
        }
    val inputs = arrayOf<Any?>(input)
    val output =
        ItemStack(Items.compass, 4).apply {
          tagCompound = NBTTagCompound().apply { setString("state", "captured") }
        }

    ReversedRecipeRegistry.registerShaped(output, inputs, true)
    input.stackSize = 20
    input.tagCompound.setString("state", "mutated")
    inputs[0] = "replaced"
    output.stackSize = 40
    output.tagCompound.setString("state", "mutated")

    val captured = ReversedRecipeRegistry.drain().single()
    val capturedInput = captured.inputs.single() as ItemStack
    assertEquals(2, capturedInput.stackSize)
    assertEquals("captured", capturedInput.tagCompound.getString("state"))
    assertEquals(4, captured.output.stackSize)
    assertEquals("captured", captured.output.tagCompound.getString("state"))
    assertEquals(0, ReversedRecipeRegistry.size)
  }
}
