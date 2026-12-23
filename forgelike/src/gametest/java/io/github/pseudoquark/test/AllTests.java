package io.github.pseudoquark.test;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

/** Finds every test method; the matching test_instance files are written by the build. */
public final class AllTests {
	public static final String ID = "pseudoquark_test";

	private AllTests() {}

	public static void each(BiConsumer<ResourceLocation, Consumer<GameTestHelper>> out) {
		for (Class<?> c : List.of(AutomationTests.class, TweakTests.class, InventoryTests.class, WorldTests.class, LoaderTests.class)) for (Method m : c.getDeclaredMethods()) {
			if (!m.isAnnotationPresent(GameTest.class)) continue;
			out.accept(ResourceLocation.fromNamespaceAndPath(ID, (c.getSimpleName() + "/" + m.getName()).toLowerCase(Locale.ROOT)), h -> run(c, m, h));
		}
	}

	private static void run(Class<?> c, Method m, GameTestHelper h) {
		try {
			m.invoke(Modifier.isStatic(m.getModifiers()) ? null : c.getDeclaredConstructor().newInstance(), h);
		} catch (InvocationTargetException e) {
			if (e.getCause() instanceof RuntimeException r) throw r;
			if (e.getCause() instanceof Error r) throw r;
			throw new RuntimeException(e.getCause());
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}
}
