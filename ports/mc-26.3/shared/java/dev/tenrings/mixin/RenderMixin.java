package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.*;
@Mixin(net.minecraft.client.renderer.GameRenderer.class)
abstract class RenderMixin {
    @Shadow protected abstract void bobHurt(CameraRenderState camera,PoseStack pose);
    @Shadow protected abstract void bobView(CameraRenderState camera,PoseStack pose);
    // The HUD pass clears main depth. Composite while terrain still occludes the rings.
    // The land is drawn with view bobbing, which the camera state leaves out.
    @Inject(method="render3dHud",at=@At("HEAD"))
    private void tenrings$layer(CameraRenderState camera,PlayerRenderState player,OptionsRenderState options,boolean depth,CallbackInfo ci){
        PoseStack bob=new PoseStack();
        bobHurt(camera,bob);
        if(options.bobView)bobView(camera,bob);
        RingsClient.render(bob);
    }
}
