package com.foam.relict.qa;

import com.foam.relict.earth.EarthMobs;
import com.foam.relict.earth.MelonSeed;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_earth_test")
@PrefixGameTestTemplate(false)
public final class EarthMobGameTest {
    @GameTest(template = "earth_mobs", timeoutTicks = 100)
    public static void wolfHowlsWithoutBecomingTame(GameTestHelper test) {
        var wolf = test.spawn(EarthMobs.SKELETON_WOLF.get(), new BlockPos(0, 1, 0));
        var ally = test.spawn(EntityType.SKELETON, new BlockPos(2, 1, 0));
        var player = test.makeMockServerPlayerInLevel();
        wolf.setNoAi(true);
        ally.setNoAi(true);
        player.setPos(wolf.getX() - 3, wolf.getY(), wolf.getZ());
        var bone = new ItemStack(Items.BONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, bone);
        wolf.mobInteract(player, InteractionHand.MAIN_HAND);
        test.assertTrue(!wolf.isTame() && bone.getCount() == 1, "A bone neither tames the wolf nor gets consumed");
        test.assertTrue(wolf.getMaxHealth() == 10, "The skeleton wolf keeps its own health attribute");
        wolf.setTarget(player);
        test.runAfterDelay(58, () -> {
            test.assertTrue(wolf.isHowling(), "The hostile wolf is howling");
            test.assertTrue(ally.hasEffect(MobEffects.DAMAGE_BOOST), "The howl boosts a nearby skeleton");
            test.assertTrue(!wolf.hasEffect(MobEffects.DAMAGE_BOOST), "The wolf does not boost itself");
            test.succeed();
        });
    }

    @GameTest(template = "earth_mobs", timeoutTicks = 60)
    public static void golemFiresFourSeeds(GameTestHelper test) {
        BlockPos origin = new BlockPos(0, 10, 0);
        BlockPos enemyPos = origin.offset(25, 0, 0);
        test.setBlock(origin.below(), Blocks.STONE);
        test.setBlock(enemyPos.below(), Blocks.STONE);
        var golem = test.spawn(EarthMobs.MELON_GOLEM.get(), origin);
        var enemy = test.spawn(EntityType.HUSK, enemyPos);
        golem.setNoAi(true);
        enemy.setNoAi(true);
        golem.performRangedAttack(enemy, 1.0F);
        test.runAfterDelay(15, () -> {
            var seeds = test.getLevel().getEntitiesOfClass(MelonSeed.class, new AABB(golem.blockPosition()).inflate(25),
                    seed -> seed.getOwner() == golem);
            test.assertTrue(seeds.size() == 4, "A golem fires four separate seeds; found " + seeds.size());
            test.succeed();
        });
    }
}
