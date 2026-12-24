package com.foam.relict.addition.balloon;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModCreativeTabs;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class RelictBalloons {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, RelictMod.MODID);
    private static final Map<DyeColor, DeferredItem<BalloonItem>> COLORS = new EnumMap<>(DyeColor.class);

    public static final DeferredHolder<EntityType<?>, EntityType<BalloonEntity>> BALLOON = ENTITIES.register("balloon",
            () -> EntityType.Builder.of(BalloonEntity::new, MobCategory.MISC).sized(.82F, .91F)
                    .clientTrackingRange(8).updateInterval(1).build("relict:balloon"));

    static {
        for (DyeColor color : DyeColor.values()) {
            COLORS.put(color, ITEMS.registerItem(color.getName() + "_balloon", p -> new BalloonItem(color, p),
                    new Item.Properties().stacksTo(16)));
        }
    }

    private RelictBalloons() {}

    public static Item item(DyeColor color) { return COLORS.get(color).get(); }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(ModCreativeTabs.MAIN.getKey()))
                COLORS.values().forEach(item -> event.accept(item.get()));
        });
        NeoForge.EVENT_BUS.addListener(RelictBalloons::onEntityInteract);
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getItemStack().getItem() instanceof BalloonItem item) || !(event.getTarget() instanceof Mob mob)
                || !BalloonEntity.accepts(mob)) return;
        InteractionResult result = item.attachMob(event.getEntity(), mob, event.getItemStack());
        if (result != InteractionResult.PASS) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }

    static final class BalloonItem extends Item {
        private final DyeColor color;

        BalloonItem(DyeColor color, Properties properties) {
            super(properties);
            this.color = color;
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            var level = context.getLevel();
            var pos = context.getClickedPos();
            Player player = context.getPlayer();
            if (player == null || !level.getBlockState(pos).is(BlockTags.FENCES)) return InteractionResult.PASS;
            if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            return install(server, player, context.getItemInHand(), BalloonBindings.Anchor.fence(pos),
                    Vec3.atBottomCenterOf(pos).add(0, BalloonEntity.FENCE_HEIGHT, 0), pos);
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            return target instanceof Mob mob ? attachMob(player, mob, stack) : InteractionResult.PASS;
        }

        private InteractionResult attachMob(Player player, Mob mob, ItemStack stack) {
            if (!BalloonEntity.accepts(mob) || player.level() != mob.level()) return InteractionResult.PASS;
            if (!mob.level().mayInteract(player, mob.blockPosition())) return InteractionResult.FAIL;
            if (!(mob.level() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            return install(server, player, stack, BalloonBindings.Anchor.mob(mob.getUUID()),
                    BalloonEntity.positionAbove(mob), mob.blockPosition());
        }

        private InteractionResult install(ServerLevel level, Player player, ItemStack stack, BalloonBindings.Anchor anchor,
                                          Vec3 position, BlockPos anchorPos) {
            if (player.isSpectator() || position.y() + 1 >= level.getMaxBuildHeight()
                    || !level.getWorldBorder().isWithinBounds(anchorPos)) return InteractionResult.FAIL;
            BalloonEntity balloon = BALLOON.get().create(level);
            if (balloon == null) return InteractionResult.FAIL;
            var bindings = BalloonBindings.get(level);
            if (!bindings.claim(anchor, balloon.getUUID())) return InteractionResult.FAIL;
            balloon.tether(anchor, color, position, anchorPos);
            if (!level.noCollision(balloon, balloon.getBoundingBox()) || !level.addFreshEntity(balloon)) {
                bindings.release(anchor, balloon.getUUID());
                return InteractionResult.FAIL;
            }
            stack.consume(1, player);
            return InteractionResult.CONSUME;
        }
    }
}
