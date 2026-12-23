package io.github.pseudoquark.test;

import io.github.pseudoquark.*;
import io.github.pseudoquark.world.WorldHooks;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public class WorldTests {
	private static Block crystal() {
		return Content.block("myalite_crystal");
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void viaductLeadsToItsEnd(GameTestHelper h) {
		for (int x = 1; x <= 5; x++) h.setBlock(x, 2, 1, crystal());
		for (int z = 2; z <= 4; z++) h.setBlock(5, 2, z, crystal());
		Vec3 out = WorldHooks.follow(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1)), RandomSource.create(1));
		h.assertTrue(out != null && BlockPos.containing(out).equals(h.absolutePos(new BlockPos(5, 2, 5))), "came out at " + out);
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20)
	public void viaductLoopsAndSingleCrystalsDoNothing(GameTestHelper h) {
		BlockPos[] ring = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1), new BlockPos(3, 2, 2), new BlockPos(3, 2, 3), new BlockPos(2, 2, 3), new BlockPos(1, 2, 3), new BlockPos(1, 2, 2)};
		for (BlockPos p : ring) h.setBlock(p, crystal());
		h.assertTrue(WorldHooks.follow(h.getLevel(), h.absolutePos(ring[0]), RandomSource.create(1)) == null, "loop");
		h.setBlock(5, 2, 5, crystal());
		h.assertTrue(WorldHooks.follow(h.getLevel(), h.absolutePos(new BlockPos(5, 2, 5)), RandomSource.create(1)) == null, "single");
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 20, skyAccess = true)
	public void saplingsGrowTheirOwnTree(GameTestHelper h) {
		var features = h.getLevel().registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE);
		for (String k : new String[]{"ashen", "frost_trumpet", "marsh_trumpet", "ember_trumpet", "sun_trumpet", "mesa_trumpet"}) {
			var f = features.getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, PseudoQuark.id(k + "_tree"))).value();
			BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
			h.setBlock(3, 1, 3, Blocks.DIRT);
			boolean grown = false;
			for (int i = 0; i < 10 && !grown; i++) grown = f.place(h.getLevel(), h.getLevel().getChunkSource().getGenerator(), RandomSource.create(i), at);
			h.assertTrue(grown && h.getLevel().getBlockState(at).is(Content.block(k.equals("ashen") ? "ashen_log" : "trumpet_log")), k);
			for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, 0, -8), at.offset(8, 16, 8))) if (h.getLevel().getBlockState(p).is(net.minecraft.tags.BlockTags.LOGS) || h.getLevel().getBlockState(p).is(net.minecraft.tags.BlockTags.LEAVES)) h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
		}
		h.succeed();
	}

	@GameTest(template = AllTests.EMPTY, timeoutTicks = 100)
	public void monsterBoxNeedsAPlayer(GameTestHelper h) {
		h.setBlock(2, 1, 2, Content.block("monster_box"));
		h.runAfterDelay(80, () -> {
			h.assertBlockPresent(Content.block("monster_box"), 2, 1, 2);
			h.assertEntityNotPresent(EntityType.ZOMBIE);
			h.succeed();
		});
	}
}
