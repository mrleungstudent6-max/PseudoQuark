package net.fabricmc.fabric.api.client.gametest.v1.context;

import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

public record TestSingleplayerContext(ClientGameTestContext c, TestServerContext getServer, TestWorldSave getWorldSave) implements AutoCloseable {
	@Override
	public void close() {
		c.runOnClient(mc -> {
			mc.level.disconnect();
			mc.disconnect();
			mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
		});
		c.waitFor(mc -> mc.level == null && mc.getSingleplayerServer() == null, "the world to close");
	}
}
