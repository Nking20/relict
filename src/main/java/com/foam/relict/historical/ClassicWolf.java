package com.foam.relict.historical;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.loot.*;

/** Classic single-coat companion. Modern wolf armor and breeding are intentionally absent. */
public final class ClassicWolf extends Wolf {
    public ClassicWolf(EntityType<? extends Wolf> type,Level level){super(type,level);}
    @Override protected void registerGoals(){
        goalSelector.addGoal(1,new FloatGoal(this));
        goalSelector.addGoal(2,new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3,new LeapAtTargetGoal(this,.4F));
        goalSelector.addGoal(4,new MeleeAttackGoal(this,1,true));
        goalSelector.addGoal(5,new FollowOwnerGoal(this,1,10,2));
        goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.8));
        goalSelector.addGoal(7,new BegGoal(this,8));
        goalSelector.addGoal(8,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(9,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2,new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3,new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(4,new NearestAttackableTargetGoal<>(this,net.minecraft.world.entity.monster.AbstractSkeleton.class,true));
        targetSelector.addGoal(5,new NonTameRandomTargetGoal<>(this,net.minecraft.world.entity.animal.Sheep.class,true,e->true));
    }
    @Override protected void applyTamingSideEffects(){
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(isTame()?20:8);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(isTame()?4:2);
        if(isTame())setHealth(20);
    }
    @Override public ResourceLocation getTexture(){
        return ResourceLocation.fromNamespaceAndPath("relict","textures/entity/classic_wolf"+(isTame()?"_tame":isAngry()?"_angry":"")+".png");
    }
    @Override protected float getSoundVolume(){return .4F;}
    @Override protected SoundEvent getAmbientSound(){return isAngry()?SoundEvents.WOLF_GROWL:random.nextInt(3)==0?(isTame()&&getHealth()<10?SoundEvents.WOLF_WHINE:SoundEvents.WOLF_PANT):SoundEvents.WOLF_AMBIENT;}
    @Override public boolean isFood(ItemStack stack){return stack.is(Items.PORKCHOP)||stack.is(Items.COOKED_PORKCHOP)||stack.is(com.foam.relict.restoration.BetaContent.PORKCHOP.get())||stack.is(com.foam.relict.restoration.BetaContent.COOKED_PORKCHOP.get());}
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(!isTame()&&stack.is(Items.BONE)&&!isAngry()){
            if(!level().isClientSide){
                stack.consume(1,player);
                if(random.nextInt(3)==0&&!net.neoforged.neoforge.event.EventHooks.onAnimalTame(this,player)){
                    tame(player);navigation.stop();setTarget(null);setOrderedToSit(true);level().broadcastEntityEvent(this,(byte)7);
                }else level().broadcastEntityEvent(this,(byte)6);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(isTame()&&isFood(stack)&&getHealth()<getMaxHealth()){
            if(!level().isClientSide){var food=stack.getFoodProperties(this);heal(food==null?3:food.nutrition());stack.consume(1,player);}
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(isOwnedBy(player)&&!stack.is(Items.WOLF_ARMOR)&&!(stack.getItem() instanceof DyeItem)){
            if(!level().isClientSide){setOrderedToSit(!isOrderedToSit());navigation.stop();setTarget(null);}
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }
    @Override public boolean canMate(net.minecraft.world.entity.animal.Animal other){return false;}
    @Override public Wolf getBreedOffspring(ServerLevel level,AgeableMob other){return null;}
    @Override public net.minecraft.resources.ResourceKey<LootTable> getDefaultLootTable(){return BuiltInLootTables.EMPTY;}
    public static boolean spawnable(EntityType<ClassicWolf> type,ServerLevelAccessor level,MobSpawnType reason,BlockPos pos,net.minecraft.util.RandomSource random){
        return level.getLevel().dimension().equals(com.foam.relict.world.OldWorldKeys.OLD_WORLD)
                &&(level.getBlockState(pos.below()).is(com.foam.relict.registry.ModBlocks.GRASS_BLOCK.get())
                    || com.foam.relict.world.PotatoRegion.contains(level.getBiome(pos))
                    && level.getBlockState(pos.below()).is(com.foam.relict.world.PotatoIslandBlocks.PEELGRASS.get()))
                &&level.getRawBrightness(pos,0)>8&&Mob.checkMobSpawnRules(type,level,reason,pos,random);
    }
}
