package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyBlock;
import com.foam.relict.april.MobTrophyBlockEntity;
import com.foam.relict.april.MobTrophyMenu;
import com.foam.relict.registry.ModItems;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_trophy_pedestal_test")
@PrefixGameTestTemplate(false)
public final class TrophyPedestalGameTest {
    @GameTest(template = "survival_update")
    public static void pickaxeBreakWearReplace(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        try {
            player.setGameMode(GameType.SURVIVAL);
            var pos = test.absolutePos(new BlockPos(3, 3, 3));
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            player.moveTo(pos.getX() + 1.6, pos.getY(), pos.getZ() + .5, 0, 0);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            var vanillaPick = new ItemStack(Items.IRON_PICKAXE);
            var relictPick = new ItemStack(ModItems.IRON_PICKAXE.get());
            var name = Component.literal("Field collection");
            for (boolean shiny : new boolean[] { false, true }) {
                var rank = shiny ? MobTrophy.Grade.DIAMOND : MobTrophy.Grade.STONE;
                var subject = AprilContent.id("diamond_chicken");
                var visible = new MobTrophy.Data(subject, rank, shiny);
                var hidden = new MobTrophy.Data(subject, rank, shiny, false);
                var original = MobTrophy.stack(visible);
                original.set(DataComponents.CUSTOM_NAME, name);
                place(test, player, pos, original);
                var state = level.getBlockState(pos);
                test.assertTrue(state.getValue(MobTrophyBlock.SHOW_BASE), "Default placed pedestal is visible");
                player.setItemInHand(InteractionHand.MAIN_HAND, vanillaPick);
                test.assertTrue(player.gameMode.useItemOn(player, level, vanillaPick, InteractionHand.MAIN_HAND, hit)
                        .consumesAction(), "Vanilla pickaxe right-click is consumed by the trophy");
                state = level.getBlockState(pos);
                var trophy = (MobTrophyBlockEntity) level.getBlockEntity(pos);
                test.assertTrue(!state.getValue(MobTrophyBlock.SHOW_BASE) && hidden.equals(trophy.data())
                        && !state.getShape(level, pos).isEmpty() && vanillaPick.getDamageValue() == 0,
                        "Hidden pedestal updates real blockstate, keeps a hitbox and does not damage the pickaxe");
                test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).isEmpty(),
                        "Toggling does not drop a pedestal or trophy");

                var restored = new MobTrophyBlockEntity(pos, state);
                restored.loadWithComponents(trophy.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
                var clientCopy = new MobTrophyBlockEntity(pos, state);
                clientCopy.loadWithComponents(trophy.getUpdateTag(level.registryAccess()), level.registryAccess());
                test.assertTrue(hidden.equals(restored.data()) && hidden.equals(clientCopy.data()),
                        "Chunk NBT and block-entity synchronization both preserve the hidden state");
                var picked = AprilContent.TROPHY.get().getCloneItemStack(level, pos, state);
                test.assertTrue(hidden.equals(MobTrophy.displayData(picked)) && name.equals(picked.get(DataComponents.CUSTOM_NAME)),
                        "Pick block retains the complete trophy including base visibility and name");

                var reclaimed = breakAndRecover(test, player, pos);
                var reloaded = ItemStack.parse(level.registryAccess(), reclaimed.save(level.registryAccess())).orElseThrow();
                test.assertTrue(hidden.equals(MobTrophy.displayData(reloaded)) && name.equals(reloaded.get(DataComponents.CUSTOM_NAME)),
                        "The broken and reloaded item retains the hidden pedestal and name");
                player.setItemInHand(InteractionHand.MAIN_HAND, reloaded);
                reloaded.getItem().use(level, player, InteractionHand.MAIN_HAND);
                player.doTick();
                var worn = player.getItemBySlot(EquipmentSlot.HEAD);
                test.assertTrue(hidden.equals(MobTrophy.displayData(worn))
                        && player.getAttributeValue(Attributes.ARMOR) == 2 + .5 * rank.ordinal()
                        && player.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == (shiny ? 2 : 0),
                        "Wearing a hidden trophy keeps its exact armor and sparkle bonuses");
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                place(test, player, pos, worn);
                test.assertTrue(!level.getBlockState(pos).getValue(MobTrophyBlock.SHOW_BASE),
                        "Replacing the worn trophy does not restore the base");
                var stick = new ItemStack(Items.STICK);
                player.setItemInHand(InteractionHand.MAIN_HAND, stick);
                test.assertTrue(player.gameMode.useItemOn(player, level, stick, InteractionHand.MAIN_HAND, hit).consumesAction()
                        && hidden.equals(((MobTrophyBlockEntity) level.getBlockEntity(pos)).data()),
                        "Non-pickaxe right-click follows the existing sound interaction without toggling");
                player.setItemInHand(InteractionHand.MAIN_HAND, relictPick);
                test.assertTrue(player.gameMode.useItemOn(player, level, relictPick, InteractionHand.MAIN_HAND, hit).consumesAction()
                        && level.getBlockState(pos).getValue(MobTrophyBlock.SHOW_BASE) && relictPick.getDamageValue() == 0,
                        "Relict pickaxe restores the grade's stand without taking durability");
                test.assertTrue(visible.equals(MobTrophy.displayData(breakAndRecover(test, player, pos))),
                        "A second break recovers precisely one visible trophy");
            }
        } finally {
            player.server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void legacyNetworkAndUpgrades(GameTestHelper test) {
        var level = test.getLevel();
        var subject = AprilContent.id("old_cow");
        var name = Component.literal("Named trophy");
        var legacy = new CompoundTag();
        legacy.putString("subject", subject.toString());
        legacy.putString("grade", "grass");
        var visible = MobTrophy.Data.CODEC.parse(NbtOps.INSTANCE, legacy).getOrThrow();
        test.assertTrue(visible.showBase() && !visible.shiny(), "Legacy serialized data defaults to a visible base");
        var oldBlock = new MobTrophyBlockEntity(test.absolutePos(new BlockPos(3, 3, 3)), AprilContent.TROPHY.get().defaultBlockState());
        var savedBlock = new CompoundTag();
        savedBlock.put("Trophy", legacy);
        oldBlock.loadWithComponents(savedBlock, level.registryAccess());
        test.assertTrue(visible.equals(oldBlock.data()), "Existing block-entity NBT loads as visible");
        var visibleStack = MobTrophy.stack(visible);
        var hiddenData = new MobTrophy.Data(subject, MobTrophy.Grade.GRASS, false, false);
        var hidden = MobTrophy.stack(hiddenData);
        hidden.set(DataComponents.CUSTOM_NAME, name);
        test.assertTrue(!ItemStack.isSameItemSameComponents(visibleStack, MobTrophy.stack(hiddenData)),
                "Different pedestal variants never merge into the same item stack");
        for (var item : List.of(visibleStack, hidden)) {
            var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            try {
                ItemStack.STREAM_CODEC.encode(buf, item);
                var received = ItemStack.STREAM_CODEC.decode(buf);
                test.assertTrue(ItemStack.isSameItemSameComponents(item, received) && !buf.isReadable(),
                        "Item networking retains the full variant without changing codec framing");
            } finally {
                buf.release();
            }
        }
        var recipe = (CraftingRecipe) level.getRecipeManager().byKey(AprilContent.id("trophy_upgrade")).orElseThrow().value();
        var matching = CraftingInput.of(2, 1, List.of(MobTrophy.stack(hiddenData), hidden));
        var mixed = CraftingInput.of(2, 1, List.of(visibleStack, hidden));
        var upgraded = recipe.assemble(matching, level.registryAccess());
        test.assertTrue(recipe.matches(matching, level) && !recipe.matches(mixed, level)
                && new MobTrophy.Data(subject, MobTrophy.Grade.STONE, false, false).equals(MobTrophy.displayData(upgraded))
                && name.equals(upgraded.get(DataComponents.CUSTOM_NAME)),
                "Grade upgrade retains hidden base and name, and mixed variants don't silently merge");
        var player = test.makeMockServerPlayerInLevel();
        try {
            player.setGameMode(GameType.CREATIVE);
            player.setItemInHand(InteractionHand.MAIN_HAND, upgraded);
            var editor = new MobTrophyMenu(0, player.getInventory(), InteractionHand.MAIN_HAND);
            test.assertTrue(editor.clickMenuButton(player, MobTrophy.Grade.GOLD.ordinal())
                    && editor.clickMenuButton(player, MobTrophyMenu.TOGGLE_SHINY)
                    && editor.clickMenuButton(player, MobTrophyMenu.APPLY)
                    && new MobTrophy.Data(subject, MobTrophy.Grade.GOLD, true, false).equals(MobTrophy.displayData(upgraded))
                    && name.equals(upgraded.get(DataComponents.CUSTOM_NAME)), "Grade and shiny editing retain display state and name");
        } finally {
            player.server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    private static void place(GameTestHelper test, ServerPlayer player, BlockPos pos, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, .5, 0), Direction.UP, pos.below(), false);
        var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit);
        test.assertTrue(AprilContent.TROPHY_ITEM.get().place(context).consumesAction(), "Real BlockItem placement succeeds");
    }

    private static ItemStack breakAndRecover(GameTestHelper test, ServerPlayer player, BlockPos pos) {
        var level = test.getLevel();
        test.assertTrue(level.destroyBlock(pos, true, player), "The placed trophy is still breakable");
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
        test.assertTrue(drops.size() == 1 && drops.getFirst().getItem().is(AprilContent.TROPHY_ITEM.get())
                && drops.getFirst().getItem().getCount() == 1, "Breaking drops exactly one trophy and no stand items");
        var recovered = drops.getFirst().getItem().copy();
        drops.getFirst().discard();
        return recovered;
    }
}
