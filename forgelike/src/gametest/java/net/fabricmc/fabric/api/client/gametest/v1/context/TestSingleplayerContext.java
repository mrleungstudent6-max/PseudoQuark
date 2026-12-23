package net.fabricmc.fabric.api.client.gametest.v1.context;

import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.multiplayer.ClientLevel;

public record TestSingleplayerContext(ClientGameTestContext c, TestServerContext getServer, TestWorldSave getWorldSave) implements AutoCloseable {
	@Override
	public void close() {
		c.runOnClient(mc -> mc.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE));
		c.waitFor(mc -> mc.level == null && mc.getSingleplayerServer() == null, "the world to close");
	}
}
