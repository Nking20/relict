package com.foam.relict.world;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

final class AlbumPortalLinks extends SavedData {
    private static final Factory<AlbumPortalLinks> FACTORY = new Factory<>(AlbumPortalLinks::new, AlbumPortalLinks::load);
    private final Map<Endpoint, Endpoint> links = new HashMap<>();

    record Endpoint(ResourceKey<Level> dimension, BlockPos album) {
        Endpoint {
            album = album.immutable();
        }

        private CompoundTag save() {
            var tag = new CompoundTag();
            tag.putString("Dimension", dimension.location().toString());
            tag.putLong("Album", album.asLong());
            return tag;
        }

        private static Endpoint load(CompoundTag tag) {
            var dimension = ResourceLocation.tryParse(tag.getString("Dimension"));
            return dimension == null || !tag.contains("Album", Tag.TAG_LONG) ? null
                    : new Endpoint(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(tag.getLong("Album")));
        }
    }

    static AlbumPortalLinks get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "relict_album_portals");
    }

    Endpoint peer(Endpoint endpoint) {
        return links.get(endpoint);
    }

    void link(Endpoint outside, Endpoint inside) {
        unlink(outside);
        unlink(inside);
        links.put(outside, inside);
        links.put(inside, outside);
        setDirty();
    }

    void unlink(Endpoint endpoint) {
        var peer = links.remove(endpoint);
        if (peer != null) {
            links.remove(peer);
            setDirty();
        }
    }

    private static AlbumPortalLinks load(CompoundTag tag, HolderLookup.Provider lookup) {
        var data = new AlbumPortalLinks();
        var pairs = tag.getList("Pairs", Tag.TAG_COMPOUND);
        for (int index = 0; index < pairs.size(); index++) {
            var pair = pairs.getCompound(index);
            var outside = Endpoint.load(pair.getCompound("Outside"));
            var inside = Endpoint.load(pair.getCompound("Inside"));
            if (outside != null && inside != null && !outside.dimension.equals(OldWorldKeys.OLD_WORLD)
                    && inside.dimension.equals(OldWorldKeys.OLD_WORLD)
                    && data.peer(outside) == null && data.peer(inside) == null) {
                data.links.put(outside, inside);
                data.links.put(inside, outside);
            }
        }
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        var pairs = new ListTag();
        links.forEach((outside, inside) -> {
            if (outside.dimension.equals(OldWorldKeys.OLD_WORLD)) return;
            var pair = new CompoundTag();
            pair.put("Outside", outside.save());
            pair.put("Inside", inside.save());
            pairs.add(pair);
        });
        tag.put("Pairs", pairs);
        return tag;
    }
}
