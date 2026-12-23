package io.github.pseudoquark.test;

import net.minecraft.core.registries.Registries;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

@Mod(AllTests.ID)
public final class TestMain {
	public TestMain(FMLJavaModLoadingContext context) {
		RegisterEvent.getBus(context.getModBusGroup()).addListener(e -> {
			if (e.getRegistryKey() == Registries.TEST_FUNCTION) AllTests.each((id, f) -> e.register(Registries.TEST_FUNCTION, id, () -> f));
		});
		if (System.getProperty("pseudoquark.clienttest") != null) net.minecraftforge.event.TickEvent.ClientTickEvent.Post.BUS.addListener(e -> ClientRunner.tick());
	}
}
