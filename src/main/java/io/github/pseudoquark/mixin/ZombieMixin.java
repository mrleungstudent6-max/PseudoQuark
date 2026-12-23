package io.github.pseudoquark.mixin;

import java.util.Random;
import com.llamalad7.mixinextras.injector.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.pseudoquark.*;
import io.github.pseudoquark.hooks.*;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Zombie.class)
abstract class ZombieMixin {
	@ModifyExpressionValue(method = "killed", at = @At(value = "INVOKE", target = "Ljava/util/Random;nextBoolean()Z"))
	private boolean pseudoquark$always(boolean skip) {
		return skip && !Features.on("zombie_villagers_on_normal");
	}
}
