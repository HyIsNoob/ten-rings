package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
@Mixin(net.minecraft.client.Camera.class)
abstract class CameraMixin {
    @Shadow private float xRot;
    @Shadow private float yRot;
    @Shadow @Final private Quaternionf rotation;
    @Shadow public abstract Vec3 position();
    @Shadow protected abstract void setRotation(float yaw,float pitch);
    @Inject(method="alignWithEntity",at=@At("TAIL"))
    private void tenrings$shake(float part,CallbackInfo ci){
        if(RingsClient.away()){setRotation(yRot,-90);return;}
        float[] sway=RingsClient.shake(position());
        if(sway==null)return;
        setRotation(yRot+sway[1],xRot+sway[0]);
        rotation.rotateZ((float)-Math.toRadians(sway[2]));
    }
}
