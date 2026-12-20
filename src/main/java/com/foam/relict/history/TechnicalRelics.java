package com.foam.relict.history;

import com.foam.relict.RelictMod;
import com.foam.relict.block.SpikePistonBlock;
import com.foam.relict.expansion.ClassicFluids;
import com.foam.relict.historical.RelictExtras;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class TechnicalRelics {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RelictMod.MODID);

    public static final DeferredBlock<SpikePistonBlock> SPIKE_PISTON = BLOCKS.registerBlock("spike_piston", SpikePistonBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> SPIKE_PISTON_ITEM = ITEMS.registerSimpleBlockItem(SPIKE_PISTON);

    public static final DeferredBlock<BurntOutTorch> BURNT_TORCH = BLOCKS.registerBlock("burnt_out_torch",
            BurntOutTorch::new, BlockBehaviour.Properties.of().noCollission().instabreak().sound(SoundType.WOOD));
    public static final DeferredItem<BlockItem> BURNT_TORCH_ITEM = ITEMS.registerSimpleBlockItem(BURNT_TORCH);
    public static final DeferredBlock<TorchBlock> UNLIT_TORCH = BLOCKS.registerBlock("unlit_redstone_torch", UnlitTorch::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_TORCH).lightLevel(s -> 0));
    public static final DeferredBlock<WallTorchBlock> UNLIT_WALL_TORCH = BLOCKS.registerBlock("unlit_wall_redstone_torch",
            UnlitWallTorch::new, BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_WALL_TORCH).lightLevel(s -> 0));
    public static final DeferredItem<Item> UNLIT_TORCH_ITEM = ITEMS.registerItem("unlit_redstone_torch",
            p -> new StandingAndWallBlockItem(UNLIT_TORCH.get(), UNLIT_WALL_TORCH.get(), p, Direction.DOWN));
    public static final DeferredItem<Item> SOUL_FIRE = ITEMS.registerItem("soul_fire_item", p -> new NativeStateItem(Blocks.SOUL_FIRE, p));
    public static final DeferredItem<BlockItem> LIT_FURNACE = directional("lit_furnace_item", Outline.SOLID,
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.5F).lightLevel(s -> 13));
    private static final DeferredBlock<Block> RESERVED = BLOCKS.registerSimpleBlock("reserved6",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).instabreak());
    private static final DeferredBlock<InactiveGateway> GATEWAY = BLOCKS.registerBlock("inactive_end_gateway",
            InactiveGateway::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .strength(0.3F).noCollission().noOcclusion());
    public static final java.util.function.Supplier<BlockEntityType<GatewayDisplay>> GATEWAY_ENTITY =
            ENTITIES.register("inactive_end_gateway", () -> BlockEntityType.Builder.of(GatewayDisplay::new, GATEWAY.get()).build(null));

    private static final DeferredBlock<EndPortalDisplay> END_PORTAL = BLOCKS.registerBlock("end_portal_item",
            EndPortalDisplay::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .noCollission().noOcclusion().strength(0.3F).lightLevel(s -> 15));
    public static final java.util.function.Supplier<BlockEntityType<EndPortalSurface>> END_PORTAL_ENTITY =
            ENTITIES.register("end_portal_display", () -> BlockEntityType.Builder.of(EndPortalSurface::new, END_PORTAL.get()).build(null));

    private static final List<DeferredItem<? extends Item>> STATE_ITEMS = List.of(
            ITEMS.registerItem("stationary_water_item", p -> new NativeStateItem(Blocks.WATER, p)),
            ITEMS.registerItem("stationary_lava_item", p -> new NativeStateItem(ClassicFluids.BLOCK.get(), p)),
            directional("nether_portal_item", Outline.VERTICAL, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).noCollission().noOcclusion().strength(0.3F).lightLevel(s -> 11)),
            ITEMS.registerSimpleBlockItem(END_PORTAL),
            display("piston_head_item", p -> new PistonDisplay(p, false), pistonProperties()),
            display("moving_piston_item", p -> new PistonDisplay(p, true), pistonProperties()),
            LIT_FURNACE,
            fixed("invisible_bedrock", FixedForm.INVISIBLE,
                    BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(3.5F, 6.0F).noOcclusion()),
            ITEMS.registerSimpleBlockItem(RESERVED),
            display("reserved6_stairs", p -> new StairBlock(RESERVED.get().defaultBlockState(), p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).instabreak()),
            display("reserved6_slab", SlabBlock::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).instabreak()),
            ITEMS.registerSimpleBlockItem(GATEWAY),
            fixed("open_shulker_box", FixedForm.OPEN_SHULKER,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.0F).noOcclusion()),
            fixed("inverted_daylight_detector", FixedForm.DETECTOR,
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.2F).sound(SoundType.WOOD).noOcclusion()),
            directional("half_bed", Outline.BED_FOOT, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(0.2F).sound(SoundType.WOOD).noOcclusion())
    );

    static {
        ITEMS.addAlias(id("flowing_water_item"), id("stationary_water_item"));
        ITEMS.addAlias(id("flowing_lava_item"), id("stationary_lava_item"));
        ITEMS.addAlias(id("redstone_wire_item"), ResourceLocation.withDefaultNamespace("redstone"));
        ITEMS.addAlias(id("tripwire_item"), ResourceLocation.withDefaultNamespace("string"));
        retireDisplay("lit_redstone_lamp_item", "redstone_lamp");
        retireDisplay("lit_redstone_ore_item", "redstone_ore");
        retireDisplay("powered_repeater_item", "repeater");
        retireDisplay("powered_comparator_item", "comparator");
        retireDisplay("classic_double_stone_slab_item", "smooth_stone");
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, path);
    }

    private static void retireDisplay(String old, String replacement) {
        var vanilla = ResourceLocation.withDefaultNamespace(replacement);
        BLOCKS.addAlias(id(old), vanilla);
        ITEMS.addAlias(id(old), vanilla);
    }

    private static BlockBehaviour.Properties pistonProperties() {
        // The vanilla piston predicates read EXTENDED, which these display states do not have.
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).noOcclusion()
                .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false);
    }

    private TechnicalRelics() {}

    public static void register(IEventBus bus) {
        BLOCKS.addAlias(id("april_torch"), id("burnt_out_torch"));
        ITEMS.addAlias(id("april_torch"), id("burnt_out_torch"));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }

    public static void addToTab(CreativeModeTab.Output output) {
        output.accept(History020Blocks.FIRE_ITEM.get());
        output.accept(SOUL_FIRE.get());
        output.accept(UNLIT_TORCH_ITEM.get());
        output.accept(BURNT_TORCH_ITEM.get());
        STATE_ITEMS.forEach(item -> output.accept(item.get()));
        output.accept(RelictExtras.CLASSIC_SPONGE.get());
    }

    /** Technical relics eligible for random rewards. Classic sponge has its own acquisition. */
    public static List<Item> rewardPool() {
        var pool=new java.util.ArrayList<Item>();
        pool.add(History020Blocks.FIRE_ITEM.get());pool.add(SOUL_FIRE.get());pool.add(UNLIT_TORCH_ITEM.get());
        pool.add(BURNT_TORCH_ITEM.get());
        STATE_ITEMS.forEach(item->pool.add(item.get()));
        return List.copyOf(pool);
    }

    public static net.minecraft.world.item.ItemStack reward(RandomSource random,int count) {
        var pool=rewardPool();
        return new net.minecraft.world.item.ItemStack(pool.get(random.nextInt(pool.size())),count);
    }

    private static DeferredItem<BlockItem> display(String id, java.util.function.Function<BlockBehaviour.Properties, Block> factory,
                                                    BlockBehaviour.Properties properties) {
        var block = BLOCKS.registerBlock(id, factory, properties);
        return ITEMS.registerSimpleBlockItem(block);
    }

    private static DeferredItem<BlockItem> directional(String id, Outline outline, BlockBehaviour.Properties properties) {
        return display(id, p -> new DirectionalDisplay(p, outline), properties);
    }

    private static DeferredItem<BlockItem> fixed(String id, FixedForm form, BlockBehaviour.Properties properties) {
        return display(id, p -> new FixedDisplay(p, form), properties);
    }

    @SubscribeEvent
    public static void restoreGatewayDisplays(ChunkEvent.Load event) {
        if (!(event.getChunk() instanceof LevelChunk chunk)) return;
        var gateway = GATEWAY.get();
        var portal = END_PORTAL.get();
        var sections = chunk.getSections();
        var pos = new BlockPos.MutableBlockPos();
        for (int index = 0; index < sections.length; index++) {
            var section = sections[index];
            if (!section.maybeHas(state -> state.is(gateway) || state.is(portal))) continue;
            int minY = chunk.getSectionYFromSectionIndex(index) << 4;
            // Older saves used baked models for these displays and have no saved block entity.
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                var state = section.getBlockState(x, y, z);
                if (state.is(gateway) || state.is(portal)) {
                    pos.set(chunk.getPos().getBlockX(x), minY + y, chunk.getPos().getBlockZ(z));
                    chunk.getBlockEntity(pos.immutable(), LevelChunk.EntityCreationType.IMMEDIATE);
                }
            }
        }
    }

    private static final class InactiveGateway extends BaseEntityBlock {
        private static final MapCodec<InactiveGateway> CODEC = simpleCodec(InactiveGateway::new);

        private InactiveGateway(Properties properties) { super(properties); }

        @Override protected MapCodec<InactiveGateway> codec() { return CODEC; }

        @Override public GatewayDisplay newBlockEntity(BlockPos pos, BlockState state) { return new GatewayDisplay(pos, state); }
    }

    public static final class GatewayDisplay extends TheEndPortalBlockEntity {
        private GatewayDisplay(BlockPos pos, BlockState state) { super(GATEWAY_ENTITY.get(), pos, state); }

        @Override
        public boolean shouldRenderFace(Direction face) {
            if (level == null) return true;
            BlockPos adjacent = worldPosition.relative(face);
            return Block.shouldRenderFace(getBlockState(), level, worldPosition, face, adjacent)
                    && !level.getBlockState(adjacent).is(GATEWAY.get());
        }
    }

    private enum FixedForm implements StringRepresentable {
        INVISIBLE("invisible", Shapes.block()),
        OPEN_SHULKER("open_shulker", Shapes.or(Block.box(0, 0, 0, 16, 8, 16), Block.box(0, 12, 0, 16, 24, 16))),
        DETECTOR("detector", Block.box(0, 0, 0, 16, 6, 16));

        private final String name;
        private final VoxelShape shape;

        FixedForm(String name, VoxelShape shape) {
            this.name = name;
            this.shape = shape;
        }

        @Override public String getSerializedName() { return name; }
    }

    private static final class FixedDisplay extends Block {
        private static final MapCodec<FixedDisplay> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                propertiesCodec(), StringRepresentable.fromEnum(FixedForm::values).fieldOf("form").forGetter(s -> s.form)
        ).apply(i, FixedDisplay::new));
        private final FixedForm form;

        private FixedDisplay(Properties properties, FixedForm form) {
            super(properties);
            this.form = form;
        }

        @Override protected MapCodec<FixedDisplay> codec() { return CODEC; }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return form.shape;
        }

        @Override
        protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
            return form == FixedForm.INVISIBLE ? net.minecraft.world.level.block.RenderShape.INVISIBLE : super.getRenderShape(state);
        }
    }

    private enum Outline implements StringRepresentable {
        SOLID("solid"), VERTICAL("vertical"), BED_FOOT("bed_foot");

        private final String key;
        Outline(String key) { this.key = key; }
        @Override public String getSerializedName() { return key; }
    }

    /** No portal checks, furnace inventory or block entity. */
    private static final class DirectionalDisplay extends HorizontalDirectionalBlock {
        private static final MapCodec<DirectionalDisplay> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                propertiesCodec(), StringRepresentable.fromEnum(Outline::values).fieldOf("outline").forGetter(s -> s.outline)
        ).apply(i, DirectionalDisplay::new));
        private static final VoxelShape PORTAL_NS = Block.box(0, 0, 6, 16, 16, 10);
        private static final VoxelShape PORTAL_EW = Block.box(6, 0, 0, 10, 16, 16);
        private static final VoxelShape BED_TOP = Block.box(0, 3, 0, 16, 9, 16);
        private static final VoxelShape[] BED = java.util.Arrays.stream(Direction.values()).map(direction -> switch (direction) {
            case NORTH -> Shapes.or(BED_TOP, Block.box(0, 0, 13, 3, 3, 16), Block.box(13, 0, 13, 16, 3, 16));
            case SOUTH -> Shapes.or(BED_TOP, Block.box(0, 0, 0, 3, 3, 3), Block.box(13, 0, 0, 16, 3, 3));
            case EAST -> Shapes.or(BED_TOP, Block.box(0, 0, 0, 3, 3, 3), Block.box(0, 0, 13, 3, 3, 16));
            case WEST -> Shapes.or(BED_TOP, Block.box(13, 0, 0, 16, 3, 3), Block.box(13, 0, 13, 16, 3, 16));
            default -> BED_TOP;
        }).toArray(VoxelShape[]::new);
        private final Outline outline;

        private DirectionalDisplay(Properties p, Outline outline) {
            super(p);
            this.outline = outline;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<DirectionalDisplay> codec() { return CODEC; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            Direction facing = context.getHorizontalDirection();
            return defaultBlockState().setValue(FACING, outline == Outline.BED_FOOT ? facing : facing.getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (outline) {
                case VERTICAL -> state.getValue(FACING).getAxis() == Direction.Axis.Z ? PORTAL_NS : PORTAL_EW;
                case SOLID -> super.getShape(state, level, pos, context);
                case BED_FOOT -> BED[state.getValue(FACING).ordinal()];
            };
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (outline == Outline.VERTICAL && random.nextInt(8) == 0) {
                level.addParticle(ParticleTypes.PORTAL, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                        pos.getZ() + random.nextDouble(), 0, 0.1D, 0);
            }
        }
    }

    /** Six-way piston shapes without the neighbor or moving-block-entity machinery. */
    private static final class PistonDisplay extends DirectionalBlock {
        private static final MapCodec<PistonDisplay> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                propertiesCodec(), com.mojang.serialization.Codec.BOOL.fieldOf("extended_base").forGetter(b -> b.extendedBase)
        ).apply(i, PistonDisplay::new));
        private static final VoxelShape[] EXTENDED = java.util.Arrays.stream(Direction.values()).map(d ->
                Shapes.or(segment(d, 14, 0, 6), segment(d, 4, 6, 12), segment(d, 14, 12, 15))
        ).toArray(VoxelShape[]::new);
        private final boolean extendedBase;

        private PistonDisplay(Properties p, boolean extendedBase) {
            super(p);
            this.extendedBase = extendedBase;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
        }

        private static VoxelShape segment(Direction direction, int width, int start, int end) {
            int lo = (16 - width) / 2, hi = 16 - lo;
            int a = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? start : 16 - end;
            int b = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? end : 16 - start;
            return switch (direction.getAxis()) {
                case X -> Block.box(a, lo, lo, b, hi, hi);
                case Y -> Block.box(lo, a, lo, hi, b, hi);
                case Z -> Block.box(lo, lo, a, hi, hi, b);
            };
        }

        @Override protected MapCodec<PistonDisplay> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getClickedFace()); }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override protected BlockState mirror(BlockState s, Mirror m) { return s.setValue(FACING, m.mirror(s.getValue(FACING))); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            Direction d = s.getValue(FACING);
            return extendedBase ? EXTENDED[d.ordinal()] : Blocks.PISTON_HEAD.defaultBlockState()
                    .setValue(FACING, d).setValue(PistonHeadBlock.SHORT, true).getShape(level, pos, c);
        }
    }

    private static final class EndPortalDisplay extends BaseEntityBlock {
        private static final MapCodec<EndPortalDisplay> CODEC = simpleCodec(EndPortalDisplay::new);
        private static final VoxelShape SURFACE = Block.box(0, 11, 0, 16, 12, 16);

        private EndPortalDisplay(Properties p) { super(p); }
        @Override protected MapCodec<EndPortalDisplay> codec() { return CODEC; }

        @Override public EndPortalSurface newBlockEntity(BlockPos pos, BlockState state) {
            return new EndPortalSurface(pos, state);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SURFACE;
        }
    }

    /** The vanilla renderer reads this entity; the block deliberately does not extend EndPortalBlock. */
    public static final class EndPortalSurface extends TheEndPortalBlockEntity {
        private EndPortalSurface(BlockPos pos, BlockState state) { super(END_PORTAL_ENTITY.get(), pos, state); }
    }

    private static final class UnlitTorch extends TorchBlock {
        private static final MapCodec<TorchBlock> CODEC = simpleCodec(UnlitTorch::new);

        private UnlitTorch(Properties p) {
            super(ParticleTypes.SMOKE, p);
        }

        @Override
        public MapCodec<TorchBlock> codec() {
            return CODEC;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {}
    }

    private static final class UnlitWallTorch extends WallTorchBlock {
        private static final MapCodec<WallTorchBlock> CODEC = simpleCodec(UnlitWallTorch::new);

        private UnlitWallTorch(Properties p) {
            super(ParticleTypes.SMOKE, p);
        }

        @Override
        public MapCodec<WallTorchBlock> codec() {
            return CODEC;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {}
    }
}
