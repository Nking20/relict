package com.foam.relict.prim;

import com.foam.relict.april.MobTrophy;
import com.foam.relict.historical.RelictExtras;
import com.foam.relict.history.TechnicalRelics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The manor's fictional keeper. Contributions belong to the visitor, not the structure. */
public final class ManorKeeper extends PathfinderMob {
    public static final int REQUIRED=12;
    public ManorKeeper(EntityType<? extends ManorKeeper> type,Level level) {
        super(type,level);
        setPersistenceRequired();
        setInvulnerable(true);
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MoveTowardsRestrictionGoal(this,.9));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,7));
        goalSelector.addGoal(3,new WaterAvoidingRandomStrollGoal(this,.65));
        goalSelector.addGoal(4,new RandomLookAroundGoal(this));
    }
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override public boolean canBeLeashed(){return false;}
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        if(hasRestriction())tag.putLong("Manor",getRestrictCenter().asLong());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        if(tag.contains("Manor")) restrictTo(BlockPos.of(tag.getLong("Manor")),10);
    }
    private static CompoundTag journal(Player player) {
        var root=player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        var saved=root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!saved.contains("relict:manor")) saved.put("relict:manor",new CompoundTag());
        return saved.getCompound("relict:manor");
    }
    public static boolean wearing(Player player){
        var data=player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound("relict:manor");
        return data.getBoolean("complete") && !data.getBoolean("hidden");
    }
    public static boolean accepts(Item item) {
        return item==RelictExtras.CLASSIC_SPONGE.get().asItem() || TechnicalRelics.rewardPool().contains(item);
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        var stack=player.getItemInHand(hand);
        if(!stack.isEmpty() && !accepts(stack.getItem()))return InteractionResult.PASS;
        if(!(player instanceof ServerPlayer visitor))return InteractionResult.SUCCESS;
        var data=journal(player);
        if(data.getBoolean("complete")){
            if(stack.isEmpty() && player.isShiftKeyDown()){
                data.putBoolean("hidden",!data.getBoolean("hidden"));
                CreatorCape.sync(visitor);
            }
            player.displayClientMessage(Component.translatable(wearing(player)?"message.relict.cape.on":"message.relict.cape.off"),true);
            return InteractionResult.CONSUME;
        }
        var offered=data.getCompound("items");
        if(stack.isEmpty()){
            var summary=Component.translatable("message.relict.manor.progress",offered.size(),REQUIRED);
            for(String key:offered.getAllKeys()) BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(key))
                    .ifPresent(i->summary.append(" · ").append(i.getDescription()));
            player.displayClientMessage(summary,false);
            return InteractionResult.CONSUME;
        }
        String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if(offered.contains(id)){
            player.displayClientMessage(Component.translatable("message.relict.manor.duplicate"),true);
            return InteractionResult.CONSUME;
        }
        offered.putBoolean(id,true);
        data.put("items",offered);
        stack.consume(1,player);
        visitor.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,getX(),getEyeY(),getZ(),9,.3,.3,.3,.05);
        player.displayClientMessage(Component.translatable("message.relict.manor.progress",offered.size(),REQUIRED),true);
        if(offered.size()>=REQUIRED) {
            data.putBoolean("complete",true);
            var reward=MobTrophy.stack(new MobTrophy.Data(PrimContent.NOTCH.getId(),MobTrophy.Grade.NETHERITE,true));
            if(!player.addItem(reward)) player.drop(reward,false);
            CreatorCape.sync(visitor);
            var adv=visitor.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("relict","old_world/thank_you"));
            if(adv!=null) visitor.getAdvancements().award(adv,"returned");
        }
        return InteractionResult.CONSUME;
    }
}
