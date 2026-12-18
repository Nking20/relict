package com.foam.relict.world;

import com.foam.relict.registry.ModItems;
import com.foam.relict.RelictMod;
import com.foam.relict.prim.SouvenirBlock;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.block.OldCrops;
import com.foam.relict.potato.PotatoMobs;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PotatoIslandBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);

    public static final DeferredBlock<Block> POTONE = BLOCKS.registerSimpleBlock("potone",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> TERRE = BLOCKS.registerSimpleBlock("terre_de_pomme",
            BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT));
    public static final DeferredBlock<Block> PEELGRASS = BLOCKS.registerSimpleBlock("peelgrass_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK));
    public static final DeferredBlock<Block> CORRUPTED = BLOCKS.registerSimpleBlock("corrupted_peelgrass_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK));
    public static final DeferredBlock<RotatedPillarBlock> STEM = BLOCKS.registerBlock("potato_stem",
            RotatedPillarBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG));
    public static final DeferredBlock<LeavesBlock> LEAVES = BLOCKS.registerBlock("potato_leaves",
            LeavesBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final DeferredBlock<Block> SPROUTS = BLOCKS.registerBlock("potato_sprouts",
            Sprouts::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS));
    public static final DeferredBlock<Block> ROOTS = BLOCKS.registerBlock("strong_roots", StrongRoots::new,
            BlockBehaviour.Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.GRASS));
    public static final DeferredBlock<Block> BRICKS = BLOCKS.registerSimpleBlock("baked_potato_bricks",
            BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS));
    public static final DeferredBlock<Block> GRAVTATER = BLOCKS.registerSimpleBlock("gravtater",
            BlockBehaviour.Properties.ofFullCopy(Blocks.SANDSTONE));
    public static final DeferredBlock<DirtPathBlock> PATH = BLOCKS.registerBlock("poison_path",
            PotatoPath::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT_PATH));
    public static final DeferredBlock<OldCrops.Farmland> FARMLAND = BLOCKS.registerBlock("poison_farmland",
            OldCrops.Farmland::new, BlockBehaviour.Properties.ofFullCopy(Blocks.FARMLAND));
    public static final DeferredBlock<Block> GRAY_PEELS = peel("gray_potato_peels_block");
    public static final DeferredBlock<Block> GREEN_PEELS = peel("green_potato_peels_block");
    public static final DeferredBlock<Block> LIME_PEELS = peel("lime_potato_peels_block");
    public static final DeferredBlock<Block> VICIOUS = BLOCKS.registerBlock("vicious_potato",
            ViciousPotato::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PUMPKIN).randomTicks());
    public static final DeferredBlock<SouvenirBlock> POTATO_MOAI = BLOCKS.registerBlock("potato_moai",
            SouvenirBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion());
    public static final DeferredBlock<SouvenirBlock> CORRUPTED_POTATO_MOAI = BLOCKS.registerBlock("corrupted_potato_moai",
            SouvenirBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion());
    public static final DeferredBlock<SouvenirBlock> BAKED_POTATO_MOAI = BLOCKS.registerBlock("baked_potato_moai",
            SouvenirBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion());
    public static final DeferredBlock<SouvenirBlock> GOLDEN_POTATO_MOAI = BLOCKS.registerBlock("golden_potato_moai",
            SouvenirBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion());

    private static DeferredBlock<Block> peel(String id) {
        return BLOCKS.registerSimpleBlock(id, BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA));
    }

    static {
        for (var block : List.of(POTONE, TERRE, PEELGRASS, CORRUPTED, STEM, LEAVES, SPROUTS, ROOTS, BRICKS,
                GRAVTATER, PATH, FARMLAND, GRAY_PEELS, GREEN_PEELS, LIME_PEELS, VICIOUS, POTATO_MOAI,
                CORRUPTED_POTATO_MOAI, BAKED_POTATO_MOAI, GOLDEN_POTATO_MOAI)) {
            ITEMS.registerSimpleBlockItem(block);
        }
    }

    private PotatoIslandBlocks() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(ModCreativeTabs.POTATO.getKey())) {
                ITEMS.getEntries().forEach(item -> event.accept(item.get()));
            }
        });
    }

    private static final class PotatoPath extends DirtPathBlock {
        private static final MapCodec<DirtPathBlock> CODEC = simpleCodec(PotatoPath::new);

        private PotatoPath(BlockBehaviour.Properties properties) { super(properties); }

        @Override public MapCodec<DirtPathBlock> codec() { return CODEC; }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            var state = defaultBlockState();
            var level = context.getLevel();
            var pos = context.getClickedPos();
            return state.canSurvive(level, pos) ? state : pushEntitiesUp(state, TERRE.get().defaultBlockState(), level, pos);
        }

        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            var dirt = pushEntitiesUp(state, TERRE.get().defaultBlockState(), level, pos);
            level.setBlockAndUpdate(pos, dirt);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(dirt));
        }
    }

    private static final class StrongRoots extends Block {
        private static final MapCodec<StrongRoots> CODEC = simpleCodec(StrongRoots::new);

        private StrongRoots(BlockBehaviour.Properties properties) {
            super(properties);
            var initial = stateDefinition.any();
            for (var side : Direction.Plane.HORIZONTAL) {
                initial = initial.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), false);
            }
            registerDefaultState(initial);
        }

        @Override protected MapCodec<StrongRoots> codec() { return CODEC; }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            for (var side : Direction.Plane.HORIZONTAL) builder.add(PipeBlock.PROPERTY_BY_DIRECTION.get(side));
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            var state = defaultBlockState();
            for (var side : Direction.Plane.HORIZONTAL) {
                var neighbor = context.getLevel().getBlockState(context.getClickedPos().relative(side));
                state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), neighbor.is(this));
            }
            return state;
        }

        @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                                   BlockPos pos, BlockPos neighborPos) {
            if (!side.getAxis().isHorizontal()) return state;
            return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), neighbor.is(this));
        }

        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return reorient(state, rotation::rotate);
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            return reorient(state, mirror::mirror);
        }

        private BlockState reorient(BlockState state, java.util.function.UnaryOperator<Direction> transform) {
            var result = state;
            for (var side : Direction.Plane.HORIZONTAL) {
                result = result.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(transform.apply(side)),
                        state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)));
            }
            return result;
        }
    }

    private static final class Sprouts extends BushBlock implements BonemealableBlock {
        private static final MapCodec<Sprouts> CODEC = simpleCodec(Sprouts::new);

        private Sprouts(BlockBehaviour.Properties properties) { super(properties); }

        @Override protected MapCodec<Sprouts> codec() { return CODEC; }

        @Override protected boolean mayPlaceOn(BlockState below, BlockGetter level, BlockPos pos) {
            return below.is(PEELGRASS.get()) || below.is(CORRUPTED.get()) || below.is(TERRE.get())
                    || super.mayPlaceOn(below, level, pos);
        }

        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) { return true; }
        @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
            return random.nextFloat() < 0.45F;
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                    .get(com.foam.relict.potato.PotatoAdventure.id("potato_region_tree"));
            if (feature == null) return;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (!feature.place(level, level.getChunkSource().getGenerator(), random, pos)) {
                level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static final class ViciousPotato extends Block {
        private ViciousPotato(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.ENABLED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.ENABLED);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            fire(state, level, pos, random);
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source, BlockPos neighbor, boolean moving) {
            if (level instanceof ServerLevel server && level.hasNeighborSignal(pos)) fire(state, server, pos, server.random);
        }

        private void fire(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(BlockStateProperties.ENABLED)) return;
            if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
            var candidates = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(8),
                    living -> living.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(living));
            if (candidates.isEmpty()) return;
            var target = candidates.get(random.nextInt(candidates.size()));
            var offset = target.getEyePosition().subtract(Vec3.atCenterOf(pos)).normalize();
            var muzzle = Vec3.atCenterOf(pos).add(offset.scale(0.65));
            var shot = new Snowball(level, muzzle.x, muzzle.y, muzzle.z);
            shot.setItem(new ItemStack(ModItems.POISONOUS_POTATO.get()));
            shot.addTag(PotatoMobs.VICIOUS_SHOT);
            shot.shoot(offset.x, offset.y, offset.z, 0.65F, 0.0F);
            if (level.addFreshEntity(shot)) {
                level.setBlock(pos, state.setValue(BlockStateProperties.ENABLED, true), Block.UPDATE_CLIENTS);
                level.scheduleTick(pos, this, 20 + random.nextInt(100));
            }
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            level.setBlock(pos, state.setValue(BlockStateProperties.ENABLED, false), Block.UPDATE_CLIENTS);
        }
    }
}
