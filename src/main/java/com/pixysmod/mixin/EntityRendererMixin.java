package com.pixysmod.mixin;

import com.pixysmod.client.Config;
import com.pixysmod.client.module.Highlighter;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops highlighted players being culled for being far away. */
@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V",
			at = @At("TAIL"))
	private void pixys$opacity(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
		if (state.outlineColor != 0 && Highlighter.isTarget(entity)) {
			int alpha = Math.round(Config.get().opacity * 255f);
			state.outlineColor = alpha << 24 | state.outlineColor & 0xFFFFFF;
		}
	}

	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void pixys$noCull(Entity entity, Frustum frustum, double x, double y, double z,
			CallbackInfoReturnable<Boolean> cir) {
		Highlighter.renderingTarget = Highlighter.isTarget(entity);
		if (Highlighter.renderingTarget) cir.setReturnValue(true);
	}
}
