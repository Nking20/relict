package com.foam.relict.addition;

import com.foam.relict.RelictMod;
import com.foam.relict.mixin.BeeNectarAccessor;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.BetaContent;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.*;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Flower cow inspired by the 2020 concept; this pollination is PRIM's adaptation. */
public final class Moobloom extends Cow {
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> BLOOMING=net.minecraft.network.syncher.SynchedEntityData.defineId(Moobloom.class,net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    private static final TagKey<Item> FOOD=ItemTags.create(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"moobloom_food"));
    private long nextPlantTime,regrowTime;
    public Moobloom(EntityType<? extends Cow> type,Level level){super(type,level);}
    public static AttributeSupplier.Builder attributes(){return Cow.createAttributes().add(Attributes.MAX_HEALTH,10).add(Attributes.MOVEMENT_SPEED,.2);}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(2,new PanicGoal(this,1.2));
        goalSelector.addGoal(3,new BreedGoal(this,1));goalSelector.addGoal(4,new TemptGoal(this,1,Ingredient.of(FOOD),false));
        goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.7,1F));goalSelector.addGoal(8,new RandomLookAroundGoal(this));
    }
    @Override public boolean isFood(ItemStack stack){return stack.is(FOOD);}
    @Override public Cow getBreedOffspring(ServerLevel level,net.minecraft.world.entity.AgeableMob partner){return AdditionContent.MOOBLOOM.get().create(level);}
    @Override protected SoundEvent getAmbientSound(){return BetaContent.COW_AMBIENT.get();}
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source){return BetaContent.COW_HURT.get();}
    @Override protected SoundEvent getDeathSound(){return BetaContent.COW_HURT.get();}
    @Override protected float getSoundVolume(){return .28F;}
    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(BLOOMING,true);}
    public boolean hasFlowers(){return entityData.get(BLOOMING);}
    @Override public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag){
        super.addAdditionalSaveData(tag);tag.putBoolean("HasButtercups",hasFlowers());tag.putLong("ButtercupRegrowAt",regrowTime);tag.putLong("NextFlowerPlantAt",nextPlantTime);
    }
    @Override public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag){
        super.readAdditionalSaveData(tag);entityData.set(BLOOMING,!tag.contains("HasButtercups")||tag.getBoolean("HasButtercups"));
        regrowTime=tag.getLong("ButtercupRegrowAt");nextPlantTime=tag.getLong("NextFlowerPlantAt");
    }
    @Override public net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand){
        var shears=player.getItemInHand(hand);
        if(shears.is(net.minecraft.world.item.Items.SHEARS)&&!isBaby()&&hasFlowers()){
            if(!level().isClientSide){
                entityData.set(BLOOMING,false);regrowTime=level().getGameTime()+6000+random.nextInt(6001);
                spawnAtLocation(new net.minecraft.world.item.ItemStack(com.foam.relict.ecology.EcologyContent.BUTTERCUP.get(),1+random.nextInt(3)));
                playSound(net.minecraft.sounds.SoundEvents.MOOSHROOM_SHEAR,.5F,1);
                if(!player.getAbilities().instabuild)shears.hurtAndBreak(1,player,hand==net.minecraft.world.InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player,hand);
    }
    @Override public void aiStep(){
        super.aiStep();if(level().isClientSide)return;
        long now=level().getGameTime();
        if(!hasFlowers()&&now>=regrowTime){entityData.set(BLOOMING,true);nextPlantTime=Math.max(nextPlantTime,now+2400);}
        if(nextPlantTime==0)nextPlantTime=now+2400+random.nextInt(2401);
        if(now<nextPlantTime)return;
        nextPlantTime=now+2400+random.nextInt(2401);
        if(hasFlowers()&&!isBaby()&&onGround()&&getDeltaMovement().horizontalDistanceSqr()>.0001&&random.nextInt(3)==0
                &&level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING))tryPlantFlower();
    }
    public boolean tryPlantFlower(){
        if(level().isClientSide||!hasFlowers()||isBaby())return false;
        int flowers=0;
        for(var p:BlockPos.betweenClosed(blockPosition().offset(-4,-1,-4),blockPosition().offset(4,2,4))){
            if(level().hasChunkAt(p)&&level().getBlockState(p).is(net.minecraft.tags.BlockTags.FLOWERS)&&++flowers>=12)return false;
        }
        for(int attempt=0;attempt<6;attempt++){
            var p=blockPosition().offset(random.nextInt(7)-3,random.nextInt(3)-1,random.nextInt(7)-3);
            if(!level().hasChunkAt(p)||!level().hasChunkAt(p.above())||!level().getBlockState(p).isAir()||!level().getFluidState(p).isEmpty())continue;
            var state=switch(random.nextInt(5)){
                case 3->ModBlocks.DANDELION.get().defaultBlockState();case 4->net.minecraft.world.level.block.Blocks.SUNFLOWER.defaultBlockState();
                default->com.foam.relict.ecology.EcologyContent.BUTTERCUP.get().defaultBlockState();
            };
            if(!state.canSurvive(level(),p))continue;
            if(state.getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock){
                if(!level().getBlockState(p.above()).isAir()||!level().getFluidState(p.above()).isEmpty())continue;
                net.minecraft.world.level.block.DoublePlantBlock.placeAt(level(),state,p,3);
            }else level().setBlock(p,state,3);
            return true;
        }
        return false;
    }
    public static void registerSpawns(RegisterSpawnPlacementsEvent e){e.register(AdditionContent.MOOBLOOM.get(),SpawnPlacementTypes.ON_GROUND,net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
        (type,level,reason,pos,random)->level.getLevel().dimension().equals(com.foam.relict.world.OldWorldKeys.OLD_WORLD)&&level.getBlockState(pos.below()).is(ModBlocks.GRASS_BLOCK.get())&&level.getRawBrightness(pos,0)>8,RegisterSpawnPlacementsEvent.Operation.REPLACE);}
    public static void onBeeJoin(EntityJoinLevelEvent e){
        if(!e.getLevel().isClientSide&&e.getEntity() instanceof Bee bee&&bee.goalSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof BeeVisitGoal))bee.goalSelector.addGoal(4,new BeeVisitGoal(bee));
    }
    public static final class BeeVisitGoal extends Goal {
        private final Bee bee;private Moobloom flower;private int progress,timeout,nextSearch;
        public BeeVisitGoal(Bee bee){this.bee=bee;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){
            if(bee.hasNectar()||bee.isAngry()||bee.isBaby()||bee.level().isRaining()||bee.level().isNight()||bee.tickCount<nextSearch)return false;
            nextSearch=bee.tickCount+80;
            flower=bee.level().getEntitiesOfClass(Moobloom.class,bee.getBoundingBox().inflate(10),m->m.isAlive()&&!m.isBaby()&&m.hasFlowers()).stream().min(java.util.Comparator.comparingDouble(bee::distanceToSqr)).orElse(null);
            return flower!=null;
        }
        @Override public void start(){progress=timeout=0;}
        @Override public boolean canContinueToUse(){return flower!=null&&flower.isAlive()&&flower.level()==bee.level()&&!bee.hasNectar()&&!bee.isAngry()&&!bee.level().isNight()&&!bee.level().isRaining()&&flower.hasFlowers()&&timeout<400&&bee.distanceToSqr(flower)<225;}
        @Override public void tick(){
            timeout++;bee.getLookControl().setLookAt(flower,30,30);
            if(bee.distanceToSqr(flower.getX(),flower.getY()+1.5,flower.getZ())>2.25){bee.getNavigation().moveTo(flower.getX(),flower.getY()+1.5,flower.getZ(),1);progress=0;return;}
            bee.getNavigation().stop();bee.getMoveControl().setWantedPosition(flower.getX(),flower.getY()+1.65,flower.getZ(),.6);
            if(timeout%20==0&&bee.level() instanceof ServerLevel server)server.sendParticles(ParticleTypes.FALLING_NECTAR,flower.getX(),flower.getY()+1.5,flower.getZ(),2,.25,.1,.25,0);
            if(++progress>=100){
                ((BeeNectarAccessor)bee).prim$setHasNectar(true);
                if(bee.level() instanceof ServerLevel server)server.sendParticles(ParticleTypes.HAPPY_VILLAGER,flower.getX(),flower.getY()+1.5,flower.getZ(),5,.4,.2,.4,0);
            }
        }
        @Override public void stop(){bee.getNavigation().stop();flower=null;nextSearch=bee.tickCount+200;}
        @Override public boolean requiresUpdateEveryTick(){return true;}
    }
}
