package io.github.pseudoquark.client.mixin;

import io.github.pseudoquark.client.StateKey;
import java.util.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.*;

@Mixin({EntityRenderState.class, BlockEntityRenderState.class})
abstract class RenderStateMixin implements StateKey.Holder {
	@Unique
	private Map<StateKey<?>, Object> pseudoquark$data;

	@Override
	public Map<StateKey<?>, Object> pseudoquark$data() {
		if (pseudoquark$data == null) pseudoquark$data = new IdentityHashMap<>(4);
		return pseudoquark$data;
	}
}
