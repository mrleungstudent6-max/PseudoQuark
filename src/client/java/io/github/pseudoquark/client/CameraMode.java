package io.github.pseudoquark.client;

import net.minecraft.network.chat.TranslatableComponent;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import io.github.pseudoquark.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.client.*;
import io.github.pseudoquark.client.Draw;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Photo mode: replaces the HUD and swallows every action key, so nothing in the world can be touched. */
public final class CameraMode {
	private static final List<String> FILTERS = Java8.list("", "mono", "sepia", "warm", "cold", "vivid", "faded");
	private static final int[] KEYS = {GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_ENTER};
	private static final boolean[] DOWN = new boolean[4];
	public static boolean active;
	public static int filter, frame, grid;
	private static int shoot;

	private CameraMode() {}

	public static void start() {
		active = true;
		shoot = 0;
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameMode != null) mc.gameMode.stopDestroyBlock();
	}

	public static void stop() {
		if (active) drain();
		active = false;
	}

	public static ResourceLocation effect() {
		return active && filter != 0 ? PseudoQuark.id("camera_" + FILTERS.get(filter)) : null;
	}

	private static void drain() {
		for (KeyMapping k : Minecraft.getInstance().options.keyMappings) if (k != PseudoQuarkClient.CAMERA) while (k.consumeClick()) ;
	}

	/** Called instead of the normal key handling. */
	public static void handleKeys(Minecraft mc) {
		drain();
		for (int i = 0; i < KEYS.length; i++) {
			boolean now = mc.screen == null && InputConstants.isKeyDown(mc.getWindow().getWindow(), KEYS[i]);
			if (now && !DOWN[i]) press(i);
			DOWN[i] = now;
		}
		if (shoot > 0 && --shoot == 0) Screenshot.grab(mc.gameDirectory, mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getMainRenderTarget(), text -> mc.execute(() -> mc.gui.getChat().addMessage(text)));
	}

	public static void press(int i) {
		switch (i) {
			case 0 -> filter = (filter + 1) % FILTERS.size();
			case 1 -> frame = (frame + 1) % 4;
			case 2 -> grid = (grid + 1) % 4;
			default -> shoot = 3;
		}
	}

	public static void draw(Draw g) {
		Minecraft mc = Minecraft.getInstance();
		int w = g.guiWidth(), h = g.guiHeight(), m = Math.min(w, h) / 14;
		if (frame == 1) { // cinema bars
			g.fill(0, 0, w, h / 8, 0xFF000000);
			g.fill(0, h - h / 8, w, h, 0xFF000000);
		} else if (frame == 2) { // instant photo with the date
			g.fill(0, 0, w, m, 0xFFF4F0E6);
			g.fill(0, 0, m, h, 0xFFF4F0E6);
			g.fill(w - m, 0, w, h, 0xFFF4F0E6);
			g.fill(0, h - m * 3, w, h, 0xFFF4F0E6);
			String date = LocalDate.now().format(DateTimeFormatter.ofPattern(Features.opt("camera_mode", "day_first") != 0 ? "dd/MM/yyyy" : "yyyy-MM-dd"));
			g.drawString(mc.font, date, w - m - mc.font.width(date) - 4, h - m * 3 / 2 - 4, 0xFF504840, false);
		} else if (frame == 3) { // viewfinder corners
			for (int x : new int[]{m, w - m * 3}) for (int y : new int[]{m, h - m}) g.fill(x, y, x + m * 2, y + 1, -1);
			for (int x : new int[]{m, w - m}) for (int y : new int[]{m, h - m * 3}) g.fill(x, y, x + 1, y + m * 2, -1);
		}
		if (shoot > 0) return; // guides are never part of the picture
		if (grid == 1) for (int i = 1; i < 3; i++) lines(g, w * i / 3, h * i / 3, w, h);
		if (grid == 2) lines(g, w / 2, h / 2, w, h);
		if (grid == 3) for (double d : new double[]{0.382, 0.618}) lines(g, (int) (w * d), (int) (h * d), w, h);
		g.drawCenteredString(mc.font, new TranslatableComponent("pseudoquark.camera.hint"), w / 2, h - 14, 0xFFFFFFFF);
	}

	private static void lines(Draw g, int x, int y, int w, int h) {
		g.fill(x, 0, x + 1, h, 0x80FFFFFF);
		g.fill(0, y, w, y + 1, 0x80FFFFFF);
	}
}
