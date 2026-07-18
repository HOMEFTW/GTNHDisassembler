package com.homeftw.gtnhdisassembler.machine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DisassemblerMachineRegistryTest {
  @Test
  fun `preflight returns all twelve ids`() {
    assertEquals((31900..31911).toList(), DisassemblerMachineRegistry.preflight(31900) { false })
  }

  @Test
  fun `preflight accepts the highest safe base`() {
    assertEquals((32754..32765).toList(), DisassemblerMachineRegistry.preflight(32754) { false })
  }

  @Test
  fun `preflight fails before partial registration`() {
    val error =
        assertThrows(IllegalStateException::class.java) {
          DisassemblerMachineRegistry.preflight(31900) { it == 31905 }
        }
    assert(error.message!!.contains("31905"))
  }
}
