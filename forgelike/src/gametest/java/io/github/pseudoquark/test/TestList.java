package io.github.pseudoquark.test;

import java.lang.reflect.*;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Rotation;

/** The loaders guess names and structures of tests in their own ways, so the tests are listed here for both of them. */
public final class TestList {
	public static final String ID = "pseudoquark_test";

	@GameTestGenerator
	public static Collection<TestFunction> all() {
		List<TestFunction> out = new ArrayList<>();
		for (Class<?> c : AllTests.CLASSES) for (Method m : c.getDeclaredMethods()) {
			GameTest t = m.getAnnotation(GameTest.class);
			if (t == null) continue;
			out.add(new TestFunction(t.batch(), (c.getSimpleName() + "." + m.getName()).toLowerCase(Locale.ROOT), ID + ":empty", Rotation.NONE, t.timeoutTicks(), t.setupTicks(), t.required(), t.manualOnly(), t.attempts(), t.requiredSuccesses(), t.skyAccess(), h -> run(c, m, h)));
		}
		System.out.println(out.size() + " tests");
		return out;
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
