package io.github.pseudoquark.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class ClientPlatform {
	private ClientPlatform() {}

	/** Does nothing on servers without the mod. */
	public static void send(CustomPacketPayload payload) {
		if (ClientPlayNetworking.canSend(payload.type())) ClientPlayNetworking.send(payload);
	}

	public static BakedModel model(ResourceLocation id) {
		return Minecraft.getInstance().getModelManager().getModel(id);
	}
}
