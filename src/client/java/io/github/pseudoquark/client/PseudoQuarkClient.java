package io.github.pseudoquark.client;

import net.minecraft.network.chat.TranslatableComponent;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.Placement;
import java.util.*;
import net.minecraft.client.*;
import io.github.pseudoquark.entity.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Block;
import org.lwjgl.glfw.GLFW;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.*;

public final class PseudoQuarkClient {
	private static final String CATEGORY = "key.category.pseudoquark.main";
	public static final KeyMapping CONFIG = key("config", InputConstants.UNKNOWN.getValue()), AUTO_WALK = key("auto_walk", InputConstants.UNKNOWN.getValue()), CAMERA = key("camera", InputConstants.UNKNOWN.getValue()),
		HOTBAR = key("hotbar", GLFW.GLFW_KEY_Z), LOCK_ROTATION = key("lock_rotation", GLFW.GLFW_KEY_K), SHARE = key("share", InputConstants.UNKNOWN.getValue()),
		BACK = new KeyMapping("key.pseudoquark.back", InputConstants.Type.MOUSE, 3, CATEGORY);
	private static boolean openConfig;
	private static final List<KeyMapping> EMOTES = Net.EMOTES.stream().map(e -> key("emote." + e, InputConstants.UNKNOWN.getValue())).collect(Java8.toList());
	public static boolean autoWalk;

	private PseudoQuarkClient() {}

	private static KeyMapping key(String id, int code) {
		return new KeyMapping("key.pseudoquark." + id, code, CATEGORY);
	}

	/** Does nothing on servers without the mod. */
	public static void send(int op, int a, int b) {
		if (Minecraft.getInstance().getConnection() != null) ClientPlatform.send(new Net.Act(op, a, b));
	}

	private static void toggleLock(Minecraft mc) {
		if (!Features.on("lock_rotation")) return;
		if (Placement.get(mc.player) != null) {
			Placement.clear(mc.player);
			send(Net.LOCK_ROTATION, 0, 0);
			mc.player.displayClientMessage(new TranslatableComponent("pseudoquark.rotation_unlocked"), true);
			return;
		}
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;
		Placement.Lock lock = Placement.of(mc.level.getBlockState(hit.getBlockPos()), hit.getDirection(), hit.getLocation().y - Math.floor(hit.getLocation().y));
		Placement.set(mc.player, lock.dir().get3DDataValue() + 1, lock.half());
		send(Net.LOCK_ROTATION, lock.dir().get3DDataValue() + 1, lock.half());
		mc.player.displayClientMessage(new TranslatableComponent("pseudoquark.rotation_locked", lock.dir().getName()), true);
	}

	/** Client only, so it also works on servers without the mod. The screen opens on the next tick, once the chat has closed. */
	public static <S> void commands(CommandDispatcher<S> d) {
		for (String name : Java8.list("PseudoQuarkconfig", "pseudoquarkconfig")) d.register(LiteralArgumentBuilder.<S>literal(name).executes(c -> {
			openConfig = true;
			return 1;
		}));
	}

	public static void tick(Minecraft mc) {
		while (CONFIG.consumeClick()) mc.setScreen(new ConfigScreen(mc.screen));
		if (openConfig) {
			openConfig = false;
			mc.setScreen(new ConfigScreen(null));
		}
		if (mc.player == null || mc.level == null) {
			autoWalk = false;
			CameraMode.stop();
			return;
		}
		while (AUTO_WALK.consumeClick()) autoWalk = Features.on("auto_walk") && !autoWalk;
		if (!Features.on("auto_walk")) autoWalk = false;
		while (CAMERA.consumeClick()) {
			if (CameraMode.active) CameraMode.stop();
			else if (Features.on("camera_mode")) CameraMode.start();
		}
		while (HOTBAR.consumeClick()) PqHud.rows = Features.on("hotbar_changer") && !mc.player.isSpectator() && !PqHud.rows;
		while (LOCK_ROTATION.consumeClick()) toggleLock(mc);
		for (int i = 0; i < EMOTES.size(); i++) while (EMOTES.get(i).consumeClick()) send(Net.EMOTE, i, 0);
		PqHud.tick(mc);
	}

	public static List<KeyMapping> keys() {
		List<KeyMapping> all = new ArrayList<>(Java8.list(CONFIG, AUTO_WALK, CAMERA, HOTBAR, LOCK_ROTATION, SHARE, BACK));
		all.addAll(EMOTES);
		return all;
	}

	/** The integrated server shares this very configuration, so its state is ignored. */
	public static void onState(Net.State state) {
		if (!Minecraft.getInstance().hasSingleplayerServer()) Features.setRemote(state.on(), state.options());
	}

	public static void onFrameColor(Net.FrameColor c) {
		Entity e = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(c.entity());
		if (e != null) PqAttachments.FRAME_COLOR.set(e, c.rgb() == -1 ? null : (Integer) c.rgb());
	}

	/** Creates an entity of ours that the server has announced. */
	public static void spawn(ClientLevel level, ClientboundAddEntityPacket p) {
		Entity e = p.getType().create(level);
		if (e == null) return;
		e.setPacketCoordinates(p.getX(), p.getY(), p.getZ());
		e.moveTo(p.getX(), p.getY(), p.getZ());
		e.xRot = p.getxRot() * 360 / 256F;
		e.yRot = p.getyRot() * 360 / 256F;
		e.setId(p.getId());
		e.setUUID(p.getUUID());
		if (e instanceof RisingBlockEntity f) {
			f.setState(Block.stateById(p.getData()));
			f.setStartPos(f.blockPosition());
		}
		if (e instanceof GlassItemFrame f) {
			f.setPos(p.getX(), p.getY(), p.getZ());
			f.face(Direction.from3DDataValue(p.getData()));
		}
		if (e instanceof Projectile a) a.setOwner(level.getEntity(p.getData()));
		level.putNonPlayerEntity(p.getId(), e);
	}

	public static void onEmote(Net.Emote e) {
		Emotes.play(e.entity(), e.emote());
	}

	public static void disconnected() {
		Features.setRemote(Java8.map(), Java8.map());
		Emotes.clear();
		PqHud.rows = false;
	}
}
