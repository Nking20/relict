package com.foam.relict.qa;

import com.foam.relict.ecology.EcologyContent;
import com.foam.relict.history.*;
import com.foam.relict.registry.*;
import com.foam.relict.restoration.BetaContent;
import com.foam.relict.world.*;
import java.util.*;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@GameTestHolder("relict") @PrefixGameTestTemplate(false)
@EventBusSubscriber(modid="relict")
public final class ShadowResidentGameTest {
    private static boolean capture;
    private static final List<LowHeadSteve> spawned=new ArrayList<>();
    @SubscribeEvent public static void join(EntityJoinLevelEvent e){if(capture&&e.getEntity() instanceof LowHeadSteve mob&&e.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD))spawned.add(mob);}
    private static ResourceLocation id(String p){return ResourceLocation.fromNamespaceAndPath("relict",p);}
    private static void floor(net.minecraft.server.level.ServerLevel level,BlockPos at){
        for(var p:BlockPos.betweenClosed(at.offset(-12,-1,-12),at.offset(12,-1,12)))level.setBlock(p,Blocks.STONE.defaultBlockState(),2);
        for(var p:BlockPos.betweenClosed(at.offset(-12,0,-12),at.offset(12,3,12)))level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
    }
    @GameTest(batch="shadow_contact",templateNamespace="minecraft",template="igloo/top",timeoutTicks=150)
    public static void continuousContactCombat(GameTestHelper t){
        var level=t.getLevel();var at=t.absolutePos(new BlockPos(3,170,3));floor(level,at);
        var mob=History020Mobs.LOW_HEAD_STEVE.get().create(level);mob.haunt(at);mob.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);level.addFreshEntity(mob);
        var cow=EntityType.COW.create(level);cow.setNoAi(true);cow.setPersistenceRequired();cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);cow.setHealth(200);
        cow.moveTo(at.getX()+1.5,at.getY(),at.getZ()+.5,0,0);level.addFreshEntity(cow);
        int[] phase={0};float[] hp={200};int[] hits={0};int[] phaseHits={0};long[] lastHit={-100};
        t.onEachTick(()->{
            mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);mob.setOnGround(true);mob.setDeltaMovement(0,0,0);
            cow.moveTo(at.getX()+(phase[0]==1?6.5:1.5),at.getY(),at.getZ()+.5,0,0);cow.setDeltaMovement(0,0,0);
            // A finished/blocked path must not end a valid face-to-face fight.
            mob.getNavigation().stop();
            if(cow.getHealth()<hp[0]){
                t.assertTrue(level.getGameTime()-lastHit[0]>=20,"Goal transitions cannot bypass the twenty-tick attack interval");
                lastHit[0]=level.getGameTime();hp[0]=cow.getHealth();hits[0]++;
            }
        });
        t.runAfterDelay(65,()->{
            t.assertTrue(mob.getTarget()==cow&&hits[0]>=3,"Native AI acquires and repeatedly attacks a touching target despite completed navigation");
            t.assertTrue(mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)>=.30,"Movement speed increased");
            phase[0]=1;phaseHits[0]=hits[0];
        });
        t.runAfterDelay(90,()->{
            t.assertTrue(hits[0]==phaseHits[0]&&!mob.isWithinMeleeAttackRange(cow),"Distant target takes no damage; melee reach was not enlarged");
            phase[0]=2;mob.setHealth(4);phaseHits[0]=hits[0];
        });
        t.runAfterDelay(135,()->{
            t.assertTrue(hits[0]>phaseHits[0]&&!mob.isUsingItem(),"Wounded resident fights back instead of eating while an enemy touches it");
            mob.discard();cow.discard();t.succeed();
        });
    }
    @GameTest(batch="shadow_border",templateNamespace="minecraft",template="igloo/top",timeoutTicks=75)
    public static void boundedBorderRetaliation(GameTestHelper t){
        var level=t.getLevel();var at=t.absolutePos(new BlockPos(3,170,3));floor(level,at);
        // Move the home anchor, not the actors: actors must remain in the test's
        // entity-ticking chunk rather than standing across an unforced chunk edge.
        var mob=History020Mobs.LOW_HEAD_STEVE.get().create(level);mob.haunt(at.west(11));mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);level.addFreshEntity(mob);
        var cow=EntityType.COW.create(level);cow.setNoAi(true);cow.setPersistenceRequired();cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);cow.setHealth(200);cow.moveTo(at.getX()+2.5,at.getY(),at.getZ()+.5,0,0);level.addFreshEntity(cow);
        t.assertTrue(!mob.isWithinRestriction(cow.blockPosition()),"Attacker is outside the idle home radius");
        t.runAfterDelay(3,()->mob.hurt(level.damageSources().mobAttack(cow),1));
        t.runAfterDelay(18,()->{
            t.assertTrue(mob.getTarget()==cow,"A nearby attacker just across the home boundary still triggers retaliation: target="+mob.getTarget()+", hp="+cow.getHealth()+", pos="+cow.blockPosition()+", mob="+mob.blockPosition()+", last="+mob.getLastHurtByMob()+", allowed="+mob.canAttack(cow));
            cow.moveTo(at.getX()+15,at.getY(),at.getZ()+.5,0,0);
        });
        t.runAfterDelay(25,()->{
            t.assertTrue(mob.getTarget()==null,"Chasing remains bounded; a distant escaped target is cleared");mob.discard();cow.discard();t.succeed();
        });
    }
    @GameTest(batch="shadow_kin",templateNamespace="minecraft",template="igloo/top",timeoutTicks=50)
    public static void kinshipAndWornGear(GameTestHelper t){
        var level=t.getLevel();var at=t.absolutePos(new BlockPos(3,170,3));floor(level,at);
        var first=History020Mobs.LOW_HEAD_STEVE.get().create(level);
        var second=History020Mobs.LOW_HEAD_STEVE.get().create(level);
        first.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);first.haunt(at);
        second.moveTo(at.getX()+2.5,at.getY(),at.getZ()+.5,0,0);second.haunt(at.offset(3,0,0));
        level.addFreshEntity(first);level.addFreshEntity(second);
        t.assertTrue(!first.canAttack(second)&&first.isAlliedTo(second),"Different households remain same-kind allies");
        first.setTarget(second);t.assertTrue(first.getTarget()==null&&!first.doHurtTarget(second),"Even explicit stale targets cannot cause kin damage");
        var unbound=History020Mobs.LOW_HEAD_STEVE.get().create(level);
        t.assertTrue(!unbound.canAttack(first)&&unbound.isAlliedTo(first),"Unbound residents also cannot attack their kind");
        for(int i=0;i<64;i++){
            var sample=History020Mobs.LOW_HEAD_STEVE.get().create(level);
            for(var slot:EquipmentSlot.values()){
                var stack=sample.getItemBySlot(slot);if(!stack.isDamageableItem())continue;
                t.assertTrue(stack.getDamageValue()>=Math.max(1,stack.getMaxDamage()/5)&&stack.getDamageValue()<=Math.max(1,stack.getMaxDamage()*3/5),"Every new equipped tool/armor has 40-80 percent durability remaining");
            }
            var original=sample.getMainHandItem();original.setDamageValue(1);
            original.set(DataComponents.CUSTOM_NAME,Component.literal("saved-durability"));
            var restored=History020Mobs.LOW_HEAD_STEVE.get().create(level);restored.load(sample.saveWithoutId(new CompoundTag()));
            t.assertTrue(ItemStack.isSameItemSameComponents(original,restored.getMainHandItem()),"Loading preserves actual saved damage and components without rerolling");
        }
        first.hurt(level.damageSources().mobAttack(second),1);
        t.runAfterDelay(20,()->{
            t.assertTrue(!(first.getTarget() instanceof LowHeadSteve)&&!(second.getTarget() instanceof LowHeadSteve),"Retaliation and native AI never reacquire kin");
            first.discard();second.discard();t.succeed();
        });
    }
    @GameTest(batch="pigman_alert",templateNamespace="minecraft",template="igloo/top",timeoutTicks=50)
    public static void pigmenAlertSameKind(GameTestHelper t){
        var level=t.getLevel();var raw=t.absolutePos(new BlockPos(3,170,3));
        // Keep both groups and their attackers in the fixture's ticking chunk.
        var at=new BlockPos((raw.getX()&~15)+3,raw.getY(),(raw.getZ()&~15)+3);floor(level,at);
        var types=List.of(com.foam.relict.historical.HistoricalContent.PIGMAN.get(),com.foam.relict.historical.HistoricalContent.LIVING_PIGMAN.get());
        var pairs=new ArrayList<Mob[]>();var attackers=new ArrayList<net.minecraft.world.entity.animal.Cow>();
        for(int i=0;i<types.size();i++){
            var pos=at.offset(0,0,i*8);var hurt=types.get(i).create(level);var ally=types.get(i).create(level);
            // Other batches create mock players far from this fixture. Do not let
            // distance despawning remove the subjects before the scripted attack.
            hurt.setPersistenceRequired();ally.setPersistenceRequired();
            hurt.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);ally.moveTo(pos.getX()+4.5,pos.getY(),pos.getZ()+.5,0,0);
            var attacker=EntityType.COW.create(level);attacker.moveTo(pos.getX()-2.5,pos.getY(),pos.getZ()+.5,0,0);attacker.setNoAi(true);
            attacker.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);attacker.setHealth(200);
            level.addFreshEntity(hurt);level.addFreshEntity(ally);level.addFreshEntity(attacker);
            pairs.add(new Mob[]{hurt,ally});attackers.add(attacker);
        }
        // HurtByTargetGoal compares revenge timestamps; a hit on construction tick zero
        // has no newer timestamp. Exercise a real post-spawn attack instead.
        t.runAfterDelay(3,()->{for(int i=0;i<pairs.size();i++)t.assertTrue(pairs.get(i)[0].hurt(level.damageSources().mobAttack(attackers.get(i)),1),"Post-spawn attack is accepted");});
        t.runAfterDelay(20,()->{
            for(int i=0;i<pairs.size();i++){
                var pair=pairs.get(i);var attacker=attackers.get(i);
                t.assertTrue(pair[0].getTarget()==attacker&&pair[1].getTarget()==(i==0?attacker:null),
                        "The struck pigman retaliates while only zombie pigmen recruit nearby allies");
                pair[0].discard();pair[1].discard();attacker.discard();
            }
            t.succeed();
        });
    }
    @GameTest(batch="shadow_swing",templateNamespace="minecraft",template="igloo/top",timeoutTicks=40)
    public static void swingLifecycle(GameTestHelper t){
        var level=t.getLevel();var at=t.absolutePos(new BlockPos(3,170,3));floor(level,at);
        var mob=History020Mobs.LOW_HEAD_STEVE.get().create(level);mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);mob.haunt(at);mob.setNoAi(true);level.addFreshEntity(mob);
        var cow=EntityType.COW.create(level);cow.moveTo(at.getX()+1.4,at.getY(),at.getZ()+.5,0,0);cow.setNoAi(true);level.addFreshEntity(cow);
        mob.doHurtTarget(cow);
        t.runAfterDelay(3,()->{float progress=mob.getAttackAnim(1);t.assertTrue(progress>0&&progress<1,"Real entity ticks advance the render-visible swing, not just swinging=true: "+progress);});
        t.runAfterDelay(12,()->{
            t.assertTrue(!mob.swinging&&mob.getAttackAnim(1)==0,"Swing finishes and returns to idle");
            mob.doHurtTarget(cow);
        });
        t.runAfterDelay(15,()->{
            t.assertTrue(mob.getAttackAnim(1)>0,"A later attack starts another visible animation");mob.discard();cow.discard();t.succeed();
        });
    }
    @GameTest(batch="shadow",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void combatAndDrops(GameTestHelper t){
        var level=t.getLevel();var at=t.absolutePos(new BlockPos(3,170,3));floor(level,at);
        var mob=History020Mobs.LOW_HEAD_STEVE.get().create(level);mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);mob.haunt(at);mob.setNoAi(true);level.addFreshEntity(mob);
        var weapon=new ItemStack(ModItems.IRON_SWORD.get());weapon.setDamageValue(17);weapon.set(DataComponents.CUSTOM_NAME,Component.literal("resident-weapon"));mob.setItemSlot(EquipmentSlot.MAINHAND,weapon.copy());mob.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        var expected=new ArrayList<ItemStack>();for(var slot:EquipmentSlot.values())if(!mob.getItemBySlot(slot).isEmpty())expected.add(mob.getItemBySlot(slot).copy());int food=mob.carriedFoodCount();
        var cow=EntityType.COW.create(level);cow.moveTo(at.getX()+1.4,at.getY(),at.getZ()+.5,0,0);cow.setNoAi(true);level.addFreshEntity(cow);
        t.assertTrue(mob.doHurtTarget(cow)&&mob.swinging,"Direct melee damage emits the native synchronized swing");cow.discard();
        mob.setHealth(0);mob.die(level.damageSources().generic());
        var drops=level.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(3)).stream().map(ItemEntity::getItem).toList();
        for(var stack:expected)t.assertTrue(drops.stream().filter(s->ItemStack.isSameItemSameComponents(s,stack)).mapToInt(ItemStack::getCount).sum()==stack.getCount(),"Every equipped stack drops once with damage/components preserved: "+stack);
        t.assertTrue(drops.stream().filter(s->s.is(BetaContent.COOKED_BEEF.get())||s.is(BetaContent.COOKED_PORKCHOP.get())).mapToInt(ItemStack::getCount).sum()==food,"All remaining real food drops");
        t.assertTrue(level.getEntitiesOfClass(ExperienceOrb.class,new AABB(at).inflate(3)).stream().mapToInt(ExperienceOrb::getValue).sum()==8,"Death produces eight experience even without a player damage credit");
        var rascal=ModEntities.MINE_SPRITE.get().create(level);rascal.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);rascal.setNoAi(true);level.addFreshEntity(rascal);rascal.setHealth(0);rascal.die(level.damageSources().generic());
        int dust=level.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(3)).stream().filter(e->e.getItem().is(EcologyContent.DUST.get())).mapToInt(e->e.getItem().getCount()).sum();
        t.assertTrue(dust>=1&&dust<=2,"Rascal death directly drops one or two Temporal Dust");
        t.assertTrue(!BuiltInRegistries.ITEM.keySet().contains(id("faded_spirit_dust"))&&BuiltInRegistries.ITEM.get(id("faded_spirit_dust"))==EcologyContent.DUST.get(),"Faded Dust is retired with a safe inventory migration alias");t.succeed();
    }
    @GameTest(batch="shadow",templateNamespace="minecraft",template="igloo/top",timeoutTicks=190)
    public static void retreatFoodAndSave(GameTestHelper t){
        var level=t.getLevel();var at=t.absolutePos(new BlockPos(3,170,3));floor(level,at);
        var mob=History020Mobs.LOW_HEAD_STEVE.get().create(level);mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);mob.haunt(at);mob.setHealth(4);int food=mob.carriedFoodCount();level.addFreshEntity(mob);
        var threat=EntityType.COW.create(level);threat.moveTo(at.getX()-1.5,at.getY(),at.getZ()+.5,0,0);threat.setNoAi(true);level.addFreshEntity(threat);mob.setTarget(threat);double start=mob.distanceToSqr(threat);
        t.runAfterDelay(20,()->{t.assertTrue(mob.distanceToSqr(threat)>start+1||mob.getNavigation().getTargetPos()!=null,"Wounded resident attempts to retreat before eating");threat.discard();mob.setTarget(null);});
        t.runAfterDelay(55,()->{
            var saved=mob.saveWithoutId(new CompoundTag());var clone=History020Mobs.LOW_HEAD_STEVE.get().create(level);clone.load(saved);
            t.assertTrue(clone.homePosition().equals(at)&&clone.carriedFoodCount()==mob.carriedFoodCount(),"Saving while retreating/eating conserves the home and all portions");
            if(saved.contains("ShadowMeal"))t.assertTrue(clone.getOffhandItem().isEmpty(),"Loading cancels chewing and refunds exactly one portion");
        });
        t.runAfterDelay(160,()->{
            t.assertTrue(mob.getHealth()>=13&&food-mob.carriedFoodCount()>=2&&food-mob.carriedFoodCount()<=3,"Resident consumes real cooked-meat portions and continues healing while idle: hp="+mob.getHealth()+", food="+mob.carriedFoodCount()+"/"+food+", using="+mob.isUsingItem()+", off="+mob.getOffhandItem()+", target="+mob.getTarget()+", pos="+mob.blockPosition());
            t.assertTrue(mob.isAlive(),"Home resident is persistent rather than a timed apparition");mob.discard();t.succeed();
        });
    }
    @GameTest(batch="shadow_lodge",templateNamespace="minecraft",template="igloo/top",timeoutTicks=150)
    public static void lodgesAndNaturalCandidate(GameTestHelper t){
        var level=t.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);var registry=level.registryAccess();
        var structure=registry.registryOrThrow(Registries.STRUCTURE).get(id("shadow_lodge"));var set=registry.registryOrThrow(Registries.STRUCTURE_SET).get(id("shadow_lodges"));
        t.assertTrue(structure instanceof ShadowLodgeStructure&&set!=null,"Independent lodge structure and placement set are registered");
        var generator=(OldWorldChunkGenerator)level.getChunkSource().getGenerator();boolean natural=false;
        for(int x=-20;x<=20&&!natural;x++)for(int z=-20;z<=20&&!natural;z++){
            var candidate=((net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement)set.placement()).getPotentialStructureChunk(level.getSeed(),x*32,z*32);
            var context=new Structure.GenerationContext(registry,generator,generator.getBiomeSource(),level.getChunkSource().randomState(),level.getStructureManager(),level.getSeed(),candidate,LevelHeightAccessor.create(0,128),structure.biomes()::contains);
            natural=structure.findValidGenerationPoint(context).isPresent();
        }
        t.assertTrue(natural,"A seed-determined valid natural lodge candidate exists without FULL-chunk search");
        var base=t.absolutePos(BlockPos.ZERO);
        for(int rotation=0;rotation<4;rotation++){
            var origin=new BlockPos(((base.getX()>>4)+rotation*3)*16,80,(base.getZ()>>4)*16);var chunk=new ChunkPos(origin);level.getChunk(chunk.x,chunk.z);
            var piece=new ShadowLodgeStructure.Piece(origin,rotation,rotation);var clip=piece.getBoundingBox();
            // FULL chunks without an active player are not yet entity-tracked. Observe the real
            // add-to-level event and the piece's persistent mask, not the visible entity index.
            spawned.clear();capture=true;
            try{piece.postProcess(level,level.structureManager(),generator,RandomSource.create(42),clip,chunk,origin);}finally{capture=false;}
            var residents=List.copyOf(spawned);
            t.assertTrue(residents.size()==piece.residentCount(),"Each rotation spawns exactly one or two residents: turn="+rotation+", found="+residents.size()+", tag="+piece.createTag(StructurePieceSerializationContext.fromLevel(level)));
            for(var resident:residents){resident.setNoAi(true);t.assertTrue(resident.homePosition().equals(piece.home()),"Residents share this structure's home");}
            if(residents.size()==2)t.assertTrue(!residents.get(0).canAttack(residents.get(1)),"Housemates do not immediately kill each other");
            var saved=piece.createTag(StructurePieceSerializationContext.fromLevel(level));var clone=new ShadowLodgeStructure.Piece(saved);capture=true;
            try{clone.spawnResidents(level,clip);}finally{capture=false;}
            t.assertTrue(spawned.size()==residents.size()&&saved.getInt("LodgeOccupants")==((1<<piece.residentCount())-1),"Reloaded population flags cannot duplicate residents");
            for(var p:ShadowLodgeStructure.blueprint().keySet())t.assertTrue(clip.isInside(piece.world(p)),"All building writes stay inside its single-chunk envelope");
            residents.forEach(Entity::discard);
        }
        for(int seed=0;seed<200;seed++)t.assertTrue(HousePopulation.select(seed,false,0)!=HousePopulation.Occupant.ANOMALY&&HousePopulation.select(seed,true,0)!=HousePopulation.Occupant.ANOMALY,"Ordinary houses no longer substitute dark-faced residents");
        t.succeed();
    }
    @GameTest(batch="shadow_advancements",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void advancementTriggers(GameTestHelper t){
        var server=t.getLevel().getServer();var manager=server.getAdvancements();
        var all=manager.getAllAdvancements().stream().filter(a->a.id().getNamespace().equals("relict")&&a.id().getPath().startsWith("old_world/")).toList();
        t.assertTrue(all.size()==43&&all.stream().allMatch(a->a.value().display().isPresent()&&!a.value().criteria().isEmpty()),"All forty-three visible advancements actually decode and load");
        var player=t.makeMockServerPlayerInLevel();
        try{
            var photograph=new ItemStack(ModItems.OLD_PHOTOGRAPH.get());player.getInventory().add(photograph.copy());CriteriaTriggers.INVENTORY_CHANGED.trigger(player,player.getInventory(),photograph);
            t.assertTrue(player.getAdvancements().getOrStartProgress(manager.get(id("old_world/root"))).isDone(),"Native inventory event unlocks the new L-screen root");
            CriteriaTriggers.CHANGED_DIMENSION.trigger(player,Level.OVERWORLD,OldWorldKeys.OLD_WORLD);
            t.assertTrue(player.getAdvancements().getOrStartProgress(manager.get(id("old_world/enter"))).isDone(),"Dimension event unlocks entry");
            var mob=History020Mobs.LOW_HEAD_STEVE.get().create(t.getLevel());CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(player,mob,t.getLevel().damageSources().playerAttack(player));
            t.assertTrue(player.getAdvancements().getOrStartProgress(manager.get(id("old_world/shadow_defeated"))).isDone(),"Native kill criterion recognizes the unchanged dark-faced entity ID");
            var dust=new ItemStack(EcologyContent.DUST.get());player.getInventory().add(dust.copy());CriteriaTriggers.INVENTORY_CHANGED.trigger(player,player.getInventory(),dust);
            t.assertTrue(player.getAdvancements().getOrStartProgress(manager.get(id("old_world/dust"))).isDone(),"Temporal Dust advancement can actually trigger");
        }finally{server.getPlayerList().remove(player);}
        t.succeed();
    }
}
