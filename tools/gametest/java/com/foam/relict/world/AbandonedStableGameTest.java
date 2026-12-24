package com.foam.relict.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_stable_test")
@PrefixGameTestTemplate(false)
public final class AbandonedStableGameTest {
    @GameTest(template="survival_update", timeoutTicks=650)
    public static void naturalStableLocateAndHorseIsNotRefilled(GameTestHelper test) throws Exception {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source = old.getChunkSource();
        var gen = source.getGenerator();
        var state = source.getGeneratorState();
        var registry = old.registryAccess();
        var id = FarmsteadStructure.id("abandoned_stable");
        var stable = registry.registryOrThrow(Registries.STRUCTURE).get(id);
        var grid = (RandomSpreadStructurePlacement) registry.registryOrThrow(Registries.STRUCTURE_SET).get(id).placement();
        StructureStart found = null;
        int candidates=0, legal=0;
        search: for (int r=0; r<=20; r++) for (int x=-r; x<=r; x++) for (int z=-r; z<=r; z++) {
            if (Math.max(Math.abs(x),Math.abs(z))!=r) continue;
            var cp = grid.getPotentialStructureChunk(old.getSeed(),x*grid.spacing(),z*grid.spacing());
            if (!grid.isStructureChunk(state,cp.x,cp.z)) continue;
            candidates++;
            var hypothetical=stable.generate(registry,gen,gen.getBiomeSource(),source.randomState(),
                    old.getStructureManager(),old.getSeed(),cp,0,old,stable.biomes()::contains);
            if(!hypothetical.isValid()) continue;
            legal++;
            var probe=new ProtoChunk(cp,UpgradeData.EMPTY,old,registry.registryOrThrow(Registries.BIOME),null);
            gen.createStructures(registry,state,old.structureManager(),probe,old.getStructureManager());
            found=probe.getStartForStructure(stable);
            if(found!=null && found.isValid()) break search;
            found=null;
        }
        test.assertTrue(found!=null,"A stable survives actual Old World generator and site avoidance");
        var cp=found.getChunkPos();
        old.setChunkForced(cp.x,cp.z,true);
        var target=old.getChunk(cp.x,cp.z);
        var actual=target.getStartForStructure(stable);
        boolean naturallyPlaced=actual!=null && actual.isValid();
        if(naturallyPlaced) {
            found=actual;
        } else {
            // GameTest servers can disable automatic structure generation. Only in
            // that case install the start accepted by the real generator, then replay placement.
            target.setStartForStructure(stable,found);
            old.onStructureStartsAvailable(target);
        }
        var box=found.getBoundingBox();
        var clip = new BoundingBox(cp.getMinBlockX(),old.getMinBuildHeight(),cp.getMinBlockZ(),
                cp.getMaxBlockX(),old.getMaxBuildHeight()-1,cp.getMaxBlockZ());
        if(!naturallyPlaced) found.placeInChunk(old,old.structureManager(),gen,RandomSource.create(65),clip,cp);
        var cmd=old.getServer().createCommandSourceStack().withLevel(old)
                .withPosition(Vec3.atCenterOf(cp.getBlockAt(8,80,8))).withSuppressedOutput();
        int distance=old.getServer().getCommands().getDispatcher().execute("locate structure relict:abandoned_stable",cmd);
        test.assertTrue(distance>=0&&distance<=24,"Actual /locate reports the naturally retained stable");
        var zone = new AABB(box.minX(),box.minY(),box.minZ(),box.maxX()+1,box.maxY()+1,box.maxZ()+1);
        var placed=found;
        int probedCandidates=candidates,retainedCandidates=legal;
        test.succeedWhen(() -> {
            var horses = old.getEntitiesOfClass(Mob.class,zone,m->m.getType()==EntityType.ZOMBIE_HORSE);
            if (horses.isEmpty()) java.util.concurrent.locks.LockSupport.parkNanos(28_000_000L);
            test.assertTrue(horses.size()==1 && horses.getFirst().isPersistenceRequired(),
                    "Placed site contains exactly one persistent vanilla zombie horse");
            var horse=horses.getFirst();
            BlockPos home=horse.blockPosition();
            test.assertTrue(old.noCollision(horse,horse.getBoundingBox()),"The grown horse fits in the stall");
            var piece=(OldExplorationSites.SitePiece)placed.getPieces().getFirst();
            var tag=piece.createTag(null);
            var origin=BlockPos.of(tag.getLong("Origin"));
            test.assertTrue(tag.getBoolean("Built"),"Single-use build flag was written into structure-piece data");
            long hay=java.util.stream.StreamSupport.stream(
                    BlockPos.betweenClosed(box.minX(),box.minY(),box.minZ(),box.maxX(),box.maxY(),box.maxZ()).spliterator(),false)
                    .filter(pos->old.getBlockState(pos).is(Blocks.HAY_BLOCK)).count();
            test.assertTrue(hay==4,"Stable has four physical stored hay bales");
            // Check the full three-block-wide exit is clear at both horse-body and head height.
            for(int x=7;x<=9;x++) for(int y=1;y<=2;y++) for(int z=2;z<=7;z++) {
                var p=switch(tag.getInt("Turn")){
                    case 1->origin.offset(15-z,y,x); case 2->origin.offset(15-x,y,15-z);
                    case 3->origin.offset(z,y,15-x); default->origin.offset(x,y,z);
                };
                test.assertTrue(old.isEmptyBlock(p),"Open and reachable stable passage at "+p);
            }
            var restored=new OldExplorationSites.SitePiece(tag);
            horse.moveTo(box.maxX()+8.5,home.getY(),home.getZ()+.5,0f,0f);
            restored.postProcess(old,old.structureManager(),gen,RandomSource.create(66),clip,cp,home);
            test.assertTrue(old.getEntitiesOfClass(Mob.class,zone,m->m.getType()==EntityType.ZOMBIE_HORSE).isEmpty(),
                    "Moving the horse away and reloading the structure does not refill it");
            horse.kill();
            restored=new OldExplorationSites.SitePiece(restored.createTag(null));
            restored.postProcess(old,old.structureManager(),gen,RandomSource.create(67),clip,cp,home);
            test.assertTrue(old.getEntitiesOfClass(Mob.class,zone,m->m.getType()==EntityType.ZOMBIE_HORSE).isEmpty(),
                    "Killing the horse and replaying a saved piece does not refill it");
            System.out.printf("Abandoned stable seed=%d candidates=%d legal=%d retained=%s naturalChunk=%s locate=%d horse=%s hay=%d%n",
                    old.getSeed(),probedCandidates,retainedCandidates,cp,naturallyPlaced,distance,home,hay);
        });
    }
}
