package com.foam.relict.expansion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;

/** Vanilla spawner mechanics on an independent block and block-entity registration. */
public final class ClassicSpawnerBlock extends BaseEntityBlock {
    public static final MapCodec<ClassicSpawnerBlock> CODEC=simpleCodec(ClassicSpawnerBlock::new);
    public ClassicSpawnerBlock(Properties p){super(p);}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Entity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ClassicExpansion.SPAWNER_ENTITY.get(),(l,p,s,e)->{if(l.isClientSide)e.spawner.clientTick(l,p);else e.spawner.serverTick((ServerLevel)l,p);});}
    public static final class Entity extends BlockEntity implements Spawner {
        private final BaseSpawner spawner=new BaseSpawner(){
            @Override public void broadcastEvent(Level level,BlockPos pos,int id){level.blockEvent(pos,ClassicExpansion.SPAWNER.get(),id,0);}
            @Override public void setNextSpawnData(Level level,BlockPos pos,SpawnData data){super.setNextSpawnData(level,pos,data);if(level!=null){var state=level.getBlockState(pos);level.sendBlockUpdated(pos,state,state,4);}}
            @Override public com.mojang.datafixers.util.Either<BlockEntity,net.minecraft.world.entity.Entity> getOwner(){return com.mojang.datafixers.util.Either.left(Entity.this);}
        };
        public Entity(BlockPos p,BlockState s){super(ClassicExpansion.SPAWNER_ENTITY.get(),p,s);}
        public BaseSpawner getSpawner(){return spawner;}
        @Override public void setEntityId(EntityType<?> type,RandomSource random){spawner.setEntityId(type,level,random,worldPosition);setChanged();}
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.loadAdditional(tag,lookup);spawner.load(level,worldPosition,tag);}
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.saveAdditional(tag,lookup);spawner.save(tag);}
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup){var tag=saveCustomOnly(lookup);tag.remove("SpawnPotentials");return tag;}
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
        @Override public boolean triggerEvent(int id,int value){return spawner.onEventTriggered(level,id)||super.triggerEvent(id,value);}
        @Override public boolean onlyOpCanSetNbt(){return true;}
    }
}
