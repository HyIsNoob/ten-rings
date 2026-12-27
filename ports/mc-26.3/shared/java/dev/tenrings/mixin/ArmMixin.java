package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
@Mixin(net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer.class)
abstract class ArmMixin {
    @Inject(method="submitArmWithItem",at=@At("HEAD"),cancellable=true)
    private void tenrings$bare(PlayerRenderState player,FirstPersonHandsAndItemsRenderState state,float part,float pitch,InteractionHand hand,float swing,ItemStack item,float equip,PoseStack pose,SubmitNodeCollector nodes,int light,CallbackInfo ci){
        if(RingsClient.holding(item))ci.cancel();
    }
}
