package com.foam.relict.historical;

import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.registry.ModItems;
import com.foam.relict.registry.ModToolTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.DifficultyInstance;

public final class HistoricalMobs {
    private HistoricalMobs() {}
    public static final class LivingPigman extends Zombie {
        public LivingPigman(EntityType<? extends Zombie> type,Level level){super(type,level);xpReward=0;setBaby(false);setCanPickUpLoot(false);setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.GOLDEN_SWORD));setDropChance(EquipmentSlot.MAINHAND,0);}
        public static AttributeSupplier.Builder attributes(){return Zombie.createAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.ATTACK_DAMAGE,3).add(Attributes.MOVEMENT_SPEED,.23).add(Attributes.SPAWN_REINFORCEMENTS_CHANCE,0);}
        @Override protected void registerGoals(){
            goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(2,new MeleeAttackGoal(this,1,false){@Override protected int getAttackInterval(){return 30;}});
            goalSelector.addGoal(7,new WaterAvoidingRandomStrollGoal(this,1));goalSelector.addGoal(8,new RandomLookAroundGoal(this));
            targetSelector.addGoal(1,new HurtByTargetGoal(this));
        }
        @Override protected boolean isSunSensitive(){return false;}
        @Override protected boolean convertsInWater(){return false;}
        @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor l,DifficultyInstance d,MobSpawnType r,SpawnGroupData g){return g;}
        @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){return net.minecraft.sounds.SoundEvents.PIG_AMBIENT;}
        @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s){return net.minecraft.sounds.SoundEvents.PIG_HURT;}
        @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return net.minecraft.sounds.SoundEvents.PIG_DEATH;}
        @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean recentlyHit){spawnAtLocation(new ItemStack(com.foam.relict.restoration.BetaContent.PORKCHOP.get(),1+random.nextInt(2)));}
        @Override public ResourceKey<LootTable> getDefaultLootTable(){return net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY;}
    }
    /** Classic c0.0.13a_03 Mob: persistent turning inertia and occasional ground jumps. */
    public static final class WobblySteve extends PathfinderMob {
        private float heading, turning;
        public WobblySteve(EntityType<? extends WobblySteve> type,Level level){
            super(type,level);heading=random.nextFloat()*6.283185F;turning=(random.nextFloat()+1)*.01F;
            if(!level.isClientSide&&random.nextInt(5)==0){
                var helmets=java.util.List.of("leather","chainmail","iron","gold","diamond");
                setItemSlot(EquipmentSlot.HEAD,new ItemStack(ClassicExpansion.ARMOR.get("classic_"+helmets.get(random.nextInt(helmets.size()))+"_helmet").get()));
            }
        }
        public static AttributeSupplier.Builder attributes(){return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,.25);}
        @Override public void leashTooFarBehaviour(){
            if(getLeashHolder() instanceof RelictWanderer trader&&getPersistentData().hasUUID("relict:caravan_owner")
                    &&trader.getUUID().equals(getPersistentData().getUUID("relict:caravan_owner"))){
                getNavigation().moveTo(trader,1.25);
                return;
            }
            super.leashTooFarBehaviour();
        }
        @Override protected void registerGoals() {}
        @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean recentlyHit){
            super.dropCustomDeathLoot(level,source,recentlyHit);
            spawnAtLocation(com.foam.relict.history.TechnicalRelics.reward(random,2+random.nextInt(6)));
        }
        @Override protected void customServerAiStep(){
            super.customServerAiStep();
            if(isPassenger()){getNavigation().stop();return;}
            if(WandererCaravan.follow(this))return;
            heading+=turning;
            turning=turning*.99F+(random.nextFloat()-random.nextFloat())*random.nextFloat()*random.nextFloat()*.08F;
            getMoveControl().setWantedPosition(getX()+Math.sin(heading)*4,getY(),getZ()+Math.cos(heading)*4,1);
            if(onGround()&&random.nextFloat()<.08F)getJumpControl().jump();
        }
        @Override public void addAdditionalSaveData(CompoundTag n){super.addAdditionalSaveData(n);n.putFloat("ClassicHeading",heading);n.putFloat("ClassicTurning",turning);}
        @Override public void readAdditionalSaveData(CompoundTag n){super.readAdditionalSaveData(n);if(n.contains("ClassicHeading")){heading=n.getFloat("ClassicHeading");turning=n.getFloat("ClassicTurning");}}
    }
    /** Standard player-shaped resident or wanderer, distinct from the Classic mob. */
    public static class Human extends PathfinderMob implements ResidentInventory.Carrier {
        private static final EntityDataAccessor<Integer> PROFILE = SynchedEntityData.defineId(Human.class, EntityDataSerializers.INT);
        private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(Human.class, EntityDataSerializers.INT);
        private static final ArmorItem.Type[] ARMOR_SLOTS = {
                ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        private BlockPos home;
        private final int[] food = new int[3];
        private final net.minecraft.core.NonNullList<ItemStack> spareTools=net.minecraft.core.NonNullList.withSize(2,ItemStack.EMPTY);
        private boolean toolsPacked;
        private BlockPos rememberedBed;
        private boolean foodPacked;
        private int meal = -1;
        private final ResidentInventory backpack=new ResidentInventory(this);
        private ItemStack backpackMeal=ItemStack.EMPTY;
        private static final int BARTER_TICKS = 60;
        private java.util.UUID barterCustomer;
        private int barterTicks;
        private int barterProgress;
        private boolean fleeing;
        @Override public ResidentInventory backpack(){return backpack;}
        @Override public boolean wantsToPickUp(ItemStack stack){return backpack.canAddItem(stack);}
        @Override protected void pickUpItem(net.minecraft.world.entity.item.ItemEntity item){backpack.pickup(item);}

        public Human(EntityType<? extends Human> type, Level level) {
            super(type, level);
            setPersistenceRequired();
            setCanPickUpLoot(true);
            if(getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation path)path.setCanOpenDoors(true);
        }

        public static AttributeSupplier.Builder attributes() {
            return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20)
                    .add(Attributes.MOVEMENT_SPEED, .24).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 16);
        }

        @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
            super.defineSynchedData(builder);
            builder.define(PROFILE, 0);
            builder.define(SKIN,-1);
        }

        public int profile() { return getEntityData().get(PROFILE); }
        public int appearance(){int skin=getEntityData().get(SKIN);return skin<0?profile():skin;}
        protected final void setAppearance(int appearance) { getEntityData().set(SKIN, appearance); }
        public boolean isResident() { return profile() >= 2; }

        private void setHome(BlockPos pos) {
            home = pos.immutable();
            if (staysNearHome()) restrictTo(home, rememberedBed!=null||isResident() ? 12 : 19);
        }
        protected boolean staysNearHome() { return true; }
        public BlockPos homePosition(){return home==null?blockPosition():home;}
        public BlockPos rememberedBed(){return rememberedBed;}
        public void rememberBed(BlockPos bed){rememberedBed=bed.immutable();setHome(bed);}
        public java.util.List<ItemStack> carriedTools(){return spareTools.stream().map(ItemStack::copy).toList();}
        public static Item tool(RandomSource source){
            return switch(source.nextInt(5)){
                case 0->ModItems.IRON_SWORD.get();case 1->ModItems.IRON_PICKAXE.get();case 2->ModItems.IRON_AXE.get();
                case 3->ModItems.IRON_SHOVEL.get();default->ModItems.IRON_HOE.get();
            };
        }
        private void packTools(RandomSource source){
            if(toolsPacked)return;toolsPacked=true;
            for(int i=0;i<spareTools.size();i++)spareTools.set(i,worn(tool(source),source));
            if(getMainHandItem().isEmpty()||getMainHandItem().is(Items.TORCH))setItemSlot(EquipmentSlot.MAINHAND,worn(tool(source),source));
        }

        public void settle(BlockPos pos, boolean resident, RandomSource source) {
            getEntityData().set(PROFILE, (resident ? 2 : 0) + source.nextInt(2));
            getEntityData().set(SKIN,source.nextInt(6));
            setHome(pos);
            setItemSlot(EquipmentSlot.MAINHAND, worn(tool(source), source));
            equipStartingArmor(source);
            packTools(source);
            packFood(source);
        }

        private void equipStartingArmor(RandomSource source) {
            for (var type : ARMOR_SLOTS) {
                var slot = type.getSlot();
                if (!getItemBySlot(slot).isEmpty() || source.nextInt(100) >= 42) continue;
                int roll = source.nextInt(100);
                String material = roll < 46 ? "leather" : roll < 68 ? "chainmail"
                        : roll < 86 ? "iron" : roll < 97 ? "gold" : "diamond";
                setItemSlot(slot, worn(classicArmor(material, type), source));
            }
            if (!getItemBySlot(EquipmentSlot.LEGS).isEmpty() && getItemBySlot(EquipmentSlot.FEET).isEmpty()) {
                setItemSlot(EquipmentSlot.FEET, worn(classicArmor("leather", ArmorItem.Type.BOOTS), source));
            }
        }

        @Override protected net.minecraft.world.InteractionResult mobInteract(Player player,net.minecraft.world.InteractionHand hand){
            var trade=beginBarter(player,hand);
            return trade.consumesAction()?trade:super.mobInteract(player,hand);
        }

        public InteractionResult beginBarter(Player player, InteractionHand hand) {
            ItemStack ruby = player.getItemInHand(hand);
            if (!ruby.is(HistoricalContent.RUBY.get()) || !canTrade() || barterTicks > 0 || !getOffhandItem().isEmpty()) {
                return InteractionResult.PASS;
            }
            if (!level().isClientSide) {
                setItemSlot(EquipmentSlot.OFFHAND, ruby.copyWithCount(1));
                ruby.consume(1, player);
                barterCustomer = player.getUUID();
                barterTicks = BARTER_TICKS;
                getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        private void tickBarter(ServerLevel level) {
            if (barterTicks <= 0) return;
            if (getTarget() == null && !fleeing) {
                getNavigation().stop();
                var facing = net.minecraft.world.phys.Vec3.directionFromRotation(0, getYRot());
                getLookControl().setLookAt(getX() + facing.x * 0.5, getEyeY() - 1.25, getZ() + facing.z * 0.5);
            }
            if (--barterTicks != 0) return;
            var customer = barterCustomer;
            barterCustomer = null;
            if (customer == null || !getOffhandItem().is(HistoricalContent.RUBY.get())) return;
            setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            recordCompletedTrade();
            HistoricalTrades.finishBarter(this, level, customer);
        }

        protected boolean canTrade() {
            return isAlive() && !isSleeping() && !isPassenger() && !fleeing && getTarget() == null;
        }

        protected final void recordCompletedTrade() {
            if (++barterProgress < 4) return;
            barterProgress = 0;
            upgradeEquipment();
        }

        private void upgradeEquipment() {
            var upgrades = new java.util.EnumMap<EquipmentSlot, Item>(EquipmentSlot.class);
            for (var type : ARMOR_SLOTS) {
                var existing = getItemBySlot(type.getSlot());
                var leather = classicArmor("leather", type);
                var chain = classicArmor("chainmail", type);
                var iron = classicArmor("iron", type);
                if (existing.isEmpty()) upgrades.put(type.getSlot(), leather);
                else if (existing.is(leather)) upgrades.put(type.getSlot(), chain);
                else if (existing.is(chain)) upgrades.put(type.getSlot(), iron);
                else if (existing.is(iron) || existing.is(classicArmor("gold", type))) {
                    upgrades.put(type.getSlot(), classicArmor("diamond", type));
                }
            }
            if (getMainHandItem().getItem() instanceof PickaxeItem pickaxe) {
                Item next = nextPickaxe(pickaxe.getTier());
                if (next != null) upgrades.put(EquipmentSlot.MAINHAND, next);
            }
            if (!upgrades.isEmpty()) {
                var slots = java.util.List.copyOf(upgrades.keySet());
                var slot = slots.get(random.nextInt(slots.size()));
                setItemSlot(slot, new ItemStack(upgrades.get(slot)));
            }
        }

        private static Item nextPickaxe(Tier tier) {
            if (tier == Tiers.WOOD || tier == ModToolTiers.CLASSIC_WOOD) return ModItems.BASIC_TOOLS.get("stone_pickaxe").get();
            if (tier == Tiers.STONE || tier == ModToolTiers.CLASSIC_STONE) return ModItems.IRON_PICKAXE.get();
            if (tier == Tiers.IRON || tier == Tiers.GOLD || tier == ModToolTiers.ANCESTRAL_IRON) return ModItems.DIAMOND_PICKAXE.get();
            return null;
        }

        private static Item classicArmor(String material, ArmorItem.Type type) {
            return ClassicExpansion.ARMOR.get("classic_" + material + "_" + type.getName()).get();
        }

        private static ItemStack worn(Item item, RandomSource source) {
            var stack = new ItemStack(item);
            if (stack.isDamageableItem()) stack.setDamageValue(source.nextInt(Math.max(1, stack.getMaxDamage() / 2)));
            return stack;
        }

        private void packFood(RandomSource source) {
            if (foodPacked) return;
            foodPacked = true;
            int portions = 10 + source.nextInt(23);
            int first = source.nextInt(food.length), kinds = 1 + source.nextInt(food.length);
            for (int i = 0; i < portions; i++) food[(first + source.nextInt(kinds)) % food.length]++;
        }

        private static Item foodItem(int index) {
            return switch (index) {
                case 0 -> ModItems.BAKED_POTATO.get();
                case 1 -> Items.BREAD;
                default -> ModItems.CARROT.get();
            };
        }

        private int nextMeal() {
            if(backpack.foodSlot()>=0)return food.length;
            for (int i = 0; i < food.length; i++) if (food[i] > 0) return i;
            return -1;
        }

        private void beginMeal() {
            if (!getOffhandItem().isEmpty() || isUsingItem()) return;
            meal = nextMeal();
            if (meal < 0) return;
            if(meal==food.length){backpackMeal=backpack.takeFood();setItemSlot(EquipmentSlot.OFFHAND,backpackMeal.copy());}
            else{food[meal]--;setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(foodItem(meal)));}
            startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
            if (!isUsingItem()) cancelMeal();
        }

        private void cancelMeal() {
            if (meal < 0) return;
            if (isUsingItem() && getUsedItemHand() == net.minecraft.world.InteractionHand.OFF_HAND) stopUsingItem();
            if(meal==food.length){
                if(ItemStack.isSameItemSameComponents(getOffhandItem(),backpackMeal)&&getOffhandItem().getCount()==1){backpack.storeOrDrop(getOffhandItem().copy());setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);}
                backpackMeal=ItemStack.EMPTY;meal=-1;return;
            }
            if (getOffhandItem().is(foodItem(meal)) && getOffhandItem().getCount() == 1) {
                food[meal]++;
                setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            meal = -1;
        }

        @Override protected void completeUsingItem() {
            if (meal < 0 || level().isClientSide || getUsedItemHand() != net.minecraft.world.InteractionHand.OFF_HAND) {
                super.completeUsingItem();
                return;
            }
            int finished = meal;
            if(finished==food.length){
                var props=backpackMeal.getFoodProperties(this);super.completeUsingItem();
                backpack.storeOrDrop(getOffhandItem().copy());setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
                backpackMeal=ItemStack.EMPTY;meal=-1;heal(props==null?1:Math.min(6,props.nutrition()));return;
            }
            super.completeUsingItem();
            if (getOffhandItem().isEmpty()) {
                meal = -1;
                heal(finished == 2 ? 3F : 5F);
            } else cancelMeal();
        }

        @Override protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
            stopUsingItem();backpack.dropAll();backpackMeal=ItemStack.EMPTY;
            // Keep normal doMobLoot/NeoForge drop handling, but don't use the mob's chance-based gear loss.
            for (var slot : EquipmentSlot.values()) {
                var stack = getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    spawnAtLocation(stack.copy());
                    setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            for (int i = 0; i < food.length; i++) {
                if (food[i] > 0) spawnAtLocation(new ItemStack(foodItem(i), food[i]));
                food[i] = 0;
            }
            for(int i=0;i<spareTools.size();i++){
                if(!spareTools.get(i).isEmpty())spawnAtLocation(spareTools.get(i).copy());
                spareTools.set(i,ItemStack.EMPTY);
            }
            meal = -1;
        }

        @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                       MobSpawnType reason, SpawnGroupData group) {
            settle(blockPosition(), random.nextBoolean(), random);
            return super.finalizeSpawn(level, difficulty, reason, group);
        }

        @Override protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(1, new RetreatAndEat());
            goalSelector.addGoal(1,new OpenDoorGoal(this,true));
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, false));
            goalSelector.addGoal(3, new TemptGoal(this, 1.05,
                    stack -> stack.is(HistoricalContent.RUBY.get()), false) {
                @Override public boolean canUse() { return canFollowRuby() && super.canUse(); }
                @Override public boolean canContinueToUse() { return canFollowRuby() && super.canContinueToUse(); }
            });
            goalSelector.addGoal(3,new HumanRestGoal(this));
            goalSelector.addGoal(4,new ResidentInventory.GatherGoal(this));
            goalSelector.addGoal(4,new HumanDayGoal(this));
            goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, .9));
            goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .8));
            goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7));
            goalSelector.addGoal(7, new RandomLookAroundGoal(this));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Zombie.class,10,true,false,z->isWithinRestriction(z.blockPosition())));
        }

        private boolean canFollowRuby() {
            return barterTicks == 0 && !fleeing && !isSleeping() && !isPassenger() && getTarget() == null;
        }

        @Override public boolean doHurtTarget(Entity target) {
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            return super.doHurtTarget(target);
        }

        @Override protected void customServerAiStep() {
            if(isSleeping()&&(!level().isNight()||getTarget()!=null))stopSleeping();
            super.customServerAiStep();
            if (home == null && !isPassenger()) setHome(blockPosition());
            packFood(random);
            packTools(random);
            if (level() instanceof ServerLevel server) tickBarter(server);
            if(rememberedBed!=null&&getTarget()!=null&&!isWithinRestriction(getTarget().blockPosition()))setTarget(null);
        }

        @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
        @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }

        @Override public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            backpack.save(tag);if(!backpackMeal.isEmpty())tag.put("ResidentMeal",backpackMeal.save(registryAccess()));
            tag.putInt("HumanProfile", profile());
            tag.putInt("HumanSkin",appearance());
            tag.putInt("BarterProgress", barterProgress);
            if (barterCustomer != null && barterTicks > 0) {
                tag.putUUID("BarterCustomer", barterCustomer);
                tag.putInt("BarterTicks", barterTicks);
            }
            if (home != null) tag.putLong("HumanHome", home.asLong());
            if (foodPacked) tag.putIntArray("HumanFood", food);
            if (meal >= 0) tag.putInt("HumanMeal", meal);
            if(rememberedBed!=null)tag.putLong("HumanBed",rememberedBed.asLong());
            if(toolsPacked){
                var tools=new net.minecraft.nbt.ListTag();
                for(var stack:spareTools)if(!stack.isEmpty())tools.add(stack.save(registryAccess()));
                tag.put("HumanTools",tools);
            }
        }

        @Override public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            barterProgress = net.minecraft.util.Mth.clamp(tag.getInt("BarterProgress"), 0, 3);
            barterTicks = tag.hasUUID("BarterCustomer")
                    ? net.minecraft.util.Mth.clamp(tag.getInt("BarterTicks"), 0, BARTER_TICKS) : 0;
            barterCustomer = barterTicks > 0 ? tag.getUUID("BarterCustomer") : null;
            backpack.load(tag);setCanPickUpLoot(true);backpackMeal=ItemStack.parseOptional(registryAccess(),tag.getCompound("ResidentMeal"));
            int saved = tag.contains("HumanProfile") ? tag.getInt("HumanProfile") : Math.floorMod(getUUID().hashCode(), 2);
            getEntityData().set(PROFILE, net.minecraft.util.Mth.clamp(saved, 0, 3));
            getEntityData().set(SKIN,tag.contains("HumanSkin")?net.minecraft.util.Mth.clamp(tag.getInt("HumanSkin"),0,5):profile());
            if (tag.contains("HumanHome")) setHome(BlockPos.of(tag.getLong("HumanHome")));
            if(tag.contains("HumanBed"))rememberBed(BlockPos.of(tag.getLong("HumanBed")));
            toolsPacked=tag.contains("HumanTools",net.minecraft.nbt.Tag.TAG_LIST);
            var tools=tag.getList("HumanTools",net.minecraft.nbt.Tag.TAG_COMPOUND);
            for(int i=0;i<spareTools.size();i++)spareTools.set(i,i<tools.size()?ItemStack.parseOptional(registryAccess(),tools.getCompound(i)):ItemStack.EMPTY);
            foodPacked = tag.contains("HumanFood", net.minecraft.nbt.Tag.TAG_INT_ARRAY);
            var stored = tag.getIntArray("HumanFood");
            int remaining = 32;
            for (int i = 0; i < food.length; i++) {
                food[i] = i < stored.length ? net.minecraft.util.Mth.clamp(stored[i], 0, remaining) : 0;
                remaining -= food[i];
            }
            int pending = tag.contains("HumanMeal") ? tag.getInt("HumanMeal") : -1;
            meal = pending==food.length&&!backpackMeal.isEmpty()?pending:foodPacked && pending >= 0 && pending < food.length ? pending : -1;
            cancelMeal(); // Return the single portion from the offhand after a save during chewing.
        }

        private final class RetreatAndEat extends Goal {
            private static final int SAFE_DISTANCE = 16;
            private static final int SAFE_TICKS = 15;
            private static final int RECENT_ATTACK_TICKS = 60;
            private static final double SPRINT_PATH_SPEED = 1.55;
            private LivingEntity threat;
            private long nextThreatScan;
            private int pathRefresh, clearTicks;

            RetreatAndEat() { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean requiresUpdateEveryTick() { return true; }

            @Override public boolean canUse() {
                if (isPassenger() || getHealth() >= getMaxHealth() || (!critical() && !canEat())) return false;
                return critical() ? canEat() || findThreat() != null : !isFighting();
            }

            @Override public boolean canContinueToUse() {
                if (isPassenger() || getHealth() >= getMaxHealth()) return false;
                if (fleeing) return true;
                boolean hasMeal = meal >= 0 || canEat();
                return critical() ? hasMeal || findThreat() != null : hasMeal && !isFighting();
            }

            @Override public void start() {
                pathRefresh = 0;
                clearTicks = 0;
                if (isSleeping()) stopSleeping();
                getNavigation().stop();
            }

            @Override public void stop() {
                cancelMeal();
                stopFleeing();
            }

            @Override public void tick() {
                var danger = findThreat();
                if (danger != null) {
                    cancelMeal();
                    clearTicks = 0;
                    if (fleeing || critical()) flee(danger);
                    return;
                }
                if (fleeing) {
                    if (++clearTicks < SAFE_TICKS) return;
                    stopFleeing();
                }
                if (meal >= 0) {
                    if (!isUsingItem()) cancelMeal();
                    return;
                }
                if (canEat()) beginMeal();
            }

            private boolean critical() {
                return getHealth() <= getMaxHealth() * .35F;
            }

            private boolean canEat() {
                return getOffhandItem().isEmpty() && nextMeal() >= 0;
            }

            private void flee(LivingEntity danger) {
                if (!fleeing) {
                    fleeing = true;
                    pathRefresh = 0;
                    setSprinting(true);
                }
                if (--pathRefresh > 0) return;
                pathRefresh = 8;
                var path = getNavigation().getPath();
                var end = path == null ? null : path.getEndNode();
                if (end != null && !path.isDone() && end.asBlockPos().distToCenterSqr(danger.position()) >= SAFE_DISTANCE * SAFE_DISTANCE) return;

                // The home radius is for daily activity. Escape paths can go beyond it.
                BlockPos center = getRestrictCenter();
                int radius = (int)getRestrictRadius();
                clearRestriction();
                try {
                    var away = LandRandomPos.getPosAway(Human.this, SAFE_DISTANCE, 6, danger.position());
                    if (away != null && away.distanceToSqr(danger.position()) > distanceToSqr(danger)) {
                        getNavigation().moveTo(away.x, away.y, away.z, SPRINT_PATH_SPEED);
                    }
                } finally {
                    if (radius >= 0) restrictTo(center, radius);
                }
            }

            private void stopFleeing() {
                if (fleeing) {
                    fleeing = false;
                    setSprinting(false);
                }
                getNavigation().stop();
            }

            private LivingEntity findThreat() {
                var attacker = recentAttacker();
                if (!nearbyThreat(threat) || (threat != getTarget() && threat != attacker
                        && !(threat instanceof Mob mob && threatens(mob)))) threat = null;
                consider(getTarget());
                consider(attacker);
                long now = level().getGameTime();
                if (now >= nextThreatScan) {
                    nextThreatScan = now + 8;
                    for (var mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(SAFE_DISTANCE),
                            this::threatens)) {
                        consider(mob);
                    }
                }
                return threat;
            }

            private void consider(LivingEntity candidate) {
                if (nearbyThreat(candidate) && (threat == null || distanceToSqr(candidate) < distanceToSqr(threat))) {
                    threat = candidate;
                }
            }

            private boolean threatens(Mob mob) {
                return mob.getTarget() == Human.this || ((critical() || fleeing) && mob instanceof Enemy
                        && !(mob instanceof NeutralMob) && !(mob instanceof LivingPigman)
                        && getSensing().hasLineOfSight(mob));
            }

            private LivingEntity recentAttacker() {
                return tickCount - getLastHurtByMobTimestamp() <= RECENT_ATTACK_TICKS ? getLastHurtByMob() : null;
            }

            private boolean isFighting() {
                return active(getTarget()) || findThreat() != null;
            }

            private boolean active(LivingEntity candidate) {
                return candidate != null && candidate != Human.this && candidate.isAlive() && candidate.level() == level();
            }

            private boolean nearbyThreat(LivingEntity candidate) {
                return active(candidate) && distanceToSqr(candidate) < SAFE_DISTANCE * SAFE_DISTANCE;
            }
        }
    }
    /** PE reactor pigman is a separate old biped, not a globally re-skinned zombified piglin. */
    public static final class Pigman extends Zombie {
        public Pigman(EntityType<? extends Zombie> type,Level level){super(type,level);xpReward=0;setBaby(false);setCanPickUpLoot(false);setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.GOLDEN_SWORD));setDropChance(EquipmentSlot.MAINHAND,0);}
        public static AttributeSupplier.Builder attributes(){return Zombie.createAttributes().add(Attributes.ATTACK_DAMAGE,5).add(Attributes.MOVEMENT_SPEED,.23).add(Attributes.SPAWN_REINFORCEMENTS_CHANCE,0);}
        @Override protected void registerGoals(){
            goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(2,new MeleeAttackGoal(this,1,false){@Override protected int getAttackInterval(){return 40;}});
            goalSelector.addGoal(7,new WaterAvoidingRandomStrollGoal(this,1));goalSelector.addGoal(8,new RandomLookAroundGoal(this));
            targetSelector.addGoal(1,new HurtByTargetGoal(this).setAlertOthers());
            targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,10,true,false,p->tickCount>=60&&distanceToSqr(p)<25));
        }
        @Override protected boolean isSunSensitive(){return false;}
        @Override protected boolean convertsInWater(){return false;}
        @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){return net.minecraft.sounds.SoundEvents.ZOMBIFIED_PIGLIN_AMBIENT;}
        @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s){return net.minecraft.sounds.SoundEvents.ZOMBIFIED_PIGLIN_HURT;}
        @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return net.minecraft.sounds.SoundEvents.ZOMBIFIED_PIGLIN_DEATH;}
        @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor l,DifficultyInstance d,MobSpawnType r,SpawnGroupData g){return g;}
        @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean recentlyHit){
            // PE 0.8.1 PigZombie::dropDeathLoot: 0 or 1 gold ingot, no modern nuggets.
            if(random.nextBoolean())spawnAtLocation(Items.GOLD_INGOT);
        }
        @Override public ResourceKey<LootTable> getDefaultLootTable(){return net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY;}
    }
}
