package net.fabricmc.fabric.api.client.gametest.v1.world;

import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.*;

public record TestWorldSave(ClientGameTestContext c, String id) {
	public TestSingleplayerContext open() {
		c.runOnClient(mc -> mc.createWorldOpenFlows().openWorld(id, () -> mc.setScreen(new TitleScreen())));
		return joined();
	}

	TestSingleplayerContext joined() {
		c.waitFor(mc -> mc.player != null && mc.level != null && mc.screen == null && mc.getSingleplayerServer() != null, "the world to open");
		c.waitTicks(20);
		return new TestSingleplayerContext(c, new TestServerContext(c.computeOnClient(mc -> mc.getSingleplayerServer())), this);
	}
}
