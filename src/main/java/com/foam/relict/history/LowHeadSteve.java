package com.foam.relict.history;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A structure encounter, not a natural hostile spawn or the Indev character. */
public final class LowHeadSteve extends PathfinderMob implements com.foam.relict.historical.ResidentInventory.Carrier {
    private BlockPos home;
    private int witnessedTicks;
    private int loadedTicks;
    private boolean gearReady;
    private final int[] food=new int[2];
    private boolean foodPacked;
    private int meal=-1;
    private final com.foam.relict.historical.ResidentInventory backpack=new com.foam.relict.historical.ResidentInventory(this);
    private net.minecraft.world.item.ItemStack backpackMeal=net.minecraft.world.item.ItemStack.EMPTY;
    @Override public com.foam.relict.historical.ResidentInventory backpack(){return backpack;}
    @Override public boolean wantsToPickUp(net.minecraft.world.item.ItemStack stack){return backpack.canAddItem(stack);}
    @Override protected void pickUpItem(net.minecraft.world.entity.item.ItemEntity item){backpack.pickup(item);}
    private static final int SEARCH_TICKS=40;
    private long lastMeleeAttack=Long.MIN_VALUE/2;

    public LowHeadSteve(EntityType<? extends LowHeadSteve> type, Level level) {
        super(type, level);
        xpReward = 8;
        setPersistenceRequired();
        setCanPickUpLoot(true);
        equipForCombat();
        packFood();
        if(getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation path)path.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, .30).add(Attributes.FOLLOW_RANGE, 16).add(Attributes.ATTACK_DAMAGE,4);
    }
    private void equipForCombat(){
        if(!level().isClientSide)for(var slot:net.minecraft.world.entity.EquipmentSlot.values())setDropChance(slot,2F);
        if(gearReady||level().isClientSide)return;
        gearReady=true;
        for(var type:net.minecraft.world.item.ArmorItem.Type.values()){
            if(type==net.minecraft.world.item.ArmorItem.Type.BODY)continue;
            var material=switch(random.nextInt(5)){case 0->"diamond";case 1->"gold";default->"iron";};
            if(getItemBySlot(type.getSlot()).isEmpty())setItemSlot(type.getSlot(),worn(
                    com.foam.relict.expansion.ClassicExpansion.ARMOR.get("classic_"+material+"_"+type.getName()).get()));
        }
        if(getMainHandItem().isEmpty())setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,worn(
                switch(random.nextInt(5)){
                    case 0->com.foam.relict.registry.ModItems.DIAMOND_SWORD.get();
                    case 1->net.minecraft.world.item.Items.GOLDEN_SWORD;
                    default->com.foam.relict.registry.ModItems.IRON_SWORD.get();
                }));
    }
    private net.minecraft.world.item.ItemStack worn(net.minecraft.world.item.Item item){
        var stack=new net.minecraft.world.item.ItemStack(item);
        if(stack.isDamageableItem()){
            int min=Math.max(1,stack.getMaxDamage()/5),max=Math.max(min,stack.getMaxDamage()*3/5);
            stack.setDamageValue(min+random.nextInt(max-min+1));
        }
        return stack;
    }
    private static net.minecraft.world.item.Item foodItem(int i){return i==0?com.foam.relict.restoration.BetaContent.COOKED_PORKCHOP.get():com.foam.relict.restoration.BetaContent.COOKED_BEEF.get();}
    private void packFood(){
        if(foodPacked||level().isClientSide)return;
        foodPacked=true;int total=8+random.nextInt(9);food[0]=1+random.nextInt(total-1);food[1]=total-food[0];
    }
    public int carriedFoodCount(){return food[0]+food[1]+(meal>=0?1:0);}
    public BlockPos homePosition(){return home==null?blockPosition():home;}
    private int nextMeal(){return backpack.foodSlot()>=0?food.length:food[0]>0?0:food[1]>0?1:-1;}
    private void beginMeal(){
        if(!getOffhandItem().isEmpty()||isUsingItem()||(meal=nextMeal())<0)return;
        if(meal==food.length){backpackMeal=backpack.takeFood();setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND,backpackMeal.copy());}
        else{food[meal]--;setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND,new net.minecraft.world.item.ItemStack(foodItem(meal)));}
        startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);if(!isUsingItem())cancelMeal();
    }
    private void cancelMeal(){
        if(meal<0)return;
        if(isUsingItem())stopUsingItem();
        if(meal==food.length){
            if(net.minecraft.world.item.ItemStack.isSameItemSameComponents(getOffhandItem(),backpackMeal)&&getOffhandItem().getCount()==1){backpack.storeOrDrop(getOffhandItem().copy());setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND,net.minecraft.world.item.ItemStack.EMPTY);}
            backpackMeal=net.minecraft.world.item.ItemStack.EMPTY;meal=-1;return;
        }
        if(getOffhandItem().is(foodItem(meal))&&getOffhandItem().getCount()==1){food[meal]++;setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND,net.minecraft.world.item.ItemStack.EMPTY);}
        meal=-1;
    }
    @Override protected void completeUsingItem(){
        if(meal<0||level().isClientSide||getUsedItemHand()!=net.minecraft.world.InteractionHand.OFF_HAND){super.completeUsingItem();return;}
        if(meal==food.length){
            var props=backpackMeal.getFoodProperties(this);super.completeUsingItem();
            backpack.storeOrDrop(getOffhandItem().copy());setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND,net.minecraft.world.item.ItemStack.EMPTY);
            backpackMeal=net.minecraft.world.item.ItemStack.EMPTY;meal=-1;heal(props==null?1:Math.min(6,props.nutrition()));return;
        }
        super.completeUsingItem();if(getOffhandItem().isEmpty()){meal=-1;heal(6);}else cancelMeal();
    }
    @Override public boolean doHurtTarget(net.minecraft.world.entity.Entity target){
        if(target instanceof LowHeadSteve)return false;
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);lastMeleeAttack=level().getGameTime();return super.doHurtTarget(target);
    }
    @Override protected boolean isAlwaysExperienceDropper(){return level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT);}
    @Override protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel level,DamageSource source,boolean hit){
        // Copy every real equipped stack exactly once; no random damage, curse or chance-based losses.
        stopUsingItem();
        backpack.dropAll();backpackMeal=net.minecraft.world.item.ItemStack.EMPTY;
        for(var slot:net.minecraft.world.entity.EquipmentSlot.values()){
            var stack=getItemBySlot(slot);if(!stack.isEmpty()){spawnAtLocation(stack.copy());setItemSlot(slot,net.minecraft.world.item.ItemStack.EMPTY);}
        }
        for(int i=0;i<food.length;i++){if(food[i]>0)spawnAtLocation(new net.minecraft.world.item.ItemStack(foodItem(i),food[i]));food[i]=0;}
        meal=-1;
    }
    private boolean housemate(net.minecraft.world.entity.LivingEntity other){return other instanceof LowHeadSteve;}
    @Override public boolean isAlliedTo(net.minecraft.world.entity.Entity other){return other instanceof LowHeadSteve||super.isAlliedTo(other);}
    @Override public void setTarget(net.minecraft.world.entity.LivingEntity target){super.setTarget(target instanceof LowHeadSteve?null:target);}
    private boolean combatArea(net.minecraft.world.entity.LivingEntity other){
        // Idle wandering stays at 12 blocks; an ongoing fight has a small bounded chase margin.
        return home==null||home.distSqr(other.blockPosition())<=20*20;
    }
    @Override public boolean canAttack(net.minecraft.world.entity.LivingEntity other){return !housemate(other)&&combatArea(other)&&super.canAttack(other);}

    public void haunt(BlockPos pos) {
        home = pos.immutable();
        restrictTo(home, 12);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1,new RetreatAndEat());
        goalSelector.addGoal(1,new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this,true));
        goalSelector.addGoal(2,new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(this,1.1,true){
            private BlockPos lastSeen;
            private int hiddenTicks;
            @Override public void start(){
                super.start();
                lastSeen=null;
                hiddenTicks=0;
            }
            @Override public void stop(){
                super.stop();
                lastSeen=null;
                hiddenTicks=0;
            }
            @Override public void tick(){
                var target=getTarget();
                if(target==null)return;
                if(hasLineOfSight(target)){
                    lastSeen=target.blockPosition();
                    hiddenTicks=0;
                    super.tick();
                    return;
                }
                if(++hiddenTicks>=SEARCH_TICKS||lastSeen==null){
                    setTarget(null);
                    getNavigation().stop();
                    return;
                }
                // Search only the last witnessed location, not a player moving behind solid blocks.
                if(hiddenTicks==1||hiddenTicks%10==0)
                    getNavigation().moveTo(lastSeen.getX()+.5,lastSeen.getY(),lastSeen.getZ()+.5,.90);
            }
            @Override public boolean canContinueToUse(){
                var target=getTarget();
                return target!=null&&target.isAlive()&&canAttack(target)&&combatArea(target)
                        &&(home==null||home.distSqr(blockPosition())<=20*20)
                        &&(!(target instanceof Player p)||!p.isCreative()&&!p.isSpectator());
            }
            @Override protected boolean canPerformAttack(net.minecraft.world.entity.LivingEntity target){
                return level().getGameTime()-lastMeleeAttack>=20&&super.canPerformAttack(target);
            }
        });
        goalSelector.addGoal(4,new com.foam.relict.historical.ResidentInventory.GatherGoal(this));
        goalSelector.addGoal(4,new com.foam.relict.historical.HumanDayGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, .85));
        goalSelector.addGoal(5, new WatchNearby());
        var stroll = new WaterAvoidingRandomStrollGoal(this, .55);
        stroll.setInterval(160);
        goalSelector.addGoal(6, stroll);
        targetSelector.addGoal(1,new net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal(this){
            @Override protected boolean canAttack(net.minecraft.world.entity.LivingEntity target,net.minecraft.world.entity.ai.targeting.TargetingConditions conditions){
                return target!=null&&LowHeadSteve.this.canAttack(target)&&conditions.test(LowHeadSteve.this,target);
            }
        });
        targetSelector.addGoal(2,new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this,net.minecraft.world.entity.LivingEntity.class,2,true,false,
                e->e!=this&&!housemate(e)&&isWithinRestriction(e.blockPosition())&&(e instanceof Mob||e instanceof Player)&&(!(e instanceof Player p)||!p.isCreative()&&!p.isSpectator())));
    }

    @Override public void aiStep(){
        // PathfinderMob does not advance the swing clock (Monster does). Run on BOTH sides so
        // native animate packets produce nonzero getAttackAnim() values for the client model.
        updateSwingTime();
        super.aiStep();
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null) haunt(blockPosition());
        // Residents persist with their home; keep legacy counters readable, not as a disappearance timer.
        loadedTicks=Math.min(24000,loadedTicks+1);packFood();
        if(getTarget()!=null&&(!getTarget().isAlive()||!canAttack(getTarget())||home.distSqr(blockPosition())>20*20))setTarget(null);
        if(level().hasNearbyAlivePlayer(getX(),getY(),getZ(),18))witnessedTicks=Math.min(1200,witnessedTicks+1);
    }

    @Override public int getHeadRotSpeed() { return 8; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        backpack.save(tag);if(!backpackMeal.isEmpty())tag.put("ResidentMeal",backpackMeal.save(registryAccess()));
        if (home != null) tag.putLong("HauntHome", home.asLong());
        tag.putInt("WitnessedTicks", witnessedTicks);
        tag.putInt("LoadedTicks", loadedTicks);
        tag.putBoolean("HostileGearReady",gearReady);
        if(foodPacked)tag.putIntArray("ShadowFood",food);
        if(meal>=0)tag.putInt("ShadowMeal",meal);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        backpack.load(tag);setCanPickUpLoot(true);backpackMeal=net.minecraft.world.item.ItemStack.parseOptional(registryAccess(),tag.getCompound("ResidentMeal"));
        var speed=getAttribute(Attributes.MOVEMENT_SPEED);
        if(Math.abs(speed.getBaseValue()-.23)<.000001)speed.setBaseValue(.30);
        if (tag.contains("HauntHome")) haunt(BlockPos.of(tag.getLong("HauntHome")));
        witnessedTicks = net.minecraft.util.Mth.clamp(tag.getInt("WitnessedTicks"), 0, 1200);
        loadedTicks = net.minecraft.util.Mth.clamp(tag.getInt("LoadedTicks"), 0, 24000);
        gearReady=tag.getBoolean("HostileGearReady");equipForCombat();
        foodPacked=tag.contains("ShadowFood",net.minecraft.nbt.Tag.TAG_INT_ARRAY);
        var stored=tag.getIntArray("ShadowFood");int remaining=32;
        for(int i=0;i<food.length;i++){food[i]=i<stored.length?net.minecraft.util.Mth.clamp(stored[i],0,remaining):0;remaining-=food[i];}
        int pending=tag.contains("ShadowMeal")?tag.getInt("ShadowMeal"):-1;meal=pending==food.length&&!backpackMeal.isEmpty()?pending:foodPacked&&pending>=0&&pending<2?pending:-1;
        cancelMeal();packFood();
    }

    private final class RetreatAndEat extends Goal {
        private int retreatTicks;
        private RetreatAndEat(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public boolean canUse(){return (getTarget()==null?getHealth()<getMaxHealth():getHealth()<=getMaxHealth()*.35F)&&!isPassenger()&&nextMeal()>=0&&getOffhandItem().isEmpty();}
        @Override public boolean canContinueToUse(){return !isPassenger()&&(meal>=0||getHealth()<(getTarget()==null?getMaxHealth():getMaxHealth()*.65F)&&nextMeal()>=0&&getOffhandItem().isEmpty());}
        @Override public void start(){retreatTicks=0;getNavigation().stop();}
        @Override public void stop(){cancelMeal();getNavigation().stop();}
        @Override public void tick(){
            var threat=getTarget()!=null?getTarget():getLastHurtByMob();
            boolean pressed=threat!=null&&threat.isAlive()&&canAttack(threat)
                    &&isWithinMeleeAttackRange(threat)&&hasLineOfSight(threat);
            if(pressed){
                cancelMeal();getLookControl().setLookAt(threat,30,30);
                if(level().getGameTime()-lastMeleeAttack>=20)doHurtTarget(threat);
                if(retreatTicks>=36)retreatTicks=0;
            }
            if(meal>=0){if(!isUsingItem())cancelMeal();return;}
            if(getHealth()>=(getTarget()==null?getMaxHealth():getMaxHealth()*.65F))return;
            if(threat!=null&&threat.isAlive()&&distanceToSqr(threat)<49&&retreatTicks<36){
                if(retreatTicks%9==0){var away=net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(LowHeadSteve.this,10,5,threat.position());
                    if(away!=null&&isWithinRestriction(BlockPos.containing(away)))getNavigation().moveTo(away.x,away.y,away.z,1.35);
                    else getNavigation().moveTo(homePosition().getX()+.5,homePosition().getY(),homePosition().getZ()+.5,1.25);}
                retreatTicks++;return;
            }
            getNavigation().stop();beginMeal();
        }
    }

    private final class WatchNearby extends Goal {
        private Player watched;
        private int remaining;
        private int cooldown;

        private WatchNearby() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() {
            if(getTarget()!=null)return false;
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            watched = level().getNearestPlayer(LowHeadSteve.this, 8);
            return watched != null && watched.isAlive() && !watched.isSpectator()
                    && isWithinRestriction(watched.blockPosition()) && hasLineOfSight(watched);
        }

        @Override public void start() { remaining = adjustedTickDelay(80); }
        @Override public boolean canContinueToUse() {
            return getTarget()==null&&remaining > 0 && watched != null && watched.isAlive() && !watched.isSpectator()
                    && isWithinRestriction(watched.blockPosition()) && distanceToSqr(watched) <= 81
                    && hasLineOfSight(watched);
        }

        @Override public void tick() {
            remaining--;
            getLookControl().setLookAt(watched, 8, 12);
            double distance = distanceToSqr(watched);
            if (distance > 9 && remaining > adjustedTickDelay(20) && remaining % 6 == 0) {
                getNavigation().moveTo(watched, .8);
            } else if (distance <= 9 || remaining <= adjustedTickDelay(20)) {
                getNavigation().stop();
            }
        }

        @Override public void stop() {
            watched = null;
            cooldown = 60;
            getNavigation().stop();
        }
    }
}
