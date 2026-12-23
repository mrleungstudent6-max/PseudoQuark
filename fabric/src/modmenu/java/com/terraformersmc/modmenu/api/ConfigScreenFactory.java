package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

/** Only the shape of Mod Menu's interface, to compile against; never part of the jar. */
@FunctionalInterface
public interface ConfigScreenFactory<S extends Screen> {
	S create(Screen parent);
}
