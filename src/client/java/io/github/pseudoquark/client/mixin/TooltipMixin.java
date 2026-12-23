package io.github.pseudoquark.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pseudoquark.client.Tooltips;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class TooltipMixin {
	@Shadow
	protected Font font;
	@Shadow
	public int width;
	@Shadow
	public int height;

	@ModifyVariable(method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;II)V", at = @At("HEAD"), argsOnly = true)
	private List<? extends FormattedCharSequence> pseudoquark$room(List<? extends FormattedCharSequence> lines, PoseStack pose, List<? extends FormattedCharSequence> same, int x, int y) {
		return Tooltips.widen(font, lines, x, y, width, height);
	}

	@Inject(method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;II)V", at = @At("RETURN"))
	private void pseudoquark$picture(PoseStack pose, List<? extends FormattedCharSequence> lines, int x, int y, CallbackInfo ci) {
		Tooltips.drawPicture(font, pose);
	}
}
