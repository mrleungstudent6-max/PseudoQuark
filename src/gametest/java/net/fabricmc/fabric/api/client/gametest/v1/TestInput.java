package net.fabricmc.fabric.api.client.gametest.v1;

import org.lwjgl.glfw.GLFW;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.*;

/** Feeds the game's own key and mouse handlers. */
public final class TestInput {
	private final ClientGameTestContext c;

	public TestInput(ClientGameTestContext c) {
		this.c = c;
	}

	public void resizeWindow(int w, int h) {
		c.runOnClient(mc -> GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), w, h));
		c.waitTicks(3);
	}

	/** The handlers are private in this version, and have other names outside of the development environment. */
	private static void call(Object handler, String name, Object... args) {
		for (var m : handler.getClass().getDeclaredMethods()) if ((m.getName().equals(name) || m.getName().equals(name.equals("onMove") ? "method_1600" : "method_1601")) && m.getParameterCount() == args.length) {
			try {
				m.setAccessible(true);
				m.invoke(handler, args);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(name, e);
			}
			return;
		}
		throw new AssertionError("no " + name);
	}

	private void key(InputConstants.Key k, int action) {
		c.runOnClient(mc -> {
			if (k.getType() == InputConstants.Type.MOUSE) call(mc.mouseHandler, "onPress", mc.getWindow().getWindow(), k.getValue(), action, 0);
			else mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), k.getValue(), 0, action, 0);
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
		hold(InputConstants.Type.KEYSYM.getOrCreate(key), 1);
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
		for (int i = 0; i < 2; i++) c.runOnClient(mc -> call(mc.mouseHandler, "onMove", mc.getWindow().getWindow(), x, y));
	}
}
