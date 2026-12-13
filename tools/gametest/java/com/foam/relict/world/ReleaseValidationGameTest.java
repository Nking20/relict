package com.foam.relict.world;

import com.foam.relict.addition.MiningTnt;
import com.foam.relict.block.ClassicSpongeWater;
import com.foam.relict.historical.RelictExtras;
import com.foam.relict.registry.ModBlocks;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_survival_test")
@PrefixGameTestTemplate(false)
public final class ReleaseValidationGameTest {
    public static void logMonolithSample(net.minecraft.server.level.ServerLevel old) {
        var generator = (OldWorldChunkGenerator) old.getChunkSource().getGenerator();
        InfdevMonoliths.Footprint nearest = null;
        for (int x = -8; x < 8; x++) for (int z = -8; z < 8; z++) {
            var candidate = generator.monolithFootprint(x * 1024, z * 1024);
            if (candidate != null && (nearest == null || distance(candidate) < distance(nearest))) nearest = candidate;
        }
        if (nearest == null) {
            System.out.printf("Relict monolith seed=%d enabled=%s no sample%n", old.getSeed(), generator.monolithsEnabled());
        } else {
            System.out.printf("Relict monolith seed=%d teleport=%d,132,%d%n", old.getSeed(), nearest.x(), nearest.z());
        }
    }

    private static long distance(InfdevMonoliths.Footprint shape) {
        return (long) shape.x() * shape.x() + (long) shape.z() * shape.z();
    }

    @GameTest(template = "survival_update", timeoutTicks = 100)
    public static void classicSpongeAcrossChunks(GameTestHelper test) {
        var level = test.getLevel();
        var anchor = test.absolutePos(new BlockPos(0, 0, 0)).atY(193);
        var center = new BlockPos((anchor.getX() & ~15) + 15, anchor.getY(), anchor.getZ());
        var adjacent = center.east(3);
        level.getChunkAt(adjacent);

        for (int x = -4; x <= 6; x++) {
            level.setBlockAndUpdate(center.offset(x, -1, 0), Blocks.STONE.defaultBlockState());
            if (x <= -1) {
                level.setBlockAndUpdate(center.offset(x, 0, -1), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(center.offset(x, 0, 1), Blocks.STONE.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(center.west(4), Blocks.STONE.defaultBlockState());
        var source = center.west(3);
        var pool = center.west(2);
        var seam = center.east();
        level.setBlockAndUpdate(source, Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(pool, Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(seam, Blocks.WATER.defaultBlockState());
        var lava = center.offset(1, 1, 1);
        level.setBlock(lava, Blocks.LAVA.defaultBlockState(), 2);
        var chestPos = center.offset(0, 0, 1);
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        ((ChestBlockEntity) level.getBlockEntity(chestPos)).setItem(4, new ItemStack(Items.DIAMOND, 7));
        var sponge = RelictExtras.CLASSIC_SPONGE.get().defaultBlockState();
        level.setBlockAndUpdate(center, sponge);
        test.assertTrue(level.isEmptyBlock(pool) && level.isEmptyBlock(seam),
                "Source water disappears inside the cube on both sides of a chunk boundary");
        test.assertTrue(level.getFluidState(source).is(FluidTags.WATER) && level.getFluidState(lava).is(FluidTags.LAVA),
                "Out-of-range water and lava remain");
        test.assertTrue(level.getFluidState(chestPos).isEmpty()
                        && ((ChestBlockEntity) level.getBlockEntity(chestPos)).getItem(4).getCount() == 7,
                "Draining a waterlogged chest preserves contents");
        test.assertTrue(!((BucketItem) Items.WATER_BUCKET).emptyContents(null, level, seam, null, new ItemStack(Items.WATER_BUCKET))
                        && !level.setBlockAndUpdate(seam, Blocks.WATER.defaultBlockState()),
                "A bucket is not emptied and direct liquid placement is rejected");
        level.setBlockAndUpdate(adjacent, sponge);
        test.runAfterDelay(15, () -> {
            test.assertTrue(level.isEmptyBlock(pool), "Flow is suppressed while the first sponge remains");
            level.removeBlock(center, false);
            test.assertTrue(ClassicSpongeWater.blocksWater(level, seam), "Overlap is retained when one sponge is removed");
            test.runAfterDelay(20, () -> {
                test.assertTrue(level.getFluidState(pool).is(FluidTags.WATER) && level.getFluidState(seam).isEmpty(),
                        "Normal flow resumes only in the uncovered area");
                level.removeBlock(adjacent, false);
                test.succeed();
            });
        });
    }

    @GameTest(template = "survival_update", timeoutTicks = 160)
    public static void monolithHasContinuousTerrain(GameTestHelper test) throws Exception {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var generator = (OldWorldChunkGenerator) old.getChunkSource().getGenerator();
        test.assertTrue(generator.monolithsEnabled(), "The test world generator has monoliths enabled");
        var state = old.getChunkSource().randomState();
        var biomes = old.registryAccess().registryOrThrow(Registries.BIOME);
        InfdevMonoliths.Field field = null;
        for (int x = -8; x < 8 && field == null; x++) {
            for (int z = -8; z < 8 && field == null; z++) {
                field = generator.monolithField(x * InfdevMonoliths.CELL_SIZE, z * InfdevMonoliths.CELL_SIZE);
            }
        }
        test.assertTrue(field != null, "A monolith field was found in the sampled seed");
        test.assertTrue(field.pillars().size() >= 3 && field.pillars().size() <= 4, "A field has three or four separate pillars");
        var shape = field.primary();
        var server = old.getServer();
        var messages = new ArrayList<Component>();
        var feedback = new CommandSource() {
            public void sendSystemMessage(Component message) { messages.add(message); }
            public boolean acceptsSuccess() { return true; }
            public boolean acceptsFailure() { return false; }
            public boolean shouldInformAdmins() { return false; }
        };
        var source = server.createCommandSourceStack().withLevel(old).withSource(feedback)
                .withPosition(new Vec3(shape.x() + 7.5, InfdevMonoliths.TOP + 5, shape.z() + 0.5));
        var commands = server.getCommands().getDispatcher();
        var locate = commands.getRoot().getChild("locate");
        var structure = locate.getChild("structure");
        test.assertTrue(locate.getChild("biome") != null && locate.getChild("poi") != null && locate.getChild("monolith") == null
                        && structure.getChild("structure") != null
                        && !structure.getChild("relict:monolith").canUse(source.withPermission(0)),
                "The vanilla locate branches and command permission are preserved");
        var partial = commands.parse("locate structure relict:mono", source);
        var suggestions = commands.getCompletionSuggestions(partial).join();
        test.assertTrue(suggestions.getList().stream().anyMatch(suggestion -> suggestion.getText().equals("relict:monolith")),
                "The Monolith target is suggested under locate structure");
        test.assertTrue(commands.execute("locate structure relict:monolith", source) == 7,
                "The locate entry finds the nearest monolith from the supplied coordinates");
        String position = shape.x() + " " + (InfdevMonoliths.TOP + 5) + " " + shape.z();
        var result = (TranslatableContents) messages.getFirst().getContents();
        var style = ((Component) result.getArgs()[1]).getStyle();
        test.assertTrue(result.getKey().equals("commands.locate.structure.success")
                        && style.getColor().equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(ChatFormatting.GREEN))
                        && style.getClickEvent().equals(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tp @s " + position))
                        && style.getHoverEvent().equals(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("chat.coordinates.tooltip"))),
                "Locate feedback uses the vanilla translation and clickable green teleport coordinates");
        test.assertTrue(messages.getFirst().getSiblings().stream().anyMatch(part ->
                        part.getContents() instanceof TranslatableContents label
                                && label.getKey().equals("command.relict.locate.monolith.predicted")),
                "The unseen field is explicitly reported as predicted");
        commands.execute("locate structure relict:monolith", source.withEntity(test.makeMockPlayer(GameType.CREATIVE)));
        var crossDimension = (TranslatableContents) messages.getLast().getContents();
        var click = ((Component) crossDimension.getArgs()[1]).getStyle().getClickEvent();
        test.assertTrue(click.equals(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND,
                        "/execute in relict:old_world run tp @s " + position)),
                "A player outside the Old World gets a teleport suggestion with the destination dimension");
        int z = shape.z();
        var probes = new LinkedHashSet<ChunkPos>();
        for (int x = (shape.x() >> 4) - 3; x <= (shape.x() >> 4) + 4; x++) {
            for (int cz = (z >> 4) - 3; cz <= (z >> 4) + 4; cz++) probes.add(new ChunkPos(x, cz));
        }
        for (var pillar : field.pillars()) {
            boolean primary = pillar.equals(shape);
            int minimumRadius = primary ? 24 : 16;
            int maximumRadius = primary ? 39 : 25;
            test.assertTrue(pillar.radiusX() >= minimumRadius && pillar.radiusX() <= maximumRadius
                            && pillar.radiusZ() >= minimumRadius && pillar.radiusZ() <= maximumRadius,
                    "Primary and side pillars retain their design widths");
            test.assertTrue(Math.abs(pillar.x()) + pillar.radiusX() + 16 < generator.farLandsStart()
                            && Math.abs(pillar.z()) + pillar.radiusZ() + 16 < generator.farLandsStart(),
                    "The full footprint stays inside the Far Lands clearance");
            test.assertTrue((Math.abs(pillar.x()) > pillar.radiusX() + 8
                                || Math.abs(pillar.z()) > generator.coordinateWallRadius() + pillar.radiusZ())
                            && (Math.abs(pillar.z()) > pillar.radiusZ() + 8
                                || Math.abs(pillar.x()) > generator.coordinateWallRadius() + pillar.radiusX()),
                    "No pillar overlaps the coordinate wall clearance");
            var potato = ((OldWorldBiomeSource) generator.getBiomeSource()).potatoRegion();
            for (int px = pillar.x() - pillar.radiusX(); px <= pillar.x() + pillar.radiusX(); px++) {
                for (int pz = pillar.z() - pillar.radiusZ(); pz <= pillar.z() + pillar.radiusZ(); pz++) {
                    test.assertTrue(potato.sample(px, pz).kind() == null, "Pillar footprint stays outside potato terrain");
                }
            }
            test.assertTrue(field.equals(generator.monolithField(pillar.x(), pillar.z())),
                    "Every pillar resolves to the same field from its own coordinates");
            for (var other : field.pillars()) {
                test.assertTrue(pillar == other || !pillar.tooCloseTo(other), "Pillars retain lowland gaps between their footprints");
            }
            int seam = pillar.x() & ~15;
            for (int x : new int[]{seam - 1, seam}) {
                var chunkPos = new ChunkPos(x >> 4, pillar.z() >> 4);
                probes.add(chunkPos);
                var chunk = new ProtoChunk(chunkPos, UpgradeData.EMPTY, old, biomes, null);
                generator.fillFromNoise(null, state, null, chunk).join();
                generator.buildSurface(null, null, state, chunk);
                test.assertTrue(generator.getBaseHeight(x, pillar.z(), Heightmap.Types.WORLD_SURFACE_WG, old, state) == 128
                                && generator.getBaseColumn(x, pillar.z(), old, state).getBlock(127).is(ModBlocks.GRASS_BLOCK.get())
                                && chunk.getBlockState(new BlockPos(x, 127, pillar.z())).is(ModBlocks.GRASS_BLOCK.get()),
                        "Each grassy cap crosses the chunk border in both height queries and generated terrain");
            }
            var interior = generator.getBaseColumn(pillar.x(), pillar.z(), old, state);
            test.assertTrue(interior.getBlock(0).is(Blocks.BEDROCK) && interior.getBlock(10).is(Blocks.WATER)
                            && interior.getBlock(generator.getSeaLevel() + 2).isAir(),
                    "Each pillar has a bedrock floor and a flooded cavity below the roof");
        }
        var inputs = new ArrayList<Callable<Long>>();
        for (var pos : probes) inputs.add(() -> {
            var chunk = new ProtoChunk(pos, UpgradeData.EMPTY, old, biomes, null);
            generator.fillFromNoise(null, state, null, chunk).join();
            generator.buildSurface(null, null, state, chunk);
            long hash = 0;
            var p = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x++) for (int cz = 0; cz < 16; cz++) for (int y : new int[]{0, 10, 100, 124, 127}) {
                hash = 31 * hash + chunk.getBlockState(p.set(pos.getBlockX(x), y, pos.getBlockZ(cz))).hashCode();
            }
            return hash;
        });
        long start = System.nanoTime();
        try (var pool = Executors.newFixedThreadPool(4)) {
            var first = pool.invokeAll(inputs);
            Collections.reverse(inputs);
            var second = pool.invokeAll(inputs);
            for (int i = 0; i < first.size(); i++) {
                test.assertTrue(first.get(i).get().equals(second.get(first.size() - 1 - i).get()),
                        "Worker order does not change any sampled chunk");
            }
        }
        var edge = generator.getBaseColumn(29_999_984, -29_999_984, old, state);
        test.assertTrue(edge.getBlock(255).isAir(), "Generation queries remain bounded near the world limit");
        org.slf4j.LoggerFactory.getLogger("RelictReleaseValidation").info(
                "Monolith field {} has {} pillars, two passes over {} proto chunks on four workers: {} ms",
                new BlockPos(shape.x(), 132, z), field.pillars().size(), probes.size(), (System.nanoTime() - start) / 1_000_000);
        test.succeed();
    }

    @GameTest(batch = "monolith_locator_validation", template = "survival_update", timeoutTicks = 240)
    public static void monolithLocatorGuardsAndLoadedFootprints(GameTestHelper test) throws Exception {
        var server = test.getLevel().getServer();
        var old = server.getLevel(OldWorldKeys.OLD_WORLD);
        var generator = (OldWorldChunkGenerator) old.getChunkSource().getGenerator();
        var commands = server.getCommands().getDispatcher();
        var source = server.createCommandSourceStack().withSuppressedOutput();
        test.assertTrue(commands.getRoot().getChild("prim") == null
                        && commands.getCompletionSuggestions(commands.parse("pri", source)).join().getList().stream()
                                .noneMatch(suggestion -> suggestion.getText().equals("prim")),
                "The retired root is absent from the command tree and completion");
        assertLocateError(test, commands, source.withLevel(test.getLevel()), "dimension");
        long start = System.nanoTime();
        assertLocateError(test, commands, source.withLevel(old).withPosition(new Vec3(30_000, 132, 30_000)), "not_found");
        long coldEmptyNanos = System.nanoTime() - start;

        var ops = RegistryOps.create(JsonOps.INSTANCE, old.registryAccess());
        var legacy = OldWorldChunkGenerator.CODEC.codec().encodeStart(ops, generator).getOrThrow().getAsJsonObject();
        legacy.remove("monoliths");
        test.assertTrue(!OldWorldChunkGenerator.CODEC.codec().parse(ops, legacy).getOrThrow().monolithsEnabled(),
                "The old save generator configuration keeps monoliths disabled without the field");

        InfdevMonoliths.Field field = null;
        for (int x = -8; x < 8 && field == null; x++) {
            for (int z = -8; z < 8 && field == null; z++) {
                field = generator.monolithField(x * InfdevMonoliths.CELL_SIZE, z * InfdevMonoliths.CELL_SIZE);
            }
        }
        test.assertTrue(field != null, "The fixed seed has a field for the loaded-chunk check");
        for (var pillar : field.pillars()) old.getChunk(pillar.x() >> 4, pillar.z() >> 4);
        test.assertTrue(OldWorldCommands.observe(old, field) == OldWorldCommands.Observation.MATCH,
                "Every loaded pillar center matches its real terrain");
        var primary = field.primary();
        var sample = new BlockPos(primary.x(), InfdevMonoliths.TOP - 4, primary.z());
        var block = old.getBlockState(sample);
        try {
            old.setBlock(sample, Blocks.AIR.defaultBlockState(), 2);
            test.assertTrue(OldWorldCommands.observe(old, field) == OldWorldCommands.Observation.MISMATCH,
                    "A mismatched already-generated pillar is rejected by terrain verification");
        } finally {
            old.setBlock(sample, block, 2);
        }
        System.out.printf("Relict locator no-hit outside Far Lands %.3f ms%n", coldEmptyNanos / 1_000_000.0);
        test.succeed();
    }

    private static void assertLocateError(GameTestHelper test,
            com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> commands,
            net.minecraft.commands.CommandSourceStack source, String error) throws Exception {
        try {
            commands.execute("locate structure relict:monolith", source);
            test.fail("Expected locate error: " + error);
        } catch (CommandSyntaxException exception) {
            test.assertTrue(exception.getRawMessage() instanceof Component message
                            && message.getContents() instanceof TranslatableContents content
                            && content.getKey().equals("command.relict.locate.monolith." + error),
                    "Unexpected locate result: " + exception.getRawMessage().getString());
        }
    }

    @GameTest(template = "survival_update")
    public static void vanillaOverridesKeepOrdinaryMaterials(GameTestHelper test) {
        var level = test.getLevel();
        var manager = level.getRecipeManager();
        for (String name : List.of("chest", "wooden_sword", "wooden_pickaxe", "wooden_axe", "wooden_shovel", "wooden_hoe",
                "stone_sword", "stone_pickaxe", "stone_axe", "stone_shovel", "stone_hoe")) {
            boolean stone = name.startsWith("stone_");
            var vanilla = (ShapedRecipe) manager.byKey(ResourceLocation.withDefaultNamespace(name)).orElseThrow().value();
            String historicalName = name.equals("chest") ? "classic_chest" : name;
            var historical = (ShapedRecipe) manager.byKey(ResourceLocation.fromNamespaceAndPath("relict", historicalName)).orElseThrow().value();
            for (var material : stone ? List.of(Items.COBBLESTONE, Items.COBBLED_DEEPSLATE, Items.BLACKSTONE)
                    : List.of(Items.OAK_PLANKS, Items.CRIMSON_PLANKS, Items.BAMBOO_PLANKS)) {
                var input = recipeInput(vanilla, new ItemStack(material));
                test.assertTrue(vanilla.matches(input, level) && !historical.matches(input, level),
                        "Ordinary materials retain the vanilla output for " + name);
            }
            var ownMaterial = stone ? ModBlocks.COBBLESTONE.get().asItem() : ModBlocks.OAK_PLANKS.get().asItem();
            var ownInput = recipeInput(historical, new ItemStack(ownMaterial));
            test.assertTrue(historical.matches(ownInput, level) && !vanilla.matches(ownInput, level),
                    "Old materials retain exactly the Relict output for " + name);
        }
        var sponge = manager.getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(1, 1, List.of(new ItemStack(Items.SPONGE))), level);
        test.assertTrue(sponge.isPresent() && sponge.get().value().assemble(
                CraftingInput.of(1, 1, List.of(new ItemStack(Items.SPONGE))), level.registryAccess()).is(RelictExtras.CLASSIC_SPONGE.get().asItem()),
                "A dry modern sponge crafts exactly one classic sponge");
        test.succeed();
    }

    private static CraftingInput recipeInput(ShapedRecipe recipe, ItemStack material) {
        var stacks = recipe.getIngredients().stream().map(ingredient -> ingredient.isEmpty() ? ItemStack.EMPTY
                : ingredient.test(new ItemStack(Items.STICK)) ? new ItemStack(Items.STICK) : material.copy()).toList();
        return CraftingInput.of(recipe.getWidth(), recipe.getHeight(), stacks);
    }

    @GameTest(template = "survival_update")
    public static void miningProtectionRequiresActualMerge(GameTestHelper test) throws Exception {
        var level = test.getLevel();
        var first = new ItemEntity(level, 0, 200, 0, new ItemStack(Items.COAL));
        var second = new ItemEntity(level, 0, 200, 0, new ItemStack(Items.COAL));
        first.setTarget(UUID.randomUUID());
        MiningTnt.protect(first);
        var merge = ItemEntity.class.getDeclaredMethod("tryToMerge", ItemEntity.class);
        merge.setAccessible(true);
        merge.invoke(first, second);
        test.assertTrue(!MiningTnt.protectedLoot(second) && !second.isRemoved(),
                "Items reserved for different players cannot spread mining protection");
        first.setTarget(null);
        merge.invoke(first, second);
        test.assertTrue(MiningTnt.protectedLoot(second) && second.getItem().getCount() == 2,
                "A real merge keeps mining protection");
        test.succeed();
    }
}
