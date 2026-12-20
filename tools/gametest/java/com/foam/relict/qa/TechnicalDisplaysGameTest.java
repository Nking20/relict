package com.foam.relict.qa;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.RelictExtras;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.history.utility.HistoricalUtilities;
import com.foam.relict.potato.PotatoMaterials;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.event.level.ChunkEvent;

@GameTestHolder("relict_displays_test")
@PrefixGameTestTemplate(false)
public final class TechnicalDisplaysGameTest {
    private static final List<String> NAMES = List.of("invisible_bedrock", "reserved6", "inactive_end_gateway", "end_portal_item",
            "open_shulker_box", "inverted_daylight_detector", "half_bed", "reserved6_stairs", "reserved6_slab");

    @GameTest(template = "survival_update")
    public static void displayedBlocksPlaceStayInertAndDrop(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var start = test.absolutePos(new BlockPos(3, 5, 3));
        for (int index = 0; index < NAMES.size(); index++) {
            var item = blockItem(NAMES.get(index));
            var at = start.offset(index % 3 * 3, 0, index / 3 * 3);
            level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            var hit = new BlockHitResult(Vec3.atBottomCenterOf(at), Direction.UP, at.below(), false);
            test.assertTrue(item.place(new BlockPlaceContext(new UseOnContext(player, InteractionHand.MAIN_HAND, hit))).consumesAction(),
                    item + " uses normal block placement");
            var state = level.getBlockState(at);
            boolean gateway = NAMES.get(index).equals("inactive_end_gateway");
            boolean surface = NAMES.get(index).equals("end_portal_item");
            test.assertTrue(state.is(item.getBlock()) && (gateway
                    ? level.getBlockEntity(at) instanceof TechnicalRelics.GatewayDisplay
                    : surface ? level.getBlockEntity(at) instanceof TechnicalRelics.EndPortalSurface : level.getBlockEntity(at) == null),
                    item + " has only the expected display state");
            switch (NAMES.get(index)) {
                case "invisible_bedrock" -> test.assertTrue(state.getRenderShape() == RenderShape.INVISIBLE
                        && Block.isShapeFullBlock(state.getCollisionShape(level, at)), "Invisible bedrock still occupies one block");
                case "inactive_end_gateway" -> {
                    test.assertTrue(state.getCollisionShape(level, at).isEmpty(), "The display gateway is passable");
                    level.removeBlockEntity(at);
                    TechnicalRelics.restoreGatewayDisplays(new ChunkEvent.Load(level.getChunkAt(at), false));
                    test.assertTrue(level.getBlockEntity(at) instanceof TechnicalRelics.GatewayDisplay,
                            "Gateways from pre-renderer saves get a visual-only block entity on load");
                }
                case "end_portal_item" -> {
                    test.assertTrue(state.getCollisionShape(level, at).isEmpty() && state.getRenderShape() == RenderShape.INVISIBLE
                            && state.getShape(level, at).max(Direction.Axis.Y) == .75, "Surface keeps the original height and collision");
                    level.removeBlockEntity(at);
                    TechnicalRelics.restoreGatewayDisplays(new ChunkEvent.Load(level.getChunkAt(at), false));
                    test.assertTrue(level.getBlockEntity(at) instanceof TechnicalRelics.EndPortalSurface,
                            "A placed relic from an old save gains its renderer");
                    var probe = net.minecraft.world.entity.EntityType.PIG.create(level);
                    probe.setPos(at.getX() + .5, at.getY() + .7, at.getZ() + .5);
                    state.entityInside(level, at, probe);
                    test.assertTrue(probe.level() == level && !probe.isRemoved()
                            && !(state.getBlock() instanceof net.minecraft.world.level.block.EndPortalBlock),
                            "Contact does not enter vanilla End portal logic");
                }
                case "open_shulker_box" -> test.assertTrue(state.getShape(level, at).max(Direction.Axis.Y) == 1.5,
                        "The box outline includes its raised lid");
                case "inverted_daylight_detector" -> test.assertTrue(state.getShape(level, at).max(Direction.Axis.Y) == .375,
                        "The detector matches the vanilla six-pixel height");
                case "half_bed" -> test.assertTrue(state.getShape(level, at).max(Direction.Axis.Y) == .5625
                        && level.getBlockState(at.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING))).isAir(),
                        "Half the bed places without a second block");
                default -> { }
            }
            level.setBlock(at.north(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
            test.assertTrue(level.getBlockState(at) == state && state.getSignal(level, at, Direction.UP) == 0
                    && !state.hasAnalogOutputSignal()
                    && !state.useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)).consumesAction(),
                    item + " ignores updates and right clicks");
            var drops = Block.getDrops(state, level, at, null);
            test.assertTrue(drops.size() == 1 && drops.getFirst().is(item) && drops.getFirst().getCount() == 1,
                    item + " drops its matching item exactly once");
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void halfBedFacesAllFourWays(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var at = test.absolutePos(new BlockPos(4, 5, 4));
        var item = blockItem("half_bed");
        level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), 3);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(at), Direction.UP, at.below(), false);
        for (var direction : Direction.Plane.HORIZONTAL) {
            player.setYRot(direction.toYRot());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            item.place(new BlockPlaceContext(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)));
            var state = level.getBlockState(at);
            test.assertTrue(state.getValue(BlockStateProperties.HORIZONTAL_FACING) == direction, "The foot faces " + direction);
            var behind = direction.getOpposite().getNormal();
            double x = .5 + behind.getX() * .43;
            double z = .5 + behind.getZ() * .43;
            if (direction.getAxis() == Direction.Axis.X) z = .1;
            else x = .1;
            var legProbe = Shapes.box(x - .01, .05, z - .01, x + .01, .07, z + .01);
            test.assertTrue(Shapes.joinIsNotEmpty(state.getShape(level, at), legProbe, net.minecraft.world.phys.shapes.BooleanOp.AND),
                    "The legs rotate to the foot side");
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void newDisplaysReachCreativeAndWanderers(GameTestHelper test) {
        var level = test.getLevel();
        var expected = NAMES.stream().map(name -> (Item) blockItem(name)).toList();
        CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, true, level.registryAccess());
        var creative = ModCreativeTabs.TECHNICAL.get().getDisplayItems().stream().map(ItemStack::getItem).toList();
        test.assertTrue(creative.containsAll(expected) && TechnicalRelics.rewardPool().containsAll(expected),
                "Every display is in both the creative tab and the shared technical pool");
        var sponge = RelictExtras.CLASSIC_SPONGE.get().asItem();
        var main = ModCreativeTabs.MAIN.get();
        test.assertTrue(creative.stream().filter(item -> item == sponge).count() == 1
                && main.getDisplayItems().stream().noneMatch(stack -> stack.is(sponge))
                && ModCreativeTabs.TECHNICAL.get().getSearchTabDisplayItems().stream().anyMatch(stack -> stack.is(sponge))
                && main.getDisplayItems().stream().anyMatch(stack -> stack.is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "wind_horn")))),
                "Sponge is listed once in Technical, is searchable, and is absent from Main alongside other unchanged extras");
        var found = new HashSet<Item>();
        for (int index = 0; index < 128; index++) {
            var wanderer = HistoricalContent.WANDERER.get().create(level);
            wanderer.setUUID(new UUID(0x68343D29L, index * 246871L));
            var offers = wanderer.getOffers();
            test.assertTrue(offers.size() >= 8 && offers.size() <= 12
                    && offers.stream().map(offer -> offer.getResult().getItem()).distinct().count() == offers.size(),
                    "A wanderer rolls eight to twelve distinct products");
            offers.forEach(offer -> found.add(offer.getResult().getItem()));
        }
        test.assertTrue(found.containsAll(expected) && found.contains(ModItems.PHOTOGRAPH_FRAGMENT.get()),
                "All nine displays and photo fragments can be rolled in actual wanderer offers");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void bookBoxEjectsInsteadOfInserting(GameTestHelper test) {
        var level = test.getLevel();
        var at = test.absolutePos(new BlockPos(4, 5, 4));
        var state = HistoricalUtilities.BOOK_BOX.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        level.setBlock(at, state, 3);
        level.setBlock(at.north(), Blocks.AIR.defaultBlockState(), 3);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(Vec3.atCenterOf(at.south(2)));
        state.useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
        var books = level.getEntitiesOfClass(ItemEntity.class, new AABB(at.north()).inflate(.2),
                drop -> drop.getItem().is(HistoricalUtilities.INFINITE_BOOK.get()));
        test.assertTrue(books.size() == 1 && books.getFirst().getDeltaMovement().z < 0
                && books.getFirst().getItem().has(DataComponents.WRITTEN_BOOK_CONTENT)
                && !player.getInventory().contains(stack -> stack.is(HistoricalUtilities.INFINITE_BOOK.get())),
                "A readable book pops out of the front without entering the inventory");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void fortuneAppliesToCustomOreDrops(GameTestHelper test) {
        var level = test.getLevel();
        var at = test.absolutePos(new BlockPos(4, 5, 4));
        var tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.enchant(level.holderLookup(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 3);
        var silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(level.holderLookup(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        var fortuneOres = Map.of(
                HistoricalContent.RUBY_ORE.get(), HistoricalContent.RUBY.get(),
                PotatoMaterials.POTATO_ORE.get(), ModItems.POISONOUS_POTATO.get(),
                PotatoMaterials.RESIN_ORE.get(), PotatoMaterials.RESIN.get(),
                blockItem("potone_copper_ore").getBlock(), Items.RAW_COPPER,
                blockItem("potone_lapis_ore").getBlock(), Items.LAPIS_LAZULI,
                blockItem("potone_redstone_ore").getBlock(), Items.REDSTONE,
                blockItem("potone_diamond_ore").getBlock(), Items.DIAMOND);
        for (var entry : fortuneOres.entrySet()) {
            var ore = entry.getKey();
            var silkDrops = Block.getDrops(ore.defaultBlockState(), level, at, null, null, silk);
            test.assertTrue(silkDrops.size() == 1 && silkDrops.getFirst().is(ore.asItem()), ore + " still drops itself with Silk Touch");
            int ordinary = 0;
            int enchanted = 0;
            for (int i = 0; i < 64; i++) {
                ordinary += Block.getDrops(ore.defaultBlockState(), level, at, null, null, Items.DIAMOND_PICKAXE.getDefaultInstance())
                        .stream().filter(s -> s.is(entry.getValue())).mapToInt(ItemStack::getCount).sum();
                enchanted += Block.getDrops(ore.defaultBlockState(), level, at, null, null, tool)
                        .stream().filter(s -> s.is(entry.getValue())).mapToInt(ItemStack::getCount).sum();
            }
            test.assertTrue(ordinary > 0 && enchanted > ordinary,
                    ore + " increases its material drops with Fortune III (" + ordinary + " to " + enchanted + ")");
        }
        var fixedOres = Map.of(ModBlocks.IRON_ORE.get(), ModBlocks.IRON_ORE.get().asItem(),
                ModBlocks.GOLD_ORE.get(), ModBlocks.GOLD_ORE.get().asItem(),
                blockItem("potone_iron_ore").getBlock(), Items.RAW_IRON,
                blockItem("potone_gold_ore").getBlock(), Items.RAW_GOLD);
        for (var entry : fixedOres.entrySet()) {
            for (int i = 0; i < 16; i++) {
                var drops = Block.getDrops(entry.getKey().defaultBlockState(), level, at, null, null, tool);
                test.assertTrue(drops.size() == 1 && drops.getFirst().is(entry.getValue()) && drops.getFirst().getCount() == 1,
                        entry.getKey() + " still drops one smeltable item with Fortune III");
            }
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void humanWaitsToEatAfterCombat(GameTestHelper test) {
        var level = test.getLevel();
        var at = test.absolutePos(new BlockPos(4, 20, 4));
        for (var pos : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(3, 2, 2))) {
            boolean wall = pos.getY() < at.getY() || pos.getY() == at.getY() + 2
                    || pos.getX() == at.getX() - 2 || pos.getX() == at.getX() + 3
                    || Math.abs(pos.getZ() - at.getZ()) == 2;
            level.setBlock(pos, (wall ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        var human = HistoricalContent.HUMAN_NPC.get().create(level);
        human.settle(at, true, RandomSource.create(81));
        human.moveTo(Vec3.atBottomCenterOf(at));
        human.setHealth(14);
        var attacker = test.makeMockPlayer(GameType.SURVIVAL);
        attacker.moveTo(Vec3.atBottomCenterOf(at.east(2)));
        human.setLastHurtByMob(attacker);
        test.assertTrue(level.addFreshEntity(human), "The human spawns");
        test.runAfterDelay(20, () -> {
            test.assertTrue(!human.isUsingItem() && human.getOffhandItem().isEmpty()
                    && human.getHealth() == 14, "An injured human holds off eating when attacked by a player");
            attacker.discard();
            human.setLastHurtByMob(null);
            human.setTarget(null);
            test.succeedWhen(() -> test.assertTrue(human.getHealth() > 14,
                    "Injured humans finish a meal once combat ends (health=" + human.getHealth()
                            + ", target=" + human.getTarget() + ", attacker=" + human.getLastHurtByMob()
                            + ", using=" + human.isUsingItem() + ", ticks=" + human.tickCount + ")"));
        });
    }

    @GameTest(template = "survival_update", timeoutTicks = 250)
    public static void criticallyInjuredHumanRetreatsBeforeEating(GameTestHelper test) {
        HumanLifeGameTest.humanRunsBeforeEating(test);
    }

    private static BlockItem blockItem(String name) {
        return (BlockItem) BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, name));
    }
}
