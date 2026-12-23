package io.github.pseudoquark.test;

import static io.github.pseudoquark.test.SaveTests.*;

import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import io.github.pseudoquark.hooks.Placement;
import io.github.pseudoquark.item.PqItems;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.world.item.Items;

/** A client on a dedicated server. */
public class ServerClientTests implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext c) {
		// the blurred loading screen is too slow for software rendering in this version
		c.runOnClient(mc -> mc.options.menuBackgroundBlurriness().set(0));
		// what Mod Menu does for its settings button
		var entries = net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypointContainers("modmenu", com.terraformersmc.modmenu.api.ModMenuApi.class);
		check(entries.stream().anyMatch(e -> e.getProvider().getMetadata().getId().equals(PseudoQuark.ID) && c.computeOnClient(mc -> e.getEntrypoint().getModConfigScreenFactory().create(null) instanceof ConfigScreen)), "no Mod Menu entry");
		Properties p = new Properties();
		p.setProperty("level-type", "minecraft:flat");
		p.setProperty("spawn-protection", "0");
		try (TestDedicatedServerContext s = c.worldBuilder().createServer(p)) {
			try (TestServerConnection con = s.connect()) {
				con.getClientWorld().waitForChunksDownload();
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
			try (TestServerConnection con = s.connect()) {
				con.getClientWorld().waitForChunksDownload();
				check(s.computeOnServer(q -> Placement.get(q.getPlayerList().getPlayers().getFirst()) == null) && c.computeOnClient(mc -> Placement.get(mc.player) == null), "lock survived a reconnect");
				check(s.computeOnServer(q -> q.getPlayerList().getPlayers().getFirst().getInventory().contains(i -> i.is(Items.DIAMOND_SWORD) && Integer.valueOf(11).equals(i.get(PqItems.RUNE)))), "rune was lost on reconnect");
			}
		}
	}
}
