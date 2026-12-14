package com.foam.relict.historical;

import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid="relict")
public final class WandererCaravan {
    private static final String NEXT="relict:next_caravan", END="relict:caravan_end", OWNER="relict:caravan_owner";

    @SubscribeEvent public static void tick(LevelTickEvent.Post event){
        if(!(event.getLevel() instanceof ServerLevel level)||!level.dimension().equals(OldWorldKeys.OLD_WORLD)
                ||level.getGameTime()%200!=0||!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                ||!level.getGameRules().getBoolean(GameRules.RULE_DO_TRADER_SPAWNING))return;
        long now=level.getGameTime();
        var rng=level.random;
        for(var player:level.players()){
            if(!player.isAlive()||player.isSpectator())continue;
            var data=player.getPersistentData();
            if(data.getLong(NEXT)>now)continue;
            boolean first=!data.contains(NEXT);
            data.putLong(NEXT,now+12000+rng.nextInt(12001));
            if(first||!level.getEntitiesOfClass(RelictWanderer.class,player.getBoundingBox().inflate(80),
                    mob->mob.getPersistentData().contains(END)).isEmpty())continue;
            for(int i=0;i<12;i++){
                double angle=rng.nextDouble()*Math.PI*2,radius=25+rng.nextInt(23);
                var pos=player.blockPosition().offset((int)Math.round(Math.cos(angle)*radius),0,(int)Math.round(Math.sin(angle)*radius));
                if(!level.hasChunkAt(pos)||Math.abs(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,pos.getX(),pos.getZ())-pos.getY())>12)continue;
                if(spawn(level,pos))break;
            }
        }
    }

    private static boolean place(ServerLevel level,Mob mob,BlockPos column,long end){
        if(mob==null||!level.hasChunkAt(column))return false;
        var pos=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column);
        if(!level.getWorldBorder().isWithinBounds(pos)||!level.getBlockState(pos.below()).isSolidRender(level,pos.below())
                ||!level.getFluidState(pos.below()).isEmpty())return false;
        mob.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,level.random.nextFloat()*360,0);
        if(!level.noCollision(mob)||level.containsAnyLiquid(mob.getBoundingBox()))return false;
        mob.setPersistenceRequired();
        mob.getPersistentData().putLong(END,end);
        return true;
    }
    public static boolean spawn(ServerLevel level,BlockPos pos){
        long end=level.getGameTime()+36000+level.random.nextInt(18001);
        var trader=HistoricalContent.WANDERER.get().create(level);
        var left=HistoricalContent.HUMAN.get().create(level);
        var right=HistoricalContent.HUMAN.get().create(level);
        if(!place(level,trader,pos,end)||!place(level,left,pos.west(2),end)||!place(level,right,pos.east(2),end)
                ||Math.abs(left.getY()-trader.getY())>2||Math.abs(right.getY()-trader.getY())>2)return false;
        if(!level.addFreshEntity(trader)||!level.addFreshEntity(left)||!level.addFreshEntity(right)){
            left.discard();right.discard();trader.discard();return false;
        }
        for(var steve:java.util.List.of(left,right)){
            steve.getPersistentData().putUUID(OWNER,trader.getUUID());
            steve.setLeashedTo(trader,true);
        }
        return true;
    }

    static boolean follow(HistoricalMobs.WobblySteve steve){
        var data=steve.getPersistentData();
        if(!data.hasUUID(OWNER))return false;
        if(((ServerLevel)steve.level()).getEntity(data.getUUID(OWNER)) instanceof RelictWanderer trader){
            if(steve.distanceToSqr(trader)>9&&steve.tickCount%10==0)steve.getNavigation().moveTo(trader,1.15);
            if(steve.onGround()&&steve.getRandom().nextFloat()<.08F)steve.getJumpControl().jump();
        }
        return true;
    }

    @SubscribeEvent public static void expire(EntityTickEvent.Post event){
        if(!(event.getEntity() instanceof RelictWanderer||event.getEntity() instanceof HistoricalMobs.WobblySteve)
                ||!(event.getEntity().level() instanceof ServerLevel level))return;
        var mob=(Mob)event.getEntity();
        var data=mob.getPersistentData();
        if(!data.contains(END))return;
        long now=level.getGameTime();
        if(mob instanceof RelictWanderer trader&&trader.getTradingPlayer()!=null){
            data.putLong(END,data.getLong(END)+1);
            return;
        }
        if(data.hasUUID(OWNER)&&level.getEntity(data.getUUID(OWNER)) instanceof RelictWanderer owner){
            data.putLong(END,owner.getPersistentData().getLong(END));
            if(owner.getTradingPlayer()!=null)return;
        }
        if(now>=data.getLong(END)){
            if(mob.isLeashed())mob.dropLeash(true,false);
            mob.discard();
        }
    }
}
