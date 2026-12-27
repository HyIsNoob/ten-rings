package dev.tenrings;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
@Mod(value=TenRings.ID,dist=Dist.CLIENT)
public final class ClientEntry {
    public ClientEntry(IEventBus bus){
        Settings.init();
        bus.addListener((RegisterKeyMappingsEvent e)->e.register(RingsClient.VIEW));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e)->RingsClient.tick());
    }
    static void send(TenRings.Cue msg){ClientPacketDistributor.sendToServer(msg);}
}
