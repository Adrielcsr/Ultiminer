package dev.mibson.ultiminer.neoforge;

import dev.mibson.ultiminer.ServerConfig;
import dev.mibson.ultiminer.StatePayload;
import dev.mibson.ultiminer.Ultiminer;
import dev.mibson.ultiminer.UltimineServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Ultiminer.MOD_ID)
public final class UltiminerNeoForge {
    public UltiminerNeoForge(IEventBus modBus) {
        modBus.addListener(UltiminerNeoForge::registerPayloads);

        NeoForge.EVENT_BUS.addListener((ServerStartingEvent e) -> ServerConfig.load(FMLPaths.CONFIGDIR.get()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> UltimineServer.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((BreakBlockEvent e) -> {
            if (e.isCanceled() || !(e.getPlayer() instanceof ServerPlayer sp)) return;
            // Baú/barril com itens: com o Ultiminer ativo, só quebra agachado
            if (UltimineServer.shouldBlockBreak(sp, e.getPos())) {
                e.setCanceled(true);
                return;
            }
            UltimineServer.onBreak(sp, e.getPos(), e.getState());
        });
        // Botão direito numa plantação com o Ultiminer ativo: colhe e replanta
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer sp)) return;
            if (UltimineServer.onUseBlock(sp, e.getPos())) {
                e.setCanceled(true);
                e.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                UltimineServer.onLeave(sp);
            }
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(StatePayload.TYPE, StatePayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                UltimineServer.onState(sp, payload);
            }
        });
    }
}
