package com.foam.relict.expansion;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.resources.*;
import net.minecraft.sounds.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.registries.*;

/** All legacy appearance is owned by relict:* entries; never replace minecraft:* assets. */
public final class ClassicExpansion {
    private ClassicExpansion(){}
    public static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,name);}
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,RelictMod.MODID);
    public static final DeferredRegister<ArmorMaterial> MATERIALS=DeferredRegister.create(Registries.ARMOR_MATERIAL,RelictMod.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,RelictMod.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,RelictMod.MODID);
    public static final DeferredHolder<SoundEvent,SoundEvent> DOOR_OPEN=SOUNDS.register("classic_door_open",()->SoundEvent.createVariableRangeEvent(id("classic_door_open")));
    public static final DeferredHolder<SoundEvent,SoundEvent> DOOR_CLOSE=SOUNDS.register("classic_door_close",()->SoundEvent.createVariableRangeEvent(id("classic_door_close")));
    private static BlockSetType doorType;
    public static BlockSetType doorType(){
        if(doorType==null){var t=BlockSetType.OAK;doorType=BlockSetType.register(new BlockSetType("relict:classic_oak",t.canOpenByHand(),t.canOpenByWindCharge(),t.canButtonBeActivatedByArrows(),t.pressurePlateSensitivity(),t.soundType(),DOOR_CLOSE.get(),DOOR_OPEN.get(),t.trapdoorClose(),t.trapdoorOpen(),t.pressurePlateClickOff(),t.pressurePlateClickOn(),t.buttonClickOff(),t.buttonClickOn()));}
        return doorType;
    }
    public static final DeferredBlock<Block> BRICKS=BLOCKS.registerSimpleBlock("classic_bricks",BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS));
    public static final List<DeferredBlock<Block>> ANCIENT_BRICKS = List.of(
            BLOCKS.registerSimpleBlock("ancient_bricks_1", BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS)),
            BLOCKS.registerSimpleBlock("ancient_bricks_2", BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS)),
            BLOCKS.registerSimpleBlock("ancient_bricks_3", BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS)),
            BLOCKS.registerSimpleBlock("ancient_bricks_4", BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS)));
    public static final DeferredBlock<Block> SANDSTONE=BLOCKS.registerSimpleBlock("classic_sandstone",BlockBehaviour.Properties.ofFullCopy(Blocks.SANDSTONE));
    public static final DeferredBlock<SlabBlock> SANDSTONE_SLAB=BLOCKS.registerBlock("classic_sandstone_slab",SlabBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.SANDSTONE_SLAB));
    public static final DeferredBlock<Block> OBSIDIAN=BLOCKS.registerSimpleBlock("classic_obsidian",BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN));
    public static final DeferredBlock<OldSugarCaneBlock> SUGAR_CANE=BLOCKS.registerBlock("classic_sugar_cane",OldSugarCaneBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.SUGAR_CANE));
    public static final DeferredBlock<RotatedPillarBlock> BIRCH_LOG=BLOCKS.registerBlock("classic_birch_log",RotatedPillarBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_LOG));
    public static final DeferredBlock<LeavesBlock> BIRCH_LEAVES=BLOCKS.registerBlock("classic_birch_leaves",LeavesBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_LEAVES));
    public static final DeferredBlock<RotatedPillarBlock> SPRUCE_LOG = BLOCKS.registerBlock("classic_spruce_log",
            properties -> new RotatedPillarBlock(properties) {
                @Override
                public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
                    if (ability == ItemAbilities.AXE_STRIP && context.getItemInHand().canPerformAction(ability)) {
                        return Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(AXIS, state.getValue(AXIS));
                    }
                    return super.getToolModifiedState(state, context, ability, simulate);
                }
            }, BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LOG));
    public static final DeferredBlock<LeavesBlock> SPRUCE_LEAVES = BLOCKS.registerBlock("classic_spruce_leaves",
            LeavesBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LEAVES));
    private static final TreeGrower SPRUCE_GROWER = new TreeGrower("relict:classic_spruce", Optional.empty(),
            Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, id("classic_spruce"))), Optional.empty());
    public static final DeferredBlock<SaplingBlock> SPRUCE_SAPLING = BLOCKS.registerBlock("classic_spruce_sapling",
            properties -> new SaplingBlock(SPRUCE_GROWER, properties), BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_SAPLING));
    public static final DeferredBlock<DeadBushBlock> OLD_SHRUB = BLOCKS.registerBlock("old_shrub",
            properties -> new DeadBushBlock(properties) {
                @Override
                protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
                    return state.is(ModBlocks.GRASS_BLOCK.get()) || state.is(ModBlocks.DIRT.get())
                            || state.is(ModBlocks.SAND.get()) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                            || super.mayPlaceOn(state, level, pos);
                }
            }, BlockBehaviour.Properties.ofFullCopy(Blocks.DEAD_BUSH));
    private static final TreeGrower BIRCH_GROWER=new TreeGrower("relict:classic_birch",Optional.empty(),Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE,id("classic_birch"))),Optional.empty());
    public static final DeferredBlock<SaplingBlock> BIRCH_SAPLING=BLOCKS.registerBlock("classic_birch_sapling",p->new SaplingBlock(BIRCH_GROWER,p){
        @Override protected boolean mayPlaceOn(BlockState s,net.minecraft.world.level.BlockGetter l,net.minecraft.core.BlockPos pos){return s.is(ModBlocks.GRASS_BLOCK.get())||s.is(ModBlocks.DIRT.get())||super.mayPlaceOn(s,l,pos);}
    },BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_SAPLING));
    public static final DeferredBlock<ClassicSpawnerBlock> SPAWNER=BLOCKS.registerBlock("classic_spawner",ClassicSpawnerBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.SPAWNER));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<ClassicSpawnerBlock.Entity>> SPAWNER_ENTITY=BLOCK_ENTITIES.register("classic_spawner",()->BlockEntityType.Builder.of(ClassicSpawnerBlock.Entity::new,SPAWNER.get()).build(null));
    public static final DeferredHolder<Feature<?>,OldDungeonFeature> DUNGEON=FEATURES.register("old_dungeon",OldDungeonFeature::new);
    public static final DeferredHolder<Feature<?>,OldLandscapeFeatures.Reeds> REEDS=FEATURES.register("old_reeds",OldLandscapeFeatures.Reeds::new);
    public static final DeferredHolder<Feature<?>,OldLandscapeFeatures.DesertWell> WELL=FEATURES.register("old_desert_well",OldLandscapeFeatures.DesertWell::new);
    public static final DeferredHolder<Feature<?>, DesertOasisFeature> OASIS =
            FEATURES.register("desert_oasis", DesertOasisFeature::new);
    public static final Map<String,DeferredHolder<ArmorMaterial,ArmorMaterial>> ARMOR_MATERIALS=new LinkedHashMap<>();
    public static final Map<String,DeferredItem<ArmorItem>> ARMOR=new LinkedHashMap<>();
    static {
        for(var b:List.of(BRICKS,BIRCH_LOG,BIRCH_LEAVES,BIRCH_SAPLING,SPAWNER,SANDSTONE,SANDSTONE_SLAB,OBSIDIAN,SUGAR_CANE,OLD_SHRUB))ITEMS.registerSimpleBlockItem(b);
        for (var bricks : ANCIENT_BRICKS) ITEMS.registerSimpleBlockItem(bricks);
        ITEMS.registerSimpleBlockItem(SPRUCE_LOG);
        ITEMS.registerSimpleBlockItem(SPRUCE_LEAVES);
        ITEMS.registerSimpleBlockItem(SPRUCE_SAPLING);
        String[] names={"leather","studded","chainmail","iron","gold","diamond"};int[][] defense={{1,2,3,1},{1,3,4,2},{1,4,5,2},{2,5,6,2},{1,3,5,2},{3,6,8,3}};
        int[] durability={5,10,15,15,7,33},enchant={15,13,12,9,25,10};
        for(int i=0;i<names.length;i++){
            final int n=i;String material=names[i];
            var holder=MATERIALS.register("classic_"+material,()->new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS,defense[n][0],ArmorItem.Type.LEGGINGS,defense[n][1],ArmorItem.Type.CHESTPLATE,defense[n][2],ArmorItem.Type.HELMET,defense[n][3]),enchant[n],SoundEvents.ARMOR_EQUIP_GENERIC,
                    ()->switch(material){case "leather"->Ingredient.of(Items.LEATHER);case "studded"->Ingredient.of(Items.LEATHER, ModItems.IRON_INGOT.get());case "gold"->Ingredient.of(ModItems.GOLD_INGOT.get());case "diamond"->Ingredient.of(ModItems.DIAMOND.get());case "iron"->Ingredient.of(ModItems.IRON_INGOT.get());default->Ingredient.of(Items.IRON_INGOT,ModItems.IRON_INGOT.get());},
                    List.of(new ArmorMaterial.Layer(id("classic_"+material))),0,0));
            ARMOR_MATERIALS.put(material,holder);
            for(var type:List.of(ArmorItem.Type.HELMET,ArmorItem.Type.CHESTPLATE,ArmorItem.Type.LEGGINGS,ArmorItem.Type.BOOTS)){
                String key="classic_"+material+"_"+type.getName();ARMOR.put(key,ITEMS.register(key,()->new ArmorItem(holder,type,new Item.Properties().durability(type.getDurability(durability[n])))));
            }
        }
    }
    public static void register(IEventBus bus){
        ClassicFluids.register(bus);
        SOUNDS.register(bus);MATERIALS.register(bus);BLOCKS.register(bus);ITEMS.register(bus);FEATURES.register(bus);BLOCK_ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(ModCreativeTabs.MAIN.getKey()))ITEMS.getEntries().forEach(item->e.accept(item.get()));});
    }
}
