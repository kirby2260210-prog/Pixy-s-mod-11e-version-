package com.pixysmod.mixin;

import com.pixysmod.client.module.Highlighter;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
	@Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
	private void pixys$color(CallbackInfoReturnable<Integer> cir) {
		Entity self = (Entity) (Object) this;
		// Client side only, so an integrated server is never affected
		if (self.level().isClientSide() && Highlighter.isTarget(self)) {
			cir.setReturnValue(Highlighter.color());
		}
	}
}
