package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(net.minecraft.client.KeyboardHandler.class)
abstract class KeyboardMixin {
    @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void tenrings$escape(long window,int action,net.minecraft.client.input.KeyEvent event,CallbackInfo ci){
        if(RingsClient.press(event,action))ci.cancel();
    }
}
