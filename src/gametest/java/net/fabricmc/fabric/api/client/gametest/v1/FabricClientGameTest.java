package net.fabricmc.fabric.api.client.gametest.v1;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Stand-in: Fabric's API has no client tests for this version. Only what ours use is here. */
public interface FabricClientGameTest {
	void runTest(ClientGameTestContext c);
}
