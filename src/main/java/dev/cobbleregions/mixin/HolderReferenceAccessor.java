package dev.cobbleregions.mixin;

import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets us swap the value behind a registry entry (the continents density function). */
@Mixin(Holder.Reference.class)
public interface HolderReferenceAccessor {
    @Invoker("bindValue")
    void cobbleregions$bindValue(Object value);
}
