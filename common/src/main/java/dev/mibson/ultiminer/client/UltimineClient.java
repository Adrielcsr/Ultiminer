package dev.mibson.ultiminer.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mibson.ultiminer.Harvester;
import dev.mibson.ultiminer.Mode;
import dev.mibson.ultiminer.ShapeFinder;
import dev.mibson.ultiminer.StatePayload;
import dev.mibson.ultiminer.Ultiminer;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Lógica do cliente, igual para Fabric e NeoForge. */
public final class UltimineClient {
    /** Como cada loader manda o pacote para o servidor. */
    public interface Sender {
        boolean serverHasMod();
        void send(StatePayload payload);
    }

    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Ultiminer.id("main"));
    public static final KeyMapping KEY = new KeyMapping("key.ultiminer.activate",
            InputConstants.KEY_GRAVE, CATEGORY);
    public static final KeyMapping MANAGER_KEY = new KeyMapping("key.ultiminer.manager",
            InputConstants.KEY_BACKSLASH, CATEGORY);

    /** Abre o gerenciador (cada versão do jogo abre telas de um jeito). */
    public static Runnable openManager = () -> {};

    // Estado mostrado no HUD
    public static boolean hudActive = false;
    public static boolean hudNoServer = false;
    public static int hudCount = 0;
    public static boolean hudHarvest = false;

    private static StatePayload lastSent = null;
    private static boolean toggled = false;

    private UltimineClient() {}

    public static boolean isActive() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        return ClientConfig.activation == ClientConfig.Activation.TOGGLE ? toggled : KEY.isDown();
    }

    public static void tick(Sender sender) {
        Minecraft mc = Minecraft.getInstance();
        while (MANAGER_KEY.consumeClick()) {
            if (mc.player != null) openManager.run();
        }
        boolean pressed = false;
        while (KEY.consumeClick()) pressed = true;
        if (pressed && ClientConfig.activation == ClientConfig.Activation.TOGGLE) toggled = !toggled;
        if (ClientConfig.activation == ClientConfig.Activation.HOLD) toggled = false;

        if (mc.player == null || mc.level == null) {
            lastSent = null;
            toggled = false;
            hudActive = false;
            return;
        }
        boolean active = isActive();
        Direction face = Direction.UP;
        BlockPos target = null;
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            face = bhr.getDirection();
            target = bhr.getBlockPos();
        }
        Mode mode = ClientConfig.lastMode;
        StatePayload state = new StatePayload(active, mode.ordinal(), face.get3DDataValue(),
                ClientConfig.areaWidth, ClientConfig.areaHeight, ClientConfig.areaDepth,
                ClientConfig.customShape.ordinal(), ClientConfig.customFilter.ordinal());

        boolean hasServer = sender.serverHasMod();
        if (hasServer && !Objects.equals(state, lastSent)) {
            sender.send(state);
            lastSent = state;
        }

        hudActive = active;
        hudNoServer = !hasServer;
        hudCount = 0;
        hudHarvest = false;
        if (!active || !hasServer) {
            if (active && ClientConfig.infoStyle == ClientConfig.InfoStyle.ACTION_BAR) {
                mc.player.sendOverlayMessage(Component.translatable("ultiminer.no_server"));
            }
            return;
        }

        if (target != null) {
            BlockState st = mc.level.getBlockState(target);
            if (Harvester.isCrop(st)) {
                // Plantação: mostra o que o botão direito vai colher
                hudHarvest = true;
                List<BlockPos> crops = Harvester.findMature(mc.level, target, ClientConfig.previewLimit, 16);
                hudCount = crops.size();
                if (ClientConfig.showPreview && !crops.isEmpty()) {
                    drawPreview(mc, crops.get(0), crops.subList(1, crops.size()), target);
                }
            } else if (!st.isAir()) {
                ShapeFinder.Request req = new ShapeFinder.Request(mode, face,
                        ClientConfig.areaWidth, ClientConfig.areaHeight, ClientConfig.areaDepth,
                        ClientConfig.customShape, ClientConfig.customFilter,
                        ClientConfig.previewLimit, 16, true);
                List<BlockPos> list = ShapeFinder.find(mc.level, mc.player, target, st, req);
                hudCount = list.size() + 1;
                if (ClientConfig.showPreview) {
                    drawPreview(mc, target, list, target);
                }
            }
        }
        if (ClientConfig.infoStyle == ClientConfig.InfoStyle.ACTION_BAR) {
            mc.player.sendOverlayMessage(Component.translatable("ultiminer.overlay",
                    Component.translatable(hudHarvest ? "ultiminer.mode.harvest" : mode.translationKey), hudCount));
        }
    }

    /** Uma aresta entre dois cantos inteiros (coordenadas de canto de bloco). */
    private record Edge(int x1, int y1, int z1, int x2, int y2, int z2) {}

    private static final int[][] AXES = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};

    /**
     * Desenha só o contorno externo do grupo: arestas onde a superfície "dobra"
     * (cantos convexos e côncavos). Arestas entre blocos vizinhos no mesmo plano somem.
     */
    private static void drawPreview(Minecraft mc, BlockPos first, List<BlockPos> list, BlockPos origin) {
        Set<BlockPos> set = new HashSet<>(list.size() + 1);
        set.add(first);
        set.addAll(list);

        Set<Edge> edges = new HashSet<>();
        for (BlockPos p : set) {
            for (int axis = 0; axis < 3; axis++) {
                int[] e = AXES[axis];
                int[] a = AXES[(axis + 1) % 3];
                int[] b = AXES[(axis + 2) % 3];
                for (int sa = -1; sa <= 1; sa += 2) {
                    for (int sb = -1; sb <= 1; sb += 2) {
                        boolean na = set.contains(p.offset(a[0] * sa, a[1] * sa, a[2] * sa));
                        boolean nb = set.contains(p.offset(b[0] * sb, b[1] * sb, b[2] * sb));
                        boolean nab = set.contains(p.offset(a[0] * sa + b[0] * sb,
                                a[1] * sa + b[1] * sb, a[2] * sa + b[2] * sb));
                        boolean convex = !na && !nb;
                        boolean concave = na && nb && !nab;
                        if (!convex && !concave) continue;
                        int ca = sa > 0 ? 1 : 0;
                        int cb = sb > 0 ? 1 : 0;
                        int x = p.getX() + a[0] * ca + b[0] * cb;
                        int y = p.getY() + a[1] * ca + b[1] * cb;
                        int z = p.getZ() + a[2] * ca + b[2] * cb;
                        edges.add(new Edge(x, y, z, x + e[0], y + e[1], z + e[2]));
                    }
                }
            }
        }

        float time = animTime(mc);
        double cx = origin.getX() + 0.5, cy = origin.getY() + 0.5, cz = origin.getZ() + 0.5;
        boolean animated = ClientConfig.outlineStyle != ClientConfig.OutlineStyle.STATIC;
        float pulse = animated ? 0.8f + 0.2f * (float) Math.sin(time * 0.25) : 1f;
        float width = ClientConfig.outlineWidth;

        try (var ignored = mc.collectPerTickGizmos()) {
            if (ClientConfig.outlineFill && ClientConfig.fillOpacity > 0) {
                drawFaces(set, cx, cy, cz, time, pulse);
            }
            for (Edge ed : edges) {
                Vec3 from = new Vec3(ed.x1(), ed.y1(), ed.z1());
                Vec3 to = new Vec3(ed.x2(), ed.y2(), ed.z2());
                double mx = (ed.x1() + ed.x2()) * 0.5 - cx;
                double my = (ed.y1() + ed.y2()) * 0.5 - cy;
                double mz = (ed.z1() + ed.z2()) * 0.5 - cz;
                double dist = Math.sqrt(mx * mx + my * my + mz * mz);
                int color = Colors.outline(ClientConfig.outlineStyle,
                        ClientConfig.outlineColor, ClientConfig.outlineColorAlt, dist, time);
                if (ClientConfig.outlineGlow) {
                    Gizmos.line(from, to, Colors.withAlpha(color, 0.22f * pulse), width * 3f);
                }
                Gizmos.line(from, to, Colors.withAlpha(color, pulse), width);
            }
        }
    }

    private static final double FACE = 0.004;

    /** Preenche só as faces externas do grupo, com a cor do contorno translúcida. */
    private static void drawFaces(Set<BlockPos> set, double cx, double cy, double cz, float time, float pulse) {
        float alpha = ClientConfig.fillOpacity / 100f * pulse;
        for (BlockPos p : set) {
            double dist = Math.sqrt(p.distToCenterSqr(cx, cy, cz));
            int color = Colors.withAlpha(Colors.outline(ClientConfig.outlineStyle,
                    ClientConfig.outlineColor, ClientConfig.outlineColorAlt, dist, time), alpha);
            GizmoStyle fill = GizmoStyle.fill(color);
            double x = p.getX(), y = p.getY(), z = p.getZ();
            for (Direction d : Direction.values()) {
                if (set.contains(p.relative(d))) continue;
                AABB box = switch (d) {
                    case DOWN -> new AABB(x, y - FACE, z, x + 1, y, z + 1);
                    case UP -> new AABB(x, y + 1, z, x + 1, y + 1 + FACE, z + 1);
                    case NORTH -> new AABB(x, y, z - FACE, x + 1, y + 1, z);
                    case SOUTH -> new AABB(x, y, z + 1, x + 1, y + 1, z + 1 + FACE);
                    case WEST -> new AABB(x - FACE, y, z, x, y + 1, z + 1);
                    case EAST -> new AABB(x + 1, y, z, x + 1 + FACE, y + 1, z + 1);
                };
                Gizmos.cuboid(box, fill);
            }
        }
    }

    /** Tempo da animação em ticks, já com a velocidade configurada. */
    public static float animTime(Minecraft mc) {
        long t = mc.level != null ? mc.level.getGameTime() : System.currentTimeMillis() / 50L;
        return (t % 200000L) * ClientConfig.animationSpeed / 100f;
    }

    /** Scroll do mouse com o Ultiminer ativo troca o modo. Retorna true se consumiu o scroll. */
    public static boolean onScroll(double delta) {
        if (!isActive() || delta == 0) return false;
        ClientConfig.lastMode = ClientConfig.lastMode.next(delta > 0 ? -1 : 1);
        ClientConfig.save();
        return true;
    }
}
