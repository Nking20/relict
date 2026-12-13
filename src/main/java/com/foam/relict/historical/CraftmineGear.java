package com.foam.relict.historical;

import com.foam.relict.RelictMod;
import com.foam.relict.item.ChargedStaffItem;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.registry.ModCreativeTabs;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CraftmineGear {
    public static final String WAND_WIND_CHARGE = "relict:wand_wind_charge";
    public static final float WAND_WIND_RADIUS = 2.0F;
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, RelictMod.MODID);

    public static final DeferredItem<ArmorItem> BOOTS = ITEMS.registerItem("springstep_boots",
            properties -> new ArmorItem(ArmorMaterials.CHAIN, ArmorItem.Type.BOOTS, properties) {
                @Override public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot,
                                                                  ArmorMaterial.Layer layer, boolean inner) {
                    return id("textures/models/armor/springstep_boots_layer_1.png");
                }

                @Override public void appendHoverText(ItemStack stack, TooltipContext context,
                                                      List<Component> tooltip, TooltipFlag flag) {
                    super.appendHoverText(stack, context, tooltip, flag);
                    tooltip.add(Component.translatable("item.relict.springstep_boots.tooltip"));
                }
            },
            new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(15)));
    public static final DeferredItem<Item> FIRE_WAND = wand("fire_wand", Spell.FIRE, 96);
    public static final DeferredItem<Item> WIND_WAND = wand("wind_wand", Spell.WIND, 128);
    public static final DeferredItem<Item> DISPLACEMENT_WAND = wand("displacement_wand", Spell.DISPLACEMENT, 64);
    public static final DeferredHolder<EntityType<?>, EntityType<WandFireball>> WANDFIRE =
            ENTITIES.register("wand_fireball", () -> EntityType.Builder
                    .<WandFireball>of(WandFireball::new, MobCategory.MISC).sized(1F, 1F)
                    .clientTrackingRange(6).updateInterval(2).build("relict:wand_fireball"));

    private CraftmineGear() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(Springstep::register);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(ModCreativeTabs.MAIN.getKey())) {
                ITEMS.getEntries().forEach(entry -> event.accept(entry.get()));
                event.accept(PotatoAdventure.STAFF.get());
            }
        });
    }

    static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, name);
    }

    private static DeferredItem<Item> wand(String name, Spell spell, int durability) {
        return ITEMS.registerItem(name, properties -> new Wand(properties, spell), new Item.Properties().durability(durability));
    }

    private enum Spell {
        FIRE(80), WIND(40), DISPLACEMENT(120);
        private final int rechargeTicks;
        Spell(int rechargeTicks) { this.rechargeTicks = rechargeTicks; }
    }

    private static final class Wand extends ChargedStaffItem {
        private final Spell spell;
        private Wand(Properties properties, Spell spell) { super(properties, spell.rechargeTicks); this.spell = spell; }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            long gameTime = level.getGameTime();
            if (charges(stack, gameTime) == 0) return InteractionResultHolder.fail(stack);
            if (level instanceof ServerLevel server) {
                Projectile shot = launch(server, player);
                if (!server.addFreshEntity(shot)) return InteractionResultHolder.fail(stack);
                var sound = switch (spell) {
                    case FIRE -> SoundEvents.BLAZE_SHOOT;
                    case WIND -> SoundEvents.WIND_CHARGE_THROW;
                    case DISPLACEMENT -> SoundEvents.ENDER_PEARL_THROW;
                };
                server.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, .8F, 1F);
                spendCharge(stack, gameTime);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        private Projectile launch(ServerLevel level, Player owner) {
            var aim = owner.getLookAngle();
            var tip = owner.getEyePosition().add(aim.scale(.5));
            return switch (spell) {
                case FIRE -> {
                    var ball = new WandFireball(WANDFIRE.get(), level);
                    ball.setOwner(owner);
                    ball.setPos(tip);
                    ball.shoot(aim.x, aim.y, aim.z, .65F, 0);
                    yield ball;
                }
                case WIND -> {
                    var charge = new WindCharge(owner, level, tip.x, tip.y, tip.z);
                    charge.getPersistentData().putBoolean(WAND_WIND_CHARGE, true);
                    charge.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0, 1.35F, 0);
                    yield charge;
                }
                case DISPLACEMENT -> {
                    var pearl = new ThrownEnderpearl(level, owner);
                    pearl.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0, 1.5F, 0);
                    yield pearl;
                }
            };
        }
    }

    public static final class WandFireball extends Fireball {
        public WandFireball(EntityType<? extends Fireball> type, Level level) { super(type, level); }

        @Override protected void onHit(HitResult hit) {
            super.onHit(hit);
            if (level() instanceof ServerLevel level) {
                var point = hit.getLocation();
                level.explode(this, point.x, point.y, point.z, 1F, false, Level.ExplosionInteraction.NONE);
                discard();
            }
        }

        @Override protected void onHitEntity(EntityHitResult hit) {
            super.onHitEntity(hit);
            if (!level().isClientSide) hit.getEntity().hurt(damageSources().fireball(this, getOwner()), 6F);
        }
    }
}
