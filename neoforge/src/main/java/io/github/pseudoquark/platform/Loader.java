package io.github.pseudoquark.platform;

import java.nio.file.Path;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;

final class Loader {
	private Loader() {}

	static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	static void send(ServerPlayer p, CustomPacketPayload payload) {
		if (p.connection != null && p.connection.hasChannel(payload)) PacketDistributor.sendToPlayer(p, payload);
	}

	/** Without a holder: this transformer is not the one on the stack. */
	static InteractionResult transform(BlockTransformer t, UseOnContext c) {
		return t.transformBlock(c, null);
	}
}
