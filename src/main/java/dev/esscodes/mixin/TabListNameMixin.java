package dev.esscodes.mixin;

import net.minecraft.class_2561;
import net.minecraft.class_355;
import net.minecraft.class_640;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Badge in the tab list (PlayerListHud.getPlayerName). */
@Mixin(class_355.class)
public abstract class TabListNameMixin {
    @Inject(method = "method_1918", at = @At("RETURN"), cancellable = true, require = 0)
    private void sixbell$badge(class_640 entry, CallbackInfoReturnable<class_2561> cir) {
        cir.setReturnValue(dev.packtoggles.Badges.decorate(entry.method_2966().id(), cir.getReturnValue()));
    }
}
