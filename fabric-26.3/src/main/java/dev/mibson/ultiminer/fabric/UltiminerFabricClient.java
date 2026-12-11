package dev.mibson.ultiminer.fabric;

import dev.mibson.ultiminer.StatePayload;
import dev.mibson.ultiminer.Ultiminer;
import dev.mibson.ultiminer.client.ClientConfig;
import dev.mibson.ultiminer.client.HudRenderer;
import dev.mibson.ultiminer.client.UltimineClient;
import dev.mibson.ultiminer.version.ManagerScreenImpl;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;

public final class UltiminerFabricClient implements ClientModInitializer {
    private static final UltimineClient.Sender SENDER = new UltimineClient.Sender() {
        @Override
        public boolean serverHasMod() {
            return ClientPlayNetworking.canSend(StatePayload.TYPE);
        }

        @Override
        public void send(StatePayload payload) {
            ClientPlayNetworking.send(payload);
        }
    };

    @Override
    public void onInitializeClient() {
        ClientConfig.load(FabricLoader.getInstance().getConfigDir());
        KeyMappingHelper.registerKeyMapping(UltimineClient.KEY);
        KeyMappingHelper.registerKeyMapping(UltimineClient.MANAGER_KEY);
        UltimineClient.openManager = ManagerScreenImpl::open;
        ClientTickEvents.END_CLIENT_TICK.register(mc -> UltimineClient.tick(SENDER));
        HudElementRegistry.addLast(Ultiminer.id("hud"), (g, delta) -> HudRenderer.render(g));
    }
}
