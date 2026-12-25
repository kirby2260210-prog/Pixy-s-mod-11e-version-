package com.pixysmod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pixysmod.client.module.Highlighter;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Draws highlighted players even where the terrain around them isn't being rendered. */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
	@WrapOperation(method = "extractVisibleEntities", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiledAndVisible(Lnet/minecraft/core/BlockPos;)Z"))
	private boolean pixys$farPlayers(LevelRenderer renderer, BlockPos pos, Operation<Boolean> original) {
		return Highlighter.renderingTarget || original.call(renderer, pos);
	}
}
