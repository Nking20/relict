package com.foam.relict.qa;

import com.foam.relict.april.*;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.prim.*;
import com.foam.relict.registry.ModItems;
import com.foam.relict.world.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.gametest.*;
import static com.foam.relict.world.FarmsteadStructure.id;

@GameTestHolder("relict_playtest_fixes")
@PrefixGameTestTemplate(false)
public final class V59GameTest {
    @GameTest(template="survival_update")
    public static void tracesOnSteppedSeabed(GameTestHelper test){
        var old=test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source=old.getChunkSource();var gen=source.getGenerator();
        var feature=old.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("lost_traces"));
        var sand=com.foam.relict.registry.ModBlocks.SAND.get();
        var stone=com.foam.relict.registry.ModBlocks.STONE.get();
        var water=net.minecraft.world.level.block.Blocks.WATER;
        var air=net.minecraft.world.level.block.Blocks.AIR;
        BlockPos center=null;
        for(int x=-300;x<-100;x++){
            var p=new BlockPos(16*x+8,0,3208);
            if(!gen.getBiomeSource().getNoiseBiome(p.getX()>>2,15,p.getZ()>>2,source.randomState().sampler()).is(id("old_ocean")))continue;
            if(old.getBiome(p.atY(60)).is(id("old_ocean"))){center=p;break;}
        }
        test.assertTrue(center!=null,"Ocean fixture");
        for(int x=-8;x<8;x++)for(int z=-8;z<8;z++){
            var col=center.offset(x,0,z);
            for(int y=39;y<=65;y++)old.setBlock(col.atY(y),(y>63?air:y>=54+(x>0?1:0)?water:stone).defaultBlockState(),2);
        }
        long seed=0;
        while(net.minecraft.util.RandomSource.create(seed).nextInt(36)!=0)seed++;
        test.assertTrue(feature.place(old,gen,net.minecraft.util.RandomSource.create(seed),center),"Ocean feature placed");
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            int height=4-Math.max(Math.abs(x),Math.abs(z));
            var column=center.offset(x,55,z);
            test.assertTrue(old.getBlockState(column.below()).is(x>0?stone:sand),"Supported stepped base");
            for(int i=0;i<height;i++)test.assertTrue(old.getBlockState(column.above(i)).is(sand),"Four tiers");
            test.assertTrue(old.getBlockState(column.above(height)).is(water),"Preserve surrounding water");
        }
        // Provide a natural opening in the same chunk, then exercise both tunnel layouts.
        for(int kind=0;kind<2;kind++){
            for(int x=-8;x<8;x++)for(int z=-8;z<8;z++)for(int y=40;y<=47;y++)
                old.setBlock(center.offset(x,y,z),(x< -2&&y>=42&&y<=44?air:stone).defaultBlockState(),2);
            boolean placed=false;
            for(long n=0;n<256&&!placed;n++){
                var rng=net.minecraft.util.RandomSource.create(n);
                if(rng.nextInt(36)==0||rng.nextInt(12)!=kind)continue;
                placed=feature.place(old,gen,net.minecraft.util.RandomSource.create(n),center);
            }
            test.assertTrue(placed,"Cave trace placed "+kind);
            var marker=kind==0?com.foam.relict.restoration.RestorationContent.CHEST.get():net.minecraft.world.level.block.Blocks.REDSTONE_TORCH;
            boolean markerFound=false;
            for(int x=-8;x<8;x++)for(int z=-8;z<8;z++)if(old.getBlockState(center.offset(x,42,z)).is(marker))markerFound=true;
            test.assertTrue(markerFound,"Cave marker "+kind);
        }
        test.succeed();
    }
    @GameTest(template="survival_update")
    public static void skyCycle(GameTestHelper test){
        int blue=0,meteor=0,mist=0;
        for(long d=0;d<800;d++){
            long start=d*24000;
            test.assertTrue(!OldSky.blue(start+6000)&&OldSky.showerTime(start+6000)<0,"Daylight");
            if(OldSky.blue(start+16000)){blue++;test.assertTrue(d%8==0,"Full moon");}
            if(OldSky.showerTime(start+16500)>=0)meteor++;
            if(OldSky.fogLimit(start+14000)<36)mist++;
        }
        System.out.printf("Relict v59 800 days blue=%d showers-at-16500=%d strange=%d%n",blue,meteor,mist);
        test.assertTrue(blue>0&&blue<60&&meteor>0&&mist>0,"Rare skies are reachable");
        test.succeed();
    }
    @GameTest(template="survival_update")
    public static void caravanPair(GameTestHelper test){
        var level=test.getLevel();
        var center=test.absolutePos(new BlockPos(3,3,3));
        int y=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,center.getX(),center.getZ())+4;
        var at=new BlockPos(center.getX(),y,center.getZ());
        for(int x=-2;x<=2;x++)level.setBlockAndUpdate(at.offset(x,0,0),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        test.assertTrue(com.foam.relict.historical.WandererCaravan.spawn(level,at),"Caravan placement");
        var box=new net.minecraft.world.phys.AABB(at).inflate(4);
        var merchants=level.getEntitiesOfClass(com.foam.relict.historical.RelictWanderer.class,box);
        var pair=level.getEntitiesOfClass(com.foam.relict.historical.HistoricalMobs.WobblySteve.class,box);
        test.assertTrue(merchants.size()==1&&pair.size()==2&&pair.stream().allMatch(s->s.getLeashHolder()==merchants.getFirst()),"Both leads");
        var trader=merchants.getFirst();
        trader.getPersistentData().putLong("relict:caravan_end",level.getGameTime());
        pair.forEach(s->s.getPersistentData().putLong("relict:caravan_end",level.getGameTime()));
        test.runAfterDelay(3,()->{
            test.assertTrue(trader.isRemoved()&&pair.stream().allMatch(s->s.isRemoved()),"Group expires");
            test.succeed();
        });
    }
    @GameTest(template="survival_update")
    public static void twelveRelics(GameTestHelper test){
        var player=test.makeMockServerPlayerInLevel();
        try{
            player.setGameMode(GameType.SURVIVAL);
            var mob=PrimContent.NOTCH.get().create(test.getLevel());
            var pool=TechnicalRelics.rewardPool().stream().distinct().limit(12).toList();
            var hand=InteractionHand.MAIN_HAND;
            for(int i=0;i<12;i++){
                if(i==1){
                    // v0.4.7 saved only the key set. The next donation must preserve that entry.
                    player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)
                            .getCompound("relict:manor").remove("order");
                }
                player.setItemInHand(hand,new ItemStack(pool.get(i),2));
                mob.interact(player,hand);
                int count=player.getItemInHand(hand).getCount();
                mob.interact(player,hand);
                test.assertTrue(count==1&&player.getItemInHand(hand).getCount()==1,"No duplicate consumption "+i);
                var shown=ManorKeeper.collection(player);
                test.assertTrue(shown.equals(pool.subList(0,i+1).stream().map(net.minecraft.core.registries.BuiltInRegistries.ITEM::getKey).toList()),"Chest display order");
                test.assertTrue(ManorKeeper.wearing(player)==(i==11),"12 different relics required");
            }
            test.assertTrue(player.getInventory().countItem(AprilContent.TROPHY_ITEM.get())==1,"Single trophy");
            player.setItemInHand(hand,ItemStack.EMPTY);player.setShiftKeyDown(true);mob.interact(player,hand);
            test.assertTrue(!ManorKeeper.wearing(player),"Hide cape");
            mob.interact(player,hand);
            test.assertTrue(ManorKeeper.wearing(player),"Restore cape");
            player.setShiftKeyDown(false);
            for(int expected:new int[]{2,3,1}){
                mob.interact(player,hand);
                test.assertTrue(ManorKeeper.style(player)==expected && ManorKeeper.wearing(player),"Cycle cape");
                player.setShiftKeyDown(true);
                mob.interact(player,hand);mob.interact(player,hand);
                test.assertTrue(ManorKeeper.style(player)==expected && ManorKeeper.wearing(player),"Preserve selection");
                player.setShiftKeyDown(false);
            }
        }finally{player.server.getPlayerList().remove(player);}
        test.succeed();
    }
    @GameTest(template="survival_update")
    public static void oldPhotographAcceptsBothPapers(GameTestHelper test){
        var recipe=(ShapelessRecipe)test.getLevel().getRecipeManager().byKey(id("old_photograph")).orElseThrow().value();
        for(var paper:List.of(Items.PAPER,ModItems.PAPER.get())){
            var input=CraftingInput.of(3,1,List.of(new ItemStack(paper),new ItemStack(Items.INK_SAC),new ItemStack(Items.ENDER_PEARL)));
            test.assertTrue(recipe.matches(input,test.getLevel()),"Old Photograph must accept "+paper);
        }
        test.succeed();
    }
    @GameTest(template="survival_update")
    public static void samePlayerCannotPayForConcurrentCameras(GameTestHelper test){
        var player=test.makeMockServerPlayerInLevel();
        try{
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.PAPER,2));
            var first=PrimContent.CAMERA.get().create(test.getLevel());
            var second=PrimContent.CAMERA.get().create(test.getLevel());
            first.interact(player,InteractionHand.MAIN_HAND);
            test.assertTrue(player.getMainHandItem().getCount()==2,"Countdown reserves the camera without consuming paper");
            second.interact(player,InteractionHand.MAIN_HAND);
            test.assertTrue(player.getMainHandItem().getCount()==2,"Rejected second camera does not consume paper");
        }finally{player.server.getPlayerList().remove(player);}
        test.succeed();
    }
    @GameTest(template="survival_update",timeoutTicks=180)
    public static void printRoundTrip(GameTestHelper test){
        var player=test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.PAPER,2));
        var camera=PrimContent.CAMERA.get().create(player.level());camera.moveTo(player.position());
        var ticket=PhotoArchive.begin(player,camera);
        test.assertTrue(!ticket.equals(PhotoArchive.LOCAL_ONLY),"Authorized camera");
        var part=new byte[PhotoArchive.PART];Arrays.fill(part,(byte)97);
        PhotoArchive.upload(player,new PhotoArchive.Part(UUID.randomUUID(),0,part));
        PhotoArchive.upload(player,new PhotoArchive.Part(ticket,1,part));
        PhotoArchive.upload(player,new PhotoArchive.Part(ticket,0,new byte[3]));
        var print=PrimContent.PHOTOGRAPH.get();
        test.assertTrue(player.getInventory().countItem(print)==0,"Rejected malformed prints");
        for(int repeat=0;repeat<2;repeat++)for(int i=0;i<3;i++)PhotoArchive.upload(player,new PhotoArchive.Part(ticket,i,part));
        test.succeedWhen(()->{
            test.assertTrue(player.getInventory().countItem(print)==1,"Single-use ticket yields one print after the file write");
            test.assertTrue(player.getInventory().countItem(Items.PAPER)==1,"Only successful print delivery consumes one sheet");
            var stack=player.getInventory().items.stream().filter(s->s.is(print)).findFirst().orElseThrow();
            var tag=PhotoArchive.metadata(stack.copy());
            test.assertTrue(tag.getString("Number").matches("[0-9]{8}")&&PhotoArchive.successor(99999999)==1&&PhotoArchive.successor(12391299)==12391300,"Serial");
            var path=player.server.getWorldPath(LevelResource.ROOT).resolve("relict/photos/"+tag.getUUID("Print")+".rgb.gz");
            try(var stream=new GZIPInputStream(Files.newInputStream(path))){
                var bytes=stream.readAllBytes();
                test.assertTrue(bytes.length==PhotoArchive.SIZE&&bytes[bytes.length-1]==97,"Persisted pixels");
            }catch(IOException failure){throw new java.io.UncheckedIOException(failure);}
            player.server.getPlayerList().remove(player);
        });
    }
    @GameTest(template="survival_update",timeoutTicks=300)
    public static void fiveSites(GameTestHelper test){
        var old=test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source=old.getChunkSource();var gen=source.getGenerator();
        for(String name:List.of("notch_manor","lumber_mill","rail_depot","coast_light","submerged_house")){
            var structure=old.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id(name));
            var set=old.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(id(name.equals("notch_manor")?"notch_manors":"heritage_sites"));
            var grid=(RandomSpreadStructurePlacement)set.placement();
            boolean found=false;
            outer:for(int r=0;r<512/grid.spacing();r++)for(int u=-r;u<=r;u++)for(int v=-r;v<=r;v++){
                if(Math.max(Math.abs(u),Math.abs(v))!=r)continue;
                var c=grid.getPotentialStructureChunk(old.getSeed(),u*grid.spacing(),v*grid.spacing());
                if(!grid.isStructureChunk(source.getGeneratorState(),c.x,c.z))continue;
                if(!structure.biomes().contains(gen.getBiomeSource().getNoiseBiome(c.x*4+2,16,c.z*4+2,source.randomState().sampler())))continue;
                var start=structure.generate(old.registryAccess(),gen,gen.getBiomeSource(),source.randomState(),
                        old.getStructureManager(),old.getSeed(),c,0,old,structure.biomes()::contains);
                if(!start.isValid())continue;
                // GameTestServer disables structure decoration. Use the real candidate and vanilla piece clipping.
                var box=start.getBoundingBox();
                for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++){
                    var part=old.getChunk(x,z).getPos();
                    var clip=new net.minecraft.world.level.levelgen.structure.BoundingBox(part.getMinBlockX(),old.getMinBuildHeight(),part.getMinBlockZ(),
                            part.getMaxBlockX(),old.getMaxBuildHeight()-1,part.getMaxBlockZ());
                    start.placeInChunk(old,old.structureManager(),gen,net.minecraft.util.RandomSource.create(old.getSeed()),clip,part);
                }
                if(name.equals("notch_manor")){
                    var bounds=net.minecraft.world.phys.AABB.of(box);
                    test.assertTrue(old.getEntitiesOfClass(ManorKeeper.class,bounds).size()==1,"One keeper across chunk clips");
                }
                var chest=new BlockPos(box.minX()+2,box.minY()+7,box.minZ()+2);
                if(name.equals("coast_light"))chest=chest.offset(3,9,3);
                test.assertTrue(old.getBlockEntity(chest) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity loot
                        &&loot.getLootTable()!=null,"Real site chest "+name+" "+chest);
                System.out.printf("Relict v59 seed=%d site=%s chest=%s%n",old.getSeed(),name,chest);
                found=true;break outer;
            }
            test.assertTrue(found,"Valid grid start and clipped placement for "+name);
        }
        test.succeed();
    }
}
