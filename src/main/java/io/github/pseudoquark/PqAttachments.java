package io.github.pseudoquark;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.minecraft.network.codec.ByteBufCodecs;

/** Extra persistent state on vanilla entities. */
public final class PqAttachments {
	public static final AttachmentType<Long> TROUGH_COOLDOWN = AttachmentRegistry.createPersistent(PseudoQuark.id("trough_cooldown"), Codec.LONG);
	public static final AttachmentType<Boolean> TROUGH_FED = AttachmentRegistry.createPersistent(PseudoQuark.id("trough_fed"), Codec.BOOL);
	public static final AttachmentType<Boolean> FROM_MONSTER_BOX = AttachmentRegistry.createPersistent(PseudoQuark.id("from_monster_box"), Codec.BOOL);
	/** Baby that never grows up (poisonous potato). */
	public static final AttachmentType<Boolean> STUNTED = AttachmentRegistry.createPersistent(PseudoQuark.id("stunted"), Codec.BOOL);
	/** RGB colour of a dyed item frame, synced to clients. */
	public static final AttachmentType<Integer> FRAME_COLOR = AttachmentRegistry.create(PseudoQuark.id("frame_color"), b -> b.persistent(Codec.INT).syncWith(ByteBufCodecs.INT, AttachmentSyncPredicate.all()));

	private PqAttachments() {}

	public static void init() {}
}
