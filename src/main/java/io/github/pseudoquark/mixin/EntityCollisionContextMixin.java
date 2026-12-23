package io.github.pseudoquark.mixin;

import io.github.pseudoquark.block.LookingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityCollisionContext.class)
abstract class EntityCollisionContextMixin implements LookingEntity {
	@Unique
	private Entity pseudoquark$entity;

	@Inject(method = "<init>(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
	private void pseudoquark$keep(Entity e, CallbackInfo ci) {
		pseudoquark$entity = e;
	}

	@Override
	public Entity pseudoquark$entity() {
		return pseudoquark$entity;
	}
}
