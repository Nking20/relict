package com.foam.relict.april;

import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class TrophyUpgradeRecipe extends CustomRecipe {
    private static final RecipeSerializer<TrophyUpgradeRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(TrophyUpgradeRecipe::new);
    private static final MobTrophy.Grade[] GRADES = MobTrophy.Grade.values();

    static void register(RegisterEvent event) {
        event.register(Registries.RECIPE_SERIALIZER, AprilContent.id("trophy_upgrade"), () -> SERIALIZER);
        event.register(Registries.ITEM_SUB_PREDICATE_TYPE, AprilContent.id("trophy"),
                () -> new ItemSubPredicate.Type<>(Codec.STRING.xmap(TrophyCheck::new, TrophyCheck::kind)));
    }

    // Inventory and recipe advancements must inspect the trophy component, not just its base item.
    private record TrophyCheck(String kind) implements ItemSubPredicate {
        @Override public boolean matches(ItemStack stack) {
            var data = subject(stack);
            return data != null && switch (kind) {
                case "any" -> true;
                case "gold" -> data.grade() == MobTrophy.Grade.GOLD;
                case "shiny" -> data.shiny();
                default -> false;
            };
        }
    }

    private TrophyUpgradeRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static MobTrophy.Data subject(ItemStack stack) {
        if (!stack.is(AprilContent.TROPHY_ITEM.get())) return null;
        var data = MobTrophy.displayData(stack);
        return data != null && MobTrophy.validSubject(data.subject()) ? data : null;
    }

    private static MobTrophy.Data upgrade(CraftingInput input) {
        if (input.ingredientCount() != 2) return null;
        MobTrophy.Data first = null;
        for (int i = 0; i < input.size(); i++) {
            var stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            var data = subject(stack);
            if (data == null || (first != null && !first.equals(data))) return null;
            first = data;
        }
        if (first == null || first.grade().ordinal() + 1 >= GRADES.length) return null;
        return new MobTrophy.Data(first.subject(), GRADES[first.grade().ordinal() + 1], first.shiny(), first.showBase());
    }

    @Override public boolean matches(CraftingInput input, Level level) { return upgrade(input) != null; }
    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }

    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        var data = upgrade(input);
        if (data == null) return ItemStack.EMPTY;
        ItemStack source = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            var stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (source.isEmpty() || (!source.has(DataComponents.CUSTOM_NAME) && stack.has(DataComponents.CUSTOM_NAME)))
                source = stack;
        }
        var result = source.copyWithCount(1);
        result.set(AprilContent.TROPHY_DATA.get(), data);
        return result;
    }
}
