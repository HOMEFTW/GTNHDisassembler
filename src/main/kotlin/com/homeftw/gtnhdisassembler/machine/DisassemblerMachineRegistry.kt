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
