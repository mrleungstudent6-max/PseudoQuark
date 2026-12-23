package net.fabricmc.fabric.api.client.gametest.v1.context;

import net.minecraft.client.gui.screens.*;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.server.MinecraftServer;

/** Closing it also ends the thread pools it shares with the client, so the test that uses it has to be the last one. */
public final class TestDedicatedServerContext extends TestServerContext implements AutoCloseable {
	private final ClientGameTestContext c;
	private final String address;

	public TestDedicatedServerContext(ClientGameTestContext c, MinecraftServer server) {
		super(server);
		this.c = c;
		address = "127.0.0.1:" + server.getPort();
	}

	public TestServerConnection connect() {
		c.runOnClient(mc -> ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), new ServerData("test", address, ServerData.Type.OTHER), false, null));
		c.waitFor(mc -> mc.player != null && mc.level != null && mc.screen == null, "the server");
		return new TestServerConnection(c);
	}

	@Override
	public void close() {
		server.halt(true);
	}
}
