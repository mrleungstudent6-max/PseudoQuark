package net.fabricmc.fabric.api.client.gametest.v1.context;

import java.util.function.*;
import net.minecraft.server.MinecraftServer;

public record TestServerContext(MinecraftServer server) {
	public void runCommand(String c) {
		runOnServer(s -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), c));
	}

	public void runOnServer(Consumer<MinecraftServer> f) {
		server.submit(() -> f.accept(server)).join();
	}

	public <T> T computeOnServer(Function<MinecraftServer, T> f) {
		return server.submit(() -> f.apply(server)).join();
	}
}
