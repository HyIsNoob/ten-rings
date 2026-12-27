package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
@Mixin(net.minecraft.client.Camera.class)
abstract class CameraMixin {
    @Shadow private float xRot;
    @Shadow private float yRot;
    @Shadow public abstract Vec3 getPosition();
    @Shadow protected abstract void setRotation(float yaw,float pitch);
    @Inject(method="setup",at=@At("TAIL"))
    private void tenrings$shake(BlockGetter level,Entity entity,boolean detached,boolean mirrored,float part,CallbackInfo ci){
        if(RingsClient.away()){setRotation(yRot,-90);return;}
        float[] sway=RingsClient.shake(getPosition());
        if(sway!=null)setRotation(yRot+sway[1],xRot+sway[0]);
    }
}
