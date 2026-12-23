package io.github.pseudoquark.client;

import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class ClientPlatform {
	static final Map<Identifier, StandaloneModelKey<BlockStateModel>> MODELS = Map.of(Renderers.FRAME, new StandaloneModelKey<>(Renderers.FRAME::toString), Renderers.FRAME_MAP, new StandaloneModelKey<>(Renderers.FRAME_MAP::toString));

	private ClientPlatform() {}

	/** Does nothing on servers without the mod. */
	public static void send(CustomPacketPayload payload) {
		var c = Minecraft.getInstance().getConnection();
		if (c != null && c.hasChannel(payload)) ClientPacketDistributor.sendToServer(payload);
	}

	public static BlockStateModel model(Identifier id) {
		return Minecraft.getInstance().getModelManager().getStandaloneModel(MODELS.get(id));
	}
}
