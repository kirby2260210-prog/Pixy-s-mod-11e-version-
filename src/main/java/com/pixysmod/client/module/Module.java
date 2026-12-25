package com.pixysmod.client.module;

import com.pixysmod.client.Config;
import com.pixysmod.client.gui.EntityListScreen;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

/** One row in the menu. To add a feature, add an entry to ALL. settings may be null. */
public record Module(String name, String description, BooleanSupplier enabled,
		Consumer<Boolean> setEnabled, Function<Screen, Screen> settings) {

	public static final List<Module> ALL = List.of(
			new Module("Highlighter", "Entities and blocks through walls",
					() -> Config.get().highlighter,
					on -> Config.get().highlighter = on,
					EntityListScreen::new)
	);
}
