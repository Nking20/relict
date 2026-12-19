package com.foam.relict.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

final class AlbumPortalLinks extends SavedData {
    private static final Factory<AlbumPortalLinks> FACTORY = new Factory<>(AlbumPortalLinks::new, AlbumPortalLinks::load);
    private final Map<Endpoint, Endpoint> links = new HashMap<>();
    private final Map<Bucket, Set<Endpoint>> gates = new HashMap<>();
    private record Bucket(ResourceKey<Level> dimension,long chunk) {
        Bucket(Endpoint endpoint) {
            this(endpoint.dimension(),ChunkPos.asLong(endpoint.album()));
        }
    }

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

    void remember(Endpoint endpoint) {
        if(gates.computeIfAbsent(new Bucket(endpoint),ignored->new HashSet<>()).add(endpoint))setDirty();
    }

    void forget(Endpoint endpoint) {
        var key=new Bucket(endpoint);
        var bucket=gates.get(key);
        if(bucket!=null&&bucket.remove(endpoint)) {
            if(bucket.isEmpty())gates.remove(key);
            setDirty();
        }
        unlink(endpoint);
    }

    List<Endpoint> nearby(ResourceKey<Level> dimension,BlockPos origin,int radius) {
        var result=new ArrayList<Endpoint>();
        int radiusSquared=radius*radius;
        for(int x=(origin.getX()-radius)>>4;x<=(origin.getX()+radius)>>4;x++) {
            for(int z=(origin.getZ()-radius)>>4;z<=(origin.getZ()+radius)>>4;z++) {
                for(var known:gates.getOrDefault(new Bucket(dimension,ChunkPos.asLong(x,z)),Set.of())) {
                    int dx=origin.getX()-known.album().getX(),dz=origin.getZ()-known.album().getZ();
                    if(dx*dx+dz*dz<=radiusSquared)result.add(known);
                }
            }
        }
        result.sort(Comparator.<Endpoint>comparingDouble(e->e.album().distSqr(origin))
                .thenComparingLong(e->e.album().asLong()));
        return result;
    }

    boolean linkIfFree(Endpoint outside,Endpoint inside) {
        if(inside.equals(peer(outside))&&outside.equals(peer(inside)))return true;
        if(peer(outside)!=null||peer(inside)!=null)return false;
        links.put(outside,inside);
        links.put(inside,outside);
        remember(outside);
        remember(inside);
        setDirty();
        return true;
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
                data.remember(outside);
                data.remember(inside);
            }
        }
        var known=tag.getList("Active",Tag.TAG_COMPOUND);
        for(int i=0;i<known.size();i++){
            var gate=Endpoint.load(known.getCompound(i));
            if(gate!=null)data.gates.computeIfAbsent(new Bucket(gate),ignored->new HashSet<>()).add(gate);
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
        var known=new ListTag();
        gates.values().forEach(bucket->bucket.forEach(endpoint->known.add(endpoint.save())));
        tag.put("Active",known);
        return tag;
    }
}
