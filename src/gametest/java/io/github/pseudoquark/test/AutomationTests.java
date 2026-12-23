package io.github.pseudoquark.test;

import io.github.pseudoquark.*;
import io.github.pseudoquark.block.VerticalSlabBlock;
import io.github.pseudoquark.entity.SeatEntity;
import io.github.pseudoquark.platform.Hooks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class AutomationTests {
	private static BlockState facing(Block b, Direction d) {
		return b.defaultBlockState().setValue(BlockStateProperties.FACING, d);
	}

	@GameTest
	public void pistonMovesChestWithContents(GameTestHelper h) {
		BlockPos chest = new BlockPos(2, 1, 1);
		h.setBlock(chest, Blocks.CHEST);
		h.getBlockEntity(chest, ChestBlockEntity.class).setItem(5, new ItemStack(Items.DIAMOND, 13));
		h.setBlock(1, 1, 1, facing(Blocks.PISTON, Direction.EAST));
		h.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(8, () -> {
			h.assertBlockPresent(Blocks.CHEST, 3, 1, 1);
			ItemStack s = h.getBlockEntity(new BlockPos(3, 1, 1), ChestBlockEntity.class).getItem(5);
			h.assertTrue(s.is(Items.DIAMOND) && s.getCount() == 13, "contents moved: " + s);
			h.assertItemEntityNotPresent(Items.DIAMOND);
			h.succeed();
		});
	}

	@GameTest
	public void pistonRefusesSpawner(GameTestHelper h) {
		h.setBlock(2, 1, 1, Blocks.SPAWNER);
		h.setBlock(1, 1, 1, facing(Blocks.PISTON, Direction.EAST));
		h.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(8, () -> {
			h.assertBlockPresent(Blocks.SPAWNER, 2, 1, 1);
			h.succeed();
		});
	}

	/** Half way through a push the data has to survive a save. */
	@GameTest
	public void movingChestSavesContents(GameTestHelper h) {
		BlockPos chest = new BlockPos(2, 1, 1);
		h.setBlock(chest, Blocks.CHEST);
		h.getBlockEntity(chest, ChestBlockEntity.class).setItem(0, new ItemStack(Items.EMERALD, 3));
		h.setBlock(1, 1, 1, facing(Blocks.PISTON, Direction.EAST));
		h.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK);
		boolean[] seen = {false};
		h.onEachTick(() -> {
			if (h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(3, 1, 1))) instanceof net.minecraft.world.level.block.piston.PistonMovingBlockEntity be)
				seen[0] |= be.saveWithoutMetadata(h.getLevel().registryAccess()).toString().contains("minecraft:emerald");
		});
		h.runAfterDelay(8, () -> {
			h.assertTrue(seen[0], "moving block entity carries the contents in its save data");
			h.succeed();
		});
	}

	@GameTest
	public void chainPullsBlockAlong(GameTestHelper h) {
		h.setBlock(2, 1, 1, Blocks.STONE);
		h.setBlock(2, 1, 2, Blocks.IRON_CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
		h.setBlock(2, 1, 3, Blocks.GOLD_BLOCK);
		h.setBlock(2, 1, 4, Blocks.DIAMOND_BLOCK);
		h.setBlock(1, 1, 1, facing(Blocks.PISTON, Direction.EAST));
		h.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(8, () -> {
			h.assertBlockPresent(Blocks.STONE, 3, 1, 1);
			h.assertBlockPresent(Blocks.IRON_CHAIN, 3, 1, 2);
			h.assertBlockPresent(Blocks.GOLD_BLOCK, 3, 1, 3);
			h.assertBlockPresent(Blocks.DIAMOND_BLOCK, 2, 1, 4);
			h.succeed();
		});
	}

	@GameTest
	public void crossChainDoesNotConnect(GameTestHelper h) {
		h.setBlock(2, 1, 1, Blocks.STONE);
		h.setBlock(2, 1, 2, Blocks.IRON_CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
		h.setBlock(1, 1, 1, facing(Blocks.PISTON, Direction.EAST));
		h.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(8, () -> {
			h.assertBlockPresent(Blocks.IRON_CHAIN, 2, 1, 2);
			h.succeed();
		});
	}

	@GameTest
	public void ironRodBreaksBlock(GameTestHelper h) {
		h.setBlock(2, 1, 1, facing(Content.block("iron_rod"), Direction.EAST));
		h.setBlock(3, 1, 1, Blocks.COBBLESTONE);
		h.setBlock(1, 1, 1, facing(Blocks.PISTON, Direction.EAST));
		h.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(8, () -> {
			h.assertBlockPresent(Content.block("iron_rod"), 3, 1, 1);
			h.assertItemEntityPresent(Items.COBBLESTONE);
			h.succeed();
		});
	}

	@GameTest
	public void ironRodStopsAtObsidian(GameTestHelper h) {
		h.setBlock(2, 1, 1, facing(Content.block("iron_rod"), Direction.EAST));
		h.setBlock(3, 1, 1, Blocks.OBSIDIAN);
		h.setBlock(1, 1, 1, facing(Blocks.PISTON, Direction.EAST));
		h.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(8, () -> {
			h.assertBlockPresent(Blocks.OBSIDIAN, 3, 1, 1);
			h.succeed();
		});
	}

	private static void dispense(GameTestHelper h, BlockPos at, Direction d, Item item) {
		h.setBlock(at, facing(Blocks.DISPENSER, d));
		h.getBlockEntity(at, DispenserBlockEntity.class).setItem(0, new ItemStack(item, 2));
		h.pulseRedstone(at.below(), 2);
	}

	@GameTest
	public void dispenserPlacesRotatedBlock(GameTestHelper h) {
		dispense(h, new BlockPos(1, 2, 1), Direction.EAST, Items.OAK_LOG);
		h.runAfterDelay(10, () -> {
			h.assertBlockProperty(new BlockPos(2, 2, 1), BlockStateProperties.AXIS, Direction.Axis.X);
			h.succeed();
		});
	}

	@GameTest
	public void dispenserKeepsNativeBehaviourAndBlockedItems(GameTestHelper h) {
		h.setBlock(2, 2, 1, Blocks.STONE);
		dispense(h, new BlockPos(1, 2, 1), Direction.EAST, Items.DIRT);
		dispense(h, new BlockPos(1, 2, 4), Direction.EAST, Items.TNT);
		h.runAfterDelay(10, () -> {
			h.assertContainerContains(new BlockPos(1, 2, 1), Items.DIRT);
			h.assertItemEntityNotPresent(Items.DIRT);
			h.assertEntityPresent(EntityTypes.TNT);
			h.killAllEntities();
			h.succeed();
		});
	}

	@GameTest
	public void dispenserPlantsSeedsAndExtendsRope(GameTestHelper h) {
		h.setBlock(2, 1, 1, Blocks.FARMLAND);
		dispense(h, new BlockPos(1, 2, 1), Direction.EAST, Items.WHEAT_SEEDS);
		h.setBlock(5, 7, 5, Blocks.STONE);
		h.setBlock(5, 6, 5, Content.block("rope"));
		dispense(h, new BlockPos(4, 6, 5), Direction.EAST, Content.item("rope"));
		h.runAfterDelay(10, () -> {
			h.assertBlockPresent(Blocks.WHEAT, 2, 2, 1);
			h.assertBlockPresent(Content.block("rope"), 5, 5, 5);
			h.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void chuteEjectsAndRedstoneStops(GameTestHelper h) {
		Block chute = Content.block("chute");
		h.setBlock(1, 4, 1, chute);
		h.setBlock(1, 5, 1, Blocks.HOPPER);
		h.getBlockEntity(new BlockPos(1, 5, 1), HopperBlockEntity.class).setItem(0, new ItemStack(Items.APPLE, 2));
		h.setBlock(4, 4, 1, chute);
		h.setBlock(5, 4, 1, Blocks.REDSTONE_BLOCK);
		h.setBlock(4, 5, 1, Blocks.HOPPER);
		h.getBlockEntity(new BlockPos(4, 5, 1), HopperBlockEntity.class).setItem(0, new ItemStack(Items.CARROT, 2));
		h.runAfterDelay(40, () -> {
			h.assertItemEntityCountIs(Items.APPLE, new BlockPos(1, 1, 1), 3, 2);
			h.assertItemEntityNotPresent(Items.CARROT);
			h.succeed();
		});
	}

	@GameTest
	public void obsidianPlateIgnoresMobs(GameTestHelper h) {
		BlockPos p = new BlockPos(1, 1, 1);
		h.setBlock(p, Content.block("obsidian_pressure_plate"));
		h.spawnWithNoFreeWill(EntityTypes.PIG, p);
		h.runAfterDelay(20, () -> {
			h.assertBlockProperty(p, BlockStateProperties.POWERED, false);
			h.succeed();
		});
	}

	@GameTest
	public void randomizerPowersExactlyOneSide(GameTestHelper h) {
		BlockPos p = new BlockPos(3, 1, 3);
		for (int x = 1; x < 6; x++) for (int z = 1; z < 6; z++) h.setBlock(x, 0, z, Blocks.STONE);
		h.setBlock(p, Content.block("redstone_randomizer").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		h.setBlock(2, 1, 3, Blocks.REDSTONE_WIRE);
		h.setBlock(4, 1, 3, Blocks.REDSTONE_WIRE);
		h.setBlock(3, 1, 2, Blocks.REDSTONE_BLOCK);
		h.setBlock(3, 1, 4, Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(10, () -> {
			int a = h.getBlockState(new BlockPos(2, 1, 3)).getValue(BlockStateProperties.POWER), b = h.getBlockState(new BlockPos(4, 1, 3)).getValue(BlockStateProperties.POWER);
			h.assertTrue((a == 0) != (b == 0), "one side only: " + a + "/" + b);
			h.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void troughBreedsWithoutExperience(GameTestHelper h) {
		for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) h.setBlock(x, 0, z, Blocks.GRASS_BLOCK);
		BlockPos p = new BlockPos(3, 1, 3);
		h.setBlock(p, Content.block("feeding_trough"));
		((net.minecraft.world.Container) h.getLevel().getBlockEntity(h.absolutePos(p))).setItem(0, new ItemStack(Items.WHEAT, 64));
		h.spawn(EntityTypes.COW, new BlockPos(2, 1, 3));
		h.spawn(EntityTypes.COW, new BlockPos(4, 1, 3));
		h.succeedWhen(() -> {
			h.assertTrue(h.getEntities(EntityTypes.COW).size() >= 3, "calf born");
			h.assertEntityNotPresent(EntityTypes.EXPERIENCE_ORB);
		});
	}

	@GameTest(maxTicks = 100)
	public void gravisandFloatsWhenPowered(GameTestHelper h) {
		h.setBlock(1, 1, 1, Blocks.STONE);
		h.setBlock(1, 2, 1, Content.block("gravisand"));
		h.setBlock(1, 6, 1, Blocks.STONE);
		h.setBlock(4, 4, 4, Content.block("gravisand"));
		h.setBlock(2, 2, 1, Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(40, () -> {
			h.assertBlockPresent(Content.block("gravisand"), 1, 5, 1);
			h.assertBlockPresent(Content.block("gravisand"), 4, 4, 4);
			h.succeed();
		});
	}

	@GameTest
	public void verticalSlabsMerge(GameTestHelper h) {
		Item slab = Content.item("oak_vertical_slab");
		var p = h.makeMockPlayer(GameType.SURVIVAL);
		h.setBlock(2, 1, 2, Blocks.STONE);
		ItemStack s = new ItemStack(slab, 3);
		p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, s);
		h.placeAt(p, s, new BlockPos(2, 1, 2), Direction.NORTH);
		BlockPos at = new BlockPos(2, 1, 1);
		h.assertBlockPresent(Content.block("oak_vertical_slab"), at);
		h.assertTrue(h.getBlockState(at).getValue(VerticalSlabBlock.TYPE) != VerticalSlabBlock.Type.DOUBLE, "single first");
		h.succeed();
	}

	/** Seats are never saved, which vanilla takes as a reason to refuse riders. */
	@GameTest
	public void stoolCanBeSatOn(GameTestHelper h) {
		BlockPos at = new BlockPos(1, 1, 1);
		h.setBlock(at, Content.block("white_stool"));
		var p = h.makeMockPlayer(GameType.SURVIVAL);
		h.useBlock(at, p);
		h.assertTrue(p.getVehicle() instanceof SeatEntity, "player sits on the stool: " + p.getVehicle());
		Entity seat = p.getVehicle();
		h.runAfterDelay(5, () -> {
			h.assertTrue(p.getVehicle() == seat && seat.isAlive(), "still seated");
			p.stopRiding();
			h.runAfterDelay(3, () -> {
				h.assertTrue(seat.isRemoved(), "seat is gone after standing up");
				h.succeed();
			});
		});
	}

	@GameTest
	public void chickenCanBeCarried(GameTestHelper h) {
		var chicken = h.spawn(EntityTypes.CHICKEN, new BlockPos(1, 1, 1));
		var p = h.makeMockPlayer(GameType.SURVIVAL);
		Hooks.useEntity(p, h.getLevel(), InteractionHand.MAIN_HAND, chicken);
		h.assertTrue(chicken.getVehicle() == p, "chicken sits on the player's head");
		chicken.discard();
		h.succeed();
	}
}
