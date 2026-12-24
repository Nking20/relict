package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.block.AlbumGate;
import com.foam.relict.block.AlbumPortalBlock;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Bounded preloading of candidate gates, with durable one-to-one links and a separate arrival latch. */
@EventBusSubscriber(modid=RelictMod.MODID)
public final class OldWorldTeleporter {
    public static final int SEARCH_RADIUS=8, LINK_RADIUS=64, COOLDOWN_TICKS=20, LOAD_TIMEOUT_TICKS=100, PORTAL_WAIT_TICKS=80;
    private static final int GATE_MARGIN=AlbumGate.MAX_WIDTH+2;
    private static final int OLD_NATURAL_ATTEMPTS=4;
    // No player may be loading the destination dimension for a genuinely new old-world entrance.
    private static final int OLD_DISCOVERY_TICKS=600, OLD_CANDIDATE_LOAD_TICKS=300;
    private static final int OLD_SITE_TIMEOUT_TICKS=(OLD_NATURAL_ATTEMPTS+2)*OLD_CANDIDATE_LOAD_TICKS;
    private static final TicketType<UUID> TICKET=TicketType.create("relict_photo",UUID::compareTo,
            OLD_DISCOVERY_TICKS+PORTAL_WAIT_TICKS+20);
    private static final Map<UUID,Pending> PENDING=new HashMap<>();
    private static final String ARRIVAL="RelictAlbumArrival";

    private static final class Pending {
        final ServerLevel source;
        final Endpoint entrance;
        int deadline;
        int siteDeadline;
        final Set<Endpoint> rejected=new HashSet<>();
        int ticks;
        ServerLevel target;
        Endpoint candidate; // null means searching for a new safe site
        BlockPos center;
        boolean platform;
        List<OldSite> oldSites;
        int nextOldSite;
        List<ChunkPos> chunks=List.of();

        Pending(ServerLevel source,Endpoint entrance,int deadline) {
            this.source=source;
            this.entrance=entrance;
            this.deadline=deadline;
        }
    }

    private record OldSite(BlockPos center, boolean platform) {}

    private OldWorldTeleporter(){}

    private static void message(ServerPlayer player,String key) {
        player.displayClientMessage(Component.translatable("message.relict.travel."+key),true);
    }

    public static void prepare(ServerPlayer player,BlockPos album) {
        var gate=AlbumGate.openAt(player.serverLevel(),album);
        if(gate!=null)links(player).remember(new Endpoint(player.level().dimension(),gate.base()));
    }

    public static void teleport(ServerPlayer player,BlockPos albumPos) {
        if(player.getPersistentData().contains(ARRIVAL)||!eligible(player)
                ||player.getCooldowns().isOnCooldown(ModItems.OLD_PHOTOGRAPH.get()))return;
        var source=player.serverLevel();
        var gate=AlbumGate.openAt(source,albumPos);
        if(gate==null||!gate.touches(player.getBoundingBox()))return;
        var entrance=new Endpoint(source.dimension(),gate.base());
        var id=player.getUUID();
        var old=PENDING.get(id);
        if(old!=null&&old.entrance.equals(entrance))return;
        cancel(id);
        links(player).remember(entrance);
        var pending=new Pending(source,entrance,player.server.getTickCount()+LOAD_TIMEOUT_TICKS+PORTAL_WAIT_TICKS);
        PENDING.put(id,pending);
        select(player,pending);
    }

    private static boolean eligible(ServerPlayer player) {
        return player.isAlive()&&!player.isSleeping()&&!player.isSpectator()&&player.canUsePortal(false);
    }

    private static AlbumPortalLinks links(ServerPlayer player) {
        return AlbumPortalLinks.get(player.server);
    }

    private static ResourceKey<Level> destination(ServerLevel source) {
        return source.dimension().equals(OldWorldKeys.OLD_WORLD)?Level.OVERWORLD:OldWorldKeys.OLD_WORLD;
    }

    private static void select(ServerPlayer player,Pending pending) {
        var index=links(player);
        var exact=index.peer(pending.entrance);
        if(exact!=null&&!pending.rejected.contains(exact)) {
            var target=player.server.getLevel(exact.dimension());
            if(target!=null) {
                load(player,pending,target,exact,exact.album(),GATE_MARGIN);
                return;
            }
            index.unlink(pending.entrance);
        }
        var target=player.server.getLevel(destination(pending.source));
        if(target==null) {
            failure(player,"missing");
            return;
        }
        for(var candidate:index.nearby(target.dimension(),pending.entrance.album(),LINK_RADIUS)) {
            if(pending.rejected.contains(candidate)||occupied(player,index,candidate,pending.entrance))continue;
            load(player,pending,target,candidate,candidate.album(),GATE_MARGIN);
            return;
        }
        // Load the corresponding area first so legacy frames missed by the index are still discovered.
        pending.oldSites=null;
        pending.nextOldSite=0;
        pending.platform=false;
        if (target.dimension().equals(OldWorldKeys.OLD_WORLD)) {
            pending.deadline=player.server.getTickCount()+OLD_DISCOVERY_TICKS+PORTAL_WAIT_TICKS;
        }
        load(player,pending,target,null,pending.entrance.album(),SEARCH_RADIUS+GATE_MARGIN);
    }

    private static boolean occupied(ServerPlayer player,AlbumPortalLinks index,Endpoint candidate,Endpoint ours) {
        var other=index.peer(candidate);
        if(other==null||other.equals(ours))return false;
        var theirLevel=player.server.getLevel(other.dimension());
        // An unexamined endpoint is never stolen. When its whole required horizontal area is
        // available, an invalid endpoint can be unlinked rather than reserving an orphan forever.
        if(theirLevel!=null&&hasArea(theirLevel,other.album(),GATE_MARGIN)
                &&AlbumGate.openAt(theirLevel,other.album())==null) {
            index.forget(other);
            return false;
        }
        return true;
    }

    private static boolean hasArea(ServerLevel level,BlockPos center,int margin) {
        for(int x=(center.getX()-margin)>>4;x<=(center.getX()+margin)>>4;x++)
            for(int z=(center.getZ()-margin)>>4;z<=(center.getZ()+margin)>>4;z++)
                if(level.getChunkSource().getChunkNow(x,z)==null)return false;
        return true;
    }

    private static void load(ServerPlayer player,Pending pending,ServerLevel level,Endpoint candidate,BlockPos center,int margin) {
        var id=player.getUUID();
        unload(id,pending);
        pending.target=level;
        pending.candidate=candidate;
        pending.center=center.immutable();
        int siteBudget=LOAD_TIMEOUT_TICKS;
        if(candidate==null&&level.dimension().equals(OldWorldKeys.OLD_WORLD))
            siteBudget=pending.oldSites==null?OLD_DISCOVERY_TICKS:OLD_CANDIDATE_LOAD_TICKS;
        pending.siteDeadline=player.server.getTickCount()+siteBudget;
        var chunks=new ArrayList<ChunkPos>();
        for(int x=(center.getX()-margin)>>4;x<=(center.getX()+margin)>>4;x++) {
            for(int z=(center.getZ()-margin)>>4;z<=(center.getZ()+margin)>>4;z++) {
                var chunk=new ChunkPos(x,z);
                chunks.add(chunk);
                level.getChunkSource().addRegionTicket(TICKET,chunk,0,id);
            }
        }
        pending.chunks=chunks;
    }

    private static boolean nextOldSite(ServerPlayer player,Pending pending) {
        if(pending.nextOldSite>=pending.oldSites.size())return false;
        var site=pending.oldSites.get(pending.nextOldSite++);
        pending.platform=site.platform();
        load(player,pending,pending.target,null,site.center(),SEARCH_RADIUS+GATE_MARGIN);
        return true;
    }

    private static boolean startOldSites(ServerPlayer player,Pending pending) {
        var origin=pending.entrance.album();
        var border=pending.target.getWorldBorder();
        var sites=new ArrayList<OldSite>();
        for(var candidate:OldWorldLandings.plan(pending.target,origin).stream().limit(OLD_NATURAL_ATTEMPTS).toList())
            sites.add(new OldSite(candidate.center(),false));
        // Only after the ranked natural sites have proved unusable do we permit a small, dry,
        // unobstructed platform above the existing surface. Placement may still fail at a tiny border.
        var backups=new LinkedHashSet<BlockPos>();
        if(!sites.isEmpty())backups.add(sites.getFirst().center().atY(origin.getY()));
        backups.add(OldWorldLandings.clamp(border,origin));
        for(var center:backups)sites.add(new OldSite(center,true));
        pending.oldSites=sites;
        pending.nextOldSite=0;
        pending.deadline=player.server.getTickCount()+OLD_SITE_TIMEOUT_TICKS;
        return nextOldSite(player,pending);
    }

    private static void unload(UUID id,Pending pending) {
        for(var chunk:pending.chunks)pending.target.getChunkSource().removeRegionTicket(TICKET,chunk,0,id);
        pending.chunks=List.of();
    }
    private static void cancel(UUID id) {
        var pending=PENDING.remove(id);
        if(pending!=null)unload(id,pending);
    }
    private static void forgetPlayer(UUID id) {
        cancel(id);
    }

    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if(!(event.getEntity() instanceof ServerPlayer player))return;
        var id=player.getUUID();
        var persistent=player.getPersistentData();
        if(persistent.contains(ARRIVAL)){
            var arrived=persistent.getCompound(ARRIVAL);
            if(!arrived.getString("Dimension").equals(player.level().dimension().location().toString())
                    ||!AlbumPortalBlock.touches(player.serverLevel(),BlockPos.of(arrived.getLong("Album")),player.getBoundingBox()))persistent.remove(ARRIVAL);
        }
        advance(player);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){forgetPlayer(e.getEntity().getUUID());}
    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone e){forgetPlayer(e.getOriginal().getUUID());e.getEntity().getPersistentData().remove(ARRIVAL);}
    @SubscribeEvent public static void stop(ServerStoppedEvent event){PENDING.clear();}

    @SubscribeEvent public static void migrateLegacyChunk(ChunkEvent.Load event) {
        if(!(event.getLevel() instanceof ServerLevel world)||!(event.getChunk() instanceof LevelChunk chunk))return;
        // Legacy frames predate the index. Inspect only sections containing a legacy lower portal;
        // no extra world chunks are generated or scanned when the user enters a gate.
        var origin=chunk.getPos();
        var sections=chunk.getSections();
        for(int i=0;i<sections.length;i++) {
            var part=sections[i];
            if(!part.maybeHas(OldWorldTeleporter::legacyLower))continue;
            int baseY=chunk.getSectionYFromSectionIndex(i)<<4;
            for(int y=0;y<16;y++)for(int x=0;x<16;x++)for(int z=0;z<16;z++) {
                if(!legacyLower(part.getBlockState(x,y,z)))continue;
                var base=new BlockPos(origin.getBlockX(x),baseY+y-1,origin.getBlockZ(z));
                world.getServer().execute(()->AlbumPortalLinks.get(world.getServer()).remember(new Endpoint(world.dimension(),base)));
            }
        }
    }

    private static boolean legacyLower(BlockState state) {
        return state.is(ModBlocks.ALBUM_PORTAL.get())&&!state.getValue(AlbumPortalBlock.FRAMED)
                &&state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)==DoubleBlockHalf.LOWER;
    }

    private static void advance(ServerPlayer player) {
        var id=player.getUUID();
        var pending=PENDING.get(id);
        if(pending==null)return;
        if(!eligible(player)||player.serverLevel()!=pending.source||!pending.source.hasChunkAt(pending.entrance.album())) {
            cancel(id); return;
        }
        var sourceGate=AlbumGate.openAt(pending.source,pending.entrance.album());
        if(sourceGate==null||!sourceGate.touches(player.getBoundingBox())) {cancel(id);return;}
        if(player.server.getTickCount()>=pending.deadline){failure(player,"timeout");return;}
        if(++pending.ticks<PORTAL_WAIT_TICKS)return;
        var index=links(player);
        var exact=index.peer(pending.entrance);
        if(exact!=null&&!exact.equals(pending.candidate)&&!pending.rejected.contains(exact)){
            select(player,pending);return;
        }
        if(pending.target==null){failure(player,"missing");return;}
        for(var chunk:pending.chunks)if(pending.target.getChunkSource().getChunkNow(chunk.x,chunk.z)==null){
            if(pending.candidate==null&&pending.target.dimension().equals(OldWorldKeys.OLD_WORLD)
                    &&player.server.getTickCount()>=pending.siteDeadline) {
                if(pending.oldSites==null) {
                    // Even if the cold corresponding area cannot finish loading, use the legacy gates
                    // that did become known before proceeding to a distinct predicted land site.
                    for(var discovered:index.nearby(pending.target.dimension(),pending.entrance.album(),LINK_RADIUS)) {
                        if(pending.rejected.contains(discovered)||occupied(player,index,discovered,pending.entrance))continue;
                        load(player,pending,pending.target,discovered,discovered.album(),GATE_MARGIN);
                        return;
                    }
                    if(!startOldSites(player,pending))failure(player,"unsafe");
                } else if(!nextOldSite(player,pending))failure(player,"timeout");
            }
            return;
        }

        AlbumGate targetGate=null;
        if(pending.candidate!=null) {
            targetGate=AlbumGate.openAt(pending.target,pending.candidate.album());
            if(targetGate==null) {
                index.forget(pending.candidate);
                pending.rejected.add(pending.candidate);
                select(player,pending);return;
            }
            var canonical=new Endpoint(pending.target.dimension(),targetGate.base());
            if(occupied(player,index,canonical,pending.entrance)) {
                pending.rejected.add(pending.candidate);
                select(player,pending);return;
            }
        } else {
            // Loading the local site can discover legacy doors from an old save. Give them priority, too.
            for(var discovered:index.nearby(pending.target.dimension(),pending.entrance.album(),LINK_RADIUS)) {
                if(pending.rejected.contains(discovered)||occupied(player,index,discovered,pending.entrance))continue;
                load(player,pending,pending.target,discovered,discovered.album(),GATE_MARGIN);
                return;
            }
            if(pending.target.dimension().equals(OldWorldKeys.OLD_WORLD)){
                if(pending.oldSites==null){
                    if(!startOldSites(player,pending))failure(player,"unsafe");
                    return;
                }
                // A site far from the source coordinates may have its own unpaired existing gate.
                for(var discovered:index.nearby(pending.target.dimension(),pending.center,SEARCH_RADIUS+GATE_MARGIN)){
                    if(pending.rejected.contains(discovered)||occupied(player,index,discovered,pending.entrance))continue;
                    load(player,pending,pending.target,discovered,discovered.album(),GATE_MARGIN);
                    return;
                }
                targetGate=buildOldDestination(pending.target,pending.center,sourceGate,player,pending.platform);
                if(targetGate==null&&nextOldSite(player,pending))return;
            }else{
                if(!canCross(player,pending.target,pending.entrance.album().getCenter())) {
                    failure(player,"boundary");return;
                }
                targetGate=buildDestination(pending.target,pending.entrance.album(),sourceGate,player);
            }
        }
        if(targetGate==null){failure(player,"unsafe");return;}
        Vec3 at=landing(pending.target,targetGate,player,sourceGate.relativeWidth(player.position()));
        if(at==null) {
            if(pending.candidate!=null&&exact==null){
                pending.rejected.add(pending.candidate);
                select(player,pending);return;
            }
            failure(player,"unsafe");return;
        }
        var departure=player.position();
        if(!canCross(player,pending.target,at)){failure(player,"boundary");return;}
        var exit=new Endpoint(pending.target.dimension(),targetGate.base());
        if(!index.linkIfFree(pending.entrance,exit)){failure(player,"unsafe");return;}

        float turn=targetGate.facing().toYRot()-sourceGate.facing().toYRot();
        var motion=player.getDeltaMovement().yRot(-turn*Mth.DEG_TO_RAD);
        player.stopRiding();
        boolean moved=player.teleportTo(pending.target,at.x,at.y,at.z,Set.of(),player.getYRot()+turn,player.getXRot());
        cancel(id);
        if(!moved){failure(player,"unsafe");return;}
        var arrival=new net.minecraft.nbt.CompoundTag();
        arrival.putString("Dimension",exit.dimension().location().toString());
        arrival.putLong("Album",exit.album().asLong());
        player.getPersistentData().put(ARRIVAL,arrival);
        player.fallDistance=0;
        player.setDeltaMovement(motion.multiply(.55,0,.55));
        player.getCooldowns().addCooldown(ModItems.OLD_PHOTOGRAPH.get(),COOLDOWN_TICKS);
        player.connection.send(new ClientboundLevelEventPacket(1032,BlockPos.ZERO,0,false));
        feedback(pending.source,departure);
        feedback(pending.target,player.position());
        recordMapGate(player,pending.source,sourceGate.base());
        recordMapGate(player,pending.target,targetGate.base());
    }

    private static boolean canCross(ServerPlayer player,ServerLevel target,Vec3 at) {
        return EternalNight.allowsPortalTravel(player.serverLevel(),player.position(),target,at);
    }

    private static void recordMapGate(ServerPlayer player,ServerLevel level,BlockPos base) {
        OldWorldMap.markGate(player,level,base);
    }

    private static Vec3 landing(ServerLevel target,AlbumGate gate,ServerPlayer player,double across) {
        double margin=player.getBbWidth()*.5;
        if(margin*2>=gate.width())return null;
        double fraction=Mth.clamp(across,margin/gate.width(),1-margin/gate.width());
        var at=gate.interior(fraction);
        if(clearSpace(target,at,player,true))return at;
        for(int i=0;i<gate.width();i++){
            at=gate.interior((i+.5)/gate.width());
            if(clearSpace(target,at,player,true))return at;
        }
        return null;
    }

    private static AlbumGate buildDestination(ServerLevel level,BlockPos origin,AlbumGate enter,ServerPlayer player) {
        int min=level.getMinBuildHeight()+1, max=level.getMaxBuildHeight()-AlbumPortalBlock.FRAME_HEIGHT;
        int preferred=Math.clamp(origin.getY(),min,max);
        for(int radius=0;radius<=SEARCH_RADIUS;radius++) {
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=radius)continue;
                int x=origin.getX()+dx,z=origin.getZ()+dz;
                int surface=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
                for(int y:new int[]{preferred,surface,preferred+1,preferred-1,preferred+2,preferred-2}){
                    if(y<min||y>max)continue;
                    var gate=new AlbumGate(new BlockPos(x,y,z),enter.facing(),enter.width(),true);
                    if(tryBuild(level,gate,player,false))return gate;
                }
            }
        }
        for(int offset=0;offset<=max-min;offset++) {
            for(int y:new int[]{preferred+offset,preferred-offset}) {
                if(y<min||y>max)continue;
                var gate=new AlbumGate(origin.atY(y),enter.facing(),enter.width(),true);
                if(tryBuild(level,gate,player,true))return gate;
            }
        }
        return null;
    }

    private static AlbumGate buildOldDestination(ServerLevel level,BlockPos center,AlbumGate enter,
                                                 ServerPlayer player,boolean platform) {
        int min=level.getMinBuildHeight()+1,max=level.getMaxBuildHeight()-AlbumPortalBlock.FRAME_HEIGHT;
        for(int radius=0;radius<=SEARCH_RADIUS;radius++){
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=radius)continue;
                var spot=center.offset(dx,0,dz);
                if(!OldWorldLandings.fits(level.getWorldBorder(),spot,.31))continue;
                int y=level.getHeight(platform?Heightmap.Types.WORLD_SURFACE:Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        spot.getX(),spot.getZ());
                if(platform){
                    // Place the support above the highest surface in the complete exit pad, never IN the water.
                    var side=enter.facing().getClockWise();
                    for(int i=-1;i<=enter.width();i++)for(int step=0;step<=2;step++){
                        var column=spot.relative(side,i).relative(enter.facing(),step);
                        y=Math.max(y,level.getHeight(Heightmap.Types.WORLD_SURFACE,column.getX(),column.getZ()));
                    }
                    y++;
                }
                if(y<min||y>max)continue;
                var base=spot.atY(y);
                if(!level.canSeeSky(base)||EternalNight.inside(level,base.getBottomCenter()))continue;
                if(!platform&&!OldWorldLandings.exteriorLanding(level,base,player))continue;
                var gate=new AlbumGate(base,enter.facing(),enter.width(),true);
                if(tryBuild(level,gate,player,platform))return gate;
            }
        }
        return null;
    }

    private static boolean tryBuild(ServerLevel level,AlbumGate gate,ServerPlayer player,boolean platform) {
        if(player.getDimensions(Pose.STANDING).width()>=gate.width()||!canCross(player,level,gate.interior(.5)))return false;
        var supports=new LinkedHashMap<BlockPos,BlockState>();
        var stone=(level.dimension().equals(OldWorldKeys.OLD_WORLD)?ModBlocks.COBBLESTONE.get():Blocks.COBBLESTONE).defaultBlockState();
        for(int width=-1;width<=gate.width();width++) {
            for(int step=0;step<=2;step++){
                var floor=gate.column(width).below().relative(gate.facing(),step);
                if(stableFloor(level,floor)&&(!level.dimension().equals(OldWorldKeys.OLD_WORLD)
                        ||!treeSurface(level.getBlockState(floor))))continue;
                if(!platform||!AlbumGate.replaceable(level,floor))return false;
                supports.put(floor,stone);
            }
        }
        for(int width=0;width<gate.width();width++) {
            var at=gate.column(width).above().relative(gate.facing());
            var body=player.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(at));
            for(var pos:BlockPos.betweenClosed(BlockPos.containing(body.minX,body.minY,body.minZ),
                    BlockPos.containing(body.maxX-1e-7,body.maxY-1e-7,body.maxZ-1e-7))) {
                var state=level.getBlockState(pos);
                if(!AlbumPortalBlock.canUsePosition(level,pos)||hazard(state)||(!state.isAir()&&!state.canBeReplaced()))return false;
            }
        }
        return gate.build(level,true,supports);
    }

    private static void failure(ServerPlayer player,String reason) {
        cancel(player.getUUID());
        player.getCooldowns().addCooldown(ModItems.OLD_PHOTOGRAPH.get(),COOLDOWN_TICKS);
        message(player,reason);
    }

    public static Optional<BlockPos> findSafeLanding(ServerLevel level,BlockPos origin,ServerPlayer player) {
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
        if(!stableFloor(level,feet.below())||treeSurface(level.getBlockState(feet.below())))return false;
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)for(int dy=-1;dy<=1;dy++) {
            var at=feet.offset(dx,dy,dz);
            // Require the full safety halo only where a standing centre actually fits.
            // The player's real AABB below still cannot intersect water, block shapes or the border.
            if(!OldWorldLandings.fits(level.getWorldBorder(),at,.31))continue;
            if(!AlbumPortalBlock.canUsePosition(level,at)||hazard(level.getBlockState(at)))return false;
        }
        return clearSpace(level,Vec3.atBottomCenterOf(feet),player,false);
    }

    private static boolean stableFloor(ServerLevel level,BlockPos floor) {
        return AlbumPortalBlock.canUsePosition(level,floor)&&!hazard(level.getBlockState(floor))
                &&level.getBlockState(floor).isFaceSturdy(level,floor,Direction.UP);
    }

    private static boolean clearSpace(ServerLevel level,Vec3 at,ServerPlayer player,boolean ownPortalAllowed) {
        var body=player.getDimensions(Pose.STANDING).makeBoundingBox(at);
        var border=level.getWorldBorder();
        if(body.minX<border.getMinX()||body.maxX>border.getMaxX()
                ||body.minZ<border.getMinZ()||body.maxZ>border.getMaxZ())return false;
        for(var pos:BlockPos.betweenClosed(BlockPos.containing(body.minX,body.minY,body.minZ),
                BlockPos.containing(body.maxX-1e-7,body.maxY-1e-7,body.maxZ-1e-7))) {
            if(!AlbumPortalBlock.canUsePosition(level,pos))return false;
            var state=level.getBlockState(pos);
            if(hazard(state)&&!(ownPortalAllowed&&state.is(ModBlocks.ALBUM_PORTAL.get())))return false;
        }
        // Another player waiting on the same safe landing should not move the shared spawn.
        return !level.getBlockCollisions(player,body).iterator().hasNext();
    }

    private static boolean treeSurface(BlockState state) {
        return state.is(BlockTags.LEAVES)||state.is(BlockTags.LOGS);
    }

    private static boolean hazard(BlockState state) {
        var block=state.getBlock();return !state.getFluidState().isEmpty()||state.is(BlockTags.FIRE)||block instanceof CactusBlock||block instanceof CampfireBlock
                ||block instanceof SweetBerryBushBlock||block instanceof WitherRoseBlock||block instanceof PowderSnowBlock||block instanceof MagmaBlock
                ||state.is(Blocks.POINTED_DRIPSTONE)||state.is(Blocks.NETHER_PORTAL)||state.is(Blocks.END_PORTAL)||state.is(ModBlocks.ALBUM_PORTAL.get());
    }

    private static void feedback(ServerLevel level,Vec3 p) {
        level.playSound(null,p.x,p.y+1,p.z,SoundEvents.PORTAL_TRIGGER,SoundSource.PLAYERS,.45F,.85F);
        level.sendParticles(ModParticles.ALBUM_PORTAL.get(),p.x,p.y+1,p.z,48,.45,.9,.45,.2);
    }
}
