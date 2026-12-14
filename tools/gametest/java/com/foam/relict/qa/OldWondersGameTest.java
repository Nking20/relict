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
                case QANAT -> level.getFluidState(p.below(8)).isSource()&&level.getBlockState(p.below()).is(Blocks.LADDER);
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
    @GameTest(template="survival_update")
    public static void souvenirs(GameTestHelper test){
        var level=test.getLevel();
        var at=test.absolutePos(new BlockPos(1,2,1));
        for(var entry:java.util.List.of(PrimContent.MOAI,PrimContent.MOSSY_MOAI,PrimContent.RED_HAT_MOAI,
                PrimContent.MINI_MINECART,PrimContent.MINI_PYRAMID)){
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
