package com.homeftw.gtnhdisassembler.recipe

data class RecipeLoadStats(
    val assemblerGenerated: Int,
    val craftingGenerated: Int,
    val filtered: Int,
    val failed: Int,
)
