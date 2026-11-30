package com.homeftw.gtnhdisassembler.mixin;

public final class MixinTargets {
	public static final String GT_ADD_CRAFTING_RECIPE = "addCraftingRecipe(Lnet/minecraft/item/ItemStack;[Lnet/minecraft/enchantment/Enchantment;[IZZZZZZZZZZZZZ[Ljava/lang/Object;)Z";
	public static final String GT_ADD_SHAPELESS_RECIPE = "addShapelessCraftingRecipe(Lnet/minecraft/item/ItemStack;[Lnet/minecraft/enchantment/Enchantment;[IZZZZZZLjava/util/function/Predicate;[Ljava/lang/Object;)Z";
	public static final String BW_CREATE_CRAFTING_RECIPE = "createGTCraftingRecipe(Lnet/minecraft/item/ItemStack;[Lnet/minecraft/enchantment/Enchantment;[IZZZZZZZZZZZZ[Ljava/lang/Object;)Lnet/minecraftforge/oredict/ShapedOreRecipe;";
	public static final String GT_SHAPED_INIT = "(Lnet/minecraft/item/ItemStack;ZZ[Lnet/minecraft/enchantment/Enchantment;[I[Ljava/lang/Object;)V";
	public static final String GT_SHAPED_NEW = "(Lnet/minecraft/item/ItemStack;ZZ[Lnet/minecraft/enchantment/Enchantment;[I[Ljava/lang/Object;)Lgregtech/api/util/GTShapedRecipe;";
	public static final String GT_SHAPELESS_INIT = "(Lnet/minecraft/item/ItemStack;ZZZ[Lnet/minecraft/enchantment/Enchantment;[ILjava/util/function/Predicate;[Ljava/lang/Object;)V";
	public static final String GT_SHAPELESS_NEW = "(Lnet/minecraft/item/ItemStack;ZZZ[Lnet/minecraft/enchantment/Enchantment;[ILjava/util/function/Predicate;[Ljava/lang/Object;)Lgregtech/api/util/GTShapelessRecipe;";

	private MixinTargets() {
	}
}
