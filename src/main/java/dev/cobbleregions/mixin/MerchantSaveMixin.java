package dev.cobbleregions.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A villager placed with a structure during world generation is saved straight away (ProtoChunk.addEntity), and saving
 * fills in its trades if it has none yet. A cartographer's map trade looks up a structure (StructureLocator), whose
 * cache isn't safe to use from several generation threads at once: in world 1212 it threw in the middle of placing city
 * builds (Celadon, Saffron, Goldenrod, Veilstone, Hearthome, Jubilife) and the rest of those chunks' pieces were lost.
 * Off the server thread, a merchant with no trades yet is saved without them; Minecraft fills them in the first time a
 * player trades with it, on the server thread.
 */
@Mixin(AbstractVillager.class)
public abstract class MerchantSaveMixin {
    @Shadow protected MerchantOffers offers;

    @Redirect(method = "addAdditionalSaveData",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/npc/AbstractVillager;getOffers()Lnet/minecraft/world/item/trading/MerchantOffers;"))
    private MerchantOffers cobbleregions$noTradesOffThread(AbstractVillager self) {
        if (offers == null && self.level() instanceof ServerLevel sl && !sl.getServer().isSameThread()) return new MerchantOffers();
        return self.getOffers();
    }
}
