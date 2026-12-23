package io.github.pseudoquark.client;

import net.fabricmc.fabric.api.client.model.BakedModelManagerHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import io.github.pseudoquark.Net;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class ClientPlatform {
	private ClientPlatform() {}

	/** Does nothing on servers without the mod. */
	public static void send(Net.Message m) {
		if (!ClientPlayNetworking.canSend(m.channel())) return;
		FriendlyByteBuf b = PacketByteBufs.create();
		m.write(b);
		ClientPlayNetworking.send(m.channel(), b);
	}

	public static BakedModel model(ResourceLocation id) {
		return BakedModelManagerHelper.getModel(Minecraft.getInstance().getModelManager(), id);
	}
}
