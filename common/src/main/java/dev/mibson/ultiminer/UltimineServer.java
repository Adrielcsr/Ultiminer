package dev.mibson.ultiminer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lógica do servidor, igual para Fabric e NeoForge. */
public final class UltimineServer {
    private static final Map<UUID, StatePayload> STATES = new ConcurrentHashMap<>();
    private static final List<Job> JOBS = new ArrayList<>();
    private static boolean breaking = false;

    private record Job(UUID player, ServerLevel level, BlockPos origin, BlockState originState) {}

    private UltimineServer() {}

    public static void onState(ServerPlayer player, StatePayload p) {
        int max = ServerConfig.maxAreaSize;
        STATES.put(player.getUUID(), new StatePayload(p.active(),
                Mode.byId(p.mode()).ordinal(),
                Math.floorMod(p.face(), 6),
                ServerConfig.clamp(p.width(), 1, max),
                ServerConfig.clamp(p.height(), 1, max),
                ServerConfig.clamp(p.length(), 1, ServerConfig.maxRange),
                Mode.Shape.byId(p.shape()).ordinal(),
                Mode.Filter.byId(p.filter()).ordinal()));
    }

    public static boolean isActive(ServerPlayer player) {
        StatePayload s = STATES.get(player.getUUID());
        return s != null && s.active();
    }

    /**
     * Com o Ultiminer ativo, baú/barril com itens só quebra se o jogador estiver agachado.
     * Retorna true se a quebra deve ser cancelada.
     */
    public static boolean shouldBlockBreak(ServerPlayer player, BlockPos pos) {
        if (breaking || !ServerConfig.containersNeedSneak || !isActive(player)) return false;
        if (player.isShiftKeyDown()) return false;
        if (ShapeFinder.isFilledContainer(player.level().getBlockEntity(pos))) {
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("ultiminer.container_sneak"));
            return true;
        }
        return false;
    }

    /** Botão direito numa plantação com o Ultiminer ativo. Retorna true se colheu algo. */
    public static boolean onUseBlock(ServerPlayer player, BlockPos pos) {
        if (!ServerConfig.harvestEnabled || !isActive(player) || player.isSpectator()) return false;
        ServerLevel level = player.level();
        if (!Harvester.isCrop(level.getBlockState(pos))) return false;
        return Harvester.harvest(player, level, pos) > 0;
    }

    public static void onLeave(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    /** Chamado quando o jogador quebra um bloco (antes ou logo depois da quebra). */
    public static void onBreak(ServerPlayer player, BlockPos pos, BlockState state) {
        if (breaking) return; // quebras feitas pelo próprio mod
        StatePayload s = STATES.get(player.getUUID());
        if (s == null || !s.active()) return;
        if (player.isSpectator() || state.isAir()) return;
        synchronized (JOBS) {
            JOBS.add(new Job(player.getUUID(), player.level(), pos.immutable(), state));
        }
    }

    /** Roda no fim de cada tick do servidor, quando o bloco original já foi quebrado. */
    public static void tick(MinecraftServer server) {
        List<Job> jobs;
        synchronized (JOBS) {
            if (JOBS.isEmpty()) return;
            jobs = new ArrayList<>(JOBS);
            JOBS.clear();
        }
        for (Job job : jobs) {
            ServerPlayer player = server.getPlayerList().getPlayer(job.player());
            if (player == null || player.level() != job.level()) continue;
            StatePayload s = STATES.get(job.player());
            if (s == null || !s.active()) continue;
            // Se outro mod/proteção cancelou a quebra original, não faz nada.
            if (job.level().getBlockState(job.origin()) == job.originState()) continue;
            run(player, job, s);
        }
    }

    private static void run(ServerPlayer player, Job job, StatePayload s) {
        ServerLevel level = job.level();
        ShapeFinder.Request req = new ShapeFinder.Request(Mode.byId(s.mode()), Direction.from3DDataValue(s.face()),
                s.width(), s.height(), s.length(), Mode.Shape.byId(s.shape()), Mode.Filter.byId(s.filter()),
                ServerConfig.maxBlocks, ServerConfig.maxRange, ServerConfig.requireCorrectTool);
        List<BlockPos> targets = ShapeFinder.find(level, player, job.origin(), job.originState(), req);
        if (targets.isEmpty()) return;

        AABB area = new AABB(job.origin());
        for (BlockPos p : targets) area = area.minmax(new AABB(p));
        area = area.inflate(1.5);
        Set<Integer> before = new HashSet<>();
        if (ServerConfig.gatherDrops) {
            for (Entity e : level.getEntitiesOfClass(ItemEntity.class, area)) before.add(e.getId());
            for (Entity e : level.getEntitiesOfClass(ExperienceOrb.class, area)) before.add(e.getId());
        }

        int broken = 0;
        breaking = true;
        try {
            for (BlockPos p : targets) {
                if (!canContinue(player)) break;
                BlockState st = level.getBlockState(p);
                if (!ShapeFinder.canBreak(level, player, p, st, req, req.mode() != Mode.SAME_TYPE)) continue;
                if (req.mode() == Mode.SAME_TYPE && !ShapeFinder.sameGroup(st.getBlock(), job.originState().getBlock())) continue;
                if (player.gameMode.destroyBlock(p)) {
                    broken++;
                    if (!player.isCreative() && ServerConfig.exhaustionPerBlock > 0) {
                        player.causeFoodExhaustion(ServerConfig.exhaustionPerBlock);
                    }
                }
            }
        } finally {
            breaking = false;
        }

        if (broken > 0 && ServerConfig.gatherDrops) {
            Vec3 c = Vec3.atCenterOf(job.origin());
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, area)) {
                if (before.contains(e.getId())) continue;
                e.teleportTo(c.x, c.y, c.z);
                e.setDeltaMovement(Vec3.ZERO);
            }
            for (ExperienceOrb e : level.getEntitiesOfClass(ExperienceOrb.class, area)) {
                if (before.contains(e.getId())) continue;
                e.teleportTo(c.x, c.y, c.z);
                e.setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    private static boolean canContinue(ServerPlayer player) {
        if (player.isCreative()) return true;
        if (ServerConfig.stopWhenHungry && player.getFoodData().getFoodLevel() <= 0) return false;
        if (ServerConfig.protectTool) {
            ItemStack tool = player.getMainHandItem();
            if (tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= 1) return false;
        }
        return true;
    }
}
