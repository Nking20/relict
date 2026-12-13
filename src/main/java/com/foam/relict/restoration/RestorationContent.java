package com.foam.relict.restoration;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.*;
import java.util.ArrayList;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.*;

/** Independent Alpha content, no vanilla asset replacement. */
public final class RestorationContent {
    private RestorationContent(){}
    private static ResourceLocation id(String n){return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,n);}
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,RelictMod.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,RelictMod.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,RelictMod.MODID);
    public static final DeferredHolder<SoundEvent,SoundEvent> MUSIC=SOUNDS.register("old_world_music",()->SoundEvent.createVariableRangeEvent(id("old_world_music")));
    public static final DeferredBlock<AlphaChest> CHEST = BLOCKS.registerBlock("classic_chest", AlphaChest::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST).isRedstoneConductor((state, level, pos) -> false));
    public static final DeferredBlock<GiftChest> RED_GIFT = BLOCKS.registerBlock("red_christmas_chest", GiftChest::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST));
    public static final DeferredBlock<FlowerBlock> CLASSIC_POPPY = BLOCKS.registerBlock("classic_poppy",
            p -> new FlowerBlock(MobEffects.NIGHT_VISION, 5.0F, p), BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerPotBlock> POTTED_CLASSIC_POPPY = BLOCKS.registerBlock("potted_classic_poppy",
            p -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, CLASSIC_POPPY, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_POPPY));
    public static final DeferredBlock<Block> WAX_BLOCK = BLOCKS.registerSimpleBlock("wax_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.HONEYCOMB_BLOCK));
    public static final DeferredItem<Item> CRYSTALLIZED_HONEY = ITEMS.registerSimpleItem("crystallized_honey",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(.6F).build()));
    public static final DeferredBlock<AlphaCactus> CACTUS=BLOCKS.registerBlock("classic_cactus",AlphaCactus::new,BlockBehaviour.Properties.ofFullCopy(Blocks.CACTUS));
    public static final DeferredBlock<Block> IRON=BLOCKS.registerSimpleBlock("classic_iron_block",BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final DeferredBlock<Block> GOLD=BLOCKS.registerSimpleBlock("classic_gold_block",BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK));
    public static final DeferredBlock<Block> DIAMOND=BLOCKS.registerSimpleBlock("classic_diamond_block",BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_BLOCK));
    public static final DeferredBlock<Block> UPDATE=BLOCKS.registerSimpleBlock("update_block",BlockBehaviour.Properties.ofFullCopy(Blocks.STONE));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<AlphaChestEntity>> CHEST_ENTITY=ENTITIES.register("classic_chest",()->BlockEntityType.Builder.of(AlphaChestEntity::new,CHEST.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GiftChestEntity>> GIFT_ENTITY =
            ENTITIES.register("christmas_chest", () -> BlockEntityType.Builder.of(GiftChestEntity::new, RED_GIFT.get()).build(null));
    public static final DeferredHolder<Feature<?>,CactusPatch> CACTI=FEATURES.register("old_cactus",CactusPatch::new);
    public static final DeferredHolder<Feature<?>,Cavern> CAVERN=FEATURES.register("old_cavern",Cavern::new);
    public static final DeferredHolder<Feature<?>,UpdateOre> UPDATE_ORE=FEATURES.register("old_update_ore",UpdateOre::new);
    static{for(var b:java.util.List.of(CHEST,RED_GIFT,CLASSIC_POPPY,WAX_BLOCK,CACTUS,IRON,GOLD,DIAMOND,UPDATE))ITEMS.registerSimpleBlockItem(b);}
    public static void register(IEventBus bus){
        BLOCKS.addAlias(id("green_christmas_chest"), RED_GIFT.getId());
        ITEMS.addAlias(id("green_christmas_chest"), RED_GIFT.getId());
        BLOCKS.register(bus);ITEMS.register(bus);ENTITIES.register(bus);FEATURES.register(bus);SOUNDS.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(CLASSIC_POPPY.getId(), POTTED_CLASSIC_POPPY);
            ComposterBlock.COMPOSTABLES.put(CLASSIC_POPPY.get().asItem(), .65F);
        }));
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(ModCreativeTabs.MAIN.getKey()))ITEMS.getEntries().forEach(i->e.accept(i.get()));});
    }
    public static final class GiftChest extends ChestBlock {
        public GiftChest(Properties properties) { super(properties, GIFT_ENTITY::get); }

        @Override public com.mojang.serialization.MapCodec<GiftChest> codec() { return simpleCodec(GiftChest::new); }

        @Override public GiftChestEntity newBlockEntity(BlockPos pos, BlockState state) { return new GiftChestEntity(pos, state); }

    }

    public static final class GiftChestEntity extends ChestBlockEntity {
        public GiftChestEntity(BlockPos pos, BlockState state) { super(GIFT_ENTITY.get(), pos, state); }
    }
    /** Static full cube; native inventory, locks, loot and double-chest merging. */
    public static final class AlphaChest extends ChestBlock {
        public AlphaChest(Properties p){super(p,()->CHEST_ENTITY.get());}
        @Override public com.mojang.serialization.MapCodec<AlphaChest> codec(){return simpleCodec(AlphaChest::new);}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new AlphaChestEntity(p,s);}
        @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Shapes.block();}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return null;}
    }
    public static final class AlphaChestEntity extends ChestBlockEntity {
        public AlphaChestEntity(BlockPos p,BlockState s){super(CHEST_ENTITY.get(),p,s);}
    }
    public static final class AlphaCactus extends CactusBlock {
        public AlphaCactus(Properties p){super(p);}
        @Override public com.mojang.serialization.MapCodec<CactusBlock> codec(){return simpleCodec(AlphaCactus::new);}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){
            for(var d:Direction.Plane.HORIZONTAL){var q=p.relative(d);if(l.getBlockState(q).isSolid()||l.getFluidState(q).is(FluidTags.LAVA))return false;}
            var soil=l.getBlockState(p.below());
            return (soil.is(this)||soil.is(ModBlocks.SAND.get())||soil.is(Blocks.SAND)||soil.is(Blocks.RED_SAND))&&!l.getBlockState(p.above()).liquid();
        }
    }
    public static final class CactusPatch extends Feature<NoneFeatureConfiguration> {
        public CactusPatch(){super(NoneFeatureConfiguration.CODEC);}
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
            boolean placed=false;var l=c.level();var r=c.random();var state=CACTUS.get().defaultBlockState();
            for(int i=0;i<6;i++){
                int x=c.origin().getX()+r.nextInt(9)-4,z=c.origin().getZ()+r.nextInt(9)-4;
                var base=new BlockPos(x,l.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x,z),z);int height=1+r.nextInt(3);
                for(int y=0;y<height;y++){var p=base.above(y);if(!l.isEmptyBlock(p)||!state.canSurvive(l,p))break;l.setBlock(p,state,2);placed=true;}
            }
            return placed;
        }
    }
    /** Connected rooms, not modern noise caves; abort before writing near any fluid or structure. */
    public static final class Cavern extends Feature<NoneFeatureConfiguration> {
        public Cavern(){super(NoneFeatureConfiguration.CODEC);}
        private static boolean rock(BlockState s){
            var k=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock());
            return k.getNamespace().equals(RelictMod.MODID)&&(k.getPath().endsWith("_ore")||java.util.Set.of("stone","dirt","gravel","cobblestone","mossy_cobblestone","classic_sandstone").contains(k.getPath()));
        }
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
            var l=c.level();var o=c.origin();var r=c.random();int rx=9+r.nextInt(6),ry=5+r.nextInt(5),rz=9+r.nextInt(6),air=0;
            if(o.getY()-ry<11||o.getY()+ry>=l.getMaxBuildHeight()-8)return false;
            var cells=new ArrayList<BlockPos>();
            for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++){
                if(l.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,o.getX()+x,o.getZ()+z)<o.getY()+ry+8)return false;
                for(int y=-ry;y<=ry;y++){
                    if((double)x*x/(rx*rx)+(double)y*y/(ry*ry)+(double)z*z/(rz*rz)>=1)continue;
                    var p=o.offset(x,y,z);var s=l.getBlockState(p);
                    if(!s.getFluidState().isEmpty()||s.hasBlockEntity()||(!s.isAir()&&!rock(s)))return false;
                    for(var d:Direction.values())if(!l.getFluidState(p.relative(d)).isEmpty())return false;
                    if(s.isAir())air++;else cells.add(p);
                }
            }
            if(air<12||cells.isEmpty())return false;
            for(var p:cells)l.setBlock(p,Blocks.CAVE_AIR.defaultBlockState(),2);
            return true;
        }
    }
    /** A few existing common deep ores become Update Blocks, not rare-gem veins. */
    public static final class UpdateOre extends Feature<NoneFeatureConfiguration> {
        public UpdateOre(){super(NoneFeatureConfiguration.CODEC);}
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
            int n=0,x0=Math.floorDiv(c.origin().getX(),16)*16,z0=Math.floorDiv(c.origin().getZ(),16)*16;
            // Reservoir sample actual ores, not 256 mostly empty random guesses.
            var candidates=new java.util.ArrayList<BlockPos>();int seen=0;
            for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=8;y<=40;y++){
                var p=new BlockPos(x0+x,y,z0+z);var s=c.level().getBlockState(p);
                if(!(s.is(ModBlocks.COAL_ORE.get())||s.is(ModBlocks.IRON_ORE.get())||s.is(ModBlocks.GOLD_ORE.get())))continue;
                // Make the small anomalies findable from the real cave passages.
                boolean exposed=false;for(var d:Direction.values())if(c.level().isEmptyBlock(p.relative(d))){exposed=true;break;}
                if(!exposed)continue;
                if(++seen<=4)candidates.add(p);else {int index=c.random().nextInt(seen);if(index<4)candidates.set(index,p);}
            }
            for(var p:candidates){c.level().setBlock(p,UPDATE.get().defaultBlockState(),2);n++;}
            return n>0;
        }
    }
}
