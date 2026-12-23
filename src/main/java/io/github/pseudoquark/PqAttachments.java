package io.github.pseudoquark;

import com.mojang.serialization.Codec;
import io.github.pseudoquark.platform.*;
import java.util.List;
import net.minecraft.core.GlobalPos;

/** Extra persistent state on vanilla entities. */
public final class PqAttachments {
	public static final Attach<Long> TROUGH_COOLDOWN = new Attach<>("trough_cooldown", Codec.LONG, false, false);
	public static final Attach<Boolean> TROUGH_FED = new Attach<>("trough_fed", Codec.BOOL, false, false);
	public static final Attach<Boolean> FROM_MONSTER_BOX = new Attach<>("from_monster_box", Codec.BOOL, false, false);
	public static final Attach<Boolean> GOLDEN_FED = new Attach<>("golden_fed", Codec.BOOL, false, false);
	/** Never grows up. */
	public static final Attach<Boolean> AGE_LOCKED = new Attach<>("age_locked", Codec.BOOL, false, false);
	/** Where the player entered the Nether. */
	public static final Attach<GlobalPos> NETHER_PORTAL = new Attach<>("nether_portal", GlobalPos.CODEC, true, false);
	/** RGB colour of a dyed item frame, synced to clients. */
	public static final Attach<Integer> FRAME_COLOR = new Attach<>("frame_color", Codec.INT, false, true);

	public static final List<Attach<?>> ALL = Java8.list(TROUGH_COOLDOWN, TROUGH_FED, FROM_MONSTER_BOX, GOLDEN_FED, AGE_LOCKED, NETHER_PORTAL, FRAME_COLOR);

	private PqAttachments() {}
}
