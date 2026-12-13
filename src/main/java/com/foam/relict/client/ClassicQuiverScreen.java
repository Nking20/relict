package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.prim.ClassicQuiverItem;
import com.foam.relict.prim.ClassicQuiverMenu;
import com.foam.relict.prim.PrimContent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClassicQuiverScreen extends AbstractContainerScreen<ClassicQuiverMenu> {
    public ClassicQuiverScreen(ClassicQuiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 154;
        inventoryLabelY = 61;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(PrimContent.QUIVER_MENU.get(), ClassicQuiverScreen::new);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff202020);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - 2, 0xffc6c6c6);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xff393939);
            graphics.fill(x, y, x + 17, y + 17, 0xffffffff);
            graphics.fill(x, y, x + 16, y + 16, 0xff8b8b8b);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        var count = Component.translatable("tooltip.relict.quiver.arrows", menu.arrowCount(), ClassicQuiverItem.CAPACITY);
        graphics.drawString(font, count, (imageWidth - font.width(count)) / 2, 22, 0x404040, false);
    }
}
