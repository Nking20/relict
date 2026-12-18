package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.block.AlbumPortalBlock;
import com.foam.relict.block.OldAlbumBlock;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import com.foam.relict.registry.ModParticles;
import com.foam.relict.world.AlbumPortalLinks.Endpoint;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Loads paired gates using temporary chunk tickets before looking for a safe landing. */
@EventBusSubscriber(modid=RelictMod.MODID)
public final class OldWorldTeleporter {
    public static final int SEARCH_RADIUS=8,COOLDOWN_TICKS=20,LOAD_TIMEOUT_TICKS=100,PORTAL_WAIT_TICKS=80;
    private static final TicketType<UUID> TICKET=TicketType.create("relict_photo",UUID::compareTo,LOAD_TIMEOUT_TICKS+20);
    private static final Map<UUID,Pending> PENDING=new HashMap<>();
    private record Pending(ServerLevel source, ServerLevel target, Endpoint entrance, BlockPos origin,
                           boolean entering, int deadline, int portalTicks, List<ChunkPos> chunks) {}
    private OldWorldTeleporter(){}
    private static void message(ServerPlayer player,String key){player.displayClientMessage(Component.translatable("message.relict.travel."+key),true);}

    public static void teleport(ServerPlayer player,BlockPos albumPos){
        if (!player.isAlive() || player.isSleeping() || player.isSpectator() || !player.canUsePortal(false)
                || player.getCooldowns().isOnCooldown(ModItems.OLD_PHOTOGRAPH.get())
                || !AlbumPortalBlock.touches(player.serverLevel(), albumPos, player.getBoundingBox())) return;
        request(player, albumPos, true);
    }

    private static ResourceKey<Level> unlinkedDestination(ServerLevel source) {
        return source.dimension().equals(OldWorldKeys.OLD_WORLD) ? Level.OVERWORLD : OldWorldKeys.OLD_WORLD;
    }

    public static void prepare(ServerPlayer player, BlockPos album) {
        request(player, album, false);
    }

    private static void request(ServerPlayer player, BlockPos album, boolean entering) {
        request(player, album, entering, player.server.getTickCount() + LOAD_TIMEOUT_TICKS
                + (entering ? PORTAL_WAIT_TICKS : 0));
    }

    private static void request(ServerPlayer player, BlockPos album, boolean entering, int deadline) {
        if (!player.isAlive()) return;
        var source = player.serverLevel();
        var entrance = new Endpoint(source.dimension(), album);
        var pending = PENDING.get(player.getUUID());
        if (pending != null && pending.entrance.equals(entrance)) {
            if (entering && !pending.entering) {
                int effectiveDeadline = Math.max(pending.deadline,
                        player.server.getTickCount() + LOAD_TIMEOUT_TICKS + PORTAL_WAIT_TICKS);
                PENDING.put(player.getUUID(), new Pending(source, pending.target, entrance, pending.origin, true,
                        effectiveDeadline, 0, pending.chunks));
                advance(player);
            }
            return;
        }
        if (pending != null) release(player.getUUID(), pending);
        var peer = AlbumPortalLinks.get(player.server).peer(entrance);
        if (!entering && peer != null) {
            return;
        }
        var target = player.server.getLevel(peer == null ? unlinkedDestination(source) : peer.dimension());
        if (target == null) {
            travelFailed(player, "missing");
            return;
        }
        var origin = peer == null ? entrance.album() : peer.album();
        var chunks = new ArrayList<ChunkPos>();
        int margin = SEARCH_RADIUS + 4;
        for (int x = (origin.getX()-margin)>>4; x <= (origin.getX()+margin)>>4; x++) {
            for (int z = (origin.getZ()-margin)>>4; z <= (origin.getZ()+margin)>>4; z++) {
                var chunk = new ChunkPos(x, z);
                chunks.add(chunk);
                target.getChunkSource().addRegionTicket(TICKET, chunk, 0, player.getUUID());
            }
        }
        PENDING.put(player.getUUID(), new Pending(source, target, entrance, origin, entering, deadline, 0, chunks));
        advance(player);
    }
    private static void release(UUID id,Pending pending){
        PENDING.remove(id);
        for(var chunk:pending.chunks)pending.target.getChunkSource().removeRegionTicket(TICKET,chunk,0,id);
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event){if(event.getEntity() instanceof ServerPlayer player)advance(player);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){var pending=PENDING.get(event.getEntity().getUUID());if(pending!=null)release(event.getEntity().getUUID(),pending);}
    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone event){
        var id=event.getOriginal().getUUID();
        var pending=PENDING.get(id);
        if(pending!=null)release(id,pending);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event){PENDING.clear();}
    private static void advance(ServerPlayer player){
        var pending=PENDING.get(player.getUUID());if(pending==null)return;
        var album = pending.entrance.album();
        if (!player.isAlive() || player.serverLevel() != pending.source || !pending.source.hasChunkAt(album)
                || !AlbumPortalBlock.isOpen(pending.source, album)
                || (pending.entering && (!player.canUsePortal(false) || player.isSpectator() || player.isSleeping()
                    || !AlbumPortalBlock.touches(pending.source, album, player.getBoundingBox())))) {
            release(player.getUUID(), pending);
            return;
        }
        var links = AlbumPortalLinks.get(player.server);
        var peer = links.peer(pending.entrance);
        if (peer != null && (!peer.dimension().equals(pending.target.dimension()) || !peer.album().equals(pending.origin))) {
            release(player.getUUID(), pending);
            if(player.server.getTickCount()>=pending.deadline)travelFailed(player,"timeout");
            else request(player, album, pending.entering, pending.deadline);
            return;
        }
        if (pending.entering && pending.portalTicks < PORTAL_WAIT_TICKS) {
            pending = new Pending(pending.source, pending.target, pending.entrance, pending.origin,
                    true, pending.deadline, pending.portalTicks + 1, pending.chunks);
            PENDING.put(player.getUUID(), pending);
        }
        for(var chunk:pending.chunks)if(pending.target.getChunkSource().getChunkNow(chunk.x,chunk.z)==null){
            if(player.server.getTickCount()>=pending.deadline){release(player.getUUID(),pending);travelFailed(player,"timeout");}return;
        }
        boolean canBuild = pending.target.dimension().equals(unlinkedDestination(pending.source));
        if (peer != null && canBuild && !pending.target.getBlockState(peer.album()).is(ModBlocks.OLD_ALBUM.get())) {
            links.unlink(pending.entrance);
            peer = null;
        }
        if (peer == null && canBuild) {
            var direction = pending.source.getBlockState(album).getValue(OldAlbumBlock.FACING);
            var exit = buildDestination(pending.target, pending.origin, direction, player, links);
            if (exit != null) {
                peer = new Endpoint(pending.target.dimension(), exit);
                links.link(pending.entrance, peer);
            }
        }
        if (!pending.entering) {
            release(player.getUUID(), pending);
            if (peer == null) message(player, "unsafe");
            return;
        }
        if (pending.portalTicks < PORTAL_WAIT_TICKS) return;
        var at = peer == null ? null : linkedLanding(pending.target, peer.album(), player);
        if (at == null) {
            release(player.getUUID(), pending);
            travelFailed(player, "unsafe");
            return;
        }
        var departure = player.position();
        player.stopRiding();
        boolean moved=player.teleportTo(pending.target,at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),player.getYRot(),player.getXRot());
        release(player.getUUID(),pending);
        if(!moved){travelFailed(player,"unsafe");return;}
        player.fallDistance=0;player.setDeltaMovement(Vec3.ZERO);
        player.getCooldowns().addCooldown(ModItems.OLD_PHOTOGRAPH.get(),COOLDOWN_TICKS);
        // Same client level event as vanilla's DimensionTransition.PLAY_PORTAL_SOUND.
        player.connection.send(new ClientboundLevelEventPacket(1032, BlockPos.ZERO, 0, false));
        feedback(pending.source,departure);feedback(pending.target,player.position());
    }

    private static BlockPos linkedLanding(ServerLevel level, BlockPos album, ServerPlayer player) {
        var state = level.getBlockState(album);
        if (!state.is(ModBlocks.OLD_ALBUM.get())) return null;
        var direction = state.getValue(OldAlbumBlock.FACING);
        if (!AlbumPortalBlock.isOpen(level, album) && !AlbumPortalBlock.buildFrame(level, album, direction)) return null;
        for (var side : List.of(direction, direction.getOpposite())) {
            var feet = album.relative(side, 2);
            if (isSafeLanding(level, feet, player)) return feet;
        }
        // Legacy entrances and gates on sloped land may have room to one side or one block higher.
        return findSafeLanding(level, album.relative(direction, 2), player).orElse(null);
    }

    private static BlockPos buildDestination(ServerLevel level, BlockPos origin, Direction direction,
                                             ServerPlayer player, AlbumPortalLinks links) {
        int min = level.getMinBuildHeight() + 1;
        int max = level.getMaxBuildHeight() - AlbumPortalBlock.FRAME_HEIGHT;
        int preferred = Math.clamp(origin.getY(), min, max);
        for (int radius = 0; radius <= SEARCH_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                for (int y : new int[]{preferred, surface, preferred + 1, preferred - 1, preferred + 2, preferred - 2}) {
                    if (y < min || y > max) continue;
                    var base = new BlockPos(x, y, z);
                    if (tryBuild(level, base, direction, player, links, false)) return base;
                }
            }
        }
        for (int offset = 0; offset <= max - min; offset++) {
            for (int y : new int[]{preferred + offset, preferred - offset}) {
                if (y < min || y > max) continue;
                var base = new BlockPos(origin.getX(), y, origin.getZ());
                if (tryBuild(level, base, direction, player, links, true)) return base;
            }
        }
        return null;
    }

    private static boolean tryBuild(ServerLevel level, BlockPos base, Direction facing, ServerPlayer player,
                                    AlbumPortalLinks links, boolean platform) {
        if (!level.isEmptyBlock(base) || links.peer(new Endpoint(level.dimension(), base)) != null) return false;
        var approach = base.relative(facing);
        var feet = base.relative(facing, 2);
        if (!level.isEmptyBlock(approach) || !level.isEmptyBlock(approach.above())) return false;
        if (platform) {
            if (!safeBody(level, feet, player)) return false;
        } else if (!isSafeLanding(level, feet, player) || !stableFloor(level, base.below())
                || !stableFloor(level, approach.below()) || hazard(level.getBlockState(approach.below()))) return false;
        if (!AlbumPortalBlock.canBuildFrame(level, base, facing)) return false;

        var supports = new ArrayList<BlockPos>();
        if (platform) {
            for (int depth = 0; depth <= 2; depth++) for (int width = -1; width <= 1; width++) {
                var pos = base.below().relative(facing, depth).relative(facing.getClockWise(), width);
                if (!AlbumPortalBlock.canUsePosition(level, pos)) return false;
                    if (level.isEmptyBlock(pos)) supports.add(pos);
                else if (!stableFloor(level, pos) || hazard(level.getBlockState(pos))) return false;
            }
        }
        level.setBlockAndUpdate(base, ModBlocks.OLD_ALBUM.get().defaultBlockState().setValue(OldAlbumBlock.FACING, facing));
        if (!AlbumPortalBlock.buildFrame(level, base, facing)) {
            level.removeBlock(base, false);
            return false;
        }
        for (var support : supports) level.setBlockAndUpdate(support, AlbumPortalBlock.frameBlock(level).defaultBlockState());
        return true;
    }
    private static void travelFailed(ServerPlayer player,String reason){
        player.getCooldowns().addCooldown(ModItems.OLD_PHOTOGRAPH.get(),COOLDOWN_TICKS);
        message(player,reason);
    }
    public static Optional<BlockPos> findSafeLanding(ServerLevel level,BlockPos origin,ServerPlayer player){
        int min=level.getMinBuildHeight()+1,max=level.getMaxBuildHeight()-2;
        int preferred=Math.max(min,Math.min(max,origin.getY()));
        for(int radius=0;radius<=SEARCH_RADIUS;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=radius)continue;
            int x=origin.getX()+dx,z=origin.getZ()+dz;
            var chunk=level.getChunkSource().getChunkNow(x>>4,z>>4);if(chunk==null)continue;
            for(int dy=0;dy<=32;dy++)for(int sign:dy==0?new int[]{1}:new int[]{1,-1}){
                int y=preferred+dy*sign;if(y<min||y>max)continue;
                var p=new BlockPos(x,y,z);if(isSafeLanding(level,p,player))return Optional.of(p);
            }
            int surface=chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x&15,z&15)+1;
            var p=new BlockPos(x,surface,z);if(surface>=min&&surface<=max&&isSafeLanding(level,p,player))return Optional.of(p);
        }
        return Optional.empty();
    }
    public static boolean isSafeLanding(ServerLevel level,BlockPos feet,ServerPlayer player){
        return stableFloor(level, feet.below()) && safeBody(level, feet, player);
    }

    private static boolean stableFloor(ServerLevel level, BlockPos floor) {
        if (!AlbumPortalBlock.canUsePosition(level, floor)) return false;
        var below = level.getBlockState(floor);
        return below.getFluidState().isEmpty() && below.isFaceSturdy(level, floor, Direction.UP);
    }

    private static boolean safeBody(ServerLevel level, BlockPos feet, ServerPlayer player) {
        if(feet.getY()<=level.getMinBuildHeight()||feet.getY()+2>level.getMaxBuildHeight())return false;
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
            var p=feet.offset(dx,0,dz);
            if(level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)==null||!level.getWorldBorder().isWithinBounds(p))return false;
        }
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)for(int dy=-1;dy<=1;dy++)
            if(hazard(level.getBlockState(feet.offset(dx,dy,dz))))return false;
        var bounds=player.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(feet));
        for(var p:BlockPos.betweenClosed(BlockPos.containing(bounds.minX,bounds.minY,bounds.minZ),BlockPos.containing(bounds.maxX,bounds.maxY,bounds.maxZ)))
            if(!level.getFluidState(p).isEmpty())return false;
        return level.noCollision(player,bounds);
    }
    private static boolean hazard(BlockState state){
        var block=state.getBlock();return !state.getFluidState().isEmpty()||state.is(BlockTags.FIRE)||block instanceof CactusBlock||block instanceof CampfireBlock
                ||block instanceof SweetBerryBushBlock||block instanceof WitherRoseBlock||block instanceof PowderSnowBlock||block instanceof MagmaBlock
                ||state.is(Blocks.POINTED_DRIPSTONE)||state.is(Blocks.NETHER_PORTAL)||state.is(Blocks.END_PORTAL)
                ||state.is(ModBlocks.ALBUM_PORTAL.get());
    }
    private static void feedback(ServerLevel level,Vec3 p){
        level.playSound(null,p.x,p.y+1,p.z,SoundEvents.PORTAL_TRIGGER,SoundSource.PLAYERS,.45F,.85F);
        level.sendParticles(ModParticles.ALBUM_PORTAL.get(),p.x,p.y+1,p.z,48,.45,.9,.45,.2);
    }
}
