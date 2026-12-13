package com.foam.relict.april;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.world.OldWorldKeys;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class AprilEvents {
    private AprilEvents() {
    }

    @SubscribeEvent
    public static void chickenVariant(FinalizeSpawnEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(OldWorldKeys.OLD_WORLD)
                || event.getSpawnType() != MobSpawnType.NATURAL || event.isSpawnCancelled()
                || event.getEntity().getType() != ModEntities.OLD_CHICKEN.get()
                || !AprilConfig.SPEC.isLoaded() || level.random.nextDouble() >= AprilConfig.DIAMOND_CHICKEN_CHANCE.get()) return;
        var chicken = event.getEntity();
        var nearby = chicken.getBoundingBox().inflate(16, 8, 16);
        if (level.getEntitiesOfClass(DiamondChicken.class, nearby, DiamondChicken::isAlive).size() >= 3) return;
        var diamond = AprilContent.DIAMOND_CHICKEN.get().create(level);
        if (diamond == null) return;
        diamond.moveTo(chicken.getX(), chicken.getY(), chicken.getZ(), chicken.getYRot(), chicken.getXRot());
        if (level.noCollision(diamond) && level.addFreshEntity(diamond)) event.setSpawnCancelled(true);
    }

    @SubscribeEvent
    public static void buildCreature(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Player player = event.getEntity();
        if (player.isSpectator()) return;
        BlockPos pos = event.getPos();
        var held = event.getItemStack();
        if (held.is(Items.SUGAR) && level.getBlockState(pos).is(Blocks.POTTED_POPPY)
                && level.getBlockState(pos.below()).is(Blocks.PINK_WOOL)
                && canChange(level, player, List.of(pos, pos.below()), event.getFace(), held)) {
            var wither = AprilContent.PINK_WITHER.get().create(level);
            if (wither != null) {
                wither.moveTo(pos.getX() + 0.5, pos.getY() - 1, pos.getZ() + 0.5, player.getYRot(), 0);
                if (level.addFreshEntity(wither)) finish(event, level, List.of(pos, pos.below()));
            }
        } else if (held.is(Items.CARVED_PUMPKIN) && level.getBlockState(pos).is(Blocks.PINK_WOOL)) {
            for (Direction axis : List.of(Direction.EAST, Direction.NORTH)) {
                var torso = pos.below();
                var iron = List.of(torso, torso.below(), torso.relative(axis), torso.relative(axis.getOpposite()));
                if (!iron.stream().allMatch(p -> level.getBlockState(p).is(Blocks.IRON_BLOCK))
                        || !level.isEmptyBlock(pos.relative(axis)) || !level.isEmptyBlock(pos.relative(axis.getOpposite()))
                        || !level.isEmptyBlock(torso.below().relative(axis))
                        || !level.isEmptyBlock(torso.below().relative(axis.getOpposite()))) continue;
                var pattern = List.of(pos, iron.get(0), iron.get(1), iron.get(2), iron.get(3));
                if (!canChange(level, player, pattern, event.getFace(), held)) return;
                var golem = AprilContent.LOVE_GOLEM.get().create(level);
                if (golem != null) {
                    golem.setPlayerCreated(true);
                    golem.moveTo(pos.getX() + 0.5, pos.getY() - 2, pos.getZ() + 0.5, player.getYRot(), 0);
                    if (level.addFreshEntity(golem)) finish(event, level, pattern);
                }
                return;
            }
        }
    }

    private static boolean canChange(ServerLevel level, Player player, List<BlockPos> positions,
                                     Direction face, net.minecraft.world.item.ItemStack stack) {
        return positions.stream().allMatch(p -> level.mayInteract(player, p) && player.mayUseItemAt(p, face, stack));
    }

    private static void finish(PlayerInteractEvent.RightClickBlock event, ServerLevel level, List<BlockPos> positions) {
        positions.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
        event.getItemStack().consume(1, event.getEntity());
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
