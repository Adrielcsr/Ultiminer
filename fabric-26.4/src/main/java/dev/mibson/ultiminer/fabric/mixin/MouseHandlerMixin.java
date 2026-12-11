package dev.mibson.ultiminer.fabric.mixin;

import dev.mibson.ultiminer.client.UltimineClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void ultiminer$onScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (UltimineClient.onScroll(yOffset)) {
            ci.cancel();
        }
    }
}
