package io.github.pseudoquark.platform;

import io.github.pseudoquark.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** One piece of synced entity state on its way to a client; a null value means removed. */
public record EntityData<T>(int entity, Attach<T> kind, T value) implements CustomPacketPayload {
	public static final Type<EntityData<?>> TYPE = new Type<>(PseudoQuark.id("entity_data"));
	public static final StreamCodec<RegistryFriendlyByteBuf, EntityData<?>> CODEC = StreamCodec.of((b, d) -> d.write(b), b -> read(b, b.readVarInt(), PqAttachments.ALL.get(b.readVarInt())));

	private void write(RegistryFriendlyByteBuf b) {
		b.writeVarInt(entity);
		b.writeVarInt(PqAttachments.ALL.indexOf(kind));
		b.writeBoolean(value != null);
		if (value != null) kind.sync().encode(b, value);
	}

	private static <T> EntityData<T> read(RegistryFriendlyByteBuf b, int entity, Attach<T> kind) {
		return new EntityData<>(entity, kind, b.readBoolean() ? kind.sync().decode(b) : null);
	}

	/** Runs on the client. */
	public void apply(Level l) {
		Entity e = l == null ? null : l.getEntity(entity);
		if (e != null) kind.set(e, value);
	}

	@Override
	public Type<EntityData<?>> type() {
		return TYPE;
	}
}
