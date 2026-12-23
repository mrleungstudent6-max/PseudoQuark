package io.github.pseudoquark.client.mixin;

import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.client.*;
import net.minecraft.client.player.*;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("RETURN"))
	private void pseudoquark$autoWalk(CallbackInfo ci) {
		if (!PseudoQuarkClient.autoWalk) return;
		ClientInput self = (ClientInput) (Object) this;
		Input k = self.keyPresses;
		if (k.forward() || k.backward() || k.left() || k.right()) {
			PseudoQuarkClient.autoWalk = false;
			return;
		}
		self.keyPresses = new Input(true, false, false, false, k.jump(), k.shift(), k.sprint());
		((ClientInputAccess) self).pseudoquark$move(new Vec2(0, 1));
	}
}
