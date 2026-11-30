package com.homeftw.gtnhdisassembler.machine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test

class MTEDisassemblerTest {
  @Test
  fun `machine recipe arrays are isolated per instance`() {
    val first = machineRecipe()
    val second = machineRecipe()

    assertNotSame(first, second)
    first[0] = "mutated"
    assertEquals("ACA", second[0])
  }
}
