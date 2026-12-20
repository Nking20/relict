package com.foam.relict.qa;

import com.foam.relict.earth.MelonGolem;
import com.foam.relict.restoration.BetaContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_carved_melon_test")
@PrefixGameTestTemplate(false)
public final class CarvedMelonAndToolsGameTest {
    @GameTest(template="utilities",timeoutTicks=100)
    public static void carveDropAndSummon(GameTestHelper test) {
        var level=test.getLevel();
        var player=test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var shears=new ItemStack(Items.SHEARS);
        player.setItemInHand(InteractionHand.MAIN_HAND,shears);
        var at=test.absolutePos(new BlockPos(4,3,4));
        player.moveTo(at.getX()+2.5,at.getY(),at.getZ()+.5,0,0);
        level.setBlockAndUpdate(at,BetaContent.MELON.get().defaultBlockState());
        var hit=new BlockHitResult(Vec3.atCenterOf(at),Direction.EAST,at,false);
        var event=NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,at,hit));
        var carved=level.getBlockState(at);
        test.assertTrue(event.isCanceled() && carved.is(BetaContent.CARVED_MELON.get())
                && carved.getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.EAST
                && shears.getDamageValue()==1,"Shears carve the clicked side and lose normal durability");
        level.destroyBlock(at,true,player);
        test.assertTrue(level.getEntitiesOfClass(ItemEntity.class,test.getBounds().inflate(1),
                item->item.getItem().is(BetaContent.CARVED_MELON.get().asItem())).size()==1,"Carved melon drops itself");
        var torso=at.below();
        var feet=at.below(2);
        level.setBlockAndUpdate(feet.below(),Blocks.STONE.defaultBlockState());
        var classic=BetaContent.SNOW.get().defaultBlockState().setValue(SnowLayerBlock.LAYERS,8);
        level.setBlockAndUpdate(feet,Blocks.SNOW_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(torso,BetaContent.SNOW.get().defaultBlockState());
        level.setBlockAndUpdate(at,carved);
        test.assertTrue(level.getBlockState(at).equals(carved) && level.getBlockState(feet).is(Blocks.SNOW_BLOCK)
                && level.getBlockState(torso).getValue(SnowLayerBlock.LAYERS)==1,"Thin snow does not summon or consume parts");
        for (var body : new net.minecraft.world.level.block.state.BlockState[][]{
                {Blocks.SNOW_BLOCK.defaultBlockState(),Blocks.SNOW_BLOCK.defaultBlockState()},
                {classic,classic},{Blocks.SNOW_BLOCK.defaultBlockState(),classic}}) {
            level.removeBlock(at,false);
            level.setBlockAndUpdate(feet,body[0]);
            level.setBlockAndUpdate(torso,body[1]);
            level.setBlockAndUpdate(at,carved);
            var golems=level.getEntitiesOfClass(SnowGolem.class,test.getBounds().inflate(2));
            test.assertTrue(golems.size()==1 && golems.getFirst() instanceof MelonGolem
                    && level.isEmptyBlock(at) && level.isEmptyBlock(torso) && level.isEmptyBlock(feet),
                    "Legal snow body produces only one Relict golem and consumes exactly its body");
            golems.getFirst().discard();
        }
        test.succeed();
    }

    @GameTest(template="utilities",timeoutTicks=100)
    public static void liveAttackSpeed(GameTestHelper test) {
        var player=test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        int total=0;
        for(var item:BuiltInRegistries.ITEM){
            var id=BuiltInRegistries.ITEM.getKey(item);
            var attrs=item.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY);
            if(!id.getNamespace().equals("relict") || attrs.modifiers().stream().noneMatch(e->
                    e.attribute().equals(Attributes.ATTACK_SPEED)&&e.slot().test(EquipmentSlot.MAINHAND)))continue;
            var stack=new ItemStack(item);
            assertSpeed(test,player,stack,20);
            // Emulate a saved old stack with a persisted component replacing the registered default.
            var builder=ItemAttributeModifiers.builder();
            for (var e : attrs.modifiers()) builder.add(e.attribute(),
                    e.attribute().equals(Attributes.ATTACK_SPEED)
                            ? new net.minecraft.world.entity.ai.attributes.AttributeModifier(e.modifier().id(),-3,e.modifier().operation())
                            : e.modifier(),e.slot());
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS,builder.build());
            var reloaded=ItemStack.parse(test.getLevel().registryAccess(),stack.save(test.getLevel().registryAccess())).orElseThrow();
            assertSpeed(test,player,reloaded,20);
            total++;
        }
        test.assertTrue(total>=10,"Enumerated the registered Relict melee tools and weapons, found "+total);
        assertSpeed(test,player,new ItemStack(Items.DIAMOND_SWORD),1.6);
        assertSpeed(test,player,new ItemStack(Items.BOW),4);
        System.out.println("Relict equipped attack-speed items checked with fresh and old NBT: "+total);
        test.succeed();
    }

    private static void assertSpeed(GameTestHelper test,net.minecraft.server.level.ServerPlayer player,ItemStack stack,double speed) {
        player.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        player.doTick();
        player.setItemSlot(EquipmentSlot.MAINHAND,stack);
        player.doTick();
        double actual=player.getAttributeValue(Attributes.ATTACK_SPEED);
        test.assertTrue(Math.abs(actual-speed)<.0001,"Attack speed for "+stack+" expected "+speed+" got "+actual);
    }
}
