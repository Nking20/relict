package com.foam.relict.historical;

import com.foam.relict.april.MobTrophy;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Independent interpretation of Mob D. No Friends&Foes code, geometry or texture is bundled. */
public final class Wildfire extends Blaze {
    private static final EntityDataAccessor<Boolean> SHIELDED=SynchedEntityData.defineId(Wildfire.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHARGING=SynchedEntityData.defineId(Wildfire.class,EntityDataSerializers.BOOLEAN);
    private final ServerBossEvent healthBar = new ServerBossEvent(getType().getDescription(),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private int shieldDisabled, shockwaveCooldown = 100, volleyCooldown = 70, windup;
    private boolean volley;
    private BlockPos reactor;

    public Wildfire(EntityType<? extends Blaze> type,Level level){super(type,level);xpReward=20;}
    public static AttributeSupplier.Builder attributes(){
        return Blaze.createAttributes().add(Attributes.MAX_HEALTH,100).add(Attributes.ATTACK_DAMAGE,6)
                .add(Attributes.ARMOR,4).add(Attributes.KNOCKBACK_RESISTANCE,.5).add(Attributes.FOLLOW_RANGE,20);
    }
    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (isAlive()) healthBar.addPlayer(player);
    }
    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        healthBar.removePlayer(player);
    }
    @Override public void die(DamageSource source) {
        super.die(source);
        healthBar.removeAllPlayers();
    }

    @Override public ResourceKey<LootTable> getDefaultLootTable() {
        return EntityType.BLAZE.getDefaultLootTable();
    }

    @Override protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!recentlyHit) return;

        var rewards = List.of(
                MobTrophy.stack(MobTrophy.Data.rollGuaranteed(EntityType.getKey(getType()), random)),
                MobTrophy.stack(MobTrophy.Data.rollGuaranteed(EntityType.getKey(HistoricalContent.PIGMAN.get()), random)),
                new ItemStack(HistoricalContent.OLD_QUARTZ.get(), 4 + random.nextInt(5)),
                new ItemStack(HistoricalContent.OLD_SOUL_SAND.get(), 2 + random.nextInt(3)),
                new ItemStack(HistoricalContent.RUBY.get(), 1 + random.nextInt(2)),
                CraftmineGear.FIRE_WAND.get().getDefaultInstance());
        var pos = findRewardSpot(level);
        if (pos == null || !level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState())) {
            rewards.forEach(this::spawnAtLocation);
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) {
            level.removeBlock(pos, false);
            rewards.forEach(this::spawnAtLocation);
            return;
        }
        chest.applyComponents(DataComponentMap.builder()
                .set(DataComponents.CUSTOM_NAME, Component.translatable("container.relict.wildfire_rewards")).build(),
                DataComponentPatch.EMPTY);
        for (int index = 0; index < rewards.size(); index++) chest.setItem(11 + index, rewards.get(index));
        chest.setChanged();
        var center = Vec3.atCenterOf(pos).add(0, .5, 0);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 22, .34, .2, .34, .035);
        level.sendParticles(ParticleTypes.FIREWORK, center.x, center.y, center.z, 16, .24, .16, .24, .06);
        level.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, .6F, 1.1F);
    }

    private BlockPos findRewardSpot(ServerLevel level) {
        var center = blockPosition();
        for (int depth = 0; depth <= 16; depth++) {
            for (var pos : BlockPos.spiralAround(center.below(depth), 2, Direction.EAST, Direction.SOUTH)) {
                if (level.isOutsideBuildHeight(pos.below()) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) continue;
                var floor = pos.below();
                if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                        || !level.getFluidState(floor).isEmpty()
                        || level.getBlockState(floor).is(Blocks.MAGMA_BLOCK)) continue;
                boolean besideChest = false;
                for (var side : Direction.Plane.HORIZONTAL) {
                    var neighbor = pos.relative(side);
                    if (!level.hasChunkAt(neighbor) || level.getBlockState(neighbor).is(Blocks.CHEST)) {
                        besideChest = true;
                        break;
                    }
                }
                if (!besideChest) return pos.immutable();
            }
        }
        return null;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){
        super.defineSynchedData(builder);builder.define(SHIELDED,false);builder.define(CHARGING,false);
    }
    public boolean shielded(){return entityData.get(SHIELDED);}
    public boolean charging(){return entityData.get(CHARGING);}
    public static boolean shouldShield(boolean hasTarget,boolean firing,int disabled,boolean charging){
        return hasTarget&&!firing&&disabled<=0&&!charging;
    }
    public static float projectileDamage(float amount,boolean shielded){return shielded?amount*.25F:amount;}
    public void bindToReactor(BlockPos core){reactor=core.immutable();restrictTo(core.above(24),6);setPersistenceRequired();}
    public boolean belongsTo(BlockPos core){return core.equals(reactor);}
    @Override protected float getSoundVolume(){return .45F;}
    @Override public boolean hurt(DamageSource source,float amount){
        if(shielded()&&source.is(DamageTypeTags.IS_PROJECTILE)){
            amount=projectileDamage(amount,true);playSound(SoundEvents.SHIELD_BLOCK,.4F,.8F);
        }
        if(source.getDirectEntity() instanceof Player player&&player.getMainHandItem().is(ItemTags.AXES)){
            shieldDisabled=80;entityData.set(SHIELDED,false);
        }
        return super.hurt(source,amount);
    }
    @Override protected void customServerAiStep(){
        LivingEntity target=getTarget();
        if(reactor!=null&&target!=null&&(target.getY()<reactor.getY()+20||target.distanceToSqr(
                reactor.getX()+.5,target.getY(),reactor.getZ()+.5)>16*16))setTarget(null);
        super.customServerAiStep();
        boolean enraged = getHealth() <= getMaxHealth() / 2;
        healthBar.setName(getDisplayName());
        healthBar.setProgress(getHealth() / getMaxHealth());
        healthBar.setColor(enraged ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
        if(shieldDisabled>0)shieldDisabled--;
        if(shockwaveCooldown>0)shockwaveCooldown--;
        if(volleyCooldown>0)volleyCooldown--;
        target=getTarget();
        if(windup>0){
            if (target == null || !target.isAlive()) {
                windup = 0;
                if (volley) volleyCooldown = 45;
                else shockwaveCooldown = 60;
            } else if (--windup == 0) {
                if (volley) {
                    if (hasLineOfSight(target)) fireballFan(target, enraged);
                    volleyCooldown = enraged ? 100 : 150;
                } else {
                    shockwave();
                    shockwaveCooldown = enraged ? 110 : 160;
                }
            }
        } else if (target != null && hasLineOfSight(target)) {
            double distance = distanceToSqr(target);
            if (shockwaveCooldown == 0 && distance < 36) beginWindup(false, 20);
            else if (volleyCooldown == 0 && distance < 144) beginWindup(true, 26);
        }
        entityData.set(CHARGING,windup>0);
        entityData.set(SHIELDED,shouldShield(target!=null,isOnFire(),shieldDisabled,windup>0));
        if(reactor!=null){
            BlockPos home=reactor.above(24);
            if(getY()<home.getY()-.5||distanceToSqr(home.getX()+.5,getY(),home.getZ()+.5)>36)
                getMoveControl().setWantedPosition(home.getX()+.5,home.getY()+.4,home.getZ()+.5,1);
        }
    }
    private void beginWindup(boolean ranged, int ticks) {
        volley = ranged;
        windup = ticks;
        playSound(SoundEvents.BLAZE_BURN, .6F, ranged ? 1.25F : .65F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ranged ? ParticleTypes.LAVA : ParticleTypes.FLAME,
                    getX(), getY(.5), getZ(), 14, .55, .3, .55, .02);
        }
    }

    private void fireballFan(LivingEntity target, boolean enraged) {
        var origin = new Vec3(getX(), getY(.8), getZ());
        var direction = target.getBoundingBox().getCenter().subtract(origin).normalize();
        int fan = enraged ? 3 : 2;
        for (int i = -fan; i <= fan; i++) {
            var aim = direction.yRot(i * 9 * Mth.DEG_TO_RAD);
            var fireball = new SmallFireball(level(), this, aim);
            fireball.setPos(origin.add(aim.scale(getBbWidth() * .6)));
            level().addFreshEntity(fireball);
        }
        playSound(SoundEvents.BLAZE_SHOOT, .85F, .9F);
    }
    private void shockwave(){
        var server=(ServerLevel)level();
        server.sendParticles(ParticleTypes.FLAME,getX(),getY()+.2,getZ(),32,2,.15,2,.02);
        playSound(SoundEvents.BLAZE_SHOOT,.6F,.65F);
        for(Player player:server.getEntitiesOfClass(Player.class,getBoundingBox().inflate(4))){
            if(player.isCreative()||player.isSpectator()||Math.abs(player.getY()-getY())>2.5
                    ||distanceToSqr(player)>16||!hasLineOfSight(player))continue;
            if(player.hurt(damageSources().mobAttack(this),6)){
                player.igniteForSeconds(3);player.knockback(.7,getX()-player.getX(),getZ()-player.getZ());
            }
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);tag.putInt("ShieldDisabled",shieldDisabled);tag.putInt("ShockwaveCooldown",shockwaveCooldown);
        tag.putInt("VolleyCooldown", volleyCooldown);
        if(reactor!=null){tag.putBoolean("ReactorBound",true);tag.putInt("ReactorX",reactor.getX());tag.putInt("ReactorY",reactor.getY());tag.putInt("ReactorZ",reactor.getZ());}
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);shieldDisabled=Math.max(0,Math.min(80,tag.getInt("ShieldDisabled")));
        shockwaveCooldown=Math.max(20,Math.min(160,tag.getInt("ShockwaveCooldown")));windup=0;
        volleyCooldown = tag.contains("VolleyCooldown") ? Mth.clamp(tag.getInt("VolleyCooldown"), 20, 150) : 70;
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getBaseValue() == 60) {
            float healthFraction = getHealth() / getMaxHealth();
            health.setBaseValue(100);
            setHealth(getMaxHealth() * healthFraction);
        }
        if(tag.getBoolean("ReactorBound"))bindToReactor(new BlockPos(tag.getInt("ReactorX"),tag.getInt("ReactorY"),tag.getInt("ReactorZ")));
    }
}
