package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ChestRenderer.class)
abstract class ChestRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At("RETURN"))
	private void pseudoquark$wood(BlockEntity be, ChestRenderState state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay overlay, CallbackInfo ci) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock());
		state.setData(Renderers.CHEST, id.getNamespace().equals(PseudoQuark.ID) ? id.getPath() : null);
	}

	@ModifyExpressionValue(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Sheets;chooseSprite(Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState$ChestMaterialType;Lnet/minecraft/world/level/block/state/properties/ChestType;)Lnet/minecraft/client/resources/model/sprite/SpriteId;"))
	private SpriteId pseudoquark$sprite(SpriteId vanilla, ChestRenderState state) {
		String wood = state.getData(Renderers.CHEST);
		return wood == null ? vanilla : Sheets.CHEST_MAPPER.apply(PseudoQuark.id(wood + (state.type == ChestType.LEFT ? "_left" : state.type == ChestType.RIGHT ? "_right" : "")));
	}
}
