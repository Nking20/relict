package com.foam.relict.addition.balloon;

import com.foam.relict.RelictMod;
import com.foam.relict.potato.PotatoMaterials;
import com.foam.relict.registry.ModCreativeTabs;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_balloon_test")
@PrefixGameTestTemplate(false)
public final class BalloonGameTest {
    @GameTest(template = "survival_update", timeoutTicks = 160)
    public static void sixteenRegisteredCraftedAndPlacedColors(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var tab = ModCreativeTabs.MAIN.get();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
        var palette = new java.util.HashSet<Integer>();
        var installed = new ArrayList<BalloonEntity>();
        for (DyeColor color : DyeColor.values()) {
            var item = RelictBalloons.item(color);
            var id = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, color.getName() + "_balloon");
            var recipe = level.getRecipeManager().byKey(id).orElseThrow().value();
            var grid = CraftingInput.of(3, 1, List.of(new ItemStack(Items.LEAD), new ItemStack(PotatoMaterials.RESIN.get()),
                    new ItemStack(DyeItem.byColor(color))));
            test.assertTrue(recipe instanceof CraftingRecipe craft && craft.matches(grid, level)
                    && craft.assemble(grid, level.registryAccess()).is(item), "Correct survival craft for " + color);
            var saved = new ItemStack(item).save(level.registryAccess());
            var reloaded = ItemStack.parse(level.registryAccess(), saved).orElseThrow();
            test.assertTrue(reloaded.is(item) && tab.getDisplayItems().stream().anyMatch(stack -> stack.is(item)),
                    "Exact color survives stack save and appears in creative: " + color);
            test.assertTrue(palette.add(BalloonPalette.rgb(color)), "Unique entity pigment for " + color);
            int index = color.getId();
            BlockPos fence = test.absolutePos(new BlockPos(2 + (index % 4)*3, 2, 2 + (index / 4)*3));
            level.setBlockAndUpdate(fence, Blocks.OAK_FENCE.defaultBlockState());
            test.assertTrue(onFence(player, fence, reloaded) && reloaded.isEmpty(), "Right-click consumes one " + color);
            var balloon = onFence(test, fence);
            test.assertTrue(balloon.color() == color, "Placed entity retains the recipe and stack's exact dye ID");
            installed.add(balloon);
        }
        test.assertTrue(installed.size() == 16, "All sixteen colors placed in the actual level");
        installed.forEach(BalloonEntity::discard);
        player.server.getPlayerList().remove(player);
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 140)
    public static void arrowsReleaseAndRemovalsCleanUp(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos at = test.absolutePos(new BlockPos(5, 3, 5));
        level.setBlockAndUpdate(at.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        Mob cow = cow(level, at);
        var blue = new ItemStack(RelictBalloons.item(DyeColor.BLUE), 2);
        test.assertTrue(onMob(player, cow, blue) && blue.getCount() == 1, "Real entity interaction consumes exactly one");
        test.assertTrue(!onMob(player, cow, blue) && blue.getCount() == 1, "Same mob cannot acquire a second balloon");
        var balloon = above(test, cow);
        double oldY = cow.getY();
        for (int i = 0; i < 4; i++) {
            balloon.tick();
            cow.tick();
        }
        test.assertTrue(cow.getY() > oldY + .15 && !cow.isNoGravity(), "Native mob moves upward without overwriting gravity");
        balloon.tick();
        var arrow = EntityType.ARROW.create(level);
        test.assertTrue(arrow != null, "Native arrow loads for the hit test");
        arrow.setPos(balloon.getX() - 1.85, balloon.getY() + .42, balloon.getZ());
        arrow.shoot(1, 0, 0, 1.18F, 0);
        test.assertTrue(level.addFreshEntity(arrow), "Add a real arrow to the fixture world");
        for (int i = 0; i < 4 && !arrow.isRemoved() && !balloon.isRemoved(); i++) arrow.tick();
        test.assertTrue(balloon.isRemoved() && !cow.isNoGravity(), "A native arrow raycast bursts the entity; gravity is unchanged");
        double upward = cow.getDeltaMovement().y();
        for (int i = 0; i < 7; i++) cow.tick();
        test.assertTrue(cow.getDeltaMovement().y() < upward, "Lift is no longer applied once shot");
        test.assertTrue(onMob(player, cow, blue), "Popping releases the ownership slot");
        var second = above(test, cow);
        cow.discard();
        for (int i = 0; i <= 60; i++) second.tick();
        test.assertTrue(second.isRemoved(), "Missing target in a loaded chunk releases and removes the balloon");

        var fence = at.offset(4, -1, 2);
        level.setBlockAndUpdate(fence, Blocks.NETHER_BRICK_FENCE.defaultBlockState());
        var orange = new ItemStack(RelictBalloons.item(DyeColor.ORANGE), 2);
        test.assertTrue(onFence(player, fence, orange), "Nether fence is accepted through the fence tag");
        test.assertTrue(!onFence(player, fence, orange) && orange.getCount() == 1, "Fence refuses duplicate without consumption");
        var fixed = onFence(test, fence);
        level.setBlockAndUpdate(fence, Blocks.AIR.defaultBlockState());
        fixed.tick();
        test.assertTrue(fixed.isRemoved(), "Breaking the fence removes the decoration");
        level.setBlockAndUpdate(fence, Blocks.NETHER_BRICK_FENCE.defaultBlockState());
        test.assertTrue(onFence(player, fence, orange), "Replacing the fence can accept a new decoration");
        onFence(test, fence).discard();
        level.setBlockAndUpdate(fence, Blocks.AIR.defaultBlockState());
        player.server.getPlayerList().remove(player);
        arrow.discard();
        test.succeed();
    }

    /** Deliberately leaves two live balloon entities for a real region- and SavedData-NBT save probe. */
    @GameTest(template = "survival_update", timeoutTicks = 140)
    public static void persistentFenceAndMovingMobSaveProbe(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        // Native GameTest removes its distant room's chunk ticket on exit. Keep this
        // independent persistence fixture in a real force-loaded chunk next to world spawn.
        var base = level.getSharedSpawnPos().offset(10, 4, 10);
        var fixtureChunk=new net.minecraft.world.level.ChunkPos(base);
        level.setChunkForced(fixtureChunk.x,fixtureChunk.z,true);
        level.getChunkAt(base);
        var fence = base;
        level.setBlockAndUpdate(fence, Blocks.OAK_FENCE.defaultBlockState());
        var green = new ItemStack(RelictBalloons.item(DyeColor.LIME), 2);
        test.assertTrue(onFence(player, fence, green), "Place lime balloon by right-click");
        var fixed = reload(test, onFence(test, fence));
        fixed.tick();
        test.assertTrue(fixed.color() == DyeColor.LIME && fixed.fence().orElseThrow().equals(fence)
                && !onFence(player, fence, green) && green.getCount() == 1, "Restored anchor remains reserved");

        level.setBlockAndUpdate(base.offset(3,0,2), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(base.offset(4,0,2), Blocks.GRASS_BLOCK.defaultBlockState());
        var cow = cow(level, base.offset(3,1,2));
        var purple = new ItemStack(RelictBalloons.item(DyeColor.PURPLE), 2);
        test.assertTrue(onMob(player, cow, purple), "Attach purple balloon to cow");
        var balloon = reload(test, above(test, cow));
        balloon.tick();
        test.assertTrue(balloon.targetId() == cow.getId() && balloon.color() == DyeColor.PURPLE, "Same UUID and dye restored");
        var destination = cow.blockPosition().east(16);
        level.getChunkAt(destination);
        cow.setPos(destination.getX() + .5, destination.getY(), destination.getZ() + .5);
        balloon.tick();
        test.assertTrue(balloon.blockPosition().getX() == destination.getX() && balloon.targetId() == cow.getId()
                && !onMob(player, cow, purple) && purple.getCount() == 1, "Following crosses a real chunk boundary without a second tether");
        // Return to the loaded fixture footprint while retaining the very same owner records for the on-disk test.
        var inside = base.offset(4,1,2);
        cow.setPos(inside.getX() + .5, inside.getY(), inside.getZ() + .5);
        balloon.tick();
        System.out.println("RELICT_BALLOON_SAVE_PROBE: fence=" + fence + " lime=" + fixed.getUUID()
                + " mob=" + cow.getUUID() + " purple=" + balloon.getUUID());
        player.server.getPlayerList().remove(player);
        test.succeed();
    }

    private static BalloonEntity reload(GameTestHelper test, BalloonEntity original) {
        ServerLevel level = test.getLevel();
        var saved = new CompoundTag();
        test.assertTrue(original.save(saved), "Native Entity.save writes the tether and color");
        original.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        var replacement = RelictBalloons.BALLOON.get().create(level);
        test.assertTrue(replacement != null, "Recreate balloon for a native NBT reload");
        replacement.load(saved);
        test.assertTrue(replacement.getUUID().equals(original.getUUID()) && level.addFreshEntity(replacement),
                "Unload/reload retains exact balloon UUID and joins the level");
        return replacement;
    }

    private static Mob cow(ServerLevel level, BlockPos pos) {
        var mob = EntityType.COW.create(level);
        if (mob == null) throw new IllegalStateException("Missing vanilla cow");
        mob.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        if (!level.addFreshEntity(mob)) throw new IllegalStateException("Cow fixture rejected");
        return mob;
    }

    private static boolean onFence(ServerPlayer player, BlockPos fence, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(fence), Direction.UP, fence, false);
        return stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
    }

    private static boolean onMob(ServerPlayer player, Mob mob, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var event = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(player, InteractionHand.MAIN_HAND, mob));
        return event.isCanceled() && event.getCancellationResult().consumesAction();
    }

    private static BalloonEntity onFence(GameTestHelper test, BlockPos fence) {
        var found = test.getLevel().getEntitiesOfClass(BalloonEntity.class, new AABB(fence).inflate(5),
                e -> e.fence().filter(fence::equals).isPresent());
        test.assertTrue(found.size() == 1, "Exactly one real fence balloon found at " + fence + ": " + found.size());
        return found.getFirst();
    }

    private static BalloonEntity above(GameTestHelper test, Mob mob) {
        var found = test.getLevel().getEntitiesOfClass(BalloonEntity.class, mob.getBoundingBox().inflate(5),
                e -> e.isAlive() && e.fence().isEmpty());
        test.assertTrue(found.size() == 1, "Exactly one mob balloon is in the fixture");
        return found.getFirst();
    }
}
