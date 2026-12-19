package dev.mibson.ultiminer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Colheita em grupo: com o Ultiminer ativo, clicar com o botão direito numa plantação
 * colhe todas as plantas maduras ligadas a ela e replanta usando a semente dos drops.
 */
public final class Harvester {
    private Harvester() {}

    public static boolean isCrop(BlockState st) {
        return st.getBlock() instanceof CropBlock || st.getBlock() instanceof NetherWartBlock;
    }

    public static boolean isMature(BlockState st) {
        if (st.getBlock() instanceof CropBlock crop) return crop.isMaxAge(st);
        if (st.getBlock() instanceof NetherWartBlock) return st.getValue(NetherWartBlock.AGE) >= 3;
        return false;
    }

    /** Plantação "vazia" (idade 0) do mesmo tipo. */
    private static BlockState replantState(BlockState st) {
        if (st.getBlock() instanceof CropBlock crop) return crop.getStateForAge(0);
        if (st.getBlock() instanceof NetherWartBlock) return st.setValue(NetherWartBlock.AGE, 0);
        return st.getBlock().defaultBlockState();
    }

    /**
     * Plantações maduras ligadas à posição clicada. Pula canais de água de 1 bloco
     * (procura vizinhos até 2 blocos de distância na horizontal).
     */
    public static List<BlockPos> findMature(Level level, BlockPos start, int maxBlocks, int maxRange) {
        List<BlockPos> out = new ArrayList<>();
        if (!isCrop(level.getBlockState(start))) return out;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        long rangeSq = (long) maxRange * maxRange;
        while (!queue.isEmpty() && out.size() < maxBlocks) {
            BlockPos cur = queue.poll();
            BlockState cs = level.getBlockState(cur);
            if (isMature(cs)) out.add(cur.immutable());
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (dx == 0 && dz == 0 && dy == 0) continue;
                        BlockPos next = cur.offset(dx, dy, dz);
                        if (next.distSqr(start) > rangeSq || !seen.add(next)) continue;
                        if (isCrop(level.getBlockState(next))) queue.add(next);
                    }
                }
            }
        }
        return out;
    }

    /** Colhe e replanta. Retorna quantas plantas foram colhidas. */
    public static int harvest(ServerPlayer player, ServerLevel level, BlockPos clicked) {
        List<BlockPos> crops = findMature(level, clicked, ServerConfig.harvestMaxBlocks, ServerConfig.maxRange);
        if (crops.isEmpty()) return 0;
        boolean creative = player.isCreative();
        ItemStack tool = player.getMainHandItem();
        int count = 0;
        for (BlockPos pos : crops) {
            BlockState st = level.getBlockState(pos);
            if (!isMature(st)) continue;
            if (!creative && ServerConfig.stopWhenHungry && player.getFoodData().getFoodLevel() <= 0) break;

            List<ItemStack> drops = creative ? new ArrayList<>()
                    : new ArrayList<>(Block.getDrops(st, level, pos, null, player, tool));
            Item seed = st.getBlock().asItem();
            boolean replant = ServerConfig.harvestReplant && (creative || takeSeed(drops, seed) || takeSeed(player.getInventory(), seed));

            // Partículas e som de quebra
            level.levelEvent(2001, pos, Block.getId(st));
            level.setBlock(pos, replant ? replantState(st) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);

            for (ItemStack drop : drops) {
                if (drop.isEmpty()) continue;
                if (ServerConfig.gatherDrops) {
                    Block.popResource(level, clicked, drop);
                } else {
                    Block.popResource(level, pos, drop);
                }
            }
            if (!creative && ServerConfig.exhaustionPerBlock > 0) {
                player.causeFoodExhaustion(ServerConfig.exhaustionPerBlock);
            }
            count++;
        }
        return count;
    }

    private static boolean takeSeed(List<ItemStack> drops, Item seed) {
        for (ItemStack s : drops) {
            if (!s.isEmpty() && s.is(seed)) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static boolean takeSeed(Inventory inv, Item seed) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(seed)) {
                s.shrink(1);
                inv.setChanged();
                return true;
            }
        }
        return false;
    }
}
