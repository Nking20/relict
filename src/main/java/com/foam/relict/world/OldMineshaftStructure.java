package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.vehicle.MinecartChest;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Reuses the native corridor graph, but owns its wood palette and saved pieces. */
@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class OldMineshaftStructure extends MineshaftStructure {
    public static final MapCodec<OldMineshaftStructure> CODEC=simpleCodec(OldMineshaftStructure::new);
    private static final StructureType<OldMineshaftStructure> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=WoodPiece::new;
    public OldMineshaftStructure(StructureSettings settings){super(settings,Type.NORMAL);}
    @SubscribeEvent public static void register(RegisterEvent event){
        var id=ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"old_mineshaft");
        event.register(Registries.STRUCTURE_TYPE,id,()->TYPE);
        event.register(Registries.STRUCTURE_PIECE,id,()->PIECE);
    }
    @Override public StructureType<?> type(){return TYPE;}
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context){
        return super.findGenerationPoint(context).map(stub->{
            var pieces=List.copyOf(stub.getPiecesBuilder().build().pieces());
            return new GenerationStub(stub.position(),out->pieces.forEach(p->out.addPiece(new WoodPiece(p))));
        });
    }
    public static BlockState historical(BlockState state){
        if(state.is(Blocks.OAK_PLANKS))return ModBlocks.OAK_PLANKS.get().withPropertiesOf(state);
        if(state.is(Blocks.OAK_LOG))return ModBlocks.OAK_LOG.get().withPropertiesOf(state);
        if(state.is(Blocks.OAK_FENCE))return HistoricalContent.OAK_FENCE.get().withPropertiesOf(state);
        return state;
    }
    private static BlockState original(BlockState state){
        if(state.is(ModBlocks.OAK_PLANKS.get()))return Blocks.OAK_PLANKS.withPropertiesOf(state);
        if(state.is(ModBlocks.OAK_LOG.get()))return Blocks.OAK_LOG.withPropertiesOf(state);
        if(state.is(HistoricalContent.OAK_FENCE.get()))return Blocks.OAK_FENCE.withPropertiesOf(state);
        return state;
    }
    /** Only redirect minecarts created by the delegated old-world mineshaft piece. */
    public static void historicalLoot(MinecartChest chest){
        var loot=chest.getLootTable();
        if(loot!=null&&loot.location().equals(ResourceLocation.withDefaultNamespace("chests/abandoned_mineshaft")))
            chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"chests/old_mineshaft")),chest.getLootTableSeed());
    }
    public static WorldGenLevel palette(WorldGenLevel real){
        return palette(real,null);
    }
    private static WorldGenLevel palette(WorldGenLevel real,Set<BlockPos> spawners){
        return (WorldGenLevel)Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),new Class<?>[]{WorldGenLevel.class},(proxy,method,args)->{
            Object[] forwarded=args;
            if(method.getName().equals("addFreshEntity")&&args!=null&&args.length==1&&args[0] instanceof MinecartChest chest)historicalLoot(chest);
            if((method.getName().equals("setBlock")||method.getName().equals("setBlockAndUpdate"))
                    &&args!=null&&args.length>1&&args[1] instanceof BlockState state){
                forwarded=args.clone();forwarded[1]=historical(state);
                if(spawners!=null&&state.is(Blocks.SPAWNER))spawners.add(((BlockPos)args[0]).immutable());
            }
            try{
                Object result=method.invoke(real,forwarded);
                // Native support/replaceability checks must still recognize their
                // own planks after earlier writes went through the palette.
                return method.getName().equals("getBlockState")&&result instanceof BlockState state?original(state):result;
            }catch(InvocationTargetException e){throw e.getCause();}
        });
    }
    public static final class WoodPiece extends StructurePiece {
        private final StructurePiece original;
        public WoodPiece(StructurePiece original){
            super(PIECE,original.getGenDepth(),original.getBoundingBox());
            this.original=original;setOrientation(original.getOrientation());
        }
        private WoodPiece(StructurePieceSerializationContext context,CompoundTag tag){this(load(context,tag.getCompound("Original")));}
        private static StructurePiece load(StructurePieceSerializationContext context,CompoundTag tag){
            var id=ResourceLocation.parse(tag.getString("id"));var type=BuiltInRegistries.STRUCTURE_PIECE.get(id);
            if(type==null||type==PIECE)throw new IllegalArgumentException("Invalid saved mineshaft delegate: "+id);
            return type.load(context,tag);
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag){tag.put("Original",original.createTag(context));}
        @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            var spawners=new HashSet<BlockPos>();
            original.postProcess(palette(level,spawners),manager,generator,random,clip,chunk,pivot);
            for(var pos:spawners)if(clip.isInside(pos)&&level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner){
                spawner.setEntityId(HistoricalContent.CAVE_SPIDER.get(),random);spawner.setChanged();
            }
        }
    }
}
