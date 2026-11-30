package com.homeftw.gtnhdisassembler.mixin;

import java.util.function.Predicate;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.homeftw.gtnhdisassembler.recipe.ReversedRecipeRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTShapedRecipe;
import gregtech.api.util.GTShapelessRecipe;

@Mixin(value = GTModHandler.class, remap = false)
public abstract class DisassemblerGTModHandlerMixin {

	@WrapOperation(method = MixinTargets.GT_ADD_CRAFTING_RECIPE, at = @At(value = "NEW", target = MixinTargets.GT_SHAPED_NEW), require = 1)
	private static GTShapedRecipe gtnhdisassembler$captureShaped(ItemStack result, boolean removableByGT,
			boolean keepNBT, Enchantment[] enchantments, int[] enchantmentLevels, Object[] recipe,
			Operation<GTShapedRecipe> original, @Local(ordinal = 3, argsOnly = true) boolean removable) {
		GTShapedRecipe created = original.call(result, removableByGT, keepNBT, enchantments, enchantmentLevels, recipe);
		ReversedRecipeRegistry.registerShaped(result, recipe, removable);
		return created;
	}

	@WrapOperation(method = MixinTargets.GT_ADD_SHAPELESS_RECIPE, at = @At(value = "NEW", target = MixinTargets.GT_SHAPELESS_NEW), require = 1)
	private static GTShapelessRecipe gtnhdisassembler$captureShapeless(ItemStack result, boolean removableByGT,
			boolean keepNBT, boolean overwriteNBT, Enchantment[] enchantments, int[] enchantmentLevels,
			Predicate<InventoryCrafting> inputValidator, Object[] recipe, Operation<GTShapelessRecipe> original,
			@Local(ordinal = 3, argsOnly = true) boolean removable) {
		GTShapelessRecipe created = original.call(result, removableByGT, keepNBT, overwriteNBT, enchantments,
				enchantmentLevels, inputValidator, recipe);
		ReversedRecipeRegistry.registerShapeless(result, recipe, removable);
		return created;
	}
}
