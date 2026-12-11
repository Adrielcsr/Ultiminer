package dev.mibson.ultiminer.neoforge;

import dev.mibson.ultiminer.StatePayload;
import dev.mibson.ultiminer.Ultiminer;
import dev.mibson.ultiminer.client.ClientConfig;
import dev.mibson.ultiminer.client.HudRenderer;
import dev.mibson.ultiminer.version.ManagerScreenImpl;
import dev.mibson.ultiminer.client.UltimineClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Ultiminer.MOD_ID, dist = Dist.CLIENT)
public final class UltiminerNeoForgeClient {
    private static final UltimineClient.Sender SENDER = new UltimineClient.Sender() {
        @Override
        public boolean serverHasMod() {
            ClientPacketListener conn = Minecraft.getInstance().getConnection();
            return conn != null && conn.hasChannel(StatePayload.TYPE);
        }

        @Override
        public void send(StatePayload payload) {
            ClientPacketDistributor.sendToServer(payload);
        }
    };

    public UltiminerNeoForgeClient(IEventBus modBus) {
        ClientConfig.load(FMLPaths.CONFIGDIR.get());
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.registerCategory(UltimineClient.CATEGORY);
            e.register(UltimineClient.KEY);
            e.register(UltimineClient.MANAGER_KEY);
        });
        UltimineClient.openManager = ManagerScreenImpl::open;
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiEvent.Post e) -> HudRenderer.render(e.getGuiGraphics()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> UltimineClient.tick(SENDER));
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent e) -> {
            if (UltimineClient.onScroll(e.getScrollDeltaY())) {
                e.setCanceled(true);
            }
        });
    }
}
