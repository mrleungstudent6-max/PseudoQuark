package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.pseudoquark.client.Renderers;
import io.github.pseudoquark.entity.PqEntities;
import java.util.*;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LayerDefinitions.class)
abstract class LayerDefinitionsMixin {
	/** Our boats have the shape of the game's own. */
	@ModifyReturnValue(method = "createRoots", at = @At("RETURN"))
	private static Map<ModelLayerLocation, LayerDefinition> pseudoquark$boats(Map<ModelLayerLocation, LayerDefinition> roots) {
		Map<ModelLayerLocation, LayerDefinition> out = new HashMap<>(roots);
		for (String id : PqEntities.BOATS.keySet()) out.put(Renderers.boatLayer(id), id.endsWith("_chest_boat") ? BoatModel.createChestBoatModel() : BoatModel.createBoatModel());
		return out;
	}
}
