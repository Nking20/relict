package com.foam.relict.historical;

import com.foam.relict.RelictMod;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class Springstep {
    public static final byte START = 0;
    public static final byte RELEASE = 1;
    public static final byte CANCEL = 2;
    private static final int MIN_CHARGE = 5;
    private static final int MAX_CHARGE = 30;
    private static final ResourceLocation SPEED = CraftmineGear.id("springstep_speed");
    private static final Map<ServerPlayer, Charge> CHARGES = new WeakHashMap<>();
    private static final Map<ServerPlayer, Leap> LEAPS = new WeakHashMap<>();

    private Springstep() {}

    public record Input(byte action) implements CustomPacketPayload {
        private static final Type<Input> TYPE = new Type<>(CraftmineGear.id("springstep_input"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC =
                StreamCodec.of((buf, input) -> buf.writeByte(input.action()), buf -> new Input(buf.readByte()));
        @Override public Type<Input> type() { return TYPE; }
    }

    private static final class Charge {
        final ServerLevel level;
        Vec3 lastPosition;
        Vec3 direction = Vec3.ZERO;
        int ticks;
        int boost;

        Charge(ServerPlayer player) {
            level = player.serverLevel();
            lastPosition = player.position();
        }
    }

    private record Leap(ServerLevel level, int started, float fallReduction) {}

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Input.TYPE, Input.CODEC, (input, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                context.enqueueWork(() -> handle(player, input.action()));
            }
        });
    }

    public static boolean canCharge(Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).is(CraftmineGear.BOOTS.get())
                && player.isAlive() && !player.isSpectator() && !player.getAbilities().flying
                && !player.isPassenger() && !player.isSleeping() && !player.isFallFlying()
                && !player.isInWater() && !player.isInLava() && !player.onClimbable();
    }

    private static void handle(ServerPlayer player, byte action) {
        switch (action) {
            case START -> {
                if (canCharge(player) && player.onGround()) CHARGES.putIfAbsent(player, new Charge(player));
            }
            case RELEASE -> {
                var charge = stopCharge(player);
                if (charge == null || charge.level != player.serverLevel() || charge.ticks < MIN_CHARGE
                        || !player.onGround() || !canCharge(player)) return;
                double strength = (double) charge.ticks / MAX_CHARGE;
                Vec3 motion = charge.direction.scale(.38 + strength * .56);
                player.setDeltaMovement(motion.x, .48 + strength * .57, motion.z);
                player.hurtMarked = true;
                LEAPS.put(player, new Leap(player.serverLevel(), player.tickCount, (float) (3 + strength * 4)));
                player.getItemBySlot(EquipmentSlot.FEET).hurtAndBreak(1, player, EquipmentSlot.FEET);
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.WIND_CHARGE_THROW,
                        SoundSource.PLAYERS, .65F, 1.25F);
            }
            case CANCEL -> stopCharge(player);
            default -> { }
        }
    }

    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var leap = LEAPS.get(player);
        if (leap != null && (leap.level != player.serverLevel() || !player.isAlive()
                || player.tickCount - leap.started > 100 || player.onGround() && player.tickCount - leap.started > 6)) {
            LEAPS.remove(player);
        }
        var charge = CHARGES.get(player);
        if (charge == null) return;
        if (charge.level != player.serverLevel() || !canCharge(player) || !player.onGround()) {
            stopCharge(player);
            return;
        }

        Vec3 movement = player.position().subtract(charge.lastPosition).multiply(1, 0, 1);
        charge.lastPosition = player.position();
        if (movement.lengthSqr() >= .0016 && movement.lengthSqr() < 4) {
            charge.ticks = Math.min(MAX_CHARGE, charge.ticks + 1);
            charge.direction = movement.normalize();
        } else if (charge.ticks > 0) {
            charge.ticks--;
        }
        int boost = charge.ticks / 5;
        if (boost != charge.boost) {
            charge.boost = boost;
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(SPEED);
                if (boost > 0) {
                    speed.addTransientModifier(new AttributeModifier(SPEED, boost * .05,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            }
        }
    }

    @SubscribeEvent public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var leap = LEAPS.remove(player);
            if (leap != null && leap.level == player.serverLevel() && player.tickCount - leap.started <= 100) {
                event.setDistance(Math.max(0, event.getDistance() - leap.fallReduction));
            }
        }
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stopCharge(player);
            LEAPS.remove(player);
        }
    }

    private static Charge stopCharge(ServerPlayer player) {
        var charge = CHARGES.remove(player);
        if (charge != null) {
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(SPEED);
        }
        return charge;
    }
}
