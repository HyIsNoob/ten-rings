package dev.tenrings;

import java.util.*;
import net.minecraft.world.InteractionResultHolder;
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
    record Cue(long id,boolean hit){
        void encode(FriendlyByteBuf b){b.writeLong(id);b.writeBoolean(hit);}
        static Cue decode(FriendlyByteBuf b){return new Cue(b.readLong(),b.readBoolean());}
    }
    record Cast(long id,UUID owner,int age,boolean preview,boolean burst,float yaw,Vec3 source,Vec3 target){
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
        RingsItem(){super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());}
        @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){
            lines.add(Component.translatable("tenrings.tip").withStyle(net.minecraft.ChatFormatting.GOLD));
            lines.add(Component.translatable("tenrings.preview"));
            lines.add(Component.translatable("tenrings.view"));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            if(player instanceof ServerPlayer caster){
                Collapse.toggle(caster);
                caster.getCooldowns().addCooldown(this,9);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
        }
    }
}
