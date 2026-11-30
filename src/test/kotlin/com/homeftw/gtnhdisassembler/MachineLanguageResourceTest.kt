package com.homeftw.gtnhdisassembler

import com.homeftw.gtnhdisassembler.machine.MachineNames
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertTrue
import org.junit.Test

class MachineLanguageResourceTest {
  @Test
  fun `english and chinese machine names are packaged for every tier`() {
    val expectedKeys = (1..12).map { "gt.blockmachines.${MachineNames.translationKey(it)}.name" }

    for (locale in listOf("en_US", "zh_CN")) {
      val resource =
          javaClass.classLoader.getResourceAsStream("assets/gtnhdisassembler/lang/$locale.lang")
      assertTrue("missing $locale language resource", resource != null)
      val entries =
          BufferedReader(InputStreamReader(resource, StandardCharsets.UTF_8)).use { reader ->
            reader.lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.toSet()
          }
      for (key in expectedKeys) {
        assertTrue("missing $key in $locale.lang", entries.any { it.startsWith("$key=") })
      }
    }
  }
}
