package com.foam.relict.addition;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** Normal blast strength and normal loot rules, but no explosion loot decay. */
public final class MiningTnt extends TntBlock {
    public static final MapCodec<TntBlock> CODEC=simpleCodec(MiningTnt::new);
    public static final String PROTECTED_LOOT="PrimMiningLoot";
    private static final ThreadLocal<Boolean> COLLECTING=ThreadLocal.withInitial(()->false);
    public MiningTnt(Properties p){super(p);}
    @Override public MapCodec<TntBlock> codec(){return CODEC;}
    @Override public boolean isFlammable(BlockState state,BlockGetter level,BlockPos p,Direction face){return true;}
    @Override public int getFlammability(BlockState state,BlockGetter level,BlockPos p,Direction face){return 100;}
    @Override public int getFireSpreadSpeed(BlockState state,BlockGetter level,BlockPos p,Direction face){return 15;}
    @Override public void onCaughtFire(BlockState state,Level level,BlockPos p,Direction face,LivingEntity igniter){
        if(level.isClientSide)return;
        var tnt=prime(level,p,igniter,80);level.addFreshEntity(tnt);
        level.playSound(null,p,SoundEvents.TNT_PRIMED,SoundSource.BLOCKS,.65F,1);
        level.gameEvent(igniter,GameEvent.PRIME_FUSE,p);
    }
    public static Primed prime(Level level,BlockPos p,LivingEntity owner,int fuse){
        var tnt=new Primed(AdditionContent.PRIMED_TNT.get(),level);tnt.owner=owner;
        tnt.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);tnt.setDeltaMovement(0,.2,0);tnt.setFuse(fuse);return tnt;
    }
    @Override public void wasExploded(Level level,BlockPos p,Explosion explosion){
        if(!level.isClientSide)level.addFreshEntity(prime(level,p,explosion.getIndirectSourceEntity(),10+level.random.nextInt(20)));
    }
    public static void protect(ItemEntity item){item.getPersistentData().putBoolean(PROTECTED_LOOT,true);item.setInvulnerable(true);}
    public static boolean protectedLoot(Entity e){return e instanceof ItemEntity&&e.getPersistentData().getBoolean(PROTECTED_LOOT);}
    public static void inheritProtection(ItemEntity a,ItemEntity b){if(protectedLoot(a)||protectedLoot(b)){protect(a);protect(b);}}
    public static void onItemJoin(EntityJoinLevelEvent e){
        if(!e.getLevel().isClientSide&&e.getEntity() instanceof ItemEntity item&&(COLLECTING.get()||protectedLoot(item)))protect(item);
    }
    public static void onDetonate(ExplosionEvent.Detonate e){
        boolean mining=e.getExplosion().getDirectSourceEntity() instanceof Primed;
        if(mining)e.getAffectedEntities().stream().filter(ItemEntity.class::isInstance).map(ItemEntity.class::cast).forEach(MiningTnt::protect);
        e.getAffectedEntities().removeIf(MiningTnt::protectedLoot);
    }
    public static void onExpire(ItemExpireEvent e){
        if(protectedLoot(e.getEntity())){e.getEntity().setExtendedLifetime();e.getEntity().lifespan=6000;e.setExtraLife(1);}
    }
    public static final class Primed extends PrimedTnt {
        private LivingEntity owner;
        private java.util.UUID savedOwner;
        public Primed(EntityType<? extends PrimedTnt> type,Level level){super(type,level);setBlockState(AdditionContent.MINING_TNT.get().defaultBlockState());}
        @Override public LivingEntity getOwner(){
            if(owner==null&&savedOwner!=null&&level() instanceof ServerLevel s&&s.getEntity(savedOwner) instanceof LivingEntity living)owner=living;
            return owner;
        }
        @Override protected void addAdditionalSaveData(CompoundTag n){super.addAdditionalSaveData(n);if(getOwner()!=null)n.putUUID("MiningOwner",getOwner().getUUID());}
        @Override protected void readAdditionalSaveData(CompoundTag n){super.readAdditionalSaveData(n);if(n.hasUUID("MiningOwner"))savedOwner=n.getUUID("MiningOwner");}
        public Explosion createBlast(){
            var calculator=new ExplosionDamageCalculator(){@Override public boolean shouldDamageEntity(Explosion x,Entity e){return !(e instanceof ItemEntity);}};
            return new Explosion(level(),this,null,calculator,getX(),getY(.0625),getZ(),4,false,Explosion.BlockInteraction.DESTROY,
                    ParticleTypes.EXPLOSION,ParticleTypes.EXPLOSION_EMITTER,SoundEvents.GENERIC_EXPLODE);
        }
        @Override protected void explode(){
            if(!(level() instanceof ServerLevel server))return;
            var blast=createBlast();if(NeoForge.EVENT_BUS.post(new ExplosionEvent.Start(server,blast)).isCanceled())return;
            boolean previous=COLLECTING.get();COLLECTING.set(true);
            try{blast.explode();blast.finalizeExplosion(false);}finally{COLLECTING.set(previous);}
            // Same server-to-client effect/knockback packet as ServerLevel.explode.
            for(var player:server.players())if(player.distanceToSqr(position())<4096)player.connection.send(new ClientboundExplodePacket(
                    getX(),getY(.0625),getZ(),4,blast.getToBlow(),blast.getHitPlayers().get(player),blast.getBlockInteraction(),
                    blast.getSmallExplosionParticles(),blast.getLargeExplosionParticles(),blast.getExplosionSound()));
        }
    }
}
