package com.foam.relict.world;

import com.foam.relict.RelictMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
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
        int cell=1024;
        int cellX=Math.floorDiv(x,cell),cellZ=Math.floorDiv(z,cell);
        long key=net.minecraft.util.Mth.getSeed(cellX,41,cellZ)^Long.rotateLeft(seed,15);
        key=(key^(key>>>30))*0xbf58476d1ce4e5b9L;
        if(Math.floorMod(key,8)!=0)return false;
        int dx=Math.floorMod(x,cell)-512,dz=Math.floorMod(z,cell)-512;
        int radius=256+Math.floorMod(key>>>17,65);
        // Reject an entire candidate that intersects the protected spawn square.
        long spawnX=Math.max(0,Math.abs((long)cellX*cell+512)-768);
        long spawnZ=Math.max(0,Math.abs((long)cellZ*cell+512)-768);
        if(spawnX*spawnX+spawnZ*spawnZ<(long)radius*radius)return false;
        return dx*dx+dz*dz<radius*radius;
    }

    public static boolean open(long time) {
        int tick=Math.floorMod(time,24000);
        return tick>=12000&&tick<23000;
    }

    public static boolean inside(net.minecraft.world.level.Level level,Vec3 pos) {
        if(!level.dimension().equals(OldWorldKeys.OLD_WORLD))return false;
        return Boolean.TRUE.equals(column(level,QuartPos.fromBlock(net.minecraft.util.Mth.floor(pos.x)),
                QuartPos.fromBlock(net.minecraft.util.Mth.floor(pos.z))));
    }

    /** Null on a client missing this chunk. Never invent a visible edge against unloaded data. */
    public static Boolean column(net.minecraft.world.level.Level level,int qx,int qz) {
        if(!level.dimension().equals(OldWorldKeys.OLD_WORLD))return false;
        var chunk=level.getChunkSource().getChunkNow(qx>>2,qz>>2);
        if(chunk!=null)return chunk.getNoiseBiome(qx,16,qz).is(BIOME);
        if(!(level instanceof ServerLevel server))return null;
        var source=server.getChunkSource();
        return source.getGenerator().getBiomeSource().getNoiseBiome(qx,16,qz,source.randomState().sampler()).is(BIOME);
    }

    /** Use the same four-block edges as the visible border, on both sides of normal entity collision. */
    public static List<VoxelShape> boundaryCollisions(Entity entity, Level level, AABB sweep) {
        if (entity == null || !level.dimension().equals(OldWorldKeys.OLD_WORLD) || open(level.getDayTime())) return List.of();
        if (!(entity instanceof Player && !entity.isSpectator())
                && entity.getPassengers().stream().noneMatch(passenger -> passenger instanceof Player && !passenger.isSpectator())) {
            return List.of();
        }
        int minX = QuartPos.fromBlock(net.minecraft.util.Mth.floor(sweep.minX)) - 1;
        int maxX = QuartPos.fromBlock(net.minecraft.util.Mth.floor(sweep.maxX));
        int minZ = QuartPos.fromBlock(net.minecraft.util.Mth.floor(sweep.minZ)) - 1;
        int maxZ = QuartPos.fromBlock(net.minecraft.util.Mth.floor(sweep.maxZ));
        // Ordinary motion is only a few blocks. The teleport guard handles exceptional long jumps.
        if (maxX - minX > 66 || maxZ - minZ > 66) return List.of();
        var walls = new ArrayList<VoxelShape>();
        double epsilon = 0.001;
        for (int qx = minX; qx <= maxX; qx++) {
            for (int qz = minZ; qz <= maxZ; qz++) {
                int x = QuartPos.toBlock(qx), z = QuartPos.toBlock(qz);
                var east = new AABB(x + 4 - epsilon, sweep.minY - 1, z,
                        x + 4 + epsilon, sweep.maxY + 1, z + 4);
                var south = new AABB(x, sweep.minY - 1, z + 4 - epsilon,
                        x + 4, sweep.maxY + 1, z + 4 + epsilon);
                if (!sweep.intersects(east) && !sweep.intersects(south)) continue;
                Boolean here = column(level, qx, qz);
                if (here == null) continue;
                if (sweep.intersects(east)) {
                    Boolean there = column(level, qx + 1, qz);
                    if (there != null && !there.equals(here)) walls.add(Shapes.create(east));
                }
                if (sweep.intersects(south)) {
                    Boolean there = column(level, qx, qz + 1);
                    if (there != null && !there.equals(here)) walls.add(Shapes.create(south));
                }
            }
        }
        return walls;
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
