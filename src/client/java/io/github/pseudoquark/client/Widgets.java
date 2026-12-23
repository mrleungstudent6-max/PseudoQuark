package io.github.pseudoquark.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Small buttons and search boxes, which this version cannot make on its own. */
final class Widgets {
	private Widgets() {}

	static Button button(int x, int y, int w, int h, Component text, @Nullable Component tip, Button.OnPress press) {
		return new Small(x, y, w, h, text, tip, press);
	}

	/** The usual button picture is 20 high; a lower one keeps its lower edge. */
	private static class Small extends Button {
		Small(int x, int y, int w, int h, Component text, @Nullable Component tip, OnPress press) {
			super(x, y, w, h, text, press, tip == null ? NO_TOOLTIP : new OnTooltip() {
				@Override
				public void onTooltip(Button b, PoseStack pose, int mx, int my) {
					if (Minecraft.getInstance().screen != null) Minecraft.getInstance().screen.renderTooltip(pose, tip, mx, my);
				}

				@Override
				public void narrateTooltip(Consumer<Component> out) {
					out.accept(tip);
				}
			});
		}

		@Override
		public void renderButton(PoseStack pose, int mx, int my, float partial) {
			RenderSystem.setShader(GameRenderer::getPositionTexShader);
			RenderSystem.setShaderTexture(0, WIDGETS_LOCATION);
			RenderSystem.setShaderColor(1, 1, 1, alpha);
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			RenderSystem.enableDepthTest();
			int v = 46 + getYImage(isHoveredOrFocused()) * 20, left = width / 2, right = width - left, top = height / 2, bottom = height - top;
			blit(pose, x, y, 0, v, left, top);
			blit(pose, x + left, y, 200 - right, v, right, top);
			blit(pose, x, y + top, 0, v + 20 - bottom, left, bottom);
			blit(pose, x + left, y + top, 200 - right, v + 20 - bottom, right, bottom);
			drawCenteredString(pose, Minecraft.getInstance().font, getMessage(), x + width / 2, y + (height - 8) / 2, (active ? 0xFFFFFF : 0xA0A0A0) | Mth.ceil(alpha * 255) << 24);
			if (isHovered) renderToolTip(pose, mx, my);
		}
	}

	/** Says what it is for while it is empty. */
	static class HintBox extends EditBox {
		private final Font font;

		HintBox(Font font, int x, int y, int w, int h, Component hint) {
			super(font, x, y, w, h, hint);
			this.font = font;
		}

		@Override
		public void renderButton(PoseStack pose, int mx, int my, float partial) {
			super.renderButton(pose, mx, my, partial);
			if (isVisible() && getValue().isEmpty() && !isFocused()) font.drawShadow(pose, getMessage(), x + 4, y + (height - 8) / 2, 0xFF707070);
		}
	}
}
