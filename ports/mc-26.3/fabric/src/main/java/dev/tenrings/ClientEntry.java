package dev.tenrings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

public final class ClientEntry implements net.fabricmc.api.ClientModInitializer {
    @Override public void onInitializeClient(){
        Settings.init();
        ClientTickEvents.END_CLIENT_TICK.register(mc->RingsClient.tick());
        KeyMappingHelper.registerKeyMapping(RingsClient.VIEW);
        ClientPlayNetworking.registerGlobalReceiver(TenRings.Cast.TYPE,(msg,ctx)->RingsClient.receive(msg));
    }
    static void send(TenRings.Cue msg){
        ClientPlayNetworking.send(msg);
    }
}
