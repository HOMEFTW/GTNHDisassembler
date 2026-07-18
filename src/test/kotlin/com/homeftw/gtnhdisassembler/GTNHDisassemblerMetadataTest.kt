package com.homeftw.gtnhdisassembler

import cpw.mods.fml.common.Mod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class GTNHDisassemblerMetadataTest {
  @Test
  fun `entry point declares standalone mod metadata`() {
    val metadata = GTNHDisassembler::class.java.getAnnotation(Mod::class.java)

    assertNotNull(metadata)
    assertEquals(GTNHDisassembler.MOD_ID, metadata.modid)
    assertEquals(GTNHDisassembler.MOD_NAME, metadata.name)
    assertEquals(Tags.VERSION, metadata.version)
    assertEquals("required-after:forgelin;required-after:gregtech;", metadata.dependencies)
    assertEquals("net.shadowfacts.forgelin.KotlinAdapter", metadata.modLanguageAdapter)
  }
}
