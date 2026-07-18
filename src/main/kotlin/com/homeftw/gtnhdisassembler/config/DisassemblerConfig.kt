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
    enabled =
        config.getBoolean(
            "enableDisassembler", "general", true, "Enable all disassembler machines.")
    mteIdBase =
        config.getInt(
            "mteIdBase",
            "machine",
            DEFAULT_MTE_ID_BASE,
            1,
            Short.MAX_VALUE.toInt() - MACHINE_COUNT + 1,
            "First of twelve consecutive GregTech MTE IDs.",
        )
    mteIds(mteIdBase)
    if (config.hasChanged()) config.save()
  }

  fun mteIds(base: Int): IntRange {
    require(base >= 1) { "mteIdBase must be at least 1" }
    require(base <= Short.MAX_VALUE.toInt() - MACHINE_COUNT + 1) {
      "mteIdBase must leave room for twelve machines"
    }
    return base until base + MACHINE_COUNT
  }
}
