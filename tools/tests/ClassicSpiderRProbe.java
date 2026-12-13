import com.foam.relict.historical.*;
import com.foam.relict.client.ClassicSpiderRenderer;
import com.foam.relict.restoration.BetaContent;
import com.foam.relict.world.OldWorldKeys;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.JumpControl;
import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Native entity, AI and biome/spawn-predicate checks in an isolated JVM, not a player save. */
class ClassicSpiderRProbe {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static class World extends net.minecraft.server.level.ServerLevel {
        ResourceKey<Level> id;int step;
        private World(){super(null,null,null,null,null,null,null,false,0L,List.of(),true,null);}
        @Override public net.minecraft.world.flag.FeatureFlagSet enabledFeatures(){return net.minecraft.world.flag.FeatureFlags.VANILLA_SET;}
        @Override public ResourceKey<Level> dimension(){return id;}
        @Override public List<ServerPlayer> players(){return List.of();}
        @Override public boolean isThundering(){return false;}
        @Override public BlockGetter getChunkForCollisions(int x,int z){return this;}
        @Override public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos p){
            return p.getY()<=64||p.getY()<65+step?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState();
        }
        @Override public boolean isEmptyBlock(BlockPos pos){return getBlockState(pos).isAir();}
    }
    static class Region extends ExpansionEProbe.BlockWorld {
        final World world;final DimensionType type;int light;Difficulty difficulty=Difficulty.NORMAL;
        Region(World world,DimensionType type){this.world=world;this.type=type;}
        @Override public Object invoke(Object proxy,Method method,Object[] args)throws Throwable{
            return switch(method.getName()){
                case "getLevel"->world;case "dimensionType"->type;case "getDifficulty"->difficulty;
                case "getBrightness","getMaxLocalRawBrightness"->light;
                default->super.invoke(proxy,method,args);
            };
        }
    }
    static class JumpCounter extends JumpControl {
        int count;JumpCounter(Mob mob){super(mob);}
        @Override public void jump(){count++;}
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void main(String[] args)throws Exception{
        VillageSpawnPProbe.main(args);
        var attrs=net.neoforged.neoforge.common.CommonHooks.class.getDeclaredField("FORGE_ATTRIBUTES");attrs.setAccessible(true);
        ((Map)attrs.get(null)).put(HistoricalContent.CLASSIC_SPIDER.get(),ClassicSpider.attributes().build());
        var world=(World)ExpansionEProbe.allocate(World.class);world.id=OldWorldKeys.OLD_WORLD;
        var spider=HistoricalContent.CLASSIC_SPIDER.get().create(world);
        check(spider.getHealth()==20&&spider.getMaxHealth()==20,"Actual initialized twenty HP");
        check(!Spider.class.isAssignableFrom(ClassicSpider.class),"No inherited modern spider jockey/potion AI");
        spider.horizontalCollision=true;check(!spider.onClimbable(),"Wall collision does not enable climbing");
        check(spider.getNavigation() instanceof GroundPathNavigation&&!(spider.getNavigation() instanceof WallClimberNavigation),"Only ground navigation");
        check(spider.goalSelector.getAvailableGoals().size()==1&&spider.goalSelector.getAvailableGoals().iterator().next().getGoal() instanceof ClassicSpider.BasicBrain,"Only simple custom movement goal");
        var counter=new JumpCounter(spider);var jump=Mob.class.getDeclaredField("jumpControl");jump.setAccessible(true);jump.set(spider,counter);
        spider.moveTo(0,65,0,0,0);spider.setOnGround(true);spider.horizontalCollision=false;
        var brain=new ClassicSpider.BasicBrain(spider);brain.start();for(int i=0;i<400;i++)brain.tick();
        check(counter.count==0&&spider.getDeltaMovement().y==0,"No idle flat-ground bouncing");
        world.step=2;spider.horizontalCollision=true;for(int i=0;i<120;i++)brain.tick();
        check(counter.count==0&&!spider.onClimbable(),"No repeated jumping up a two-block wall");
        world.step=1;for(int i=0;i<200;i++)brain.tick();check(counter.count>0,"A supported one-block obstacle can be hopped");
        check(ClassicSpider.canLeap(true,9,0,0)&&!ClassicSpider.canLeap(false,9,0,0)
            &&!ClassicSpider.canLeap(true,0,0,0)&&!ClassicSpider.canLeap(true,49,0,0)
            &&!ClassicSpider.canLeap(true,9,5,0),"Leap needs ground, forward range and cooldown");
        var look=ClassicSpider.class.getDeclaredMethod("getAmbientSound");look.setAccessible(true);
        check(look.invoke(spider)==BetaContent.SPIDER_AMBIENT.get(),"Historical own sound event");
        check(HistoricalContent.CLASSIC_SPIDER_EGG.get().getType(new net.minecraft.world.item.ItemStack(HistoricalContent.CLASSIC_SPIDER_EGG.get()))==HistoricalContent.CLASSIC_SPIDER.get(),"Independent egg");
        var root=ClassicSpiderRenderer.layer().bakeRoot();var cubes=net.minecraft.client.model.geom.ModelPart.class.getDeclaredField("cubes");cubes.setAccessible(true);
        int count=0;for(var part:root.getAllParts().toList())count+=((List<?>)cubes.get(part)).size();check(count==11,"Three body boxes plus eight legs");
        check(ClassicSpiderRenderer.class.getSuperclass()==net.minecraft.client.renderer.entity.MobRenderer.class,"No vanilla spider emissive renderer");
        var model=new net.minecraft.client.model.SpiderModel<ClassicSpider>(root);
        for(float facing:new float[]{0,90,180,270}){model.setupAnim(spider,0,0,0,facing,0);check(Float.isFinite(root.getChild("head").yRot),"Four model facings");}
        var ops=net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,ExpansionEProbe.lookupForTests);
        var dimension=DimensionType.DIRECT_CODEC.parse(ops,ExpansionEProbe.json("dimension_type/old_world.json")).getOrThrow();
        Map<EntityType<?>,RegisterSpawnPlacementsEvent.MergedSpawnPredicate<?>> map=new HashMap<>();
        ClassicSpider.registerSpawns(new RegisterSpawnPlacementsEvent(map));var entry=map.get(HistoricalContent.CLASSIC_SPIDER.get());
        check(map.size()==1&&entry.getSpawnType()==SpawnPlacementTypes.ON_GROUND,"Placement event changes own type only");
        var predicate=(SpawnPlacements.SpawnPredicate<ClassicSpider>)entry.build();var region=new Region(world,dimension);var at=new BlockPos(0,65,0);
        check(predicate.test(HistoricalContent.CLASSIC_SPIDER.get(),region.level,MobSpawnType.NATURAL,at,RandomSource.create(1)),"Natural old-world dark spawn allowed");
        world.id=Level.OVERWORLD;check(!predicate.test(HistoricalContent.CLASSIC_SPIDER.get(),region.level,MobSpawnType.NATURAL,at,RandomSource.create(1)),"No natural overworld spawn");
        world.id=OldWorldKeys.OLD_WORLD;region.light=15;check(!predicate.test(HistoricalContent.CLASSIC_SPIDER.get(),region.level,MobSpawnType.NATURAL,at,RandomSource.create(1)),"No bright natural spawn");
        region.light=0;region.difficulty=Difficulty.PEACEFUL;check(!predicate.test(HistoricalContent.CLASSIC_SPIDER.get(),region.level,MobSpawnType.NATURAL,at,RandomSource.create(1)),"No peaceful spawn");
        for(String biome:List.of("old_plains","old_forest","old_birch_forest","old_desert","old_mountains","old_ocean","old_river")){
            var json=ExpansionEProbe.json("worldgen/biome/"+biome+".json").getAsJsonObject();int occurrences=0;
            for(var mob:json.getAsJsonObject("spawners").getAsJsonArray("monster")){
                String id=mob.getAsJsonObject().get("type").getAsString();check(!id.equals("minecraft:spider"),"No duplicate modern spider in own biome");
                if(id.equals("relict:classic_spider")){occurrences++;check(mob.getAsJsonObject().get("weight").getAsInt()==100,"Original spider weight retained");}
            }
            check(occurrences==1,"Exactly one Classic spider entry in "+biome);
        }
        var loot=ExpansionEProbe.json("loot_table/entities/classic_spider.json");LootTable.DIRECT_CODEC.parse(ops,loot).getOrThrow();
        check(loot.toString().contains("minecraft:brown_mushroom")&&!loot.toString().contains("spider_eye"),"No modern spider-eye loot");
        System.out.println("R PASS: native 20HP, no climbing, ground-only navigation, simple AI/idle/obstacle/leap tests, old sound and egg, 11 cubes/four facings, actual dimension/darkness/peaceful spawn predicates, seven biome entries and classic loot.");
    }
}
