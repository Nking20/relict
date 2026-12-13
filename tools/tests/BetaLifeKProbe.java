import com.foam.relict.client.BetaCowModel;
import com.foam.relict.entity.ClassicMobs;
import com.foam.relict.registry.*;
import com.foam.relict.restoration.BetaContent;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.*;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;

/** Isolated native model/registry/recipe/loot and real tree placement, without saves or audio hardware. */
class BetaLifeKProbe {
    static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
    static ModelPart.Cube cube(ModelPart p)throws Exception{var f=ModelPart.class.getDeclaredField("cubes");f.setAccessible(true);var list=(List<ModelPart.Cube>)f.get(p);check(list.size()==1,"Every Beta part has one original cuboid");return list.getFirst();}
    static void model()throws Exception{
        var root=BetaCowModel.createLayer().bakeRoot();var model=new BetaCowModel<>(root);
        check(root.getAllParts().count()==10,"Root and nine independently named original parts");
        var udder=root.getChild("udder");var box=cube(udder);check(box.maxZ-box.minZ==2&&box.maxY-box.minY==6&&udder.y==14&&udder.z==6,"Original separate 4x6x2 udder and pivot");
        var right=root.getChild("right_horn");var left=root.getChild("left_horn");
        check(right.y==3&&right.z==-7&&cube(right).minX==-4&&cube(left).minX==3,"Original independent horn pivots and one-pixel boxes");
        model.setupAnim(null,1,.7F,0,60,25);check(right.yRot==model.getHead().yRot&&left.xRot==model.getHead().xRot&&right.y==3,"Head turns drive horn angles without moving horn pivots");
        var dim=ModEntities.OLD_COW.get().getDimensions();check(Math.abs(dim.height()-1.3)<.0001&&Math.abs(dim.width()-.9)<.0001,"Historical owned-cow physical dimensions");
        check(Math.abs(net.minecraft.world.entity.EntityType.COW.getDimensions().height()-1.4)<.0001,"Vanilla cow dimensions unchanged");
        var edit=com.google.gson.JsonParser.parseString(Files.readString(Path.of("art/models/beta_cow.bbmodel"))).getAsJsonObject();check(edit.getAsJsonArray("elements").size()==9,"Editable nine-cube model retained");
    }
    static void soundsAndFood()throws Exception{
        var cow=(ClassicMobs.Cow)ExpansionEProbe.allocate(ClassicMobs.Cow.class);
        for(String name:List.of("getAmbientSound","getDeathSound","getSoundVolume")){
            var m=ClassicMobs.Cow.class.getDeclaredMethod(name);m.setAccessible(true);var value=m.invoke(cow);
            if(name.equals("getSoundVolume"))check((Float)value<=.22F,"Reduced animal event volume");
            else check(value==(name.equals("getAmbientSound")?BetaContent.COW_AMBIENT.get():BetaContent.COW_HURT.get()),"Separate original sound IDs, death shares old hurt samples");
        }
        check(cow.getDefaultLootTable().location().toString().equals("relict:entities/old_cow"),"Owned cow uses owned meat loot");
        var sounds=com.google.gson.JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/relict/sounds.json"))).getAsJsonObject();
        var gson=new com.google.gson.GsonBuilder().registerTypeAdapter(net.minecraft.client.resources.sounds.SoundEventRegistration.class,new net.minecraft.client.resources.sounds.SoundEventRegistrationSerializer()).create();
        for(String event:List.of("beta_cow_ambient","beta_cow_hurt")){
            var registration=gson.fromJson(sounds.get(event),net.minecraft.client.resources.sounds.SoundEventRegistration.class);
            check(registration.getSounds().size()==(event.endsWith("ambient")?4:3),"Four moo and three hurt recordings");
            for(var sound:registration.getSounds())check(sound.getVolume().sample(RandomSource.create(1))<=.8F,"No loud sample multiplier");
        }
        check(sounds.getAsJsonObject("old_world_music").getAsJsonArray("sounds").size()==8,"Existing eight-song built-in pool preserved");
        var beef=BetaContent.BEEF.get().getDefaultInstance().get(net.minecraft.core.component.DataComponents.FOOD);
        var flesh=BetaContent.ROTTEN_FLESH.get().getDefaultInstance().get(net.minecraft.core.component.DataComponents.FOOD);
        check(beef!=null&&beef.nutrition()==3,"Real edible raw beef properties: "+beef);
        check(flesh!=null&&flesh.nutrition()==4&&flesh.effects().size()==1,"Rotten flesh retains native hunger risk: "+flesh);
    }
    static void recipesAndLoot()throws Exception{
        var lookup=ExpansionEProbe.lookupForTests;var ops=RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,lookup);
        for(var pair:List.of(new Item[]{BetaContent.BEEF.get(),BetaContent.COOKED_BEEF.get()},new Item[]{BetaContent.CHICKEN.get(),BetaContent.COOKED_CHICKEN.get()},new Item[]{BetaContent.PORKCHOP.get(),BetaContent.COOKED_PORKCHOP.get()})){
            String name=BuiltInRegistries.ITEM.getKey(pair[0]).getPath();
            for(String method:List.of("smelting","smoking","campfire_cooking")){
                var recipe=(AbstractCookingRecipe)Recipe.CODEC.parse(ops,ExpansionEProbe.json("recipe/"+name+"_"+method+".json")).getOrThrow();
                var input=new SingleRecipeInput(pair[0].getDefaultInstance());check(recipe.matches(input,null)&&recipe.assemble(input,lookup).is(pair[1]),"Actual owned raw-to-cooked recipe: "+name+"/"+method);
                check(!recipe.matches(new SingleRecipeInput(Items.BEEF.getDefaultInstance()),null),"No interference with vanilla beef recipes");
            }
        }
        for(String name:List.of("classic_melon","classic_lapis_block_from_modern","classic_lapis_block_lapis"))Recipe.CODEC.parse(ops,ExpansionEProbe.json("recipe/"+name+".json")).getOrThrow();
        for(String name:List.of("entities/old_cow","entities/old_pig","entities/old_chicken","entities/old_zombie","blocks/classic_pumpkin","blocks/classic_melon","blocks/classic_lapis_block","blocks/classic_vine"))
            net.minecraft.world.level.storage.loot.LootTable.DIRECT_CODEC.parse(ops,ExpansionEProbe.json("loot_table/"+name+".json")).getOrThrow();
    }
    static void plants()throws Exception{
        var world=new EcologyHProbe.TreeWorld();var generator=(net.minecraft.world.level.chunk.ChunkGenerator)null;
        for(var plant:List.of(BetaContent.PUMPKIN.get(),BetaContent.MELON.get())){
            check(new BetaContent.GourdPatch().place(new FeaturePlaceContext<>(Optional.empty(),world.level,generator,RandomSource.create(42),new BlockPos(8,65,8),new BlockStateConfiguration(plant.defaultBlockState()))),"Actual gourd patch on PRIM grass");
            check(world.blocks.values().stream().anyMatch(s->s.is(plant)),"Actual independent plant blocks placed");
        }
        var sea=new EcologyHProbe.TreeWorld(){@Override BlockState get(BlockPos p){return p.getY()<=64?Blocks.WATER.defaultBlockState():Blocks.AIR.defaultBlockState();}};
        check(!new BetaContent.GourdPatch().place(new FeaturePlaceContext<>(Optional.empty(),sea.level,null,RandomSource.create(42),new BlockPos(8,65,8),new BlockStateConfiguration(BetaContent.MELON.get().defaultBlockState())))&&sea.writes==0,"No floating melons over water");
        for(var direction:Direction.Plane.HORIZONTAL){var state=BetaContent.PUMPKIN.get().defaultBlockState().setValue(BetaContent.Pumpkin.FACING,direction);check(state.rotate(Rotation.CLOCKWISE_90).getValue(BetaContent.Pumpkin.FACING)==direction.getClockWise(),"Four pumpkin facings rotate correctly");}
        EcologyHProbe.treeTags();
        var bind=Holder.Reference.class.getDeclaredMethod("bindTags",Collection.class);bind.setAccessible(true);bind.invoke(BetaContent.VINE.get().builtInRegistryHolder(),List.of(net.minecraft.tags.BlockTags.CLIMBABLE,net.minecraft.tags.BlockTags.REPLACEABLE_BY_TREES));
        var lookup=ExpansionEProbe.lookupForTests;var biome=lookup.lookupOrThrow(Registries.BIOME).getOrThrow(EcologyHProbe.key(Registries.BIOME,"old_forest"));
        var ops=RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,lookup);var settings=NoiseGeneratorSettings.DIRECT_CODEC.parse(ops,ExpansionEProbe.json("worldgen/noise_settings/old_world.json")).getOrThrow();
        var chunkGenerator=new NoiseBasedChunkGenerator(new net.minecraft.world.level.biome.FixedBiomeSource(biome),Holder.direct(settings));
        var oak=lookup.lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(EcologyHProbe.key(Registries.CONFIGURED_FEATURE,"old_oak")).value();
        int vines=0,decoratedTrees=0,trees=0;
        for(int seed=0;seed<48;seed++){
            var tree=new EcologyHProbe.TreeWorld();tree.biome=biome;
            if(oak.place(tree.level,chunkGenerator,RandomSource.create(seed),new BlockPos(8,65,8)))trees++;
            long count=tree.blocks.values().stream().filter(s->s.is(BetaContent.VINE.get())).count();vines+=count;if(count>0)decoratedTrees++;
            for(var e:tree.blocks.entrySet())if(e.getValue().is(BetaContent.VINE.get()))check(e.getValue().canSurvive(tree.level,e.getKey()),"Generated vine has real trunk/leaf/upper-vine support");
        }
        check(trees>40&&vines>10&&decoratedTrees>0&&decoratedTrees<30,"Actual native oak placement decorates some, not all, trees: "+trees+" trees / "+decoratedTrees+" decorated / "+vines+" vines");
        System.out.println("K TREES "+trees+" planted / "+decoratedTrees+" with vines / "+vines+" supported vine blocks");
    }
    public static void main(String[] args)throws Exception{
        ExpansionEProbe.main(args);BetaContent.BLOCKS.getEntries().forEach(b->b.get().getStateDefinition().getPossibleStates().forEach(BlockState::initCache));
        model();soundsAndFood();recipesAndLoot();plants();
        System.out.println("K PASS: authentic nine-part cow geometry/UV pivots and owned dimensions; quiet legacy sound selection; edible foods, 9 cooking recipes and native loot codecs; gourd placement/water rejection/four facings; real oak trees with surviving independent vines.");
    }
}
