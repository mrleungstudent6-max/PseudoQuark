package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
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
	private List<BeaconBeamOwner.Section> beamSections;
	@Unique
	private List<ToolHooks.Beam> pseudoquark$beams;

	@Override
	public List<ToolHooks.Beam> pseudoquark$beams() {
		return pseudoquark$beams;
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private static void pseudoquark$redirect(Level level, BlockPos pos, BlockState state, BeaconBlockEntity be, CallbackInfo ci) {
		BeaconBlockEntityMixin self = (BeaconBlockEntityMixin) (Object) be;
		if (level.getGameTime() % 10 == 0) self.pseudoquark$beams = ToolHooks.trace(level, pos);
		if (self.pseudoquark$beams == null) return;
		// vanilla decides on effects and activation by whether there are any sections
		if (self.pseudoquark$beams.isEmpty()) self.beamSections = List.of();
		else if (self.beamSections.isEmpty()) self.beamSections = List.of(new BeaconBeamOwner.Section(self.pseudoquark$beams.getFirst().color()));
	}


	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DyeColor;getTextureDiffuseColor()I"))
	private static int pseudoquark$lampColour(net.minecraft.world.item.DyeColor c, Operation<Integer> op, @Local net.minecraft.world.level.block.BeaconBeamBlock b) {
		return b instanceof io.github.pseudoquark.block.SimpleBlocks.CrystalLamp ? io.github.pseudoquark.block.SimpleBlocks.CrystalLamp.beam(b) : op.call(c);
	}

	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private static BlockState pseudoquark$unlitLamp(BlockState state) {
		return state.getBlock() instanceof io.github.pseudoquark.block.SimpleBlocks.CrystalLamp && !state.getValue(RedstoneLampBlock.LIT) ? Blocks.GLASS.defaultBlockState() : state;
	}
}
