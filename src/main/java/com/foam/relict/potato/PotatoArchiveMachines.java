package com.foam.relict.potato;

import com.foam.relict.RelictMod;
import com.foam.relict.mixin.ExperienceOrbCountAccessor;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.registry.ModItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Small 1.21.1 production blocks adapted from the 24w14potato snapshot. */
public final class PotatoArchiveMachines {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,RelictMod.MODID);
    private static final DeferredHolder<SoundEvent,SoundEvent> CRUNCH=SOUNDS.register("item.potato.chips",()->SoundEvent.createVariableRangeEvent(PotatoAdventure.id("item.potato.chips")));
    private static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RelictMod.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RelictMod.MODID);
    public static final int EXPERIENCE_LIMIT = 1000;
    public static final TagKey<Item> POISONOUS_POTATOES = TagKey.create(Registries.ITEM, PotatoAdventure.id("potato_cutter_input"));
    public static final TagKey<Item> FRYABLE_PEELS = TagKey.create(Registries.ITEM, PotatoAdventure.id("fryable_potato_peels"));

    public static final DeferredBlock<FryingTable> FRYING_TABLE = BLOCKS.registerBlock("frying_table", FryingTable::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.CAMPFIRE).lightLevel(s -> s.getValue(CampfireBlock.LIT) ? 9 : 0));
    public static final DeferredBlock<Cutter> CUTTER = BLOCKS.registerBlock("poisonous_potato_cutter", Cutter::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONECUTTER));
    public static final DeferredBlock<Battery> BATTERY = BLOCKS.registerBlock("potato_battery", Battery::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.DAYLIGHT_DETECTOR));
    public static final DeferredBlock<Brain> BIG_BRAIN = BLOCKS.registerBlock("big_brain", Brain::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.BRAIN_CORAL_BLOCK).noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrainStore>> BRAIN_TILE = TILES.register("big_brain",
            () -> BlockEntityType.Builder.of(BrainStore::new, BIG_BRAIN.get()).build(null));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED_XP =
            COMPONENTS.registerComponentType("potato_stored_experience", b -> b.persistent(Codec.intRange(1, EXPERIENCE_LIMIT))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredItem<Item> SLICES = ITEMS.registerItem("poisonous_potato_slices", CrunchyFood::new, food(1, .6F));
    public static final DeferredItem<Item> STICKS = ITEMS.registerItem("poisonous_potato_sticks", CrunchyFood::new, food(1, .6F));
    public static final DeferredItem<Item> CHIPS = ITEMS.registerItem("poisonous_potato_chips", CrunchyFood::new, food(8, .6F));
    public static final DeferredItem<Item> FRIES = ITEMS.registerItem("poisonous_potato_fries", CrunchyFood::new, food(10, .6F));
    public static final DeferredItem<Item> HASH_BROWNS = ITEMS.registerSimpleItem("hash_browns", food(2, .6F));
    public static final DeferredItem<KnowledgePotato> KNOWLEDGE = ITEMS.registerItem("potato_of_knowledge", KnowledgePotato::new);

    private PotatoArchiveMachines() {}

    private static Item.Properties food(int points,float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(points).saturationModifier(saturation).build());
    }
    private static final class CrunchyFood extends Item {
        CrunchyFood(Properties properties) { super(properties); }
        @Override public SoundEvent getEatingSound() { return CRUNCH.get(); }
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); TILES.register(bus); COMPONENTS.register(bus); SOUNDS.register(bus);
        for (var block : List.of(FRYING_TABLE, CUTTER, BATTERY, BIG_BRAIN)) ITEMS.registerSimpleBlockItem(block);
        // The snapshot used campfire slot timing and item display. Keep vanilla's persistence, sync and rendering.
        bus.addListener((BlockEntityTypeAddBlocksEvent event) -> event.modify(BlockEntityType.CAMPFIRE, FRYING_TABLE.get()));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(ModCreativeTabs.POTATO.getKey())) ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        });
    }

    public static final class FryingTable extends CampfireBlock {
        private static final MapCodec<CampfireBlock> CODEC = simpleCodec(FryingTable::new);
        private static final VoxelShape SHAPE = box(0, 0, 0, 16, 15, 16);
        FryingTable(Properties properties) { super(false, 0, properties); }
        @Override public MapCodec<CampfireBlock> codec() { return CODEC; }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
        @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Items.POTATO) && !stack.is(ModItems.POTATO.get()) && !stack.is(FRYABLE_PEELS)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
    }

    public static final class Cutter extends HorizontalDirectionalBlock {
        private static final MapCodec<Cutter> CODEC = simpleCodec(Cutter::new);
        private static final VoxelShape SHAPE = box(0, 0, 0, 16, 9, 16);
        Cutter(Properties properties) { super(properties); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
        @Override public MapCodec<Cutter> codec() { return CODEC; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
        @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING,rotation.rotate(state.getValue(FACING))); }
        @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACING); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
        @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(POISONOUS_POTATOES)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide) {
                stack.consume(1, player);
                var result = new ItemStack(hit.getDirection() == Direction.UP ? SLICES.get() : STICKS.get());
                if (!player.addItem(result)) player.drop(result, false);
                level.playSound(null, pos, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, .65F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("block.relict.poisonous_potato_cutter.hint"),true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static final class Battery extends Block {
        public static final BooleanProperty INVERTED = BooleanProperty.create("inverted");
        private static final MapCodec<Battery> CODEC = simpleCodec(Battery::new);
        private static final VoxelShape SHAPE = box(0, 0, 0, 16, 6, 16);
        Battery(Properties properties) { super(properties); registerDefaultState(stateDefinition.any().setValue(INVERTED,false)); }
        @Override public MapCodec<Battery> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(INVERTED); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
        @Override protected boolean isSignalSource(BlockState state) { return true; }
        @Override protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return state.getValue(INVERTED) ? 15 : 0; }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                var next=state.cycle(INVERTED);
                level.setBlock(pos,next,Block.UPDATE_ALL);
                if (next.getValue(INVERTED)) level.scheduleTick(pos,this,10);
                level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .5F, next.getValue(INVERTED) ? .65F : .5F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState previous,boolean moving) {
            super.onPlace(state,level,pos,previous,moving);
            if (!level.isClientSide && state.getValue(INVERTED)) level.scheduleTick(pos,this,10);
        }
        @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random) {
            if (!state.getValue(INVERTED)) return;
            double x=pos.getX(), y=pos.getY()+.375, z=pos.getZ();
            var top=new AABB(x,y-.02,z,x+1,y+.08,z+1);
            for (var living:level.getEntitiesOfClass(LivingEntity.class,top,e->e.isAlive() && Math.abs(e.getY()-y)<.08)) {
                if (living.hurt(level.damageSources().lightningBolt(),1.0F)) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK,living.getX(),living.getY()+.2,living.getZ(),4,.15,.15,.15,.03);
                }
            }
            level.scheduleTick(pos,this,10);
        }
        @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random) {
            if (state.getValue(INVERTED) && random.nextInt(8)==0) level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                    pos.getX()+.16+random.nextDouble()*.68,pos.getY()+.38,pos.getZ()+.16+random.nextDouble()*.68,0,.025,0);
        }
    }

    public static final class Brain extends BaseEntityBlock {
        private static final MapCodec<Brain> CODEC = simpleCodec(Brain::new);
        private static final VoxelShape SHAPE=net.minecraft.world.phys.shapes.Shapes.or(box(6,0,6,10,5,10),box(1,5,1,15,15,15));
        Brain(Properties properties) { super(properties); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH)); }
        @Override public MapCodec<Brain> codec() { return CODEC; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,context.getHorizontalDirection().getOpposite()); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(BlockStateProperties.HORIZONTAL_FACING); }
        @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING))); }
        @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING))); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
        @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
        @Override public BrainStore newBlockEntity(BlockPos pos, BlockState state) { return new BrainStore(pos,state); }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
            return level.isClientSide ? null : createTickerHelper(type,BRAIN_TILE.get(),BrainStore::tick);
        }
        @Override protected List<ItemStack> getDrops(BlockState state,LootParams.Builder context) {
            var normal=super.getDrops(state,context);
            if (!(context.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BrainStore store) || store.experience<=0) return normal;
            var drops=new ArrayList<>(normal);
            for (int left=store.experience;left>0;left-=EXPERIENCE_LIMIT) drops.add(knowledge(Math.min(EXPERIENCE_LIMIT,left)));
            return drops;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof BrainStore store) {
                player.displayClientMessage(Component.translatable("block.relict.big_brain.stored",store.experience,EXPERIENCE_LIMIT),true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static final class BrainStore extends BlockEntity {
        // A single orb value may spill past the first pod boundary. Keep the excess until it is delivered.
        private int experience;
        BrainStore(BlockPos pos,BlockState state) { super(BRAIN_TILE.get(),pos,state); }
        public int storedExperience() { return experience; }
        static void tick(Level level, BlockPos pos, BlockState state, BrainStore store) {
            if (level.getGameTime()%5!=0) return;
            if (store.experience>=EXPERIENCE_LIMIT) {
                store.experience-=EXPERIENCE_LIMIT;
                boolean sent=false;
                try { sent=dropPod(level,pos,EXPERIENCE_LIMIT); }
                finally {
                    if (!sent) store.experience+=EXPERIENCE_LIMIT;
                    store.setChanged();
                }
                return;
            }
            var target=Vec3.atCenterOf(pos).add(0,.3,0);
            for(var orb:level.getEntitiesOfClass(ExperienceOrb.class,new AABB(pos).inflate(4.5),Entity::isAlive)) {
                if (store.experience>=EXPERIENCE_LIMIT) break;
                var delta=target.subtract(orb.position());
                if (delta.lengthSqr()>.72*.72) {
                    orb.setDeltaMovement(orb.getDeltaMovement().scale(.72).add(delta.normalize().scale(.13)));
                    continue;
                }
                int value=orb.getValue();
                if (value<=0) continue;
                var counted=(ExperienceOrbCountAccessor)orb;
                int count=counted.relict$getCount();
                if (count<=0) continue;
                int units=Math.min(count,1+(EXPERIENCE_LIMIT-1-store.experience)/value);
                counted.relict$setCount(count-units);
                if (count==units) orb.discard();
                store.experience+=value*units;
                store.setChanged();
            }
        }
        private static boolean dropPod(Level level,BlockPos pos,int amount) {
            if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)) return false;
            var pod = new ItemEntity(level,pos.getX()+.5,pos.getY()+1.05,pos.getZ()+.5,knowledge(amount));
            pod.setDefaultPickUpDelay();
            return level.addFreshEntity(pod);
        }
        @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registry) {
            super.saveAdditional(tag,registry);
            tag.putInt("Experience",experience);
        }
        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registry) {
            super.loadAdditional(tag,registry);
            // Orb values are signed shorts on disk. This bound also prevents corrupt saves from producing unbounded items.
            experience=Math.clamp(tag.getInt("Experience"),0,EXPERIENCE_LIMIT+Short.MAX_VALUE-1);
        }
    }

    public static ItemStack knowledge(int points) {
        var stack=new ItemStack(KNOWLEDGE.get());
        if (points>0) stack.set(STORED_XP.get(),Math.min(EXPERIENCE_LIMIT,points));
        return stack;
    }

    public static final class KnowledgePotato extends Item {
        KnowledgePotato(Properties properties) { super(properties); }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
            var held=player.getItemInHand(hand);
            if (held.getOrDefault(STORED_XP.get(),0)<=0) return InteractionResultHolder.pass(held);
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(held);
        }
        @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.EAT; }
        @Override public int getUseDuration(ItemStack stack,LivingEntity living) { return 32; }
        @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity living) {
            int points=stack.getOrDefault(STORED_XP.get(),0);
            if (!level.isClientSide && living instanceof Player player && points>0) {
                // One per consumed item (including creative); may stack only with the same component value.
                stack.shrink(1);
                player.giveExperiencePoints(points);
                player.awardStat(Stats.ITEM_USED.get(this));
                level.playSound(null,player.blockPosition(),SoundEvents.PLAYER_LEVELUP,SoundSource.PLAYERS,.4F,1.3F);
            }
            return stack;
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext c,List<Component> lines,TooltipFlag flags) {
            lines.add(Component.translatable("item.relict.potato_of_knowledge.xp",stack.getOrDefault(STORED_XP.get(),0)).withStyle(ChatFormatting.GREEN));
        }
    }
}
