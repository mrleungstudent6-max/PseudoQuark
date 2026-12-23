package net.fabricmc.fabric.api.gametest.v1;

import java.lang.annotation.*;

/** Stand-in for Fabric's annotation, so that the same tests run on the other loaders. Test code only. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GameTest {
	int maxTicks() default 20;

	boolean skyAccess() default false;
}
