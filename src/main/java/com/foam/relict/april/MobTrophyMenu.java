package com.foam.relict.april;

import com.foam.relict.prim.PrimContent;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class MobTrophyMenu extends AbstractContainerMenu {
    public static final int TOGGLE_SHINY = 5;
    public static final int APPLY = 6;
    public static final int SUBJECT_START = 10;
    private static final MobTrophy.Grade[] GRADES = MobTrophy.Grade.values();

    private final List<ResourceLocation> subjects = MobTrophy.subjects();
    private static final String JOURNAL = "relict:TrophyJournal";
    private final SimpleContainerData selection = new SimpleContainerData(4);
    private final SimpleContainerData records = new SimpleContainerData(subjects.size());
    private final InteractionHand hand;
    private final ItemStack held;
    private final int slot;

    public MobTrophyMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public MobTrophyMenu(int id, Inventory inventory, InteractionHand hand) {
        super(PrimContent.TROPHY_MENU.get(), id);
        this.hand = hand;
        // The network constructor lacks the opening hand. Its inventory already carries
        // the synced item; infer the display preview without changing menu data-slot indices.
        held = hand == null ? previewStack(inventory.player) : inventory.player.getItemInHand(hand);
        slot = inventory.selected;
        selection.set(3, MobTrophy.creativePlayer(inventory.player) ? 0 : 1);
        if (readOnly() && inventory.player instanceof ServerPlayer player) {
            for (var stack : inventory.items) if (stack.is(AprilContent.TROPHY_ITEM.get())) record(player, stack);
            record(player, held);
            var journal = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(JOURNAL);
            for (int i = 0; i < subjects.size(); i++) records.set(i, journal.getInt(subjects.get(i).toString()));
        }
        var data = MobTrophy.displayData(held);
        if (hand != null && data != null) {
            selection.set(0, Math.max(0, subjects.indexOf(data.subject())));
            selection.set(1, data.grade().ordinal());
            selection.set(2, data.shiny() ? 1 : 0);
        }
        addDataSlots(selection);
        addDataSlots(records);
    }

    private static ItemStack previewStack(Player player) {
        var main = player.getMainHandItem();
        if (main.is(AprilContent.TROPHY_ITEM.get())) return main;
        var off = player.getOffhandItem();
        return off.is(AprilContent.TROPHY_ITEM.get()) ? off : ItemStack.EMPTY;
    }

    // Two three-bit fields per subject. Zero means unseen, grade indices start at one.
    static void record(ServerPlayer player, ItemStack stack) {
        var data = MobTrophy.displayData(stack);
        if (data == null) return;
        var root = player.getPersistentData();
        var persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        var journal = persisted.getCompound(JOURNAL);
        String key = data.subject().toString();
        int previous = journal.getInt(key);
        int rank = data.grade().ordinal() + 1;
        int next = Math.max(previous & 7, rank) | (Math.max((previous >> 3) & 7, data.shiny() ? rank : 0) << 3);
        if (next == previous || !MobTrophy.validSubject(data.subject())) return;
        journal.putInt(key, next);
        if (!persisted.contains(JOURNAL)) persisted.put(JOURNAL, journal);
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public boolean readOnly() { return selection.get(3) != 0; }
    public int best(int index) { return Math.min(GRADES.length, records.get(index) & 7); }
    public int bestShiny(int index) { return Math.min(GRADES.length, (records.get(index) >> 3) & 7); }
    public int collected() {
        int count = 0;
        for (int i = 0; i < subjects.size(); i++) if (best(i) > 0) count++;
        return count;
    }

    public List<ResourceLocation> subjects() { return subjects; }
    public int subjectIndex() { return selection.get(0); }
    public MobTrophy.Grade grade() { return GRADES[selection.get(1)]; }
    public boolean shiny() { return selection.get(2) != 0; }

    public MobTrophy.Data data() {
        int index = subjectIndex();
        if (index < 0 || index >= subjects.size()) return null;
        if (!readOnly()) {
            var original = MobTrophy.displayData(held);
            return new MobTrophy.Data(subjects.get(index), grade(), shiny(), original == null || original.showBase());
        }
        int rank = best(index);
        return rank == 0 ? null : new MobTrophy.Data(subjects.get(index), GRADES[rank - 1], bestShiny(index) == rank);
    }

    @Override
    public boolean stillValid(Player player) {
        return !player.isSpectator() && (readOnly() || MobTrophy.creativePlayer(player))
                && (hand == null || held.is(AprilContent.TROPHY_ITEM.get())
                && (hand != InteractionHand.MAIN_HAND || player.getInventory().selected == slot)
                && player.getItemInHand(hand) == held);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer) || hand == null || !stillValid(player)) return false;
        if (id >= SUBJECT_START && id - SUBJECT_START < subjects.size()) {
            selection.set(0, id - SUBJECT_START);
            return true;
        }
        if (readOnly() || !MobTrophy.creativePlayer(player)) return false;
        if (id >= 0 && id < GRADES.length) {
            selection.set(1, id);
        } else if (id == TOGGLE_SHINY) {
            selection.set(2, shiny() ? 0 : 1);
        } else if (id == APPLY) {
            var chosen = data();
            if (chosen == null || !MobTrophy.validSubject(chosen.subject())) return false;
            held.set(AprilContent.TROPHY_DATA.get(), chosen);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        } else {
            return false;
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
