package net.fabricmc.fabric.api.client.gametest.v1.world;

import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public record TestWorldBuilder(ClientGameTestContext c) {
	/** A new flat creative world. */
	public TestSingleplayerContext create() {
		String id = "test" + System.currentTimeMillis();
		c.runOnClient(mc -> mc.createWorldOpenFlows().createFreshLevel(id, new LevelSettings(id, GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL, true, new net.minecraft.world.level.gamerules.GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT), new WorldOptions(1, false, false),
			r -> r.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen()));
		TestSingleplayerContext w = new TestWorldSave(c, id).joined();
		w.getServer().runCommand("gamerule minecraft:send_command_feedback false");
		return w;
	}
}
