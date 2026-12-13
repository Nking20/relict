package com.foam.relict.potato;

import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import com.foam.relict.world.PotatoIslandBlocks;
import com.foam.relict.world.OldStrongholdMaterials;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class PotatoPeeler extends Item {
    PotatoPeeler(Properties properties) {
        super(properties.attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 5,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build()));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) { return true; }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var before = level.getBlockState(pos);
        var oldBlock = before.getBlock();
        var cleanedBlock = unmossed(oldBlock);
        var replacement = Blocks.AIR.defaultBlockState();
        ItemStack output;
        if (oldBlock == PotatoMaterials.POTATO_BLOCK.get()) {
            output = new ItemStack(ModItems.POISONOUS_POTATO.get(), 9);
            replacement = PotatoIslandBlocks.GREEN_PEELS.get().defaultBlockState();
        } else if (context.getClickedFace() == Direction.UP && oldBlock == PotatoIslandBlocks.PEELGRASS.get()) {
            output = new ItemStack(PotatoMaterials.PEELS.get());
            replacement = PotatoIslandBlocks.TERRE.get().defaultBlockState();
        } else if (context.getClickedFace() == Direction.UP && oldBlock == PotatoIslandBlocks.CORRUPTED.get()) {
            output = new ItemStack(PotatoMaterials.CORRUPTED_PEELS.get());
            replacement = PotatoIslandBlocks.TERRE.get().defaultBlockState();
        } else if (oldBlock == Blocks.GRASS_BLOCK || oldBlock == ModBlocks.GRASS_BLOCK.get()) {
            output = ItemStack.EMPTY;
            replacement = (oldBlock == Blocks.GRASS_BLOCK ? Blocks.DIRT : ModBlocks.DIRT.get()).defaultBlockState();
        } else if (cleanedBlock != oldBlock) {
            output = ItemStack.EMPTY;
            replacement = cleanedBlock.withPropertiesOf(before);
        } else {
            var id = BuiltInRegistries.BLOCK.getKey(oldBlock);
            if (!id.getNamespace().equals("relict") || !id.getPath().endsWith("potato_peels_block")) return InteractionResult.PASS;
            var item = BuiltInRegistries.ITEM.get(id.withPath(id.getPath().replace("_block", "")));
            if (item == Items.AIR) return InteractionResult.PASS;
            output = new ItemStack(item, 9);
        }
        if (!level.isClientSide && level.setBlockAndUpdate(pos, replacement)) {
            if (!output.isEmpty()) {
                if (replacement.isAir()) Block.popResource(level, pos, output);
                else Block.popResourceFromFace(level, pos, context.getClickedFace(), output);
            }
            level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (context.getPlayer() != null) {
                context.getItemInHand().hurtAndBreak(1, context.getPlayer(), LivingEntity.getSlotForHand(context.getHand()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static Block unmossed(Block block) {
        if (block == Blocks.MOSSY_COBBLESTONE) return Blocks.COBBLESTONE;
        if (block == Blocks.MOSSY_COBBLESTONE_SLAB) return Blocks.COBBLESTONE_SLAB;
        if (block == Blocks.MOSSY_COBBLESTONE_STAIRS) return Blocks.COBBLESTONE_STAIRS;
        if (block == Blocks.MOSSY_COBBLESTONE_WALL) return Blocks.COBBLESTONE_WALL;
        if (block == Blocks.MOSSY_STONE_BRICKS) return Blocks.STONE_BRICKS;
        if (block == Blocks.MOSSY_STONE_BRICK_SLAB) return Blocks.STONE_BRICK_SLAB;
        if (block == Blocks.MOSSY_STONE_BRICK_STAIRS) return Blocks.STONE_BRICK_STAIRS;
        if (block == Blocks.MOSSY_STONE_BRICK_WALL) return Blocks.STONE_BRICK_WALL;
        if (block == ModBlocks.MOSSY_COBBLESTONE.get()) return ModBlocks.COBBLESTONE.get();
        if (block == OldStrongholdMaterials.MOSSY.get()) return OldStrongholdMaterials.BRICKS.get();
        return block;
    }
}
