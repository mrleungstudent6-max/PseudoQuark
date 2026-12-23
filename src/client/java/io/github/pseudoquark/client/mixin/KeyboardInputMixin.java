package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.player.*;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("RETURN"))
	private void pseudoquark$autoWalk(boolean slow, float factor, CallbackInfo ci) {
		if (!PseudoQuarkClient.autoWalk) return;
		Input self = (Input) (Object) this;
		if (self.up || self.down || self.left || self.right) {
			PseudoQuarkClient.autoWalk = false;
			return;
		}
		self.up = true;
		self.forwardImpulse = slow ? factor : 1;
		self.leftImpulse = 0;
	}
}
