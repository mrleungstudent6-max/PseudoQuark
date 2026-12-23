package io.github.pseudoquark.platform;

import io.github.pseudoquark.block.SimpleBlocks.CrystalLamp;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.*;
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

	static CrystalLamp lamp(int rgb, BlockBehaviour.Properties p) {
		return new CrystalLamp(rgb, p) {
			@Override
			public Integer getBeaconColorMultiplier(BlockState state, LevelReader level, BlockPos pos, BlockPos beacon) {
				return this.rgb;
			}
		};
	}
}
