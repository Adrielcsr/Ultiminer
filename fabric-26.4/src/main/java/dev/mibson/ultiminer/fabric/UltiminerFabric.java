package dev.mibson.ultiminer.fabric;

import dev.mibson.ultiminer.ServerConfig;
import dev.mibson.ultiminer.StatePayload;
import dev.mibson.ultiminer.UltimineServer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

public final class UltiminerFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(StatePayload.TYPE, StatePayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTING.register(server ->
                ServerConfig.load(FabricLoader.getInstance().getConfigDir()));

        ServerPlayNetworking.registerGlobalReceiver(StatePayload.TYPE, (payload, ctx) ->
                UltimineServer.onState(ctx.player(), payload));

        // Baú/barril com itens: com o Ultiminer ativo, só quebra agachado
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !(player instanceof ServerPlayer sp && UltimineServer.shouldBlockBreak(sp, pos)));

        // Botão direito numa plantação com o Ultiminer ativo: colhe e replanta
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            return UltimineServer.onUseBlock(sp, hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        });

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer sp) {
                UltimineServer.onBreak(sp, pos, state);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(UltimineServer::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> UltimineServer.onLeave(handler.player));
    }
}
