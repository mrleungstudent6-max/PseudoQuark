package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import java.io.IOException;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** The camera's filter takes the place of whatever effect looking through a mob's eyes has. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@Shadow
	@Final
	Minecraft minecraft;
	@Unique
	private PostChain pseudoquark$chain;
	@Unique
	private ResourceLocation pseudoquark$loaded;

	/** Kept until another filter is chosen; null when there is none or it could not be loaded. */
	@Unique
	private PostChain pseudoquark$filter() {
		ResourceLocation wanted = CameraMode.effect();
		if (Objects.equals(wanted, pseudoquark$loaded)) return pseudoquark$chain;
		if (pseudoquark$chain != null) pseudoquark$chain.close();
		pseudoquark$chain = null;
		pseudoquark$loaded = wanted;
		if (wanted != null) try {
			pseudoquark$chain = new PostChain(minecraft.getTextureManager(), minecraft.getResourceManager(), minecraft.getMainRenderTarget(), new ResourceLocation(wanted.getNamespace(), "shaders/post/" + wanted.getPath() + ".json"));
			pseudoquark$chain.resize(minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight());
		} catch (IOException | com.google.gson.JsonSyntaxException e) {
			PseudoQuark.LOG.warn("Camera filter {} is broken", wanted, e);
		}
		return pseudoquark$chain;
	}

	@ModifyExpressionValue(method = "render", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/client/renderer/GameRenderer;postEffect:Lnet/minecraft/client/renderer/PostChain;"))
	private PostChain pseudoquark$filter(PostChain original) {
		PostChain f = pseudoquark$filter();
		return f == null ? original : f;
	}

	@ModifyExpressionValue(method = "render", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/client/renderer/GameRenderer;effectActive:Z"))
	private boolean pseudoquark$filterActive(boolean original) {
		return original || pseudoquark$chain != null;
	}

	@Inject(method = "resize", at = @At("RETURN"))
	private void pseudoquark$resize(int w, int h, CallbackInfo ci) {
		if (pseudoquark$chain != null) pseudoquark$chain.resize(w, h);
	}
}
