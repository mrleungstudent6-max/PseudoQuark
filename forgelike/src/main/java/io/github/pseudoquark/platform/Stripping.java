package io.github.pseudoquark.platform;

import java.util.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Logs that axes strip, on top of the vanilla ones. */
public final class Stripping {
	private static final Map<Block, Block> ALL = new HashMap<>();

	private Stripping() {}

	/** Null for blocks an axe leaves alone. */
	public static BlockState stripped(BlockState s) {
		Block to = ALL.get(s.getBlock());
		return to == null ? null : to.withPropertiesOf(s);
	}

	static void add(Block from, Block to) {
		ALL.put(from, to);
	}
}
