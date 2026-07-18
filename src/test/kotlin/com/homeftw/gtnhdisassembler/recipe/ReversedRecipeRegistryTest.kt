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
}
