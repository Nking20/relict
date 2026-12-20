package com.foam.relict.restoration;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.*;
import net.minecraft.world.food.Foods;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.treedecorators.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

/** Independently registered Beta materials and food; no minecraft:* visual overrides. */
public final class BetaContent {
    private BetaContent(){}
    private static ResourceLocation id(String n){return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,n);}
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,RelictMod.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,RelictMod.MODID);
    public static final DeferredRegister<TreeDecoratorType<?>> DECORATORS=DeferredRegister.create(Registries.TREE_DECORATOR_TYPE,RelictMod.MODID);
    public static final DeferredHolder<SoundEvent,SoundEvent> COW_AMBIENT=SOUNDS.register("beta_cow_ambient",()->SoundEvent.createVariableRangeEvent(id("beta_cow_ambient")));
    public static final DeferredHolder<SoundEvent,SoundEvent> COW_HURT=SOUNDS.register("beta_cow_hurt",()->SoundEvent.createVariableRangeEvent(id("beta_cow_hurt")));
    public static final DeferredHolder<SoundEvent,SoundEvent> SPIDER_AMBIENT=SOUNDS.register("classic_spider_ambient",()->SoundEvent.createVariableRangeEvent(id("classic_spider_ambient")));
    public static final DeferredHolder<SoundEvent,SoundEvent> SPIDER_DEATH=SOUNDS.register("classic_spider_death",()->SoundEvent.createVariableRangeEvent(id("classic_spider_death")));
    public static final DeferredBlock<Pumpkin> PUMPKIN=BLOCKS.registerBlock("classic_pumpkin",Pumpkin::new,BlockBehaviour.Properties.ofFullCopy(Blocks.PUMPKIN));
    public static final DeferredBlock<Block> MELON=BLOCKS.registerSimpleBlock("classic_melon",BlockBehaviour.Properties.ofFullCopy(Blocks.MELON));
    public static final DeferredBlock<CarvedMelonBlock> CARVED_MELON=BLOCKS.registerBlock("carved_melon",CarvedMelonBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.MELON));
    public static final DeferredBlock<Block> LAPIS=BLOCKS.registerSimpleBlock("classic_lapis_block",BlockBehaviour.Properties.ofFullCopy(Blocks.LAPIS_BLOCK));
    public static final DeferredBlock<VineBlock> VINE=BLOCKS.registerBlock("classic_vine",VineBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.VINE));
    public static final DeferredBlock<SnowLayerBlock> SNOW=BLOCKS.registerBlock("classic_snow",ClassicSnowLayer::new,BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW));
    public static final DeferredBlock<IceBlock> ICE=BLOCKS.registerBlock("classic_ice",IceBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.ICE));
    public static final DeferredItem<Item> BEEF=ITEMS.registerSimpleItem("classic_beef",new Item.Properties().food(Foods.BEEF));
    public static final DeferredItem<Item> COOKED_BEEF=ITEMS.registerSimpleItem("classic_cooked_beef",new Item.Properties().food(Foods.COOKED_BEEF));
    public static final DeferredItem<Item> CHICKEN=ITEMS.registerSimpleItem("classic_chicken",new Item.Properties().food(Foods.CHICKEN));
    public static final DeferredItem<Item> COOKED_CHICKEN=ITEMS.registerSimpleItem("classic_cooked_chicken",new Item.Properties().food(Foods.COOKED_CHICKEN));
    public static final DeferredItem<Item> ROTTEN_FLESH=ITEMS.registerSimpleItem("classic_rotten_flesh",new Item.Properties().food(Foods.ROTTEN_FLESH));
    public static final DeferredItem<Item> PORKCHOP=ITEMS.registerSimpleItem("classic_porkchop",new Item.Properties().food(Foods.PORKCHOP));
    public static final DeferredItem<Item> COOKED_PORKCHOP=ITEMS.registerSimpleItem("classic_cooked_porkchop",new Item.Properties().food(Foods.COOKED_PORKCHOP));
    public static final DeferredItem<Item> MUTTON=ITEMS.registerSimpleItem("classic_mutton",new Item.Properties().food(Foods.MUTTON));
    public static final DeferredItem<Item> COOKED_MUTTON=ITEMS.registerSimpleItem("classic_cooked_mutton",new Item.Properties().food(Foods.COOKED_MUTTON));
    public static final DeferredItem<Item> MELON_SLICE=ITEMS.registerSimpleItem("classic_melon_slice",new Item.Properties().food(Foods.MELON_SLICE));
    public static final DeferredHolder<Feature<?>,GourdPatch> GOURDS=FEATURES.register("old_gourd_patch",GourdPatch::new);
    public static final DeferredHolder<Feature<?>,SnowSurface> SNOW_SURFACE=FEATURES.register("old_snow_surface",SnowSurface::new);
    public static final DeferredHolder<TreeDecoratorType<?>,TreeDecoratorType<Vines>> VINES=DECORATORS.register("old_tree_vines",()->new TreeDecoratorType<>(Vines.CODEC));
    static{for(var b:java.util.List.of(PUMPKIN,MELON,CARVED_MELON,LAPIS,VINE,SNOW,ICE))ITEMS.registerSimpleBlockItem(b);}
    public static void register(IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);SOUNDS.register(bus);FEATURES.register(bus);DECORATORS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(ModCreativeTabs.MAIN.getKey()))ITEMS.getEntries().forEach(i->e.accept(i.get()));});
    }
    /** Full classic snow supports another classic snow layer just as eight vanilla layers do. */
    private static final class ClassicSnowLayer extends SnowLayerBlock {
        ClassicSnowLayer(Properties properties) { super(properties); }
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos at) {
            var below=level.getBlockState(at.below());
            return (below.is(this) && below.getValue(LAYERS)==8) || super.canSurvive(state,level,at);
        }
    }

    /** Early pumpkins already had a carved face. No modern golem summoning hook. */
    public static final class Pumpkin extends HorizontalDirectionalBlock {
        public Pumpkin(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
        @Override protected MapCodec<Pumpkin> codec(){return simpleCodec(Pumpkin::new);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
        @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
        @Override protected BlockState mirror(BlockState s,Mirror m){return rotate(s,m.getRotation(s.getValue(FACING)));}
    }
    public static final class GourdPatch extends Feature<BlockStateConfiguration> {
        public GourdPatch(){super(BlockStateConfiguration.CODEC);}
        @Override public boolean place(FeaturePlaceContext<BlockStateConfiguration> c){
            boolean any=false;var l=c.level();var r=c.random();
            for(int i=0;i<16;i++){
                int x=c.origin().getX()+r.nextInt(13)-6,z=c.origin().getZ()+r.nextInt(13)-6;
                var p=new BlockPos(x,l.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x,z),z);var soil=l.getBlockState(p.below());
                if(!l.isEmptyBlock(p)||!(soil.is(ModBlocks.GRASS_BLOCK.get())||soil.is(ModBlocks.DIRT.get())))continue;
                var state=c.config().state;if(state.hasProperty(Pumpkin.FACING))state=state.setValue(Pumpkin.FACING,Direction.from2DDataValue(r.nextInt(4)));
                l.setBlock(p,state,2);any=true;
            }
            return any;
        }
    }
    /** Same surface-only freeze/snow pass as vanilla, using independent historical blocks. */
    public static final class SnowSurface extends Feature<NoneFeatureConfiguration> {
        public SnowSurface(){super(NoneFeatureConfiguration.CODEC);}
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
            var level=c.level();
            for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                int wx=c.origin().getX()+x,wz=c.origin().getZ()+z;
                var top=new BlockPos(wx,level.getHeight(Heightmap.Types.MOTION_BLOCKING,wx,wz),wz);
                var below=top.below();var biome=level.getBiome(top).value();
                if(biome.shouldFreeze(level,below,false))level.setBlock(below,ICE.get().defaultBlockState(),2);
                if(biome.shouldSnow(level,top)){
                    level.setBlock(top,SNOW.get().defaultBlockState(),2);
                    var soil=level.getBlockState(below);
                    if(soil.hasProperty(SnowyDirtBlock.SNOWY))level.setBlock(below,soil.setValue(SnowyDirtBlock.SNOWY,true),2);
                }
            }
            return true;
        }
    }
    /** One quarter of oak trees, not every tree; own harvestable/climbable vine ID. */
    public static final class Vines extends TreeDecorator {
        public static final MapCodec<Vines> CODEC=MapCodec.unit(Vines::new);
        @Override protected TreeDecoratorType<?> type(){return VINES.get();}
        private static net.minecraft.world.level.block.state.properties.BooleanProperty face(Direction d){return switch(d){case NORTH->VineBlock.NORTH;case EAST->VineBlock.EAST;case SOUTH->VineBlock.SOUTH;case WEST->VineBlock.WEST;default->VineBlock.UP;};}
        @Override public void place(Context c){
            if(c.random().nextInt(4)!=0)return;
            for(var log:c.logs())for(var d:Direction.Plane.HORIZONTAL){var p=log.relative(d);
                if(c.random().nextInt(5)==0&&c.isAir(p))c.setBlock(p,VINE.get().defaultBlockState().setValue(face(d.getOpposite()),true));}
            for(var leaf:c.leaves())for(var d:Direction.Plane.HORIZONTAL){
                if(c.random().nextInt(12)!=0)continue;var p=leaf.relative(d);var state=VINE.get().defaultBlockState().setValue(face(d.getOpposite()),true);
                int length=1+c.random().nextInt(4);
                for(int i=0;i<length&&c.isAir(p);i++,p=p.below())c.setBlock(p,state);
            }
        }
    }
}
