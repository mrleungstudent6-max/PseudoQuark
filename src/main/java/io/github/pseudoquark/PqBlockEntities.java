package io.github.pseudoquark;

import io.github.pseudoquark.block.*;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.*;

public final class PqBlockEntities {
	public static BlockEntityType<ChuteBlock.Entity> CHUTE;
	public static BlockEntityType<EnderWatcherBlock.Entity> ENDER_WATCHER;
	public static BlockEntityType<TroughBlock.Entity> TROUGH;
	public static BlockEntityType<MonsterBoxBlock.Entity> MONSTER_BOX;

	private PqBlockEntities() {}

	private static <T extends BlockEntity> BlockEntityType<T> reg(String id, FabricBlockEntityTypeBuilder.Factory<T> f) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, PseudoQuark.id(id), FabricBlockEntityTypeBuilder.<T>create(f, Content.block(id)).build());
	}

	public static void init() {
		CHUTE = reg("chute", ChuteBlock.Entity::new);
		ENDER_WATCHER = reg("ender_watcher", EnderWatcherBlock.Entity::new);
		TROUGH = reg("feeding_trough", TroughBlock.Entity::new);
		MONSTER_BOX = reg("monster_box", MonsterBoxBlock.Entity::new);
		Content.blocksOfType("chest").forEach(BlockEntityTypes.CHEST::addValidBlock);
		Content.blocksOfType("furnace").forEach(BlockEntityTypes.FURNACE::addValidBlock);
	}
}
