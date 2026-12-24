package io.github.pseudoquark.entity;

import io.github.pseudoquark.PseudoQuark;
import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.vehicle.*;

public final class PqEntities {
	public static final EntityType<SeatEntity> SEAT = reg("seat", EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC).sized(0.4F, 0.1F).noSummon().noSave().clientTrackingRange(10));
	public static final EntityType<FallingBlockEntity> GRAVISAND = reg("gravisand", EntityType.Builder.<FallingBlockEntity>of(RisingBlockEntity::new, MobCategory.MISC).sized(0.98F, 0.98F).clientTrackingRange(10).updateInterval(20));
	public static final EntityType<TorchArrow> TORCH_ARROW = reg("torch_arrow", EntityType.Builder.<TorchArrow>of(TorchArrow::new, MobCategory.MISC).sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20));
	public static final EntityType<Pickarang> PICKARANG = reg("pickarang", EntityType.Builder.<Pickarang>of(Pickarang::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(5).updateInterval(2));
	public static final EntityType<GlassItemFrame> GLASS_FRAME = reg("glass_item_frame", EntityType.Builder.<GlassItemFrame>of(GlassItemFrame::new, MobCategory.MISC).sized(0.5F, 0.5F).eyeHeight(0.0F).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE));

	/** The boats of our own woods by the id of their item. */
	public static final Map<String, EntityType<Boat>> BOATS = new LinkedHashMap<>();

	static {
		for (String wood : new String[]{"ashen", "azalea", "trumpet"}) for (String kind : new String[]{"_boat", "_chest_boat"}) boat(wood + kind);
	}

	private PqEntities() {}

	private static void boat(String id) {
		boolean chest = id.endsWith("_chest_boat");
		EntityType.EntityFactory<Boat> maker = chest ? PqChestBoat::new : PqBoat::new;
		BOATS.put(id, reg(id, EntityType.Builder.<Boat>of(maker, MobCategory.MISC).sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10)));
	}


	private static <T extends Entity> EntityType<T> reg(String id, EntityType.Builder<T> b) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, PseudoQuark.id(id));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, b.build());
	}

	public static void init() {}
}
