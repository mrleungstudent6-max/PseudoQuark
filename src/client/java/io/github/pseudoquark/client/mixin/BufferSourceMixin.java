package io.github.pseudoquark.client.mixin;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.pseudoquark.client.ItemLooks;
import java.util.SequencedMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiBufferSource.BufferSource.class)
abstract class BufferSourceMixin {
	@Shadow
	@Final
	protected SequencedMap<RenderType, ByteBufferBuilder> fixedBuffers;

	@Inject(method = "getBuffer", at = @At("HEAD"))
	private void pseudoquark$glints(RenderType type, CallbackInfoReturnable<VertexConsumer> cir) {
		if (ItemLooks.ownBuffer(type) && fixedBuffers.containsKey(RenderTypes.glint()) && !fixedBuffers.containsKey(type)) fixedBuffers.put(type, new ByteBufferBuilder(type.bufferSize()));
	}
}
