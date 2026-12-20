package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.TempleContent;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Small classic-style settlement. All pieces are saved, rotated and clipped per chunk. */
@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class OldVillageStructure extends Structure {
    public static final MapCodec<OldVillageStructure> CODEC = simpleCodec(OldVillageStructure::new);
    private static final StructureType<OldVillageStructure> TYPE = () -> CODEC;
    private static final StructurePieceType PIECE = (context, tag) -> new VillagePiece(tag);
    private static final ResourceKey<LootTable> SMITH_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "chests/old_village_blacksmith"));

    public OldVillageStructure(StructureSettings settings) { super(settings); }
    @Override
    public StructureType<?> type() { return TYPE; }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.STRUCTURE_TYPE, ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_village"), () -> TYPE);
        event.register(Registries.STRUCTURE_PIECE, ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_village_piece"), () -> PIECE);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return select(context, false, ignored -> {});
    }

    // Audit uses the same generator and old large-village criteria, without mutating any chunks.
    Optional<GenerationStub> select(GenerationContext context, boolean baseline, java.util.function.Consumer<String> outcome) {
        int cx = context.chunkPos().getMiddleBlockX(), cz = context.chunkPos().getMiddleBlockZ();
        int y = ground(context, cx, cz);
        boolean desert = context.biomeSource().getNoiseBiome(cx >> 2, y >> 2, cz >> 2,
                context.randomState().sampler()).is(ClassicExpansion.id("old_desert"));
        int minimumGround = context.chunkGenerator().getSeaLevel() + (desert ? 1 : 2);
        if (y < minimumGround || y > 105) { outcome.accept("center_height"); return Optional.empty(); }
        for (boolean compact : new boolean[] {false, true}) {
            if (compact && baseline) break;
            // The compact footprint qualifies on significantly more terrain than the original large village.
            // Give failed large candidates an independent 1-in-4 fallback so small settlements remain spaced apart.
            if (compact && RandomSource.create(context.seed() ^ net.minecraft.util.Mth.getSeed(cx, 0, cz)
                    ^ 0x32ceb219ae709f10L).nextInt(4) != 0) {
                outcome.accept("compact_density"); break;
            }
            int radius = compact ? 16 : 32;
            int min = y, max = y, wet = 0;
            String rejected = null;
            terrain: for (int dx = -radius; dx <= radius; dx += (compact ? 4 : 8))
                for (int dz = -radius; dz <= radius; dz += (compact ? 4 : 8)) {
                    int h = ground(context, cx + dx, cz + dz);
                    if (h < minimumGround) {
                        if (++wet > 10 || Math.abs(dx) <= radius / 4 && Math.abs(dz) <= radius / 4) {
                            rejected = "water"; break terrain;
                        }
                        continue;
                    }
                    min = Math.min(min, h); max = Math.max(max, h);
                    if (max - min > (desert ? 10 : compact ? 10 : 8) || max > 105) {
                        rejected = "relief"; break terrain;
                    }
                }
            String prefix = compact ? "compact_" : "large_";
            if (rejected != null) { outcome.accept(prefix + rejected); continue; }

            int[][] plots = compact
                    ? new int[][] {{2,-13,-9,2},{3,5,-12,2},{2,-13,5,0},{5,8,5,0},{6,-6,7,0}}
                    : new int[][] {{2,-28,-14,2},{3,-12,-17,2},{2,-26,6,0},{4,-10,6,0},{5,7,6,0},{6,7,-14,0},{7,20,7,0}};
            boolean abandoned = !baseline && new java.util.Random(context.seed() ^ BlockPos.asLong(cx, 0, cz)).nextInt(12) == 0;
            var houses = new java.util.ArrayList<VillagePiece>();
            int homes = 0;
            for (var plot : plots) {
                int x = cx + plot[1], z = cz + plot[2], w = width(plot[0]), d = depth(plot[0]);
                int floor = ground(context, x + w / 2, z + d / 2);
                if (floor < minimumGround || floor > 105) continue;
                boolean safe = true;
                for (int dx : new int[]{0,w/2,w-1}) for (int dz : new int[]{0,d/2,d-1}) {
                    int h = ground(context,x+dx,z+dz);
                    if (h < minimumGround || h > floor+2 || h < floor-4) safe = false;
                }
                if (safe) {
                    houses.add(new VillagePiece(plot[0],x,floor,z,plot[3],desert,abandoned,!baseline));
                    if (plot[0] < 6) homes++;
                }
            }
            if (compact ? homes < 3 : houses.size() < 4) { outcome.accept(prefix + "plots"); continue; }
            outcome.accept(prefix + (abandoned ? "abandoned" : "accepted"));
            int roads = compact ? 8 : 0;
            return Optional.of(new GenerationStub(new BlockPos(cx, y, cz), builder -> {
                builder.addPiece(new VillagePiece(roads, cx - radius, y, cz - radius, 0, desert,abandoned,!baseline));
                builder.addPiece(new VillagePiece(1, cx - 3, y, cz - 3, 0, desert,abandoned,!baseline));
                houses.forEach(builder::addPiece);
            }));
        }
        return Optional.empty();
    }

    private static int ground(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState()) - 1;
    }
    private static int width(int kind) { return switch(kind){case 0->65;case 8->33;case 1->6;case 2,5->5;case 3->9;case 4->10;default->13;}; }
    private static int depth(int kind) { return switch(kind){case 0->65;case 8->33;case 1,3->6;case 2->5;case 4->7;default->9;}; }

    public record Palette(BlockState cobble, BlockState planks, BlockState log, BlockState stairs, BlockState glass,
                          BlockState dirt, BlockState farmland, BlockState wheat, BlockState carrots, BlockState potatoes) {
        static Palette classic() {
            return new Palette(ModBlocks.COBBLESTONE.get().defaultBlockState(), ModBlocks.OAK_PLANKS.get().defaultBlockState(),
                    ModBlocks.OAK_LOG.get().defaultBlockState(), ModBlocks.OAK_STAIRS.get().defaultBlockState(),
                    ModBlocks.GLASS.get().defaultBlockState(), ModBlocks.DIRT.get().defaultBlockState(),
                    ModBlocks.FARMLAND.get().defaultBlockState().setValue(FarmBlock.MOISTURE, 7),
                    ModBlocks.WHEAT.get().defaultBlockState(), ModBlocks.CARROTS.get().defaultBlockState(), ModBlocks.POTATOES.get().defaultBlockState());
        }
        static Palette desert() {
            Palette old = classic();
            BlockState sandstone = ClassicExpansion.SANDSTONE.get().defaultBlockState();
            return new Palette(sandstone, TempleContent.CUT.get().defaultBlockState(), sandstone,
                    TempleContent.STAIRS.get().defaultBlockState(), old.glass(), old.dirt(),
                    old.farmland(), old.wheat(), old.carrots(), old.potatoes());
        }
    }
    @FunctionalInterface
    public interface BlockWriter { void put(int x, int y, int z, BlockState state); }

    public static final class VillagePiece extends StructurePiece {
        private final int kind, floor, turn, originX, originZ;
        private final boolean desert, abandoned, modernLayout;
        private boolean residentAdded,guardianAdded;
        public VillagePiece(int kind, int x, int y, int z, int turn) {
            this(kind, x, y, z, turn, false);
        }
        public VillagePiece(int kind, int x, int y, int z, int turn, boolean desert) {
            this(kind,x,y,z,turn,desert,false,false);
        }
        private VillagePiece(int kind, int x, int y, int z, int turn, boolean desert, boolean abandoned, boolean modernLayout) {
            super(PIECE, 0, new BoundingBox(x - 1, y - 8, z - 1, x + ((turn & 1) == 0 ? width(kind) : depth(kind)),
                    y + 14, z + ((turn & 1) == 0 ? depth(kind) : width(kind))));
            this.kind = kind; this.floor = y; this.turn = turn & 3; this.originX=x; this.originZ=z;
            this.desert = desert; this.abandoned = abandoned; this.modernLayout = modernLayout;
        }
        public VillagePiece(CompoundTag tag) {
            super(PIECE, tag);
            kind = tag.getInt("Kind"); floor = tag.getInt("Floor"); turn = tag.getInt("Turn") & 3;
            originX=tag.contains("OriginX")?tag.getInt("OriginX"):boundingBox.minX();
            originZ=tag.contains("OriginZ")?tag.getInt("OriginZ"):boundingBox.minZ();
            residentAdded = tag.getBoolean("ResidentAdded");
            guardianAdded = tag.getBoolean("GuardianAdded");
            abandoned = tag.getBoolean("Abandoned");
            modernLayout = tag.getBoolean("ModernLayout");
            desert = tag.getBoolean("Desert"); // Missing in older saves: retain the plains palette.
        }
        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putInt("Kind", kind); tag.putInt("Floor", floor); tag.putInt("Turn", turn); tag.putBoolean("ResidentAdded", residentAdded);
            tag.putInt("OriginX",originX);tag.putInt("OriginZ",originZ);
            tag.putBoolean("GuardianAdded",guardianAdded);
            tag.putBoolean("Desert",desert);
            tag.putBoolean("Abandoned",abandoned);
            tag.putBoolean("ModernLayout",modernLayout);
        }
        public BlockPos world(int x, int y, int z) {
            int w = width(kind), d = depth(kind);
            int wx = switch(turn) { case 1 -> d-1-z; case 2 -> w-1-x; case 3 -> z; default -> x; };
            int wz = switch(turn) { case 1 -> x; case 2 -> d-1-z; case 3 -> w-1-x; default -> z; };
            return new BlockPos(originX+wx, floor+y, originZ+wz);
        }
        private Rotation rotation() { return Rotation.values()[turn]; }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random,
                                BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            if (kind == 0 || kind == 8) { roads(level, clip); return; }
            Palette palette = desert ? Palette.desert() : Palette.classic();
            // Solid foundations, capped at eight blocks: no hollow canals or floating house floors.
            for (int x=0; x<width(kind); x++) for(int z=0; z<depth(kind); z++) {
                for(int dy=-1; dy>=-8; dy--) {
                    BlockPos pos=world(x,dy,z);
                    if (!clip.isInside(pos)) break;
                    BlockState old=level.getBlockState(pos);
                    if(!old.isAir() && old.getFluidState().isEmpty() && !old.canBeReplaced()) break;
                    level.setBlock(pos,palette.cobble(),2);
                }
            }
            emit(palette, (x,y,z,state) -> {
                BlockPos pos=world(x,y,z);
                if(clip.isInside(pos)) level.setBlock(pos,state.rotate(rotation()),2);
            }, RandomSource.create((long)boundingBox.minX()*341873128712L ^ (long)boundingBox.minZ()*132897987541L ^ floor ^ kind));
            if(kind==4) createChest(level,clip,random,world(8,1,1),SMITH_LOOT,com.foam.relict.restoration.RestorationContent.CHEST.get().defaultBlockState().rotate(rotation()));
            if (abandoned && kind == 1 && !guardianAdded) {
                BlockPos home = world(1,1,2);
                if (clip.isInside(home)) {
                    var guard = com.foam.relict.registry.ModEntities.OLD_ZOMBIE.get().create(level.getLevel());
                    if (guard != null) {
                        guard.moveTo(home.getX()+.5,home.getY(),home.getZ()+.5,0,0);
                        guard.setPersistenceRequired();
                        guard.restrictTo(home,20);
                        if(level.noCollision(guard)) guardianAdded=level.addFreshEntity(guard);
                    }
                }
            }
            if(kind==1&&!abandoned&&!guardianAdded){
                BlockPos home=world(6,1,3);
                if(clip.isInside(home)){
                    var golem=com.foam.relict.april.AprilContent.LOVE_GOLEM.get().create(level.getLevel());
                    if(golem!=null){
                        golem.moveTo(home.getX()+.5,home.getY(),home.getZ()+.5,0,0);
                        golem.setPersistenceRequired();
                        golem.restrictTo(home,32);
                        // Use the world-generation region for collision checks.
                        if(level.noCollision(golem))guardianAdded=level.addFreshEntity(golem);
                    }
                }
            }
            if(!abandoned && kind>=2 && kind<=5 && !residentAdded) {
                BlockPos home=world(kind==4?7:2,1,2);
                if(clip.isInside(home)) {
                    var villager=EntityType.VILLAGER.create(level.getLevel());
                    if(villager!=null) {
                        villager.moveTo(home.getX()+.5,home.getY(),home.getZ()+.5,0,0);
                        villager.finalizeSpawn(level,level.getCurrentDifficultyAt(home),MobSpawnType.STRUCTURE,null);
                        villager.setPersistenceRequired(); villager.restrictTo(home,24);
                        residentAdded=level.addFreshEntity(villager);
                    }
                }
            }
        }
        private void roads(WorldGenLevel level, BoundingBox clip) {
            int r = kind == 8 ? 16 : 32;
            int[][] spurs=kind == 8 ? new int[][]{{5,7,21},{24,10,21}} : new int[][]{{6,22,32},{27,20,32},{8,32,38},{29,32,38},{41,32,38},{45,26,32},{58,32,39}};
            for(int x=0;x<=2*r;x++) for(int z=0;z<=2*r;z++) {
                boolean road=(Math.abs(x-r)<=1 && (kind!=8 || z<=22)) || Math.abs(z-r)<=1;
                for(int[] spur:spurs) if(Math.abs(x-spur[0])<=1 && z>=spur[1] && z<=spur[2]) road=true;
                if(!road) continue;
                BlockPos column=world(x,0,z);
                int y=level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,column.getX(),column.getZ())-1;
                BlockPos pos=new BlockPos(column.getX(),y,column.getZ());
                if(!clip.isInside(pos)) continue;
                if(!level.getFluidState(pos).isEmpty()||!level.getFluidState(pos.above()).isEmpty()) continue;
                level.setBlock(pos,(desert ? ClassicExpansion.SANDSTONE.get() : ModBlocks.GRAVEL.get()).defaultBlockState(),2);
                for(int clear=1;clear<=2;clear++) if(level.getBlockState(pos.above(clear)).canBeReplaced()) level.setBlock(pos.above(clear),Blocks.AIR.defaultBlockState(),2);
            }
        }

        public void emit(Palette p, BlockWriter b, RandomSource random) {
            if (desert) {
                BlockWriter sink = b;
                b = (x,y,z,state) -> sink.put(x,y,z,desertBlock(state));
            }
            int w=width(kind), d=depth(kind);
            if(kind>=6) {
                fill(b,0,-1,0,12,-1,8,p.dirt()); // Fully sealed canal bottom.
                fill(b,0,1,0,12,4,8,Blocks.AIR.defaultBlockState());
                for(int x=0;x<13;x++) for(int z=0;z<9;z++) {
                    if(x==0||x==6||x==12||z==0||z==8) b.put(x,0,z,p.log());
                    else if(x==3||x==9) b.put(x,0,z,Blocks.WATER.defaultBlockState());
                    else {
                        if(abandoned && random.nextInt(4)!=0) { b.put(x,0,z,p.dirt()); continue; }
                        b.put(x,0,z,p.farmland());
                        BlockState crop=x<6?p.wheat():kind==6?p.carrots():p.potatoes();
                        b.put(x,1,z,crop.setValue(CropBlock.AGE,modernLayout && !abandoned && random.nextBoolean() ? 7 : 3+random.nextInt(5)));
                    }
                }
                return;
            }
            if(kind==1) {
                fill(b,0,-3,0,5,0,5,p.cobble());
                fill(b,0,1,0,5,3,5,Blocks.AIR.defaultBlockState());
                fill(b,2,-2,2,3,0,3,Blocks.WATER.defaultBlockState());
                for(int x:new int[]{1,4}) for(int z:new int[]{1,4}) fill(b,x,1,z,x,3,z,Blocks.OAK_FENCE.defaultBlockState());
                fill(b,0,4,0,5,4,5,p.cobble()); return;
            }
            ClassicVillageBlueprints.emit(kind,p,b,random);
            if (modernLayout && kind == 2) b.put(1,1,1,abandoned ? p.log() : Blocks.HAY_BLOCK.defaultBlockState());
            if (abandoned && kind == 2) {
                // A localized roof and window collapse; the doorway and sheltered space survive.
                fill(b,0,3,0,1,6,1,Blocks.AIR.defaultBlockState());
                b.put(0,2,2,Blocks.AIR.defaultBlockState());
            }
        }
        private static BlockState desertBlock(BlockState state) {
            if (state.is(HistoricalContent.COBBLE_STAIRS.get())) return TempleContent.STAIRS.get().withPropertiesOf(state);
            if (state.is(Blocks.SMOOTH_STONE_SLAB)) return ClassicExpansion.SANDSTONE_SLAB.get().withPropertiesOf(state);
            if (state.is(Blocks.SMOOTH_STONE)) return ClassicExpansion.SANDSTONE.get().defaultBlockState();
            if (state.is(Blocks.OAK_FENCE)) return HistoricalContent.OAK_FENCE.get().withPropertiesOf(state);
            return state;
        }
        private static void fill(BlockWriter b,int x1,int y1,int z1,int x2,int y2,int z2,BlockState state) {
            for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++)for(int z=z1;z<=z2;z++)b.put(x,y,z,state);
        }
        private static void walls(BlockWriter b,int x1,int y1,int z1,int x2,int y2,int z2,BlockState state) {
            for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++)for(int z=z1;z<=z2;z++)
                if(x==x1||x==x2||z==z1||z==z2)b.put(x,y,z,state);
        }
        private static void door(BlockWriter b,int x,int z) {
            BlockState door=Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH);
            b.put(x,1,z,door.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));
            b.put(x,2,z,door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        }
    }
}
