package com.homeftw.gtnhdisassembler.machine

import org.junit.Assert.assertEquals
import org.junit.Test

class MachineNamesTest {
  @Test
  fun `tier names match extracted GTNN behavior`() {
    assertEquals("Basic Disassembler", MachineNames.englishName(1))
    assertEquals("Advanced Disassembler III", MachineNames.englishName(4))
    assertEquals("Elite Deconstructor", MachineNames.englishName(6))
    assertEquals("Epic Deconstructor IV", MachineNames.englishName(12))
  }

  @Test
  fun `translation key is namespaced and padded`() {
    assertEquals(
        "basicmachine.gtnhdisassembler.disassembler.tier.01",
        MachineNames.translationKey(1),
    )
  }
}
