package io.github.pseudoquark.client;

import io.github.pseudoquark.PseudoQuark;
import io.github.pseudoquark.platform.ForgeMain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class ClientPlatform {
	/** Vanilla loads the item frame models in the same way: as states of a block that does not exist. */
	static final ResourceLocation FRAME = PseudoQuark.id("tinted_item_frame");
	static final StateDefinition<Block, BlockState> FRAMES = new StateDefinition.Builder<Block, BlockState>(Blocks.AIR).add(BlockStateProperties.MAP).create(Block::defaultBlockState, BlockState::new);

	private ClientPlatform() {}

	/** Does nothing on servers without the mod. */
	public static void send(CustomPacketPayload payload) {
		var c = Minecraft.getInstance().getConnection();
		if (c != null && ForgeMain.CHANNEL.isRemotePresent(c.getConnection())) ForgeMain.CHANNEL.send(payload, c.getConnection());
	}

	public static BlockStateModel model(ResourceLocation id) {
		return Minecraft.getInstance().getModelManager().getBlockModelShaper().getBlockModel(FRAMES.any().setValue(BlockStateProperties.MAP, id.equals(Renderers.FRAME_MAP)));
	}
}
