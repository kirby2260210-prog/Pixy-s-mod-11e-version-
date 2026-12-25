package com.pixysmod.mixin;

import com.pixysmod.client.Config;
import com.pixysmod.client.module.Highlighter;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void pixys$glow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (Config.get().opacity > 0f && Highlighter.isTarget(entity)) cir.setReturnValue(true);
	}
}
