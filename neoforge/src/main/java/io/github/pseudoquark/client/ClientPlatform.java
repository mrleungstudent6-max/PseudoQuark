package io.github.pseudoquark.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientPlatform {
	private ClientPlatform() {}

	/** Does nothing on servers without the mod. */
	public static void send(CustomPacketPayload payload) {
		var c = Minecraft.getInstance().getConnection();
		if (c != null && c.hasChannel(payload)) PacketDistributor.sendToServer(payload);
	}

	public static BakedModel model(ResourceLocation id) {
		return Minecraft.getInstance().getModelManager().getStandaloneModel(id);
	}
}
