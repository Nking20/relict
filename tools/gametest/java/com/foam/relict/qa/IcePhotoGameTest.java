package com.foam.relict.qa;

import com.foam.relict.RelictMod;
import com.foam.relict.block.AlbumPortalBlock;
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
        int margin = OldWorldTeleporter.SEARCH_RADIUS + 4;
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

    @GameTest(batch="ice_photo_travel",template="survival_update",timeoutTicks=200)
    public static void albumGatePairsAndReturns(GameTestHelper t) {
        var source=t.getLevel();
        var target=source.getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var album=t.absolutePos(new BlockPos(3,170,3));
        preload(source,album);preload(target,album);platform(source,album);platform(target,album);
        var at=album.north(2);
        var lower=album.above();
        var upper=album.above(2);
        var state=ModBlocks.OLD_ALBUM.get().defaultBlockState();
        source.setBlock(album,state,3);
        var player=player(t,at);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.OLD_PHOTOGRAPH.get()));
        try {
            source.setBlock(upper,Blocks.OAK_PLANKS.defaultBlockState(),3);
            usePhoto(source,album,player);
            t.assertTrue(source.isEmptyBlock(lower) && source.getBlockState(upper).is(Blocks.OAK_PLANKS),
                    "Blocked slot is not replaced and the portal stays closed");
            source.removeBlock(upper,false);
            for(var facing:Direction.Plane.HORIZONTAL) {
                source.setBlock(album,state.setValue(OldAlbumBlock.FACING,facing),3);
                t.assertTrue(AlbumPortalBlock.buildFrame(source,album,facing) && AlbumPortalBlock.isOpen(source,album),
                        "Frame and both portal halves form when facing "+facing);
                var shape=source.getBlockState(lower).getShape(source,lower).bounds();
                t.assertTrue((shape.getXsize()>shape.getZsize())==(facing.getAxis()==Direction.Axis.Z),
                        "Portal outline follows album facing");
                source.removeBlock(album,false);
                t.assertTrue(source.isEmptyBlock(lower)&&source.isEmptyBlock(upper),"Breaking the album clears both halves");
                for (int height = 0; height < 4; height++) {
                    var row = album.above(height);
                    source.removeBlock(row.relative(facing.getClockWise()), false);
                    source.removeBlock(row.relative(facing.getCounterClockWise()), false);
                    if (height == 3) source.removeBlock(row, false);
                }
            }
            source.setBlock(album,state,3);
            usePhoto(source,album,player);
            source.removeBlock(upper,false);
            t.assertTrue(source.isEmptyBlock(lower),"Breaking a half removes its partner");
            usePhoto(source,album,player);
            t.assertTrue(player.serverLevel()==source && AlbumPortalBlock.isOpen(target,album),
                    "Activating the entrance creates an active matching gate without moving the player");
            player.teleportTo(source,lower.getX()+.5,lower.getY(),lower.getZ()+.5,Set.of(),0,0);
            source.getBlockState(lower).entityInside(source,lower,player);
            tickPortal(player, OldWorldTeleporter.PORTAL_WAIT_TICKS - 2);
            t.assertTrue(player.serverLevel()==source, "The portal waits while the confusion overlay builds");
            tickPortal(player, 2);
            t.assertTrue(player.serverLevel()==target && player.blockPosition().equals(at),
                    "Entering the portal uses the safe arrival area beside the matched album");
            t.assertTrue(player.getMainHandItem().getCount()==1,"Opening and travelling do not consume the photograph");
            t.assertTrue(source.getBlockState(album.west()).is(Blocks.COBBLESTONE)
                    && source.getBlockState(album.above(3)).is(Blocks.COBBLESTONE)
                    && target.getBlockState(album.east()).is(ModBlocks.COBBLESTONE.get())
                    && target.getBlockState(album.above(3)).is(ModBlocks.COBBLESTONE.get()),"Frame uses each world's cobblestone");
            var aboveLintel = album.above(4);
            for (var world : List.of(source, target)) {
                t.assertTrue(world.isEmptyBlock(aboveLintel.west()) && world.isEmptyBlock(aboveLintel)
                        && world.isEmptyBlock(aboveLintel.east()), "Both gates finish at one row above the aperture");
            }
            player.getCooldowns().removeCooldown(ModItems.OLD_PHOTOGRAPH.get());
            player.teleportTo(target,lower.getX()+.5,lower.getY(),lower.getZ()+.5,Set.of(),0,0);
            enterPortal(target,lower,player);
            t.assertTrue(player.serverLevel()==source && player.blockPosition().equals(at),
                    "The other side leads back to the same source gate");
        } finally { source.getServer().getPlayerList().remove(player); }
        t.succeed();
    }

    @GameTest(batch="ice_photo_travel",template="survival_update",timeoutTicks=100)
    public static void albumGateBuildsFallbackPlatform(GameTestHelper t) {
        var source = t.getLevel();
        var target = source.getServer().getLevel(OldWorldKeys.OLD_WORLD);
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
            source.setBlockAndUpdate(album, ModBlocks.OLD_ALBUM.get().defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.OLD_PHOTOGRAPH.get()));
            usePhoto(source, album, player);
            t.assertTrue(AlbumPortalBlock.isOpen(target, album), "Fallback keeps the corresponding album coordinates");
            t.assertTrue(target.getBlockState(album.north(2).below()).is(ModBlocks.COBBLESTONE.get()),
                    "Fallback provides a solid old-cobblestone landing platform");
            t.assertTrue(OldWorldTeleporter.isSafeLanding(target, album.north(2), player), "Fallback arrival is safe");
        } finally {
            source.getServer().getPlayerList().remove(player);
        }
        t.succeed();
    }

    @GameTest(batch="ice_photo_travel",template="survival_update",timeoutTicks=100)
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
