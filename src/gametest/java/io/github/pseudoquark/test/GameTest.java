package io.github.pseudoquark.test;

import java.lang.annotation.*;

/** Marks a server test; this version of the game has the bare beginnings of a test framework only, so TestRunner does the work. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface GameTest {
	String template();

	int timeoutTicks();
}
