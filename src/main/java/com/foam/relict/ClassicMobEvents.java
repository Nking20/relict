package com.foam.relict;

import com.foam.relict.entity.ClassicCombatGoals;
import com.foam.relict.entity.ClassicMobs;
import com.foam.relict.registry.ModItems;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class ClassicMobEvents {
    private static final TagKey<EntityType<?>> SURFACE_SWIMMERS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "surface_swimmers"));

    private ClassicMobEvents() {
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof ClassicMobs.Zombie zombie) {
            resetHostileGoals(zombie);
            zombie.goalSelector.addGoal(2, new ClassicCombatGoals.ZombieContact(zombie));
            zombie.targetSelector.addGoal(3,new NearestAttackableTargetGoal<>(zombie,com.foam.relict.historical.HistoricalMobs.WobblySteve.class,true));
            zombie.targetSelector.addGoal(3,new NearestAttackableTargetGoal<>(zombie,com.foam.relict.historical.HistoricalMobs.Human.class,true));
            zombie.setBaby(false);
            zombie.setCanPickUpLoot(false);
            zombie.setCanBreakDoors(false);
            zombie.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE).setBaseValue(0.0);
        } else if (event.getEntity() instanceof ClassicMobs.Skeleton skeleton) {
            resetHostileGoals(skeleton);
            skeleton.goalSelector.addGoal(2, new ClassicCombatGoals.SkeletonInstantShot(skeleton));
            skeleton.goalSelector.addGoal(2, new ClassicCombatGoals.SkeletonMelee(skeleton));
            skeleton.setCanPickUpLoot(false);
            skeleton.stopUsingItem();
            skeleton.setAggressive(false);
        } else if (event.getEntity() instanceof Animal animal && isClassicAnimal(animal)) {
            // These separate historical entities must not inherit modern wandering,
            // parent-following, panic navigation or player-watching goals.
            animal.goalSelector.removeAllGoals(goal -> true);
            animal.targetSelector.removeAllGoals(goal -> true);
            // Keep the existing wheat/breeding interaction; ordinary movement below
            // uses short heading-based bursts, not modern destination pathfinding.
            animal.goalSelector.addGoal(1, new LeaveWater(animal));
            animal.goalSelector.addGoal(2, new BreedGoal(animal, 1.0));
            animal.goalSelector.addGoal(5, new EarlyAnimalWander(animal));
        }
        if (event.getEntity() instanceof Mob mob && mob.getType().is(SURFACE_SWIMMERS)) {
            mob.goalSelector.removeAllGoals(goal -> goal instanceof FloatGoal);
            mob.goalSelector.addGoal(0, new WaterSurfaceGoal(mob));
        }
    }

    private static final class WaterSurfaceGoal extends FloatGoal {
        private final Mob mob;

        WaterSurfaceGoal(Mob mob) {
            super(mob);
            this.mob = mob;
        }

        @Override public boolean canUse() {
            return !mob.isPassenger() && (submerged() || super.canUse());
        }

        @Override public void tick() {
            if (submerged()) {
                var movement = mob.getDeltaMovement();
                mob.setDeltaMovement(movement.x, Math.max(movement.y, .16), movement.z);
            }
            super.tick();
        }

        private boolean submerged() {
            return mob.isInWater() && mob.isEyeInFluid(FluidTags.WATER)
                    && !mob.level().getBlockState(mob.blockPosition()).is(net.minecraft.world.level.block.Blocks.BUBBLE_COLUMN);
        }
    }

    /** A recovery goal only; normal historical wandering never uses this pathfinder. */
    private static final class LeaveWater extends Goal {
        private final Animal animal;
        private net.minecraft.core.BlockPos shore;
        private int searchCooldown, ticks;
        LeaveWater(Animal animal){this.animal=animal;setFlags(EnumSet.of(Flag.MOVE));}
        @Override public boolean canUse(){
            if(!animal.isInWaterOrBubble())return false;
            if(searchCooldown-- > 0)return false;
            searchCooldown=20;shore=findShore(animal);return shore!=null;
        }
        @Override public void start(){ticks=0;animal.getNavigation().moveTo(shore.getX()+.5,shore.getY(),shore.getZ()+.5,1.0);}
        @Override public boolean canContinueToUse(){return animal.isInWaterOrBubble()&&ticks<100&&!animal.getNavigation().isDone();}
        @Override public void tick(){ticks++;}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void stop(){animal.getNavigation().stop();}
        private static net.minecraft.core.BlockPos findShore(Animal animal){
            var origin=animal.blockPosition();net.minecraft.core.BlockPos best=null;double bestScore=Double.MAX_VALUE;
            for(int radius=1;radius<=8;radius++)for(int[] dir:new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}})for(int dy=-1;dy<=6;dy++){
                var pos=origin.offset(dir[0]*radius,dy,dir[1]*radius);
                if(!animal.level().hasChunkAt(pos)||!animal.level().getFluidState(pos).isEmpty()
                        ||!animal.level().getFluidState(pos.below()).isEmpty()
                        ||!animal.level().getBlockState(pos.below()).isFaceSturdy(animal.level(),pos.below(),net.minecraft.core.Direction.UP))continue;
                if(!animal.level().noCollision(animal,animal.getBoundingBox().move(pos.getX()+.5-animal.getX(),pos.getY()-animal.getY(),pos.getZ()+.5-animal.getZ())))continue;
                double score=pos.distToCenterSqr(animal.position());
                if(score<bestScore){best=pos;bestScore=score;}
            }
            return best;
        }
    }

    /** Early-style hesitant, erratic movement. Only installed on PRIM animals. */
    private static final class EarlyAnimalWander extends Goal {
        private final Animal animal;
        private int walkingTicks;
        private int restingTicks;
        private int playerCheckTicks;
        private int obstacleCooldown;
        private float heading;
        private boolean wasPanicking;
        private Player wheatPlayer;

        EarlyAnimalWander(Animal animal) {
            this.animal = animal;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override public boolean canUse() {
            return !animal.isPassenger() && !animal.isInWaterOrBubble() && !animal.isInLava();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override public void start() {
            animal.getNavigation().stop();
            heading = animal.getYRot();
            walkingTicks = 0;
            restingTicks = 20 + animal.getRandom().nextInt(80);
            wheatPlayer = null;
            playerCheckTicks = 0;
            wasPanicking = false;
            obstacleCooldown = 0;
        }

        @Override public void stop() {
            animal.getNavigation().stop();
            animal.getMoveControl().strafe(0, 0);
            animal.setXxa(0);
            animal.setZza(0);
            animal.setJumping(false);
            wheatPlayer = null;
        }

        @Override public void tick() {
            var random = animal.getRandom();
            if (obstacleCooldown > 0) obstacleCooldown--;
            var attacker = animal.getLastHurtByMob();
            boolean panicking = animal.isOnFire() || (attacker != null
                    && animal.tickCount - animal.getLastHurtByMobTimestamp() < 80);
            if (--playerCheckTicks <= 0) {
                var player = animal.level().getNearestPlayer(animal, 8.0);
                wheatPlayer = player != null && holdsWheat(player) ? player : null;
                playerCheckTicks = 20 + random.nextInt(20);
            }
            if (wheatPlayer != null && (!wheatPlayer.isAlive() || !holdsWheat(wheatPlayer)
                    || animal.distanceToSqr(wheatPlayer) > 100.0)) wheatPlayer = null;

            if (panicking && !wasPanicking) {
                heading = attacker == null ? heading + 90.0F
                        : (float)(Mth.atan2(animal.getZ() - attacker.getZ(), animal.getX() - attacker.getX()) * Mth.RAD_TO_DEG) - 90.0F;
                walkingTicks = 40 + random.nextInt(40);
                restingTicks = 0;
            }
            wasPanicking = panicking;
            boolean following = !panicking && wheatPlayer != null;
            boolean walking;
            if (following) {
                heading = (float)(Mth.atan2(wheatPlayer.getZ() - animal.getZ(), wheatPlayer.getX() - animal.getX()) * Mth.RAD_TO_DEG) - 90.0F;
                walking = animal.distanceToSqr(wheatPlayer) > 4.0;
            } else {
                if (walkingTicks <= 0 && --restingTicks <= 0) {
                    heading += (random.nextFloat() - 0.5F) * 240.0F;
                    walkingTicks = 20 + random.nextInt(60);
                    restingTicks = 20 + random.nextInt(80);
                }
                walking = walkingTicks-- > 0;
                if (random.nextInt(walking ? 30 : 45) == 0)
                    heading += (random.nextFloat() - 0.5F) * (panicking ? 150.0F : 90.0F);
            }
            heading = Mth.wrapDegrees(heading);
            double dx = -Mth.sin(heading * Mth.DEG_TO_RAD);
            double dz = Mth.cos(heading * Mth.DEG_TO_RAD);
            animal.setYRot(heading);
            animal.getLookControl().setLookAt(animal.getX() + dx * 4, animal.getEyeY(), animal.getZ() + dz * 4);
            if (walking) {
                if (unsafeGroundAhead(dx, dz)) {
                    animal.getMoveControl().setWantedPosition(animal.getX(), animal.getY(), animal.getZ(), 0);
                    animal.setXxa(0);animal.setZza(0);
                    heading = Mth.wrapDegrees(heading + 120.0F + random.nextFloat() * 120.0F);
                    walkingTicks = panicking ? 8 : 0;
                    restingTicks = panicking ? 0 : 10 + random.nextInt(15);
                    return;
                }
                animal.getMoveControl().setWantedPosition(animal.getX() + dx * 4, animal.getY(), animal.getZ() + dz * 4,
                        panicking ? 1.8 : following ? 1.1 : 1.0);
                if (animal.onGround() && animal.horizontalCollision && obstacleCooldown == 0) {
                    // No unprovoked flat-ground hops, or repeated jumping into a
                    // fence/tall wall. A real one-block step needs clear landing
                    // space; otherwise hesitate and choose another heading.
                    obstacleCooldown = 16;
                    if (canHopForward(dx, dz)) animal.getJumpControl().jump();
                    else {
                        heading = Mth.wrapDegrees(heading + 90.0F + random.nextFloat() * 90.0F);
                        walkingTicks = 0;
                        restingTicks = 8 + random.nextInt(12);
                    }
                }
            } else {
                animal.getMoveControl().strafe(0, 0);
            }
        }

        private boolean unsafeGroundAhead(double dx, double dz) {
            double reach = animal.getBbWidth() * 0.5 + 0.75;
            double x = animal.getX(), y = animal.getY() + 0.1, z = animal.getZ();
            var origin = BlockPos.containing(x, y, z);
            var near = BlockPos.containing(x + dx * reach * 0.5, y, z + dz * reach * 0.5);
            var far = BlockPos.containing(x + dx * reach, y, z + dz * reach);
            // Include the nearer cell so a one-block trench cannot be skipped at a boundary.
            return (!near.equals(origin) && unsafeGround(near)) || (!far.equals(near) && unsafeGround(far));
        }

        private boolean unsafeGround(BlockPos pos) {
            var level = animal.level();
            if (!level.hasChunkAt(pos) || NodeEvaluator.isBurningBlock(level.getBlockState(pos.above()))) return true;
            for (int down = 0; down <= 2; down++) {
                var check = pos.below(down);
                var state = level.getBlockState(check);
                if (!state.getFluidState().isEmpty() || NodeEvaluator.isBurningBlock(state)) return true;
                if (!state.getCollisionShape(level, check).isEmpty()) return false;
            }
            return true; // More than a one-block descent, not a walkable slope.
        }

        private boolean canHopForward(double dx, double dz) {
            double reach = animal.getBbWidth() * 0.5 + 0.3;
            var pos = net.minecraft.core.BlockPos.containing(
                    animal.getX() + dx * reach, animal.getY() + 0.1, animal.getZ() + dz * reach);
            var shape = animal.level().getBlockState(pos).getCollisionShape(animal.level(), pos);
            if (shape.isEmpty()) return false;
            double top = shape.max(net.minecraft.core.Direction.Axis.Y);
            return top > animal.maxUpStep() && top <= 1.0
                    && animal.level().noCollision(animal, animal.getBoundingBox().move(dx * reach, 1.0, dz * reach));
        }

        private static boolean holdsWheat(Player player) {
            return isWheat(player.getMainHandItem()) || isWheat(player.getOffhandItem());
        }
    }

    private static void resetHostileGoals(PathfinderMob mob) {
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(mob, 1.0));
        mob.goalSelector.addGoal(8, new LookAtPlayerGoal(mob, Player.class, 8.0F));
        mob.goalSelector.addGoal(8, new RandomLookAroundGoal(mob));
        mob.targetSelector.addGoal(1, new HurtByTargetGoal(mob));
        mob.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(mob, Player.class, true));
    }

    public static void onConversion(LivingConversionEvent.Pre event) {
        if (event.getEntity() instanceof ClassicMobs.Zombie && event.getOutcome() == EntityType.DROWNED) {
            event.setCanceled(true);
        }
    }

    public static void onAnimalInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Animal animal) || !isClassicAnimal(animal)) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (isWheat(held)) {
            event.setCanceled(true);
            if (animal.getAge() == 0 && animal.canFallInLove()) {
                event.setCancellationResult(InteractionResult.sidedSuccess(animal.level().isClientSide));
                if (!animal.level().isClientSide) {
                    if (!event.getEntity().getAbilities().instabuild) {
                        held.shrink(1);
                    }
                    animal.setInLove(event.getEntity());
                }
            }
        } else if (animal.isFood(held)) {
            // Carrots/seeds and baby growth acceleration belong to later versions.
            event.setCanceled(true);
        }
    }

    private static boolean isClassicAnimal(Animal animal) {
        return animal instanceof ClassicMobs.ClassicAnimal;
    }

    private static boolean isWheat(ItemStack stack) {
        return stack.is(Items.WHEAT) || stack.is(ModItems.WHEAT.get());
    }
}
