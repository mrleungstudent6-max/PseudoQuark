package io.github.pseudoquark.forge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SignEditScreen.class)
abstract class SignEditScreenMixin {
	/** Forge lets woods of other namespaces be written on hanging signs only; a plain sign would throw the player out of the world. */
	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/Identifier;withDefaultNamespace(Ljava/lang/String;)Lnet/minecraft/resources/Identifier;"))
	private Identifier pseudoquark$texture(String path, Operation<Identifier> op) {
		int colon = path.indexOf(':');
		if (colon < 0) return op.call(path);
		int slash = path.lastIndexOf('/', colon);
		return Identifier.fromNamespaceAndPath(path.substring(slash + 1, colon), path.substring(0, slash + 1) + path.substring(colon + 1));
	}
}
