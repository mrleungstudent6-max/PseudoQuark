package io.github.pseudoquark.platform;

import java.nio.file.Path;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.fml.loading.FMLPaths;

final class Loader {
	private Loader() {}

	static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	static void send(ServerPlayer p, CustomPacketPayload payload) {
		if (p.connection != null && ForgeMain.CHANNEL.isRemotePresent(p.connection.getConnection())) ForgeMain.CHANNEL.send(payload, p.connection.getConnection());
	}

	static InteractionResult transform(BlockTransformer t, UseOnContext c) {
		return t.transformBlock(c);
	}
}
