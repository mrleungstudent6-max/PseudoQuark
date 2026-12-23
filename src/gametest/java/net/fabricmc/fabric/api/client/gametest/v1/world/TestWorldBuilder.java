package net.fabricmc.fabric.api.client.gametest.v1.world;

import io.github.pseudoquark.Java8;
import java.io.*;
import java.net.ServerSocket;
import java.nio.file.*;
import java.util.Properties;
import java.util.concurrent.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.*;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

public record TestWorldBuilder(ClientGameTestContext c) {
	private static volatile CompletableFuture<MinecraftServer> started;

	/** A new flat creative world. */
	public TestSingleplayerContext create() {
		String id = "test" + System.currentTimeMillis();
		c.runOnClient(mc -> {
			var registries = RegistryAccess.builtin();
			var biomes = registries.registryOrThrow(Registry.BIOME_REGISTRY);
			var dimensions = DimensionType.defaultDimensions(registries.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY), biomes, registries.registryOrThrow(Registry.NOISE_GENERATOR_SETTINGS_REGISTRY), 1);
			mc.createLevel(id, new LevelSettings(id, GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL, true, new GameRules(), DataPackConfig.DEFAULT), registries,
				new WorldGenSettings(1, false, false, WorldGenSettings.withOverworld(registries.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY), dimensions, new FlatLevelSource(FlatLevelGeneratorSettings.getDefault(biomes)))));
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
			try (Writer out = Files.newBufferedWriter(Paths.get("server.properties"))) {
				p.store(out, null);
			}
			Java8.write(Paths.get("eula.txt"), "eula=true");
			net.minecraft.server.Main.main(new String[]{"--nogui"});
			return new TestDedicatedServerContext(c, started.get(120, TimeUnit.SECONDS));
		} catch (Exception e) {
			throw new AssertionError("the server did not start", e);
		}
	}
}
