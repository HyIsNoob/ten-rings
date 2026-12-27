package dev.tenrings.mixin;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(net.minecraft.client.renderer.entity.EntityRenderDispatcher.class)
public interface EquipmentMixin {
    @Accessor("equipmentAssets") EquipmentAssetManager tenrings$equipment();
}
