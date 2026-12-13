import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Run separately against the 0.1.0 JAR and 0.2.0 classes. */
class PrimRegistryInventory {
    public static void main(String[] args) throws Exception {
        GoldenAppleHistoryProbe.register();
        registerAnnotatedWorldgen();
        var rows = new ArrayList<String>();
        for (var registry : BuiltInRegistries.REGISTRY) {
            for (var id : registry.keySet()) {
                if (id.getNamespace().equals("relict")) rows.add(registry.key().location().getPath() + "\t" + id);
            }
        }
        for (var id : NeoForgeRegistries.FLUID_TYPES.keySet()) {
            if (id.getNamespace().equals("relict")) rows.add("fluid_type\t" + id);
        }
        Files.write(Path.of(args[0]), rows.stream().distinct().sorted().toList());
        System.out.println("REGISTRY PASS: " + rows.stream().distinct().count() + " PRIM registry keys");
    }

    private static void registerAnnotatedWorldgen() throws Exception {
        var frozen = MappedRegistry.class.getDeclaredField("frozen");
        frozen.setAccessible(true);
        var ctor = RegisterEvent.class.getDeclaredConstructor(ResourceKey.class, Registry.class);
        ctor.setAccessible(true);
        for (var registry : List.of(BuiltInRegistries.BIOME_SOURCE, BuiltInRegistries.CHUNK_GENERATOR,
                BuiltInRegistries.STRUCTURE_TYPE, BuiltInRegistries.STRUCTURE_PIECE,
                BuiltInRegistries.STRUCTURE_PLACEMENT, BuiltInRegistries.CARVER)) {
            frozen.setBoolean(registry, false);
            var event = ctor.newInstance(registry.key(), registry);
            com.foam.relict.world.OldWorldBiomeSource.register(event);
            com.foam.relict.world.OldWorldChunkGenerator.register(event);
            com.foam.relict.world.OldWorldCarvers.register(event);
            com.foam.relict.world.OldVillageStructure.register(event);
            com.foam.relict.world.OldMineshaftStructure.register(event);
            com.foam.relict.world.OldDesertTempleStructure.register(event);
            com.foam.relict.addition.OldRuinStructure.register(event);
            com.foam.relict.expansion.OldStoneTowerStructure.register(event);
            com.foam.relict.expansion.OldHouseStructure.register(event);
            com.foam.relict.historical.HistoricalStructures.register(event);
        }
    }
}
