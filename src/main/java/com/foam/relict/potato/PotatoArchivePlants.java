package com.foam.relict.potato;

import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.world.PotatoIslandBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PotatoArchivePlants {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("relict");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("relict");
    private static final String BRICK="expired_baked_potato_brick";

    public static final DeferredBlock<Block> FRUIT=BLOCKS.registerSimpleBlock("potato_fruit",
            BlockBehaviour.Properties.of().strength(1).sound(SoundType.CROP).lightLevel(s->15));
    public static final DeferredBlock<FlowerBlock> FLOWER=BLOCKS.registerBlock("potato_flower",PotatoFlower::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION));
    public static final DeferredBlock<RotatedPillarBlock> PEDICULE=BLOCKS.registerBlock("potato_pedicule",RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().noOcclusion().noCollission().instabreak().sound(SoundType.GRASS));
    public static final DeferredBlock<Block> BUD=BLOCKS.registerBlock("potato_bud",PointedDripstoneBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.POINTED_DRIPSTONE));
    public static final DeferredBlock<FlowerPotBlock> POTTED=BLOCKS.registerBlock("potted_potato_flower",
            p->new FlowerPotBlock(()->(FlowerPotBlock)Blocks.FLOWER_POT,FLOWER,p),BlockBehaviour.Properties.ofFullCopy(Blocks.FLOWER_POT));
    public static final DeferredBlock<Block> BRICKS=BLOCKS.registerSimpleBlock(BRICK+"s",BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS));
    public static final DeferredBlock<SlabBlock> SLAB=BLOCKS.registerBlock(BRICK+"_slab",SlabBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.BRICK_SLAB));
    public static final DeferredBlock<StairBlock> STAIRS=BLOCKS.registerBlock(BRICK+"_stairs",p->new StairBlock(BRICKS.get().defaultBlockState(),p),BlockBehaviour.Properties.ofFullCopy(Blocks.BRICK_STAIRS));
    public static final DeferredBlock<WallBlock> WALL=BLOCKS.registerBlock(BRICK+"_wall",WallBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.BRICK_WALL));

    static {
        ITEMS.registerSimpleBlockItem(FRUIT,new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(1.2F).effect(()->new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON,40),1F).build()));
        java.util.List.of(FLOWER,PEDICULE,BUD,BRICKS,SLAB,STAIRS,WALL).forEach(ITEMS::registerSimpleBlockItem);
    }

    private PotatoArchivePlants(){}
    public static void register(IEventBus bus){
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(()->((FlowerPotBlock)Blocks.FLOWER_POT).addPlant(FLOWER.getId(),POTTED)));
        bus.addListener((BuildCreativeModeTabContentsEvent e)->{
            if(e.getTabKey().equals(ModCreativeTabs.POTATO.getKey()))ITEMS.getEntries().forEach(i->e.accept(i.get()));
        });
    }

    public static final class PotatoFlower extends FlowerBlock {
        public PotatoFlower(Properties p){super(MobEffects.POISON, 12F,p);}
        @Override protected boolean mayPlaceOn(BlockState s,BlockGetter l,BlockPos p){
            return s.is(PotatoIslandBlocks.PEELGRASS.get())||s.is(PotatoIslandBlocks.CORRUPTED.get())
                    ||s.is(PotatoIslandBlocks.TERRE.get())||super.mayPlaceOn(s,l,p);
        }
    }

}
