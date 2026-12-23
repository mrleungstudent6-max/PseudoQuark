package net.fabricmc.fabric.api.client.gametest.v1.world;

import java.io.*;
import java.net.ServerSocket;
import java.nio.file.*;
import java.util.Properties;
import java.util.concurrent.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public record TestWorldBuilder(ClientGameTestContext c) {
	private static volatile CompletableFuture<MinecraftServer> started;

	/** A new flat creative world. */
	public TestSingleplayerContext create() {
		String id = "test" + System.currentTimeMillis();
		c.runOnClient(mc -> {
			// this screen loads the registries together with what the mods' data packs put into them
			CreateWorldScreen.openFresh(mc, new TitleScreen());
			var registries = ((CreateWorldScreen) mc.screen).worldGenSettingsComponent.settings().registryAccess();
			mc.createWorldOpenFlows().createFreshLevel(id, new LevelSettings(id, GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL, true, new GameRules(), DataPackConfig.DEFAULT), registries,
				registries.registryOrThrow(Registry.WORLD_PRESET_REGISTRY).getHolderOrThrow(WorldPresets.FLAT).value().createWorldGenSettings(1, false, false));
		});
		TestSingleplayerContext w = new TestWorldSave(c, id).joined();
		w.getServer().runCommand("gamerule sendCommandFeedback false");
		return w;
	}

	/** A dedicated server inside this very process, with a world of its own and on a free port. */
	public TestDedicatedServerContext createServer(Properties p) {
		if (started == null) ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			if (s.isDedicatedServer()) started.complete(s);
		});
		started = new CompletableFuture<>();
		try {
			try (ServerSocket free = new ServerSocket(0)) {
				p.setProperty("server-port", Integer.toString(free.getLocalPort()));
			}
			p.setProperty("server-ip", "127.0.0.1");
			p.setProperty("online-mode", "false");
			p.setProperty("level-name", "server" + System.currentTimeMillis());
			try (Writer out = Files.newBufferedWriter(Path.of("server.properties"))) {
				p.store(out, null);
			}
			Files.writeString(Path.of("eula.txt"), "eula=true");
			net.minecraft.server.Main.main(new String[]{"--nogui"});
			return new TestDedicatedServerContext(c, started.get(120, TimeUnit.SECONDS));
		} catch (Exception e) {
			throw new AssertionError("the server did not start", e);
		}
	}
}
