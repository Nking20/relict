package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.april.AprilContent;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.historical.CraftmineGear;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.NetherReactorBlock;
import com.foam.relict.history.utility.HistoricalUtilities;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.potato.PotatoAppearance;
import com.foam.relict.potato.PotatoMobs;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.registry.ModItems;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_tutorial_test")
@PrefixGameTestTemplate(false)
public final class TutorialRuinsGameTest {
    private TutorialRuinsGameTest() {}

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void forestStash(GameTestHelper test) {
        checkRuin(test, "tree_stash", "surface", 1);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void riverRuins(GameTestHelper test) {
        checkRuin(test, "swamp_ruins", "surface", 1);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void cellar(GameTestHelper test) {
        checkRuin(test, "trapdoor_cellar", "buried", 1);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void wreck(GameTestHelper test) {
        checkRuin(test, "underwater_wreck", "water", 3);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void miningShelter(GameTestHelper test) {
        checkRuin(test, "mining_shelter", "surface", 1);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void hillShrine(GameTestHelper test) {
        checkRuin(test, "hill_shrine", "buried", 1);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void roadsideCache(GameTestHelper test) {
        checkRuin(test, "roadside_cache", "surface", 1);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void incompleteReactor(GameTestHelper test) {
        checkRuin(test, "ruined_reactor", "surface", 0);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void incompleteDesertAltar(GameTestHelper test) {
        checkRuin(test, "desert_altar", "surface", 0);
    }

    @GameTest(template = "survival_update", timeoutTicks = 180)
    public static void potatoResidentsResistWastelandWater(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var generator = old.getChunkSource().getGenerator();
        var sampler = old.getChunkSource().randomState().sampler();
        BlockPos wet = null;
        for (int x = -3192; x <= 3208 && wet == null; x += 160) {
            for (int z = -3192; z <= 3208; z += 160) {
                if (!generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(200),
                        QuartPos.fromBlock(z), sampler).is(id("potato_wasteland"))) continue;
                var position = new BlockPos(x, 200, z);
                if (old.getBiome(position).is(id("potato_wasteland"))) {
                    wet = position;
                    break;
                }
            }
        }
        test.assertTrue(wet != null, "The test has real Wasteland water coordinates");
        for (var at : BlockPos.betweenClosed(wet.offset(-1, 0, -1), wet.offset(1, 1, 1))) {
            old.setBlock(at, Blocks.WATER.defaultBlockState(), 2);
        }
        var fish = PotatoAdventure.TOXIFIN.get().create(old);
        var whale = PotatoAdventure.PLAGUEWHALE.get().create(old);
        var potatoCow = ModEntities.OLD_COW.get().create(old);
        PotatoAppearance.mark(potatoCow);
        var cow = ModEntities.OLD_COW.get().create(old);
        Vec3 center = Vec3.atBottomCenterOf(wet);
        for (var animal : List.of(fish, whale, potatoCow, cow)) {
            animal.setPos(center);
            animal.baseTick();
            test.assertTrue(animal.isInWater(), "The test mob is actually touching water: " + animal.getType());
            PotatoMobs.wastelandWetness(new EntityTickEvent.Post(animal));
        }
        test.assertTrue(!fish.hasEffect(MobEffects.POISON) && !whale.hasEffect(MobEffects.POISON)
                && !potatoCow.hasEffect(MobEffects.POISON), "Native and marked potato mobs resist this water");
        test.assertTrue(cow.hasEffect(MobEffects.POISON), "A visiting cow still gets Wasteland poison");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void wandBurstUsesLargerRadius(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var point = Vec3.atCenterOf(test.absolutePos(new BlockPos(5, 3, 5)));
        player.setPos(point);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CraftmineGear.WIND_WAND.get()));
        CraftmineGear.WIND_WAND.get().use(level, player, InteractionHand.MAIN_HAND);
        var wandCharge = level.getEntitiesOfClass(WindCharge.class, player.getBoundingBox().inflate(4),
                charge -> charge.getOwner() == player).stream().findFirst().orElseThrow();
        test.assertTrue(wandCharge.getPersistentData().getBoolean(CraftmineGear.WAND_WIND_CHARGE),
                "The normal wand use marks its projectile");

        var radii = new ArrayList<Float>();
        Consumer<ExplosionEvent.Start> listener = event -> {
            if (event.getLevel() == level) {
                radii.add(event.getExplosion().radius());
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            var vanilla = new BurstProbe(level);
            vanilla.burst(point);
            var boosted = new BurstProbe(level);
            boosted.load(wandCharge.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            boosted.burst(point);
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
            wandCharge.discard();
        }
        test.assertTrue(radii.equals(List.of(1.2F, 2.0F)), "Only the wand charge grows, including after saving and loading");
        test.succeed();
    }

    private static final class BurstProbe extends WindCharge {
        BurstProbe(ServerLevel level) { super(EntityType.WIND_CHARGE, level); }
        void burst(Vec3 position) { explode(position); }
    }

    @GameTest(template = "survival_update")
    public static void heatReachesThreeBlocks(GameTestHelper test) {
        var level = test.getLevel();
        var origin = test.absolutePos(new BlockPos(5, 3, 5));
        var atThree = origin.east(3);
        var atFour = origin.east(4);
        level.setBlock(atThree, Blocks.ICE.defaultBlockState(), 2);
        level.setBlock(atFour, Blocks.ICE.defaultBlockState(), 2);
        level.setBlock(origin, HistoricalUtilities.HEAT_BLOCK.get().defaultBlockState(), 3);
        test.runAfterDelay(12, () -> {
            test.assertTrue(level.getBlockState(atThree).is(Blocks.WATER), "Ordinary ice melts three steps away");
            test.assertTrue(level.getBlockState(atFour).is(Blocks.ICE), "Ice at four steps stays outside the heating range");
            test.succeed();
        });
    }

    @GameTest(template = "survival_update", timeoutTicks = 120)
    public static void obsidianBoatStaysMountedAndStepsHalfSlab(GameTestHelper test) {
        var level = test.getLevel();
        var floor = test.absolutePos(new BlockPos(5, 3, 5));
        for (var at : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(3, 0, 2))) {
            level.setBlock(at, Blocks.STONE.defaultBlockState(), 2);
            for (int depth = 1; depth <= 3; depth++) {
                level.setBlock(at.above(depth), Blocks.WATER.defaultBlockState(), 2);
            }
        }
        var step = floor.east(2).above();
        level.setBlock(step, Blocks.STONE_SLAB.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true), 2);
        var boat = AprilContent.OBSIDIAN_BOAT.get().create(level);
        boat.setPos(Vec3.atBottomCenterOf(floor.above()));
        var rider = test.makeMockPlayer(GameType.CREATIVE);
        test.assertTrue(rider.startRiding(boat), "An obsidian boat can be boarded after sinking");
        for (int tick = 0; tick < 65; tick++) boat.tick();
        test.assertTrue(rider.getVehicle() == boat && boat.getY() == floor.getY() + 1, "The submerged timer does not eject the rider");
        boat.move(MoverType.SELF, new Vec3(1.8, -0.05, 0));
        test.assertTrue(boat.getY() >= step.getY() + .49 && boat.getX() > step.getX(),
                "Normal collision movement climbs a half slab on the bottom");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void classicChickensTakeNoFallDamage(GameTestHelper test) {
        var level = test.getLevel();
        for (var type : List.of(ModEntities.OLD_CHICKEN.get(), AprilContent.DIAMOND_CHICKEN.get())) {
            var chicken = type.create(level);
            test.assertTrue(type.is(EntityTypeTags.FALL_DAMAGE_IMMUNE), "Relict chicken has the vanilla fall immunity tag");
            float health = chicken.getHealth();
            test.assertTrue(!chicken.causeFallDamage(30, 1, level.damageSources().fall())
                    && chicken.getHealth() == health, "A 30-block landing leaves the chicken unharmed");
        }
        var cow = ModEntities.OLD_COW.get().create(level);
        test.assertTrue(cow.causeFallDamage(7, 1, level.damageSources().fall())
                && cow.getHealth() < cow.getMaxHealth(), "Other classic animals still take their normal fall damage");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void oldWorldAnimalGroups(GameTestHelper test) {
        var biomes = test.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var oldPlains = biomes.get(id("old_plains")).getMobSettings();
        test.assertTrue(oldPlains.getCreatureProbability() == .15F, "Plain chunks use the increased spawn chance");
        for (var type : List.of(ModEntities.OLD_CHICKEN.get(), ModEntities.OLD_COW.get(), ModEntities.OLD_SHEEP.get(), ModEntities.OLD_PIG.get())) {
            test.assertTrue(oldPlains.getMobs(MobCategory.CREATURE).unwrap().stream()
                    .anyMatch(spawn -> spawn.type == type && spawn.minCount == 2 && spawn.maxCount == 3),
                    "The classic animal spawns in groups of two to three");
        }
        test.assertTrue(biomes.get(id("old_snowy_plains")).getMobSettings().getCreatureProbability() < oldPlains.getCreatureProbability(),
                "Snowy terrain remains quieter than the plains");
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 120)
    public static void stoneScatterUsesSupportedGround(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var origin = new BlockPos(-8, 201, -8);
        for (var floor : BlockPos.betweenClosed(origin.offset(-2, -1, -2), origin.offset(2, -1, 2))) {
            old.setBlock(floor, ModBlocks.GRASS_BLOCK.get().defaultBlockState(), 2);
            old.setBlock(floor.above(), Blocks.AIR.defaultBlockState(), 2);
        }
        Heightmap.primeHeightmaps(old.getChunkAt(origin), EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG));
        var feature = old.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("old_stone_scatter"));
        test.assertTrue(feature.place(old, old.getChunkSource().getGenerator(), RandomSource.create(93), origin),
                "The configured feature places a scatter on suitable Old World ground");
        int count = 0;
        for (var at : BlockPos.betweenClosed(origin.offset(-2, -1, -2), origin.offset(2, 0, 2))) {
            if (old.getBlockState(at).is(ModBlocks.COBBLESTONE.get()) || old.getBlockState(at).is(ModBlocks.MOSSY_COBBLESTONE.get())) {
                count++;
                if (at.getY() == origin.getY()) {
                    test.assertTrue(old.getBlockState(at.below()).is(ModBlocks.GRASS_BLOCK.get()), "A raised stone has ground support");
                }
            }
        }
        test.assertTrue(count >= 2 && count <= 4, "A scatter stays within its small placement budget: " + count);
        test.succeed();
    }

    public static void hillsideWatchroom(GameTestHelper test) {
        checkRuin(test, "hillside_spawner_room", "buried", 2);
    }

    public static void snowRoute(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var registry = old.registryAccess();
        var structures = registry.registryOrThrow(Registries.STRUCTURE);
        var sets = registry.registryOrThrow(Registries.STRUCTURE_SET);
        var watchroomType = structures.get(id("hillside_spawner_room"));
        var mineType = structures.get(id("tutorial_mining_shelter"));
        var watchroomPlacement = (RandomSpreadStructurePlacement) sets.get(id("tutorial_buried_ruins")).placement();
        var minePlacement = (RandomSpreadStructurePlacement) sets.get(id("tutorial_surface_ruins")).placement();
        var serialization = StructurePieceSerializationContext.fromLevel(old);
        var mines = new ArrayList<StructureStart>(1);
        var watchroom = findStart(old, watchroomType, watchroomPlacement, new ChunkPos(0, 0), 24, start -> {
            var piece = start.createTag(serialization, start.getChunkPos()).getList("Children", Tag.TAG_COMPOUND).getCompound(0);
            if (!piece.contains("TrailMarker", Tag.TAG_LONG)) return false;
            var candidate = findStart(old, mineType, minePlacement, start.getChunkPos(), 4, ignored -> true);
            if (!candidate.isValid()) return false;
            mines.add(candidate);
            return true;
        });
        test.assertTrue(watchroom.isValid() && !mines.isEmpty(), "Snow watchroom has an actual eligible mining shelter within map reach");
        var mine = mines.getFirst();
        for (var start : List.of(watchroom, mine)) {
            var pos = start.getChunkPos();
            var chunk = old.getChunk(pos.x, pos.z);
            chunk.setStartForStructure(start.getStructure(), start);
            old.onStructureStartsAvailable(chunk);
        }

        var saved = watchroom.createTag(serialization, watchroom.getChunkPos());
        var restored = StructureStart.loadStaticStart(serialization, saved, old.getSeed());
        test.assertTrue(restored != null && restored.isValid(), "The watchroom reloads with its route marker");
        placePieces(old, restored);
        var piece = saved.getList("Children", Tag.TAG_COMPOUND).getCompound(0);
        var origin = BlockPos.of(piece.getLong("Origin"));
        var rotation = Rotation.valueOf(piece.getString("Rotation"));
        var door = origin.offset(StructureTemplate.transform(new BlockPos(4, 1, 0), Mirror.NONE, rotation, BlockPos.ZERO));
        var marker = BlockPos.of(piece.getLong("TrailMarker"));
        var facing = Direction.from2DDataValue(piece.getInt("TrailDirection"));
        test.assertTrue(facing == rotation.rotate(Direction.SOUTH) && marker.distManhattan(door) <= 9,
                "The saved marker faces the actual rotated door from nearby");
        boolean marked = false;
        for (int dy = -2; dy <= 4; dy++) {
            var post = old.getBlockState(marker.above(dy + 1));
            var tip = old.getBlockState(marker.relative(facing).above(dy + 1));
            marked |= post.is(ClassicExpansion.SPRUCE_LOG.get()) && tip.is(ClassicExpansion.SPRUCE_LOG.get())
                    && post.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y
                    && tip.getValue(RotatedPillarBlock.AXIS) == facing.getAxis();
        }
        test.assertTrue(marked, "The reloaded structure places the directional spruce marker on the snow surface at "
                + marker + " facing " + facing + " (surface height "
                + old.getHeight(Heightmap.Types.WORLD_SURFACE, marker.getX(), marker.getZ()) + ")");

        var supplies = chestWithLoot(old, watchroom, "exploration_watchroom_supplies");
        var route = chestWithLoot(old, watchroom, "exploration_watchroom_route");
        test.assertTrue(supplies != null && route != null, "The two watchroom chests serve different purposes");
        var packed = chestContents(supplies);
        test.assertTrue(packed.stream().anyMatch(item -> item.is(ModItems.BREAD.get()))
                && packed.stream().anyMatch(item -> item.is(Items.TORCH)), "The supply chest always provides food and light");
        var map = withStructureLookup(old, () -> chestContents(route)).stream().filter(item -> item.is(Items.FILLED_MAP))
                .findFirst().orElse(ItemStack.EMPTY);
        test.assertTrue(!map.isEmpty() && Component.translatable("item.relict.snow_route_map").equals(map.get(DataComponents.ITEM_NAME)),
                "The route chest produces a named explorer map for the discovered shelter");
        var decorations = map.get(DataComponents.MAP_DECORATIONS);
        test.assertTrue(decorations != null && decorations.decorations().values().stream().anyMatch(entry ->
                        entry.type().is(MapDecorationTypes.RED_X)
                                && new ChunkPos(BlockPos.containing(entry.x(), 0, entry.z())).equals(mine.getChunkPos())),
                "The red X is on the known mining shelter, not the watchroom");

        placePieces(old, mine);
        var shaftType = structures.get(id("old_mineshaft"));
        var placement = (RandomSpreadStructurePlacement) sets.get(id("old_mineshafts")).placement();
        var shaft = findStart(old, shaftType, placement, mine.getChunkPos(), 15, start -> true);
        test.assertTrue(shaft.isValid(), "A real mineshaft fits within the map search");
        installStart(old, shaft);
        var mineChest = chestWithLoot(old, mine, "exploration_mining_shelter");
        test.assertTrue(mineChest != null, "Mining shelter treasure");
        var contents = withStructureLookup(old, () -> chestContents(mineChest));
        test.assertTrue(contents.stream().anyMatch(item ->
                        item.is(ModItems.IRON_PICKAXE.get()) && item.getDamageValue() < item.getMaxDamage()),
                "Reaching the shelter yields a usable Relict iron pickaxe");
        checkShaftMap(test, contents, shaft);

        var fallbackContext = new LootParams.Builder(test.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(test.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        var routeTable = old.getServer().reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, id("chests/exploration_watchroom_route")));
        var alternate = findStart(old, shaftType, placement, new ChunkPos(500, 500), 32, start -> true);
        test.assertTrue(alternate.isValid(), "Remote mineshaft fixture");
        installStart(old, alternate);
        var alternateContext = new LootParams.Builder(old)
                .withParameter(LootContextParams.ORIGIN, alternate.getChunkPos().getMiddleBlockPosition(70).getCenter())
                .create(LootContextParamSets.CHEST);
        checkShaftMap(test, withStructureLookup(old, () -> routeTable.getRandomItems(alternateContext, 1L)), alternate);
        var fallback = withStructureLookup(old, () -> routeTable.getRandomItems(fallbackContext, 1L));
        test.assertTrue(fallback.stream().anyMatch(item -> item.is(Items.MAP) && !item.has(DataComponents.ITEM_NAME)
                        && item.has(DataComponents.LORE))
                        && fallback.stream().noneMatch(item -> item.is(Items.FILLED_MAP)),
                "Where there is no eligible target, the empty map has a hint but no false marker");
        test.succeed();
    }

    private static void installStart(ServerLevel old, StructureStart start) {
        var pos = start.getChunkPos();
        var chunk = old.getChunk(pos.x, pos.z);
        chunk.setStartForStructure(start.getStructure(), start);
        old.onStructureStartsAvailable(chunk);
    }

    private static void checkShaftMap(GameTestHelper test, List<ItemStack> contents, StructureStart shaft) {
        test.assertTrue(contents.stream().anyMatch(item -> item.is(Items.FILLED_MAP)
                && Component.translatable("item.relict.mineshaft_route_map").equals(item.get(DataComponents.ITEM_NAME))
                && item.has(DataComponents.MAP_DECORATIONS)
                && item.get(DataComponents.MAP_DECORATIONS).decorations().values().stream().anyMatch(entry ->
                entry.type().is(MapDecorationTypes.RED_X)
                        && new ChunkPos(BlockPos.containing(entry.x(), 0, entry.z())).equals(shaft.getChunkPos()))),
                "The red X targets the actual underground mineshaft");
    }

    private static ChestBlockEntity chestWithLoot(ServerLevel level, StructureStart structure, String table) {
        var box = structure.getBoundingBox();
        var id = id("chests/" + table);
        for (var at : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (level.getBlockEntity(at) instanceof ChestBlockEntity chest
                    && chest.getLootTable() != null && chest.getLootTable().location().equals(id)) return chest;
        }
        return null;
    }

    private static List<ItemStack> chestContents(ChestBlockEntity chest) {
        var items = new ArrayList<ItemStack>();
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            var item = chest.getItem(slot);
            if (!item.isEmpty()) items.add(item);
        }
        return items;
    }

    private static <T> T withStructureLookup(ServerLevel old, Supplier<T> check) {
        var data = old.getServer().getWorldData();
        var options = data.worldGenOptions();
        if (options.generateStructures()) return check.get();
        // GameTest disables native structure maps. Enable lookup only while the route loot is evaluated.
        try {
            var field = PrimaryLevelData.class.getDeclaredField("worldOptions");
            field.setAccessible(true);
            field.set(data, options.withStructures(true));
            try {
                return check.get();
            } finally {
                field.set(data, options);
            }
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not enable structure lookup in the GameTest fixture", failure);
        }
    }

    private static void checkRuin(GameTestHelper test, String name, String pool, int chestCount) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var registry = old.registryAccess();
        String structureName = name.equals("hillside_spawner_room") ? name : "tutorial_" + name;
        var structure = registry.registryOrThrow(Registries.STRUCTURE).getHolder(id(structureName)).orElseThrow();
        var set = registry.registryOrThrow(Registries.STRUCTURE_SET).get(id("tutorial_" + pool + "_ruins"));
        var placement = (RandomSpreadStructurePlacement) set.placement();
        var generator = old.getChunkSource().getGenerator();

        var start = findStart(old, structure.value(), placement);
        test.assertTrue(start.isValid(), "The placement grid has a valid site for " + name);
        var origin = start.getChunkPos();
        var chunk = old.getChunk(origin.x, origin.z);
        // GameTest worlds disable natural structure decoration. Install the native start for /locate.
        chunk.setStartForStructure(structure.value(), start);
        old.onStructureStartsAvailable(chunk);
        var found = generator.findNearestMapStructure(old, HolderSet.direct(structure),
                origin.getMiddleBlockPosition(64), 1, false);
        test.assertTrue(found != null && new ChunkPos(found.getFirst()).equals(origin), "Vanilla locate finds the ruin start");

        var serialization = StructurePieceSerializationContext.fromLevel(old);
        var restored = StructureStart.loadStaticStart(serialization, start.createTag(serialization, origin), old.getSeed());
        test.assertTrue(restored != null && restored.isValid(), "The structure piece reloads from its saved start");
        placePieces(old, restored);
        var box = start.getBoundingBox();
        int chests = 0;
        int wobblySpawners = 0;
        int inactiveCores = 0;
        int ritualTorches = 0;
        for (var at : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var state = old.getBlockState(at);
            if (state.is(HistoricalContent.REACTOR.get()) && state.getValue(NetherReactorBlock.PHASE) == 0) inactiveCores++;
            if (state.is(Blocks.REDSTONE_TORCH)) ritualTorches++;
            if (old.getBlockEntity(at) instanceof com.foam.relict.expansion.ClassicSpawnerBlock.Entity spawner
                    && spawner.saveWithoutMetadata(registry).getCompound("SpawnData")
                    .getCompound("entity").getString("id").equals("relict:human")) wobblySpawners++;
            if (old.getBlockEntity(at) instanceof ChestBlockEntity chest) {
                var data = chest.saveWithoutMetadata(registry);
                test.assertTrue(chest.getLootTable() != null && chest.getLootTable().location().getPath().startsWith("chests/exploration_")
                                && data.getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND).isEmpty(),
                        "The template sets a loot table with no prefilled items");
                boolean routeChest = chest.getLootTable().location().equals(id("chests/exploration_watchroom_route"));
                var items = chestContents(chest);
                test.assertTrue(chest.getLootTable() == null && (routeChest
                        ? items.stream().anyMatch(item -> item.is(Items.MAP) || item.is(Items.FILLED_MAP))
                                && items.stream().anyMatch(item -> item.is(Items.LADDER))
                        : items.size() >= 3), "Opening rolls and distributes the expected contents");
                chests++;
            }
        }
        test.assertTrue(chests == chestCount, "All template chests are placed exactly once across chunk boundaries");
        if (name.equals("hillside_spawner_room")) {
            test.assertTrue(wobblySpawners == 1, "The hillside room has one Wobbly Steve spawner");
        }
        if (name.equals("ruined_reactor")) {
            test.assertTrue(inactiveCores == 1, "A reactor ruin places its dormant core");
        }
        if (name.equals("desert_altar")) {
            test.assertTrue(structure.value().biomes().size() == 1 && structure.value().biomes().get(0).is(id("old_desert"))
                    && ritualTorches == 2, "The incomplete two-torch altar is exclusive to the Old Desert");
        }
        if (pool.equals("water")) {
            test.assertTrue(box.maxY() < generator.getSeaLevel() - 1, "The wreck stays below the waterline");
        }
        test.succeed();
    }

    private static void placePieces(ServerLevel old, StructureStart start) {
        var box = start.getBoundingBox();
        var generator = old.getChunkSource().getGenerator();
        for (int x = box.maxX() >> 4; x >= box.minX() >> 4; x--) {
            for (int z = box.maxZ() >> 4; z >= box.minZ() >> 4; z--) {
                var part = new ChunkPos(x, z);
                old.getChunk(x, z);
                var clip = new BoundingBox(part.getMinBlockX(), old.getMinBuildHeight(), part.getMinBlockZ(),
                        part.getMaxBlockX(), old.getMaxBuildHeight() - 1, part.getMaxBlockZ());
                start.placeInChunk(old, old.structureManager(), generator, RandomSource.create(old.getSeed()), clip, part);
            }
        }
    }

    private static StructureStart findStart(ServerLevel old, Structure structure, RandomSpreadStructurePlacement placement) {
        return findStart(old, structure, placement, new ChunkPos(0, 0), 24, ignored -> true);
    }

    private static StructureStart findStart(ServerLevel old, Structure structure, RandomSpreadStructurePlacement placement,
                                            ChunkPos center, int maxRadius, Predicate<StructureStart> suitable) {
        var source = old.getChunkSource();
        var generator = source.getGenerator();
        for (int radius = 0; radius <= maxRadius; radius++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                    var candidate = placement.getPotentialStructureChunk(old.getSeed(),
                            center.x + x * placement.spacing(), center.z + z * placement.spacing());
                    if (!placement.isStructureChunk(source.getGeneratorState(), candidate.x, candidate.z)) continue;
                    var start = structure.generate(old.registryAccess(), generator, generator.getBiomeSource(), source.randomState(),
                            old.getStructureManager(), old.getSeed(), candidate, 0, old, structure.biomes()::contains);
                    if (start.isValid() && suitable.test(start)) return start;
                }
            }
        }
        return StructureStart.INVALID_START;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, path);
    }
}
