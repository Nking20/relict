package com.foam.relict.prim;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import java.util.*;
import java.util.function.Function;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid=RelictMod.MODID)
public final class HerobrineAltar {
    private HerobrineAltar(){}
    private record Attempt(ServerLevel level,BlockPos fire,UUID player,long tick){}
    private static final Map<MinecraftServer,List<Attempt>> PENDING=new WeakHashMap<>();
    /** This recognizes a different footprint and trigger from the 3x3x3 PE reactor. */
    public static boolean valid(BlockPos fire,Function<BlockPos,BlockState> blocks){
        BlockPos base=fire.below(2);BlockState center=blocks.apply(base),rack=blocks.apply(base.above());
        if(!(center.is(Blocks.MOSSY_COBBLESTONE)||center.is(ModBlocks.MOSSY_COBBLESTONE.get())))return false;
        if(!(rack.is(Blocks.NETHERRACK)||rack.is(HistoricalContent.OLD_NETHERRACK.get())))return false;
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)if(x!=0||z!=0){
            var gold=blocks.apply(base.offset(x,0,z));
            if(!gold.is(Blocks.GOLD_BLOCK)&&!gold.is(com.foam.relict.restoration.RestorationContent.GOLD.get()))return false;
            BlockState top=blocks.apply(base.offset(x,1,z));
            if(Math.abs(x)==1&&Math.abs(z)==1){if(!top.is(Blocks.REDSTONE_TORCH))return false;}else if(!top.isAir())return false;
        }
        return blocks.apply(fire).is(Blocks.FIRE);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent e){
        if(e.isCanceled()||!(e.getLevel() instanceof ServerLevel level)||!(e.getEntity() instanceof ServerPlayer p)||!e.getPlacedBlock().is(Blocks.FIRE))return;
        if(!p.getMainHandItem().is(Items.FLINT_AND_STEEL)&&!p.getOffhandItem().is(Items.FLINT_AND_STEEL))return;
        PENDING.computeIfAbsent(level.getServer(),s->new ArrayList<>()).add(new Attempt(level,e.getPos().immutable(),p.getUUID(),level.getGameTime()));
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e){
        List<Attempt> attempts=PENDING.remove(e.getServer());if(attempts==null)return;
        for(Attempt attempt:attempts){
            ServerLevel level=attempt.level();ServerPlayer player=level.getServer().getPlayerList().getPlayer(attempt.player());
            if(player==null||player.serverLevel()!=level||!valid(attempt.fire(),level::getBlockState))continue;
            if(!PrimSavedData.get(level).recordIgnition(attempt.fire(),attempt.tick()))continue;
            var him=PrimContent.HEROBRINE.get().create(level);if(him==null)continue;
            BlockPos location=findSighting(level,player,him);
            if(location==null){player.displayClientMessage(Component.translatable("message.relict.altar.no_space"),true);continue;}
            him.moveTo(location.getX()+.5,location.getY(),location.getZ()+.5,0,0);him.watch(player);
            if(!level.addFreshEntity(him))continue;
            level.sendParticles(ParticleTypes.SMOKE,attempt.fire().getX()+.5,attempt.fire().getY()+.5,attempt.fire().getZ()+.5,12,.3,.4,.3,.01);
            level.playSound(null,attempt.fire(),SoundEvents.FIRECHARGE_USE,SoundSource.BLOCKS,.7F,.7F);
            player.displayClientMessage(Component.translatable("message.relict.altar.active"),true);
        }
    }
    private static BlockPos findSighting(ServerLevel level,Player player,HerobrineEntity him){
        for(int i=0;i<48;i++){
            double angle=level.random.nextDouble()*Math.PI*2,radius=32+level.random.nextInt(25);
            int x=(int)Math.floor(player.getX()+Math.sin(angle)*radius),z=(int)Math.floor(player.getZ()+Math.cos(angle)*radius);
            BlockPos column=new BlockPos(x,player.getBlockY(),z);if(!level.hasChunkAt(column))continue;
            BlockPos pos=new BlockPos(x,level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z),z);
            if(!level.getWorldBorder().isWithinBounds(pos)||!level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP))continue;
            if(!level.getFluidState(pos).isEmpty()||!level.getBlockState(pos).isAir()||!level.getBlockState(pos.above()).isAir())continue;
            him.moveTo(x+.5,pos.getY(),z+.5,0,0);
            if(level.noCollision(him)&&player.hasLineOfSight(him))return pos;
        }
        return null;
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e){PENDING.remove(e.getServer());}
}
