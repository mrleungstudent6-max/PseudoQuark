package io.github.pseudoquark.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Chests and the like have no plain block model, so a moving one is drawn by its own renderer. */
public final class MovingBlockEntities {
	private MovingBlockEntities() {}

	public static void render(PistonMovingBlockEntity moving, float partial, PoseStack pose, MultiBufferSource out, int light, int overlay) {
		BlockState s = moving.getMovedState();
		if (!s.getBlock().isEntityBlock() || moving.isSourcePiston() || moving.getLevel() == null || !(s.getBlock() instanceof EntityBlock b)) return;
		BlockEntity be = b.newBlockEntity(moving.getLevel());
		if (be == null) return;
		be.setLevelAndPosition(moving.getLevel(), moving.getBlockPos());
		be.blockState = s;
		BlockEntityRenderer<BlockEntity> r = BlockEntityRenderDispatcher.instance.getRenderer(be);
		if (r == null) return;
		pose.pushPose();
		pose.translate(moving.getXOff(partial), moving.getYOff(partial), moving.getZOff(partial));
		r.render(be, partial, pose, out, light, overlay);
		pose.popPose();
	}
}
