package com.pixysmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.pixysmod.PixySMod;
import com.pixysmod.client.gui.EntityListScreen;
import com.pixysmod.client.gui.ModMenuScreen;
import com.pixysmod.client.module.BlockFinder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class PixySModClient implements ClientModInitializer {
	public static KeyMapping openGui;
	public static KeyMapping openHighlighter;

	@Override
	public void onInitializeClient() {
		Config.load();
		BlockFinder.register();
		KeyMapping.Category category = KeyMapping.Category.register(PixySMod.id("main"));
		openGui = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.pixys-mod.open_gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_ALT, category));

		openHighlighter = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.pixys-mod.open_highlighter", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openHighlighter.consumeClick()) {
				if (client.screen == null) client.setScreen(new EntityListScreen(null));
			}
			while (openGui.consumeClick()) {
				if (client.screen == null) client.setScreen(new ModMenuScreen());
			}
		});
	}
}
