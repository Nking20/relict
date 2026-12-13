package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class OldWorldCommands {
    private static final int SEARCH_RADIUS = 8192;
    private static final long SEARCH_RADIUS_SQUARED = (long) SEARCH_RADIUS * SEARCH_RADIUS;
    private static final Set<ServerLevel> ACTIVE = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();
    private static final SimpleCommandExceptionType WRONG_DIMENSION = new SimpleCommandExceptionType(
            Component.translatable("command.relict.locate.monolith.dimension"));
    private static final SimpleCommandExceptionType DISABLED = new SimpleCommandExceptionType(
            Component.translatable("command.relict.locate.monolith.disabled"));
    private static final SimpleCommandExceptionType NOT_FOUND = new SimpleCommandExceptionType(
            Component.translatable("command.relict.locate.monolith.not_found", SEARCH_RADIUS));
    private static final SimpleCommandExceptionType BUSY = new SimpleCommandExceptionType(
            Component.translatable("command.relict.locate.monolith.busy"));

    private OldWorldCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("locate").then(Commands.literal("structure")
                .then(Commands.literal("relict:monolith").requires(source -> source.hasPermission(2))
                        .executes(context -> locateMonolith(context.getSource())))));
    }

    private static int locateMonolith(CommandSourceStack source) throws CommandSyntaxException {
        var level = source.getLevel();
        if (!level.dimension().equals(OldWorldKeys.OLD_WORLD)) throw WRONG_DIMENSION.create();
        if (!(level.getChunkSource().getGenerator() instanceof OldWorldChunkGenerator generator)
                || !generator.monolithsEnabled()) throw DISABLED.create();

        if (ACTIVE.contains(level)) throw BUSY.create();
        var origin = BlockPos.containing(source.getPosition());
        var search = new Search(generator.monolithPlanner(), origin, searchCells(origin, generator.farLandsStart()));
        for (var candidate = search.next(true); candidate != null; candidate = search.next(true)) {
            var result = checkCandidate(level, candidate);
            if (result != Observation.MISMATCH) return sendResult(source, candidate, result);
        }
        if (search.exhausted()) throw NOT_FOUND.create();

        // Workers use the same seeded planner as parallel terrain generation. Chunk reads stay on the server thread.
        level.getChunkSource().getGeneratorState().ensureStructuresGenerated();
        ACTIVE.add(level);
        source.sendSuccess(() -> Component.translatable("command.relict.locate.monolith.pending"), false);
        planNext(source, search);
        return 1;
    }

    private static List<SearchCell> searchCells(BlockPos origin, int farLandsStart) {
        int x = origin.getX();
        int z = origin.getZ();
        int worldLimit = Level.MAX_LEVEL_SIZE - 1;
        if (Math.abs((long) x) > worldLimit || Math.abs((long) z) > worldLimit) return List.of();

        int size = InfdevMonoliths.CELL_SIZE;
        int centerLimit = farLandsStart > 0 ? Math.min(worldLimit, farLandsStart - 1) : worldLimit;
        if (Math.abs((long) x) - SEARCH_RADIUS > centerLimit || Math.abs((long) z) - SEARCH_RADIUS > centerLimit) return List.of();
        int minCellX = Math.floorDiv(Math.max(x - SEARCH_RADIUS, -centerLimit), size);
        int maxCellX = Math.floorDiv(Math.min(x + SEARCH_RADIUS, centerLimit), size);
        int minCellZ = Math.floorDiv(Math.max(z - SEARCH_RADIUS, -centerLimit), size);
        int maxCellZ = Math.floorDiv(Math.min(z + SEARCH_RADIUS, centerLimit), size);
        int margin = InfdevMonoliths.CELL_MARGIN;
        var cells = new ArrayList<SearchCell>();
        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            int startX = cellX * size;
            long dx = x - Mth.clamp(x, startX + margin, startX + size - 1 - margin);
            for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                int startZ = cellZ * size;
                long dz = z - Mth.clamp(z, startZ + margin, startZ + size - 1 - margin);
                long lowerBound = dx * dx + dz * dz;
                if (lowerBound <= SEARCH_RADIUS_SQUARED) cells.add(new SearchCell(startX, startZ, lowerBound));
            }
        }
        cells.sort(Comparator.comparingLong(SearchCell::lowerBound));
        return cells;
    }

    private static void planNext(CommandSourceStack source, Search search) {
        var level = source.getLevel();
        CompletableFuture.supplyAsync(() -> search.next(false), Util.backgroundExecutor())
                .whenComplete((candidate, error) -> source.getServer().execute(() -> {
                    if (error != null) {
                        ACTIVE.remove(level);
                        LOGGER.error("Monolith search failed", error);
                        source.sendFailure(Component.translatable("command.relict.locate.monolith.failed"));
                        return;
                    }
                    if (source.getEntity() instanceof ServerPlayer player
                            && source.getServer().getPlayerList().getPlayer(player.getUUID()) != player) {
                        ACTIVE.remove(level);
                        return;
                    }
                    if (candidate == null) {
                        ACTIVE.remove(level);
                        source.sendFailure(Component.translatable("command.relict.locate.monolith.not_found", SEARCH_RADIUS));
                        return;
                    }
                    var result = checkCandidate(level, candidate);
                    if (result == Observation.MISMATCH) {
                        planNext(source, search);
                    } else {
                        ACTIVE.remove(level);
                        sendResult(source, candidate, result);
                    }
                }));
    }

    private static Observation checkCandidate(ServerLevel level, Candidate candidate) {
        var center = candidate.field().primary();
        return level.getWorldBorder().isWithinBounds(center.x() + 0.5, center.z() + 0.5)
                ? observe(level, candidate.field()) : Observation.MISMATCH;
    }

    private static int sendResult(CommandSourceStack source, Candidate candidate, Observation observation) {
        var level = source.getLevel();
        var best = candidate.field().primary();
        int y = InfdevMonoliths.TOP + 5;
        boolean crossDimension = source.getEntity() != null && source.getEntity().level() != level;
        String teleport = (crossDimension ? "/execute in " + level.dimension().location() + " run tp @s " : "/tp @s ")
                + best.x() + " " + y + " " + best.z();
        var coordinates = ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.coordinates", best.x(), y, best.z()))
                .withStyle(style -> style.withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, teleport))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("chat.coordinates.tooltip"))));
        int distance = (int) Math.sqrt(candidate.distanceSquared());
        var feedback = Component.translatable("commands.locate.structure.success", "relict:monolith", coordinates, distance);
        if (observation == Observation.PREDICTED) {
            feedback.append(Component.translatable("command.relict.locate.monolith.predicted").withStyle(ChatFormatting.YELLOW));
        }
        source.sendSuccess(() -> feedback, false);
        return distance;
    }

    static Observation observe(ServerLevel level, InfdevMonoliths.Field field) {
        boolean predicted = false;
        for (var pillar : field.pillars()) {
            var chunk = level.getChunkSource().getChunkNow(pillar.x() >> 4, pillar.z() >> 4);
            if (chunk == null) {
                predicted = true;
                continue;
            }
            var top = new BlockPos(pillar.x(), InfdevMonoliths.TOP, pillar.z());
            var cap = chunk.getBlockState(top);
            if (!(cap.is(ModBlocks.GRASS_BLOCK.get()) || cap.is(ModBlocks.DIRT.get()))
                    || !chunk.getBlockState(top.below(4)).is(ModBlocks.STONE.get())
                    || !chunk.getBlockState(top.atY(0)).is(Blocks.BEDROCK)
                    || !chunk.getFluidState(top.atY(10)).is(FluidTags.WATER)) {
                return Observation.MISMATCH;
            }
        }
        return predicted ? Observation.PREDICTED : Observation.MATCH;
    }

    enum Observation { PREDICTED, MATCH, MISMATCH }

    private record SearchCell(int x, int z, long lowerBound) {}

    private record Candidate(InfdevMonoliths.Field field, long distanceSquared) {}

    private static final class Search {
        private final InfdevMonoliths planner;
        private final BlockPos origin;
        private final List<SearchCell> cells;
        private final PriorityQueue<Candidate> candidates = new PriorityQueue<>(Comparator.comparingLong(Candidate::distanceSquared));
        private int nextCell;

        private Search(InfdevMonoliths planner, BlockPos origin, List<SearchCell> cells) {
            this.planner = planner;
            this.origin = origin;
            this.cells = cells;
        }

        private Candidate next(boolean cachedOnly) {
            while (nextCell < cells.size()) {
                var cell = cells.get(nextCell);
                var nearest = candidates.peek();
                if (nearest != null && cell.lowerBound() > nearest.distanceSquared()) break;
                InfdevMonoliths.Field field;
                if (cachedOnly) {
                    var cached = planner.cached(cell.x(), cell.z());
                    if (cached == null) return null;
                    field = cached.orElse(null);
                } else {
                    field = planner.at(cell.x(), cell.z());
                }
                nextCell++;
                if (field == null) continue;
                long dx = (long) field.primary().x() - origin.getX();
                long dz = (long) field.primary().z() - origin.getZ();
                long distanceSquared = dx * dx + dz * dz;
                if (distanceSquared <= SEARCH_RADIUS_SQUARED) candidates.add(new Candidate(field, distanceSquared));
            }
            return candidates.poll();
        }

        private boolean exhausted() {
            return nextCell == cells.size() && candidates.isEmpty();
        }
    }
}
