package com.homeftw.gtnhdisassembler

import com.homeftw.gtnhdisassembler.config.DisassemblerConfig
import com.homeftw.gtnhdisassembler.machine.DisassemblerMachineRegistry
import com.homeftw.gtnhdisassembler.recipe.DisassemblerRecipeService
import com.homeftw.gtnhdisassembler.recipe.ReversedRecipeRegistry
import cpw.mods.fml.common.Loader
import cpw.mods.fml.common.Mod
import cpw.mods.fml.common.event.FMLInitializationEvent
import cpw.mods.fml.common.event.FMLLoadCompleteEvent
import cpw.mods.fml.common.event.FMLPreInitializationEvent
import org.apache.logging.log4j.LogManager

@Mod(
    modid = GTNHDisassembler.MOD_ID,
    name = GTNHDisassembler.MOD_NAME,
    version = Tags.VERSION,
    dependencies = "required-after:forgelin;required-after:gregtech;",
    modLanguageAdapter = "net.shadowfacts.forgelin.KotlinAdapter",
)
object GTNHDisassembler {
  const val MOD_ID = "gtnhdisassembler"
  const val MOD_NAME = "GTNH Disassembler"

  @JvmField val LOGGER = LogManager.getLogger(MOD_NAME)

  @Mod.EventHandler
  fun preInit(event: FMLPreInitializationEvent) {
    check(!Loader.isModLoaded("gtnn")) {
      "GTNH Disassembler cannot be loaded together with GTNH-NO-NERF (gtnn)."
    }
    DisassemblerConfig.load(event.suggestedConfigurationFile)
  }

  @Mod.EventHandler
  fun init(event: FMLInitializationEvent) {
    if (DisassemblerConfig.enabled) {
      DisassemblerMachineRegistry.register(DisassemblerConfig.mteIdBase)
    }
  }

  @Mod.EventHandler
  fun loadComplete(event: FMLLoadCompleteEvent) {
    if (!DisassemblerConfig.enabled) {
      ReversedRecipeRegistry.drain()
      return
    }
    val stats = DisassemblerRecipeService.loadAll()
    LOGGER.info(
        "loaded disassembler recipes: assembler={}, crafting={}, filtered={}, failed={}",
        stats.assemblerGenerated,
        stats.craftingGenerated,
        stats.filtered,
        stats.failed,
    )
  }
}
