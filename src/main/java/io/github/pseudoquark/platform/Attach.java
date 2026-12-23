package io.github.pseudoquark.platform;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;

/** Extra saved state on a vanilla entity. `sync` is null for state that only the server knows. */
public record Attach<T>(String id, Codec<T> codec, boolean keepOnDeath, StreamCodec<? super RegistryFriendlyByteBuf, T> sync) {
	public T get(Entity e) {
		return Platform.getData(e, this);
	}

	public T get(Entity e, T fallback) {
		T v = get(e);
		return v == null ? fallback : v;
	}

	/** Null removes the value. */
	public void set(Entity e, T value) {
		Platform.setData(e, this, value);
	}
}
