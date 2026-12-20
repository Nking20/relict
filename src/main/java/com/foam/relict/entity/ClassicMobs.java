package com.foam.relict.entity;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.restoration.BetaContent;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Separate saved entity types; none of these replace a minecraft:* registration. */
public final class ClassicMobs {
    private ClassicMobs() {
    }

    public interface ClassicAnimal {
    }

    public static final class Cow extends net.minecraft.world.entity.animal.Cow implements ClassicAnimal {
        public Cow(EntityType<? extends net.minecraft.world.entity.animal.Cow> type, Level level) {
            super(type, level);
        }

        @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){return com.foam.relict.restoration.BetaContent.COW_AMBIENT.get();}
        @Override protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damage){return com.foam.relict.restoration.BetaContent.COW_HURT.get();}
        @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return com.foam.relict.restoration.BetaContent.COW_HURT.get();}
        @Override protected float getSoundVolume(){return .22F;}
        @Override public void playSound(net.minecraft.sounds.SoundEvent sound,float volume,float pitch){super.playSound(sound,Math.min(volume,.22F),pitch);}
        @Override protected void playStepSound(net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state){
            var type=state.getSoundType(level(),pos,this);playSound(type.getStepSound(),Math.min(.06F,type.getVolume()*.06F),type.getPitch());
        }
        @Override public net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose){
            return isBaby()?ModEntities.OLD_COW.get().getDimensions().scale(.5F).withEyeHeight(.5525F):super.getDefaultDimensions(pose);
        }
        @Override public net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand){
            var stack=player.getItemInHand(hand);
            if(stack.is(Items.BUCKET)&&!isBaby()){
                // b1.8.1 milking had no modern, loud player-position milk sound.
                player.setItemInHand(hand,net.minecraft.world.item.ItemUtils.createFilledResult(stack,player,Items.MILK_BUCKET.getDefaultInstance()));
                return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
            }
            return super.mobInteract(player,hand);
        }

        @Override
        public Cow getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
            return ModEntities.OLD_COW.get().create(level);
        }

        @Override
        public ResourceKey<LootTable> getDefaultLootTable() {
            return ModEntities.OLD_COW.get().getDefaultLootTable();
        }
    }

    public static final class Pig extends net.minecraft.world.entity.animal.Pig implements ClassicAnimal {
        public Pig(EntityType<? extends net.minecraft.world.entity.animal.Pig> type, Level level) {
            super(type, level);
        }

        @Override
        public Pig getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
            return ModEntities.OLD_PIG.get().create(level);
        }

        @Override
        public ResourceKey<LootTable> getDefaultLootTable() {
            return ModEntities.OLD_PIG.get().getDefaultLootTable();
        }
    }

    public static final class Chicken extends net.minecraft.world.entity.animal.Chicken implements ClassicAnimal {
        public Chicken(EntityType<? extends net.minecraft.world.entity.animal.Chicken> type, Level level) {
            super(type, level);
        }

        @Override
        public Chicken getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
            return ModEntities.OLD_CHICKEN.get().create(level);
        }

        @Override
        public ResourceKey<LootTable> getDefaultLootTable() {
            return ModEntities.OLD_CHICKEN.get().getDefaultLootTable();
        }
    }

    @EventBusSubscriber(modid = RelictMod.MODID)
    public static final class Sheep extends net.minecraft.world.entity.animal.Sheep implements ClassicAnimal {
        public Sheep(EntityType<? extends net.minecraft.world.entity.animal.Sheep> type, Level level) {
            super(type, level);
        }

        @Override
        public Sheep getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
            Sheep lamb = ModEntities.OLD_SHEEP.get().create(level);
            if (lamb != null) {
                lamb.setColor(level.random.nextBoolean() ? getColor()
                        : ((net.minecraft.world.entity.animal.Sheep) otherParent).getColor());
            }
            return lamb;
        }

        @Override
        public ResourceKey<LootTable> getDefaultLootTable() {
            // Preserve colored fleece drops, including the separate sheared case.
            return isSheared() ? EntityType.SHEEP.getDefaultLootTable() : super.getDefaultLootTable();
        }

        @SubscribeEvent
        public static void replaceMutton(LivingDropsEvent event) {
            if (!(event.getEntity() instanceof Sheep)) return;
            for (var drop : event.getDrops()) {
                var stack = drop.getItem();
                if (stack.is(Items.MUTTON)) {
                    drop.setItem(stack.transmuteCopy(BetaContent.MUTTON.get()));
                } else if (stack.is(Items.COOKED_MUTTON)) {
                    drop.setItem(stack.transmuteCopy(BetaContent.COOKED_MUTTON.get()));
                }
            }
        }
    }

    public static final class Zombie extends net.minecraft.world.entity.monster.Zombie {
        public Zombie(EntityType<? extends net.minecraft.world.entity.monster.Zombie> type, Level level) {
            super(type, level);
        }

        @Override
        public ResourceKey<LootTable> getDefaultLootTable() {
            return ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("relict","entities/old_zombie"));
        }

        @Override
        protected boolean convertsInWater() {
            return false;
        }

        @Override
        @Nullable
        public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                            MobSpawnType reason, @Nullable SpawnGroupData group) {
            // Skip modern baby/jockey, equipment, enchantment and seasonal-head generation.
            setBaby(false);
            setCanPickUpLoot(false);
            return group;
        }
    }

    public static final class Skeleton extends net.minecraft.world.entity.monster.Skeleton {
        public Skeleton(EntityType<? extends net.minecraft.world.entity.monster.Skeleton> type, Level level) {
            super(type, level);
        }

        @Override
        public ResourceKey<LootTable> getDefaultLootTable() {
            return EntityType.SKELETON.getDefaultLootTable();
        }

        @Override
        public void reassessWeaponGoal() {
            // Equipping/loading a bow must not re-add the modern bow-drawing goal.
        }

        @Override
        protected void tickDeath() {
            if (deathTime == 19 && !isRemoved() && level() instanceof net.minecraft.server.level.ServerLevel server) {
                com.foam.relict.history.utility.SurvivalScatterArrow.scatter(server, this);
            }
            super.tickDeath();
        }

        @Override
        @Nullable
        public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                            MobSpawnType reason, @Nullable SpawnGroupData group) {
            setItemSlot(EquipmentSlot.MAINHAND, getRandom().nextBoolean() ? new ItemStack(Items.BOW) : ItemStack.EMPTY);
            setCanPickUpLoot(false);
            return group;
        }
    }
}
