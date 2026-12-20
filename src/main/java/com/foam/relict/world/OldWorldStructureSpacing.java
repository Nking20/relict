package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.google.common.cache.CacheBuilder;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Resolve conflicts before structure references or blocks are generated, independent of chunk load order. */
final class OldWorldStructureSpacing {
    private static final int CLEARANCE = 6;
    // The 255-block historical pyramid has a larger footprint than other Relict buildings.
    private static final int BUILDING_REACH = 64, PYRAMID_REACH = 144;
    private record Candidate(ChunkGeneratorStructureState state, Holder<StructureSet> set, ChunkPos chunk) {}
    private record Footprint(ResourceLocation id, ChunkPos chunk, BoundingBox box, boolean surface) {
        long area() { return (long)box.getXSpan()*box.getZSpan(); }
    }
    private final com.google.common.cache.Cache<Candidate, Optional<Footprint>> predictions =
            CacheBuilder.newBuilder().maximumSize(4096).build();

    void removeOverlaps(OldWorldChunkGenerator generator, RegistryAccess registries, ChunkGeneratorStructureState state,
                        ChunkAccess chunk, StructureTemplateManager templates, Set<Structure> existing) {
        var structures = registries.registryOrThrow(Registries.STRUCTURE);
        var local = chunk.getAllStarts().values().stream().filter(StructureStart::isValid)
                .filter(start -> participates(structures.getKey(start.getStructure()),start.getStructure())).toList();
        if(local.isEmpty()) return;
        for(var start:local) {
            if(existing.contains(start.getStructure())) continue;
            var current=footprint(structures.getKey(start.getStructure()),start);
            boolean conflict=local.stream().filter(other -> other!=start).anyMatch(other -> {
                var neighbor=footprint(structures.getKey(other.getStructure()),other);
                return overlaps(current,neighbor)&&(existing.contains(other.getStructure())||wins(neighbor,current));
            });
            if(conflict||hasPreferredNeighbor(generator,registries,state,chunk,templates,current))
                chunk.setStartForStructure(start.getStructure(),StructureStart.INVALID_START);
        }
    }

    private boolean hasPreferredNeighbor(OldWorldChunkGenerator generator, RegistryAccess registries,
                                         ChunkGeneratorStructureState state, ChunkAccess chunk,
                                         StructureTemplateManager templates, Footprint current) {
        if(current.id.getPath().equals("brick_pyramid"))return false;
        var registry=registries.registryOrThrow(Registries.STRUCTURE);
        for(var set:state.possibleStructureSets()) {
            if(!(set.value().placement() instanceof RandomSpreadStructurePlacement placement)) continue;
            if(set.value().structures().stream().noneMatch(entry -> participates(registry.getKey(entry.structure().value()),entry.structure().value())))continue;
            int reach=placement instanceof com.foam.relict.historical.HistoricalStructures.GridPlacement?PYRAMID_REACH:BUILDING_REACH;
            int spacing=placement.spacing();
            int minX=Math.floorDiv((current.box.minX()-reach-CLEARANCE)>>4,spacing);
            int maxX=Math.floorDiv((current.box.maxX()+reach+CLEARANCE)>>4,spacing);
            int minZ=Math.floorDiv((current.box.minZ()-reach-CLEARANCE)>>4,spacing);
            int maxZ=Math.floorDiv((current.box.maxZ()+reach+CLEARANCE)>>4,spacing);
            for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++) {
                var pos=placement.getPotentialStructureChunk(state.getLevelSeed(),x*spacing,z*spacing);
                if(pos.equals(current.chunk))continue;
                int px=pos.getMiddleBlockX(),pz=pos.getMiddleBlockZ();
                if(!current.box.intersects(px-reach-CLEARANCE,pz-reach-CLEARANCE,px+reach+CLEARANCE,pz+reach+CLEARANCE)
                        ||!placement.isStructureChunk(state,pos.x,pos.z))continue;
                var key=new Candidate(state,set,pos);
                var neighbor=predictions.asMap().computeIfAbsent(key,ignored -> predict(generator,registries,state,chunk,templates,set.value(),pos));
                if(neighbor.isPresent()&&wins(neighbor.get(),current)&&overlaps(current,neighbor.get()))return true;
            }
        }
        return false;
    }

    private static Optional<Footprint> predict(OldWorldChunkGenerator generator, RegistryAccess registries,
                                               ChunkGeneratorStructureState state, ChunkAccess height,
                                               StructureTemplateManager templates, StructureSet set, ChunkPos pos) {
        // Reproduce vanilla's weighted selection, including retries when a structure cannot generate.
        var entries=new ArrayList<>(set.structures());
        var random=new WorldgenRandom(new LegacyRandomSource(0));
        random.setLargeFeatureSeed(state.getLevelSeed(),pos.x,pos.z);
        int total=entries.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
        var registry=registries.registryOrThrow(Registries.STRUCTURE);
        while(!entries.isEmpty()) {
            int weight=random.nextInt(total),index=0;
            while((weight-=entries.get(index).weight())>=0)index++;
            var entry=entries.remove(index);
            total-=entry.weight();
            var structure=entry.structure().value();
            var start=structure.generate(registries,generator,generator.getBiomeSource(),state.randomState(),templates,
                    state.getLevelSeed(),pos,0,height,structure.biomes()::contains);
            if(start.isValid()) {
                var id=registry.getKey(structure);
                return participates(id,structure)?Optional.of(footprint(id,start)):Optional.empty();
            }
        }
        return Optional.empty();
    }

    private static boolean participates(ResourceLocation id,Structure structure) {
        if(id==null||!id.getNamespace().equals(RelictMod.MODID))return false;
        return structure.step()==GenerationStep.Decoration.SURFACE_STRUCTURES||id.getPath().startsWith("tutorial_")
                ||id.getPath().equals("hillside_spawner_room")||id.getPath().equals("potato_mineshaft");
    }

    private static Footprint footprint(ResourceLocation id,StructureStart start) {
        return new Footprint(id,start.getChunkPos(),start.getBoundingBox(),start.getStructure().step()==GenerationStep.Decoration.SURFACE_STRUCTURES);
    }

    private static boolean overlaps(Footprint a,Footprint b) {
        var padded=a.box.inflatedBy(CLEARANCE,2,CLEARANCE);
        return a.surface&&b.surface?padded.intersects(b.box.minX(),b.box.minZ(),b.box.maxX(),b.box.maxZ()):padded.intersects(b.box);
    }

    private static boolean wins(Footprint a,Footprint b) {
        int area=Long.compare(a.area(),b.area());
        if(area!=0)return area>0;
        int id=a.id.compareTo(b.id);
        if(id!=0)return id<0;
        return a.chunk.x!=b.chunk.x?a.chunk.x<b.chunk.x:a.chunk.z<b.chunk.z;
    }
}
