package fr.minevegas.casino.mixin;

import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   targets = {"net.minecraft.client.gui.screens.inventory.MerchantScreen$TradeOfferButton"}
)
public interface TradeOfferButtonAccess {
   @Accessor("offer")
   MerchantOffer roulettecasino$offer();
}
