package com.foam.relict.world;

import com.foam.relict.RelictMod;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid=RelictMod.MODID)
public final class EternalNight {
    public static final ResourceKey<Biome> BIOME=ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"eternal_night"));
    private static final Map<ServerPlayer,Anchor> ANCHORS=new WeakHashMap<>();
    private record Anchor(ServerLevel level,Vec3 pos,int tick){}
    private EternalNight(){}

    public static boolean region(long seed,int x,int z) {
        if(Math.abs(x)<768&&Math.abs(z)<768)return false;
        int cell=768;
        long key=net.minecraft.util.Mth.getSeed(Math.floorDiv(x,cell),41,Math.floorDiv(z,cell))^Long.rotateLeft(seed,15);
        key=(key^(key>>>30))*0xbf58476d1ce4e5b9L;
        if(Math.floorMod(key,8)!=0)return false;
        int dx=Math.floorMod(x,cell)-384,dz=Math.floorMod(z,cell)-384;
        int radius=124+Math.floorMod(key>>>17,65);
        return dx*dx+dz*dz<radius*radius;
    }

    public static boolean open(long time) {
        int tick=Math.floorMod(time,24000);
        return tick>=12000&&tick<23000;
    }

    public static boolean inside(net.minecraft.world.level.Level level,Vec3 pos) {
        if(!level.dimension().equals(OldWorldKeys.OLD_WORLD))return false;
        if(!(level instanceof ServerLevel server))return level.getBiome(BlockPos.containing(pos.x,64,pos.z)).is(BIOME);
        var source=server.getChunkSource();
        int x=net.minecraft.util.Mth.floor(pos.x),z=net.minecraft.util.Mth.floor(pos.z);
        int qx=QuartPos.fromBlock(x),qz=QuartPos.fromBlock(z);
        var chunk=source.getChunkNow(x>>4,z>>4);
        // Existing chunks keep their saved biome, so an upgrade cannot create invisible borders there.
        return (chunk!=null?chunk.getNoiseBiome(qx,16,qz):
                source.getGenerator().getBiomeSource().getNoiseBiome(qx,16,qz,source.randomState().sampler())).is(BIOME);
    }

    public static boolean allowsPortalTravel(ServerLevel from,Vec3 source,ServerLevel to,Vec3 target) {
        if(from==to)return permitsMovement(from,source,target);
        return (open(from.getDayTime())||!inside(from,source))&&(open(to.getDayTime())||!inside(to,target));
    }

    private static boolean permitsMovement(ServerLevel level,Vec3 from,Vec3 to) {
        if(!level.dimension().equals(OldWorldKeys.OLD_WORLD)||open(level.getDayTime()))return true;
        double length=Math.max(Math.abs(to.x-from.x),Math.abs(to.z-from.z));
        if(length==0)return true;
        int samples=Math.max(1,(int)Math.ceil(length));
        if(samples>256)return false;
        boolean inner=inside(level,from);
        for(int i=1;i<=samples;i++)if(inside(level,from.lerp(to,i/(double)samples))!=inner)return false;
        return true;
    }

    @SubscribeEvent public static void command(EntityTeleportEvent.TeleportCommand event) {
        if(event.getEntity() instanceof ServerPlayer player)ANCHORS.remove(player);
    }

    @SubscribeEvent public static void spread(EntityTeleportEvent.SpreadPlayersCommand event) {
        if(event.getEntity() instanceof ServerPlayer player)ANCHORS.remove(player);
    }

    @SubscribeEvent public static void pearl(EntityTeleportEvent.EnderPearl event) {
        if(event.getEntity() instanceof ServerPlayer player
                &&!permitsMovement(player.serverLevel(),player.position(),new Vec3(event.getTargetX(),event.getTargetY(),event.getTargetZ())))
            event.setCanceled(true);
    }

    @SubscribeEvent public static void chorus(EntityTeleportEvent.ChorusFruit event) {
        if(event.getEntity() instanceof ServerPlayer player
                &&!permitsMovement(player.serverLevel(),player.position(),new Vec3(event.getTargetX(),event.getTargetY(),event.getTargetZ())))
            event.setCanceled(true);
    }

    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if(!(event.getEntity() instanceof ServerPlayer player))return;
        var level=player.serverLevel();
        if(!level.dimension().equals(OldWorldKeys.OLD_WORLD)||!player.isAlive()||player.isSpectator()){
            ANCHORS.remove(player);
            return;
        }
        var current=player.position();
        var previous=ANCHORS.get(player);
        if(previous==null||previous.level!=level||player.tickCount-previous.tick>2
                ||permitsMovement(level,previous.pos,current)){
            ANCHORS.put(player,new Anchor(level,current,player.tickCount));
            return;
        }
        player.stopRiding();
        player.connection.teleport(previous.pos.x,previous.pos.y,previous.pos.z,player.getYRot(),player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        ANCHORS.put(player,new Anchor(level,previous.pos,player.tickCount));
        if(player.tickCount%12==0)player.displayClientMessage(Component.translatable("message.relict.eternal_night.closed"),true);
    }
}
