package io.github.pseudoquark.test;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;

/** What later versions' test helper brings along. */
final class Kit {
	private Kit() {}

	static <T extends Entity> List<T> entities(GameTestHelper h, EntityType<T> type) {
		AABB[] all = {new AABB(h.absolutePos(BlockPos.ZERO))};
		h.forEveryBlockInStructure(p -> all[0] = all[0].minmax(new AABB(h.absolutePos(p))));
		return h.getLevel().getEntities(type, all[0], Entity::isAlive);
	}

	private static boolean dropped(GameTestHelper h, Item item) {
		return entities(h, EntityType.ITEM).stream().map(ItemEntity::getItem).anyMatch(s -> s.is(item));
	}

	static void assertItem(GameTestHelper h, Item item) {
		h.assertTrue(dropped(h, item), "expected item " + item);
	}

	static void assertNoItem(GameTestHelper h, Item item) {
		h.assertFalse(dropped(h, item), "did not expect item " + item);
	}
}
