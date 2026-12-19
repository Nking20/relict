package com.foam.relict.prim;

import com.foam.relict.registry.ModItems;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** Old PE's 80-tick smoke/shutter sequence; reusable and persistent as a modern safety adaptation. */
public final class PeCameraEntity extends Entity {
    boolean standardPhoto;
    boolean squarePhoto;
    private int captureTicks;
    private UUID photographer;
    private boolean shotSent;
    public PeCameraEntity(EntityType<? extends PeCameraEntity> type,Level level){super(type,level);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){}
    @Override public boolean isPickable(){return isAlive();}
    @Override public boolean isPushable(){return false;}
    private static boolean isPaper(ItemStack stack){return stack.is(Items.PAPER)||stack.is(ModItems.PAPER.get());}
    static boolean consumePaper(ServerPlayer player){
        if(player.getAbilities().instabuild)return true;
        for(var hand:InteractionHand.values()){
            var stack=player.getItemInHand(hand);
            if(isPaper(stack)){stack.consume(1,player);return true;}
        }
        for(int i=0;i<player.getInventory().getContainerSize();i++){
            var stack=player.getInventory().getItem(i);
            if(isPaper(stack)){stack.consume(1,player);return true;}
        }
        return false;
    }
    @Override public InteractionResult interact(Player player,InteractionHand hand){
        boolean creative=player.getAbilities().instabuild;
        ItemStack paper=isPaper(player.getItemInHand(hand))?player.getItemInHand(hand)
                :isPaper(player.getOffhandItem())?player.getOffhandItem():ItemStack.EMPTY;
        boolean hasPaper=creative||!paper.isEmpty();
        if(level().isClientSide){
            if(hasPaper)CameraCapturePayload.arm.accept(getUUID());
            return InteractionResult.sidedSuccess(true);
        }
        if(!hasPaper){
            player.displayClientMessage(Component.translatable("message.relict.camera.needs_paper"),true);
            return InteractionResult.CONSUME;
        }
        if(captureTicks!=0||!(player instanceof ServerPlayer serverPlayer)||!PhotoArchive.reserveCamera(serverPlayer,this)){
            player.displayClientMessage(Component.translatable("message.relict.camera.busy"),true);
            return InteractionResult.CONSUME;
        }
        captureTicks=80;photographer=player.getUUID();shotSent=false;
        player.displayClientMessage(Component.translatable("message.relict.camera.countdown"),true);
        return InteractionResult.CONSUME;
    }
    @Override public void tick(){
        super.tick();if(level().isClientSide)return;
        if(!isNoGravity())setDeltaMovement(getDeltaMovement().add(0,-.04,0));
        move(MoverType.SELF,getDeltaMovement());setDeltaMovement(getDeltaMovement().scale(.98));
        if(onGround())setDeltaMovement(getDeltaMovement().multiply(.7,0,.7));
        if(captureTicks<=0)return;
        var server=(ServerLevel)level();ServerPlayer player=photographer==null?null:server.getServer().getPlayerList().getPlayer(photographer);
        if(player==null||!player.isAlive()||player.serverLevel()!=server||!PhotoArchive.ownsCamera(player,this)){
            clearCapture(player);
            return;
        }
        captureTicks--;
        if(captureTicks>8&&captureTicks%4==0)server.sendParticles(ParticleTypes.SMOKE,getX(),getY()+1.2,getZ(),1,.06,.06,.06,.01);
        if(captureTicks==8&&!shotSent){
            shotSent=true;
            var ticket=PhotoArchive.begin(player,this);
            if(ticket.equals(PhotoArchive.LOCAL_ONLY)&&!PhotoArchive.enabled()&&!consumePaper(player)){
                player.displayClientMessage(Component.translatable("message.relict.camera.needs_paper"),true);
                clearCapture(player);return;
            }
            PacketDistributor.sendToPlayer(player,new CameraCapturePayload(getId(),getUUID(),ticket,standardPhoto,squarePhoto));
            server.sendParticles(ParticleTypes.POOF,getX(),getY()+1,getZ(),3,.08,.2,.08,.01);
            server.playSound(null,blockPosition(),SoundEvents.DISPENSER_DISPENSE,SoundSource.BLOCKS,.5F,1.3F);
        }
        if(captureTicks==0)clearCapture(player);
    }
    private void clearCapture(ServerPlayer player){
        if(player!=null)PhotoArchive.releaseCamera(player,this);
        captureTicks=0;photographer=null;shotSent=false;
    }
    @Override public boolean hurt(DamageSource source,float amount){
        if(isRemoved()||isInvulnerableTo(source)||!(source.getEntity() instanceof Player player))return false;
        if(level() instanceof ServerLevel server){
            clearCapture(photographer==null?null:server.getServer().getPlayerList().getPlayer(photographer));
            if(!player.getAbilities().instabuild){
                var stack=PrimContent.CAMERA_ITEM.get().getDefaultInstance();
                if(standardPhoto)PeCameraItem.setStandard(stack,true);
                if(squarePhoto)PeCameraItem.setSquare(stack,true);
                spawnAtLocation(stack);
            }
            discard();
        }
        return true;
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag){
        tag.putBoolean("StandardPhoto",standardPhoto);
        tag.putBoolean("SquarePhoto",squarePhoto);
        tag.putInt("CaptureTicks",captureTicks);tag.putBoolean("ShotSent",shotSent);if(photographer!=null)tag.putUUID("Photographer",photographer);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag){
        standardPhoto=tag.getBoolean("StandardPhoto");
        squarePhoto=tag.getBoolean("SquarePhoto");
        captureTicks=Math.clamp(tag.getInt("CaptureTicks"),0,80);shotSent=tag.getBoolean("ShotSent");photographer=tag.hasUUID("Photographer")?tag.getUUID("Photographer"):null;
        if(photographer==null)captureTicks=0;
    }
}
