package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
abstract class ArmMixin {
    @Inject(method="renderArmWithItem",at=@At("HEAD"),cancellable=true)
    private void tenrings$bare(AbstractClientPlayer player,float part,float pitch,InteractionHand hand,float swing,ItemStack item,float equip,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci){
        if(RingsClient.holding(item))ci.cancel();
    }
}
