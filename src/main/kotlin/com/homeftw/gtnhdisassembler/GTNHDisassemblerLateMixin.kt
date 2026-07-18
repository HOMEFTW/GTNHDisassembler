package com.homeftw.gtnhdisassembler

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader
import com.gtnewhorizon.gtnhmixins.LateMixin

@LateMixin
class GTNHDisassemblerLateMixin : ILateMixinLoader {
  override fun getMixinConfig() = "mixins.gtnhdisassembler.late.json"
  override fun getMixins(loadedMods: Set<String>) =
      listOf(
          "DisassemblerGTModHandlerMixin",
          "DisassemblerBWUtilMixin",
      )
}
