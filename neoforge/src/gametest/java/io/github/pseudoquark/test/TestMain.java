package io.github.pseudoquark.test;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(AllTests.ID)
public final class TestMain {
	public TestMain(IEventBus mod) {
		mod.addListener(RegisterEvent.class, e -> {
			if (e.getRegistryKey() == Registries.TEST_FUNCTION) AllTests.each((id, f) -> e.register(Registries.TEST_FUNCTION, id, () -> f));
		});
		if (System.getProperty("pseudoquark.clienttest") != null) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientTickEvent.Post.class, e -> ClientRunner.tick());
	}
}
