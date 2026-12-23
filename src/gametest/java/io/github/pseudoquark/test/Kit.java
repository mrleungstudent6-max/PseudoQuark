package io.github.pseudoquark.test;

import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.*;

/** What later versions' test helper brings along. */
final class Kit {
	private Kit() {}

	static void assertTrue(GameTestHelper h, boolean ok, String what) {
		if (!ok) h.fail(what);
	}

	static void assertFalse(GameTestHelper h, boolean bad, String what) {
		assertTrue(h, !bad, what);
	}

	/** The helper's own mock player is in creative mode. */
	static Player survivor(GameTestHelper h) {
		return new Player(h.getLevel(), BlockPos.ZERO, 0, new GameProfile(UUID.randomUUID(), "test-mock-player")) {
			@Override
			public boolean isSpectator() {
				return false;
			}

			@Override
			public boolean isCreative() {
				return false;
			}
		};
	}

	static void move(Entity e, Vec3 to) {
		e.setPos(to.x, to.y, to.z);
	}

	static ServerPlayer serverPlayer(GameTestHelper h) {
		ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), new GameProfile(UUID.randomUUID(), "test-mock-player"), new net.minecraft.server.level.ServerPlayerGameMode(h.getLevel())) {
			@Override
			public boolean isSpectator() {
				return false;
			}

			@Override
			public boolean isCreative() {
				return true;
			}
		};
		// without all the packets of the player list's own way
		new ServerGamePacketListenerImpl(h.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), p);
		h.getLevel().getServer().getPlayerList().getPlayers().add(p);
		h.getLevel().addNewPlayer(p);
		return p;
	}

	static <T extends Entity> List<T> entities(GameTestHelper h, EntityType<T> type) {
		AABB[] all = {new AABB(h.absolutePos(BlockPos.ZERO))};
		h.forEveryBlockInStructure(p -> all[0] = all[0].minmax(new AABB(h.absolutePos(p))));
		return h.getLevel().getEntities(type, all[0], Entity::isAlive);
	}

	static void placeAt(GameTestHelper h, Player p, ItemStack s, BlockPos on, Direction side) {
		BlockPos at = h.absolutePos(on.relative(side));
		s.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), side, at, false)));
	}

	static void useBlock(GameTestHelper h, BlockPos pos, Player p) {
		BlockPos at = h.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, true);
		if (!h.getLevel().getBlockState(at).use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit).consumesAction()) p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
	}

	private static boolean dropped(GameTestHelper h, Item item) {
		return entities(h, EntityType.ITEM).stream().map(ItemEntity::getItem).anyMatch(s -> s.getItem() == item);
	}

	static void assertItem(GameTestHelper h, Item item) {
		Kit.assertTrue(h, dropped(h, item), "expected item " + item);
	}

	static void assertNoItem(GameTestHelper h, Item item) {
		Kit.assertFalse(h, dropped(h, item), "did not expect item " + item);
	}
}
