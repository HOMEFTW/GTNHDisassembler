package com.homeftw.gtnhdisassembler.machine

import gregtech.api.enums.SoundResource
import gregtech.api.gui.modularui.GTUITextures
import gregtech.api.metatileentity.implementations.MTEBasicMachineWithRecipe
import gregtech.api.metatileentity.implementations.MTEBasicMachineWithRecipe.X
import gregtech.api.recipe.BasicUIProperties.SlotOverlayGetter
import gregtech.api.recipe.RecipeMap
import gregtech.api.recipe.RecipeMapBackend
import gregtech.api.recipe.RecipeMapBuilder
import net.minecraft.item.ItemStack

private val MACHINE_RECIPE =
    arrayOf<Any>(
        "ACA",
        "WHW",
        "ACA",
        'A',
        X.ROBOT_ARM,
        'C',
        X.CIRCUIT,
        'W',
        X.WIRE,
        'H',
        X.HULL,
    )

internal fun machineRecipe(): Array<Any> = MACHINE_RECIPE.copyOf()

class MTEDisassembler(id: Int, tier: Int) :
    MTEBasicMachineWithRecipe(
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
        machineRecipe(),
    ) {
  companion object {
    @JvmField
    val RECIPE_MAP: RecipeMap<RecipeMapBackend> =
        RecipeMapBuilder.of("gtnhdisassembler.recipe.disassembler")
            .maxIO(1, 9, 0, 0)
            .minInputs(1, 0)
            .slotOverlays(
                SlotOverlayGetter { _, isFluid, isOutput, _ ->
                  if (!isFluid && !isOutput) GTUITextures.OVERLAY_SLOT_CIRCUIT else null
                })
            .progressBar(GTUITextures.PROGRESSBAR_ASSEMBLE)
            .build()
  }

  override fun addAdditionalTooltipInformation(stack: ItemStack, tooltip: MutableList<String>) {
    tooltip.add("Restored as a standalone machine")
  }
}
