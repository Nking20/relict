package com.foam.relict.qa;

import com.foam.relict.prim.PrimContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.world.OldWonders;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.*;
import static com.foam.relict.world.FarmsteadStructure.id;

@GameTestHolder("relict_playtest_fixes")
@PrefixGameTestTemplate(false)
public final class OldWondersGameTest {
    @GameTest(template="survival_update",timeoutTicks=400)
    public static void anomalyRegionsGenerateAcrossChunks(GameTestHelper test) {
        var old=test.getLevel().getServer().getLevel(com.foam.relict.world.OldWorldKeys.OLD_WORLD);
        var source=old.getChunkSource();
        var generator=(com.foam.relict.world.OldWorldChunkGenerator)source.getGenerator();
        var randomState=source.randomState();
        var biomeSource=generator.getBiomeSource();
        var biomes=old.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        var heightmap=Heightmap.Types.OCEAN_FLOOR_WG;
        int sea=generator.getSeaLevel();

        for(String name:new String[]{"classic_chunk","infdev_chunk","error_chunk"}){
            var biome=id(name);
            boolean found=false;
            search:for(int radius=0;radius<=160;radius++){
                for(var offset:BlockPos.spiralAround(BlockPos.ZERO,radius,Direction.EAST,Direction.SOUTH)){
                    if(Math.max(Math.abs(offset.getX()),Math.abs(offset.getZ()))!=radius)continue;
                    int x=offset.getX()*32+8,z=offset.getZ()*32+8;
                    if(!biomeSource.getNoiseBiome(x>>2,16,z>>2,randomState.sampler()).is(biome))continue;
                    var samples=java.util.List.of(new BlockPos(x,0,z),new BlockPos(x+16,0,z),new BlockPos(x-16,0,z),
                            new BlockPos(x,0,z+16),new BlockPos(x,0,z-16));
                    if(samples.stream().anyMatch(p->!biomeSource.getNoiseBiome(p.getX()>>2,16,p.getZ()>>2,randomState.sampler()).is(biome)))continue;
                    var tops=samples.stream().map(p->generator.getBaseHeight(p.getX(),p.getZ(),heightmap,old,randomState)).toList();
                    boolean distinctive=switch(name){
                        case "classic_chunk" -> tops.stream().filter(y->y==sea+8).count()>=2;
                        case "infdev_chunk" -> tops.stream().anyMatch(y->y>sea+40);
                        default -> java.util.Collections.max(tops)-java.util.Collections.min(tops)>=12;
                    };
                    if(!distinctive)continue;
                    var highestSample=samples.get(tops.indexOf(java.util.Collections.max(tops)));
                    if(name.equals("infdev_chunk")&&!generator.getBaseColumn(highestSample.getX(),highestSample.getZ(),old,randomState)
                            .getBlock(sea+28).isAir())continue;

                    for(int i=0;i<samples.size();i++){
                        var pos=samples.get(i);
                        var chunkPos=new net.minecraft.world.level.ChunkPos(pos);
                        var chunk=new net.minecraft.world.level.chunk.ProtoChunk(chunkPos,
                                net.minecraft.world.level.chunk.UpgradeData.EMPTY,old,biomes,null);
                        generator.fillFromNoise(null,randomState,null,chunk).join();
                        generator.applyLegacySurface(chunk);
                        var top=pos.atY(tops.get(i)-1);
                        var expected=generator.getBaseColumn(pos.getX(),pos.getZ(),old,randomState).getBlock(top.getY());
                        test.assertTrue(!expected.isAir()&&chunk.getBlockState(top)==expected,"Matching terrain in adjacent chunks for "+name);
                        test.assertTrue(chunk.getBlockState(top.above()).isAir(),"Height matches the generated surface for "+name);
                    }
                    System.out.println("Relict biome "+name+" crosses five chunks near "+x+","+z+" with surface heights "+tops);
                    found=true;
                    break search;
                }
            }
            test.assertTrue(found,"Could not find adjacent chunks with distinctive terrain for "+name);
        }
        test.succeed();
    }

    @GameTest(template="survival_update",timeoutTicks=400)
    public static void commands(GameTestHelper test) throws Exception {
        var level=test.getLevel();
        var cmd=level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
        var dispatcher=level.getServer().getCommands().getDispatcher();
        var chunk=level.getChunk(test.absolutePos(BlockPos.ZERO)).getPos();
        int i=0;
        for(String name:new String[]{"moai","qanat","dolmen","pixel_art","pixel_art_eclipse","pixel_art_acorn",
                "pixel_art_fish","classic_chunk","infdev_chunk","error_chunk"}){
            var pos=chunk.getBlockAt(8,0,8).offset(64+(i%4)*48,0,64+(i/4)*48);
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)level.getChunkAt(pos.offset(x*16,0,z*16));
            int y=level.getHeight(Heightmap.Types.OCEAN_FLOOR,pos.getX(),pos.getZ());
            String line="place "+(i<4?"structure":"feature")+" relict:"+name+" "+pos.getX()+" "+y+" "+pos.getZ();
            test.assertTrue(dispatcher.execute(line,cmd)>0,line);
            i++;
        }
        var old=level.getServer().getLevel(com.foam.relict.world.OldWorldKeys.OLD_WORLD);
        for(var name:new String[]{"classic_chunk","infdev_chunk","error_chunk"}){
            test.assertTrue(dispatcher.execute("locate biome relict:"+name,cmd.withLevel(old)
                    .withPosition(new net.minecraft.world.phys.Vec3(0,80,0)))>=0,"Locate "+name);
        }
        for(var name:new String[]{"moai","qanat","dolmen","pixel_art"}){
            // The game test server disables automatic structure starts. Generate one native
            // candidate on the configured grid, then exercise the actual locate dispatcher.
            var registries=old.registryAccess();
            var structure=registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(id(name));
            var set=registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET).get(id(name));
            var grid=(net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement)set.placement();
            var source=old.getChunkSource();
            var gen=source.getGenerator();
            boolean found=false;
            outer:for(int r=0;r<=40;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                if(Math.max(Math.abs(x),Math.abs(z))!=r)continue;
                var cp=grid.getPotentialStructureChunk(old.getSeed(),x*grid.spacing(),z*grid.spacing());
                var start=structure.generate(registries,gen,gen.getBiomeSource(),source.randomState(),
                        old.getStructureManager(),old.getSeed(),cp,0,old,structure.biomes()::contains);
                if(!start.isValid())continue;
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
                found=true;
                break outer;
            }
            test.assertTrue(found,"No candidate for "+name);
        }
        test.succeed();
    }
    @GameTest(template="survival_update",timeoutTicks=400)
    public static void sites(GameTestHelper test){
        var level=test.getLevel();
        var chunk=level.getChunk(test.absolutePos(BlockPos.ZERO)).getPos();
        var p=chunk.getBlockAt(8,level.getMaxBuildHeight()-48,8);
        for(var kind:OldWonders.Kind.values()){
            for(int dx=-8;dx<=7;dx++)for(int dz=-8;dz<=7;dz++){
                var at=p.offset(dx,0,dz);
                int top=level.getHeight(Heightmap.Types.WORLD_SURFACE,at.getX(),at.getZ());
                for(int h=-9;h<Math.max(0,top-p.getY());h++)
                    level.setBlock(at.above(h),(h<0?ModBlocks.STONE.get():Blocks.AIR).defaultBlockState(),2);
            }
            test.assertTrue(OldWonders.generate(level,p,Direction.NORTH,kind,RandomSource.create(62),p.getY()-1),"Placement "+kind);
            boolean valid=switch(kind){
                case QANAT -> level.getBlockState(p.offset(0,-9,0)).is(com.foam.relict.restoration.TempleContent.CUT.get())
                        && level.getFluidState(p.below(8)).isSource()&&level.getBlockState(p.below()).is(Blocks.LADDER);
                case DOLMEN -> !level.isEmptyBlock(p.south(2));
                case FAULT -> level.isEmptyBlock(p.offset(-1,-1,-1))&&!level.isEmptyBlock(p.offset(-1,4,2));
                case CLASSIC -> level.getBlockState(p).is(ModBlocks.GRASS_BLOCK.get());
                case INFDEV -> level.isEmptyBlock(p.above(4))&&level.getHeight(Heightmap.Types.WORLD_SURFACE,p.getX(),p.getZ())>p.getY()+12;
                case MOAI -> !level.isEmptyBlock(p)||!level.isEmptyBlock(p.north(2));
                case MOSAIC -> !level.isEmptyBlock(p)||java.util.stream.IntStream.rangeClosed(-6,6)
                        .anyMatch(i->!level.getBlockState(p.below().east(i)).is(ModBlocks.STONE.get()));
            };
            test.assertTrue(valid,"Recognizable feature "+kind);
        }
        test.succeed();
    }
    @GameTest(template="survival_update",timeoutTicks=200)
    public static void potatoMoaiRuins(GameTestHelper test) {
        var level=test.getLevel();
        var baseChunk=level.getChunk(test.absolutePos(BlockPos.ZERO)).getPos();
        var pieceType=(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.ContextlessType)
                net.minecraft.core.registries.BuiltInRegistries.STRUCTURE_PIECE.get(id("potato_region_site"));
        for(int variant=0;variant<6;variant++){
            var at=baseChunk.getBlockAt(8,0,8).offset(256+48*(variant%3),0,240+48*(variant/3));
            level.getChunkAt(at);
            int surface=level.getHeight(Heightmap.Types.WORLD_SURFACE,at.getX(),at.getZ())-1;
            var center=at.atY(surface);
            var bounds=new net.minecraft.world.level.levelgen.structure.BoundingBox(
                    center.getX()-14,surface-18,center.getZ()-14,center.getX()+14,surface+16,center.getZ()+14);
            long seed=0;
            while(RandomSource.create(seed).nextInt(6)!=variant)seed++;

            var tag=new net.minecraft.nbt.CompoundTag();
            tag.put("BB",net.minecraft.world.level.levelgen.structure.BoundingBox.CODEC
                    .encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,bounds).getOrThrow());
            tag.putInt("O",-1);
            tag.putString("Kind","MOAI");
            tag.putLong("Center",center.asLong());
            tag.putLong("Seed",seed);
            var piece=pieceType.load(tag);
            var untouched=center.offset(12,3,10);
            level.setBlock(untouched,Blocks.STONE.defaultBlockState(),2);
            for(int x=bounds.minX()>>4;x<=bounds.maxX()>>4;x++)for(int z=bounds.minZ()>>4;z<=bounds.maxZ()>>4;z++){
                var chunk=level.getChunk(x,z).getPos();
                var clip=new net.minecraft.world.level.levelgen.structure.BoundingBox(chunk.getMinBlockX(),
                        level.getMinBuildHeight(),chunk.getMinBlockZ(),chunk.getMaxBlockX(),
                        level.getMaxBuildHeight()-1,chunk.getMaxBlockZ());
                piece.postProcess(level,level.structureManager(),level.getChunkSource().getGenerator(),
                        RandomSource.create(seed),clip,chunk,center);
            }
            test.assertTrue(level.getBlockState(untouched).is(Blocks.STONE),"Ground outside the ruin is undisturbed");
            boolean placed=switch(variant){
                case 0 -> level.getBlockState(center.above(12)).is(com.foam.relict.world.PotatoIslandBlocks.POTONE.get());
                case 1 -> level.getBlockState(center.above(14)).is(Blocks.RED_SANDSTONE);
                case 2 -> level.getBlockState(center.offset(0,6,-3)).is(com.foam.relict.world.PotatoIslandBlocks.GRAVTATER.get());
                case 3 -> level.getBlockState(center.offset(-2,7,0)).is(com.foam.relict.world.PotatoIslandBlocks.GRAVTATER.get());
                case 4 -> level.getBlockState(center.offset(-8,10,-2)).is(com.foam.relict.world.PotatoIslandBlocks.POTONE.get())
                        &&level.getBlockState(center.offset(8,10,-1)).is(com.foam.relict.world.PotatoIslandBlocks.POTONE.get());
                default -> level.getBlockState(center.offset(-3,1,-1)).is(com.foam.relict.world.PotatoIslandBlocks.POTATO_MOAI.get())
                        &&level.getBlockState(center.offset(3,1,-1)).is(com.foam.relict.world.PotatoIslandBlocks.GOLDEN_POTATO_MOAI.get());
            };
            test.assertTrue(placed,"Potato moai ruin variant "+variant+" near "+center
                    +" outer pedestals "+level.getBlockState(center.offset(-3,1,-1))
                    +" and "+level.getBlockState(center.offset(3,1,-1)));
        }
        test.succeed();
    }

    @GameTest(template="survival_update")
    public static void souvenirs(GameTestHelper test){
        var level=test.getLevel();
        var at=test.absolutePos(new BlockPos(1,2,1));
        for(var entry:java.util.List.of(PrimContent.MOAI,PrimContent.MOSSY_MOAI,PrimContent.RED_HAT_MOAI,
                PrimContent.MINI_MINECART,PrimContent.MINI_PYRAMID,
                com.foam.relict.world.PotatoIslandBlocks.POTATO_MOAI,
                com.foam.relict.world.PotatoIslandBlocks.CORRUPTED_POTATO_MOAI,
                com.foam.relict.world.PotatoIslandBlocks.BAKED_POTATO_MOAI,
                com.foam.relict.world.PotatoIslandBlocks.GOLDEN_POTATO_MOAI)){
            var block=entry.get();
            var state=block.defaultBlockState();
            test.assertTrue(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state),"Pickaxe "+entry.getId());
            for(var dir:Direction.Plane.HORIZONTAL){
                var turned=state.setValue(HorizontalDirectionalBlock.FACING,dir);
                level.setBlock(at,turned,2);
                test.assertTrue(level.getBlockState(at)==turned&&!turned.getShape(level,at).isEmpty(),"Facing "+dir);
                test.assertTrue(turned.rotate(Rotation.CLOCKWISE_90).getValue(HorizontalDirectionalBlock.FACING)==dir.getClockWise(),"Rotation");
                var drops=Block.getDrops(turned,level,at,null);
                test.assertTrue(drops.size()==1&&drops.getFirst().is(block.asItem()),"Drops "+entry.getId());
            }
        }
        test.succeed();
    }
}
