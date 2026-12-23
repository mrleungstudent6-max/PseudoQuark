package net.fabricmc.fabric.api.client.gametest.v1;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Stand-in, so that the client tests written for Fabric's API also run elsewhere. Only what they use is here. */
public interface FabricClientGameTest {
	void runTest(ClientGameTestContext c);
}
