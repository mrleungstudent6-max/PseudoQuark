package net.fabricmc.fabric.api.client.gametest.v1.context;

import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.TitleScreen;

public record TestSingleplayerContext(ClientGameTestContext c, TestServerContext getServer, TestWorldSave getWorldSave) implements AutoCloseable {
	@Override
	public void close() {
		c.runOnClient(mc -> {
			mc.level.disconnect();
			mc.clearLevel();
			mc.setScreen(new TitleScreen());
		});
		c.waitFor(mc -> mc.level == null && mc.getSingleplayerServer() == null, "the world to close");
	}
}
