import com.foam.relict.registry.ModBlocks;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Runs on the local 1.21.1 NeoForge classpath without loading a world. */
public final class StructureProbe {
    public static void main(String[] args) throws Exception {
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var output = Path.of(args[1]);
        Files.createDirectories(output);
        if (args[0].equals("upgrade")) {
            for (int i = 2; i < args.length; i++) {
                var source = Path.of(args[i]);
                var tag = NbtIo.readCompressed(source, NbtAccounter.unlimitedHeap());
                var fixed = DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), tag,
                        tag.getInt("DataVersion"));
                fixed.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
                NbtIo.writeCompressed(fixed, output.resolve(source.getFileName()));
            }
            writeStates(output.resolve("states.tsv"), "minecraft");
        } else if (args[0].equals("validate")) {
            registerRelictBlocks();
            for (int i = 2; i < args.length; i++) {
                var source = Path.of(args[i]);
                var data = NbtIo.readCompressed(source, NbtAccounter.unlimitedHeap());
                validate(source, data);
                System.out.println(source.getFileName() + " OK");
            }
        } else {
            throw new IllegalArgumentException(args[0]);
        }
    }

    private static void writeStates(Path file, String namespace) throws Exception {
        var lines = new java.util.ArrayList<String>();
        for (var id : BuiltInRegistries.BLOCK.keySet()) {
            if (!id.getNamespace().equals(namespace)) continue;
            var definition = BuiltInRegistries.BLOCK.get(id).getStateDefinition();
            lines.add(id + "\t" + definition.getProperties().stream().map(p -> p.getName())
                    .sorted().collect(java.util.stream.Collectors.joining(",")));
        }
        Files.write(file, lines);
    }

    private static void registerRelictBlocks() throws Exception {
        var frozen = MappedRegistry.class.getDeclaredField("frozen");
        frozen.setAccessible(true);
        frozen.setBoolean(BuiltInRegistries.BLOCK, false);
        var holders = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        holders.setAccessible(true);
        holders.set(BuiltInRegistries.BLOCK, new IdentityHashMap<>());
        var constructor = RegisterEvent.class.getDeclaredConstructor(ResourceKey.class, net.minecraft.core.Registry.class);
        constructor.setAccessible(true);
        var event = constructor.newInstance(Registries.BLOCK, BuiltInRegistries.BLOCK);
        var field = ModBlocks.class.getDeclaredField("BLOCKS");
        field.setAccessible(true);
        var deferred = field.get(null);
        var addEntries = net.neoforged.neoforge.registries.DeferredRegister.class
                .getDeclaredMethod("addEntries", RegisterEvent.class);
        addEntries.setAccessible(true);
        addEntries.invoke(deferred, event);
    }

    private static void validate(Path source, CompoundTag data) {
        var palette = data.getList("palette", Tag.TAG_COMPOUND);
        for (Tag entry : palette) {
            var state = (CompoundTag) entry;
            var id = ResourceLocation.parse(state.getString("Name"));
            if (!BuiltInRegistries.BLOCK.containsKey(id)) throw new IllegalStateException(source + " unknown " + id);
            var def = BuiltInRegistries.BLOCK.get(id).getStateDefinition();
            var properties = state.getCompound("Properties");
            for (String key : properties.getAllKeys()) {
                var property = def.getProperty(key);
                if (property == null || property.getValue(properties.getString(key)).isEmpty()) {
                    throw new IllegalStateException(source + " invalid state " + state);
                }
            }
        }
        var template = new StructureTemplate();
        template.load(BuiltInRegistries.BLOCK.asLookup(), data);
        var saved = template.save(new CompoundTag());
        if (!data.get("size").equals(saved.get("size")) || data.getList("blocks", Tag.TAG_COMPOUND).size()
                != saved.getList("blocks", Tag.TAG_COMPOUND).size()) {
            throw new IllegalStateException(source + " changed block count/size during template round-trip");
        }
        var blocks = data.getList("blocks", Tag.TAG_COMPOUND);
        for (Tag element : blocks) {
            var block = (CompoundTag) element;
            if (!block.contains("nbt", Tag.TAG_COMPOUND)) continue;
            var tile = block.getCompound("nbt");
            var id = ResourceLocation.parse(tile.getString("id"));
            if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(id)) throw new IllegalStateException(source + " invalid BE " + id);
            var state = palette.getCompound(block.getInt("state"));
            var type = BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id);
            var holder = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(state.getString("Name")));
            if (!type.isValid(holder.defaultBlockState())) throw new IllegalStateException(source + " BE mismatch " + id);
            for (Tag item : tile.getList("Items", Tag.TAG_COMPOUND)) {
                var stack = (CompoundTag) item;
                if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(stack.getString("id")))) {
                    throw new IllegalStateException(source + " unknown loot " + stack);
                }
            }
        }
    }
}
