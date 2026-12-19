package dev.mibson.ultiminer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Calcula quais blocos entram na quebra. Usado no servidor (quebra de verdade)
 * e no cliente (preview com o contorno).
 */
public final class ShapeFinder {
    private ShapeFinder() {}

    public record Request(Mode mode, Direction face, int width, int height, int length,
                          Mode.Shape shape, Mode.Filter filter,
                          int maxBlocks, int maxRange, boolean requireCorrectTool) {}

    /** Retorna as posições extras (sem incluir a origem), da mais próxima para a mais distante. */
    public static List<BlockPos> find(Level level, Player player, BlockPos origin, BlockState originState, Request r) {
        if (originState.isAir() || r.maxBlocks() <= 0) {
            return List.of();
        }
        List<BlockPos> raw = switch (r.mode()) {
            case SAME_TYPE -> sameType(level, player, origin, originState.getBlock(), r);
            case AREA_3X3 -> box(player, origin, r.face(), 3, 3, 1, false);
            case TUNNEL_1X2 -> tunnel1x2(player, origin, r);
            case STAIRS -> stairs(player, 1, 3, r.maxRange());
            case CUSTOM_AREA -> switch (r.shape()) {
                case BOX -> box(player, origin, r.face(), r.width(), r.height(), r.length(), false);
                case TUNNEL -> box(player, origin, r.face(), r.width(), r.height(), r.length(), true);
                case STAIRS -> stairs(player, r.width(), Math.max(2, r.height()), r.length());
                case LINE -> line(origin, r.face(), r.length());
            };
        };
        if (r.mode() == Mode.SAME_TYPE) return raw;

        boolean sameOnly = r.mode() == Mode.CUSTOM_AREA && r.filter() == Mode.Filter.SAME_TYPE;
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : raw) {
            if (p.equals(origin)) continue;
            BlockState st = level.getBlockState(p);
            if (sameOnly && !sameGroup(st.getBlock(), originState.getBlock())) continue;
            if (!canBreak(level, player, p, st, r, true)) continue;
            out.add(p);
            if (out.size() >= r.maxBlocks()) break;
        }
        return out;
    }

    // ---------------------------------------------------------------- grupos

    /**
     * Dois blocos contam como "mesmo tipo" se forem iguais ou se forem o mesmo minério
     * em versão de pedra e de deepslate (ex.: iron_ore e deepslate_iron_ore).
     */
    public static boolean sameGroup(Block a, Block b) {
        if (a == b) return true;
        return groupKey(a).equals(groupKey(b));
    }

    private static String groupKey(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        String path = id.getPath();
        if (path.endsWith("_ore") && path.startsWith("deepslate_")) {
            path = path.substring("deepslate_".length());
        }
        return id.getNamespace() + ":" + path;
    }

    // ---------------------------------------------------------------- formas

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
                        if (!sameGroup(st.getBlock(), block)) continue;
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

    /**
     * Caixa de largura x altura x profundidade, de frente para o lado quebrado.
     * Com {@code fromFeet}, a base fica no nível dos pés do jogador (túnel para andar).
     */
    private static List<BlockPos> box(Player player, BlockPos origin, Direction face,
                                      int width, int height, int depth, boolean fromFeet) {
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
        if (up == Direction.UP) {
            int feetY = player.blockPosition().getY();
            if (fromFeet) {
                uMin = feetY - origin.getY();
                uMax = uMin + height - 1;
            } else {
                // Não cava abaixo dos pés do jogador quando ele está de frente para uma parede.
                int shift = Math.max(0, feetY - (origin.getY() + uMin));
                uMin += shift;
                uMax += shift;
            }
        }
        List<BlockPos> out = new ArrayList<>();
        for (int d = 0; d < depth; d++) {
            for (int u = uMin; u <= uMax; u++) {
                for (int s = rMin; s <= rMax; s++) {
                    out.add(origin.relative(forward, d).relative(right, s).relative(up, u).immutable());
                }
            }
        }
        out.sort(Comparator.comparingDouble(p -> p.distSqr(origin)));
        return out;
    }

    private static List<BlockPos> tunnel1x2(Player player, BlockPos origin, Request r) {
        Direction forward = r.face().getOpposite();
        List<BlockPos> column = new ArrayList<>();
        column.add(origin);
        if (forward.getAxis() != Direction.Axis.Y) {
            int feetY = player.blockPosition().getY();
            column.add(origin.getY() > feetY ? origin.below() : origin.above());
        }
        List<BlockPos> out = new ArrayList<>();
        for (int d = 0; d < r.maxRange(); d++) {
            for (BlockPos base : column) {
                out.add(base.relative(forward, d).immutable());
            }
        }
        return out;
    }

    /**
     * Escada a partir dos pés do jogador, na direção em que ele olha.
     * Olhando para baixo, desce; olhando para cima, sobe.
     * Cada degrau tem {@code headroom} blocos de altura livres para andar.
     */
    private static List<BlockPos> stairs(Player player, int width, int headroom, int length) {
        width = Math.clamp(width, 1, 9);
        headroom = Math.clamp(headroom, 2, 9);
        length = Math.clamp(length, 1, 64);
        Direction forward = player.getDirection();
        Direction right = forward.getClockWise();
        boolean down = player.getXRot() >= 0;
        BlockPos feet = player.blockPosition();
        int rMin = -(width - 1) / 2;
        int rMax = width / 2;
        Set<BlockPos> out = new LinkedHashSet<>();
        for (int i = 0; i < length; i++) {
            int baseY = down ? feet.getY() - 1 - i : feet.getY() + 1 + i;
            BlockPos step = feet.relative(forward, i + 1);
            for (int s = rMin; s <= rMax; s++) {
                for (int h = 0; h < headroom; h++) {
                    out.add(new BlockPos(step.getX(), baseY + h, step.getZ()).relative(right, s));
                }
            }
        }
        return new ArrayList<>(out);
    }

    private static List<BlockPos> line(BlockPos origin, Direction face, int length) {
        Direction forward = face.getOpposite();
        List<BlockPos> out = new ArrayList<>();
        for (int d = 0; d < Math.clamp(length, 1, 64); d++) {
            out.add(origin.relative(forward, d).immutable());
        }
        return out;
    }

    // ---------------------------------------------------------------- regras

    /** Container (baú, barril, fornalha...) com algum item dentro. */
    public static boolean isFilledContainer(BlockEntity be) {
        return be instanceof Container c && !c.isEmpty();
    }

    public static boolean canBreak(Level level, Player player, BlockPos pos, BlockState st, Request r, boolean areaMode) {
        if (st.isAir()) return false;
        if (st.getBlock() instanceof LiquidBlock) return false; // água/lava
        float hardness = st.getDestroySpeed(level, pos);
        if (hardness < 0) return false; // bedrock, barreira etc.
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null) {
            if (be instanceof SpawnerBlockEntity) return false;
            if (be instanceof Container) {
                // Baús/barris com itens só quebram em grupo se o jogador estiver agachado.
                if (ServerConfig.containersNeedSneak && isFilledContainer(be) && !player.isShiftKeyDown()) return false;
            } else if (areaMode) {
                return false; // placas, camas, banners etc. ficam de fora do modo área
            }
        }
        if (r.requireCorrectTool() && !player.isCreative()
                && st.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(st)) {
            return false;
        }
        return true;
    }
}
