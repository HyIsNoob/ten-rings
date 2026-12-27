package dev.tenrings.mixin;
import dev.tenrings.RingsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
@Mixin(net.minecraft.client.sounds.SoundEngine.class)
abstract class StreamMixin {
    @ModifyExpressionValue(method="play",at=@At(value="INVOKE",target="Lnet/minecraft/client/sounds/SoundBufferLibrary;getStream(Lnet/minecraft/resources/ResourceLocation;Z)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<AudioStream> tenrings$seek(CompletableFuture<AudioStream> input, SoundInstance instance){
        return dev.tenrings.RingsAudio.position(instance,input);
    }
}
