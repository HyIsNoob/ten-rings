package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.gui.components.toasts.*;
@Mixin(ToastComponent.class)
abstract class ToastMixin {
    @Inject(method="addToast",at=@At("HEAD"),cancellable=true)
    private void tenrings$hold(Toast toast,CallbackInfo ci){
        if(toast instanceof AdvancementToast a&&RingsClient.defer(a))ci.cancel();
    }
}
