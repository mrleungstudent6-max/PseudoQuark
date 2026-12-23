package io.github.pseudoquark.client;

import java.util.*;
import net.fabricmc.fabric.api.client.model.loading.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class ClientPlatform {
	static final Map<ResourceLocation, ExtraModelKey<BlockStateModel>> MODELS = Map.of(Renderers.FRAME, ExtraModelKey.create(Renderers.FRAME::toString), Renderers.FRAME_MAP, ExtraModelKey.create(Renderers.FRAME_MAP::toString));

	private ClientPlatform() {}

	/** Does nothing on servers without the mod. */
	public static void send(CustomPacketPayload payload) {
		if (ClientPlayNetworking.canSend(payload.type())) ClientPlayNetworking.send(payload);
	}

	public static BlockStateModel model(ResourceLocation id) {
		return Minecraft.getInstance().getModelManager().getModel(MODELS.get(id));
	}
}
