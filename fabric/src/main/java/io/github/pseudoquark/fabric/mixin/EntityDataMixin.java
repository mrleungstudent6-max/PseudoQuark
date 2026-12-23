package io.github.pseudoquark.fabric.mixin;

import io.github.pseudoquark.platform.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Fabric API cannot attach data to entities in this version. */
@Mixin(Entity.class)
abstract class EntityDataMixin implements Platform.Data {
	@Unique
	private final Map<Attach<?>, Object> pseudoquark$data = new HashMap<>(0);

	@Override
	public Map<Attach<?>, Object> pseudoquark$data() {
		return pseudoquark$data;
	}

	@Inject(method = "saveWithoutId", at = @At("RETURN"))
	private void pseudoquark$save(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
		Platform.save((Entity) (Object) this, cir.getReturnValue());
	}

	@Inject(method = "load", at = @At("RETURN"))
	private void pseudoquark$load(CompoundTag tag, CallbackInfo ci) {
		Platform.load((Entity) (Object) this, tag);
	}
}
