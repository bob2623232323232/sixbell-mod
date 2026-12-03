package dev.esscodes.mixin;

import dev.esscodes.AhOverlay;
import net.minecraft.class_332;
import net.minecraft.class_465;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws our overlays at the very end of the container screen's own render, which is before the item tooltip is drawn.
 * (Fabric's afterRender event fires after the tooltip, so anything drawn there ends up on top of it.)
 */
@Mixin(class_465.class)
public abstract class ContainerScreenMixin {
    @Shadow
    protected int field_2776; // leftPos / x
    @Shadow
    protected int field_2800; // topPos / y
    @Shadow
    protected int field_2792; // imageWidth / backgroundWidth

    @Inject(method = "method_25394", at = @At("TAIL"))
    private void esscodes$overlays(class_332 g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        AhOverlay.render((class_465<?>) (Object) this, g, field_2776, field_2800, field_2792);
    }
}
