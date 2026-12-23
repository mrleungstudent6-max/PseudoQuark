package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(BeaconBlockEntity.class)
abstract class BeaconBlockEntityMixin implements ToolHooks.RedirectedBeacon {
	@Shadow
	private List<BeaconBlockEntity.BeaconBeamSection> beamSections;
	@Unique
	private List<ToolHooks.Beam> pseudoquark$beams;

	@Override
	public List<ToolHooks.Beam> pseudoquark$beams() {
		return pseudoquark$beams;
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void pseudoquark$redirect(CallbackInfo ci) {
		BeaconBlockEntity be = (BeaconBlockEntity) (Object) this;
		if (be.getLevel().getGameTime() % 10 == 0) pseudoquark$beams = ToolHooks.trace(be.getLevel(), be.getBlockPos());
		if (pseudoquark$beams == null) return;
		// vanilla decides on effects and activation by whether there are any sections
		if (pseudoquark$beams.isEmpty()) beamSections = Java8.list();
		else if (beamSections.isEmpty()) beamSections = Java8.list(new BeaconBlockEntity.BeaconBeamSection(io.github.pseudoquark.item.ItemData.floats(pseudoquark$beams.get(0).color())));
	}

	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState pseudoquark$unlitLamp(BlockState state) {
		return state.getBlock() instanceof io.github.pseudoquark.block.SimpleBlocks.CrystalLamp && !state.getValue(RedstoneLampBlock.LIT) ? Blocks.GLASS.defaultBlockState() : state;
	}
}
