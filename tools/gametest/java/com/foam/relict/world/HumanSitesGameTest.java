package com.foam.relict.world;

import com.foam.relict.historical.HistoricalContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_human_sites_test")
@PrefixGameTestTemplate(false)
public final class HumanSitesGameTest {
    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void manor(GameTestHelper test) {
        check(test, "human_manor", 0, 29, 25, 1, 4, 6);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void hamlet(GameTestHelper test) {
        check(test, "human_hamlet", 1, 31, 31, 3, 6, 9);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void miningHouse(GameTestHelper test) {
        check(test, "human_mining_house", 2, 13, 15, 1, 2, 3);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void density(GameTestHelper test) {
        var old=test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source=old.getChunkSource();
        var generator=source.getGenerator();
        var set=old.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(FarmsteadStructure.id("human_sites"));
        var current=(RandomSpreadStructurePlacement)set.placement();
        var baseline=new RandomSpreadStructurePlacement(52,22,current.spreadType(),81372651);
        for(var placement:new RandomSpreadStructurePlacement[]{baseline,current}) {
            int[] hits=new int[3];
            for(int x=-728;x<728;x+=placement.spacing())for(int z=-728;z<728;z+=placement.spacing()){
                var at=placement.getPotentialStructureChunk(old.getSeed(),x,z);
                if(at.x < -728 || at.z < -728 || at.x >= 728 || at.z >= 728)continue;
                int idx=0;
                for(var entry:set.structures()){
                    Structure structure=entry.structure().value();
                    var start=structure.generate(old.registryAccess(),generator,generator.getBiomeSource(),
                            source.randomState(),old.getStructureManager(),old.getSeed(),at,0,old,structure.biomes()::contains);
                    if(start.isValid() && (placement!=baseline || heightSpread(old, start.getBoundingBox())<=3))hits[idx]++;
                    idx++;
                }
            }
            System.out.println("Human site valid candidates spacing "+placement.spacing()+": "+java.util.Arrays.toString(hits));
            if(placement==current)for(int hit:hits)test.assertTrue(hit>0,"Natural placement is available for every site");
        }
        test.succeed();
    }

    private static int heightSpread(net.minecraft.server.level.ServerLevel old, BoundingBox box) {
        var source=old.getChunkSource();
        int lo=Integer.MAX_VALUE,hi=Integer.MIN_VALUE;
        for(int x=box.minX();;x=Math.min(x+4,box.maxX())){
            for(int z=box.minZ();;z=Math.min(z+4,box.maxZ())){
                int y=source.getGenerator().getBaseHeight(x,z,
                        net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG,old,source.randomState());
                lo=Math.min(lo,y);hi=Math.max(hi,y);
                if(z==box.maxZ())break;
            }
            if(x==box.maxX())break;
        }
        return hi-lo;
    }

    private static void check(GameTestHelper test, String id, int kind, int width, int depth,
                              int doors, int minPeople, int maxPeople) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var registries = old.registryAccess();
        var structure = registries.registryOrThrow(Registries.STRUCTURE).get(FarmsteadStructure.id(id));
        test.assertTrue(structure instanceof HumanSites, "Site is registered as a HumanSites structure");
        var origin = new BlockPos(16014 + kind * 80, 95, 16014);
        var piece = new HumanSites.SitePiece(origin, kind, 20);
        var box = piece.getBoundingBox();
        test.assertTrue(box.getXSpan() == width && box.getZSpan() == depth, "Site has the documented footprint");
        var chestAt = switch(kind) {
            case 0 -> origin.offset(21,1,5);
            case 1 -> origin.offset(9,1,4);
            default -> origin.offset(9,1,3);
        };
        var context=StructurePieceSerializationContext.fromLevel(old);
        for (int pass = 0; pass < 2; pass++) {
            if(pass==1){
                var chest=(ChestBlockEntity)old.getBlockEntity(chestAt);
                test.assertTrue(chest!=null&&chest.getLootTable()!=null
                        &&chest.getLootTable().location().getPath().equals("chests/"+id),"Real chest has its site-specific loot table");
                chest.unpackLootTable(null);
                var item=switch(kind){
                    case 0,1 -> net.minecraft.world.item.Items.BREAD;
                    default -> net.minecraft.world.item.Items.COAL;
                };
                boolean found=false;
                for(int slot=0;slot<chest.getContainerSize();slot++) found|=chest.getItem(slot).is(item);
                test.assertTrue(found,"Unpacked chest contains its guaranteed reward");
                old.setBlock(chestAt,Blocks.AIR.defaultBlockState(),2);
                piece=new HumanSites.SitePiece(piece.createTag(context));
            }
            for (int x = box.maxX() >> 4; x >= box.minX() >> 4; x--) {
                for (int z = box.maxZ() >> 4; z >= box.minZ() >> 4; z--) {
                    var chunk = new ChunkPos(x, z);
                    old.getChunk(x, z);
                    var clip = new BoundingBox(chunk.getMinBlockX(), old.getMinBuildHeight(), chunk.getMinBlockZ(),
                            chunk.getMaxBlockX(), old.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
                    piece.postProcess(old, old.structureManager(), old.getChunkSource().getGenerator(),
                            RandomSource.create(20), clip, chunk, origin);
                }
            }
        }
        test.assertTrue(old.isEmptyBlock(chestAt),"A looted and removed chest does not respawn after reloading the piece");
        if(kind==0){
            for(int i=0;i<4;i++){
                var stair=origin.offset(8,i+1,10-i);
                test.assertTrue(old.getBlockState(stair).is(Blocks.OAK_STAIRS)&&old.isEmptyBlock(stair.above())
                        &&old.isEmptyBlock(stair.above(2)),"Stair has two blocks of headroom");
            }
            for(int[] p:new int[][]{{12,1,11},{16,1,10},{12,5,11},{16,5,10},{14,5,10}})
                test.assertTrue(old.isEmptyBlock(origin.offset(p[0],p[1],p[2]))
                        &&old.isEmptyBlock(origin.offset(p[0],p[1]+1,p[2])),"Hall and room arches have player clearance");
        }
        int doorCount = 0;
        for (var pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var state = old.getBlockState(pos);
            if (state.is(Blocks.OAK_DOOR) && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) doorCount++;
        }
        test.assertTrue(doorCount == doors, "Site has the expected number of entrances");
        var bounds = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1);
        var count = old.getEntities(HistoricalContent.HUMAN_NPC.get(), bounds, entity -> true).size();
        test.assertTrue(count >= minPeople && count <= maxPeople, "Expected resident count after replay, found " + count);
        test.succeed();
    }
}
