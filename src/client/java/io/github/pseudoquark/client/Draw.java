package io.github.pseudoquark.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One place for flat drawing, which this version spreads over several classes. */
public record Draw(PoseStack pose) {
	public int guiWidth() {
		return Minecraft.getInstance().getWindow().getGuiScaledWidth();
	}

	public int guiHeight() {
		return Minecraft.getInstance().getWindow().getGuiScaledHeight();
	}

	public void fill(int x, int y, int x2, int y2, int argb) {
		GuiComponent.fill(pose, x, y, x2, y2, argb);
	}

	/** On top of whatever is there already. */
	public void cover(int x, int y, int x2, int y2, int argb) {
		RenderSystem.disableDepthTest();
		fill(x, y, x2, y2, argb);
		RenderSystem.enableDepthTest();
	}

	public void renderOutline(int x, int y, int w, int h, int argb) {
		fill(x, y, x + w, y + 1, argb);
		fill(x, y + h - 1, x + w, y + h, argb);
		fill(x, y + 1, x + 1, y + h - 1, argb);
		fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
	}

	public void drawString(Font font, String s, int x, int y, int argb) {
		font.drawShadow(pose, s, x, y, argb);
	}

	public void drawString(Font font, String s, int x, int y, int argb, boolean shadow) {
		if (shadow) font.drawShadow(pose, s, x, y, argb);
		else font.draw(pose, s, x, y, argb);
	}

	public void drawString(Font font, Component s, int x, int y, int argb) {
		font.drawShadow(pose, s, x, y, argb);
	}

	public void drawCenteredString(Font font, Component s, int x, int y, int argb) {
		drawString(font, s, x - font.width(s) / 2, y, argb);
	}

	/** Items ignore the pose they are given in this version, so it goes in front of everything else. */
	private void item(java.util.function.Consumer<ItemRenderer> draw) {
		ItemRenderer items = Minecraft.getInstance().getItemRenderer();
		float offset = items.blitOffset;
		items.blitOffset = 0;
		PoseStack view = RenderSystem.getModelViewStack();
		view.pushPose();
		view.mulPoseMatrix(pose.last().pose());
		RenderSystem.applyModelViewMatrix();
		draw.accept(items);
		view.popPose();
		RenderSystem.applyModelViewMatrix();
		items.blitOffset = offset;
	}

	public void renderItem(ItemStack s, int x, int y) {
		item(i -> i.renderAndDecorateItem(s, x, y));
	}

	public void renderFakeItem(ItemStack s, int x, int y) {
		item(i -> i.renderAndDecorateFakeItem(s, x, y));
	}

	public void renderItemDecorations(Font font, ItemStack s, int x, int y) {
		renderItemDecorations(font, s, x, y, null);
	}

	public void renderItemDecorations(Font font, ItemStack s, int x, int y, @Nullable String text) {
		item(i -> i.renderGuiItemDecorations(font, s, x, y, text));
	}

	public MultiBufferSource.BufferSource bufferSource() {
		return Minecraft.getInstance().renderBuffers().bufferSource();
	}

	public void flush() {
		bufferSource().endBatch();
	}
}
