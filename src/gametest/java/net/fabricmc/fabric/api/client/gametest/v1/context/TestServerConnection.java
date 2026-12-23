package net.fabricmc.fabric.api.client.gametest.v1.context;

import net.minecraft.client.gui.screens.TitleScreen;

public record TestServerConnection(ClientGameTestContext c) implements AutoCloseable {
	public record World(ClientGameTestContext c) {
		public void waitForChunksDownload() {
			c.waitFor(mc -> mc.level.hasChunk(mc.player.chunkPosition().x, mc.player.chunkPosition().z) && mc.player.isOnGround(), "the chunks");
			c.waitTicks(40);
		}
	}

	public World getClientWorld() {
		return new World(c);
	}

	@Override
	public void close() {
		c.runOnClient(mc -> {
			mc.level.disconnect();
			mc.clearLevel();
			mc.setScreen(new TitleScreen());
		});
		c.waitFor(mc -> mc.level == null, "the connection to close");
		c.waitTicks(10);
	}
}
