package io.github.pseudoquark.client;

import com.terraformersmc.modmenu.api.*;

/** The settings button in Mod Menu; only loaded when that mod asks for it. */
public final class ModMenuEntry implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return ConfigScreen::new;
	}
}
