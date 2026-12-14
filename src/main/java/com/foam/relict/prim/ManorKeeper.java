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
    public static int style(Player player){
        return Math.clamp(journal(player).getInt("style"),1,3);
    }
    public static boolean accepts(Item item) {
        return item==RelictExtras.CLASSIC_SPONGE.get().asItem() || TechnicalRelics.rewardPool().contains(item);
    }
    // Existing saves only have an unordered compound. Keep every original key and
    // give older entries a stable order before appending newly donated items.
    public static java.util.List<ResourceLocation> collection(Player player){
        var data=journal(player);
        var items=data.getCompound("items");
        var ordered=new java.util.LinkedHashSet<String>();
        for(var entry:data.getList("order",net.minecraft.nbt.Tag.TAG_STRING)){
            if(items.contains(entry.getAsString()))ordered.add(entry.getAsString());
        }
        ordered.addAll(new java.util.TreeSet<>(items.getAllKeys()));
        return ordered.stream().map(ResourceLocation::tryParse).filter(java.util.Objects::nonNull)
                .limit(REQUIRED).toList();
    }
    private void react(Player player,String... options){
        String line=options[random.nextInt(options.length)];
        if(!line.isEmpty())player.displayClientMessage(Component.literal(line),true);
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        var stack=player.getItemInHand(hand);
        if(!(player instanceof ServerPlayer visitor))return InteractionResult.SUCCESS;
        var data=journal(player);
        if(!stack.isEmpty()&&!accepts(stack.getItem())){
            react(player,"...?","?!","@#%","...","._.");
        }else if(data.getBoolean("complete")){
            if(!stack.isEmpty()){
                react(player,"...","?!",":)");
            }else{
                if(player.isShiftKeyDown())data.putBoolean("hidden",!data.getBoolean("hidden"));
                else{
                    data.putInt("style",style(player)%3+1);
                    data.putBoolean("hidden",false);
                }
                CreatorCape.sync(visitor);
                react(player,":)","...","!");
            }
        }else if(stack.isEmpty()){
            react(player,"...","",":)","?");
        }else{
            offer(visitor,stack);
        }
        return InteractionResult.CONSUME;
    }
    private void offer(ServerPlayer player,net.minecraft.world.item.ItemStack stack){
        var data=journal(player);
        var offered=data.getCompound("items");
        String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if(offered.contains(id)){
            react(player,"...?","...","?!","._.","%#@");
            return;
        }
        var order=new net.minecraft.nbt.ListTag();
        for(var key:collection(player))order.add(net.minecraft.nbt.StringTag.valueOf(key.toString()));
        order.add(net.minecraft.nbt.StringTag.valueOf(id));
        data.put("order",order);
        offered.putBoolean(id,true);
        data.put("items",offered);
        CreatorCape.syncCollection(player);
        if(offered.size()<REQUIRED)react(player,"Hmm...","Ah!","Interesting.","Not bad.","Nice!","Hey!",":)");
        else react(player,"Thank you for playing.");
        stack.consume(1,player);
        player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,getX(),getEyeY(),getZ(),9,.3,.3,.3,.05);
        if(offered.size()>=REQUIRED) {
            data.putBoolean("complete",true);
            var reward=MobTrophy.stack(new MobTrophy.Data(PrimContent.NOTCH.getId(),MobTrophy.Grade.NETHERITE,true));
            if(!player.addItem(reward)) player.drop(reward,false);
            CreatorCape.sync(player);
            var adv=player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("relict","old_world/thank_you"));
            if(adv!=null) player.getAdvancements().award(adv,"returned");
        }
    }
}
