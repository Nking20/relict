package com.foam.relict.world;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_historic_wonders_test")
@PrefixGameTestTemplate(false)
public final class StructureSpacingGameTest {
    @GameTest(template="survival_update",timeoutTicks=200)
    public static void moaiSitesFavorPairsAndTriplets(GameTestHelper test){
        var random=RandomSource.create(8291);
        int[] ordinary=new int[4],underwater=new int[4],potato=new int[4];
        int samples=4000;
        for(int i=0;i<samples;i++){
            ordinary[OldWonders.chooseMoaiLayout(random,false,true).count()]++;
            underwater[OldWonders.chooseMoaiLayout(random,true,true).count()]++;
            potato[PotatoMoaiRuin.chooseLayout(random,true).count()]++;
        }
        for(var counts:java.util.List.of(ordinary,underwater)){
            test.assertTrue(counts[1]>samples*.26&&counts[1]<samples*.34&&counts[2]>samples*.30&&counts[3]>samples*.30,
                    "Most ordinary Moai sites have two or three sculptures");
        }
        test.assertTrue(potato[0]>samples*.20&&potato[0]<samples*.30&&potato[1]<samples*.20
                &&potato[2]>samples*.25&&potato[3]>samples*.25,"Potato Moai favor groups and retain their miniature shrines");
        var level=test.getLevel();
        var base=level.getChunk(test.absolutePos(BlockPos.ZERO)).getPos();
        for(int count:new int[]{2,3}){
            var origin=base.getBlockAt(0,level.getMaxBuildHeight()-48,0).offset(512+48*count,0,128);
            final int desiredCount=count;
            long ordinarySeed=0,potatoSeed=0;
            while(OldWonders.chooseMoaiLayout(RandomSource.create(ordinarySeed),false,true).count()!=desiredCount)ordinarySeed++;
            while(PotatoMoaiRuin.chooseLayout(RandomSource.create(potatoSeed),true).count()!=desiredCount)potatoSeed++;
            var potatoOrigin=origin.south(48);
            for(var center:java.util.List.of(origin,potatoOrigin)){
                for(int x=(center.getX()-14)>>4;x<=(center.getX()+14)>>4;x++)for(int z=(center.getZ()-14)>>4;z<=(center.getZ()+14)>>4;z++){
                    var cp=level.getChunk(x,z).getPos();
                    var clip=new BoundingBox(cp.getMinBlockX(),level.getMinBuildHeight(),cp.getMinBlockZ(),cp.getMaxBlockX(),level.getMaxBuildHeight()-1,cp.getMaxBlockZ());
                    if(center.equals(origin))OldWonders.build(level,center,Direction.NORTH,OldWonders.Kind.MOAI,RandomSource.create(ordinarySeed),false,clip,true);
                    else PotatoMoaiRuin.build(level,clip,center,potatoSeed,true);
                }
            }
            int spread=count==2?4:9;
            test.assertTrue(!level.isEmptyBlock(origin.offset(-spread,3,0))&&!level.isEmptyBlock(origin.offset(spread,3,0))
                    &&level.isEmptyBlock(origin.above(3))==(count==2),"Ordinary Moai build exactly the selected row across chunks");
            int potatoSpread=count==2?5:8;
            int rightZ=count==2?-3:-1;
            test.assertTrue(!level.isEmptyBlock(potatoOrigin.offset(-potatoSpread,4,-2))&&!level.isEmptyBlock(potatoOrigin.offset(potatoSpread,4,rightZ))
                    &&level.isEmptyBlock(potatoOrigin.offset(0,4,-3))==(count==2),"Potato Moai build exactly the selected row across chunks");
        }
        test.succeed();
    }

    @GameTest(template="survival_update",timeoutTicks=400)
    public static void naturalStartsKeepClearance(GameTestHelper test) {
        var old=test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source=old.getChunkSource();
        var generator=source.getGenerator();
        var state=source.getGeneratorState();
        var biomes=old.registryAccess().registryOrThrow(Registries.BIOME);
        var candidates=new LinkedHashSet<ChunkPos>();
        for(var holder:state.possibleStructureSets()) {
            var set=holder.value();
            if(!(set.placement() instanceof RandomSpreadStructurePlacement grid)
                    ||set.structures().stream().noneMatch(entry->entry.structure().value().step()==GenerationStep.Decoration.SURFACE_STRUCTURES))continue;
            int spacing=grid.spacing();
            for(int x=Math.floorDiv(-45,spacing);x<=Math.floorDiv(15,spacing);x++)
                for(int z=Math.floorDiv(-40,spacing);z<=Math.floorDiv(20,spacing);z++){
                    var pos=grid.getPotentialStructureChunk(old.getSeed(),x*spacing,z*spacing);
                    if(pos.x>=-45&&pos.x<=15&&pos.z>=-40&&pos.z<=20&&grid.isStructureChunk(state,pos.x,pos.z))candidates.add(pos);
                }
        }
        var kept=new ArrayList<StructureStart>();
        int rejected=0;
        for(var pos:candidates){
            var chunk=new ProtoChunk(pos,UpgradeData.EMPTY,old,biomes,null);
            generator.createStructures(old.registryAccess(),state,old.structureManager(),chunk,old.getStructureManager());
            for(var entry:chunk.getAllStarts().entrySet()){
                if(entry.getKey().step()!=GenerationStep.Decoration.SURFACE_STRUCTURES)continue;
                if(entry.getValue().isValid())kept.add(entry.getValue());else rejected++;
            }
        }
        test.assertTrue(kept.size()>5&&rejected>0,"Actual natural starts retain buildings and reject conflicts: kept="+kept.size()+", rejected="+rejected);
        for(int i=0;i<kept.size();i++)for(int j=i+1;j<kept.size();j++){
            var first=kept.get(i).getBoundingBox().inflatedBy(6,0,6);
            var second=kept.get(j).getBoundingBox();
            test.assertTrue(!first.intersects(second.minX(),second.minZ(),second.maxX(),second.maxZ()),
                    "Two naturally accepted buildings overlap: "+kept.get(i).getChunkPos()+" and "+kept.get(j).getChunkPos());
        }
        System.out.println("Natural building overlap sample: "+kept.size()+" retained, "+rejected+" conflicting starts rejected");
        test.succeed();
    }

    @GameTest(template="survival_update",timeoutTicks=400)
    public static void statueLootCaches(GameTestHelper test) {
        var level=test.getLevel();
        var base=level.getChunk(test.absolutePos(BlockPos.ZERO)).getPos();
        int regular=0,potato=0;
        for(int variant=0;variant<6;variant++){
            // Use a chunk edge as the center so the concealed masonry also crosses a clip boundary.
            var origin=base.getBlockAt(0,level.getMaxBuildHeight()-48,0).offset(128+48*variant,0,128);
            long seed=0;
            while(RandomSource.create(seed).nextInt(6)!=variant)seed++;
            var potatoOrigin=origin.south(48);
            for(var center:java.util.List.of(origin,potatoOrigin)){
                for(int x=(center.getX()-14)>>4;x<=(center.getX()+14)>>4;x++)for(int z=(center.getZ()-14)>>4;z<=(center.getZ()+14)>>4;z++){
                    var cp=level.getChunk(x,z).getPos();
                    var clip=new BoundingBox(cp.getMinBlockX(),level.getMinBuildHeight(),cp.getMinBlockZ(),cp.getMaxBlockX(),level.getMaxBuildHeight()-1,cp.getMaxBlockZ());
                    if(center.equals(origin))OldWonders.build(level,center,Direction.NORTH,OldWonders.Kind.MOAI,RandomSource.create(seed),false,clip);
                    else PotatoMoaiRuin.build(level,clip,center,seed);
                }
            }
            int regularY=RandomSource.create(seed).nextInt(8)==5?-4:0;
            var normalCache=origin.above(regularY);
            if(level.getBlockEntity(normalCache) instanceof RandomizableContainerBlockEntity chest){
                test.assertTrue(chest.getLootTable().location().equals(FarmsteadStructure.id("chests/statue_cache"))&&level.isEmptyBlock(normalCache.above()),"Moai cache loot and lid clearance");
                regular++;
            }
            int y=variant==4?-1:-2;
            int z=variant==4?-3:variant==3?-1:variant==5?-2:0;
            var buried=potatoOrigin.offset(0,y,z);
            if(level.getBlockEntity(buried) instanceof RandomizableContainerBlockEntity chest){
                test.assertTrue(chest.getLootTable().location().equals(FarmsteadStructure.id("chests/potato_statue_cache"))&&level.isEmptyBlock(buried.above()),"Potato Moai cache loot and lid clearance");
                potato++;
            }
        }
        test.assertTrue(regular>0&&potato>0,"Both types of statues generate hidden loot: regular="+regular+", potato="+potato);
        test.succeed();
    }
}
