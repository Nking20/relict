package com.foam.relict.world;

import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.RestorationContent;
import java.lang.reflect.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.Set;
import java.util.HashSet;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;

/** A saved native stronghold piece with reversible old-world block translation. */
public final class OldStrongholdPiece extends StructurePiece {
    public static final StructurePieceType TYPE=OldStrongholdPiece::new;
    private final StructurePiece delegate;
    public OldStrongholdPiece(StructurePiece original){super(TYPE,original.getGenDepth(),original.getBoundingBox());delegate=original;setOrientation(original.getOrientation());}
    private OldStrongholdPiece(StructurePieceSerializationContext c,CompoundTag tag){this(load(c,tag.getCompound("Original")));}
    private static StructurePiece load(StructurePieceSerializationContext c,CompoundTag tag){
        var type=BuiltInRegistries.STRUCTURE_PIECE.get(ResourceLocation.parse(tag.getString("id")));
        if(type==null||type==TYPE)throw new IllegalArgumentException("Invalid stronghold delegate");
        return type.load(c,tag);
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag tag){tag.put("Original",delegate.createTag(c));}
    public static BlockState historical(BlockState s){
        if(s.is(Blocks.STONE_BRICKS))return OldStrongholdMaterials.BRICKS.get().withPropertiesOf(s);
        if(s.is(Blocks.MOSSY_STONE_BRICKS))return OldStrongholdMaterials.MOSSY.get().withPropertiesOf(s);
        if(s.is(Blocks.CRACKED_STONE_BRICKS))return OldStrongholdMaterials.CRACKED.get().withPropertiesOf(s);
        if(s.is(Blocks.INFESTED_STONE_BRICKS))return OldStrongholdMaterials.INFESTED.get().withPropertiesOf(s);
        if(s.is(Blocks.STONE_BRICK_STAIRS))return OldStrongholdMaterials.STAIRS.get().withPropertiesOf(s);
        if(s.is(Blocks.STONE_BRICK_SLAB))return OldStrongholdMaterials.SLAB.get().withPropertiesOf(s);
        if(s.is(Blocks.COBBLESTONE))return ModBlocks.COBBLESTONE.get().withPropertiesOf(s);
        if(s.is(Blocks.COBBLESTONE_STAIRS))return HistoricalContent.COBBLE_STAIRS.get().withPropertiesOf(s);
        if(s.is(Blocks.OAK_DOOR))return HistoricalContent.OAK_DOOR.get().withPropertiesOf(s);
        if(s.is(Blocks.CHEST))return RestorationContent.CHEST.get().withPropertiesOf(s);
        return s;
    }
    public static BlockState original(BlockState s){
        if(s.is(OldStrongholdMaterials.BRICKS.get()))return Blocks.STONE_BRICKS.withPropertiesOf(s);
        if(s.is(OldStrongholdMaterials.MOSSY.get()))return Blocks.MOSSY_STONE_BRICKS.withPropertiesOf(s);
        if(s.is(OldStrongholdMaterials.CRACKED.get()))return Blocks.CRACKED_STONE_BRICKS.withPropertiesOf(s);
        if(s.is(OldStrongholdMaterials.INFESTED.get()))return Blocks.INFESTED_STONE_BRICKS.withPropertiesOf(s);
        if(s.is(OldStrongholdMaterials.STAIRS.get()))return Blocks.STONE_BRICK_STAIRS.withPropertiesOf(s);
        if(s.is(OldStrongholdMaterials.SLAB.get()))return Blocks.STONE_BRICK_SLAB.withPropertiesOf(s);
        if(s.is(ModBlocks.COBBLESTONE.get()))return Blocks.COBBLESTONE.withPropertiesOf(s);
        if(s.is(HistoricalContent.COBBLE_STAIRS.get()))return Blocks.COBBLESTONE_STAIRS.withPropertiesOf(s);
        if(s.is(HistoricalContent.OAK_DOOR.get()))return Blocks.OAK_DOOR.withPropertiesOf(s);
        if(s.is(RestorationContent.CHEST.get()))return Blocks.CHEST.withPropertiesOf(s);
        return s;
    }
    public static void historicalLoot(RandomizableContainerBlockEntity chest){
        var loot=chest.getLootTable();if(loot==null||!loot.location().getNamespace().equals("minecraft"))return;
        String name=switch(loot.location().getPath()){
            case "chests/stronghold_library"->"old_stronghold_library";
            case "chests/stronghold_corridor"->"old_stronghold_corridor";
            case "chests/stronghold_crossing"->"old_stronghold_crossing";
            default->null;
        };
        if(name!=null)chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("relict","chests/"+name)),chest.getLootTableSeed());
    }
    private static WorldGenLevel palette(WorldGenLevel real,Set<BlockPos> chests){
        var wood=OldMineshaftStructure.palette(real);
        return (WorldGenLevel)Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),new Class<?>[]{WorldGenLevel.class},(proxy,method,args)->{
            Object[] forwarded=args;
            if((method.getName().equals("setBlock")||method.getName().equals("setBlockAndUpdate"))&&args!=null&&args.length>1&&args[1] instanceof BlockState s){forwarded=args.clone();forwarded[1]=historical(s);if(s.is(Blocks.CHEST))chests.add(((BlockPos)args[0]).immutable());}
            try{Object result=method.invoke(wood,forwarded);return method.getName().equals("getBlockState")&&result instanceof BlockState s?original(s):result;}
            catch(InvocationTargetException e){throw e.getCause();}
        });
    }
    @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
        var chests=new HashSet<BlockPos>();delegate.postProcess(palette(level,chests),manager,generator,random,clip,chunk,pivot);
        for(var pos:chests)if(clip.isInside(pos)&&level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest){historicalLoot(chest);chest.setChanged();}
    }
}
