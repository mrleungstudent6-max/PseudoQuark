package io.github.pseudoquark.test;

import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;

/** A world that is saved and reopened with every feature off. */
public class SaveTests implements FabricClientGameTest {
	static void check(boolean ok, String what) {
		if (!ok) throw new AssertionError(what);
	}

	static void scene(TestServerContext s) {
		for (String c : new String[]{"tp @a 0.5 -60 0.5 180 40", "setblock 0 -60 -2 pseudoquark:oak_chest[facing=south]", "item replace block 0 -60 -2 container.5 with minecraft:dirt 3", "item replace block 0 -60 -2 container.9 with minecraft:dirt 4",
			"setblock 3 -60 -3 pseudoquark:blue_corundum_cluster[facing=up]", "summon pseudoquark:glass_item_frame 3 -60 -4 {Facing:1b,Item:{id:\"minecraft:clock\"}}", "give @a minecraft:diamond_sword[enchantments={sharpness:5},pseudoquark:rune=11]", "summon minecraft:cow 2 -60 -2 {NoAI:1b}"}) s.runCommand(c);
	}

	static void sortChest(ClientGameTestContext c) {
		c.waitFor(mc -> !mc.level.getBlockState(new BlockPos(0, -60, -2)).isAir(), "the chest after the teleport");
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
		// the blurred loading screen is too slow for software rendering in this version
		c.runOnClient(mc -> mc.options.menuBackgroundBlurriness().set(0));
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
			c.runOnClient(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
			c.waitTicks(5);
			c.takeScreenshot("all_off_inventory");
			c.runOnClient(mc -> mc.player.closeContainer());
		} finally {
			Features.all().forEach(f -> f.enabled = states.get(f.id));
		}
	}
}
