package io.github.pseudoquark.client;

import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Twelve short poses, written as plain functions of time. Purely visual. */
public final class Emotes {
	public record Pose(int emote, float time) {}

	public static final RenderStateDataKey<Pose> KEY = RenderStateDataKey.create(() -> "pseudoquark emote");
	private static final float LENGTH = 50, DANCE = 120;
	private static final Map<Integer, float[]> PLAYING = new HashMap<>();

	private Emotes() {}

	public static void play(int entity, int emote) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) PLAYING.put(entity, new float[]{emote, mc.level.getGameTime() & 0xFFFFF});
	}

	public static void clear() {
		PLAYING.clear();
	}

	/** Null when nothing is playing; an entity that moves fast stops its emote. */
	public static Pose of(Entity e, float partial) {
		float[] p = PLAYING.get(e.getId());
		if (p == null) return null;
		float t = (e.level().getGameTime() & 0xFFFFF) - p[1] + partial;
		if (t < 0 || t > (p[0] == 11 ? DANCE : LENGTH) || e.isRemoved()) {
			PLAYING.remove(e.getId());
			return null;
		}
		return new Pose((int) p[0], t);
	}

	private static float mix(float from, float to, float k) {
		return from + (to - from) * k;
	}

	public static void apply(HumanoidModel<?> m, Pose p) {
		float t = p.time, end = p.emote == 11 ? DANCE : LENGTH, k = Math.clamp(Math.min(t / 6, (end - t) / 6), 0F, 1F), s = Mth.sin(t * 0.6F);
		float pi = (float) Math.PI;
		switch (p.emote) {
			case 0 -> { // wave
				m.rightArm.xRot = mix(m.rightArm.xRot, 0, k);
				m.rightArm.zRot = mix(m.rightArm.zRot, 2.6F + s * 0.35F, k);
			}
			case 1 -> m.head.xRot += k * (0.2F + Mth.sin(t * 0.8F) * 0.3F);
			case 2 -> m.head.yRot += k * Mth.sin(t * 0.8F) * 0.6F;
			case 3 -> { // salute
				m.rightArm.xRot = mix(m.rightArm.xRot, -2.1F, k);
				m.rightArm.yRot = mix(m.rightArm.yRot, -0.5F, k);
				m.rightArm.zRot = mix(m.rightArm.zRot, 0.35F, k);
			}
			case 4 -> { // cheer
				m.rightArm.xRot = mix(m.rightArm.xRot, pi + s * 0.3F, k);
				m.leftArm.xRot = mix(m.leftArm.xRot, pi - s * 0.3F, k);
				m.rightArm.zRot = mix(m.rightArm.zRot, 0.25F, k);
				m.leftArm.zRot = mix(m.leftArm.zRot, -0.25F, k);
			}
			case 5 -> { // clap
				float gap = 0.35F + Math.abs(Mth.sin(t * 0.7F)) * 0.4F;
				m.rightArm.xRot = m.leftArm.xRot = mix(m.rightArm.xRot, -1.4F, k);
				m.rightArm.yRot = mix(m.rightArm.yRot, -0.9F + gap, k);
				m.leftArm.yRot = mix(m.leftArm.yRot, 0.9F - gap, k);
			}
			case 6 -> { // point where you look
				m.rightArm.xRot = mix(m.rightArm.xRot, -pi / 2 + m.head.xRot, k);
				m.rightArm.yRot = mix(m.rightArm.yRot, m.head.yRot, k);
			}
			case 7 -> { // shrug
				m.rightArm.xRot = m.leftArm.xRot = mix(m.rightArm.xRot, -0.7F, k);
				m.rightArm.zRot = mix(m.rightArm.zRot, 0.8F, k);
				m.leftArm.zRot = mix(m.leftArm.zRot, -0.8F, k);
				m.head.zRot += 0.25F * k;
			}
			case 8 -> { // facepalm
				m.rightArm.xRot = mix(m.rightArm.xRot, -2.0F, k);
				m.rightArm.yRot = mix(m.rightArm.yRot, -0.65F, k);
				m.head.xRot = mix(m.head.xRot, 0.55F, k);
			}
			case 9 -> m.head.xRot = mix(m.head.xRot, Mth.sin(t * 1.2F) * 0.7F, k);
			case 10 -> { // weep
				m.head.xRot = mix(m.head.xRot, 0.6F + s * 0.06F, k);
				m.rightArm.xRot = m.leftArm.xRot = mix(m.rightArm.xRot, -1.95F, k);
				m.rightArm.yRot = mix(m.rightArm.yRot, -0.45F, k);
				m.leftArm.yRot = mix(m.leftArm.yRot, 0.45F, k);
			}
			case 11 -> { // dance
				m.rightArm.xRot = mix(m.rightArm.xRot, -1.2F + s, k);
				m.leftArm.xRot = mix(m.leftArm.xRot, -1.2F - s, k);
				m.rightLeg.xRot = mix(m.rightLeg.xRot, s * 0.6F, k);
				m.leftLeg.xRot = mix(m.leftLeg.xRot, -s * 0.6F, k);
				m.head.zRot += s * 0.25F * k;
				m.body.yRot += s * 0.2F * k;
			}
			default -> {}
		}
	}
}
