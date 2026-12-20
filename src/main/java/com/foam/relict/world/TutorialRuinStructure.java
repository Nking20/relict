package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalStructures;
import com.foam.relict.history.HousePopulation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class TutorialRuinStructure extends Structure {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "tutorial_ruin");
    private static final ResourceLocation MINING_SHELTER =
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "exploration/mining_shelter");
    private static final ResourceLocation HILLSIDE_WATCHROOM =
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "exploration/hillside_spawner_room");
    private static final ResourceLocation SNOWY_PLAINS =
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_snowy_plains");
    private static final MapCodec<TutorialRuinStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            ResourceLocation.CODEC.fieldOf("template").forGetter(ruin -> ruin.templateId),
            StringRepresentable.fromEnum(Site::values).fieldOf("site").forGetter(ruin -> ruin.site),
            Codec.intRange(0, 64).optionalFieldOf("foundation_layer", 0).forGetter(ruin -> ruin.foundationLayer),
            Hillside.CODEC.optionalFieldOf("hillside").forGetter(ruin -> ruin.hillside)
    ).apply(instance, TutorialRuinStructure::new));
    private static final StructureType<TutorialRuinStructure> TYPE = () -> CODEC;
    private static final StructurePieceType PIECE = (context, tag) -> new RuinPiece(context.structureTemplateManager(), tag);
    private static final int[] SHORE_PROBE_DISTANCES = { 7, 16, 28 };

    private final ResourceLocation templateId;
    private final Site site;
    private final int foundationLayer;
    private final Optional<Hillside> hillside;

    private TutorialRuinStructure(StructureSettings settings, ResourceLocation templateId, Site site, int foundationLayer,
                                  Optional<Hillside> hillside) {
        super(settings);
        this.templateId = templateId;
        this.site = site;
        this.foundationLayer = foundationLayer;
        this.hillside = hillside;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.STRUCTURE_TYPE, ID, () -> TYPE);
        event.register(Registries.STRUCTURE_PIECE, ID, () -> PIECE);
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof OldWorldChunkGenerator generator)) return Optional.empty();

        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int sea = generator.getSeaLevel();
        if (!context.validBiome().test(context.biomeSource().getNoiseBiome(
                QuartPos.fromBlock(x), QuartPos.fromBlock(sea), QuartPos.fromBlock(z), context.randomState().sampler()))) {
            return Optional.empty();
        }

        var loaded = context.structureTemplateManager().get(templateId);
        if (loaded.isEmpty()) return Optional.empty();
        var template = loaded.get();
        if (template.getSize().getY() <= foundationLayer) return Optional.empty();

        var rotation = Rotation.getRandom(context.random());
        int directions = hillside.isPresent() ? 4 : 1;
        for (int attempt = 0; attempt < directions; attempt++) {
            var chosen = rotation.getRotated(Rotation.values()[attempt]);
            var position = findOrigin(context, generator, template, chosen, x, z, sea);
            if (position.isPresent()) {
                var origin = position.get();
                var locate = new BlockPos(x, origin.getY() + foundationLayer + 1, z);
                var marker = templateId.equals(HILLSIDE_WATCHROOM)
                        ? hillside.flatMap(slope -> findSnowTrailMarker(context, origin, chosen, slope, sea))
                        : Optional.<TrailMarker>empty();
                return Optional.of(new GenerationStub(locate, pieces ->
                        pieces.addPiece(new RuinPiece(templateId, template, origin, chosen, marker))));
            }
        }
        return Optional.empty();
    }

    private static Optional<TrailMarker> findSnowTrailMarker(GenerationContext context, BlockPos origin,
                                                             Rotation rotation, Hillside hillside, int sea) {
        var door = origin.offset(StructureTemplate.transform(hillside.entrance(), Mirror.NONE, rotation, BlockPos.ZERO));
        var outward = rotation.rotate(hillside.opensToward());
        var toward = outward.getOpposite();
        var cross = toward.getClockWise();
        int[] offsets = {0, -1, 1};
        for (int distance = 6; distance >= 3; distance--) {
            for (int offset : offsets) {
                var column = door.relative(outward, distance).relative(cross, offset);
                var tip = column.relative(toward);
                if (ChunkPos.asLong(column) != ChunkPos.asLong(tip)) continue;
                int top = ground(context, column.getX(), column.getZ());
                if (top <= sea || Math.abs(top - door.getY()) > 2
                        || !context.biomeSource().getNoiseBiome(QuartPos.fromBlock(column.getX()), QuartPos.fromBlock(top),
                                QuartPos.fromBlock(column.getZ()), context.randomState().sampler()).is(SNOWY_PLAINS)) continue;
                int tipTop = ground(context, tip.getX(), tip.getZ());
                if (tipTop <= sea || Math.abs(tipTop - top) > 2) continue;
                return Optional.of(new TrailMarker(column.atY(top), toward));
            }
        }
        return Optional.empty();
    }

    private Optional<BlockPos> findOrigin(GenerationContext context, OldWorldChunkGenerator generator,
                                           StructureTemplate template, Rotation rotation, int x, int z, int sea) {
        var relative = template.getBoundingBox(settings(rotation), BlockPos.ZERO);
        var flatOrigin = new BlockPos(x - relative.getCenter().getX(), 0, z - relative.getCenter().getZ());
        var footprint = relative.moved(flatOrigin.getX(), 0, flatOrigin.getZ());
        if (!clearOfLandmarks(generator, footprint)) return Optional.empty();

        if (hillside.isPresent()) {
            return hillside.get().fit(context, flatOrigin, footprint, rotation, sea, template.getSize().getY());
        }
        if (site == Site.HILLSIDE) return Optional.empty();

        int surface = ground(context, x, z);
        if (!site.accepts(surface, sea, template.getSize().getY())) return Optional.empty();
        int min = surface;
        int max = surface;
        for (int px = footprint.minX(); ; px = Math.min(px + 3, footprint.maxX())) {
            for (int pz = footprint.minZ(); ; pz = Math.min(pz + 3, footprint.maxZ())) {
                var biome = context.biomeSource().getNoiseBiome(QuartPos.fromBlock(px), QuartPos.fromBlock(sea),
                        QuartPos.fromBlock(pz), context.randomState().sampler());
                if (PotatoRegion.contains(biome)) return Optional.empty();
                int height = ground(context, px, pz);
                if (!site.accepts(height, sea, template.getSize().getY())) return Optional.empty();
                min = Math.min(min, height);
                max = Math.max(max, height);
                if (max - min > site.maxRelief) return Optional.empty();
                if (pz == footprint.maxZ()) break;
            }
            if (px == footprint.maxX()) break;
        }
        if (site == Site.RIVERBANK && !hasWaterNearby(context, footprint, sea)) return Optional.empty();

        int ground = site == Site.COASTAL_ISLE ? sea : site == Site.SEABED ? max : min;
        var origin = flatOrigin.atY(ground - 1 - foundationLayer);
        if (origin.getY() <= context.heightAccessor().getMinBuildHeight()
                || origin.getY() + template.getSize().getY() > context.heightAccessor().getMaxBuildHeight()) {
            return Optional.empty();
        }
        return Optional.of(origin);
    }

    private record Hillside(BlockPos entrance, Direction opensToward, List<BlockPos> cover) {
        private static final Codec<Direction> HORIZONTAL = Direction.CODEC.validate(direction ->
                direction.getAxis().isHorizontal() ? DataResult.success(direction)
                        : DataResult.error(() -> "A hillside entrance must open horizontally"));
        private static final Codec<Hillside> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("entrance").forGetter(Hillside::entrance),
                HORIZONTAL.fieldOf("opens_toward").forGetter(Hillside::opensToward),
                BlockPos.CODEC.listOf(1, 12).fieldOf("cover").forGetter(Hillside::cover)
        ).apply(instance, Hillside::new));

        Optional<BlockPos> fit(GenerationContext context, BlockPos flatOrigin, BoundingBox footprint,
                               Rotation rotation, int sea, int height) {
            var doorway = flatOrigin.offset(StructureTemplate.transform(entrance, Mirror.NONE, rotation, BlockPos.ZERO));
            var outside = doorway.relative(rotation.rotate(opensToward));
            int walk = ground(context, outside.getX(), outside.getZ());
            int atDoor = ground(context, doorway.getX(), doorway.getZ());
            if (walk < sea + 1 || atDoor < walk - 1 || atDoor > walk) return Optional.empty();
            for (int distance = 1; distance <= 3; distance++) {
                var approach = outside.relative(rotation.rotate(opensToward), distance);
                int approachY = ground(context, approach.getX(), approach.getZ());
                if (approachY < sea || Math.abs(approachY - walk) > distance) return Optional.empty();
            }
            var origin = flatOrigin.atY(walk - entrance.getY());
            if (origin.getY() <= context.heightAccessor().getMinBuildHeight()
                    || origin.getY() + height > context.heightAccessor().getMaxBuildHeight()) return Optional.empty();
            for (var sample : cover) {
                var point = origin.offset(StructureTemplate.transform(sample, Mirror.NONE, rotation, BlockPos.ZERO));
                if (ground(context, point.getX(), point.getZ()) <= point.getY()) return Optional.empty();
            }
            for (int x = footprint.minX(); ; x = Math.min(x + 4, footprint.maxX())) {
                for (int z = footprint.minZ(); ; z = Math.min(z + 4, footprint.maxZ())) {
                    var biome = context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(sea),
                            QuartPos.fromBlock(z), context.randomState().sampler());
                    if (PotatoRegion.contains(biome)) return Optional.empty();
                    if (z == footprint.maxZ()) break;
                }
                if (x == footprint.maxX()) break;
            }
            return Optional.of(origin);
        }
    }

    static boolean clearOfLandmarks(OldWorldChunkGenerator generator, BoundingBox footprint) {
        var padded = footprint.inflatedBy(12, 0, 12);
        int wall = generator.coordinateWallRadius();
        if (wall > 0 && (padded.intersects(0, -wall, 0, wall) || padded.intersects(-wall, 0, wall, 0))) return false;
        int farLands = generator.farLandsStart();
        if (farLands > 0 && (padded.minX() <= -farLands || padded.maxX() >= farLands
                || padded.minZ() <= -farLands || padded.maxZ() >= farLands)) return false;

        var center = footprint.getCenter();
        var field = generator.monolithField(center.getX(), center.getZ());
        if (field != null) {
            for (var pillar : field.pillars()) {
                if (padded.intersects(pillar.x() - pillar.radiusX(), pillar.z() - pillar.radiusZ(),
                        pillar.x() + pillar.radiusX(), pillar.z() + pillar.radiusZ())) return false;
            }
        }
        if (center.getX() >= 0 && center.getZ() >= 0) {
            var pyramid = HistoricalStructures.pyramidCenter(center.getX() / 1024, center.getZ() / 1024);
            if (padded.intersects(pyramid.getX() - 127, pyramid.getZ() - 127,
                    pyramid.getX() + 127, pyramid.getZ() + 127)) return false;
        }
        return true;
    }

    private static boolean hasWaterNearby(GenerationContext context, BoundingBox footprint, int sea) {
        var center = footprint.getCenter();
        for (int distance : SHORE_PROBE_DISTANCES) {
            if (ground(context, footprint.minX() - distance, center.getZ()) < sea
                    || ground(context, footprint.maxX() + distance, center.getZ()) < sea
                    || ground(context, center.getX(), footprint.minZ() - distance) < sea
                    || ground(context, center.getX(), footprint.maxZ() + distance) < sea) return true;
        }
        return false;
    }

    private static int ground(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true);
    }

    private enum Site implements StringRepresentable {
        WOODS("woods", 3), UPLAND_WONDER("upland_wonder", 3), RIVERBANK("riverbank", 2), CELLAR("cellar", 1), SEABED("seabed", 4), COASTAL_ISLE("coastal_isle", 11), HILLSIDE("hillside", 0);

        private final String id;
        private final int maxRelief;

        Site(String id, int maxRelief) {
            this.id = id;
            this.maxRelief = maxRelief;
        }

        boolean accepts(int ground, int sea, int height) {
            return switch (this) {
                case WOODS -> ground >= sea + 1 && ground <= sea + 45;
                case UPLAND_WONDER -> ground >= sea + 1 && ground <= sea + 55;
                case RIVERBANK -> ground >= sea && ground <= sea + 12;
                case CELLAR -> ground >= sea + 3 && ground <= sea + 32;
                case SEABED -> ground >= 10 && ground + height + 1 <= sea;
                case COASTAL_ISLE -> ground >= sea - 11 && ground <= sea;
                case HILLSIDE -> false;
            };
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    private record TrailMarker(BlockPos position, Direction toward) {
        BoundingBox bounds() {
            return BoundingBox.fromCorners(position.below(2), position.above(5)).encapsulate(position.relative(toward));
        }
    }

    static final class RuinPiece extends StructurePiece {
        private final ResourceLocation templateId;
        private final Optional<StructureTemplate> template;
        private final BlockPos origin;
        private final Rotation rotation;
        private final Optional<TrailMarker> trailMarker;
        private boolean wandererAdded;
        private boolean guardianAdded;
        private static final java.util.Map<String,BlockPos> GUARD_POSITIONS=java.util.Map.of(
                "newgrange",new BlockPos(14,1,13), "petra",new BlockPos(18,2,10),
                "great_zimbabwe",new BlockPos(17,1,14), "nan_madol",new BlockPos(23,13,7));

        RuinPiece(ResourceLocation id, StructureTemplate template, BlockPos origin, Rotation rotation, Optional<TrailMarker> trailMarker) {
            super(PIECE, 0, template.getBoundingBox(settings(rotation), origin));
            this.templateId = id;
            this.template = Optional.of(template);
            this.origin = origin;
            this.rotation = rotation;
            this.trailMarker = trailMarker;
            trailMarker.ifPresent(marker -> boundingBox.encapsulate(marker.bounds()));
        }

        RuinPiece(StructureTemplateManager templates, CompoundTag tag) {
            super(PIECE, tag);
            this.templateId = ResourceLocation.parse(tag.getString("Template"));
            this.template = templates.get(templateId);
            this.origin = BlockPos.of(tag.getLong("Origin"));
            this.rotation = Rotation.valueOf(tag.getString("Rotation"));
            this.trailMarker = tag.contains("TrailMarker", Tag.TAG_LONG)
                    ? Optional.of(new TrailMarker(BlockPos.of(tag.getLong("TrailMarker")),
                            Direction.from2DDataValue(tag.getInt("TrailDirection"))))
                    : Optional.empty();
            this.wandererAdded = tag.getBoolean("WandererAdded");
            this.guardianAdded = tag.getBoolean("GuardianAdded");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putString("Template", templateId.toString());
            tag.putLong("Origin", origin.asLong());
            tag.putString("Rotation", rotation.name());
            trailMarker.ifPresent(marker -> {
                tag.putLong("TrailMarker", marker.position().asLong());
                tag.putInt("TrailDirection", marker.toward().get2DDataValue());
            });
            if (wandererAdded) tag.putBoolean("WandererAdded", true);
            if (guardianAdded) tag.putBoolean("GuardianAdded", true);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            template.ifPresent(layout -> {
                var placement = settings(rotation).setBoundingBox(clip);
                if (!layout.placeInWorld(level, origin, pivot, placement, random, 2)) return;
                var chests = java.util.stream.Stream.concat(layout.filterBlocks(origin, placement, Blocks.CHEST).stream(),
                        layout.filterBlocks(origin, placement, com.foam.relict.restoration.RestorationContent.CHEST.get()).stream()).toList();
                for (var entry : chests) {
                    if (level.getBlockEntity(entry.pos()) instanceof RandomizableContainerBlockEntity chest
                            && chest.getLootTable() != null && chest.getLootTableSeed() == 0L) {
                        chest.setLootTable(chest.getLootTable(), level.getSeed() ^ entry.pos().asLong());
                    }
                }
            });
            trailMarker.filter(marker -> clip.isInside(marker.position())).ifPresent(marker ->
                    LegacyRiverAndForestFeatures.placeSnowTrailMarker(level, marker.position(), marker.toward()));
            if (template.isPresent() && templateId.equals(MINING_SHELTER)) {
                var at = origin.offset(StructureTemplate.transform(new BlockPos(4, 1, 4), Mirror.NONE, rotation, BlockPos.ZERO));
                if (clip.isInside(at)) populateShelter(level, clip, at);
            }
            var guard=GUARD_POSITIONS.get(templateId.getPath());
            if(template.isPresent()&&guard!=null&&templateId.getNamespace().equals(RelictMod.MODID)){
                var at=origin.offset(StructureTemplate.transform(guard,Mirror.NONE,rotation,BlockPos.ZERO));
                if(clip.isInside(at))populateGuardian(level,clip,at);
            }
            if(template.isPresent()&&templateId.getNamespace().equals(RelictMod.MODID)){
                var hidden=switch(templateId.getPath()){
                    case "sphinx"->new BlockPos(10,1,28);
                    case "obelisk"->new BlockPos(4,1,4);
                    default->null;
                };
                if(hidden!=null){
                    var at=origin.offset(StructureTemplate.transform(hidden,Mirror.NONE,rotation,BlockPos.ZERO));
                    if(clip.isInside(at))placeHiddenCache(level,at);
                }
            }
        }

        private void placeHiddenCache(WorldGenLevel level,BlockPos at){
            if(level.getBlockEntity(at)!=null||level.getBlockEntity(at.above())!=null)return;
            level.setBlock(at.above(),Blocks.AIR.defaultBlockState(),2);
            level.setBlock(at,com.foam.relict.restoration.RestorationContent.CHEST.get().defaultBlockState().rotate(rotation),2);
            if(level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity chest){
                chest.setLootTable(net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE,
                        ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,templateId.getPath().equals("sphinx")?"chests/historic_landmark":"chests/statue_cache")),
                        level.getSeed()^at.asLong());
            }
        }

        private synchronized void populateGuardian(WorldGenLevel level, BoundingBox clip, BlockPos at) {
            if(!guardianAdded&&HousePopulation.spawn(level,clip,at,at,HousePopulation.Occupant.ANOMALY,
                    level.getSeed()^origin.asLong()))guardianAdded=true;
        }

        private synchronized void populateShelter(WorldGenLevel level, BoundingBox clip, BlockPos at) {
            if (wandererAdded) return;
            long seed = level.getSeed() ^ origin.asLong();
            if (!HousePopulation.choosesWanderer(seed, 25)
                    || HousePopulation.spawn(level, clip, at, at, HousePopulation.Occupant.WANDERER, seed)) {
                wandererAdded = true;
            }
        }
    }
}
