package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.*;
import com.mojang.serialization.MapCodec;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class OldDesertTempleStructure extends SinglePieceStructure {
    public static final MapCodec<OldDesertTempleStructure> CODEC=simpleCodec(OldDesertTempleStructure::new);
    private static final StructureType<OldDesertTempleStructure> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=TemplePiece::new;
    public static final ResourceKey<LootTable> LOOT=ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"chests/old_desert_temple"));
    public OldDesertTempleStructure(StructureSettings settings){super((r,x,z)->new TemplePiece(new ClassicTempleBody(r,x,z)),21,21,settings);}
    @Override public StructureType<?> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterEvent e){var id=ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"old_desert_temple");e.register(Registries.STRUCTURE_TYPE,id,()->TYPE);e.register(Registries.STRUCTURE_PIECE,id,()->PIECE);}
    public static Map<Block,Block> palette(){return Map.ofEntries(
        Map.entry(Blocks.SANDSTONE,ClassicExpansion.SANDSTONE.get()),Map.entry(Blocks.CUT_SANDSTONE,TempleContent.CUT.get()),
        Map.entry(Blocks.CHISELED_SANDSTONE,TempleContent.CHISELED.get()),Map.entry(Blocks.SANDSTONE_STAIRS,TempleContent.STAIRS.get()),
        Map.entry(Blocks.SANDSTONE_SLAB,ClassicExpansion.SANDSTONE_SLAB.get()),Map.entry(Blocks.ORANGE_TERRACOTTA,Blocks.ORANGE_WOOL),
        Map.entry(Blocks.BLUE_TERRACOTTA,Blocks.BLUE_WOOL),
        Map.entry(Blocks.TNT,TempleContent.TNT.get()),Map.entry(Blocks.CHEST,RestorationContent.CHEST.get()));}
    public static WorldGenLevel historical(WorldGenLevel real){
        var palette=palette();var reverse=new IdentityHashMap<Block,Block>();palette.forEach((a,b)->reverse.put(b,a));
        return (WorldGenLevel)Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),new Class<?>[]{WorldGenLevel.class},(proxy,method,args)->{
            Object[] passed=args;
            if((method.getName().equals("setBlock")||method.getName().equals("setBlockAndUpdate"))&&args!=null&&args.length>1&&args[1] instanceof BlockState state){passed=args.clone();passed[1]=palette.getOrDefault(state.getBlock(),state.getBlock()).withPropertiesOf(state);}
            try{Object result=method.invoke(real,passed);return method.getName().equals("getBlockState")&&result instanceof BlockState s?reverse.getOrDefault(s.getBlock(),s.getBlock()).withPropertiesOf(s):result;}catch(InvocationTargetException ex){throw ex.getCause();}
        });
    }
    public static final class TemplePiece extends StructurePiece {
        public final ClassicTempleBody body;
        public TemplePiece(ClassicTempleBody body){super(PIECE,body.getGenDepth(),body.getBoundingBox());this.body=body;setOrientation(body.getOrientation());}
        private TemplePiece(StructurePieceSerializationContext context,CompoundTag tag){this(new ClassicTempleBody(tag.getCompound("Original")));}
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag){tag.put("Original",body.createTag(context));}
        @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot){body.postProcess(historical(level),manager,generator,random,clip,chunk,pivot);}
    }
}
