package com.foam.relict.addition.balloon;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** A tether's ownership stays reserved while the entity/chunk is not loaded. */
final class BalloonBindings extends SavedData {
    private static final Factory<BalloonBindings> FACTORY = new Factory<>(BalloonBindings::new, BalloonBindings::load);
    private final Map<Anchor, UUID> anchors = new HashMap<>();

    record Anchor(BlockPos fence, UUID mob) {
        static Anchor fence(BlockPos pos) { return new Anchor(pos.immutable(), null); }
        static Anchor mob(UUID uuid) { return new Anchor(null, uuid); }

        static Anchor read(CompoundTag tag) {
            if (tag.hasUUID("Mob")) return mob(tag.getUUID("Mob"));
            return tag.contains("Fence", Tag.TAG_LONG) ? fence(BlockPos.of(tag.getLong("Fence"))) : null;
        }

        void write(CompoundTag tag) {
            if (mob != null) tag.putUUID("Mob", mob);
            else tag.putLong("Fence", fence.asLong());
        }
    }

    static BalloonBindings get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "relict_balloon_bindings");
    }

    boolean claim(Anchor anchor, UUID owner) {
        UUID existing = anchors.putIfAbsent(anchor, owner);
        if (existing != null) return owner.equals(existing);
        setDirty();
        return true;
    }

    void release(Anchor anchor, UUID owner) {
        if (anchors.remove(anchor, owner)) setDirty();
    }

    private static BalloonBindings load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new BalloonBindings();
        ListTag entries = tag.getList("Bindings", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            Anchor anchor = Anchor.read(entry);
            if (anchor != null && entry.hasUUID("Balloon")) data.anchors.putIfAbsent(anchor, entry.getUUID("Balloon"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var entries = new ListTag();
        anchors.forEach((anchor, entity) -> {
            var entry = new CompoundTag();
            anchor.write(entry);
            entry.putUUID("Balloon", entity);
            entries.add(entry);
        });
        tag.put("Bindings", entries);
        return tag;
    }
}
