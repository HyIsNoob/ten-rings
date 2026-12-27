package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
@Mixin(PlayerRenderer.class)
abstract class PlayerMixin {
    @Inject(method="render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("HEAD"),cancellable=true)
    private void tenrings$perform(AbstractClientPlayer player,float yaw,float part,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci){
        if(RingsClient.caster(player,(PlayerRenderer)(Object)this,pose,buffers,light,part))ci.cancel();
    }
}
