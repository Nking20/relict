package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyMenu;
import com.foam.relict.registry.ModCreativeTabs;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import java.util.HashSet;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class Prim030TrophyGameTest {
    private Prim030TrophyGameTest() {}

    @GameTest(batch = "prim030_trophy", templateNamespace = "minecraft", template = "igloo/top")
    public static void trophyCatalogEditorAndCommand(GameTestHelper test) {
        var level = test.getLevel();
        var tab = ModCreativeTabs.TROPHIES.get();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
        var tabSubjects = new HashSet<ResourceLocation>();
        for (var stack : tab.getDisplayItems()) {
            if (!stack.is(AprilContent.TROPHY_ITEM.get())) continue;
            var data = stack.get(AprilContent.TROPHY_DATA.get());
            test.assertTrue(data != null && data.grade() == MobTrophy.Grade.GRASS && !data.shiny()
                    && tabSubjects.add(data.subject()), "Creative trophy has unique grass-grade data");
        }
        test.assertTrue(tabSubjects.equals(new HashSet<>(MobTrophy.subjects()))
                        && tabSubjects.contains(ResourceLocation.fromNamespaceAndPath("relict", "mega_spud"))
                        && tabSubjects.contains(ResourceLocation.fromNamespaceAndPath("relict", "old_squid")),
                "The creative tab contains every registered subject, including Mega Spud and the classic squid");
        for (String mob : List.of("batato", "poisonous_potato_zombie", "toxifin", "plaguewhale")) {
            var id = AprilContent.id(mob);
            test.assertTrue(tabSubjects.contains(id) && MobTrophy.validSubject(id),
                    id + " is eligible for a trophy and appears in the creative catalog");
        }

        int combinations = 0;
        for (var subject : MobTrophy.subjects()) {
            for (var grade : MobTrophy.Grade.values()) {
                for (boolean shiny : new boolean[] {false, true}) {
                    var data = new MobTrophy.Data(subject, grade, shiny);
                    var stack = MobTrophy.stack(data);
                    var stored = ItemStack.parse(level.registryAccess(), stack.save(level.registryAccess())).orElseThrow();
                    var packet = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
                    try {
                        ItemStack.STREAM_CODEC.encode(packet, stored);
                        var received = ItemStack.STREAM_CODEC.decode(packet);
                        test.assertTrue(data.equals(received.get(AprilContent.TROPHY_DATA.get())),
                                "Trophy variant survives disk and network encoding");
                    } finally {
                        packet.release();
                    }
                    combinations++;
                }
            }
        }
        test.assertTrue(combinations == tabSubjects.size() * MobTrophy.Grade.values().length * 2,
                "Every registered trophy variant was checked");

        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.CREATIVE);
        player.setShiftKeyDown(true);
        var held = MobTrophy.stack(new MobTrophy.Data(MobTrophy.subjects().getFirst(), MobTrophy.Grade.GRASS, false));
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        held.getItem().use(level, player, InteractionHand.MAIN_HAND);
        test.assertTrue(player.containerMenu instanceof MobTrophyMenu, "Creative sneak-use opens the editor");
        var menu = (MobTrophyMenu) player.containerMenu;
        var dragon = AprilContent.id("red_dragon");
        var selected = new MobTrophy.Data(dragon, MobTrophy.Grade.DIAMOND, true);
        test.assertTrue(menu.clickMenuButton(player, MobTrophyMenu.SUBJECT_START + menu.subjects().indexOf(dragon))
                && menu.clickMenuButton(player, MobTrophy.Grade.DIAMOND.ordinal())
                && menu.clickMenuButton(player, MobTrophyMenu.TOGGLE_SHINY)
                && menu.clickMenuButton(player, MobTrophyMenu.APPLY)
                && selected.equals(held.get(AprilContent.TROPHY_DATA.get())), "Creative edits reach the bound item");
        player.setItemInHand(InteractionHand.MAIN_HAND, held.copy());
        test.assertTrue(!menu.clickMenuButton(player, MobTrophyMenu.APPLY), "Replacing the held stack invalidates the editor");
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.setGameMode(GameType.SURVIVAL);
        test.assertTrue(!menu.clickMenuButton(player, MobTrophyMenu.APPLY), "Survival cannot apply a menu action");
        player.closeContainer();
        held.getItem().use(level, player, InteractionHand.MAIN_HAND);
        test.assertTrue(!(player.containerMenu instanceof MobTrophyMenu), "Survival cannot open the editor");

        var dispatcher = level.getServer().getCommands().getDispatcher();
        var source = player.createCommandSourceStack().withPermission(2);
        String command = "prim trophy give @s relict:red_dragon diamond true";
        assertRejected(test, () -> dispatcher.execute(command, source));
        assertRejected(test, () -> dispatcher.execute(command, source.withPermission(0)));
        var suggestions = dispatcher.getCompletionSuggestions(dispatcher.parse("prim trophy give @s relict:red_", source)).join();
        test.assertTrue(suggestions.isEmpty() && player.getInventory().countItem(AprilContent.TROPHY_ITEM.get()) == 1
                        && selected.equals(held.get(AprilContent.TROPHY_DATA.get())),
                "The removed command offers no completions or extra trophies and keeps the existing editor data");
        test.succeed();
    }

    private static void assertRejected(GameTestHelper test, CommandAction action) {
        try {
            action.run();
            test.fail("Invalid trophy command was accepted");
        } catch (CommandSyntaxException expected) {
            // Rejected at the Brigadier permission or argument boundary.
        }
    }

    @FunctionalInterface
    private interface CommandAction { int run() throws CommandSyntaxException; }
}
