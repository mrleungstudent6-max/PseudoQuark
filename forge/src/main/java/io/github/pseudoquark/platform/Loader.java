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

	static CrystalLamp lamp(int rgb, BlockBehaviour.Properties p) {
		return new CrystalLamp(rgb, p) {
			@Override
			public int getBeaconColorMultiplier(BlockState state, LevelReader level, BlockPos pos, BlockPos beacon) {
				// -1 would mean: no colour
				return this.rgb == -1 ? 0xFFFEFEFE : this.rgb;
			}
		};
	}
}
