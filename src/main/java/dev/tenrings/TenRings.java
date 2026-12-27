package dev.tenrings;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.*;

@Mod(TenRings.ID)
public final class TenRings {
    public static final String ID="tenrings";
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final RegistryObject<Item> RINGS=ITEMS.register("ten_rings",RingsItem::new);
    private static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,ID);
    private static RegistryObject<SoundEvent> phase(String name){
        return SOUNDS.register(name,()->SoundEvent.createVariableRangeEvent(new ResourceLocation(ID,name)));
    }
    static final List<RegistryObject<SoundEvent>> PHASES=List.of(phase("ascent"),phase("orbit"),phase("pressure"),phase("release"));
    private static final SimpleChannel NET=NetworkRegistry.newSimpleChannel(new ResourceLocation(ID,"cast"),
            ()->"7","7"::equals,"7"::equals);
    private static final ForgeConfigSpec.Builder CLIENT=new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue SHOW_FILM=CLIENT.comment("Use the directed camera for your own casts. Switch with the in-game key.").define("cutscene",true);
    static final ForgeConfigSpec.BooleanValue SHOW_NEARBY=CLIENT.comment("Draw other players' Ten Rings in the world.").define("nearbyEffects",true);
    static final ForgeConfigSpec.DoubleValue EFFECT_VOLUME=CLIENT.comment("Ten Rings volume within the Players sound category.").defineInRange("effectVolume",.74,0.,1.);
    static GameRules.Key<GameRules.BooleanValue> breakBlocks;
    public TenRings(){
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT,CLIENT.build());
        var bus=FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        SOUNDS.register(bus);
        bus.addListener(this::creative);
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e)->e.enqueueWork(()->{
            breakBlocks=GameRules.register("tenringsBreakBlocks",GameRules.Category.MISC,GameRules.BooleanValue.create(true));
        }));
        NET.registerMessage(0,Cast.class,Cast::encode,Cast::decode,(msg,context)->{
            var ctx=context.get();
            ctx.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->RingsClient.receive(msg)));
            ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(1,Cue.class,Cue::encode,Cue::decode,(msg,context)->{
            var ctx=context.get();
            ctx.enqueueWork(()->{
                ServerPlayer player=ctx.getSender();
                if(player!=null){
                    if(msg.hit())Collapse.impact(player,msg.id());
                    else Collapse.cancel(player,msg.id());
                }
            });
            ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    static void dismiss(long id){NET.sendToServer(new Cue(id,false));}
    static void impact(long id){NET.sendToServer(new Cue(id,true));}
    record Cue(long id,boolean hit){
        void encode(FriendlyByteBuf b){b.writeLong(id);b.writeBoolean(hit);}
        static Cue decode(FriendlyByteBuf b){return new Cue(b.readLong(),b.readBoolean());}
    }
    private void creative(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey()==CreativeModeTabs.COMBAT)e.accept(RINGS.get());
    }
    // No camera or world positions are accepted from clients.
    static void send(ServerPlayer player,Cast msg){
        NET.send(PacketDistributor.PLAYER.with(()->player),msg);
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
    private static final class RingsItem extends Item {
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
