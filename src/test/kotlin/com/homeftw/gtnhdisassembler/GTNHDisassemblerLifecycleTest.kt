package com.homeftw.gtnhdisassembler

import com.homeftw.gtnhdisassembler.config.DisassemblerConfig
import com.homeftw.gtnhdisassembler.recipe.ReversedRecipeRegistry
import cpw.mods.fml.common.event.FMLLoadCompleteEvent
import cpw.mods.fml.relauncher.FMLInjectionData
import java.io.File
import net.minecraft.init.Items
import net.minecraft.item.ItemStack
import net.minecraftforge.common.config.Configuration
import org.junit.Assert.assertEquals
import org.junit.Test

class GTNHDisassemblerLifecycleTest {
  @Test
  fun `disabled loadComplete releases captured recipes`() {
    val disabledConfig = File.createTempFile("gtnhdisassembler-disabled", ".cfg")
    val enabledConfig = File.createTempFile("gtnhdisassembler-enabled", ".cfg")
    val minecraftHome =
        FMLInjectionData::class.java.getDeclaredField("minecraftHome").apply { isAccessible = true }
    val previousMinecraftHome = minecraftHome.get(null)
    minecraftHome.set(null, disabledConfig.parentFile)
    try {
      writeEnabled(disabledConfig, false)
      DisassemblerConfig.load(disabledConfig)
      ReversedRecipeRegistry.registerShapeless(
          ItemStack(Items.stick), arrayOf<Any?>(Items.reeds), true)
      assertEquals(1, ReversedRecipeRegistry.size)

      GTNHDisassembler.loadComplete(FMLLoadCompleteEvent())

      assertEquals(0, ReversedRecipeRegistry.size)
    } finally {
      try {
        writeEnabled(enabledConfig, true)
        DisassemblerConfig.load(enabledConfig)
      } finally {
        ReversedRecipeRegistry.drain()
        minecraftHome.set(null, previousMinecraftHome)
        disabledConfig.delete()
        enabledConfig.delete()
      }
    }
  }

  private fun writeEnabled(file: File, enabled: Boolean) {
    Configuration(file).apply {
      load()
      get("general", "enableDisassembler", enabled).set(enabled)
      save()
    }
  }
}
