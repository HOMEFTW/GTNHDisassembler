package com.homeftw.gtnhdisassembler

import com.google.gson.JsonParser
import org.junit.Assert.assertNotNull
import org.junit.Test

class MixinResourceTest {
  @Test
  fun `standard mixin configuration is packaged and valid json`() {
    val resource = javaClass.classLoader.getResourceAsStream("mixins.gtnhdisassembler.json")

    assertNotNull(resource)
    resource!!.reader(Charsets.UTF_8).use { JsonParser().parse(it).asJsonObject }
  }
}
