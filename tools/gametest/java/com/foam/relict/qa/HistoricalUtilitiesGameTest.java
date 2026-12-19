package com.foam.relict.qa;

import com.foam.relict.history.utility.HandlingGlove;
import com.foam.relict.history.utility.HistoricalUtilities;
import com.foam.relict.history.utility.InfiniteBooksBox;
import com.foam.relict.history.utility.SurvivalScatterArrow;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.restoration.BetaContent;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_history_test")
@PrefixGameTestTemplate(false)
public final class HistoricalUtilitiesGameTest {
    private static final String TEMPLATE = "utilities";
    private static final BlockPos CENTER = new BlockPos(4, 3, 4);

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void heatUsesManhattanRadius(GameTestHelper test) {
        var heat = HistoricalUtilities.HEAT_BLOCK.get();
        BlockPos ice = CENTER.east(2);
        BlockPos snow = CENTER.offset(1, 0, 1);
        BlockPos outside = CENTER.offset(-2, 0, -2);
        BlockPos boundaryIce = CENTER.offset(-2, 0, -1);
        BlockPos classicIce = CENTER.north(2);
        BlockPos classicSnow = CENTER.offset(1, 0, -1);
        BlockPos packed = CENTER.north();
        BlockPos solidSnow = CENTER.west();
        test.setBlock(ice.below(), Blocks.STONE);
        test.setBlock(snow.below(), Blocks.STONE);
        test.setBlock(classicIce.below(), Blocks.STONE);
        test.setBlock(classicSnow.below(), Blocks.STONE);
        test.setBlock(ice, Blocks.ICE);
        test.setBlock(snow, Blocks.SNOW);
        test.setBlock(outside, Blocks.ICE);
        test.setBlock(boundaryIce, Blocks.ICE);
        test.setBlock(classicIce, BetaContent.ICE.get());
        test.setBlock(classicSnow, BetaContent.SNOW.get());
        test.setBlock(packed, Blocks.PACKED_ICE);
        test.setBlock(solidSnow, Blocks.SNOW_BLOCK);
        test.setBlock(CENTER, heat);
        test.runAfterDelay(10, () -> {
            test.assertBlockPresent(Blocks.WATER, ice);
            test.assertBlockPresent(Blocks.AIR, snow);
            test.assertBlockPresent(Blocks.ICE, outside);
            test.assertBlockPresent(Blocks.WATER, boundaryIce);
            test.assertBlockPresent(Blocks.WATER, classicIce);
            test.assertBlockPresent(Blocks.AIR, classicSnow);
            test.assertBlockPresent(Blocks.PACKED_ICE, packed);
            test.assertBlockPresent(Blocks.SNOW_BLOCK, solidSnow);
            test.assertTrue(test.getBlockState(CENTER).getLightEmission() == 0, "Heat Block emits light");
            BlockPos laterIce = CENTER.above(2);
            test.setBlock(laterIce, BetaContent.ICE.get());
            test.runAfterDelay(45, () -> {
                test.assertBlockPresent(Blocks.WATER, laterIce);
                test.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 70)
    public static void booksAreDeterministicAndNonTradable(GameTestHelper test) {
        BlockPos origin = new BlockPos(-27, 72, 37);
        ItemStack first = InfiniteBooksBox.createBook(origin, Direction.NORTH);
        ItemStack copy = InfiniteBooksBox.createBook(origin, Direction.NORTH);
        var content = first.get(DataComponents.WRITTEN_BOOK_CONTENT);
        test.assertTrue(content != null && content.pages().size() == 16
                        && content.getPages(false).stream().allMatch(p -> p.getString().length() == 128),
                "Expected 16 generated pages with 128 characters per page");
        test.assertTrue(ItemStack.isSameItemSameComponents(first, copy), "Repeat coordinates produce different books");
        test.assertTrue(content.title().raw().equals("-2/2/0/10/72"), "Negative chunk and orientation title mismatch");
        test.assertTrue(!ItemStack.isSameItemSameComponents(first, InfiniteBooksBox.createBook(origin.above(), Direction.NORTH)),
                "Changing shelf height did not change the book");
        test.assertTrue(!ItemStack.isSameItemSameComponents(first, InfiniteBooksBox.createBook(origin, Direction.EAST)),
                "Changing shelf facing did not change the book");
        test.assertTrue(!new ItemCost(Items.WRITTEN_BOOK).test(first), "Infinite book satisfies a written-book trade");
        var level = test.getLevel();
        BlockPos middle = test.absolutePos(CENTER);
        BlockPos edge = middle.atY(middle.getY() + 2).offset(15 - (middle.getX() & 15), 0, 0);
        var box = HistoricalUtilities.BOOK_BOX.get().defaultBlockState();
        level.setBlockAndUpdate(edge, box);
        level.setBlockAndUpdate(edge.north(), Blocks.STONE.defaultBlockState());
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(edge.getX() + 0.5, edge.getY(), edge.getZ() + 1.5);
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(edge), Direction.NORTH, edge, false);
        var result = box.useWithoutItem(level, player, hit);
        var firstDrops=level.getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(edge).inflate(2),
                item -> item.getItem().is(HistoricalUtilities.INFINITE_BOOK.get()));
        test.assertTrue(result.consumesAction()&&firstDrops.size()==1&&ItemStack.isSameItemSameComponents(firstDrops.getFirst().getItem(),
                InfiniteBooksBox.createBook(edge, Direction.NORTH)),"The edge box ejects its deterministic book");
        firstDrops.getFirst().discard();
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        box.useWithoutItem(level, player, hit);
        var drops = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2),
                item -> item.getItem().is(HistoricalUtilities.INFINITE_BOOK.get()));
        test.assertTrue(drops.size() == 1, "Full inventory did not drop exactly one book at the player");
        test.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 70)
    public static void iceBombUsesImpactAndProtectsContainers(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos impact = test.absolutePos(CENTER);
        BlockPos chest = impact.east();
        BlockPos flowing = impact.west();
        BlockPos outside = impact.north(2);
        level.setBlockAndUpdate(impact, Blocks.WATER.defaultBlockState());
        level.setBlock(flowing, Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 4), Block.UPDATE_CLIENTS);
        level.setBlockAndUpdate(outside, Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        ((ChestBlockEntity)level.getBlockEntity(chest)).setItem(2, new ItemStack(Items.DIAMOND, 7));
        level.setBlockAndUpdate(impact.below(), Blocks.STONE.defaultBlockState());
        var bomb = HistoricalUtilities.ICE_BOMB_PROJECTILE.get().create(level);
        Vec3 start = Vec3.atCenterOf(impact).add(0, 1.5, 0);
        bomb.setPos(start);
        bomb.setDeltaMovement(0, -1.5, 0);
        test.assertTrue(level.addFreshEntity(bomb), "Could not add test bomb");
        test.succeedWhen(() -> {
            test.assertTrue(bomb.isRemoved(), "Bomb did not burst as it crossed the water surface");
            test.assertTrue(level.getBlockState(impact).is(Blocks.ICE) && level.getBlockState(flowing).is(Blocks.ICE),
                    "Burst did not freeze both source and flowing water");
            test.assertTrue(level.getBlockState(outside).is(Blocks.WATER), "Water outside the cube froze");
            test.assertTrue(level.getBlockState(chest).getValue(BlockStateProperties.WATERLOGGED)
                    && ((ChestBlockEntity)level.getBlockEntity(chest)).getItem(2).getCount() == 7,
                    "Ice Bomb changed a waterlogged container");
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 65)
    public static void scatterOnlyComesFromOldSkeleton(GameTestHelper test) {
        var old = test.spawn(ModEntities.OLD_SKELETON.get(), CENTER);
        var modern = test.spawn(EntityType.SKELETON, CENTER.west(2));
        old.setNoAi(true);
        modern.setNoAi(true);
        old.setHealth(0);
        modern.setHealth(0);
        old.die(old.damageSources().genericKill());
        modern.die(modern.damageSources().genericKill());
        test.runAfterDelay(21, () -> {
            var arrows = test.getLevel().getEntitiesOfClass(SurvivalScatterArrow.class, test.getBounds().inflate(5));
            test.assertTrue(old.isRemoved() && modern.isRemoved(), "Both skeletons must finish dying");
            test.assertTrue(arrows.size() >= 4 && arrows.size() <= 9, "Expected 4–9 arrows from only the old skeleton, got " + arrows.size());
            test.assertTrue(arrows.stream().allMatch(a -> a.isDeathScatter() && a.pickup == AbstractArrow.Pickup.ALLOWED),
                    "Scatter arrows have the wrong variant or pickup rule");
            var ordinary = SurvivalScatterArrow.bowShot(old);
            test.assertTrue(!ordinary.isDeathScatter() && ordinary.pickup == AbstractArrow.Pickup.DISALLOWED,
                    "Normal hostile shots must keep the separate historical texture and pickup rule");
            test.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 85)
    public static void gloveCarriesOriginalEntityAndReleases(GameTestHelper test) {
        var player = playerWithGlove(test);
        var pig = test.spawn(EntityType.PIG, CENTER.east(2));
        pig.setNoAi(true);
        pig.setBaby(true);
        pig.setHealth(4.5F);
        pig.setCustomName(Component.literal("Carry identity test"));
        var id = pig.getUUID();
        var sent = new ArrayList<ClientboundSetPassengersPacket>();
        player.connection.getConnection().channel().pipeline().addLast(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                if (message instanceof ClientboundSetPassengersPacket packet && packet.getVehicle() == player.getId()) {
                    sent.add(packet);
                }
                context.write(message, promise);
            }
        });
        player.connection.handleInteract(ServerboundInteractPacket.createInteractionPacket(pig, false, InteractionHand.MAIN_HAND, Vec3.ZERO));
        test.assertTrue(pig.getVehicle() == player && pig.getY() >= player.getY() + player.getBbHeight(), "Passenger was not above the player");
        test.assertTrue(sent.size() == 1 && sent.getLast().getPassengers().length == 1
                && sent.getLast().getPassengers()[0] == pig.getId(), "Carrier did not receive its own mount packet");
        var secondCarrier = playerWithGlove(test);
        test.assertTrue(!HandlingGlove.capture(secondCarrier, InteractionHand.MAIN_HAND, pig), "Another player captured the same mob");
        CompoundTag saved = new CompoundTag();
        test.assertTrue(pig.shouldBeSaved() && pig.save(saved) && saved.getUUID("UUID").equals(id),
                "Active passenger was not retained by the entity chunk save path");

        player.getMainHandItem().use(test.getLevel(), player, InteractionHand.MAIN_HAND);
        test.assertTrue(!pig.isPassenger() && pig.getUUID().equals(id) && pig.isBaby() && pig.getHealth() == 4.5F
                && pig.hasCustomName(), "Setting down changed entity state");
        test.assertTrue(sent.size() == 2 && sent.getLast().getPassengers().length == 0, "Carrier did not receive its own dismount packet");
        test.assertTrue(HandlingGlove.capture(player, InteractionHand.MAIN_HAND, pig), "Could not lift the same mob again");
        player.setShiftKeyDown(true);
        player.getMainHandItem().use(test.getLevel(), player, InteractionHand.MAIN_HAND);
        test.assertTrue(!pig.isPassenger() && pig.getDeltaMovement().z > 0.9, "Sneak-use did not launch the pig forward");

        player.setShiftKeyDown(false);
        test.assertTrue(HandlingGlove.capture(player, InteractionHand.MAIN_HAND, pig), "Could not lift the pig for hand-switch probe");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        HandlingGlove.tick(new PlayerTickEvent.Post(player));
        test.assertTrue(!pig.isPassenger(), "Switching items left the pig mounted");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HistoricalUtilities.HANDLING_GLOVE.get()));
        test.assertTrue(HandlingGlove.capture(player, InteractionHand.MAIN_HAND, pig), "Could not lift the pig for logout probe");
        HandlingGlove.logout(new PlayerEvent.PlayerLoggedOutEvent(player));
        test.assertTrue(!pig.isPassenger() && !pig.isRemoved(), "Logging out removed or stranded the pig");
        test.getLevel().getServer().getPlayerList().remove(player);
        test.getLevel().getServer().getPlayerList().remove(secondCarrier);
        test.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void cyanRoseUsesFlowerOutline(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(CENTER);
        level.setBlockAndUpdate(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(pos, HistoricalContent.CYAN_ROSE.get().defaultBlockState());
        var state = level.getBlockState(pos);
        var outline = state.getShape(level, pos).bounds();
        test.assertTrue(outline.getXsize() == 6 / 16.0 && outline.getZsize() == 6 / 16.0 && outline.getYsize() == 10 / 16.0,
                "Cyan rose outline does not match a small flower");
        test.assertTrue(state.getCollisionShape(level, pos).isEmpty(), "Cyan rose blocks movement");
        test.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void frostDamagesExposedNearbyMobsOnly(GameTestHelper test) {
        var visible = test.spawn(EntityType.PIG, CENTER.north(2).above());
        var shielded = test.spawn(EntityType.PIG, CENTER.east(2).above());
        var distant = test.spawn(EntityType.PIG, CENTER.south(4).above());
        for (var pig : java.util.List.of(visible, shielded, distant)) {
            pig.setNoAi(true);
            pig.setNoGravity(true);
        }
        test.setBlock(CENTER, Blocks.STONE);
        test.setBlock(CENTER.east().above(), Blocks.STONE);
        var level = test.getLevel();
        var bomb = HistoricalUtilities.ICE_BOMB_PROJECTILE.get().create(level);
        bomb.setPos(Vec3.atCenterOf(test.absolutePos(CENTER)).add(0, 2, 0));
        bomb.setDeltaMovement(0, -1.5, 0);
        test.assertTrue(level.addFreshEntity(bomb), "Could not add frost test bomb");
        test.succeedWhen(() -> {
            test.assertTrue(bomb.isRemoved(), "Bomb did not burst");
            test.assertTrue(visible.getHealth() == visible.getMaxHealth() - 2, "Exposed nearby mob did not take one heart of damage");
            test.assertTrue(shielded.getHealth() == shielded.getMaxHealth(), "Blast damaged a mob through a wall");
            test.assertTrue(distant.getHealth() == distant.getMaxHealth(), "Blast damaged a mob outside its radius");
        });
    }

    @GameTest(template = TEMPLATE, batch = "relict_ancient_oak")
    public static void ancientOakGrowsBroadAndTallAcrossChunkEdge(GameTestHelper test) {
        var level = test.getLevel();
        var anchor = test.absolutePos(CENTER);
        var origin = new BlockPos(anchor.getX() | 15, 96, anchor.getZ() | 15);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setBlockAndUpdate(origin.offset(x, -1, z), ModBlocks.DIRT.get().defaultBlockState());
            }
        }
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(ResourceLocation.fromNamespaceAndPath("relict", "infdev_ancient_oak"));
        test.assertTrue(feature != null && feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(1), origin),
                "Ancient oak could not generate on clear ground at a chunk edge");
        test.assertTrue(level.getBlockState(origin.above(50)).is(ModBlocks.OAK_LOG.get()), "Ancient oak trunk was shorter than 51 blocks");
        test.assertTrue(level.getBlockState(origin.east(2)).is(ModBlocks.OAK_LOG.get()), "Ancient oak did not grow its outer roots");
        test.assertTrue(BlockPos.betweenClosedStream(origin.offset(7, 25, -5), origin.offset(9, 46, 5))
                        .anyMatch(pos -> level.getBlockState(pos).is(ModBlocks.OAK_LEAVES.get()))
                        || BlockPos.betweenClosedStream(origin.offset(-5, 25, 7), origin.offset(5, 46, 9))
                        .anyMatch(pos -> level.getBlockState(pos).is(ModBlocks.OAK_LEAVES.get())),
                "Ancient oak crown did not extend across the edge");
        test.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 65)
    public static void gloveFiresAimedStrayArrow(GameTestHelper test) {
        var player = playerWithGlove(test);
        var stray = test.spawn(EntityType.STRAY, CENTER.east(2));
        stray.setNoAi(true);
        test.assertTrue(HandlingGlove.capture(player, InteractionHand.MAIN_HAND, stray), "Stray could not be lifted");
        test.runAfterDelay(3, () -> {
            var glove = HistoricalUtilities.HANDLING_GLOVE.get();
            glove.onEntitySwing(player.getMainHandItem(), player, InteractionHand.MAIN_HAND);
            glove.onEntitySwing(player.getMainHandItem(), player, InteractionHand.MAIN_HAND);
            var arrows = test.getLevel().getEntitiesOfClass(Arrow.class, test.getBounds().inflate(3), a -> a.getOwner() == player);
            test.assertTrue(arrows.size() == 1 && arrows.getFirst().getDeltaMovement().z > 1.5
                    && arrows.getFirst().pickup == AbstractArrow.Pickup.DISALLOWED,
                    "Stray shot was missing, off aim, collectible, or ignored the cooldown");
            test.getLevel().getServer().getPlayerList().remove(player);
            test.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void beeSupportOnlyAppliesWhileCarrying(GameTestHelper test) {
        var player = playerWithGlove(test);
        var bee = test.spawn(EntityType.BEE, CENTER.east(2));
        player.setOnGround(false);
        player.setDeltaMovement(0, 0.18, 0);
        test.assertTrue(!HandlingGlove.isBeeSupported(player), "Player without a carried bee received hover support");
        test.assertTrue(HandlingGlove.capture(player, InteractionHand.MAIN_HAND, bee), "Bee could not be lifted");
        test.assertTrue(HandlingGlove.isBeeSupported(player), "Carried bee did not grant hover support");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HistoricalUtilities.HANDLING_GLOVE.get()));
        test.assertTrue(!HandlingGlove.isBeeSupported(player), "Changing to a different glove preserved hover support");
        HandlingGlove.tick(new PlayerTickEvent.Post(player));
        test.assertTrue(!bee.isPassenger() && !bee.isRemoved(), "Changing gloves did not release the bee cleanly");
        test.getLevel().getServer().getPlayerList().remove(player);
        test.succeed();
    }

    private static ServerPlayer playerWithGlove(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        Vec3 position = test.absoluteVec(Vec3.atBottomCenterOf(CENTER));
        player.moveTo(position.x, position.y, position.z, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HistoricalUtilities.HANDLING_GLOVE.get()));
        return player;
    }
}
