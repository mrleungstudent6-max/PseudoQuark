package io.github.pseudoquark.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import io.github.pseudoquark.hooks.Placement;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.world.item.*;

/** Drives the real client. Screenshots land in build/run/clientGameTest/screenshots. */
public class ClientTests implements FabricClientGameTest {
	private static void check(boolean ok, String what) {
		if (!ok) throw new AssertionError(what);
	}

	/** Needs a stool under the crosshair. */
	static void sit(ClientGameTestContext c) {
		c.getInput().pressKey(o -> o.keyUse);
		c.waitTicks(10);
		check(c.computeOnClient(mc -> mc.player.getVehicle() instanceof io.github.pseudoquark.entity.SeatEntity), "player did not sit down");
		c.waitTicks(20);
		check(c.computeOnClient(mc -> mc.player.isPassenger()), "player did not stay seated");
		c.takeScreenshot("stool");
		c.getInput().holdKeyFor(o -> o.keyShift, 5);
		c.waitTicks(10);
		check(c.computeOnClient(mc -> !mc.player.isPassenger()), "player did not get up");
		check(c.computeOnClient(mc -> mc.level.getEntitiesOfClass(io.github.pseudoquark.entity.SeatEntity.class, mc.player.getBoundingBox().inflate(8)).isEmpty()), "seat was left behind");
	}

	private static int red(ClientGameTestContext c, String name) {
		java.io.File game = c.computeOnClient(mc -> mc.gameDirectory), dir = new java.io.File(game, "screenshots"), last = null;
		for (java.io.File f : dir.listFiles()) if (f.getName().endsWith(name) && (last == null || f.lastModified() > last.lastModified())) last = f;
		int n = 0;
		try {
			java.awt.image.BufferedImage im = javax.imageio.ImageIO.read(last);
			for (int x = 0; x < im.getWidth(); x++) for (int y = 0; y < im.getHeight(); y++) if ((im.getRGB(x, y) & 0xF0F0F0) == 0xF00000) n++;
		} catch (java.io.IOException e) {
			throw new AssertionError(e);
		}
		return n;
	}

	private static void run(TestSingleplayerContext w, String... commands) {
		for (String c : commands) w.getServer().runCommand(c);
	}

	/** GRASS12: strikes at a creature with grass in front of it; tells whether each of the two came to harm. */
	private static String strike(ClientGameTestContext c, TestSingleplayerContext w, Item held, String mob) {
		for (int i = 0; i < 4; i++) run(w, "kill @e[type=minecraft:slime]");
		run(w, "kill @e[type=!minecraft:player,x=60,y=-60,z=-2,distance=..6]", "setblock 60 -60 -1 minecraft:air");
		c.waitTicks(25);
		run(w, "tp @a 60.5 -60 0.5 180 35", "summon minecraft:" + mob + " 60.5 -60 -1.5 {NoAI:1b}");
		w.getServer().runOnServer(s -> {
			s.overworld().setBlock(new net.minecraft.core.BlockPos(60, -60, -1), net.minecraft.world.level.block.Blocks.SHORT_GRASS.defaultBlockState(), 3);
			s.getPlayerList().getPlayers().getFirst().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(held));
		});
		c.waitTicks(10);
		c.getInput().holdKeyFor(o -> o.keyAttack, 4);
		c.waitTicks(5);
		return w.getServer().computeOnServer(s -> {
			var all = s.overworld().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(58, -60, -5, 63, -56, 0), e -> e.getType().getDescriptionId().endsWith("." + mob));
			return (all.size() != 1 ? all.size() + " mobs" : all.get(0).getHealth() < all.get(0).getMaxHealth() ? "hurt" : "well") + (s.overworld().getBlockState(new net.minecraft.core.BlockPos(60, -60, -1)).isAir() ? " mown" : " grass");
		});
	}

	private static void expect(ClientGameTestContext c, TestSingleplayerContext w, String what, Item held, String mob, String result) {
		String got = strike(c, w, held, mob);
		check(got.equals(result), what + ": expected " + result + ", got " + got);
	}
	/* END GRASS12 */

	@Override
	public void runTest(ClientGameTestContext c) {
		// the blurred loading screen is too slow for software rendering in this version
		c.runOnClient(mc -> mc.options.menuBackgroundBlurriness().set(0));
		c.runOnClient(mc -> org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit());
		c.getInput().resizeWindow(1280, 720);
		c.setScreen(() -> new ConfigScreen(null));
		c.waitTicks(5);
		c.takeScreenshot("config");
		// GRASSCFG
		c.runOnClient(mc -> {
			for (var w : mc.screen.children()) if (w instanceof net.minecraft.client.gui.components.EditBox) ((net.minecraft.client.gui.components.EditBox) w).setValue("attack_through");
		});
		c.waitTicks(5);
		c.takeScreenshot("config_through");
		for (int want = 0; want < 2; want++) {
			c.getInput().setCursorPos(1050, 296);
			c.waitTicks(3);
			c.getInput().pressMouse(0);
			c.waitTicks(3);
			check(Features.opt("attack_through_plants", "weapon_only") == want, "the switch did not turn " + (want == 0 ? "off" : "on"));
			if (want == 0) c.takeScreenshot("config_switched");
		}
		c.runOnClient(mc -> {
			for (var w : mc.screen.children()) if (w instanceof net.minecraft.client.gui.components.AbstractSelectionList) ((net.minecraft.client.gui.components.AbstractSelectionList<?>) w).setScrollAmount(999);
		});
		c.waitTicks(5);
		c.takeScreenshot("config_through_lists");
		Features.get("attack_through_plants").texts.put("ignore", "minecraft:cow, villager");
		Features.save();
		Features.get("attack_through_plants").texts.put("ignore", "");
		Features.load();
		check(Features.text("attack_through_plants", "ignore").equals("minecraft:cow, villager"), "the list was not kept");
		Features.get("attack_through_plants").texts.put("ignore", "");
		Features.save();
		check(AttackThrough.known("minecraft:cow, villager") && AttackThrough.known("") && !AttackThrough.known("minecraft:cwo") && !AttackThrough.known("Not An Id"), "ids are not checked");
		// switches are words in the file, and the 0 and 1 of older files still count
		java.nio.file.Path file = io.github.pseudoquark.platform.Platform.configDir().resolve("pseudoquark.json");
		try {
			String s = java.nio.file.Files.readString(file);
			check(s.contains("\"weapon_only\": true") && s.contains("\"hostile_only\": false") && s.contains("\"range\": 200"), "switches are not saved as words");
			s = s.replace("\"weapon_only\": true", "\"weapon_only\": 0").replace("\"hostile_only\": false", "\"hostile_only\": 1");
			java.nio.file.Files.writeString(file, s);
			Features.load();
			check(Features.opt("attack_through_plants", "weapon_only") == 0 && Features.opt("attack_through_plants", "hostile_only") == 1, "an older file was not understood");
			check(java.nio.file.Files.readString(file).contains("\"weapon_only\": false"), "an older file was not brought up to date");
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
		Features.get("attack_through_plants").options.put("weapon_only", 1);
		Features.get("attack_through_plants").options.put("hostile_only", 0);
		Features.save();
		// END GRASSCFG
		c.setScreen(TitleScreen::new);
		try (TestSingleplayerContext w = c.worldBuilder().create()) {
			c.waitTicks(20);
			run(w, "gamemode creative @a", "time set noon", "gamerule minecraft:advance_time false", "gamerule minecraft:spawn_mobs false", "tp @a 0.5 -60 0.5 180 12", "fill -14 -61 -20 14 -61 14 minecraft:grass_block");
			String[] chests = {"oak", "spruce", "birch", "crimson", "ashen", "azalea", "trumpet", "bamboo"};
			for (int i = 0; i < chests.length; i++) run(w, "setblock " + (i - 9) + " -60 -7 pseudoquark:" + chests[i] + "_chest[facing=south]");
			String[] leaves = {"frost", "marsh", "ember", "sun", "mesa"};
			for (int i = 0; i < 5; i++) run(w, "setblock " + (i - 9) + " -58 -9 pseudoquark:" + leaves[i] + "_trumpet_leaves[persistent=true]");
			run(w, "setblock -4 -58 -9 pseudoquark:oak_hedge", "setblock 2 -60 -8 minecraft:beacon", "fill 1 -61 -9 3 -61 -7 minecraft:iron_block", "setblock 2 -57 -8 pseudoquark:blue_corundum_cluster[facing=west]", "setblock -1 -57 -8 pseudoquark:red_corundum_cluster[facing=up]", "fill 4 -60 -9 9 -57 -9 minecraft:stone",
				"summon minecraft:item_frame 5 -58 -8 {Facing:3b,Item:{id:\"minecraft:diamond\"}}", "summon pseudoquark:glass_item_frame 7 -58 -8 {Facing:3b,Item:{id:\"minecraft:clock\"}}", "summon pseudoquark:glass_item_frame 8 -58 -8 {Facing:3b}",
				"summon minecraft:armor_stand 5 -60 -6 {equipment:{head:{id:\"minecraft:player_head\",components:{\"minecraft:profile\":{name:\"Steve\"},\"minecraft:enchantments\":{\"minecraft:binding_curse\":1}}},chest:{id:\"minecraft:diamond_chestplate\",components:{\"minecraft:enchantments\":{\"minecraft:protection\":1},\"pseudoquark:rune\":14}}}}");
			for (int i = 0; i < 6; i++) run(w, "summon minecraft:cow " + (i * 2 - 6) + " -60 7 {NoAI:1b,Rotation:[" + i * 40 + "f,0f]}", "summon minecraft:pig " + (i * 2 - 5) + " -60 5 {NoAI:1b}");
			run(w, "setblock 8 -60 -5 minecraft:soul_sand", "setblock 8 -59 -5 minecraft:candle[candles=4,lit=true]", "give @a minecraft:diamond_sword[enchantments={sharpness:5},pseudoquark:rune=11546150]", "give @a minecraft:diamond_pickaxe[enchantments={efficiency:5},pseudoquark:rune=-2]",
				"give @a minecraft:netherite_axe[enchantments={efficiency:5},pseudoquark:rune=8439583]", "give @a minecraft:tropical_fish_bucket[tropical_fish/base_color=blue,tropical_fish/pattern_color=yellow]", "give @a minecraft:axolotl_bucket[axolotl/variant=gold]", "give @a pseudoquark:pickarang", "give @a pseudoquark:abacus", "give @a minecraft:cooked_beef 5", "give @a minecraft:oak_planks 64",
				"give @a minecraft:shulker_box[container=[{slot:0,item:{id:\"minecraft:diamond\",count:9}},{slot:11,item:{id:\"minecraft:bread\",count:3}}]]", "give @a minecraft:enchanted_book[stored_enchantments={sharpness:3}]", "item replace entity @a armor.chest with minecraft:elytra");
			w.getServer().runOnServer(s -> s.overworld().getAllEntities().forEach(e -> {
				if (e instanceof net.minecraft.world.entity.decoration.ItemFrame f && !(f instanceof io.github.pseudoquark.entity.GlassItemFrame)) PqAttachments.FRAME_COLOR.set(f, 0x3C44AA);
			}));
			c.waitTicks(100);
			c.takeScreenshot("scene");
			run(w, "tp @a 3.5 -60 -3.5 200 0");
			c.waitTicks(10);
			c.takeScreenshot("wall");
			// signs and boats of our own woods
			run(w, "kill @e[type=minecraft:slime]", "tp @a 40.5 -60 0.5 180 14", "fill 34 -60 -8 47 -57 -8 minecraft:stone", "fill 34 -57 -7 47 -57 -5 minecraft:stone");
			String[] woods = {"ashen", "azalea", "trumpet"};
			for (int i = 0; i < 3; i++) {
				int x = 35 + i * 4;
				run(w, "setblock " + x + " -60 -4 pseudoquark:" + woods[i] + "_sign[rotation=1]", "setblock " + (x + 1) + " -59 -7 pseudoquark:" + woods[i] + "_wall_sign[facing=south]");
				run(w, "setblock " + x + " -58 -5 pseudoquark:" + woods[i] + "_hanging_sign[rotation=0,attached=false]", "setblock " + (x + 1) + " -58 -5 pseudoquark:" + woods[i] + "_hanging_sign[rotation=2,attached=true]", "setblock " + (x + 2) + " -58 -7 pseudoquark:" + woods[i] + "_wall_hanging_sign[facing=west]");
				run(w, "summon pseudoquark:" + woods[i] + "_boat " + (x + 2.5) + " -60 -3.5 {Rotation:[60f,0f]}");
				run(w, "summon pseudoquark:" + woods[i] + "_chest_boat " + (x + 1.5) + " -60 -1.5 {Rotation:[240f,0f]}");
			}
			c.waitTicks(30);
			c.takeScreenshot("signs");
			for (int[] at : new int[][]{{39, -60, -4}, {39, -58, -5}}) {
				w.getServer().runOnServer(s -> {
					net.minecraft.server.level.ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
					p.openTextEdit((net.minecraft.world.level.block.entity.SignBlockEntity) s.overworld().getBlockEntity(new net.minecraft.core.BlockPos(at[0], at[1], at[2])), true);
				});
				c.waitTicks(10);
				check(c.computeOnClient(mc -> mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen), "the sign cannot be written on");
				c.takeScreenshot("sign_edit" + at[1]);
				c.setScreen(() -> null);
				c.waitTicks(5);
			}
			// end of signs
			// what stands behind grass
			ItemStack held = w.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getMainHandItem().copy());
			Features.Feature through = Features.get("attack_through_plants");
			run(w, "gamemode survival @a");
			expect(c, w, "sword", Items.DIAMOND_SWORD, "husk", "hurt grass");
			c.takeScreenshot("through_grass");
			expect(c, w, "axe", Items.DIAMOND_AXE, "cow", "hurt grass");
			expect(c, w, "trident", Items.TRIDENT, "cow", "hurt grass");
			expect(c, w, "mace", Items.MACE, "cow", "hurt grass");
			expect(c, w, "hoe", Items.DIAMOND_HOE, "husk", "well mown");
			through.options.put("sword", 0);
			expect(c, w, "swords off", Items.DIAMOND_SWORD, "husk", "well mown");
			through.options.put("sword", 1);
			through.options.put("weapon_only", 0);
			expect(c, w, "any item", Items.AIR, "husk", "hurt grass");
			through.options.put("weapon_only", 1);
			through.options.put("hostile_only", 1);
			expect(c, w, "hostile only, cow", Items.DIAMOND_SWORD, "cow", "well mown");
			expect(c, w, "hostile only, husk", Items.DIAMOND_SWORD, "husk", "hurt grass");
			through.texts.put("allow", "minecraft:pig, cow");
			expect(c, w, "allowed cow", Items.DIAMOND_SWORD, "cow", "hurt grass");
			through.texts.put("ignore", "minecraft:cow");
			expect(c, w, "allowed and ignored cow", Items.DIAMOND_SWORD, "cow", "well mown");
			through.options.put("hostile_only", 0);
			through.texts.put("allow", "");
			through.texts.put("ignore", "husk");
			expect(c, w, "ignored husk", Items.DIAMOND_SWORD, "husk", "well mown");
			through.texts.put("ignore", "");
			through.options.put("ignore_passive", 1);
			expect(c, w, "passive cow", Items.DIAMOND_SWORD, "cow", "well mown");
			expect(c, w, "neutral wolf", Items.DIAMOND_SWORD, "wolf", "hurt grass");
			through.options.put("ignore_passive", 0);
			through.enabled = false;
			expect(c, w, "switched off", Items.DIAMOND_SWORD, "husk", "well mown");
			through.enabled = true;
			run(w, "kill @e[type=!minecraft:player,x=60,y=-60,z=-2,distance=..6]", "gamemode creative @a");
			w.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held));
			c.waitTicks(5);
			// end of grass
			// blocks with see-through textures must not be drawn solid
			c.runOnClient(mc -> io.github.pseudoquark.client.Renderers.layers((b, layer) -> check(net.minecraft.client.renderer.ItemBlockRenderTypes.getChunkRenderType(b.defaultBlockState()) == layer, b + " is drawn as " + net.minecraft.client.renderer.ItemBlockRenderTypes.getChunkRenderType(b.defaultBlockState()))));
			String[] clear = {"blue_corundum_cluster", "red_framed_glass", "red_framed_glass_pane", "ashen_door[half=lower]", "azalea_door[half=lower]", "frost_trumpet_sapling", "potted_vine", "oak_hedge", "red_corundum", "dirty_glass", "bamboo_ladder[facing=south]", "oak_post"};
			for (int i = 0; i < clear.length; i++) run(w, "setblock " + (i - 6) + " -60 -14 pseudoquark:" + clear[i], "setblock " + (i - 6) + " -60 -15 minecraft:gold_block");
			run(w, "tp @a 0 -60 -10 180 20");
			c.waitTicks(20);
			c.takeScreenshot("layers");
			run(w, "fill -7 -60 -15 7 -59 -14 minecraft:air");
			run(w, "tp @a 0.5 -60 0.5 0 12");
			c.waitTicks(10);
			c.takeScreenshot("animals");
			run(w, "tp @a 0.5 -60 0.5 0 0");
			// emotes travel to the server and back
			c.runOnClient(mc -> {
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
				PseudoQuarkClient.send(Net.EMOTE, 4, 0);
			});
			c.waitTicks(20);
			check(c.computeOnClient(mc -> Emotes.of(mc.player, 0) != null), "emote did not arrive");
			c.takeScreenshot("emote");
			c.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			// survival HUD, ticker, hotbar rows
			run(w, "gamemode survival @a");
			c.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(8));
			c.waitTicks(5);
			run(w, "item modify entity @a weapon.mainhand {type:\"minecraft:set_count\",count:-1,add:true}", "tp @a 0.5 -60 3.5 180 40");
			c.getInput().pressKey(PseudoQuarkClient.HOTBAR);
			c.waitTicks(5);
			check(c.computeOnClient(mc -> PqHud.rows), "hotbar rows did not open");
			c.takeScreenshot("hud");
			ItemStack before = c.computeOnClient(mc -> mc.player.getInventory().getItem(0).copy());
			c.getInput().pressKey(InputConstants.KEY_1);
			c.waitTicks(5);
			check(c.computeOnClient(mc -> ItemStack.isSameItem(mc.player.getInventory().getItem(9), before)), "hotbar was not swapped");
			c.runOnClient(mc -> PseudoQuarkClient.send(Net.HOTBAR, 1, 0));
			// rotation lock
			c.getInput().pressKey(PseudoQuarkClient.LOCK_ROTATION);
			c.waitTicks(5);
			check(c.computeOnClient(mc -> Placement.get(mc.player) != null) && w.getServer().computeOnServer(s -> Placement.get(s.getPlayerList().getPlayers().getFirst()) != null), "rotation lock is not on both sides");
			c.getInput().pressKey(PseudoQuarkClient.LOCK_ROTATION);
			// camera mode must not touch the world
			c.runOnClient(mc -> CameraMode.start());
			c.runOnClient(mc -> {
				CameraMode.press(0);
				CameraMode.press(0);
				CameraMode.press(1);
				CameraMode.press(1);
				CameraMode.press(2);
			});
			c.waitTicks(5);
			c.takeScreenshot("camera");
			String under = w.getServer().computeOnServer(s -> s.overworld().getBlockState(s.getPlayerList().getPlayers().getFirst().blockPosition().below().north()).toString());
			c.getInput().holdMouseFor(0, 20);
			c.waitTicks(5);
			check(under.equals(w.getServer().computeOnServer(s -> s.overworld().getBlockState(s.getPlayerList().getPlayers().getFirst().blockPosition().below().north()).toString())), "camera mode changed the world");
			c.runOnClient(mc -> CameraMode.stop());
			// a map painted red all over, to be looked for in the picture of its tooltip
			w.getServer().runOnServer(s -> {
				var p = s.getPlayerList().getPlayers().get(0);
				var level = (net.minecraft.server.level.ServerLevel) p.level();
				ItemStack map = MapItem.create(level, 0, 0, (byte) 0, false, false);
				var data = MapItem.getSavedData(map, level);
				for (int i = 0; i < 128 * 128; i++) data.setColor(i % 128, i / 128, (byte) 18);
				p.getInventory().setItem(12, map);
			});
			c.waitTicks(20);
			// inventory with tooltip
			c.runOnClient(mc -> mc.setScreen(new InventoryScreen(mc.player)));
			c.waitTicks(3);
			for (String[] t : new String[][]{{"9", "shulker"}, {"0", "sword"}, {"10", "book"}, {"7", "food"}, {"12", "map"}}) {
				int slot = Integer.parseInt(t[0]);
				double[] at = c.computeOnClient(mc -> {
					var s = (InventoryScreen) mc.screen;
					var acc = (io.github.pseudoquark.client.mixin.ContainerScreenAccess) s;
					var sl = s.getMenu().slots.stream().filter(q -> q.container == mc.player.getInventory() && q.getContainerSlot() == slot).findFirst().orElseThrow();
					double k = mc.getWindow().getGuiScale();
					return new double[]{(acc.pseudoquark$left() + sl.x + 8) * k, (acc.pseudoquark$top() + sl.y + 8) * k};
				});
				c.getInput().setCursorPos(at[0], at[1]);
				c.waitTicks(5);
				c.takeScreenshot("tooltip_" + t[1]);
			}
			int red = red(c, "tooltip_map.png");
			check(red > 2000, "the tooltip of a red map shows only " + red + " red pixels");
			c.runOnClient(mc -> mc.player.closeContainer());
			// chest: search dims, sort and transfer buttons go through the server
			run(w, "tp @a -8.5 -60 -5.5 180 40", "item replace block -9 -60 -7 container.5 with minecraft:dirt 3", "item replace block -9 -60 -7 container.9 with minecraft:dirt 4", "item replace block -9 -60 -7 container.12 with minecraft:apple 4");
			c.waitTicks(10);
			c.getInput().pressKey(o -> o.keyUse);
			c.waitForScreen(ContainerScreen.class);
			// typed for real: a letter that is also the inventory key must not close the chest
			double[] box = c.computeOnClient(mc -> {
				var acc = (io.github.pseudoquark.client.mixin.ContainerScreenAccess) mc.screen;
				double k = mc.getWindow().getGuiScale();
				return new double[] {(acc.pseudoquark$left() + acc.pseudoquark$width() - 60) * k, (acc.pseudoquark$top() + 9) * k};
			});
			c.waitTicks(10); // opening a screen warps the real pointer to the middle; let that arrive first
			c.getInput().setCursorPos(box[0], box[1]);
			c.waitTicks(2);
			c.getInput().pressMouse(0);
			c.waitTicks(2);
			check(c.computeOnClient(mc -> mc.screen != null && mc.screen.getFocused() instanceof net.minecraft.client.gui.components.EditBox), "the click did not reach the search box: " + c.computeOnClient(mc -> mc.screen + " " + (mc.screen == null ? "" : mc.screen.getFocused()) + " at " + mc.mouseHandler.getScaledXPos(mc.getWindow())) + " instead of " + box[0] + " " + box[1]);
			c.runOnClient(mc -> {
				for (char ch : "apple".toCharArray()) mc.screen.charTyped(new net.minecraft.client.input.CharacterEvent(ch, 0));
			});
			c.getInput().pressKey(InputConstants.KEY_E);
			c.waitTicks(3);
			check(c.computeOnClient(mc -> mc.screen instanceof ContainerScreen), "typing e in the search box closed the chest");
			check(c.computeOnClient(mc -> ((ContainerScreen) mc.screen).getMenu().slots.stream().filter(q -> q.getItem().is(Items.DIRT)).allMatch(ScreenHooks::dimmed) && ((ContainerScreen) mc.screen).getMenu().slots.stream().anyMatch(q -> q.getItem().is(Items.APPLE) && !ScreenHooks.dimmed(q))), "the typed search does not work");
			c.waitTicks(5);
			c.takeScreenshot("chest");
			c.runOnClient(mc -> PseudoQuarkClient.send(Net.SORT_CONTAINER, 0, 0));
			c.waitTicks(5);
			check(c.computeOnClient(mc -> mc.player.containerMenu.slots.get(0).getItem().is(Items.APPLE) && mc.player.containerMenu.slots.get(1).getItem().getCount() == 7), "chest was not sorted");
			c.runOnClient(mc -> mc.player.closeContainer());
			// the loom offers patterns for a banner that already has more than six layers
			check(c.computeOnClient(mc -> {
				var patterns = mc.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BANNER_PATTERN);
				var layer = new net.minecraft.world.level.block.entity.BannerPatternLayers.Layer(patterns.getOrThrow(net.minecraft.world.level.block.entity.BannerPatterns.STRIPE_TOP), net.minecraft.world.item.DyeColor.RED);
				ItemStack banner = new ItemStack(net.minecraft.world.item.Items.WHITE_BANNER);
				banner.set(net.minecraft.core.component.DataComponents.BANNER_PATTERNS, new net.minecraft.world.level.block.entity.BannerPatternLayers(java.util.Collections.nCopies(10, layer)));
				net.minecraft.world.inventory.LoomMenu menu = new net.minecraft.world.inventory.LoomMenu(0, mc.player.getInventory());
				net.minecraft.client.gui.screens.inventory.LoomScreen loom = new net.minecraft.client.gui.screens.inventory.LoomScreen(menu, mc.player.getInventory(), net.minecraft.network.chat.Component.empty());
				menu.getSlot(0).set(banner);
				menu.getSlot(1).set(new ItemStack(net.minecraft.world.item.Items.RED_DYE));
				try {
					java.lang.reflect.Field f = loom.getClass().getDeclaredField("displayPatterns");
					f.setAccessible(true);
					return f.getBoolean(loom);
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			}), "the loom hides its patterns after six layers");
			// a ridden horse stays afloat and keeps its rider
			run(w, "fill 80 -63 0 88 -61 24 minecraft:water", "tp @a 84.5 -60 -2.5 0 10");
			c.waitTicks(40);
			run(w, "summon minecraft:horse 84.5 -60 4.5 {Tame:1b,equipment:{saddle:{id:\"minecraft:saddle\",count:1}}}");
			w.getServer().runOnServer(s -> {
				var horse = s.overworld().getEntitiesOfClass(net.minecraft.world.entity.animal.equine.Horse.class, new net.minecraft.world.phys.AABB(80, -63, 0, 88, -57, 24)).get(0);
				if (!s.getPlayerList().getPlayers().get(0).startRiding(horse)) throw new AssertionError("could not mount");
			});
			c.waitTicks(50);
			c.getInput().holdKeyFor(o -> o.keyUp, 30);
			c.takeScreenshot("horse");
			String horse = c.computeOnClient(mc -> mc.player.getVehicle() == null ? "no horse" : mc.player.getVehicle().getY() < -61.6 ? "sunk to " + mc.player.getVehicle().getY() : mc.player.getVehicle().getZ() < 5 ? "did not move" : "");
			check(horse.isEmpty(), "swimming horse: " + horse);
			run(w, "tp @a 0.5 -60 0.5 0 0", "kill @e[type=minecraft:horse]");
			c.waitTicks(30);
			// chat panel and the back key
			c.runOnClient(mc -> mc.setScreen(new ChatScreen("", false)));
			c.waitTicks(3);
			c.clickScreenButton("pseudoquark.emotes");
			c.waitTicks(3);
			c.takeScreenshot("chat");
			c.runOnClient(mc -> mc.setScreen(new ConfigScreen(null)));
			c.waitTicks(3);
			c.getInput().pressMouse(3);
			c.waitTicks(3);
			check(c.computeOnClient(mc -> mc.screen == null), "back key did not close the screen");
			// sit down with a real click, get up by sneaking
			run(w, "tp @a 0.5 -60 0.5 0 20", "setblock 0 -60 3 pseudoquark:white_stool");
			c.waitTicks(10);
			sit(c);
			// the config command, typed into the chat
			c.runOnClient(mc -> mc.setScreen(new ChatScreen("/PseudoQuarkconfig", false)));
			c.waitTicks(3);
			c.getInput().pressKey(InputConstants.KEY_RETURN);
			c.waitTicks(5);
			check(c.computeOnClient(mc -> mc.screen instanceof ConfigScreen), "the command did not open the config screen");
			c.runOnClient(mc -> mc.screen.onClose());
			c.waitTicks(3);
			check(c.computeOnClient(mc -> mc.screen == null), "config screen did not close");
			// auto walk
			double z = c.computeOnClient(mc -> mc.player.getZ());
			run(w, "kill @e[type=!minecraft:player]", "tp @a 0.5 -60 3.5 0 0");
			c.waitTicks(5);
			c.runOnClient(mc -> PseudoQuarkClient.autoWalk = true);
			c.waitTicks(20);
			check(c.computeOnClient(mc -> mc.player.getZ()) > 4.5, "auto walk did not move");
			c.getInput().holdKeyFor(o -> o.keyDown, 3);
			check(!c.computeOnClient(mc -> PseudoQuarkClient.autoWalk), "auto walk did not stop");
		}
		check(ScreenHooks.matches(new ItemStack(Items.APPLE), "app") && !ScreenHooks.matches(new ItemStack(Items.APPLE), "\"app\"") && ScreenHooks.matches(new ItemStack(Items.APPLE), "\"apple\""), "search rules");
	}
}
