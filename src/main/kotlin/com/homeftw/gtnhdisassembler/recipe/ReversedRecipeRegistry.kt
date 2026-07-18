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

  data class Shaped(override val inputs: Array<Any?>, override val output: ItemStack) :
      CapturedRecipe {
    override fun toReversed(): Optional<GTRecipe> = GTUtility.reverseShapedRecipe(output, *inputs)
  }

  data class Shapeless(override val inputs: Array<Any?>, override val output: ItemStack) :
      CapturedRecipe {
    override fun toReversed(): Optional<GTRecipe> =
        GTUtility.reverseShapelessRecipe(output, *inputs)
  }

  private val recipes = arrayListOf<CapturedRecipe>()
  val size: Int
    get() = synchronized(recipes) { recipes.size }

  @JvmStatic
  fun registerShaped(output: ItemStack, inputs: Array<Any?>, removable: Boolean) {
    if (removable) {
      synchronized(recipes) { recipes += Shaped(snapshotInputs(inputs), output.copy()) }
    }
  }

  @JvmStatic
  fun registerShapeless(output: ItemStack, inputs: Array<Any?>, removable: Boolean) {
    if (removable) {
      synchronized(recipes) { recipes += Shapeless(snapshotInputs(inputs), output.copy()) }
    }
  }

  fun drain(): List<CapturedRecipe> =
      synchronized(recipes) { recipes.toList().also { recipes.clear() } }

  internal fun clearForTests() = synchronized(recipes) { recipes.clear() }

  private fun snapshotInputs(inputs: Array<Any?>): Array<Any?> =
      Array(inputs.size) { index ->
        val input = inputs[index]
        if (input is ItemStack) input.copy() else input
      }
}
