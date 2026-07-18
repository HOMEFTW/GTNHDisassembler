package com.homeftw.gtnhdisassembler.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DisassemblerConfigTest {
  @Test
  fun `default range is 31900 through 31911`() {
    assertEquals(31900..31911, DisassemblerConfig.mteIds(31900))
  }

  @Test
  fun `range rejects zero and overflow`() {
    assertEquals(32754..32765, DisassemblerConfig.mteIds(32754))
    assertThrows(IllegalArgumentException::class.java) { DisassemblerConfig.mteIds(0) }
    assertThrows(IllegalArgumentException::class.java) { DisassemblerConfig.mteIds(32755) }
    assertThrows(IllegalArgumentException::class.java) { DisassemblerConfig.mteIds(Int.MAX_VALUE) }
  }
}
