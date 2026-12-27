package dev.tenrings;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.serialization.Codec;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
@Mod(TenRings.ID)
public final class Entry {
    static Supplier<GameRule<Boolean>> BREAK_BLOCKS;
    public Entry(IEventBus bus){
        var rules=DeferredRegister.create(Registries.GAME_RULE,TenRings.ID);
        BREAK_BLOCKS=rules.register("break_blocks",()->new GameRule<>(GameRuleCategory.MISC,GameRuleType.BOOL,BoolArgumentType.bool(),
                GameRuleTypeVisitor::visitBoolean,Codec.BOOL,b->b?1:0,true,FeatureFlagSet.of()));
        rules.register(bus);
        var items=DeferredRegister.create(Registries.ITEM,TenRings.ID);
        var item=items.register("ten_rings",TenRings.RingsItem::new);
        items.register(bus);
        var sounds=DeferredRegister.create(Registries.SOUND_EVENT,TenRings.ID);
        for(String name:TenRings.NAMES)
            TenRings.PHASES.add(sounds.register(name,()->SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(TenRings.ID,name))));
        sounds.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e)->{
            if(e.getTabKey()==CreativeModeTabs.COMBAT)e.accept(item.get());
        });
        bus.addListener((RegisterPayloadHandlersEvent event)->{
            var r=event.registrar("7");
            r.playToServer(TenRings.Cue.TYPE,TenRings.Cue.CODEC,(msg,ctx)->TenRings.accept((ServerPlayer)ctx.player(),msg));
            r.playToClient(TenRings.Cast.TYPE,TenRings.Cast.CODEC,(msg,ctx)->RingsClient.receive(msg));
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e)->Collapse.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e)->Collapse.shutdown());
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{
            if(e.getEntity() instanceof ServerPlayer player)Collapse.logout(player);
        });
    }
    static void send(ServerPlayer p,TenRings.Cast msg){PacketDistributor.sendToPlayer(p,msg);}
    static boolean closed(ServerLevel level,BlockPos pos,ServerPlayer caster){
        return NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent(
                net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(),level,pos),level.getBlockState(pos.below()),caster)).isCanceled();
    }
    static boolean denied(ServerLevel level,BlockPos pos,BlockState state,ServerPlayer caster){
        return NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.block.BreakBlockEvent(level,pos,state,caster)).isCanceled();
    }
}
