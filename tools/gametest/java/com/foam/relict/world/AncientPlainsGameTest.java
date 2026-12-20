package com.foam.relict.world;

import com.foam.relict.registry.ModBlocks;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_phase1_test")
@PrefixGameTestTemplate(false)
public final class AncientPlainsGameTest {
    @GameTest(batch="ancient_plains",template="survival_update",timeoutTicks=200)
    public static void ancientPlainsGeneration(GameTestHelper test) throws CommandSyntaxException {
        var old=test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var random=old.getChunkSource().randomState();
        var generator=(OldWorldChunkGenerator)old.getChunkSource().getGenerator();
        var source=(OldWorldBiomeSource)generator.getBiomeSource();
        test.assertTrue(source.possibleBiomes().stream().anyMatch(value->value.is(AncientPlains.BIOME)),
                "The ancient biome is indexed for locate");
        for(int i=-18;i<=18;i++){
            test.assertFalse(source.ancientAt(generator.farLandsStart()+224,i*194)
                            ||source.ancientAt(i*194,-generator.farLandsStart()-224),
                    "Ancient overlay never replaces the Far Lands");
        }
        boolean foundPillar=false;
        for(int x=-6000;x<=6000&&!foundPillar;x+=512)for(int z=-6000;z<=6000&&!foundPillar;z+=512){
            var field=generator.monolithField(x,z);
            if(field==null)continue;
            var pillar=field.primary();
            test.assertFalse(source.ancientAt(pillar.x(),pillar.z()),"Ancient plains yield to existing Infdev pillars");
            test.assertTrue(generator.getBaseHeight(pillar.x(),pillar.z(),Heightmap.Types.WORLD_SURFACE_WG,old,random)==128,
                    "Pillar height stays at the legacy ceiling");
            foundPillar=true;
        }
        test.assertTrue(foundPillar,"The world contains an actual historic pillar to compare");
        BlockPos anchor=null,boundary=null;
        search: for(int gx=-12;gx<=12;gx++)for(int gz=-12;gz<=12;gz++){
            int cx=gx*AncientPlains.CELL+AncientPlains.CELL/2,cz=gz*AncientPlains.CELL+AncientPlains.CELL/2;
            if(!source.ancientAt(cx,cz))continue;
            int from=cx,to=cx;
            while(source.ancientAt(from-4,cz)&&cx-from<128)from-=4;
            while(source.ancientAt(to+4,cz)&&to-cx<128)to+=4;
            if(to-from+4<128)continue;
            for(int x=cx-32;x<=cx+32;x+=4)for(int z=cz-32;z<=cz+32;z+=4){
                if(!source.ancientAt(x,z))continue;
                int y=generator.getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,old,random)-1;
                if(generator.getBaseColumn(x,z,old,random).getBlock(y).is(ModBlocks.ANCIENT_GRASS_BLOCK.get())){
                    anchor=new BlockPos(x,y,z);
                    boundary=new BlockPos(to+4,y,cz);
                    break search;
                }
            }
        }
        test.assertTrue(anchor!=null,"Find a natural continuous ancient band at least 128 blocks wide");
        var lookup=old.findClosestBiome3d(biome->biome.is(AncientPlains.BIOME),anchor,192,4,8);
        test.assertTrue(lookup!=null && lookup.getSecond().is(AncientPlains.BIOME),"Vanilla /locate biome service finds ancient plains");
        int distance=old.getServer().getCommands().getDispatcher().execute("locate biome relict:ancient_plains",
                old.getServer().createCommandSourceStack().withLevel(old).withPosition(Vec3.atCenterOf(anchor))
                        .withPermission(4).withSuppressedOutput());
        test.assertTrue(distance<=16,"Actual /locate biome resolves the ancient plains by registry ID");
        var chunk=old.getChunk(anchor);
        test.assertTrue(chunk.getNoiseBiome(anchor.getX()>>2,16,anchor.getZ()>>2).is(AncientPlains.BIOME),"Saved biome is ancient plains");
        test.assertTrue(!old.getChunk(boundary).getNoiseBiome(boundary.getX()>>2,16,boundary.getZ()>>2).is(AncientPlains.BIOME),
                "A real new chunk palette agrees just outside the sampled boundary");
        test.assertTrue(old.getBlockState(anchor).is(ModBlocks.ANCIENT_GRASS_BLOCK.get()),"Actual ancient grass agrees with the column query");
        test.assertTrue(old.getBlockState(anchor.below()).is(ModBlocks.ANCIENT_COBBLESTONE.get()),"Ancient cobble under actual grass");
        test.assertTrue(old.getBlockState(anchor.atY(0)).is(Blocks.BEDROCK),"Preserve bottom bedrock");
        test.assertTrue(ModBlocks.DANDELION.get().defaultBlockState().canSurvive(old,anchor.above()),"Dandelion can grow on ancient grass");
        var biome=chunk.getNoiseBiome(anchor.getX()>>2,16,anchor.getZ()>>2).value();
        var features=new HashSet<ResourceLocation>();
        biome.getGenerationSettings().features().forEach(step->step.forEach(feature->feature.unwrapKey()
                .ifPresent(key->features.add(key.location()))));
        test.assertTrue(features.equals(Set.of(ResourceLocation.parse("relict:ancient_plains_oak"),
                ResourceLocation.parse("relict:ancient_plains_dandelion"))),"Only the two designated decoration features are registered in the biome");
        var configured=old.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var flower=configured.get(ResourceLocation.fromNamespaceAndPath("relict","ancient_plains_dandelion"));
        var oak=configured.get(ResourceLocation.fromNamespaceAndPath("relict","ancient_plains_oak"));
        test.assertTrue(flower!=null&&oak!=null,"Both sparse feature configurations decode");
        old.removeBlock(anchor.above(),false);
        test.assertTrue(flower.place(old,generator,RandomSource.create(42),anchor.above())
                &&old.getBlockState(anchor.above()).is(ModBlocks.DANDELION.get()),"Actual dandelion placement");
        old.removeBlock(anchor.above(),false);
        test.assertTrue(oak.place(old,generator,RandomSource.create(42),anchor.above())
                &&old.getBlockState(anchor.above()).is(ModBlocks.OAK_LOG.get()),"Actual regular oak placement");
        org.slf4j.LoggerFactory.getLogger(AncientPlainsGameTest.class).info("Ancient plains fixture: seed {}, grass {}, outer {}, locate {}",old.getSeed(),anchor,boundary,lookup.getFirst());
        test.succeed();
    }
}
