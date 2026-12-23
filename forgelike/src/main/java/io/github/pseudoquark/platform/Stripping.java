package io.github.pseudoquark.platform;

import java.util.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.BlockTransformer.BlockTransformData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.stateproviders.*;

/** Logs that axes strip, on top of the vanilla data. */
public final class Stripping {
	private static final List<BlockTransformData> ALL = new ArrayList<>();
	public static final BlockTransformer EXTRA = new BlockTransformer(ALL);

	private Stripping() {}

	/** What an axe does beyond the vanilla data. */
	public static InteractionResult strip(UseOnContext context) {
		return Loader.transform(EXTRA, context);
	}

	static void add(Block from, Block to) {
		ALL.add(BlockTransformData.builder(RuleBasedStateProvider.builder().ifTrueThenProvide(BlockPredicate.matchesBlocks(from), new CopyPropertiesProvider(BlockStateProvider.holderOf(to))).build())
			.sound(SoundEvents.AXE_STRIP).build());
	}
}
