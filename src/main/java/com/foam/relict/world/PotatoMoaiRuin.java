package com.foam.relict.world;

import com.foam.relict.potato.PotatoAdventure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Small, weathered carvings anchored to individual ledges instead of a single flat platform. */
final class PotatoMoaiRuin {
    private final WorldGenLevel level;
    private final BoundingBox clip;
    private final BlockPos origin;
    private final RandomSource random;
    private final BlockState stone = PotatoIslandBlocks.POTONE.get().defaultBlockState();
    private final BlockState pale = PotatoIslandBlocks.GRAVTATER.get().defaultBlockState();
    private final BlockState masonry = PotatoAdventure.CHARRED_BRICKS.get().defaultBlockState();
    private final BlockState brick = PotatoIslandBlocks.BRICKS.get().defaultBlockState();
    private final BlockState cap = Blocks.RED_SANDSTONE.defaultBlockState();

    private PotatoMoaiRuin(WorldGenLevel level, BoundingBox clip, BlockPos origin, long seed) {
        this.level = level;
        this.clip = clip;
        this.origin = origin;
        this.random = RandomSource.create(seed);
    }

    static void build(WorldGenLevel level, BoundingBox clip, BlockPos origin, long seed) {
        build(level,clip,origin,seed,false);
    }
    static void build(WorldGenLevel level, BoundingBox clip, BlockPos origin, long seed,boolean grouped) {
        var ruin = new PotatoMoaiRuin(level, clip, origin, seed);
        ruin.generate(grouped);
    }

    record Layout(int variant,int count) {}
    static Layout chooseLayout(RandomSource random,boolean grouped){
        if(!grouped){
            int variant=random.nextInt(6);
            return new Layout(variant,variant==4?3:variant==5?0:1);
        }
        int roll=random.nextInt(100);
        if(roll<60)return new Layout(4,roll<30?2:3);
        if(roll<85)return new Layout(5,0);
        return new Layout(random.nextInt(4),1);
    }

    private void generate(boolean grouped) {
        var layout=chooseLayout(random,grouped);
        int variant=layout.variant();
        oldPath();
        switch (variant) {
            case 0 -> upright(0, 0, 0, false);
            case 1 -> upright(0, 0, 0, true);
            case 2 -> {
                ledge(0, 0, 0, 3, 6);
                carve(new Pose(0, 2, 5, true), false);
                rubble(-3, 4);
                rubble(3, -4);
            }
            case 3 -> quarry();
            case 4 -> {
                if(layout.count()==2){
                    upright(-5,0,-2,false);
                    upright(5,1,-3,true);
                    rubble(0,1);
                    rubble(0,-5);
                }else{
                    upright(-8, 0, -2, false);
                    upright(0, 1, -3, true);
                    upright(8, -1, -1, false);
                    rubble(-4, 1);
                    rubble(4, -3);
                }
            }
            default -> shrine();
        }
        rubble(-5, 4);
        rubble(5, 6);
        if(random.nextInt(4)!=0){
            int x=0,y=variant==4?1:0;
            int z=variant==4?-3:variant==3?-1:variant==5?-2:0;
            if(layout.count()==2){
                boolean left=random.nextBoolean();
                x=left?-5:5;
                y=left?0:1;
                z=left?-2:-3;
            }
            hiddenCache(x,y,z);
        }
    }

    private void hiddenCache(int x,int surface,int z){
        int y=surface-2;
        var at=origin.offset(x,y,z);
        if(level.isOutsideBuildHeight(at))return;
        // A roof and a one-block opening space lie beneath the visible statue ledge.
        put(x,y-1,z,masonry);
        for(var side:Direction.Plane.HORIZONTAL){
            put(x+side.getStepX(),y,z+side.getStepZ(),masonry);
            put(x+side.getStepX(),y+1,z+side.getStepZ(),masonry);
        }
        put(x,y+1,z,Blocks.AIR.defaultBlockState());
        if(!clip.isInside(at)||level.getBlockEntity(at)!=null)return;
        put(x,y,z,com.foam.relict.restoration.RestorationContent.CHEST.get().defaultBlockState());
        if(level.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity chest){
            chest.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    FarmsteadStructure.id("chests/potato_statue_cache")),level.getSeed()^at.asLong());
        }
    }

    private void upright(int x, int y, int z, boolean redCap) {
        ledge(x, y, z, 3, 2);
        carve(new Pose(x, y + 1, z, false), redCap);
    }

    private void carve(Pose pose, boolean redCap) {
        // Carve the same silhouette in either pose. The eyes sit back one block under the brow.
        section(pose, stone, -2, 0, -2, 2, 2, 1);
        section(pose, stone, -2, 3, -1, 2, 5, 1);
        section(pose, pale, -1, 5, 2, 1, 5, 2);
        section(pose, stone, -2, 6, -2, 2, 11, 1);
        section(pose, stone, -2, 6, 2, 2, 8, 2);
        section(pose, masonry, -1, 6, 2, 1, 6, 2);
        section(pose, stone, -3, 7, -1, -3, 9, 0);
        section(pose, stone, 3, 7, -1, 3, 9, 0);
        section(pose, masonry, -2, 9, 1, -1, 9, 1);
        section(pose, masonry, 1, 9, 1, 2, 9, 1);
        section(pose, pale, -2, 10, 2, 2, 10, 2);
        section(pose, pale, 0, 8, 2, 0, 10, 3);
        section(pose, pale, 0, 8, 4, 0, 8, 4);
        section(pose, stone, -1, 12, -1, 1, 12, 1);
        if (redCap) {
            section(pose, cap, -2, 12, -2, 2, 12, 2);
            section(pose, cap, -1, 13, -1, 1, 13, 1);
        }
    }

    private void quarry() {
        // A working face behind an unfinished carving, with its uncut side still joined to the rock.
        ledge(0, 0, -1, 4, 3);
        for (int x = -5; x <= 5; x++) {
            int height = Math.max(2, 8 - Math.abs(x + 1));
            ledge(x, 0, -5, 0, 2);
            for (int y = 1; y <= height; y++) {
                for (int z = -7; z <= -4 - y / 4; z++) put(x, y, z, stone);
            }
        }
        var face = new Pose(-1, 1, -2, false);
        section(face, stone, -2, 0, -2, 2, 7, 1);
        section(face, pale, -2, 6, 2, 2, 6, 2);
        section(face, masonry, -2, 5, 1, -1, 5, 1);
        section(face, stone, 0, 4, 2, 0, 6, 3);
        section(face, stone, 2, 1, 1, 2, 5, 2);
        rubble(4, -1);
        rubble(-3, 3);
    }

    private void shrine() {
        // Small natural terrace and individual sockets for the four collectible statuettes.
        ledge(0, 0, -2, 4, 2);
        var models = java.util.List.of(PotatoIslandBlocks.POTATO_MOAI, PotatoIslandBlocks.CORRUPTED_POTATO_MOAI,
                PotatoIslandBlocks.BAKED_POTATO_MOAI, PotatoIslandBlocks.GOLDEN_POTATO_MOAI);
        for (int i = 0; i < models.size(); i++) {
            int x = -3 + i * 2;
            int z = i == 0 || i == 3 ? -1 : -2;
            put(x, 0, z, brick);
            put(x, 1, z, models.get(i).get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        }
        for (int x = -3; x <= 3; x++) {
            put(x, 1, -4, stone);
            if (x == -3 || x == -1 || x == 2) put(x, 2, -4, stone);
        }
    }

    private void oldPath() {
        for (int z = 4; z <= 10; z++) {
            for (int x = -1; x <= 1; x++) {
                if (z > 5 && random.nextInt(4) == 0) continue;
                var at = origin.offset(x, 0, z);
                if (!clip.isInside(at)) continue;
                int y = ground(x, z);
                var soil = origin.offset(x, y, z);
                if (clip.isInside(soil) && level.getFluidState(soil.above()).isEmpty()) {
                    put(x, y, z, (z <= 6 ? brick : PotatoIslandBlocks.PATH.get().defaultBlockState()));
                }
            }
        }
    }

    private void rubble(int x, int z) {
        var at = origin.offset(x, 0, z);
        if (!clip.isInside(at)) return;
        put(x, ground(x, z) + 1, z, stone);
    }

    private void ledge(int x, int y, int z, int wide, int deep) {
        for (int dx = -wide; dx <= wide; dx++) {
            for (int dz = -deep; dz <= deep; dz++) {
                if (wide > 1 && deep > 1 && Math.abs(dx) == wide && Math.abs(dz) == deep) continue;
                var at = origin.offset(x + dx, y, z + dz);
                if (!clip.isInside(at)) continue;
                int ground = ground(x + dx, z + dz);
                for (int k = Math.max(y - 16, ground + 1); k < y; k++) put(x + dx, k, z + dz, stone);
                put(x + dx, y, z + dz, Math.abs(dx) == wide || Math.abs(dz) == deep ? masonry : brick);
                for (int k = y + 1; k <= Math.min(y + 12, ground); k++) {
                    put(x + dx, k, z + dz, Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private int ground(int x, int z) {
        var heightmap = level instanceof net.minecraft.server.level.ServerLevel
                ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG;
        return level.getHeight(heightmap, origin.getX() + x, origin.getZ() + z) - origin.getY() - 1;
    }

    private record Pose(int x, int y, int z, boolean toppled) {}

    private void section(Pose pose, BlockState material, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    put(pose.x + x, pose.y + (pose.toppled ? z : y), pose.z + (pose.toppled ? -y : z), material);
                }
            }
        }
    }

    private void put(int x, int y, int z, BlockState state) {
        var pos = origin.offset(x, y, z);
        if (clip.isInside(pos) && !level.isOutsideBuildHeight(pos) && level.getBlockEntity(pos) == null
                && !level.getBlockState(pos).is(Blocks.BEDROCK)) level.setBlock(pos, state, 2);
    }
}
