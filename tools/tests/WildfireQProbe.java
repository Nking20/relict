import com.foam.relict.historical.*;
import com.foam.relict.client.WildfireRenderer;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.flag.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

/** Isolated native reactor tick/entity/model fixtures; does not open or alter a player save. */
class WildfireQProbe {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static class World extends ServerLevel {
        Map<BlockPos,BlockState> blocks;List<Entity> entities;
        boolean accept=true,loaded=true;Difficulty difficulty=Difficulty.NORMAL;long day;
        private World(){super(null,null,null,null,null,null,null,false,0L,List.of(),true,null);}
        @Override public FeatureFlagSet enabledFeatures(){return FeatureFlags.VANILLA_SET;}
        @Override public BlockState getBlockState(BlockPos pos){return blocks.getOrDefault(pos,Blocks.AIR.defaultBlockState());}
        @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos){return getBlockState(pos).getFluidState();}
        @Override public boolean hasChunkAt(BlockPos pos){return loaded;}
        @Override public Difficulty getDifficulty(){return difficulty;}
        @Override public List<ServerPlayer> players(){return List.of();}
        @Override public long getDayTime(){return day;}
        @Override public void setDayTime(long value){day=value;}
        @Override public boolean setBlock(BlockPos pos,BlockState state,int flags){blocks.put(pos.immutable(),state);return true;}
        @Override public boolean addFreshEntity(Entity entity){if(accept)entities.add(entity);return accept;}
        @Override public <T extends Entity> List<T> getEntitiesOfClass(Class<T> type,AABB box,Predicate<? super T> filter){
            return entities.stream().filter(type::isInstance).map(type::cast).filter(e->box.intersects(e.getBoundingBox())).filter(filter).toList();
        }
        @Override public boolean noCollision(Entity entity){
            for(var entry:blocks.entrySet()){
                var p=entry.getKey();var shape=entry.getValue().getCollisionShape(this,p).move(p.getX(),p.getY(),p.getZ());
                if(Shapes.joinIsNotEmpty(Shapes.create(entity.getBoundingBox()),shape,BooleanOp.AND))return false;
            }
            return true;
        }
    }
    static final BlockPos CORE=new BlockPos(32,64,32);
    static BlockState ACTIVE;
    static World world()throws Exception{
        var w=(World)ExpansionEProbe.allocate(World.class);w.blocks=new HashMap<>();w.entities=new ArrayList<>();
        w.accept=true;w.loaded=true;w.difficulty=Difficulty.NORMAL;
        NetherReactorBlock.dome((x,y,z,air)->w.blocks.put(CORE.offset(x,y,z),air?Blocks.AIR.defaultBlockState():HistoricalContent.OLD_NETHERRACK.get().defaultBlockState()));
        NetherReactorBlock.upperChamber((x,y,z,air)->w.blocks.put(CORE.offset(x,y,z),air?Blocks.AIR.defaultBlockState():HistoricalContent.OLD_NETHERRACK.get().defaultBlockState()));
        w.blocks.put(CORE,ACTIVE);return w;
    }
    static NetherReactorBlock.ReactorEntity core(){return new NetherReactorBlock.ReactorEntity(CORE,ACTIVE);}
    static void tick(World world,NetherReactorBlock.ReactorEntity core,int elapsed)throws Exception{
        var progress=core.getClass().getDeclaredField("progress");progress.setAccessible(true);progress.setInt(core,elapsed);
        NetherReactorBlock.ReactorEntity.tick(world,CORE,ACTIVE,core);
    }
    static boolean spawned(NetherReactorBlock.ReactorEntity core){return core.saveWithoutMetadata(ExpansionEProbe.lookupForTests).getBoolean("WildfireSpawned");}
    @SuppressWarnings({"unchecked","rawtypes"})
    public static void main(String[] args)throws Exception{
        VillageSpawnPProbe.main(args);
        ACTIVE=HistoricalContent.REACTOR.get().defaultBlockState().setValue(NetherReactorBlock.PHASE,1);
        var attr=net.neoforged.neoforge.common.CommonHooks.class.getDeclaredField("FORGE_ATTRIBUTES");attr.setAccessible(true);
        ((Map)attr.get(null)).put(HistoricalContent.WILDFIRE.get(),Wildfire.attributes().build());
        check(HistoricalContent.WILDFIRE_EGG.get().getType(new net.minecraft.world.item.ItemStack(HistoricalContent.WILDFIRE_EGG.get()))==HistoricalContent.WILDFIRE.get(),"Independent spawn egg");
        check(EntityType.BLAZE.getDimensions().width()==.6F&&!HistoricalContent.WILDFIRE.get().equals(EntityType.BLAZE),"Vanilla blaze unchanged");
        check(!Wildfire.shouldShield(true,true,0,false)&&!Wildfire.shouldShield(true,false,20,false)
            &&!Wildfire.shouldShield(true,false,0,true)&&Wildfire.shouldShield(true,false,0,false),"Shield attack/axe/windup windows");
        check(Wildfire.projectileDamage(8,true)==2&&Wildfire.projectileDamage(8,false)==8,"Shield projectile reduction only");
        var world=world();var core=core();tick(world,core,279);
        check(world.entities.isEmpty(),"No encounter before fifteen seconds");tick(world,core,299);
        check(world.entities.size()==1&&spawned(core),"Actual tick spawns one Wildfire after fifteen seconds");
        var mob=(Wildfire)world.entities.getFirst();
        check(mob.belongsTo(CORE)&&mob.isPersistenceRequired()&&mob.getY()==CORE.getY()+24,"Reactor anchor, upper floor and persistence");
        tick(world,core,319);check(world.entities.size()==1,"No repeat on following tick");
        var loaded=core();loaded.loadWithComponents(core.saveWithoutMetadata(ExpansionEProbe.lookupForTests),ExpansionEProbe.lookupForTests);
        world.entities.clear();tick(world,loaded,339);check(world.entities.isEmpty()&&spawned(loaded),"Save/reload and death never duplicate boss");

        var entityTag=new CompoundTag();mob.addAdditionalSaveData(entityTag);
        var copy=HistoricalContent.WILDFIRE.get().create(world);copy.readAdditionalSaveData(entityTag);
        check(copy.belongsTo(CORE)&&copy.isPersistenceRequired(),"Entity anchor survives native NBT");
        world.entities.add(mob);var missingFlag=core();tick(world,missingFlag,299);
        check(world.entities.size()==1&&spawned(missingFlag),"Existing same-core entity deduplicates a stale flag");

        var rejected=world();rejected.accept=false;var retry=core();tick(rejected,retry,299);
        check(!spawned(retry)&&rejected.entities.isEmpty(),"Rejected insertion is not recorded as success");
        rejected.accept=true;tick(rejected,retry,319);check(spawned(retry)&&rejected.entities.size()==1,"Insertion retries safely");
        for(int mode=0;mode<4;mode++){
            var denied=world();var c=core();
            if(mode==0)denied.blocks.put(CORE.above(24),Blocks.STONE.defaultBlockState());
            if(mode==1)denied.blocks.put(CORE.above(24),Blocks.WATER.defaultBlockState());
            if(mode==2)denied.loaded=false;
            if(mode==3)denied.difficulty=Difficulty.PEACEFUL;
            tick(denied,c,299);check(denied.entities.isEmpty()&&!spawned(c),"Blocked/wet/unloaded/peaceful protection mode "+mode);
        }
        var root=WildfireRenderer.layer().bakeRoot();var cubes=net.minecraft.client.model.geom.ModelPart.class.getDeclaredField("cubes");cubes.setAccessible(true);
        int count=0;for(var part:root.getAllParts().toList())count+=((List<?>)cubes.get(part)).size();
        check(count==7&&root.getChild("orbit").getChild("shield_3")!=null,"Seven-cube, independently animated four-shield model");
        var model=new WildfireRenderer.Model(root);
        for(float yaw:new float[]{0,90,180,270}){model.setupAnim(mob,0,0,0,yaw,0);check(Float.isFinite(root.getChild("head").yRot),"Four model facings");}
        var ops=net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,ExpansionEProbe.lookupForTests);
        LootTable.DIRECT_CODEC.parse(ops,ExpansionEProbe.json("loot_table/entities/wildfire.json")).getOrThrow();
        check(NetherReactorBlock.DURATION==1800,"Original ninety-second reactor sequence preserved");
        System.out.println("Q PASS: real delayed top-chamber spawn, no duplicate after save/death/stale flag, failed-add retry, four spawn exclusions, native entity NBT, shield windows, 7-cube model/four facings and loot codec.");
    }
}
