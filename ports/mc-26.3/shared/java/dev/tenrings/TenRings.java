package dev.tenrings;

import java.util.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvent;

final class TenRings {
    static final String ID="tenrings";
    static final List<Supplier<SoundEvent>> PHASES=new ArrayList<>();
    static final List<String> NAMES=List.of("ascent","orbit","pressure","release");
    static void send(ServerPlayer player,Cast msg){Entry.send(player,msg);}
    static void dismiss(long id){ClientEntry.send(new Cue(id,false));}
    static void impact(long id){ClientEntry.send(new Cue(id,true));}
    static void accept(ServerPlayer player,Cue msg){
        if(msg.hit())Collapse.impact(player,msg.id());
        else Collapse.cancel(player,msg.id());
    }
    record Cue(long id,boolean hit) implements CustomPacketPayload {
        static final Type<Cue> TYPE=new Type<>(Identifier.fromNamespaceAndPath(ID,"cue"));
        static final StreamCodec<RegistryFriendlyByteBuf,Cue> CODEC=StreamCodec.ofMember(Cue::encode,Cue::decode);
        @Override public Type<Cue> type(){return TYPE;}
        void encode(FriendlyByteBuf b){b.writeLong(id);b.writeBoolean(hit);}
        static Cue decode(FriendlyByteBuf b){return new Cue(b.readLong(),b.readBoolean());}
    }
    record Cast(long id,UUID owner,int age,boolean preview,boolean burst,float yaw,Vec3 source,Vec3 target) implements CustomPacketPayload {
        static final Type<Cast> TYPE=new Type<>(Identifier.fromNamespaceAndPath(ID,"cast"));
        static final StreamCodec<RegistryFriendlyByteBuf,Cast> CODEC=StreamCodec.ofMember(Cast::encode,Cast::decode);
        @Override public Type<Cast> type(){return TYPE;}
        void encode(FriendlyByteBuf b){
            b.writeLong(id);b.writeUUID(owner);b.writeInt(age);
            b.writeBoolean(preview).writeBoolean(burst).writeFloat(yaw);
            b.writeDouble(source.x).writeDouble(source.y).writeDouble(source.z);
            b.writeDouble(target.x).writeDouble(target.y).writeDouble(target.z);
        }
        static Cast decode(FriendlyByteBuf b){
            return new Cast(b.readLong(),b.readUUID(),b.readInt(),b.readBoolean(),b.readBoolean(),b.readFloat(),
                    new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),
                    new Vec3(b.readDouble(),b.readDouble(),b.readDouble()));
        }
    }
    static final class RingsItem extends Item {
        RingsItem(){super(new Properties().setId(ResourceKey.create(Registries.ITEM,Identifier.fromNamespaceAndPath(ID,"ten_rings"))).stacksTo(1).rarity(Rarity.EPIC).fireResistant());}
        @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> lines,TooltipFlag flag){
            lines.accept(Component.translatable("tenrings.tip").withStyle(net.minecraft.ChatFormatting.GOLD));
            lines.accept(Component.translatable("tenrings.preview"));
            lines.accept(Component.translatable("tenrings.view"));
        }
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            if(player instanceof ServerPlayer caster){
                Collapse.toggle(caster);
                caster.getCooldowns().addCooldown(player.getItemInHand(hand),9);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
