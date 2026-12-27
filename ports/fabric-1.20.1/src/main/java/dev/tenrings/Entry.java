package dev.tenrings;

import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;

public final class Entry implements net.fabricmc.api.ModInitializer {
    static ResourceLocation id(String name){return new ResourceLocation(TenRings.ID,name);}
    static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> BREAK_BLOCKS=
            net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry.register("tenringsBreakBlocks",net.minecraft.world.level.GameRules.Category.MISC,
                    net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory.createBooleanRule(true));
    @Override public void onInitialize(){
        var rings=Registry.register(BuiltInRegistries.ITEM,id("ten_rings"),new TenRings.RingsItem());
        for(String name:TenRings.NAMES){
            var sound=Registry.register(BuiltInRegistries.SOUND_EVENT,id(name),SoundEvent.createVariableRangeEvent(id(name)));
            TenRings.PHASES.add(()->sound);
        }
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(items->items.accept(rings));
        ServerPlayNetworking.registerGlobalReceiver(id("cue"),(server,player,handler,buf,response)->{
            var cue=TenRings.Cue.decode(buf);
            server.execute(()->TenRings.accept(player,cue));
        });
        ServerTickEvents.END_SERVER_TICK.register(Collapse::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server->Collapse.shutdown());
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->Collapse.logout(handler.player));
    }
    /** Fabric has no event for placing blocks. mayInteract already covers the vanilla rules. */
    static boolean closed(ServerLevel level,BlockPos pos,ServerPlayer caster){return false;}
    static boolean denied(ServerLevel level,BlockPos pos,BlockState state,ServerPlayer caster){
        return !PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level,caster,pos,state,null);
    }
    static void send(ServerPlayer p,TenRings.Cast msg){
        var buf=PacketByteBufs.create();msg.encode(buf);ServerPlayNetworking.send(p,id("cast"),buf);
    }
}
