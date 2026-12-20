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

    @GameTest(template="survival_update",timeoutTicks=600)
    public static void villagesSurveyAndReload(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source = old.getChunkSource();
        var generator = source.getGenerator();
        var registry = old.registryAccess();
        var state = source.getGeneratorState();
        var biomes = registry.registryOrThrow(Registries.BIOME);
        var statuses = new java.util.TreeMap<String,Integer>();
        var keptBiomes = new java.util.TreeMap<String,Integer>();
        var village = (OldVillageStructure) registry.registryOrThrow(Registries.STRUCTURE)
                .get(FarmsteadStructure.id("old_village"));
        var grid = (RandomSpreadStructurePlacement) registry.registryOrThrow(Registries.STRUCTURE_SET)
                .get(FarmsteadStructure.id("old_villages")).placement();
        int baseline = 0, legal = 0, kept = 0, abandoned = 0, compact = 0, wrongBiome = 0;
        OldVillageStructure.VillagePiece abandonedCenter = null;
        for (int x=-9; x<=9; x++) for (int z=-9; z<=9; z++) {
            var cp = grid.getPotentialStructureChunk(old.getSeed(),x*grid.spacing(),z*grid.spacing());
            if (!grid.isStructureChunk(state,cp.x,cp.z)) continue;
            var ctx = new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(registry,generator,
                    generator.getBiomeSource(),source.randomState(),old.getStructureManager(),old.getSeed(),cp,old,village.biomes()::contains);
            int xx=cp.getMiddleBlockX(), zz=cp.getMiddleBlockZ();
            int y=generator.getBaseHeight(xx,zz,net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
                    old,source.randomState())-1;
            var biome=generator.getBiomeSource().getNoiseBiome(xx>>2,y>>2,zz>>2,source.randomState().sampler());
            if(!village.biomes().contains(biome)){wrongBiome++;continue;}
            if(village.select(ctx,true,r->statuses.merge("v100_"+r,1,Integer::sum)).isPresent())baseline++;
            if(village.select(ctx,false,r->statuses.merge("v101_"+r,1,Integer::sum)).isEmpty())continue;
            legal++;
            var chunk = new ProtoChunk(cp,UpgradeData.EMPTY,old,biomes,null);
            generator.createStructures(registry,state,old.structureManager(),chunk,old.getStructureManager());
            var start = chunk.getStartForStructure(village);
            if(start==null || !start.isValid()) continue;
            kept++;
            keptBiomes.merge(biome.unwrapKey().orElseThrow().location().toString(),1,Integer::sum);
            boolean newAbandoned=false;
            for(var p:start.getPieces()) {
                var tag=p.createTag(null);
                if(tag.getInt("Kind")==8)compact++;
                if(tag.getInt("Kind")==1 && tag.getBoolean("Abandoned")) {
                    newAbandoned=true;
                    abandonedCenter=(OldVillageStructure.VillagePiece)p;
                }
            }
            if(newAbandoned)abandoned++;
        }
        System.out.println("Village seed="+old.getSeed()+" v100 legal="+baseline+" v101 legal="+legal+" v101 retained="+kept
                +" compact="+compact+" abandoned="+abandoned+" wrong biome="+wrongBiome+" biome="+keptBiomes+" rejects="+statuses);
        test.assertTrue(legal>baseline && kept>0 && compact>0, "Compact villages expand legal sites and survive structure spacing");
        // The main square remains a fixed frequency comparison. A rare abandoned variant
        // need not appear inside that square on every seed, so prove it separately in outer rings.
        search: for (int radius=10;abandonedCenter==null && radius<=24;radius++) {
            for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++){
                if(Math.max(Math.abs(x),Math.abs(z))!=radius)continue;
                var cp=grid.getPotentialStructureChunk(old.getSeed(),x*grid.spacing(),z*grid.spacing());
                if(!grid.isStructureChunk(state,cp.x,cp.z))continue;
                var candidate=village.generate(registry,generator,generator.getBiomeSource(),source.randomState(),
                        old.getStructureManager(),old.getSeed(),cp,0,old,village.biomes()::contains);
                if(!candidate.isValid()||candidate.getPieces().stream().noneMatch(p->p.createTag(null).getBoolean("Abandoned")))continue;
                var chunk=new ProtoChunk(cp,UpgradeData.EMPTY,old,biomes,null);
                generator.createStructures(registry,state,old.structureManager(),chunk,old.getStructureManager());
                var actual=chunk.getStartForStructure(village);
                if(actual==null||!actual.isValid())continue;
                for(var p:actual.getPieces()){
                    var nbt=p.createTag(null);
                    if(nbt.getInt("Kind")==1&&nbt.getBoolean("Abandoned")){
                        abandonedCenter=(OldVillageStructure.VillagePiece)p;
                        System.out.println("Abandoned start outside comparison window: seed="+old.getSeed()
                                +" ring="+radius+" candidateChunk="+cp);
                        break search;
                    }
                }
            }
        }
        test.assertTrue(abandonedCenter!=null && abandoned<kept, "Naturally retained normal and abandoned starts");
        var level=test.getLevel();
        var home=test.absolutePos(new BlockPos(0,12,0));
        var tag=abandonedCenter.createTag(null);
        // Relocate the piece to the safe GameTest fixture before verifying saved guard behavior.
        int x=home.getX()-1,y=home.getY()-1,z=home.getZ()-2;
        tag.putInt("OriginX",x);tag.putInt("OriginZ",z);tag.putInt("Floor",y);
        var piece=new OldVillageStructure.VillagePiece(tag);
        var box=new BoundingBox(x-1,y-8,z-1,x+7,y+14,z+7);
        var mobs=new net.minecraft.world.phys.AABB(home).inflate(2);
        for(int i=0;i<2;i++){
            piece.postProcess(level,level.structureManager(),level.getChunkSource().getGenerator(),RandomSource.create(12),box,new ChunkPos(home),home);
            tag=piece.createTag(null);
            test.assertTrue(tag.getBoolean("GuardianAdded"),"Abandoned guard marker is serialized");
            piece=new OldVillageStructure.VillagePiece(tag);
        }
        var guards=level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,mobs,
                m->m.getType()==com.foam.relict.registry.ModEntities.OLD_ZOMBIE.get());
        test.assertTrue(guards.size()==1,"Reload does not duplicate the abandoned guard");
        guards.forEach(net.minecraft.world.entity.Entity::discard);
        test.succeed();
    }

    @GameTest(template="survival_update",timeoutTicks=300)
    public static void potatoWorkshopFitsExistingVillageLot(GameTestHelper test) {
        var old=test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source=old.getChunkSource();
        var registry=old.registryAccess();
        var biomes=registry.registryOrThrow(Registries.BIOME);
        var gen=source.getGenerator();
        var state=source.getGeneratorState();
        var village=registry.registryOrThrow(Registries.STRUCTURE).get(FarmsteadStructure.id("potato_village"));
        var grid=(RandomSpreadStructurePlacement)registry.registryOrThrow(Registries.STRUCTURE_SET)
                .get(FarmsteadStructure.id("potato_village")).placement();
        int legal=0,kept=0,workshops=0;
        for(int ix=-1;ix<=1;ix++) for(int iz=-1;iz<=1;iz++){
            int centerX=Math.floorDiv((ix*PotatoRegion.SPACING+PotatoRegion.SPACING/2)>>4,grid.spacing());
            int centerZ=Math.floorDiv((iz*PotatoRegion.SPACING+PotatoRegion.SPACING/2)>>4,grid.spacing());
            for(int x=centerX-4;x<=centerX+4;x++) for(int z=centerZ-4;z<=centerZ+4;z++){
                var cp=grid.getPotentialStructureChunk(old.getSeed(),x*grid.spacing(),z*grid.spacing());
                if(!grid.isStructureChunk(state,cp.x,cp.z)) continue;
                var start=village.generate(registry,gen,gen.getBiomeSource(),source.randomState(),old.getStructureManager(),
                        old.getSeed(),cp,0,old,village.biomes()::contains);
                if(!start.isValid()) continue;
                legal++;
                var chunk=new ProtoChunk(cp,UpgradeData.EMPTY,old,biomes,null);
                gen.createStructures(registry,state,old.structureManager(),chunk,old.getStructureManager());
                var actual=chunk.getStartForStructure(village);
                if(actual==null || !actual.isValid()) continue;
                kept++;
                var saved=actual.getPieces().getFirst().createTag(null);
                if(saved.getBoolean("Workshop")) {
                    workshops++;
                    test.assertTrue(new PotatoRegionStructure.Site(saved).createTag(null).getBoolean("Workshop"),
                            "Natural workshop selection is persisted on piece reload");
                }
            }
        }
        System.out.println("Potato village survey: seed="+old.getSeed()+" regions=9, legal="+legal+", retained="+kept+", workshops="+workshops);
        test.assertTrue(workshops>0,"Actual potato village starts include the workshop without changing the candidate grid");
        var level=test.getLevel();
        var origin=test.absolutePos(new BlockPos(112,15,112));
        for(int x=(origin.getX()-23)>>4;x<=(origin.getX()+23)>>4;x++)
            for(int z=(origin.getZ()-23)>>4;z<=(origin.getZ()+23)>>4;z++){
                var cp=level.getChunk(x,z).getPos();
                var clip=new BoundingBox(cp.getMinBlockX(),level.getMinBuildHeight(),cp.getMinBlockZ(),cp.getMaxBlockX(),level.getMaxBuildHeight()-1,cp.getMaxBlockZ());
                PotatoAdventureStructures.build(level,clip,origin,PotatoRegionStructure.Kind.VILLAGE,0L,false,true);
            }
        var machines=com.foam.relict.potato.PotatoArchiveMachines.FRYING_TABLE.get();
        test.assertTrue(level.getBlockState(origin.offset(10,1,8)).is(machines),"Frying table really places");
        test.assertTrue(level.getBlockState(origin.offset(13,1,9)).is(com.foam.relict.potato.PotatoArchiveMachines.CUTTER.get()),"Cutter really places");
        var battery=origin.offset(14,1,10);
        test.assertTrue(level.getBlockState(battery).is(com.foam.relict.potato.PotatoArchiveMachines.BATTERY.get())
                && level.getBlockState(battery).getSignal(level,battery,Direction.UP)==0,"Optional battery begins off");
        test.assertTrue(level.getBlockState(origin.offset(11,1,12)).is(net.minecraft.world.level.block.Blocks.OAK_DOOR)
                && level.isEmptyBlock(origin.offset(11,1,13)),"Usable workshop entry and approach");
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
