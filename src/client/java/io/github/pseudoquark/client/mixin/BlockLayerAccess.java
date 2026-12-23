package io.github.pseudoquark.client.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;

@Mixin(net.minecraft.client.renderer.ItemBlockRenderTypes.class)
public interface BlockLayerAccess {
	@Accessor("TYPE_BY_BLOCK")
	static java.util.Map<net.minecraft.world.level.block.Block, net.minecraft.client.renderer.chunk.ChunkSectionLayer> pseudoquark$layers() {
		throw new AssertionError();
	}
}
