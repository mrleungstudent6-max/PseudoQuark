package io.github.pseudoquark.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Chests and the like have no plain block model, so a moving one is drawn by its own renderer. */
public final class MovingBlockEntities {
	public static final RenderStateDataKey<BlockEntityRenderState> KEY = RenderStateDataKey.create(() -> "pseudoquark moving block entity");

	private MovingBlockEntities() {}

	private static <T extends BlockEntity, S extends BlockEntityRenderState> S state(BlockEntityRenderer<T, S> r, T be, float partial, Vec3 camera) {
		S s = r.createRenderState();
		r.extractRenderState(be, s, partial, camera, null);
		return s;
	}

	public static BlockEntityRenderState extract(PistonMovingBlockEntity moving, float partial, Vec3 camera) {
		BlockState s = moving.getMovedState();
		if (!s.hasBlockEntity() || moving.isSourcePiston() || moving.getLevel() == null || !(s.getBlock() instanceof EntityBlock b)) return null;
		BlockEntity be = b.newBlockEntity(moving.getBlockPos(), s);
		if (be == null) return null;
		be.setLevel(moving.getLevel());
		BlockEntityRenderer<BlockEntity, BlockEntityRenderState> r = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(be);
		return r == null ? null : state(r, be, partial, camera);
	}

	public static void submit(PistonHeadRenderState piston, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		BlockEntityRenderState s = piston.getData(KEY);
		if (s == null) return;
		BlockEntityRenderer<BlockEntity, BlockEntityRenderState> r = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(s);
		if (r == null) return;
		pose.pushPose();
		pose.translate(piston.xOffset, piston.yOffset, piston.zOffset);
		s.lightCoords = piston.lightCoords;
		r.submit(s, pose, out, camera);
		pose.popPose();
	}
}
