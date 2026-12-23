package io.github.pseudoquark.mixin;

import io.github.pseudoquark.hooks.Trades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {
	/** Our offers join the pool that the merchant is about to pick from. */
	@ModifyVariable(method = "addOffersFromItemListings", at = @At("HEAD"), argsOnly = true)
	private VillagerTrades.ItemListing[] pseudoquark$quills(VillagerTrades.ItemListing[] pool) {
		return Trades.join((AbstractVillager) (Object) this, pool);
	}
}
