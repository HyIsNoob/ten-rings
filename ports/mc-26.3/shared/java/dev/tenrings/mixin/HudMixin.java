package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(net.minecraft.client.gui.Gui.class)
abstract class HudMixin {
    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
    private void tenrings$hide(CallbackInfo ci){
        if(RingsClient.hideHud())ci.cancel();
    }
}
