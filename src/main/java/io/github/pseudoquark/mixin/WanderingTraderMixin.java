package io.github.pseudoquark.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.pseudoquark.hooks.Trades;
import net.minecraft.world.entity.npc.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WanderingTrader.class)
abstract class WanderingTraderMixin {
	/** The special goods are not picked through the common method: one of them is taken right here. */
	@ModifyExpressionValue(method = "updateTrades", at = @At(value = "INVOKE", ordinal = 1, target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;get(I)Ljava/lang/Object;"))
	private Object pseudoquark$quills(Object pool) {
		return pool == null ? null : Trades.join((AbstractVillager) (Object) this, (VillagerTrades.ItemListing[]) pool);
	}
}
