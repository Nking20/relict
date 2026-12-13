package com.foam.relict.prim;

import java.util.LinkedHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Per-level persistence: no altar events are replayed when a save is opened. */
public final class PrimSavedData extends SavedData {
    public static final Factory<PrimSavedData> FACTORY=new Factory<>(PrimSavedData::new,PrimSavedData::load);
    public boolean hutPending,hutDone,hutArrivalPending;
    public BlockPos hutOrigin;
    private final LinkedHashMap<Long,Long> ignitions=new LinkedHashMap<>();
    public static PrimSavedData get(ServerLevel level){return level.getDataStorage().computeIfAbsent(FACTORY,"prim_history");}
    public boolean recordIgnition(BlockPos fire,long time){
        long key=fire.asLong();if(ignitions.getOrDefault(key,Long.MIN_VALUE)==time)return false;
        ignitions.put(key,time);while(ignitions.size()>1024)ignitions.remove(ignitions.keySet().iterator().next());setDirty();return true;
    }
    private static PrimSavedData load(CompoundTag tag,HolderLookup.Provider lookup){
        var data=new PrimSavedData();data.hutPending=tag.getBoolean("HutPending");data.hutDone=tag.getBoolean("HutDone");data.hutArrivalPending=tag.getBoolean("HutArrivalPending");
        if(tag.contains("HutOrigin"))data.hutOrigin=BlockPos.of(tag.getLong("HutOrigin"));
        var list=tag.getList("Ignitions",Tag.TAG_COMPOUND);
        for(int i=0;i<list.size();i++){var entry=list.getCompound(i);data.ignitions.put(entry.getLong("Pos"),entry.getLong("Time"));}
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider lookup){
        tag.putBoolean("HutPending",hutPending);tag.putBoolean("HutDone",hutDone);tag.putBoolean("HutArrivalPending",hutArrivalPending);if(hutOrigin!=null)tag.putLong("HutOrigin",hutOrigin.asLong());
        var list=new ListTag();ignitions.forEach((pos,time)->{var entry=new CompoundTag();entry.putLong("Pos",pos);entry.putLong("Time",time);list.add(entry);});tag.put("Ignitions",list);return tag;
    }
}
