package io.github.pseudoquark.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.Placement;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.*;

public final class PseudoQuarkClient {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(PseudoQuark.id("main"));
	public static final KeyMapping CONFIG = key("config", InputConstants.UNKNOWN.getValue()), AUTO_WALK = key("auto_walk", InputConstants.UNKNOWN.getValue()), CAMERA = key("camera", InputConstants.UNKNOWN.getValue()),
		HOTBAR = key("hotbar", InputConstants.KEY_Z), LOCK_ROTATION = key("lock_rotation", InputConstants.KEY_K), SHARE = key("share", InputConstants.UNKNOWN.getValue()),
		// a new id: this version renumbered the mouse buttons, so the old one was saved as the right button
		BACK = new KeyMapping("key.pseudoquark.go_back", InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_4, CATEGORY);
	private static boolean openConfig;
	private static final List<KeyMapping> EMOTES = Net.EMOTES.stream().map(e -> key("emote." + e, InputConstants.UNKNOWN.getValue())).toList();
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
			mc.player.sendOverlayMessage(Component.translatable("pseudoquark.rotation_unlocked"));
			return;
		}
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;
		Placement.Lock lock = Placement.of(mc.level.getBlockState(hit.getBlockPos()), hit.getDirection(), hit.getLocation().y - Math.floor(hit.getLocation().y));
		Placement.set(mc.player, lock.dir().get3DDataValue() + 1, lock.half());
		send(Net.LOCK_ROTATION, lock.dir().get3DDataValue() + 1, lock.half());
		mc.player.sendOverlayMessage(Component.translatable("pseudoquark.rotation_locked", lock.dir().getName()));
	}

	/** Client only, so it also works on servers without the mod. The screen opens on the next tick, once the chat has closed. */
	public static <S> void commands(CommandDispatcher<S> d) {
		for (String name : List.of("PseudoQuarkconfig", "pseudoquarkconfig")) d.register(LiteralArgumentBuilder.<S>literal(name).executes(c -> {
			openConfig = true;
			return 1;
		}));
	}

	public static void tick(Minecraft mc) {
		while (CONFIG.consumeClick()) mc.gui.setScreen(new ConfigScreen(mc.gui.screen()));
		if (openConfig) {
			openConfig = false;
			mc.gui.setScreen(new ConfigScreen(null));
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
		List<KeyMapping> all = new ArrayList<>(List.of(CONFIG, AUTO_WALK, CAMERA, HOTBAR, LOCK_ROTATION, SHARE, BACK));
		all.addAll(EMOTES);
		return all;
	}

	/** The integrated server shares this very configuration, so its state is ignored. */
	public static void onState(Net.State state) {
		if (!Minecraft.getInstance().hasSingleplayerServer()) Features.setRemote(state.on(), state.options());
	}

	public static void onEmote(Net.Emote e) {
		Emotes.play(e.entity(), e.emote());
	}

	public static void disconnected() {
		Features.setRemote(Map.of(), Map.of());
		Emotes.clear();
		PqHud.rows = false;
	}
}
