package io.github.pseudoquark.test;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.*;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;

@Mod(TestList.ID)
public final class TestMain {
	public TestMain(FMLJavaModLoadingContext context) {
		context.getModEventBus().addListener(EventPriority.NORMAL, false, RegisterGameTestsEvent.class, e -> e.register(TestList.class));
		if (System.getProperty("pseudoquark.clienttest") != null) MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.ClientTickEvent.Post.class, e -> ClientRunner.tick());
	}
}
