package dev.esscodes.mixin;

import net.minecraft.class_1657;
import net.minecraft.class_2561;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Badge above players' heads (PlayerEntity.getDisplayName). */
@Mixin(class_1657.class)
public abstract class PlayerNameMixin {
    @Inject(method = "method_5476", at = @At("RETURN"), cancellable = true, require = 0)
    private void sixbell$badge(CallbackInfoReturnable<class_2561> cir) {
        cir.setReturnValue(dev.packtoggles.Badges.decorate(((class_1657) (Object) this).method_5667(), cir.getReturnValue()));
    }
}
