import com.foam.relict.block.OldCrops;
import com.foam.relict.history.History020Blocks;
import com.foam.relict.history.History020Mobs;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.world.OldWorldBiomeSource;
import com.foam.relict.world.OldWorldChunkGenerator;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import it.unimi.dsi.fastutil.longs.LongSets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Native block/item placement, recipes, worldgen codecs and protochunk safety. */
class History020Probe {
    static void check(boolean condition, String what) { if (!condition) throw new AssertionError(what); }
    static ResourceLocation id(String key) { return ResourceLocation.fromNamespaceAndPath("relict", key); }
    static Item item(String key) { return BuiltInRegistries.ITEM.get(id(key)); }

    static class PlacementWorld extends ServerLevel {
        Map<BlockPos, BlockState> blocks;
        net.minecraft.world.level.dimension.DimensionType testDimension;
        boolean authorized;
        int writes;
        PlacementWorld() { super(null, null, null, null, null, null, null, false, 0, List.of(), true, null); }
        @Override public int getMinBuildHeight() { return 0; }
        @Override public int getHeight() { return 128; }
        @Override public net.minecraft.world.level.dimension.DimensionType dimensionType() { return testDimension; }
        @Override public FeatureFlagSet enabledFeatures() { return FeatureFlags.VANILLA_SET; }
        @Override public boolean mayInteract(Player player, BlockPos pos) { return authorized; }
        @Override public boolean isUnobstructed(BlockState state, BlockPos pos, CollisionContext context) { return true; }
        @Override public BlockState getBlockState(BlockPos pos) { return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState()); }
        @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
        @Override public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos pos) { return null; }
        @Override public boolean setBlock(BlockPos pos, BlockState state, int flags) {
            blocks.put(pos.immutable(), state);
            writes++;
            return true;
        }
        @Override public void playSound(Player player, double x, double y, double z, SoundEvent sound, SoundSource source,
                                        float volume, float pitch) {}
        @Override public void gameEvent(Holder<GameEvent> event, Vec3 pos, GameEvent.Context context) {}
    }

    static class PlacementPlayer extends Player {
        boolean creative;
        PlacementPlayer() { super(null, BlockPos.ZERO, 0, new GameProfile(UUID.randomUUID(), "PRIM_Test")); }
        @Override public boolean isSpectator() { return false; }
        @Override public boolean isCreative() { return creative; }
        @Override public boolean isDescending() { return false; }
        @Override public ItemStack getMainHandItem() { return ItemStack.EMPTY; }
        @Override public boolean hasInfiniteMaterials() { return creative; }
        @Override public boolean mayUseItemAt(BlockPos pos, Direction side, ItemStack stack) { return true; }
    }

    static UseOnContext click(PlacementWorld world, Player player, ItemStack item, BlockPos at) {
        return new UseOnContext(world, player, InteractionHand.MAIN_HAND, item,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)) {};
    }

    static void placement() throws Exception {
        var world = (PlacementWorld) ExpansionEProbe.allocate(PlacementWorld.class);
        world.blocks = new HashMap<>();
        world.authorized = true;
        var dimensionTypes=ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.DIMENSION_TYPE);
        world.testDimension=dimensionTypes.getOrThrow(net.minecraft.world.level.dimension.BuiltinDimensionTypes.OVERWORLD).value();
        var player = (PlacementPlayer) ExpansionEProbe.allocate(PlacementPlayer.class);
        var position = net.minecraft.world.entity.Entity.class.getDeclaredField("position");
        position.setAccessible(true);
        position.set(player, Vec3.ZERO);
        var fire = new ItemStack(History020Blocks.FIRE_ITEM.get(), 3);
        var soul = new ItemStack(TechnicalRelics.SOUL_FIRE.get(), 3);
        var stone = new BlockPos(1, 64, 1);
        var soil = new BlockPos(10, 64, 1);
        world.blocks.put(stone, Blocks.STONE.defaultBlockState());
        world.blocks.put(soil, Blocks.SOUL_SOIL.defaultBlockState());
        ((MappedRegistry<net.minecraft.world.level.block.Block>)BuiltInRegistries.BLOCK).bindTags(
                Map.of(BlockTags.SOUL_FIRE_BASE_BLOCKS, List.of(Blocks.SOUL_SOIL.builtInRegistryHolder(),
                        Blocks.SOUL_SAND.builtInRegistryHolder())));
        check(fire.getItem().useOn(click(world, player, fire, stone)).consumesAction(), "supported normal fire");
        check(world.getBlockState(stone.above()).is(Blocks.FIRE) && fire.getCount() == 2, "native fire & survival consumption");
        check(!fire.getItem().useOn(click(world, player, fire, stone.above())).consumesAction() && fire.getCount() == 2,
                "cannot duplicate in occupied fire cell");
        check(!fire.getItem().useOn(click(world, player, fire, soil)).consumesAction(), "normal item cannot place soul fire");
        check(!soul.getItem().useOn(click(world, player, soul, stone)).consumesAction(), "soul item cannot place normal fire");
        check(!soul.getItem().useOn(click(world, player, soul, new BlockPos(99, 70, 99))).consumesAction(),
                "unsupported fire refuses");
        check(soul.getCount() == 3 && soul.getItem().useOn(click(world, player, soul, soil)).consumesAction(),
                "soul fire validates before consumption");
        check(world.getBlockState(soil.above()).is(Blocks.SOUL_FIRE) && soul.getCount() == 2, "native soul fire");
        var extra = new BlockPos(20, 64, 1);
        world.blocks.put(extra, Blocks.STONE.defaultBlockState());
        world.authorized = false;
        check(!fire.getItem().useOn(click(world, player, fire, extra)).consumesAction() && fire.getCount() == 2,
                "permission-denied placement has no consumption");
        world.authorized = true;
        player.creative = true;
        check(fire.getItem().useOn(click(world, player, fire, extra)).consumesAction() && fire.getCount() == 2,
                "creative does not consume");
        player.creative = false;
        var water = new ItemStack(item("stationary_water_item"), 2);
        var lava = new ItemStack(item("stationary_lava_item"), 2);
        var waterBase = new BlockPos(30, 64, 1);
        var lavaBase = new BlockPos(40, 64, 1);
        world.blocks.put(waterBase, Blocks.STONE.defaultBlockState());
        world.blocks.put(lavaBase, Blocks.STONE.defaultBlockState());
        world.testDimension=dimensionTypes.getOrThrow(net.minecraft.world.level.dimension.BuiltinDimensionTypes.NETHER).value();
        check(!water.getItem().useOn(click(world, player, water, waterBase)).consumesAction() && water.getCount()==2,"ultrawarm water rejected");
        world.testDimension=dimensionTypes.getOrThrow(net.minecraft.world.level.dimension.BuiltinDimensionTypes.OVERWORLD).value();
        check(water.getItem().useOn(click(world, player, water, waterBase)).consumesAction()
                && world.getFluidState(waterBase.above()).isSource() && water.getCount()==1,"water source placement");
        check(lava.getItem().useOn(click(world, player, lava, lavaBase)).consumesAction()
                && world.getFluidState(lavaBase.above()).getType()==com.foam.relict.expansion.ClassicFluids.STILL.get()
                && lava.getCount()==1,"classic lava source placement");
        for(var name:List.of("piston_head_item","moving_piston_item"))for(var d:Direction.values()){
            var base=new BlockPos(55+world.writes*4,64,1);
            world.blocks.put(base,Blocks.STONE.defaultBlockState());
            var item=new ItemStack(item(name),2);
            var context=new UseOnContext(world,player,InteractionHand.MAIN_HAND,item,new BlockHitResult(Vec3.atCenterOf(base),d,base,false)){};
            check(item.getItem().useOn(context).consumesAction()&&item.getCount()==1&&world.getBlockState(base.relative(d))
                    .getValue(BlockStateProperties.FACING)==d,"piston display placement in all six directions");
            var pos=base.relative(d); var placed=world.getBlockState(pos);
            check(!placed.isSuffocating(world,pos)&&!placed.isViewBlocking(world,pos),"piston display collision predicates must not read EXTENDED");
        }
        var dirt = ModBlocks.DIRT.get().defaultBlockState();
        var hoe = new BlockEvent.BlockToolModificationEvent(dirt, click(world, player, Items.STONE_HOE.getDefaultInstance(),
                new BlockPos(25, 64, 1)), ItemAbilities.HOE_TILL, false);
        OldCrops.onTill(hoe);
        check(hoe.getFinalState().is(ModBlocks.FARMLAND.get()) && !dirt.is(Blocks.DIRT), "Relict dirt tills into Relict farmland");
        var floor = TechnicalRelics.UNLIT_TORCH.get().defaultBlockState();
        var wall = TechnicalRelics.UNLIT_WALL_TORCH.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        check(floor.getLightEmission() == 0 && wall.getLightEmission() == 0 && !floor.isSignalSource() && !wall.isSignalSource(),
                "both unlit torches have zero light and signal");
        var region = new ExpansionEProbe.BlockWorld();
        check(floor.updateShape(Direction.DOWN, Blocks.AIR.defaultBlockState(), region.level, new BlockPos(5, 68, 5),
                new BlockPos(5, 67, 5)).isAir(), "floor torch pops with support gone");
        check(wall.updateShape(Direction.WEST, Blocks.AIR.defaultBlockState(), region.level, new BlockPos(5, 68, 5),
                new BlockPos(4, 68, 5)).isAir(), "wall torch pops with support gone");
        System.out.println("PLACEMENT PASS: normal/soul fire, source fluids, six-way piston displays; permissions and consumption; inert torches.");
    }

    static void recipes(HolderLookup.Provider lookup, RegistryOps<com.google.gson.JsonElement> ops) throws Exception {
        Map<String, String[]> armor = Map.of("helmet", new String[]{"###", "# #"}, "chestplate", new String[]{"# #", "###", "###"},
                "leggings", new String[]{"###", "# #", "# #"}, "boots", new String[]{"# #", "# #"});
        for (var e : armor.entrySet()) {
            var name = "classic_chainmail_" + e.getKey();
            var r = (ShapedRecipe) Recipe.CODEC.parse(ops, ExpansionEProbe.json("recipe/" + name + "_from_fire.json")).getOrThrow();
            var chars=String.join("",e.getValue()).toCharArray();
            for(int variant=0;variant<3;variant++){
                List<ItemStack> grid=new ArrayList<>();
                for(int i=0;i<chars.length;i++)grid.add(chars[i]=='#'
                        ? item(variant==0||(variant==2&&i%2==0)?"fire_item":"soul_fire_item").getDefaultInstance():ItemStack.EMPTY);
                var in = CraftingInput.of(e.getValue()[0].length(), e.getValue().length, grid);
                check(r.matches(in, null) && r.assemble(in, lookup).is(item(name)), "normal/soul/mixed fire pattern " + name);
            }
        }
        var cut = (StonecutterRecipe) Recipe.CODEC.parse(ops,
                ExpansionEProbe.json("recipe/cut_stone_to_classic_stone_brick_slab.json")).getOrThrow();
        var input = new SingleRecipeInput(item("stone").getDefaultInstance());
        var result = cut.assemble(input, lookup);
        check(cut.matches(input, null) && result.is(item("classic_stone_brick_slab")) && result.getCount() == 2,
                "native stonecutting of PRIM stone yields two slabs");
    }

    static void technical(RegistryOps<com.google.gson.JsonElement> ops) {
        check(!BuiltInRegistries.ITEM.keySet().contains(id("flowing_water_item"))&&item("flowing_water_item")==item("stationary_water_item")
                && item("flowing_lava_item")==item("stationary_lava_item")
                && item("redstone_wire_item")==Items.REDSTONE&&item("tripwire_item")==Items.STRING
                && BuiltInRegistries.BLOCK.get(id("powered_repeater_item"))==Blocks.REPEATER,"old IDs alias without independent registrations");
        check(Blocks.WATER.asItem()!=item("stationary_water_item")&&Blocks.FIRE.asItem()!=item("fire_item"),"vanilla item mappings untouched");
        for (String name : List.of("nether_portal", "end_portal", "lit_furnace", "piston_head", "moving_piston")) {
            var s = ((BlockItem)item(name + "_item")).getBlock().defaultBlockState();
            if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
                s = s.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
            var decoded = BlockState.CODEC.parse(ops, BlockState.CODEC.encodeStart(ops, s).getOrThrow()).getOrThrow();
            check(decoded == s && !s.hasBlockEntity() && !s.isSignalSource() && !s.isRandomlyTicking(),
                    "B state survives codec reload and is inert: " + name);
        }
        check(History020Mobs.GIANT.get().getDimensions().height() == 12
                && History020Mobs.GIANT.get().getDimensions().width() == 3.6F
                && !History020Mobs.outsideGiantSpawnBuffer(BlockPos.ZERO, BlockPos.ZERO)
                && !History020Mobs.outsideGiantSpawnBuffer(new BlockPos(210, 90, 210), new BlockPos(200, 64, 200)),
                "giant dimensions and old-world spawn buffer");
    }

    static void mobs() throws Exception {
        var attrField = net.neoforged.neoforge.common.CommonHooks.class.getDeclaredField("FORGE_ATTRIBUTES");
        attrField.setAccessible(true);
        @SuppressWarnings("unchecked")
        var attrs = (Map<EntityType<? extends net.minecraft.world.entity.LivingEntity>,
                net.minecraft.world.entity.ai.attributes.AttributeSupplier>) attrField.get(null);
        var registration = History020Mobs.class.getDeclaredMethod("attributes",
                net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent.class);
        registration.setAccessible(true);
        registration.invoke(null, new net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent(attrs));
        var level = AdditionTProbe.world();
        var humanType=com.foam.relict.historical.HistoricalContent.HUMAN_NPC.get();
        var classicType=com.foam.relict.historical.HistoricalContent.HUMAN.get();
        var types=List.<EntityType<? extends Mob>>of(humanType,classicType,History020Mobs.LOW_HEAD_STEVE.get(),History020Mobs.GIANT.get());
        check(BuiltInRegistries.ENTITY_TYPE.get(id("monster"))==com.foam.relict.registry.ModEntities.OLD_ZOMBIE.get()
                && !BuiltInRegistries.ENTITY_TYPE.keySet().contains(id("monster")), "Retired Monster ID reads as old zombie only");
        for(String old:List.of("black_steve","rana"))
            check(BuiltInRegistries.ENTITY_TYPE.get(id(old))==humanType&&!BuiltInRegistries.ENTITY_TYPE.keySet().contains(id(old)),"retired human entity alias");
        for (var type : types) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            var entity = type.create(level);
            boolean giant = type == History020Mobs.GIANT.get(), hostile = giant || type == humanType || entity instanceof com.foam.relict.history.LowHeadSteve;
            check(entity != null && entity.getMaxHealth() == (giant ? 100 : 20), "real attributes: " + key);
            check((entity instanceof Monster) == giant && entity.targetSelector.getAvailableGoals().isEmpty() != hostile,
                    "human retaliation, anomaly has no attack goal: " + key);
            if (hostile) check(entity.getAttributeValue(Attributes.ATTACK_DAMAGE) == (giant ? 20 : entity instanceof com.foam.relict.history.LowHeadSteve ? 4 : 2), "attack damage: " + key);
            var egg = (SpawnEggItem) item(key.getPath() + "_spawn_egg");
            check(egg.getType(egg.getDefaultInstance()) == type, "egg binds independent entity: " + key);
            entity.setPos(121.5, 70, 120.5);
            var home=entity.blockPosition();
            if(entity instanceof com.foam.relict.historical.HistoricalMobs.Human human)human.settle(home,true,net.minecraft.util.RandomSource.create(42));
            if(entity instanceof com.foam.relict.history.LowHeadSteve anomaly)anomaly.haunt(home);
            entity.setHealth(entity.getMaxHealth() - 2);
            var tag = entity.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            var clone = type.create(level);
            clone.load(tag);
            check(clone.getType() == type && clone.position().equals(entity.position())
                    && clone.getHealth() == entity.getHealth(), "entity save/restore: " + key);
            if(type==humanType || entity instanceof com.foam.relict.history.LowHeadSteve)
                check(clone.getRestrictCenter().equals(home),"structure home survives NBT: "+key);
            if(type==classicType){
                var restored=clone.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                check(tag.contains("ClassicHeading")&&!tag.contains("HumanProfile")&&restored.getFloat("ClassicHeading")==tag.getFloat("ClassicHeading")
                        &&restored.getFloat("ClassicTurning")==tag.getFloat("ClassicTurning"),"Original Wobbly movement data survives NBT");
            }
            if(entity instanceof com.foam.relict.historical.HistoricalMobs.Human human)
                check(((com.foam.relict.historical.HistoricalMobs.Human)clone).profile()==human.profile()&&human.isResident(),"resident skin survives NBT");
        }
        int cabinRare=0, ruinRare=0, normal=0;
        var random=new Random(42);
        for(int i=0;i<10000;i++){
            long seed=random.nextLong();
            var cabin=com.foam.relict.history.HousePopulation.select(seed,false,0);
            var ruin=com.foam.relict.history.HousePopulation.select(seed,true,0);
            if(cabin==com.foam.relict.history.HousePopulation.Occupant.ANOMALY)cabinRare++;
            if(ruin==com.foam.relict.history.HousePopulation.Occupant.ANOMALY)ruinRare++;
            if(cabin==com.foam.relict.history.HousePopulation.Occupant.RESIDENT||cabin==com.foam.relict.history.HousePopulation.Occupant.WANDERER)normal++;
        }
        check(cabinRare==0&&ruinRare==0&&normal>3400&&normal<3800,"dark-faced residents moved to dedicated lodges; ordinary house population preserved");
        System.out.println("MOBS PASS: standard NPC and anomaly attributes, aliases, skins and homes in NBT; rarity "+cabinRare+"/"+ruinRare+" of 10000.");
    }

    static void world(HolderLookup.Provider lookup, RegistryOps<com.google.gson.JsonElement> ops) throws Exception {
        var json = ExpansionEProbe.json("dimension/old_world.json").getAsJsonObject().getAsJsonObject("generator").deepCopy();
        json.add("settings", ExpansionEProbe.json("worldgen/noise_settings/old_world.json"));
        var current = OldWorldChunkGenerator.CODEC.codec().parse(ops, json).getOrThrow();
        json.remove("coordinate_wall_radius"); json.remove("far_lands_start");
        json.getAsJsonObject("biome_source").getAsJsonArray("biomes").remove(9);
        var prior = OldWorldChunkGenerator.CODEC.codec().parse(ops, json).getOrThrow();
        json.getAsJsonObject("biome_source").getAsJsonArray("biomes").remove(8);
        var old = OldWorldChunkGenerator.CODEC.codec().parse(ops, json).getOrThrow();
        check(old.coordinateWallRadius() == 512 && old.farLandsStart() == 8192 && old.getBiomeSource().possibleBiomes().size() == 8,
                "0.1 dimension decodes with stable eight indices and safe defaults");
        current.bindSeed(1030);
        prior.bindSeed(1030);
        old.bindSeed(1030);
        int rain = 0, jungle = 0;
        for (int x = -1024; x <= 1024; x += 24) for (int z = -1024; z <= 1024; z += 24) {
            var now = current.getBiomeSource().getNoiseBiome(x, 16, z, null).unwrapKey().orElseThrow().location();
            var before = old.getBiomeSource().getNoiseBiome(x, 16, z, null).unwrapKey().orElseThrow().location();
            var previous = prior.getBiomeSource().getNoiseBiome(x, 16, z, null).unwrapKey().orElseThrow().location();
            if (now.equals(id("classic_jungle"))) {
                check(previous.equals(id("old_forest")), "classic jungle only replaces ordinary forest");
                jungle++;
            } else check(now.equals(previous), "rainforest and all other prior cells unchanged");
            if (now.equals(id("rainforest"))) {
                check(before.equals(id("old_forest")), "rainforest overlay is forest-only");
                rain++;
            } else if (!now.equals(id("classic_jungle"))) check(now.equals(before), "unchanged legacy biome cell");
        }
        check(rain > 0 && jungle > 0 && current.getBiomeSource().possibleBiomes().size() == 10, "deterministic distinct rainforest and classic jungle");

        var biomes = new MappedRegistry<Biome>(Registries.BIOME, Lifecycle.stable());
        lookup.lookupOrThrow(Registries.BIOME).listElements().forEach(h -> Registry.register(biomes, h.key(), h.value()));
        Registry.register(biomes, net.minecraft.world.level.biome.Biomes.PLAINS, biomes.get(id("old_plains")));
        var chunks = new ArrayList<ProtoChunk>();
        for (var pos : List.of(new ChunkPos(0,0), new ChunkPos(0,-1), new ChunkPos(1,0), new ChunkPos(0,32),
                new ChunkPos(0,33), new ChunkPos(0,2))) {
            var chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(0, 128), biomes, null);
            current.fillFromNoise(Blender.empty(), null, null, chunk).join();
            current.applyLegacySurface(chunk);
            chunks.add(chunk);
        }
        var house = lookup.lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, id("old_house"))).value();
        chunks.get(5).setAllReferences(Map.of(house, LongSets.singleton(0L)));
        for (int i = 0; i < chunks.size(); i++) {
            var chunk = chunks.get(i);
            int x = chunk.getPos().getMinBlockX(), z = chunk.getPos().getMinBlockZ();
            int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, 0, 0);
            var lower = new BlockPos(x, 8, z);
            current.applyCoordinateWalls(chunk);
            check(chunk.getBlockState(new BlockPos(x,0,z)).is(Blocks.BEDROCK), "bedrock preserved");
            if (i != 4) {
                check(chunk.getBlockState(lower).is(com.foam.relict.expansion.ClassicExpansion.OBSIDIAN.get())
                        && chunk.getBlockState(new BlockPos(x,top+2,z)).is(com.foam.relict.expansion.ClassicExpansion.OBSIDIAN.get()), "continuous axis and surface +2");
                current.applyCoordinateWalls(chunk);
                check(chunk.getBlockState(new BlockPos(x,top+3,z)).isAir(), "idempotent surface phase");
                if (i == 3) check(!chunk.getBlockState(lower.south()).is(com.foam.relict.expansion.ClassicExpansion.OBSIDIAN.get()), "wall ends exactly at 512");
            } else check(!chunk.getBlockState(lower).is(com.foam.relict.expansion.ClassicExpansion.OBSIDIAN.get()), "outside radius excluded");
        }
        System.out.println("WORLD PASS: " + rain + " unchanged rainforest cells, " + jungle + " classic jungle cells from forest; old codec and coordinate wall.");
    }

    public static void main(String[] args) throws Exception {
        PrimFixProbe.main(args);
        var lookup = ExpansionEProbe.lookupForTests;
        var ops = RegistryOps.create(JsonOps.INSTANCE, lookup);
        recipes(lookup, ops);
        technical(ops);
        world(lookup, ops);
        mobs();
        houses();
        placement();
        RestorationJProbe.resources();
        RestorationJProbe.music();
        System.out.println("MUSIC PASS: native eight-song selection, 400 end-delay cycles, no overlap, exit restores vanilla.");
        System.out.println("HISTORY 0.2 PASS: native placement, recipes, technical state roundtrip, rainforest and coordinate walls.");
    }

    static void houses() throws Exception {
        var random = new Random(9125);
        var clip = new net.minecraft.world.level.levelgen.structure.BoundingBox(0,0,0,15,127,15);
        var origin = new BlockPos(4,65,4);
        int workshop=0, shelters=0, technical=0, normal=0;
        for (int i=0;i<48;i++) {
            var region = new AdditionTProbe.Region(AdditionTProbe.world());
            var piece = new com.foam.relict.expansion.OldHouseStructure.HousePiece(origin,random.nextLong());
            piece.postProcess(region.level,null,null,net.minecraft.util.RandomSource.create(i),clip,new ChunkPos(0,0),origin);
            var door = com.foam.relict.historical.HistoricalContent.OAK_DOOR.get();
            var bottom = region.get(origin.offset(3,1,6)); var top = region.get(origin.offset(3,2,6));
            check(bottom.is(door) && top.is(door) && bottom.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)
                    != top.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF), "Old oak door has two distinct halves");
            check(region.get(origin.offset(2,1,1)).is(Blocks.CRAFTING_TABLE)
                    && region.get(origin.offset(5,1,1)).is(com.foam.relict.restoration.RestorationContent.CHEST.get()), "Old chest and working table are accessible");
            var furnace = region.get(origin.offset(4,1,1));
            if (furnace.is(TechnicalRelics.LIT_FURNACE.get().getBlock())) technical++;
            if (furnace.is(Blocks.FURNACE)) normal++;
            if (region.get(origin.offset(0,2,3)).is(ModBlocks.GLASS.get())) {
                workshop++;
                check(region.get(origin.offset(3,1,1)).is(History020Blocks.CLASSIC_STONECUTTER.get()), "Stone workshop contains its stonecutter");
            }
            if (region.get(origin.offset(2,1,0)).is(ModBlocks.OAK_LOG.get())) shelters++;
        }
        check(workshop>0 && shelters>0 && technical>0 && normal>0,"New layouts and both furnace variants appear");
        System.out.println("HOUSES PASS: workshops="+workshop+", log shelters="+shelters+", technical furnaces="+technical);
    }
}
