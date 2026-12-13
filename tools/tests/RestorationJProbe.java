import com.foam.relict.restoration.RestorationContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.client.OldWorldMusic;
import com.foam.relict.world.OldWorldKeys;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/** Native callbacks/codecs and MusicManager with silent fake audio; no save or GPU. */
class RestorationJProbe {
    static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
    static class SoilWorld extends net.minecraft.server.level.ServerLevel {
        int brightness=15;Map<BlockPos,BlockEntity> entities;Map<BlockPos,BlockState> blocks;
        private SoilWorld(){super(null,null,null,null,null,null,null,false,0L,List.of(),true,null);}
        @Override public BlockState getBlockState(BlockPos p){return blocks.getOrDefault(p,p.getY()<=64?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());}
        @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
        @Override public boolean isAreaLoaded(BlockPos p,int radius){return true;}
        @Override public int getMaxLocalRawBrightness(BlockPos p){return brightness;}
        @Override public boolean setBlockAndUpdate(BlockPos p,BlockState state){blocks.put(p.immutable(),state);return true;}
        @Override public BlockEntity getBlockEntity(BlockPos p){return entities.get(p);}
    }
    static SoilWorld soil()throws Exception{var w=(SoilWorld)ExpansionEProbe.allocate(SoilWorld.class);w.blocks=new HashMap<>();w.entities=new HashMap<>();w.brightness=15;return w;}
    static void grass()throws Exception{
        var w=soil();var p=new BlockPos(0,64,0);var target=p.east();var grass=ModBlocks.GRASS_BLOCK.get().defaultBlockState();
        var method=com.foam.relict.block.OldGrassBlock.class.getDeclaredMethod("randomTick",BlockState.class,net.minecraft.server.level.ServerLevel.class,BlockPos.class,RandomSource.class);method.setAccessible(true);
        var r=new net.minecraft.world.level.levelgen.LegacyRandomSource(1){int index;@Override public int nextInt(int bound){return new int[]{2,3,1}[index++%3];}};
        w.blocks.put(p,grass);w.blocks.put(target,ModBlocks.DIRT.get().defaultBlockState());
        method.invoke(ModBlocks.GRASS_BLOCK.get(),grass,w,p,r);check(w.getBlockState(target).is(ModBlocks.GRASS_BLOCK.get()),"Grass actually spreads to PRIM dirt");
        w.blocks.put(target,ModBlocks.DIRT.get().defaultBlockState());w.brightness=0;method.invoke(ModBlocks.GRASS_BLOCK.get(),grass,w,p,r);
        check(w.getBlockState(p).is(ModBlocks.GRASS_BLOCK.get())&&w.getBlockState(target).is(ModBlocks.DIRT.get()),"Night alone neither kills grass nor propagates it");
        w.blocks.put(p.above(),Blocks.STONE.defaultBlockState());method.invoke(ModBlocks.GRASS_BLOCK.get(),grass,w,p,r);check(w.getBlockState(p).is(ModBlocks.DIRT.get()),"Covered grass decays to PRIM dirt, not vanilla");
        w.blocks.put(p.above(),Blocks.AIR.defaultBlockState());w.blocks.put(p,grass);w.blocks.put(target,Blocks.DIRT.defaultBlockState());w.brightness=15;method.invoke(ModBlocks.GRASS_BLOCK.get(),grass,w,p,r);
        check(w.getBlockState(target).is(Blocks.DIRT),"No conversion of vanilla dirt");
    }
    static void chest()throws Exception{
        var w=soil();var p=new BlockPos(0,70,0);var q=p.east();var block=RestorationContent.CHEST.get();
        var left=block.defaultBlockState().setValue(ChestBlock.FACING,Direction.NORTH).setValue(ChestBlock.TYPE,ChestType.LEFT);
        var right=left.setValue(ChestBlock.TYPE,ChestType.RIGHT);w.blocks.put(p,left);w.blocks.put(q,right);
        var a=block.newBlockEntity(p,left);var b=block.newBlockEntity(q,right);a.setLevel(w);b.setLevel(w);w.entities.put(p,a);w.entities.put(q,b);
        check(a.getType()==RestorationContent.CHEST_ENTITY.get(),"Independent chest block entity type");
        var pair=ChestBlock.getContainer(block,left,w,p,true);check(pair!=null&&pair.getContainerSize()==54,"Real native double-chest merger has 54 slots");
        a.setLevel(null);b.setLevel(null); // Container serialization needs no server chunk notifications.
        ((ChestBlockEntity)a).setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD,3));
        var lookup=ExpansionEProbe.lookupForTests;var saved=a.saveWithFullMetadata(lookup);var restored=BlockEntity.loadStatic(p,left,saved,lookup);
        check(restored instanceof RestorationContent.AlphaChestEntity&&((ChestBlockEntity)restored).getItem(0).getCount()==3,"Independent chest inventory survives native NBT save/load");
        check(left.getRenderShape()==RenderShape.MODEL&&left.getShape(w,p).bounds().getXsize()==1,"Alpha chest is a static full cube, not modern animated chest");
    }
    static FeaturePlaceContext<NoneFeatureConfiguration> context(ExpansionEProbe.BlockWorld w,BlockPos p){return new FeaturePlaceContext<>(Optional.empty(),w.level,null,RandomSource.create(1030),p,NoneFeatureConfiguration.INSTANCE);}
    static void features()throws Exception{
        var sand=new ExpansionEProbe.BlockWorld();check(new RestorationContent.CactusPatch().place(context(sand,new BlockPos(8,65,8))),"Old cactus patch places on old sand");
        check(sand.blocks.values().stream().allMatch(s->s.is(RestorationContent.CACTUS.get())),"Cactus patch uses only independent old cactus");
        check(!RestorationContent.CACTUS.get().defaultBlockState().canSurvive(new EcologyHProbe.TreeWorld().level,new BlockPos(0,65,0)),"Cactus rejects grass soil");
        var rock=new EcologyHProbe.TreeWorld();rock.rock=true;
        for(int x=-7;x<24;x++)rock.blocks.put(new BlockPos(x,30,8),Blocks.CAVE_AIR.defaultBlockState());
        check(new RestorationContent.Cavern().place(context(rock,new BlockPos(8,30,8)))&&rock.writes>1500,"Actual large cavern connects to tunnel and carves over 1500 blocks");
        var flooded=new EcologyHProbe.TreeWorld();flooded.rock=true;flooded.blocks.put(new BlockPos(8,30,8),Blocks.WATER.defaultBlockState());
        check(!new RestorationContent.Cavern().place(context(flooded,new BlockPos(8,30,8)))&&flooded.writes==0,"Water aborts before any cavern write");
        var isolated=new EcologyHProbe.TreeWorld();isolated.rock=true;check(!new RestorationContent.Cavern().place(context(isolated,new BlockPos(8,30,8)))&&isolated.writes==0,"No sealed inaccessible cavern bubbles");
        var ore=new ExpansionEProbe.BlockWorld(){@Override BlockState get(BlockPos p){return blocks.getOrDefault(p,ModBlocks.IRON_ORE.get().defaultBlockState());}};
        check(new RestorationContent.UpdateOre().place(context(ore,BlockPos.ZERO))&&ore.writes==4&&ore.blocks.keySet().stream().allMatch(p->p.getY()>=8&&p.getY()<=40),"Update replacement is capped at four existing deep common ores");
        var diamonds=new ExpansionEProbe.BlockWorld(){@Override BlockState get(BlockPos p){return ModBlocks.DIAMOND_ORE.get().defaultBlockState();}};
        check(!new RestorationContent.UpdateOre().place(context(diamonds,BlockPos.ZERO))&&diamonds.writes==0,"Never replaces diamonds");
    }
    static class SilentSounds extends SoundManager {
        Set<SoundInstance> active;int maximum;
        private SilentSounds(){super(null);}
        @Override public void play(SoundInstance sound){active.add(sound);maximum=Math.max(maximum,active.size());}
        @Override public void stop(SoundInstance sound){active.remove(sound);}
        @Override public boolean isActive(SoundInstance sound){return active.contains(sound);}
    }
    static class SilentMinecraft extends Minecraft {
        SilentSounds sounds;
        private SilentMinecraft(){super(null);}
        @Override public SoundManager getSoundManager(){return sounds;}
        @Override public Music getSituationalMusic(){return Musics.GAME;}
    }
    static void music()throws Exception{
        var mc=(SilentMinecraft)ExpansionEProbe.allocate(SilentMinecraft.class);mc.sounds=(SilentSounds)ExpansionEProbe.allocate(SilentSounds.class);mc.sounds.active=new HashSet<>();
        var singleton=Minecraft.class.getDeclaredField("instance");singleton.setAccessible(true);var before=singleton.get(null);singleton.set(null,mc);
        var level=(ExpansionEProbe.CallbackLevel)ExpansionEProbe.allocate(ExpansionEProbe.CallbackLevel.class);mc.level=level;
        var dimension=Level.class.getDeclaredField("dimension");dimension.setAccessible(true);dimension.set(level,OldWorldKeys.OLD_WORLD);
        try{
            var direct=new SelectMusicEvent(Musics.GAME,null);OldWorldMusic.select(direct);
            check(direct.getMusic().getEvent().value()==RestorationContent.MUSIC.get(),"Actual event callback selects pool in old world, dimension="+level.dimension());
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(OldWorldMusic::select);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.start(); // Normally started by FML, absent in this isolated JVM.
            var manager=new MusicManager(mc);var delay=MusicManager.class.getDeclaredField("nextSongDelay");delay.setAccessible(true);delay.setInt(manager,0);
            var current=MusicManager.class.getDeclaredField("currentMusic");current.setAccessible(true);
            for(int i=0;i<400;i++){
                delay.setInt(manager,0);manager.tick();check(manager.isPlayingMusic(new Music(RestorationContent.MUSIC,6000,14400,true)),"Native manager selects old-world pool at iteration "+i+", current="+current.get(manager));
                // Clamp its counter during playback as the real tick loop does.
                manager.tick();mc.sounds.active.clear();manager.tick();int remaining=delay.getInt(manager)+1;
                check(remaining>=6000&&remaining<=14400,"After-end silence is 5-12 minutes, actual ticks="+remaining);
            }
            delay.setInt(manager,0);manager.tick();var old=(SoundInstance)current.get(manager);dimension.set(level,Level.OVERWORLD);manager.tick();
            check(!mc.sounds.active.contains(old)&&mc.sounds.maximum==1,"Exit stops old track; native manager never overlaps background sounds");
            var vanilla=new SelectMusicEvent(Musics.GAME,null);OldWorldMusic.select(vanilla);check(vanilla.getMusic()==Musics.GAME&&!vanilla.isCanceled(),"Overworld idle selection is completely untouched");
        }finally{singleton.set(null,before);}
    }
    static void terrain()throws Exception{
        var lookup=ExpansionEProbe.lookupForTests;var ops=net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,lookup);
        var settings=NoiseGeneratorSettings.DIRECT_CODEC.parse(ops,ExpansionEProbe.json("worldgen/noise_settings/old_world.json")).getOrThrow();
        var source=BiomeSource.CODEC.parse(ops,ExpansionEProbe.json("dimension/old_world.json").getAsJsonObject().getAsJsonObject("generator").get("biome_source")).getOrThrow();
        for(long seed:new long[]{1030,42,8675309}){
            var random=RandomState.create(settings,lookup.lookupOrThrow(Registries.NOISE),seed);var counts=new TreeMap<String,Integer>();int high=0,max=0,flat=0;double nearestDesert=1e9;
            for(int x=-2048;x<=2048;x+=64)for(int z=-2048;z<=2048;z+=64){
                String biome=source.getNoiseBiome(x>>2,16,z>>2,random.sampler()).unwrapKey().orElseThrow().location().getPath();counts.merge(biome,1,Integer::sum);
                int y=(int)Math.floor(32*random.router().finalDensity().compute(new DensityFunction.SinglePointContext(x,0,z)));max=Math.max(max,y);if(y>=96)high++;
                int next=(int)Math.floor(32*random.router().finalDensity().compute(new DensityFunction.SinglePointContext(x+16,0,z)));if(y>=62&&Math.abs(y-next)<=1)flat++;
                if(biome.equals("old_desert")&&y>=62)nearestDesert=Math.min(nearestDesert,Math.hypot(x,z));
            }
            System.out.println("J TERRAIN seed="+seed+" biomes="+counts+" peak="+max+" high96="+high+" flat-land="+flat+" nearest-dry-desert~"+(int)nearestDesert);
            check(counts.size()==5&&counts.getOrDefault("old_desert",0)>40&&counts.getOrDefault("old_mountains",0)>200,"Five visible ecological regions including desert and mountains");
            check(max>=110&&max<128&&high>80&&flat>800&&nearestDesert<1800,"Real height noise retains plains and creates mountain ranges within old height cap");
        }
        for(String n:List.of("classic_chest","classic_iron_block","classic_gold_block","classic_iron_block_ingots","classic_gold_block_ingots","classic_diamond_block_from_modern","classic_diamond_block_to_modern"))
            net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops,ExpansionEProbe.json("recipe/"+n+".json")).getOrThrow();
        net.minecraft.world.level.storage.loot.LootTable.DIRECT_CODEC.parse(ops,ExpansionEProbe.json("loot_table/chests/old_house_supplies.json")).getOrThrow();
    }
    static void armPose()throws Exception{
        var ext=com.foam.relict.client.ClassicArmPose.BLOCK;
        check(Boolean.FALSE.equals(ext.getParameter(0)),"Old sword pose affects only one arm");
        var transform=(net.neoforged.neoforge.client.IArmPoseTransformer)ext.getParameter(1);
        var root=net.minecraft.client.model.HumanoidModel.createMesh(net.minecraft.client.model.geom.builders.CubeDeformation.NONE,0).getRoot().bake(64,64);
        var model=new net.minecraft.client.model.HumanoidModel<>(root);model.rightArm.xRot=.4F;model.leftArm.xRot=.4F;
        transform.applyTransform(model,null,net.minecraft.world.entity.HumanoidArm.RIGHT);
        transform.applyTransform(model,null,net.minecraft.world.entity.HumanoidArm.LEFT);
        check(Math.abs(model.rightArm.xRot-(.2F-(float)Math.PI*.4F))<.00001F&&model.rightArm.xRot==model.leftArm.xRot&&model.rightArm.yRot==-model.leftArm.yRot,"Actual old third-person arm transformer has mirrored 72/30-degree stance");
        // Check the extension descriptor against the real 1.21.1 constructor.
        net.minecraft.client.model.HumanoidModel.ArmPose.class.getDeclaredConstructor(String.class,int.class,boolean.class,net.neoforged.neoforge.client.IArmPoseTransformer.class);
    }
    static void resources()throws Exception{
        var root=java.nio.file.Path.of("src/main/resources/assets/relict");
        var sounds=com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(root.resolve("sounds.json"))).getAsJsonObject().get("old_world_music");
        var gson=new com.google.gson.GsonBuilder().registerTypeAdapter(net.minecraft.client.resources.sounds.SoundEventRegistration.class,new net.minecraft.client.resources.sounds.SoundEventRegistrationSerializer()).create();
        var registration=gson.fromJson(sounds,net.minecraft.client.resources.sounds.SoundEventRegistration.class);
        var pool=new WeighedSoundEvents(RestorationContent.MUSIC.getId(),null);
        check(registration.getSounds().size()==8,"Native sound JSON contains exactly eight tracks");
        for(var sound:registration.getSounds()){
            check(sound.getWeight()==1&&sound.shouldStream()&&sound.getType()==net.minecraft.client.resources.sounds.Sound.Type.FILE&&sound.getLocation().getNamespace().equals("minecraft"),"Equal-weight streamed vanilla files, never copied songs");pool.addSound(sound);
        }
        var counts=new HashMap<String,Integer>();var random=RandomSource.create(1030);
        for(int i=0;i<10000;i++)counts.merge(pool.getSound(random).getLocation().toString(),1,Integer::sum);
        check(counts.size()==8&&counts.values().stream().allMatch(n->n>1000&&n<1500),"Native weighted selection actually selects all eight equally weighted files");
        for(String model:List.of("grass_block","classic_chest_single","classic_chest_left","classic_chest_right","classic_cactus","classic_iron_block","classic_gold_block","classic_diamond_block","update_block"))
            check(net.minecraft.client.renderer.block.model.BlockModel.fromString(java.nio.file.Files.readString(root.resolve("models/block/"+model+".json")))!=null,"Native model parser: "+model);
    }
    public static void main(String[] args)throws Exception{
        ExpansionEProbe.main(args);RestorationContent.BLOCKS.getEntries().forEach(b->b.get().getStateDefinition().getPossibleStates().forEach(BlockState::initCache));
        grass();chest();features();armPose();resources();music();terrain();
        System.out.println("J PASS: native grass propagation/decay, 54-slot chest and saved inventory, cactus, connected dry cavern/abort, bounded ore substitution, 400 actual MusicManager after-end delays and no-overlap/dimension-exit, five-biome terrain, recipes and hut loot.");
    }
}
