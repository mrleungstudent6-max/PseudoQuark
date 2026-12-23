package io.github.pseudoquark.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.Placement;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.*;

public class PseudoQuarkClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(PseudoQuark.id("main"));
	public static final KeyMapping CONFIG = key("config", InputConstants.UNKNOWN.getValue()), AUTO_WALK = key("auto_walk", InputConstants.UNKNOWN.getValue()), CAMERA = key("camera", InputConstants.UNKNOWN.getValue()),
		HOTBAR = key("hotbar", InputConstants.KEY_Z), LOCK_ROTATION = key("lock_rotation", InputConstants.KEY_K), SHARE = key("share", InputConstants.UNKNOWN.getValue()),
		BACK = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.pseudoquark.back", InputConstants.Type.MOUSE, 3, CATEGORY));
	private static final List<KeyMapping> EMOTES = Net.EMOTES.stream().map(e -> key("emote." + e, InputConstants.UNKNOWN.getValue())).toList();
	public static boolean autoWalk;

	private static KeyMapping key(String id, int code) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.pseudoquark." + id, code, CATEGORY));
	}

	/** Does nothing on servers without the mod. */
	public static void send(int op, int a, int b) {
		if (Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(Net.Act.TYPE)) ClientPlayNetworking.send(new Net.Act(op, a, b));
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

	private static void tick(Minecraft mc) {
		while (CONFIG.consumeClick()) mc.gui.setScreen(new ConfigScreen(mc.gui.screen()));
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

	@Override
	public void onInitializeClient() {
		Renderers.init();
		PqHud.init();
		Tooltips.init();
		ScreenHooks.init();
		ClientTickEvents.END_CLIENT_TICK.register(PseudoQuarkClient::tick);
		ClientPlayNetworking.registerGlobalReceiver(Net.State.TYPE, (state, c) -> {
			// the integrated server shares this very configuration
			if (!c.client().hasSingleplayerServer()) Features.setRemote(state.on(), state.options());
		});
		ClientPlayNetworking.registerGlobalReceiver(Net.Emote.TYPE, (e, c) -> Emotes.play(e.entity(), e.emote()));
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
			Features.setRemote(Map.of(), Map.of());
			Emotes.clear();
			PqHud.rows = false;
		}));
	}
}
