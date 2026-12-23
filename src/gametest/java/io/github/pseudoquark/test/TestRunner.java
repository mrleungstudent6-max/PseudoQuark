package io.github.pseudoquark.test;

import java.io.IOException;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;

/** Runs every server test on a dedicated server started with -Dpseudoquark.servertest, all at once and each in a box of its own, and ends with exit code 0 only if all have passed. */
public final class TestRunner implements DedicatedServerModInitializer, PreLaunchEntrypoint {
	private static final int ROW = 9, GAP = 16, Y = 5;
	private final Map<String, GameTestHelper> tests = new LinkedHashMap<>();
	private int ticks;

	private static boolean wanted() {
		return System.getProperty("pseudoquark.servertest") != null;
	}

	@Override
	public void onPreLaunch() {
		if (!wanted()) return;
		try {
			Files.write(Paths.get("eula.txt"), "eula=true".getBytes());
			Files.write(Paths.get("server.properties"), ("level-type=flat\ngenerate-structures=false\ndifficulty=normal\ngamemode=creative\nonline-mode=false\nserver-port=25599\nspawn-protection=0\nmax-tick-time=-1\nlevel-name=test" + System.currentTimeMillis()).getBytes());
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	@Override
	public void onInitializeServer() {
		if (wanted()) ServerTickEvents.END_SERVER_TICK.register(this::tick);
	}

	/** A crashing server ends without an error code of its own. */
	private void tick(MinecraftServer server) {
		try {
			step(server);
		} catch (Throwable t) {
			t.printStackTrace(System.out);
			System.out.println("TEST FAILED: the runner broke, " + t);
			System.out.flush();
			Runtime.getRuntime().halt(1);
		}
	}

	private void step(MinecraftServer server) {
		ServerLevel l = server.overworld();
		ticks++;
		if (ticks == 1) {
			server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
			server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
			for (int x = -1; x <= ROW; x++) for (int z = -1; z <= ROW; z++) l.setChunkForced(x, z, true);
		}
		// the chunks have to be there and awake first
		if (ticks < 40) return;
		if (ticks == 40) start(l);
		tests.values().forEach(GameTestHelper::tick);
		if (!tests.values().stream().allMatch(GameTestHelper::over)) return;
		int failed = 0;
		for (Map.Entry<String, GameTestHelper> e : tests.entrySet()) {
			Throwable t = e.getValue().error();
			System.out.println("TEST " + (t == null ? "passed " : "FAILED ") + e.getKey() + (t == null ? "" : ": " + t));
			if (t == null) continue;
			failed++;
			t.printStackTrace(System.out);
		}
		System.out.println(failed == 0 ? "All " + tests.size() + " required tests passed on Java " + System.getProperty("java.version") : failed + " of " + tests.size() + " required tests failed");
		System.out.flush();
		Runtime.getRuntime().halt(failed == 0 && !tests.isEmpty() ? 0 : 1);
	}

	/** The tool that makes the classes fit for Java 8 swaps every direct question for an annotation for one to its own library. */
	private static GameTest annotation(Method m) {
		try {
			return (GameTest) Method.class.getMethod("getAnnotation", Class.class).invoke(m, GameTest.class);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private void start(ServerLevel l) {
		String only = System.getProperty("pseudoquark.servertest");
		for (Class<?> c : AllTests.CLASSES) {
			Method[] all = c.getDeclaredMethods();
			Arrays.sort(all, Comparator.comparing(Method::getName));
			for (Method m : all) {
				GameTest t = annotation(m);
				String name = c.getSimpleName() + "." + m.getName();
				if (t == null || !only.equals("all") && !name.contains(only)) continue;
				int n = tests.size();
				BlockPos at = new BlockPos(n % ROW * GAP + 4, Y, n / ROW * GAP + 4);
				for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(10, 11, 10))) if (!l.isEmptyBlock(p)) l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
				GameTestHelper h = new GameTestHelper(l, at, t.timeoutTicks());
				tests.put(name, h);
				m.setAccessible(true);
				h.guard(() -> {
					try {
						m.invoke(Modifier.isStatic(m.getModifiers()) ? null : c.getDeclaredConstructor().newInstance(), h);
					} catch (InvocationTargetException e) {
						throw e.getCause() instanceof Error x ? x : new AssertionError(e.getCause());
					} catch (ReflectiveOperationException e) {
						throw new AssertionError(e);
					}
				});
			}
		}
	}
}
