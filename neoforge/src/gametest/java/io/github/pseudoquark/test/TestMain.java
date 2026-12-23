package io.github.pseudoquark.test;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@Mod(TestList.ID)
public final class TestMain {
	public TestMain(IEventBus mod) {
		mod.addListener(RegisterGameTestsEvent.class, e -> e.register(TestList.class));
		if (System.getProperty("pseudoquark.clienttest") != null) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientTickEvent.Post.class, e -> ClientRunner.tick());
	}
}
