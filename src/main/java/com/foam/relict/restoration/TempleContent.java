package com.foam.relict.restoration;

import com.foam.relict.RelictMod;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.registry.ModCreativeTabs;
import net.minecraft.core.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

/** Independent classic temple palette; never globally reskins vanilla blocks. */
public final class TempleContent {
    private TempleContent(){}
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredBlock<Block> CUT=BLOCKS.registerSimpleBlock("classic_cut_sandstone",BlockBehaviour.Properties.ofFullCopy(Blocks.CUT_SANDSTONE));
    public static final DeferredBlock<Block> CHISELED=BLOCKS.registerSimpleBlock("classic_chiseled_sandstone",BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_SANDSTONE));
    public static final DeferredBlock<StairBlock> STAIRS=BLOCKS.registerBlock("classic_sandstone_stairs",p->new StairBlock(ClassicExpansion.SANDSTONE.get().defaultBlockState(),p),BlockBehaviour.Properties.ofFullCopy(Blocks.SANDSTONE_STAIRS));
    public static final DeferredBlock<ClassicTnt> TNT=BLOCKS.registerBlock("classic_tnt",ClassicTnt::new,BlockBehaviour.Properties.ofFullCopy(Blocks.TNT));
    static{
        for(var b:java.util.List.of(CUT,CHISELED,STAIRS,TNT))ITEMS.registerSimpleBlockItem(b);
        var plate=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"classic_stone_pressure_plate");
        BLOCKS.addAlias(plate,net.minecraft.resources.ResourceLocation.withDefaultNamespace("stone_pressure_plate"));
        ITEMS.addAlias(plate,net.minecraft.resources.ResourceLocation.withDefaultNamespace("stone_pressure_plate"));
        for(var color:java.util.List.of("orange","blue")){
            var old=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"classic_"+color+"_wool");
            var replacement=net.minecraft.resources.ResourceLocation.withDefaultNamespace(color+"_wool");
            BLOCKS.addAlias(old,replacement);ITEMS.addAlias(old,replacement);
        }
    }
    public static void register(IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(ModCreativeTabs.MAIN.getKey()))ITEMS.getEntries().forEach(i->e.accept(i.get()));});}
    public static final class ClassicTnt extends TntBlock {
        public ClassicTnt(Properties p){super(p);}
        @Override public void onCaughtFire(BlockState state,Level level,BlockPos pos,Direction face,LivingEntity igniter){
            if(!level.isClientSide){var tnt=new PrimedTnt(level,pos.getX()+.5,pos.getY(),pos.getZ()+.5,igniter);tnt.setBlockState(defaultBlockState());level.addFreshEntity(tnt);level.playSound(null,tnt.getX(),tnt.getY(),tnt.getZ(),SoundEvents.TNT_PRIMED,SoundSource.BLOCKS,1F,1F);level.gameEvent(igniter,GameEvent.PRIME_FUSE,pos);}
        }
        @Override public void wasExploded(Level level,BlockPos pos,Explosion explosion){
            if(!level.isClientSide){var tnt=new PrimedTnt(level,pos.getX()+.5,pos.getY(),pos.getZ()+.5,explosion.getIndirectSourceEntity());tnt.setBlockState(defaultBlockState());int fuse=tnt.getFuse();tnt.setFuse(level.random.nextInt(fuse/4)+fuse/8);level.addFreshEntity(tnt);}
        }
    }
}
