package com.foam.relict.qa;

import com.foam.relict.registry.ModCreativeTabs;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_field_guide_test")
@PrefixGameTestTemplate(false)
public final class FieldGuideGameTest {
    private static final ResourceLocation GUIDE = ResourceLocation.parse("relict:field_guide");
    private static final ResourceLocation GUIDE_ITEM = ResourceLocation.parse("patchouli:guide_book");

    private static boolean isGuide(GameTestHelper test, ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(GUIDE_ITEM)
                && stack.save(test.getLevel().registryAccess()) instanceof CompoundTag tag
                && GUIDE.toString().equals(tag.getCompound("components").getString("patchouli:book"));
    }

    @GameTest(template="survival_update")
    public static void optionalGuideAndCreativeTab(GameTestHelper test) throws ReflectiveOperationException {
        var level=test.getLevel();
        var recipe=level.getRecipeManager().byKey(GUIDE);
        boolean present=ModList.get().isLoaded("patchouli");
        test.assertTrue(recipe.isPresent()==present,"Guide recipe follows Patchouli presence");
        var tab=ModCreativeTabs.MAIN.get();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
        long matches=tab.getDisplayItems().stream().filter(stack->isGuide(test,stack)).count();
        test.assertTrue(matches==(present?1:0),"The real Relict main Creative tab contains exactly one guide with Patchouli");
        if(present){
            var crafting=(CraftingRecipe)recipe.orElseThrow().value();
            var grid=CraftingInput.of(2,1,List.of(new ItemStack(Items.BOOK),new ItemStack(Items.COMPASS)));
            test.assertTrue(crafting.matches(grid,level)&&isGuide(test,crafting.assemble(grid,level.registryAccess())),
                    "Book + compass crafts the same field-guide item and component");
            var clazz=Class.forName("vazkii.patchouli.common.book.BookRegistry");
            var registry=clazz.getField("INSTANCE").get(null);
            var book=((Map<?,?>)clazz.getField("books").get(registry)).get(GUIDE);
            test.assertTrue(book!=null,"Patchouli registered the original book data");
            test.assertTrue(ResourceLocation.parse("relict:item/field_guide").equals(book.getClass().getField("model").get(book)),
                    "Patchouli loads the custom item model key");
        }
        System.out.println("Relict field guide: loadedPatchouli="+present+" creativeEntries="+matches);
        test.succeed();
    }

    @GameTest(template="survival_update")
    public static void bookReferencesResolve(GameTestHelper test) throws Exception {
        JsonObject references;
        try(var stream=FieldGuideGameTest.class.getResourceAsStream("/data/relict_field_guide_test/guide_refs.json")){
            if(stream==null)throw new IllegalStateException("Missing guide reference manifest");
            references=JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
        }
        var level=test.getLevel();
        for(var ref:references.getAsJsonArray("items")) {
            var key=ResourceLocation.parse(ref.getAsString());
            test.assertTrue(BuiltInRegistries.ITEM.containsKey(key),"Guide item "+key);
        }
        for(var ref:references.getAsJsonArray("entities")){
            var key=ResourceLocation.parse(ref.getAsString());
            test.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(key),"Guide entity "+key);
        }
        for(var ref:references.getAsJsonArray("recipes")){
            var key=ResourceLocation.parse(ref.getAsString());
            if(key.equals(GUIDE)&&!ModList.get().isLoaded("patchouli"))continue;
            test.assertTrue(level.getRecipeManager().byKey(key).isPresent(),"Guide recipe "+key);
        }
        for(var ref:references.getAsJsonArray("block_states")){
            BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(),ref.getAsString(),false);
        }
        System.out.println("Relict field guide references: "+references.getAsJsonArray("items").size()+" items, "
                +references.getAsJsonArray("entities").size()+" entities, "+references.getAsJsonArray("recipes").size()
                +" recipes, "+references.getAsJsonArray("block_states").size()+" block states");
        test.succeed();
    }
}
