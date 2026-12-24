package io.github.pseudoquark.test;

import static io.github.pseudoquark.test.SaveTests.check;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.pseudoquark.client.ConfigScreen;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.*;

/** From the title screen through the real Mod Menu to our settings, with the mouse. Only runs where Mod Menu is installed. */
public class ModMenuTests implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext c) {
		if (!FabricLoader.getInstance().isModLoaded("modmenu")) {
			System.out.println("NO MOD MENU, skipped");
			return;
		}
		c.waitTicks(20);
		click(c, w -> w instanceof Button && w.getMessage().getString().startsWith("Mods"), "Mods button");
		c.waitTicks(10);
		check(mods(c), "no list of mods but " + c.computeOnClient(mc -> "" + mc.gui.screen()));
		click(c, w -> w instanceof EditBox, "search box");
		c.runOnClient(mc -> {
			for (char ch : "pseudoquark".toCharArray()) mc.gui.screen().charTyped(new net.minecraft.client.input.CharacterEvent(ch));
		});
		c.waitTicks(5);
		at(c, 60, 75);
		c.takeScreenshot("modmenu");
		click(c, w -> w.getX() > 400 && w.getWidth() == 20 && w.isActive(), "settings button");
		check(c.computeOnClient(mc -> mc.gui.screen() instanceof ConfigScreen), "the settings button led to " + c.computeOnClient(mc -> "" + mc.gui.screen()));
		c.takeScreenshot("modmenu_config");
		c.getInput().pressKey(InputConstants.KEY_ESCAPE);
		c.waitTicks(5);
		check(mods(c), "closing the settings led to " + c.computeOnClient(mc -> "" + mc.gui.screen()));
		c.getInput().pressKey(InputConstants.KEY_ESCAPE);
		c.waitTicks(5);
		System.out.println("MOD MENU TEST PASSED");
	}

	private static boolean mods(ClientGameTestContext c) {
		return c.computeOnClient(mc -> mc.gui.screen() != null && mc.gui.screen().getClass().getSimpleName().equals("ModsScreen"));
	}

	private static void click(ClientGameTestContext c, Predicate<AbstractWidget> which, String what) {
		int[] p = c.computeOnClient(mc -> mc.gui.screen().children().stream().filter(k -> k instanceof AbstractWidget).map(k -> (AbstractWidget) k).filter(which).findFirst().map(w -> new int[] {w.getX() + w.getWidth() / 2, w.getY() + w.getHeight() / 2}).orElse(null));
		check(p != null, "no " + what);
		at(c, p[0], p[1]);
	}

	private static void at(ClientGameTestContext c, int x, int y) {
		double k = c.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
		c.waitTicks(10);
		c.getInput().setCursorPos(x * k, y * k);
		c.waitTicks(2);
		c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		c.waitTicks(5);
	}
}
