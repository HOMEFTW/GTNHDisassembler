package com.homeftw.gtnhdisassembler.machine

object MachineNames {
  fun translationKey(tier: Int): String =
      "basicmachine.gtnhdisassembler.disassembler.tier.${tier.toString().padStart(2, '0')}"

  fun englishName(tier: Int): String =
      when (tier) {
        1 -> "Basic Disassembler"
        2 -> "Advanced Disassembler"
        3 -> "Advanced Disassembler II"
        4 -> "Advanced Disassembler III"
        5 -> "Advanced Disassembler IV"
        6 -> "Elite Deconstructor"
        7 -> "Elite Deconstructor I"
        8 -> "Ultimate Deconstructor"
        9 -> "Epic Deconstructor"
        10 -> "Epic Deconstructor II"
        11 -> "Epic Deconstructor III"
        12 -> "Epic Deconstructor IV"
        else -> throw IllegalArgumentException("unsupported disassembler tier $tier")
      }
}
