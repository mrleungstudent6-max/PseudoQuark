package io.github.pseudoquark.block;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/** Whose collision is asked for; EntityCollisionContextMixin keeps what this version throws away. */
public interface LookingEntity {
	@Nullable Entity pseudoquark$entity();

	static @Nullable Entity of(CollisionContext c) {
		return c instanceof LookingEntity e ? e.pseudoquark$entity() : null;
	}
}
