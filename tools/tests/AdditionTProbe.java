import com.foam.relict.addition.*;
import com.foam.relict.historical.*;
import com.foam.relict.mixin.BeeNectarAccessor;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** Isolated native probes; no save/client. Mixin's narrow nectar bridge is stubbed explicitly. */
class AdditionTProbe {
    static void check(boolean value,String why){ExpansionEProbe.check(value,why);}
    static class World extends ServerLevel {
        RegistryAccess access;net.minecraft.world.damagesource.DamageSources damage;
        List<Entity> actors;
        GameRules rules;
        private World(){super(null,null,null,null,null,null,null,false,0L,List.of(),true,null);}
        @Override public net.minecraft.world.flag.FeatureFlagSet enabledFeatures(){return net.minecraft.world.flag.FeatureFlags.VANILLA_SET;}
        @Override public RegistryAccess registryAccess(){return access;}
        @Override public GameRules getGameRules(){return rules;}
        @Override public boolean addFreshEntity(Entity entity){actors.add(entity);return true;}
        @Override public net.minecraft.world.damagesource.DamageSources damageSources(){return damage;}
        @Override public net.minecraft.resources.ResourceKey<Level> dimension(){return com.foam.relict.world.OldWorldKeys.OLD_WORLD;}
        @Override public boolean noCollision(Entity e){throw new AssertionError("Forbidden full-world collision during generation");}
        @Override public boolean noCollision(Entity e,AABB b){throw new AssertionError("Forbidden full-world collision during generation");}
        @Override public int getMinBuildHeight(){return 0;}
        @Override public int getHeight(){return 128;}
        @Override public boolean isNight(){return false;}
        @Override public void gameEvent(Holder<net.minecraft.world.level.gameevent.GameEvent> event,Vec3 at,net.minecraft.world.level.gameevent.GameEvent.Context context){}
        @Override public List<net.minecraft.server.level.ServerPlayer> players(){return List.of();}
        @Override public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T particles,double x,double y,double z,int count,double dx,double dy,double dz,double speed){return 0;}
        @Override public BlockState getBlockState(BlockPos p){return p.getY()<=64?ModBlocks.GRASS_BLOCK.get().defaultBlockState():Blocks.AIR.defaultBlockState();}
        @Override public <T extends Entity> List<T> getEntitiesOfClass(Class<T> type,AABB bounds,Predicate<? super T> predicate){return actors.stream().filter(type::isInstance).map(type::cast).filter(predicate).filter(e->e.getBoundingBox().intersects(bounds)).toList();}
    }
    static class Region extends ExpansionEProbe.BlockWorld {
        final World world;boolean accept=true;int collisionChecks;
        Region(World world){this.world=world;}
        @Override BlockState get(BlockPos p){return blocks.getOrDefault(p,p.getY()<=64?ModBlocks.GRASS_BLOCK.get().defaultBlockState():Blocks.AIR.defaultBlockState());}
        @Override public Object invoke(Object proxy,Method method,Object[] args)throws Throwable{
            return switch(method.getName()){
                case "getLevel"->world;
                case "noCollision"->{collisionChecks++;yield true;}
                case "addFreshEntity"->{if(accept)world.actors.add((Entity)args[0]);yield accept;}
                default->super.invoke(proxy,method,args);
            };
        }
    }
    static World world()throws Exception{
        var world=(World)ExpansionEProbe.allocate(World.class);world.actors=new ArrayList<>();
        world.rules=new GameRules();
        var random=Level.class.getDeclaredField("random");random.setAccessible(true);random.set(world,RandomSource.create(1030));
        var damages=new MappedRegistry<net.minecraft.world.damagesource.DamageType>(Registries.DAMAGE_TYPE,Lifecycle.stable());
        ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.DAMAGE_TYPE).listElements().forEach(h->Registry.register(damages,h.key(),h.value()));
        var registries=new ArrayList<Registry<?>>();BuiltInRegistries.REGISTRY.forEach(registries::add);registries.add(damages);
        world.access=new RegistryAccess.ImmutableRegistryAccess(registries);world.damage=new net.minecraft.world.damagesource.DamageSources(world.access);return world;
    }
    static void mining()throws Exception{
        var world=world();var tnt=MiningTnt.prime(world,new BlockPos(0,65,0),null,80);var blast=tnt.createBlast();
        check(tnt.getType()==AdditionContent.PRIMED_TNT.get()&&tnt.getFuse()==80&&tnt.getBlockState().is(AdditionContent.MINING_TNT.get()),"Independent primed type, normal fuse and mining block render state");
        check(blast.getBlockInteraction()==Explosion.BlockInteraction.DESTROY&&blast.radius()==4,"Full normal loot with ordinary strength, not DESTROY_WITH_DECAY");
        var stack=new ItemStack(Items.DIAMOND,64);var item=new ItemEntity(world,0,65,0,stack);var ordinary=new ItemEntity(world,0,65,0,new ItemStack(Items.COBBLESTONE,2));
        var affected=new ArrayList<Entity>(List.of(item));MiningTnt.onDetonate(new ExplosionEvent.Detonate(world,blast,affected));
        check(affected.isEmpty()&&MiningTnt.protectedLoot(item)&&item.isInvulnerable()&&item.getItem().getCount()==64,"Existing loot survives mining blast without losing stack count");
        var nativeBlast=new Explosion(world,null,0,65,0,4,false,Explosion.BlockInteraction.DESTROY);
        affected=new ArrayList<>(List.of(item,ordinary));MiningTnt.onDetonate(new ExplosionEvent.Detonate(world,nativeBlast,affected));
        check(affected.equals(List.of(ordinary))&&!ordinary.isInvulnerable(),"Protected mining loot survives later blasts; unrelated ordinary loot unchanged");
        var collecting=MiningTnt.class.getDeclaredField("COLLECTING");collecting.setAccessible(true);var local=(ThreadLocal<Boolean>)collecting.get(null);
        var fresh=new ItemEntity(world,1,65,0,new ItemStack(Items.RAW_IRON,17));
        local.set(true);try{MiningTnt.onItemJoin(new EntityJoinLevelEvent(fresh,world));}finally{local.set(false);}
        check(MiningTnt.protectedLoot(fresh)&&fresh.isInvulnerable()&&fresh.getItem().getCount()==17,"All new blast drops, including container drops, captured during finalize");
        var expiry=new ItemExpireEvent(fresh);MiningTnt.onExpire(expiry);check(expiry.getExtraLife()>0&&fresh.lifespan==6000,"Mining loot renews lifetime without unbounded lifespan growth");
        check(!fresh.hurt(world.damage.inFire(),100)&&fresh.getItem().getCount()==17,"Protected drop is not burned by newly exposed lava/fire damage");
        MiningTnt.inheritProtection(fresh,ordinary);check(MiningTnt.protectedLoot(ordinary)&&ordinary.isInvulnerable(),"Merge retains protection whichever item entity wins");
        // Same native loot functions as normal block drops, with no explosion-radius parameter.
        var params=new LootParams.Builder(world).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).withParameter(LootContextParams.TOOL,ItemStack.EMPTY).withParameter(LootContextParams.BLOCK_STATE,ModBlocks.STONE.get().defaultBlockState()).create(LootContextParamSets.BLOCK);
        var ctor=LootContext.class.getDeclaredConstructor(LootParams.class,RandomSource.class,HolderGetter.Provider.class,ResourceLocation.class);ctor.setAccessible(true);
        var context=ctor.newInstance(params,RandomSource.create(1030),ExpansionEProbe.lookupForTests.asGetterLookup(),null);
        var survival=net.minecraft.world.level.storage.loot.predicates.ExplosionCondition.survivesExplosion().build();
        var decay=net.minecraft.world.level.storage.loot.functions.ApplyExplosionDecay.explosionDecay().build();
        for(int i=0;i<100;i++){check(survival.test(context),"Every normal block drop survives");check(decay.apply(new ItemStack(Items.RAW_IRON,64),context).getCount()==64,"No count decay");}
        System.out.println("MINING: 100 native loot trials full count, old/new item blast protection, fire/lifetime protection; ordinary items untouched.");
    }
    static void ruins()throws Exception{
        var clip=new BoundingBox(-32,0,-32,64,127,64);
        long seed=java.util.stream.LongStream.range(0,10000).filter(s->
                com.foam.relict.history.HousePopulation.select(s,true,0)==com.foam.relict.history.HousePopulation.Occupant.WANDERER).findFirst().orElseThrow();
        for(int rotation=0;rotation<4;rotation++){
            var world=world();var region=new Region(world);var piece=new OldRuinStructure.RuinPiece(new BlockPos(0,64,0),seed,false,rotation);
            piece.postProcess(region.level,null,null,RandomSource.create(1030),clip,new ChunkPos(0,0),BlockPos.ZERO);
            check(world.actors.size()==3&&region.collisionChecks==3,"One wanderer and the original boat pair spawn with regional collision checks");
            var human=(HistoricalMobs.Human)world.actors.stream().filter(HistoricalMobs.Human.class::isInstance).findFirst().orElseThrow();
            check(!human.isPassenger()&&!human.isResident()&&human.getRestrictCenter().equals(piece.world(new BlockPos(4,1,4))),"New ruins have a mobile wanderer with a home");
            var classic=(HistoricalMobs.WobblySteve)world.actors.stream().filter(HistoricalMobs.WobblySteve.class::isInstance).findFirst().orElseThrow();
            var boat=(ClassicBoat)classic.getVehicle();
            check(boat!=null&&boat.getPassengers().equals(List.of(classic))&&classic.isPersistenceRequired(),"Actual persistent vehicle/passenger relationship");
            var vehicleTag=new CompoundTag();check(boat.save(vehicleTag)&&vehicleTag.getList("Passengers",10).size()==1&&vehicleTag.getList("Passengers",10).getCompound(0).getString("id").equals("relict:human"),"Native entity NBT saves the seated human under its boat");
            check(boat.getDropItem()==AdditionContent.BOAT_ITEM.get()&&boat.getPickResult().is(AdditionContent.BOAT_ITEM.get()),"Boat drop/pick returns independent boat");
            var n=piece.createTag(null);check(n.getBoolean("WobblyOccupantAdded")&&n.getBoolean("NpcOccupantAdded"),"Separate occupant flags persist");
            new OldRuinStructure.RuinPiece(n).spawnOccupants(region.level,clip);check(world.actors.size()==3,"Reload doesn't duplicate occupants");
            n.remove("WobblyOccupantAdded");n.remove("NpcOccupantAdded");n.putBoolean("OccupantsAdded",true);
            new OldRuinStructure.RuinPiece(n).spawnOccupants(region.level,clip);check(world.actors.size()==3,"Legacy occupied ruins don't spawn duplicates");
            var model=new com.foam.relict.client.HistoricalMobRenderers.WobblySteveModel(com.foam.relict.client.ClassicHumanoidModels.zombieLayer().bakeRoot());
            model.riding=true;model.setupAnim(classic,1,1,25,rotation*90,0);check(model.rightLeg.xRot < -1&&model.leftLeg.xRot < -1,"Original mounted animation bends knees");
            classic.removeVehicle();model.riding=false;
            float min=0,max=0;
            for(int age=26;age<58;age++){
                model.setupAnim(classic,0,0,age,0,0);
                min=Math.min(min,model.rightArm.xRot);max=Math.max(max,model.rightArm.xRot);
                check(Math.abs(model.rightArm.xRot+model.leftArm.xRot)<.01F,"Classic arms swing out of phase");
            }
            check(min<-1.9F&&max>1.9F,"Dismount restores exaggerated swings even while stationary");
            var rejected=new OldRuinStructure.RuinPiece(new BlockPos(16,64,16),seed,false,rotation);region.accept=false;rejected.spawnOccupants(region.level,clip);
            check(!rejected.createTag(null).getBoolean("WobblyOccupantAdded")&&!rejected.createTag(null).getBoolean("NpcOccupantAdded"),"Failed insertion stays retryable");region.accept=true;rejected.spawnOccupants(region.level,clip);
            check(world.actors.size()==6&&rejected.createTag(null).getBoolean("WobblyOccupantAdded")&&rejected.createTag(null).getBoolean("NpcOccupantAdded"),"Retry succeeds once");
        }
        var grave=new HashMap<BlockPos,BlockState>();OldRuinStructure.RuinPiece.emit(true,3,grave::put);
        check(grave.size()>12&&grave.values().stream().allMatch(s->s.is(ModBlocks.MOSSY_COBBLESTONE.get())||s.is(ModBlocks.COBBLESTONE.get())),"Grave is a simple own-moss/cobble marker, no unsolicited loot/mechanism");
        var cubes=net.minecraft.client.model.geom.ModelPart.class.getDeclaredField("cubes");cubes.setAccessible(true);
        var hull=com.foam.relict.client.AdditionRenderers.boatLayer().bakeRoot();int count=0;
        for(var part:hull.getAllParts().toList())count+=((List<?>)cubes.get(part)).size();check(count==5,"Hull has exactly five boards, no paddles");
        System.out.println("RUINS: four rotations, regional wanderer and restored Wobbly boat, legacy/new reload deduplication, original idle swing.");
    }
    static class TestBee extends Bee implements BeeNectarAccessor {
        TestBee(Level world){super(EntityType.BEE,world);}
        @Override public void prim$setHasNectar(boolean value){try{var m=Bee.class.getDeclaredMethod("setHasNectar",boolean.class);m.setAccessible(true);m.invoke(this,value);}catch(Exception e){throw new RuntimeException(e);}}
    }
    static void flowers()throws Exception{
        var world=world();var moo=AdditionContent.MOOBLOOM.get().create(world);var bee=new TestBee(world);
        moo.moveTo(0,65,0,0,0);bee.moveTo(0,66.5,0,0,0);bee.tickCount=80;world.actors.add(moo);world.actors.add(bee);
        check(moo.getMaxHealth()==10&&moo.getType()!=EntityType.COW,"Separate ten-health flower cow");
        var goal=new Moobloom.BeeVisitGoal(bee);check(goal.canUse(),"Bee finds nearby adult flower cow");goal.start();
        for(int tick=0;tick<100;tick++){check(goal.canContinueToUse(),"Five-second pollination stays valid");goal.tick();}
        check(bee.hasNectar()&&!goal.canContinueToUse(),"Completed pollination sets native nectar, then returns to native bee AI");goal.stop();
        bee.prim$setHasNectar(false);bee.tickCount=1000;check(!new Moobloom.BeeVisitGoal(bee).canUse(),"Flower cooldown prevents instant honey farming");
        System.out.println("MOOBLOOM: bee approach, 100-tick pollination, native nectar and cooldown; runtime Mixin bridge tested by descriptor, not a live client.");
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void main(String[] args)throws Exception{
        VillageSpawnPProbe.main(args);
        var attrs=net.neoforged.neoforge.common.CommonHooks.class.getDeclaredField("FORGE_ATTRIBUTES");attrs.setAccessible(true);
        ((Map)attrs.get(null)).put(HistoricalContent.HUMAN.get(),HistoricalMobs.WobblySteve.attributes().build());
        ((Map)attrs.get(null)).put(HistoricalContent.HUMAN_NPC.get(),HistoricalMobs.Human.attributes().build());
        ((Map)attrs.get(null)).put(AdditionContent.MOOBLOOM.get(),Moobloom.attributes().build());
        var ops=RegistryOps.create(JsonOps.INSTANCE,ExpansionEProbe.lookupForTests);
        for(String name:List.of("mining_tnt","classic_boat"))net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops,ExpansionEProbe.json("recipe/"+name+".json")).getOrThrow();
        for(String path:List.of("blocks/mining_tnt","entities/moobloom"))LootTable.DIRECT_CODEC.parse(ops,ExpansionEProbe.json("loot_table/"+path+".json")).getOrThrow();
        mining();ruins();flowers();
        System.out.println("T PASS: native additions/recipes/loot/structures, mining retention, mounted occupants, flower-cow pollination and hull geometry.");
    }
}
