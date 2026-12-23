package net.fabricmc.fabric.api.client.gametest.v1.context;

import net.minecraft.network.chat.TranslatableComponent;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import java.util.function.*;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.world.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;

/** Used from the test thread; everything that touches the game is handed to the render thread. */
public final class ClientGameTestContext {
	private static int ticks;
	private final TestInput input = new TestInput(this);

	/** Called at the end of every client tick. */
	public static synchronized void ticked() {
		ticks++;
		ClientGameTestContext.class.notifyAll();
	}

	public void waitTicks(int n) {
		synchronized (ClientGameTestContext.class) {
			int until = ticks + n;
			long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
			while (ticks < until) {
				if (System.nanoTime() > end) throw new AssertionError("the client stopped ticking");
				try {
					ClientGameTestContext.class.wait(1000);
				} catch (InterruptedException e) {
					throw new IllegalStateException(e);
				}
			}
		}
	}

	public void waitFor(Predicate<Minecraft> p, String what) {
		for (int i = 0; i < 1800; i++) {
			if (computeOnClient(p::test)) return;
			waitTicks(1);
		}
		throw new AssertionError("waited in vain for " + what + ", at " + computeOnClient(mc -> mc.screen));
	}

	public void runOnClient(Consumer<Minecraft> f) {
		computeOnClient(mc -> {
			f.accept(mc);
			return null;
		});
	}

	public <T> T computeOnClient(Function<Minecraft, T> f) {
		Minecraft mc = Minecraft.getInstance();
		return mc.submit(() -> f.apply(mc)).join();
	}

	public TestInput getInput() {
		return input;
	}

	public void setScreen(Supplier<Screen> s) {
		runOnClient(mc -> mc.setScreen(s.get()));
	}

	public void waitForScreen(Class<? extends Screen> type) {
		waitFor(mc -> type.isInstance(mc.screen), type.getSimpleName());
	}

	public void clickScreenButton(String key) {
		runOnClient(mc -> {
			for (var w : mc.screen.children()) if (w instanceof AbstractButton b && b.getMessage() instanceof TranslatableComponent t && t.getKey().equals(key)) {
				b.onPress();
				return;
			}
			throw new AssertionError("no button " + key);
		});
	}

	public void takeScreenshot(String name) {
		waitTicks(2);
		runOnClient(mc -> {
			try (var image = Screenshot.takeScreenshot(mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getMainRenderTarget())) {
				image.writeToFile(Files.createDirectories(mc.gameDirectory.toPath().resolve("screenshots")).resolve(name + ".png"));
			} catch (java.io.IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
		});
	}

	public TestWorldBuilder worldBuilder() {
		return new TestWorldBuilder(this);
	}
}
