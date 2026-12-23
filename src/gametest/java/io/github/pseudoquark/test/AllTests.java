package io.github.pseudoquark.test;

import io.github.pseudoquark.Java8;
import java.util.List;

/** Every class with server tests. */
public final class AllTests {
	/** Eight blocks of air in every direction. */
	public static final String EMPTY = "fabric-gametest-api-v1:empty";
	public static final List<Class<?>> CLASSES = Java8.list(AutomationTests.class, TweakTests.class, InventoryTests.class, WorldTests.class, LoaderTests.class);

	private AllTests() {}
}
