package io.github.pseudoquark.client;

import io.github.pseudoquark.PseudoQuark;
import io.github.pseudoquark.platform.ForgeMain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public final class ClientPlatform {
	/** Vanilla loads the item frame models in the same way: as states of a block that does not exist. */
	static final ResourceLocation FRAME = PseudoQuark.id("tinted_item_frame");
	private static final BooleanProperty MAP = BooleanProperty.create("map");
	static final StateDefinition<Block, BlockState> FRAMES = new StateDefinition.Builder<Block, BlockState>(Blocks.AIR).add(MAP).create(Block::defaultBlockState, BlockState::new);

	private ClientPlatform() {}

	/** Does nothing on servers without the mod. */
	public static void send(CustomPacketPayload payload) {
		var c = Minecraft.getInstance().getConnection();
		if (c != null && ForgeMain.CHANNEL.isRemotePresent(c.getConnection())) ForgeMain.CHANNEL.send(payload, c.getConnection());
	}

	public static BakedModel model(ResourceLocation id) {
		return Minecraft.getInstance().getModelManager().getModel(new net.minecraft.client.resources.model.ModelResourceLocation(FRAME, "map=" + id.equals(Renderers.FRAME_MAP)));
	}
}
