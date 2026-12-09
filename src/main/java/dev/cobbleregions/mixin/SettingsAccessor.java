package dev.cobbleregions.mixin;

import net.minecraft.server.dedicated.Settings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Properties;

/** server.properties as read, for ServerMainMixin (vanilla keeps the parsed level-type private). */
@Mixin(Settings.class)
public interface SettingsAccessor {
    @Accessor("properties")
    Properties cobbleregions$properties();
}
