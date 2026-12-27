package dev.tenrings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;

public final class ClientEntry implements net.fabricmc.api.ClientModInitializer {
    @Override public void onInitializeClient(){
        Settings.init();
        ClientTickEvents.END_CLIENT_TICK.register(mc->RingsClient.tick());
        KeyBindingHelper.registerKeyBinding(RingsClient.VIEW);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(RingsClient::depth);
        WorldRenderEvents.END.register(RingsClient::render);
        ClientPlayNetworking.registerGlobalReceiver(Entry.id("cast"),(mc,handler,buf,response)->{
            var cast=TenRings.Cast.decode(buf);
            mc.execute(()->RingsClient.receive(cast));
        });
    }
    static void send(TenRings.Cue msg){
        var buf=PacketByteBufs.create();msg.encode(buf);ClientPlayNetworking.send(Entry.id("cue"),buf);
    }
}
