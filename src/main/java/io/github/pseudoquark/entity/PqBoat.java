package io.github.pseudoquark.entity;

import io.github.pseudoquark.Content;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;

/** A boat of one of our own woods; which one is told by its entity type. */
public class PqBoat extends Boat {
	public PqBoat(EntityType<? extends Boat> type, Level level) {
		super(type, level);
	}

	/** Id of the boat's type, which is that of its item as well. */
	public static String id(Entity boat) {
		return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(boat.getType()).getPath();
	}

	@Override
	public Item getDropItem() {
		return Content.item(PqBoat.id(this));
	}

	/** A boat that breaks in a fall leaves planks of the wood the game thinks it is made of. */
	@Override
	public ItemEntity spawnAtLocation(ItemLike item) {
		return super.spawnAtLocation(item.asItem() == Items.OAK_PLANKS ? Content.item(PqBoat.id(this).replaceAll("(_chest)?_boat$", "_planks")) : item);
	}
}
