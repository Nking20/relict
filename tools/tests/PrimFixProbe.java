import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.Vec3;

/** Native loot codec and deterministic normal/silk/fortune/camera rolls. */
class PrimFixProbe {
    static void check(boolean result,String message) { if(!result) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        var unsafeType=Class.forName("sun.misc.Unsafe");var field=unsafeType.getDeclaredField("theUnsafe");field.setAccessible(true);var unsafe=field.get(null);
        Class.forName("net.neoforged.fml.loading.FMLEnvironment",true,PrimFixProbe.class.getClassLoader());
        var dist=net.neoforged.fml.loading.FMLEnvironment.class.getDeclaredField("dist");
        var base=unsafeType.getMethod("staticFieldBase",java.lang.reflect.Field.class).invoke(unsafe,dist);
        var offset=unsafeType.getMethod("staticFieldOffset",java.lang.reflect.Field.class).invoke(unsafe,dist);
        unsafeType.getMethod("putObject",Object.class,long.class,Object.class).invoke(unsafe,base,offset,net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        FullRecreationProbe.main(args);
        var ops=RegistryOps.create(JsonOps.INSTANCE,ExpansionEProbe.lookupForTests);
        var ore=LootTable.DIRECT_CODEC.parse(ops,JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/relict/loot_table/blocks/ruby_ore.json")))).getOrThrow();
        var grass=LootTable.DIRECT_CODEC.parse(ops,JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/relict/loot_table/blocks/grass_block.json")))).getOrThrow();
        var chest=LootTable.DIRECT_CODEC.parse(ops,JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/relict/loot_table/chests/old_dungeon.json")))).getOrThrow();
        var enchantments=ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.ENCHANTMENT);
        var silk=Items.IRON_PICKAXE.getDefaultInstance(); silk.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH),1);
        var fortune=Items.IRON_PICKAXE.getDefaultInstance(); fortune.enchant(enchantments.getOrThrow(Enchantments.FORTUNE),3);
        var normal=Items.IRON_PICKAXE.getDefaultInstance();
        var world=AdditionTProbe.world();
        var ctor=LootContext.class.getDeclaredConstructor(LootParams.class,RandomSource.class,net.minecraft.core.HolderGetter.Provider.class,net.minecraft.resources.ResourceLocation.class); ctor.setAccessible(true);
        int bonus=0,camera=0;
        for (int i=0;i<2;i++) {
            var params=new LootParams.Builder(world).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).withParameter(LootContextParams.TOOL,i==0?normal:silk).withParameter(LootContextParams.BLOCK_STATE,ModBlocks.GRASS_BLOCK.get().defaultBlockState()).create(LootContextParamSets.BLOCK);
            var ctx=ctor.newInstance(params,RandomSource.create(7),ExpansionEProbe.lookupForTests.asGetterLookup(),null);
            List<ItemStack> drops=new ArrayList<>(); grass.getRandomItemsRaw(ctx,drops::add);
            check(drops.size()==1&&drops.get(0).is((i==0?ModBlocks.DIRT:ModBlocks.GRASS_BLOCK).get().asItem()),"grass normal/silk drops");
        }
        for(int i=0;i<400;i++) {
            for(int j=0;j<3;j++) {
                var tool=new ItemStack[]{normal,silk,fortune}[j];
                var params=new LootParams.Builder(world).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).withParameter(LootContextParams.TOOL,tool).withParameter(LootContextParams.BLOCK_STATE,HistoricalContent.RUBY_ORE.get().defaultBlockState()).create(LootContextParamSets.BLOCK);
                var ctx=ctor.newInstance(params,RandomSource.create(i),ExpansionEProbe.lookupForTests.asGetterLookup(),null);
                List<ItemStack> drops=new ArrayList<>(); ore.getRandomItemsRaw(ctx,drops::add);
                check(drops.size()==1,"one ruby loot stack");
                check(drops.get(0).is(j==1?HistoricalContent.RUBY_ORE.get().asItem():HistoricalContent.RUBY.get()),"normal/silk result");
                if(j==0) check(drops.get(0).getCount()==1,"normal ruby count");
                if(j==2&&drops.get(0).getCount()>1) bonus++;
            }
            var params=new LootParams.Builder(world).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
            var ctx=ctor.newInstance(params,RandomSource.create(i),ExpansionEProbe.lookupForTests.asGetterLookup(),null);
            List<ItemStack> drops=new ArrayList<>(); chest.getRandomItemsRaw(ctx,drops::add);
            if(drops.stream().anyMatch(s->s.is(com.foam.relict.prim.PrimContent.CAMERA_ITEM.get()))) camera++;
        }
        check(bonus>0,"fortune produces bonus rubies");
        check(camera>20&&camera<110,"camera chest chance is nonzero and approximately 15%: "+camera);
        check(HistoricalContent.RUBY_ORE.get().defaultBlockState().requiresCorrectToolForDrops(),"ore requires correct tool");
        System.out.println("FIX PASS: grass normal/silk; 400 native loot rolls: ruby normal/silk/fortune; camera="+camera+"/400; ore requires correct tool. Mining tag levels checked separately.");
    }
}
