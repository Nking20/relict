package com.foam.relict.qa;

import com.foam.relict.RelictMod;
import com.foam.relict.block.AlbumPortalBlock;
import com.foam.relict.block.AlbumGate;
import com.foam.relict.block.OldAlbumBlock;
import com.foam.relict.historical.*;
import com.foam.relict.registry.*;
import com.foam.relict.world.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("relict_survival_test") @PrefixGameTestTemplate(false)
@EventBusSubscriber(modid=RelictMod.MODID)
public final class IcePhotoGameTest {
    private static boolean recording;
    private static final List<SoundEvent> SOUNDS=new ArrayList<>();
    @SubscribeEvent public static void sound(PlayLevelSoundEvent e){if(recording&&e.getSound()!=null)SOUNDS.add(e.getSound().value());}
    private static ServerPlayer player(GameTestHelper t,BlockPos at){
        var cookie=CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(),"photo-qa"),false);
        var p=new ServerPlayer(t.getLevel().getServer(),t.getLevel(),cookie.gameProfile(),cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);new io.netty.channel.embedded.EmbeddedChannel(connection);
        t.getLevel().getServer().getPlayerList().placeNewPlayer(connection,p,cookie);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        try{var protection=ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");protection.setAccessible(true);protection.setInt(p,0);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        p.teleportTo(t.getLevel(),at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),0,0);return p;
    }
    private static void preload(ServerLevel level,BlockPos p){
        int margin = OldWorldTeleporter.SEARCH_RADIUS + AlbumGate.MAX_WIDTH + 2;
        for(int x=(p.getX()-margin)>>4;x<=((p.getX()+margin)>>4);x++)
            for(int z=(p.getZ()-margin)>>4;z<=((p.getZ()+margin)>>4);z++)level.getChunk(x,z);
    }
    private static void platform(ServerLevel level,BlockPos p){
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            level.setBlock(p.offset(x,-1,z),Blocks.STONE.defaultBlockState(),3);
            for(int y=0;y<5;y++)level.setBlock(p.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
    }
    private static SoundEvent soundMethod(Object entity,Class<?> declaring,String method,Class<?>[] types,Object...args)throws Exception{
        var m=declaring.getDeclaredMethod(method,types);m.setAccessible(true);return (SoundEvent)m.invoke(entity,args);
    }
    @GameTest(batch="ice_photo",templateNamespace="minecraft",template="igloo/top",timeoutTicks=120)
    public static void iceAttackAndSounds(GameTestHelper t)throws Exception{
        var level=t.getLevel();var at=t.absolutePos(new BlockPos(3,170,3));preload(level,at);platform(level,at);
        var player=player(t,at);player.invulnerableTime=0;
        var ice=HistoricalContent.ICEOLOGER.get().create(level);ice.moveTo(at.getX()+8,at.getY(),at.getZ(),0,0);ice.setNoAi(true);level.addFreshEntity(ice);
        t.assertTrue(soundMethod(ice,Iceologer.class,"getAmbientSound",new Class<?>[]{})==IceologerSounds.AMBIENT.get(),"Custom ambient event");
        t.assertTrue(soundMethod(ice,Iceologer.class,"getHurtSound",new Class<?>[]{net.minecraft.world.damagesource.DamageSource.class},ice.damageSources().generic())==IceologerSounds.HURT.get(),"Custom hurt event");
        t.assertTrue(soundMethod(ice,Iceologer.class,"getDeathSound",new Class<?>[]{})==IceologerSounds.DEATH.get()&&ice.getCelebrateSound()==IceologerSounds.CELEBRATE.get(),"Custom death and celebration events");
        var evoker=EntityType.EVOKER.create(level);var vindicator=EntityType.VINDICATOR.create(level);
        t.assertTrue(soundMethod(evoker,Evoker.class,"getAmbientSound",new Class<?>[]{})==SoundEvents.EVOKER_AMBIENT&&soundMethod(vindicator,Vindicator.class,"getAmbientSound",new Class<?>[]{})==SoundEvents.VINDICATOR_AMBIENT,"Native illager events unchanged");
        var cooldown=Iceologer.class.getDeclaredField("cooldown");cooldown.setAccessible(true);cooldown.setInt(ice,0);ice.setTarget(player);
        var step=Iceologer.class.getDeclaredMethod("customServerAiStep");step.setAccessible(true);
        SOUNDS.clear();recording=true;
        try{
            step.invoke(ice);t.assertTrue(ice.getArmPose()==AbstractIllager.IllagerArmPose.SPELLCASTING,"Windup is synchronized spellcasting pose");
            for(int i=0;i<30;i++)step.invoke(ice);
            t.assertTrue(SOUNDS.contains(IceologerSounds.PREPARE_ATTACK.get())&&SOUNDS.contains(IceologerSounds.CAST_SPELL.get()),"Real windup and cast play independent sound events");
            t.assertTrue(SOUNDS.stream().noneMatch(s->s.getLocation().getPath().startsWith("entity.vindicator.")),"Attack plays no Vindicator events");
            t.assertTrue(player.getHealth()<20&&player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"Original delayed falling-ice damage and slowness still work");
            t.assertTrue(ice.getArmPose()==AbstractIllager.IllagerArmPose.CROSSED,"Spell pose resets after impact");
        }finally{recording=false;ice.discard();level.getServer().getPlayerList().remove(player);}
        t.succeed();
    }
    @GameTest(batch="ice_photo",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void landingAndAlbum(GameTestHelper t){
        var level=t.getLevel();var at=t.absolutePos(new BlockPos(3,170,3));preload(level,at);platform(level,at);var player=player(t,at);
        try{
            t.assertTrue(OldWorldTeleporter.isSafeLanding(level,at,player),"Solid platform with body clearance is safe");
            t.assertTrue(OldWorldTeleporter.findSafeLanding(level,at,player).orElseThrow().equals(at),"Search and actual landing have identical centred X/Z");
            for(var hazard:List.of(Blocks.CACTUS,Blocks.LAVA,Blocks.FIRE,Blocks.MAGMA_BLOCK,Blocks.POWDER_SNOW,Blocks.CAMPFIRE,Blocks.SWEET_BERRY_BUSH)){
                level.setBlock(at.east(),hazard.defaultBlockState(),2);t.assertTrue(!OldWorldTeleporter.isSafeLanding(level,at,player),"Reject adjacent hazard "+hazard);level.setBlock(at.east(),Blocks.AIR.defaultBlockState(),2);
            }
            level.setBlock(at.above(),Blocks.STONE.defaultBlockState(),2);t.assertTrue(!OldWorldTeleporter.isSafeLanding(level,at,player),"No head suffocation");level.setBlock(at.above(),Blocks.AIR.defaultBlockState(),2);
            level.setBlock(at,Blocks.WATER.defaultBlockState(),2);t.assertTrue(!OldWorldTeleporter.isSafeLanding(level,at,player),"No fluid landing");level.setBlock(at,Blocks.AIR.defaultBlockState(),2);
            level.setBlock(at.below(),Blocks.AIR.defaultBlockState(),2);t.assertTrue(!OldWorldTeleporter.isSafeLanding(level,at,player),"No unsupported/void landing");level.setBlock(at.below(),Blocks.STONE.defaultBlockState(),2);
            var album=(OldAlbumBlock)ModBlocks.OLD_ALBUM.get();
            for(var facing:Direction.Plane.HORIZONTAL){
                player.setYRot(facing.toYRot());var context=new BlockPlaceContext(player,InteractionHand.MAIN_HAND,new ItemStack(album),new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
                t.assertTrue(album.getStateForPlacement(context).getValue(OldAlbumBlock.FACING)==facing.getOpposite(),"Front faces placing player: "+facing);
                var state=album.defaultBlockState().setValue(OldAlbumBlock.FACING,facing);
                t.assertTrue(state.getCollisionShape(level,at).bounds().equals(new AABB(0,0,0,1,1,1)),"Existing full collision envelope preserved");
                t.assertTrue(state.rotate(Rotation.CLOCKWISE_90).getValue(OldAlbumBlock.FACING)==facing.getClockWise(),"Four facing rotations");
            }
            var old=new CompoundTag();old.putString("Name","relict:old_album");
            t.assertTrue(NbtUtils.readBlockState(net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(),old).getValue(OldAlbumBlock.FACING)==Direction.NORTH,"Old palette without facing loads as north, same block ID");
            for(var id:List.of("old_album","old_photograph","old_photograph_from_fragments"))t.assertTrue(level.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("relict",id)).isPresent(),"Original recipe retained: "+id);
        }finally{level.getServer().getPlayerList().remove(player);}
        t.succeed();
    }
    private static void usePhoto(ServerLevel level, BlockPos album, ServerPlayer player) {
        var stack = player.getMainHandItem();
        level.getBlockState(album).useItemOn(stack, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(album), Direction.NORTH, album, false));
    }
    private static void tickPortal(ServerPlayer player, int ticks) {
        for (int i = 0; i < ticks; i++) OldWorldTeleporter.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
    }
    private static void enterPortal(ServerLevel level, BlockPos portal, ServerPlayer player) {
        level.getBlockState(portal).entityInside(level, portal, player);
        tickPortal(player, OldWorldTeleporter.PORTAL_WAIT_TICKS);
    }

    private static void albums(ServerLevel level,BlockPos base,Direction facing,int width) {
        for(int i=0;i<width;i++)level.setBlockAndUpdate(base.relative(facing.getClockWise(),i),
                ModBlocks.OLD_ALBUM.get().defaultBlockState().setValue(OldAlbumBlock.FACING,facing));
    }
    private static void move(ServerPlayer player,ServerLevel level,Vec3 at) {
        player.teleportTo(level,at.x,at.y,at.z,Set.of(),0,0);
    }

    @GameTest(batch="ice_photo_travel",templateNamespace="relict_phase1_test",template="survival_update",timeoutTicks=200)
    public static void albumGatePairsAndReturns(GameTestHelper t) {
        var source=t.getLevel();
        var target=source.getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var player=player(t,t.absolutePos(new BlockPos(3,170,3)));
        try {
            int caseNumber=0;
            for(int from=1;from<=2;from++)for(int to=1;to<=2;to++){
                var entrance=t.absolutePos(new BlockPos(3+128*caseNumber++,170,3));
                var exit=entrance.offset(4,0,3);
                preload(source,entrance);preload(target,exit);platform(source,entrance);platform(target,exit);
                albums(source,entrance,Direction.NORTH,from);albums(target,exit,Direction.WEST,to);
                var stack=new ItemStack(ModItems.OLD_PHOTOGRAPH.get(),3);
                player.setItemInHand(InteractionHand.MAIN_HAND,stack);
                move(player,source,Vec3.atBottomCenterOf(entrance.north(2)));
                var blocked=entrance.above(2);
                for(var obstruction:List.of(Blocks.OAK_PLANKS,Blocks.WATER,Blocks.CHEST)){
                    source.setBlockAndUpdate(blocked,obstruction.defaultBlockState());
                    usePhoto(source,entrance,player);
                    t.assertTrue(source.isEmptyBlock(entrance.above())&&source.getBlockState(blocked).is(obstruction)
                            &&stack.getCount()==3,"Solid, water or container aborts entire transaction");
                }
                source.removeBlock(blocked,false);
                var plant=Blocks.TALL_GRASS.defaultBlockState();
                var half=net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF;
                source.setBlock(entrance.above(),plant,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
                source.setBlock(entrance.above(2),plant.setValue(half,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
                var glow=HistoricalContent.GLOWING_OBSIDIAN.get();
                source.setBlockAndUpdate(entrance.west().above(2),glow.defaultBlockState());
                usePhoto(source,entrance.east(from-1),player);
                var gate=AlbumGate.openAt(source,entrance);
                t.assertTrue(gate!=null&&gate.width()==from&&gate.base().equals(entrance)&&stack.getCount()==2,"Tall grass replaced atomically; any album consumes exactly one photograph per gate");
                t.assertTrue(source.getBlockState(entrance.west().above(2)).is(glow)&&source.getBlockState(entrance.east(from).above(3)).is(glow),"Frame can reuse the player's glowing obsidian; outside width is N+2");
                usePhoto(source,entrance,player);
                t.assertTrue(stack.getCount()==2,"An active gate does not consume a second photograph");
                t.assertTrue(AlbumPortalBlock.buildFrame(target,exit,Direction.WEST),"Existing nearby gate has its own width and orientation");
                var destinationGate=AlbumGate.openAt(target,exit);
                move(player,target,Vec3.atBottomCenterOf(exit.west(2)));
                OldWorldTeleporter.prepare(player,exit);
                double fraction=.69;
                move(player,source,gate.interior(fraction));tickPortal(player,1);
                player.getCooldowns().removeCooldown(ModItems.OLD_PHOTOGRAPH.get());
                var in=player.blockPosition();
                source.getBlockState(in).entityInside(source,in,player);
                tickPortal(player,OldWorldTeleporter.PORTAL_WAIT_TICKS-1);
                t.assertTrue(player.serverLevel()==source,"The portal waits while confusion builds");
                tickPortal(player,1);
                t.assertTrue(player.serverLevel()==target&&player.position().distanceTo(destinationGate.interior(fraction))<.01
                        &&Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot()+90))<.01,"Arrival is inside the existing, rotated gate, at the same width fraction: "+from+" to "+to);
                player.getCooldowns().removeCooldown(ModItems.OLD_PHOTOGRAPH.get());
                in=player.blockPosition();enterPortal(target,in,player);
                t.assertTrue(player.serverLevel()==target,"Staying inside cannot retrigger even after cooldown");
                move(player,target,Vec3.atBottomCenterOf(exit.west(2)));tickPortal(player,1);
                move(player,target,destinationGate.interior(fraction));
                enterPortal(target,player.blockPosition(),player);
                t.assertTrue(player.serverLevel()==source&&player.position().distanceTo(gate.interior(fraction))<.01&&stack.getCount()==2,
                        "After leaving, the reciprocal link returns into the same gate without spending another photograph");
            }
        } finally { source.getServer().getPlayerList().remove(player); }
        t.succeed();
    }

    @GameTest(batch="ice_photo_travel",templateNamespace="relict_phase1_test",template="survival_update",timeoutTicks=100)
    public static void albumGateBreakAndLegacy(GameTestHelper t) {
        var level=t.getLevel();var base=t.absolutePos(new BlockPos(3,170,3));
        preload(level,base);platform(level,base);
        albums(level,base,Direction.NORTH,4);
        t.assertTrue(AlbumPortalBlock.buildFrame(level,base,Direction.NORTH)&&AlbumGate.openAt(level,base.east(3)).width()==4,"Accept a true wide gate");
        level.removeBlock(base.east(4).above(3),false);
        t.assertTrue(!AlbumPortalBlock.isOpen(level,base),"Incomplete roof stops travel immediately");
        t.runAfterDelay(5,()->{
            for(int i=0;i<4;i++)t.assertTrue(level.isEmptyBlock(base.east(i).above())&&level.isEmptyBlock(base.east(i).above(2)),"A broken frame clears every portal column");
            t.assertTrue(level.getBlockState(base.west()).is(HistoricalContent.GLOWING_OBSIDIAN.get()),"Remaining obsidian stays");
            var legacy=base.south(5);
            albums(level,legacy,Direction.NORTH,1);
            var half=net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF;
            var state=ModBlocks.ALBUM_PORTAL.get().defaultBlockState();
            level.setBlock(legacy.above(),state,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(legacy.above(2),state.setValue(half,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
            t.assertTrue(AlbumGate.openAt(level,legacy)!=null&&!AlbumGate.openAt(level,legacy).framed(),"Legacy palette without framed property remains valid");
            t.succeed();
        });
    }

    @GameTest(batch="ice_photo_travel",templateNamespace="relict_phase1_test",template="survival_update",timeoutTicks=100)
    public static void albumGateBuildsFallbackPlatform(GameTestHelper t) {
        // Into old-world now prefers natural land; retain the original corresponding-coordinate
        // fallback as a regression on the unchanged return-to-modern entry.
        var target = t.getLevel();
        var source = target.getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var album = t.absolutePos(new BlockPos(3, 170, 203));
        preload(source, album);
        preload(target, album);
        platform(source, album);
        var roof = album.atY(target.getMaxBuildHeight() - 1);
        // The only surface height is above the allowed frame height, and there is no floor near the portal Y.
        int radius = OldWorldTeleporter.SEARCH_RADIUS;
        for (var spot : BlockPos.betweenClosed(roof.offset(-radius, 0, -radius), roof.offset(radius, 0, radius))) {
            target.setBlockAndUpdate(spot, Blocks.STONE.defaultBlockState());
        }
        int margin = radius + 3;
        for (var spot : BlockPos.betweenClosed(album.offset(-margin, -3, -margin), album.offset(margin, 4, margin))) {
            if (!target.isEmptyBlock(spot)) target.setBlock(spot, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        var player = player(t, album.north(2));
        try {
            move(player,source,Vec3.atBottomCenterOf(album.north(2)));
            albums(source,album,Direction.NORTH,2);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.OLD_PHOTOGRAPH.get()));
            usePhoto(source, album, player);
            move(player,source,AlbumGate.openAt(source,album).interior(.5));
            enterPortal(source,player.blockPosition(),player);
            var gate=AlbumGate.openAt(target,album);
            t.assertTrue(gate!=null&&gate.width()==2&&player.serverLevel()==target,"Fallback keeps corresponding coordinates, preserves width and moves player");
            t.assertTrue(target.getBlockState(album.north(2).below()).is(Blocks.COBBLESTONE),
                    "Fallback provides a solid modern cobblestone landing platform");
            t.assertTrue(player.position().distanceTo(gate.interior(.5))<.01,"Fallback arrives inside a safe portal aperture");
        } finally {
            source.getServer().getPlayerList().remove(player);
        }
        t.succeed();
    }

    @GameTest(batch="ice_photo_travel",templateNamespace="relict_phase1_test",template="survival_update",timeoutTicks=200)
    public static void simultaneousDoNotStealPortal(GameTestHelper t){
        var source=t.getLevel();var target=source.getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var base=t.absolutePos(new BlockPos(280,170,450));
        var second=base.east(8);var exit=base.east(4);var alternate=base.east(25);
        for(var point:List.of(base,second)){preload(source,point);platform(source,point);}
        for(var point:List.of(exit,alternate)){preload(target,point);platform(target,point);}
        var first=player(t,base.north(2));var next=player(t,base.north(3));
        try{
            for(var point:List.of(base,second)){albums(source,point,Direction.NORTH,1);t.assertTrue(AlbumPortalBlock.buildFrame(source,point,Direction.NORTH),"Source frame");}
            for(var point:List.of(exit,alternate)){albums(target,point,Direction.NORTH,1);t.assertTrue(AlbumPortalBlock.buildFrame(target,point,Direction.NORTH),"Target frame");}
            move(first,target,Vec3.atBottomCenterOf(exit.north(2)));
            OldWorldTeleporter.prepare(first,exit);OldWorldTeleporter.prepare(first,alternate);
            var gate=AlbumGate.openAt(source,base);var exitGate=AlbumGate.openAt(target,exit);
            move(first,source,gate.interior(.5));move(next,source,gate.interior(.5));
            source.getBlockState(base.above()).entityInside(source,base.above(),first);
            source.getBlockState(base.above()).entityInside(source,base.above(),next);
            for(int i=0;i<=OldWorldTeleporter.PORTAL_WAIT_TICKS;i++){tickPortal(first,1);tickPortal(next,1);}
            t.assertTrue(first.serverLevel()==target&&next.serverLevel()==target
                    &&first.position().distanceTo(exitGate.interior(.5))<.01&&next.position().distanceTo(exitGate.interior(.5))<.01,
                    "Two players entering the same single-width gate in the same ticks share its deterministic exit");
            var secondGate=AlbumGate.openAt(source,second);
            move(next,source,secondGate.interior(.5));tickPortal(next,1);
            next.getCooldowns().removeCooldown(ModItems.OLD_PHOTOGRAPH.get());
            enterPortal(source,second.above(),next);
            t.assertTrue(next.serverLevel()==target&&next.position().distanceTo(AlbumGate.openAt(target,alternate).interior(.5))<.01,
                    "A different source gate cannot steal a closer exit already paired with another valid source");
        }finally{source.getServer().getPlayerList().remove(first);source.getServer().getPlayerList().remove(next);}
        t.succeed();
    }

    @GameTest(batch="ice_photo_travel",templateNamespace="relict_phase1_test",template="survival_update",timeoutTicks=100)
    public static void pendingCancellation(GameTestHelper t)throws Exception{
        var source=t.getLevel();var at=t.absolutePos(new BlockPos(2051,170,3));preload(source,at);
        var album=at.below();platform(source,album);
        source.setBlock(album,ModBlocks.OLD_ALBUM.get().defaultBlockState(),3);var player=player(t,at);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.OLD_PHOTOGRAPH.get()));
        var field=OldWorldTeleporter.class.getDeclaredField("PENDING");field.setAccessible(true);
        try{
            usePhoto(source,album,player);
            source.getBlockState(at).entityInside(source,at,player);
            var pending=(Map<?,?>)field.get(null);
            t.assertTrue(pending.containsKey(player.getUUID()),"Unloaded destination queues without blocking the current thread");
            player.teleportTo(source,at.getX()+3,at.getY(),at.getZ(),Set.of(),0,0);
            OldWorldTeleporter.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
            t.assertTrue(!pending.containsKey(player.getUUID())&&player.serverLevel()==source&&!player.getCooldowns().isOnCooldown(ModItems.OLD_PHOTOGRAPH.get()),
                    "Walking out of the portal releases pending travel, even near the album");
        }finally{source.getServer().getPlayerList().remove(player);}
        t.succeed();
    }
}
