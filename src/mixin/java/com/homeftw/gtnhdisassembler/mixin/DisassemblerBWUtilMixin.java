package com.homeftw.gtnhdisassembler.mixin;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.homeftw.gtnhdisassembler.recipe.ReversedRecipeRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import bartworks.util.BWUtil;
import gregtech.api.util.GTShapedRecipe;

@Mixin(value = BWUtil.class, remap = false)
public abstract class DisassemblerBWUtilMixin {

	@WrapOperation(method = MixinTargets.BW_CREATE_CRAFTING_RECIPE, at = @At(value = "NEW", target = MixinTargets.GT_SHAPED_NEW), require = 1)
	private static GTShapedRecipe gtnhdisassembler$captureShaped(ItemStack result, boolean removableByGT,
			boolean keepNBT, Enchantment[] enchantments, int[] enchantmentLevels, Object[] recipe,
			Operation<GTShapedRecipe> original, @Local(ordinal = 3, argsOnly = true) boolean removable) {
		GTShapedRecipe created = original.call(result, removableByGT, keepNBT, enchantments, enchantmentLevels, recipe);
		ReversedRecipeRegistry.registerShaped(result, recipe, removable);
		return created;
	}
}
