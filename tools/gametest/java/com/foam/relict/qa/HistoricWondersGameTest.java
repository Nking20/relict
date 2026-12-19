package com.foam.relict.qa;

import com.foam.relict.prim.PrimContent;
import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.gametest.*;
import static com.foam.relict.world.FarmsteadStructure.id;

@GameTestHolder("relict_historic_wonders_test")
@PrefixGameTestTemplate(false)
public final class HistoricWondersGameTest {
    @GameTest(template="survival_update",timeoutTicks=400)
    public static void candidatesPlaceAndLocate(GameTestHelper test) throws Exception {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var cmd = old.getServer().createCommandSourceStack().withLevel(old).withSuppressedOutput();
        var dispatcher = old.getServer().getCommands().getDispatcher();
        for(var name:new String[]{"gobekli_tepe","tiwanaku_sun_gate","stonehenge","obelisk"}){
            // The game test server disables automatic structure starts. Generate one native
            // candidate on the configured grid, then exercise the actual locate dispatcher.
            var registries=old.registryAccess();
            var structure=registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(id(name));
            var set=registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET).get(id(name));
            var grid=(net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement)set.placement();
            var source=old.getChunkSource();
            var gen=source.getGenerator();
            int samples=0;
            outer:for(int r=0;r<=40;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                if(Math.max(Math.abs(x),Math.abs(z))!=r)continue;
                var cp=grid.getPotentialStructureChunk(old.getSeed(),x*grid.spacing(),z*grid.spacing());
                var start=structure.generate(registries,gen,gen.getBiomeSource(),source.randomState(),
                        old.getStructureManager(),old.getSeed(),cp,0,old,structure.biomes()::contains);
                if(!start.isValid())continue;
                samples++;
                if(samples == 3)break outer;
                if(samples > 1)continue;
                var target=old.getChunk(cp.x,cp.z);
                target.setStartForStructure(structure,start);
                old.onStructureStartsAvailable(target);
                var box=start.getBoundingBox();
                for(int u=box.minX()>>4;u<=box.maxX()>>4;u++)for(int v=box.minZ()>>4;v<=box.maxZ()>>4;v++){
                    var part=old.getChunk(u,v).getPos();
                    var clip=new net.minecraft.world.level.levelgen.structure.BoundingBox(part.getMinBlockX(),old.getMinBuildHeight(),part.getMinBlockZ(),
                            part.getMaxBlockX(),old.getMaxBuildHeight()-1,part.getMaxBlockZ());
                    start.placeInChunk(old,old.structureManager(),gen,RandomSource.create(65),clip,part);
                }
                var from=net.minecraft.world.phys.Vec3.atCenterOf(cp.getBlockAt(1,80,1));
                test.assertTrue(dispatcher.execute("locate structure relict:"+name,cmd.withLevel(old).withPosition(from))<=24,"Locate "+name);
                System.out.println("Historic wonder candidate placed and located: " + name + " at " + cp);
                var souvenir = switch (name) {
                    case "stonehenge" -> PrimContent.MINI_STONEHENGE.get();
                    case "obelisk" -> PrimContent.MINI_OBELISK.get();
                    default -> null;
                };
                if (souvenir != null) {
                    test.assertTrue(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE).isCorrectToolForDrops(souvenir.defaultBlockState()),"The miniature is recoverable with a pickaxe");
                    long count = java.util.stream.StreamSupport.stream(BlockPos.betweenClosed(
                            box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).spliterator(), false)
                            .filter(pos -> old.getBlockState(pos).is(souvenir)).count();
                    test.assertTrue(count == 1, "One corresponding miniature per " + name + ", got " + count);
                }
            }
            test.assertTrue(samples == 3,"Expected three legal candidates for "+name+", got "+samples);
        }
        test.succeed();
    }
}
