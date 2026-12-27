package dev.tenrings;

import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.serialization.Codec;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

public final class Entry implements net.fabricmc.api.ModInitializer {
    static Identifier id(String name){return Identifier.fromNamespaceAndPath(TenRings.ID,name);}
    static Supplier<GameRule<Boolean>> BREAK_BLOCKS;
    @Override public void onInitialize(){
        var rule=Registry.register(BuiltInRegistries.GAME_RULE,id("break_blocks"),new GameRule<>(GameRuleCategory.MISC,GameRuleType.BOOL,BoolArgumentType.bool(),
                GameRuleTypeVisitor::visitBoolean,Codec.BOOL,b->b?1:0,true,FeatureFlagSet.of()));
        BREAK_BLOCKS=()->rule;
        var rings=Registry.register(BuiltInRegistries.ITEM,id("ten_rings"),new TenRings.RingsItem());
        for(String name:TenRings.NAMES){
            var sound=Registry.register(BuiltInRegistries.SOUND_EVENT,id(name),SoundEvent.createVariableRangeEvent(id(name)));
            TenRings.PHASES.add(()->sound);
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(items->items.accept(rings));
        PayloadTypeRegistry.clientboundPlay().register(TenRings.Cast.TYPE,TenRings.Cast.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(TenRings.Cue.TYPE,TenRings.Cue.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TenRings.Cue.TYPE,(msg,ctx)->TenRings.accept(ctx.player(),msg));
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
        ServerPlayNetworking.send(p,msg);
    }
}
