package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.cubemob.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(AbstractCubeMob.class)
abstract class AbstractCubeMobMixin extends Mob {
	private AbstractCubeMobMixin(EntityType<? extends Mob> type, Level level) {
		super(type, level);
	}

	@ModifyExpressionValue(method = "remove", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/cubemob/AbstractCubeMob;getType()Lnet/minecraft/world/entity/EntityType;"))
	private EntityType<?> pseudoquark$magma(EntityType<?> original) {
		return original == EntityTypes.SLIME && Features.on("slimes_to_magma_cubes") && getBlockStateOn().is(Blocks.MAGMA_BLOCK) ? EntityTypes.MAGMA_CUBE : original;
	}
}
