package io.github.pseudoquark;

import io.github.pseudoquark.platform.Platform;
import java.util.Set;
import io.github.pseudoquark.block.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.*;

public final class PqBlockEntities {
	public static BlockEntityType<ChuteBlock.Entity> CHUTE;
	public static BlockEntityType<EnderWatcherBlock.Entity> ENDER_WATCHER;
	public static BlockEntityType<TroughBlock.Entity> TROUGH;
	public static BlockEntityType<MonsterBoxBlock.Entity> MONSTER_BOX;

	private PqBlockEntities() {}

	private static <T extends BlockEntity> BlockEntityType<T> reg(String id, BlockEntityType.BlockEntitySupplier<T> f) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, PseudoQuark.id(id), new BlockEntityType<T>(f, Set.of(Content.block(id))));
	}

	public static void init() {
		CHUTE = reg("chute", ChuteBlock.Entity::new);
		ENDER_WATCHER = reg("ender_watcher", EnderWatcherBlock.Entity::new);
		TROUGH = reg("feeding_trough", TroughBlock.Entity::new);
		MONSTER_BOX = reg("monster_box", MonsterBoxBlock.Entity::new);
		Content.blocksOfType("chest").forEach(b -> Platform.addValid(BlockEntityTypes.CHEST, b));
		Content.blocksOfType("sign").forEach(b -> Platform.addValid(BlockEntityTypes.SIGN, b));
		Content.blocksOfType("wall_sign").forEach(b -> Platform.addValid(BlockEntityTypes.SIGN, b));
		Content.blocksOfType("hanging_sign").forEach(b -> Platform.addValid(BlockEntityTypes.HANGING_SIGN, b));
		Content.blocksOfType("wall_hanging_sign").forEach(b -> Platform.addValid(BlockEntityTypes.HANGING_SIGN, b));
		Content.blocksOfType("furnace").forEach(b -> Platform.addValid(BlockEntityTypes.FURNACE, b));
	}
}
