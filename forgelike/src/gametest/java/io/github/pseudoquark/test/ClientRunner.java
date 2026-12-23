package io.github.pseudoquark.test;

import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import io.github.pseudoquark.hooks.Placement;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/** Runs the client tests on loaders without Fabric's API: -Dpseudoquark.clienttest=all, or =host:port for a client on a running server. */
public final class ClientRunner {
	private static Thread thread;

	private ClientRunner() {}

	public static void tick() {
		String what = System.getProperty("pseudoquark.clienttest");
		if (what == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (thread == null && mc.gui.overlay() == null && mc.gui.screen() != null) {
			mc.options.pauseOnLostFocus = false;
			mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
			mc.options.onboardAccessibility = false;
			mc.gui.setScreen(new TitleScreen());
			thread = new Thread(() -> run(what), "client tests");
			thread.setDaemon(true);
			thread.start();
		}
		ClientGameTestContext.ticked();
	}

	private static void run(String what) {
		var c = new ClientGameTestContext();
		int code = 0;
		try {
			for (FabricClientGameTest t : what.equals("all") ? List.of(new ClientTests(), new SaveTests()) : List.<FabricClientGameTest>of(x -> remote(x, what))) t.runTest(c);
			System.out.println("CLIENT TESTS PASSED");
		} catch (Throwable t) {
			code = 1;
			System.out.println("CLIENT TESTS FAILED " + t);
			t.printStackTrace();
		}
		Runtime.getRuntime().halt(code);
	}

	private static void check(boolean ok, String what) {
		if (!ok) throw new AssertionError(what);
	}

	/** The server has a chest in front of its spawn point with something to sort. */
	private static void remote(ClientGameTestContext c, String address) {
		c.runOnClient(mc -> ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), new ServerData("test", address, ServerData.Type.OTHER), false, null));
		c.waitFor(mc -> mc.player != null && mc.level != null && mc.gui.screen() == null, "the server");
		c.waitTicks(100);
		c.takeScreenshot("remote");
		c.getInput().pressKey(o -> o.keyUse);
		c.waitForScreen(ContainerScreen.class);
		c.runOnClient(mc -> PseudoQuarkClient.send(Net.SORT_CONTAINER, 0, 0));
		c.waitTicks(20);
		check(c.computeOnClient(mc -> mc.player.containerMenu.slots.get(0).getItem().getCount() == 7), "chest was not sorted");
		c.takeScreenshot("remote_chest");
		c.runOnClient(mc -> mc.player.closeContainer());
		c.runOnClient(mc -> PseudoQuarkClient.send(Net.EMOTE, 2, 0));
		c.waitTicks(20);
		check(c.computeOnClient(mc -> Emotes.of(mc.player, 0) != null), "emote did not arrive");
		c.getInput().pressKey(PseudoQuarkClient.LOCK_ROTATION);
		c.waitTicks(20);
		check(c.computeOnClient(mc -> Placement.get(mc.player) != null), "no answer to the rotation lock");
		c.runOnClient(mc -> {
			mc.player.setYRot(0);
			mc.player.setXRot(20);
		});
		c.waitTicks(5);
		ClientTests.sit(c);
	}
}
