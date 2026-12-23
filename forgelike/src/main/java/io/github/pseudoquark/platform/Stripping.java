package io.github.pseudoquark.platform;

import java.util.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Logs that axes strip, on top of what the game and the loader know. */
public final class Stripping {
	private static final Map<Block, Block> ALL = new HashMap<>();

	private Stripping() {}

	/** What an axe turns the block into, or null. */
	public static BlockState of(BlockState from) {
		Block to = ALL.get(from.getBlock());
		return to == null ? null : to.withPropertiesOf(from);
	}

	static void add(Block from, Block to) {
		ALL.put(from, to);
	}
}
