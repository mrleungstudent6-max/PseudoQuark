package io.github.pseudoquark.test;

import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import io.github.pseudoquark.hooks.Placement;
import io.github.pseudoquark.item.PqItems;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;

/** A client on a dedicated server, a world that is saved and reopened, and a client with every feature off. */
public class ServerClientTests implements FabricClientGameTest {
	private static void check(boolean ok, String what) {
		if (!ok) throw new AssertionError(what);
	}

	private static void scene(TestServerContext s) {
		for (String c : new String[]{"tp @a 0.5 -60 0.5 180 40", "setblock 0 -60 -2 pseudoquark:oak_chest[facing=south]", "item replace block 0 -60 -2 container.5 with minecraft:dirt 3", "item replace block 0 -60 -2 container.9 with minecraft:dirt 4",
			"setblock 3 -60 -3 pseudoquark:blue_corundum_cluster[facing=up]", "summon pseudoquark:glass_item_frame 3 -60 -4 {Facing:1b,Item:{id:\"minecraft:clock\"}}", "give @a minecraft:diamond_sword[enchantments={sharpness:5},pseudoquark:rune=11]", "summon minecraft:cow 2 -60 -2 {NoAI:1b}"}) s.runCommand(c);
	}

	private static void sortChest(ClientGameTestContext c) {
		c.waitTicks(20);
		c.getInput().pressKey(o -> o.keyUse);
		c.waitForScreen(ContainerScreen.class);
		c.runOnClient(mc -> PseudoQuarkClient.send(Net.SORT_CONTAINER, 0, 0));
		c.waitTicks(10);
		check(c.computeOnClient(mc -> mc.player.containerMenu.slots.get(0).getItem().getCount() == 7), "chest was not sorted");
		c.runOnClient(mc -> mc.player.closeContainer());
		c.waitTicks(3);
	}

	@Override
	public void runTest(ClientGameTestContext c) {
		Properties p = new Properties();
		p.setProperty("level-type", "minecraft:flat");
		p.setProperty("spawn-protection", "0");
		try (TestDedicatedServerContext s = c.worldBuilder().createServer(p)) {
			try (TestDedicatedServerConnection con = s.connect()) {
				con.waitForChunksDownload();
				scene(s);
				sortChest(c);
				c.runOnClient(mc -> PseudoQuarkClient.send(Net.EMOTE, 2, 0));
				c.waitTicks(10);
				check(c.computeOnClient(mc -> Emotes.of(mc.player, 0) != null), "emote did not arrive");
				c.getInput().pressKey(PseudoQuarkClient.LOCK_ROTATION);
				c.waitTicks(10);
				check(s.computeOnServer(q -> Placement.get(q.getPlayerList().getPlayers().getFirst()) != null), "lock is not on the server");
			}
			c.waitTicks(5);
			try (TestDedicatedServerConnection con = s.connect()) {
				con.waitForChunksDownload();
				check(s.computeOnServer(q -> Placement.get(q.getPlayerList().getPlayers().getFirst()) == null) && c.computeOnClient(mc -> Placement.get(mc.player) == null), "lock survived a reconnect");
				check(s.computeOnServer(q -> q.getPlayerList().getPlayers().getFirst().getInventory().contains(i -> i.is(Items.DIAMOND_SWORD) && Integer.valueOf(11).equals(i.get(PqItems.RUNE)))), "rune was lost on reconnect");
			}
		}
		TestWorldSave save;
		try (TestSingleplayerContext w = c.worldBuilder().create()) {
			save = w.getWorldSave();
			scene(w.getServer());
			sortChest(c);
		}
		Map<String, Boolean> states = new HashMap<>();
		Features.all().forEach(f -> {
			states.put(f.id, f.enabled);
			f.enabled = false;
		});
		try (TestSingleplayerContext w = save.open()) {
			c.waitTicks(60);
			c.takeScreenshot("all_off");
			check(w.getServer().computeOnServer(q -> q.overworld().getBlockEntity(new BlockPos(0, -60, -2)) instanceof net.minecraft.world.Container k && k.getItem(0).getCount() == 7), "chest contents were lost");
			check(w.getServer().computeOnServer(q -> {
				for (var e : q.overworld().getAllEntities()) if (e instanceof io.github.pseudoquark.entity.GlassItemFrame g && g.getItem().is(Items.CLOCK)) return true;
				return false;
			}), "glass frame was lost");
			c.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
			c.waitTicks(5);
			c.takeScreenshot("all_off_inventory");
			c.runOnClient(mc -> mc.player.closeContainer());
		} finally {
			Features.all().forEach(f -> f.enabled = states.get(f.id));
		}
	}
}
