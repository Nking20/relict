package com.foam.relict.potato;

import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoRegionStructure;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class PotatoRelics {
    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> POISONOUS_POTATOES =
            net.minecraft.tags.ItemTags.create(PotatoAdventure.id("poisonous_potatoes"));

    private PotatoRelics() {}

    public static final class Eye extends Item {
        public Eye(Properties properties) { super(properties); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (!level.dimension().equals(OldWorldKeys.OLD_WORLD)) return InteractionResultHolder.pass(stack);
            if (level instanceof ServerLevel server) {
                var found = locate(server, player.blockPosition());
                player.getCooldowns().addCooldown(this, 30);
                if (found == null) {
                    player.displayClientMessage(Component.translatable("message.relict.potato_eye.missing"), true);
                    return InteractionResultHolder.fail(stack);
                }
                var eye = new EyeOfEnder(server, player.getX(), player.getY(0.5), player.getZ());
                eye.setItem(stack.copyWithCount(1));
                eye.signalTo(found);
                if (!server.addFreshEntity(eye)) return InteractionResultHolder.fail(stack);
                server.playSound(null, player.blockPosition(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 1, 1);
                stack.consume(1, player);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    public static BlockPos locate(ServerLevel level, BlockPos origin) {
        if (!level.dimension().equals(OldWorldKeys.OLD_WORLD)) return null;
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getHolder(PotatoRegionStructure.COLOSSEUM).orElseThrow();
        var result = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), origin, 32, false);
        if (result == null) return null;
        var start = level.getChunk(result.getFirst().getX() >> 4, result.getFirst().getZ() >> 4,
                net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(holder.value());
        return start != null && start.isValid() && start.getPieces().getFirst() instanceof PotatoRegionStructure.Site site
                ? site.center() : null;
    }

    public static final class Staff extends Item {
        private static final int COOLDOWN_TICKS = 200;

        public Staff(Properties properties) { super(properties); }

        @Override public InteractionResult useOn(UseOnContext context) {
            if (!context.getLevel().getBlockState(context.getClickedPos()).is(Blocks.COMPOSTER)) return InteractionResult.PASS;
            if (!context.getLevel().isClientSide && context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(Component.translatable("message.relict.potato_staff.composter"), true);
                context.getLevel().playSound(null, context.getClickedPos(), SoundEvents.COMPOSTER_READY, SoundSource.BLOCKS, 1, 0.8F);
                if (context.getPlayer() instanceof net.minecraft.server.level.ServerPlayer player) {
                    var advancement = player.getServer().getAdvancements().get(PotatoAdventure.id("potato/good_plant"));
                    if (advancement != null) player.getAdvancements().award(advancement, "compost_staff");
                    var pos = context.getClickedPos();
                    player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                            pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 8, 0.22, 0.18, 0.22, 0.01);
                }
            }
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (!level.dimension().equals(OldWorldKeys.OLD_WORLD) || player.isPassenger()) {
                return InteractionResultHolder.pass(stack);
            }
            if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
            if (!level.isClientSide) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160));
                player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 1));
                player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
                level.playSound(null, player.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.6F, 0.8F);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    public static final class Pedestal extends Block {
        private static final MapCodec<Pedestal> CODEC = simpleCodec(Pedestal::new);
        public Pedestal(Properties properties) { super(properties); }
        @Override protected MapCodec<Pedestal> codec() { return CODEC; }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
                net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
            return net.minecraft.world.phys.shapes.Shapes.or(box(0, 0, 0, 16, 2, 16),
                    box(2, 2, 2, 14, 14, 14), box(0, 14, 0, 16, 16, 16));
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(POISONOUS_POTATOES)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.relict.potato_pedestal.inactive"), true);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
