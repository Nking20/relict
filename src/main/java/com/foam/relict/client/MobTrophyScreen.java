package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyMenu;
import com.foam.relict.prim.PrimContent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class MobTrophyScreen extends AbstractContainerScreen<MobTrophyMenu> {
    private static final int ROWS = 5;
    private final Button[] subjects = new Button[ROWS];
    private Button previous, next, grade, shiny, apply;
    private int page;
    private int lastIndex = -1;
    private MobTrophy.Data shown;
    private LivingEntity preview;
    private ItemStack base = ItemStack.EMPTY;

    public MobTrophyScreen(MobTrophyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 260;
        imageHeight = 182;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(PrimContent.TROPHY_MENU.get(), MobTrophyScreen::new);
    }

    @Override
    protected void init() {
        super.init();
        page = menu.subjectIndex() / ROWS;
        for (int row = 0; row < ROWS; row++) {
            int index = row;
            subjects[row] = button(10, 32 + row * 22, 121, Component.empty(),
                    () -> send(MobTrophyMenu.SUBJECT_START + page * ROWS + index));
        }
        previous = button(10, 151, 26, Component.literal("<"), () -> { page--; refresh(); });
        next = button(105, 151, 26, Component.literal(">"), () -> { page++; refresh(); });
        grade = button(143, 106, 107, Component.empty(),
                () -> send((menu.grade().ordinal() + 1) % MobTrophy.Grade.values().length));
        shiny = button(143, 128, 107, Component.empty(), () -> send(MobTrophyMenu.TOGGLE_SHINY));
        apply = button(143, 151, 107, Component.translatable("menu.relict.trophy.apply"), () -> send(MobTrophyMenu.APPLY));
        refresh();
    }

    private Button button(int x, int y, int width, Component label, Runnable action) {
        return addRenderableWidget(Button.builder(label, ignored -> action.run())
                .bounds(leftPos + x, topPos + y, width, 20).build());
    }

    private void send(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private int pages() { return Math.max(1, (menu.subjects().size() + ROWS - 1) / ROWS); }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    private void refresh() {
        var data = menu.data();
        if (lastIndex != menu.subjectIndex()) {
            lastIndex = menu.subjectIndex();
            page = menu.subjectIndex() / ROWS;
        }
        for (int row = 0; row < ROWS; row++) {
            int index = page * ROWS + row;
            var button = subjects[row];
            button.visible = index < menu.subjects().size();
            if (!button.visible) continue;
            var id = menu.subjects().get(index);
            var label = BuiltInRegistries.ENTITY_TYPE.getOptional(id).<Component>map(EntityType::getDescription)
                    .orElseGet(() -> Component.literal(id.toString()));
            if (menu.readOnly()) {
                var color = menu.best(index) == 0 ? ChatFormatting.GRAY
                        : menu.bestShiny(index) > 0 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GREEN;
                label = Component.literal(menu.best(index) == 0 ? "– " : menu.bestShiny(index) > 0 ? "★ " : "✓ ")
                        .append(label).withStyle(color);
            }
            button.setMessage(index == menu.subjectIndex() ? label.copy().withStyle(ChatFormatting.UNDERLINE) : label);
        }
        previous.active = page > 0;
        next.active = page + 1 < pages();
        grade.visible = shiny.visible = apply.visible = !menu.readOnly();
        apply.active = !menu.subjects().isEmpty();
        grade.setMessage(Component.translatable("menu.relict.trophy.grade",
                Component.translatable("tooltip.relict.trophy." + menu.grade().getSerializedName())));
        shiny.setMessage(Component.translatable(menu.shiny() ? "menu.relict.trophy.shiny_on" : "menu.relict.trophy.shiny_off"));
        if (data == null) {
            shown = null;
            preview = null;
            base = ItemStack.EMPTY;
        } else if (!data.equals(shown)) {
            if (shown == null || !shown.subject().equals(data.subject())) {
                preview = MobTrophyRenderer.createDisplay(minecraft.level, data.subject())
                        .filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).orElse(null);
            }
            base = MobTrophy.stack(data);
            shown = data;
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff222523);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - 2, 0xff414741);
        graphics.fill(leftPos + 143, topPos + 32, leftPos + 250, topPos + 101, 0xff262b25);
        if (preview != null) {
            int scale = Math.round(37 / Math.max(1, Math.max(preview.getBbWidth(), preview.getBbHeight())));
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, leftPos + 148, topPos + 35,
                    leftPos + 245, topPos + 92, Math.max(4, scale), 0.12F, mouseX, mouseY, preview);
        }
        if (!base.isEmpty()) graphics.renderItem(base, leftPos + 188, topPos + 83);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 10, 11, 0xf1efe7, false);
        graphics.drawString(font, Component.translatable("menu.relict.trophy.preview"), 143, 20, 0xe0ddcf, false);
        graphics.drawCenteredString(font, (page + 1) + " / " + pages(), 70, 157, 0xe0ddcf);
        if (menu.readOnly()) {
            if (shown == null) {
                graphics.drawCenteredString(font, Component.translatable("menu.relict.trophy.unseen"), 196, 61, 0xb3bbad);
            } else {
                var best = Component.translatable("tooltip.relict.trophy." + shown.grade().getSerializedName());
                int rank = menu.bestShiny(menu.subjectIndex());
                var foil = Component.translatable(rank == 0 ? "menu.relict.trophy.none"
                        : "tooltip.relict.trophy." + MobTrophy.Grade.values()[rank - 1].getSerializedName());
                graphics.drawCenteredString(font, Component.translatable("menu.relict.trophy.best", best), 196, 111, 0xf1efe7);
                graphics.drawCenteredString(font, Component.translatable("menu.relict.trophy.foil", foil), 196, 129, 0xe6b2ff);
            }
            graphics.drawCenteredString(font, Component.translatable("menu.relict.trophy.total", menu.collected(),
                    menu.subjects().size()), 196, 157, 0xb1ea92);
        }
    }
}
