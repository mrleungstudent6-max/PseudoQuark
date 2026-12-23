package io.github.pseudoquark.forgelike.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.pseudoquark.platform.Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;

/** The loaders only have an event before a block breaks. */
@Mixin(ServerPlayerGameMode.class)
abstract class AfterBreakMixin {
	@Shadow protected ServerLevel level;
	@Shadow @Final protected ServerPlayer player;

	@WrapMethod(method = "destroyBlock")
	private boolean pseudoquark$broken(BlockPos pos, Operation<Boolean> op) {
		BlockState old = level.getBlockState(pos);
		boolean done = op.call(pos);
		if (done) Hooks.afterBreak(level, player, pos, old);
		return done;
	}
}
