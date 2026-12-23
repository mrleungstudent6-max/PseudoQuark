package com.terraformersmc.modmenu.api;

/** Only the shape of Mod Menu's interface, to compile against; never part of the jar. */
public interface ModMenuApi {
	default ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> null;
	}
}
