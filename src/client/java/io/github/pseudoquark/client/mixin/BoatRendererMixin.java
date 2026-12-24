package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import io.github.pseudoquark.client.Renderers;
import java.util.Map;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BoatRenderer.class)
abstract class BoatRendererMixin {
	/** The game keeps a model and a texture for each of its own woods; ours take the model of oak. */
	@WrapOperation(method = "render(Lnet/minecraft/world/entity/vehicle/Boat;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
	private Object pseudoquark$texture(Map<?, ?> all, Object wood, Operation<Object> op, @Local(argsOnly = true) Boat boat) {
		Object found = op.call(all, wood);
		ResourceLocation ours = Renderers.boatTexture(boat);
		return ours == null ? found : Pair.of(ours, ((Pair<?, ?>) found).getSecond());
	}
}
