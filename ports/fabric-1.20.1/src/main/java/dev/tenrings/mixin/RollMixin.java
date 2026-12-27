package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
@Mixin(net.minecraft.client.renderer.GameRenderer.class)
abstract class RollMixin {
    @Shadow @Final private Camera mainCamera;
    @Inject(method="renderLevel",at=@At(value="INVOKE",target="Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V",shift=At.Shift.AFTER))
    private void tenrings$roll(float part,long time,PoseStack pose,CallbackInfo ci){
        float[] sway=RingsClient.shake(mainCamera.getPosition());
        if(sway!=null)pose.mulPose(Axis.ZP.rotationDegrees(sway[2]));
    }
}
