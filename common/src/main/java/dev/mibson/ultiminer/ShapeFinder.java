package dev.mibson.ultiminer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Calcula quais blocos entram na quebra. Usado no servidor (quebra de verdade)
 * e no cliente (preview com o contorno).
 */
public final class ShapeFinder {
    private ShapeFinder() {}

    public record Request(Mode mode, Direction face, int width, int height, int depth,
                          int maxBlocks, int maxRange, boolean requireCorrectTool) {}

    /** Retorna as posições extras (sem incluir a origem), da mais próxima para a mais distante. */
    public static List<BlockPos> find(Level level, Player player, BlockPos origin, BlockState originState, Request r) {
        if (originState.isAir() || r.maxBlocks() <= 0) {
            return List.of();
        }
        return switch (r.mode()) {
            case SAME_TYPE -> sameType(level, player, origin, originState.getBlock(), r);
            case AREA_3X3 -> box(level, player, origin, r.face(), 3, 3, 1, r);
            case TUNNEL_1X2 -> tunnel(level, player, origin, r);
            case CUSTOM_AREA -> box(level, player, origin, r.face(), r.width(), r.height(), r.depth(), r);
        };
    }

    private static List<BlockPos> sameType(Level level, Player player, BlockPos origin, Block block, Request r) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);
        long rangeSq = (long) r.maxRange() * r.maxRange();
        while (!queue.isEmpty() && out.size() < r.maxBlocks()) {
            BlockPos cur = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos next = cur.offset(dx, dy, dz);
                        if (!seen.add(next)) continue;
                        if (next.distSqr(origin) > rangeSq) continue;
                        BlockState st = level.getBlockState(next);
                        if (st.getBlock() != block) continue;
                        if (!canBreak(level, player, next, st, r, false)) continue;
                        out.add(next.immutable());
                        queue.add(next);
                        if (out.size() >= r.maxBlocks()) return out;
                    }
                }
            }
        }
        return out;
    }

    private static List<BlockPos> box(Level level, Player player, BlockPos origin, Direction face,
                                      int width, int height, int depth, Request r) {
        width = Math.clamp(width, 1, 64);
        height = Math.clamp(height, 1, 64);
        depth = Math.clamp(depth, 1, 64);
        Direction forward = face.getOpposite();
        Direction right;
        Direction up;
        if (face.getAxis() == Direction.Axis.Y) {
            Direction look = player.getDirection();
            right = look.getClockWise();
            up = look;
        } else {
            right = forward.getClockWise();
            up = Direction.UP;
        }
        int rMin = -(width - 1) / 2;
        int rMax = width / 2;
        int uMin = -(height - 1) / 2;
        int uMax = height / 2;
        // Em parede, a área começa no nível do bloco mirado e não fica abaixo dos pés do jogador.
        if (up == Direction.UP) {
            int feetY = player.blockPosition().getY();
            int shift = Math.max(0, feetY - (origin.getY() + uMin));
            uMin += shift;
            uMax += shift;
        }
        List<BlockPos> out = new ArrayList<>();
        for (int d = 0; d < depth; d++) {
            for (int u = uMin; u <= uMax; u++) {
                for (int s = rMin; s <= rMax; s++) {
                    if (d == 0 && u == 0 && s == 0) continue;
                    BlockPos p = origin.relative(forward, d).relative(right, s).relative(up, u);
                    if (p.equals(origin)) continue;
                    BlockState st = level.getBlockState(p);
                    if (!canBreak(level, player, p, st, r, true)) continue;
                    out.add(p.immutable());
                }
            }
        }
        out.sort(Comparator.comparingDouble(p -> p.distSqr(origin)));
        return out.size() > r.maxBlocks() ? new ArrayList<>(out.subList(0, r.maxBlocks())) : out;
    }

    private static List<BlockPos> tunnel(Level level, Player player, BlockPos origin, Request r) {
        Direction forward = r.face().getOpposite();
        List<BlockPos> column = new ArrayList<>();
        column.add(origin);
        if (forward.getAxis() != Direction.Axis.Y) {
            int feetY = player.blockPosition().getY();
            column.add(origin.getY() > feetY ? origin.below() : origin.above());
        }
        List<BlockPos> out = new ArrayList<>();
        for (int d = 0; d < r.maxRange() && out.size() < r.maxBlocks(); d++) {
            for (BlockPos base : column) {
                BlockPos p = base.relative(forward, d);
                if (p.equals(origin)) continue;
                BlockState st = level.getBlockState(p);
                if (!canBreak(level, player, p, st, r, true)) continue;
                out.add(p.immutable());
                if (out.size() >= r.maxBlocks()) break;
            }
        }
        return out;
    }

    public static boolean canBreak(Level level, Player player, BlockPos pos, BlockState st, Request r, boolean areaMode) {
        if (st.isAir()) return false;
        if (st.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) return false; // água/lava
        float hardness = st.getDestroySpeed(level, pos);
        if (hardness < 0) return false; // bedrock, barreira etc.
        if (areaMode && level.getBlockEntity(pos) != null) return false; // não quebra baús/fornalhas em área
        if (r.requireCorrectTool() && !player.isCreative()
                && st.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(st)) {
            return false;
        }
        return true;
    }
}
