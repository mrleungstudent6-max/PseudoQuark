package net.fabricmc.fabric.api.client.gametest.v1;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.*;
import net.minecraft.client.input.*;

/** Feeds the game's own key and mouse handlers. */
public final class TestInput {
	private final ClientGameTestContext c;

	public TestInput(ClientGameTestContext c) {
		this.c = c;
	}

	public void resizeWindow(int w, int h) {
		c.runOnClient(mc -> mc.getWindow().setWindowed(w, h));
		c.waitTicks(3);
	}

	private void key(InputConstants.Key k, int action) {
		c.runOnClient(mc -> {
			if (k.getType() == InputConstants.Type.MOUSE) mc.mouseHandler.onButton(mc.getWindow().handle(), new MouseButtonInfo(k.getValue(), 0), action);
			else mc.keyboardHandler.keyPress(mc.getWindow().handle(), action, new KeyEvent(k.getValue(), 0, 0, false));
		});
	}

	private void hold(InputConstants.Key k, int ticks) {
		key(k, 1);
		c.waitTicks(ticks);
		key(k, 0);
	}

	private static InputConstants.Key of(KeyMapping m) {
		return InputConstants.getKey(m.saveString());
	}

	public void pressKey(KeyMapping m) {
		hold(of(m), 1);
	}

	public void pressKey(Function<Options, KeyMapping> f) {
		hold(of(c.computeOnClient(mc -> f.apply(mc.options))), 1);
	}

	public void pressKey(int key) {
		hold(InputConstants.Type.KEYBOARD.getOrCreate(key), 1);
	}

	public void holdKeyFor(Function<Options, KeyMapping> f, int ticks) {
		hold(of(c.computeOnClient(mc -> f.apply(mc.options))), ticks);
	}

	public void pressMouse(int button) {
		holdMouseFor(button, 1);
	}

	public void holdMouseFor(int button, int ticks) {
		hold(InputConstants.Type.MOUSE.getOrCreate(button), ticks);
	}

	public void setCursorPos(double x, double y) {
		// the first move after a screen change only sets the reference point
		for (int i = 0; i < 2; i++) c.runOnClient(mc -> mc.mouseHandler.onMove(mc.getWindow().handle(), x, y, 0, 0));
	}
}
