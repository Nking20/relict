package com.foam.relict.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client settings only; the common entry point can register the spec on a dedicated server. */
public final class VoidFogConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Add height-dependent void fog in the Old World.")
            .define("enableVoidFog", true);
    public static final ModConfigSpec.IntValue START_DISTANCE = BUILDER
            .comment("Height above the dimension's minimum build height at which the effect starts.")
            .defineInRange("voidFogStartDistance", 32, 1, 256);
    public static final ModConfigSpec.DoubleValue INTENSITY = BUILDER
            .comment("Maximum strength of the additional void fog (0 disables the effect).")
            .defineInRange("voidFogIntensity", 1.0, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue PARTICLES = BUILDER
            .comment("Show occasional ash particles in the deepest part of the fog.")
            .define("enableVoidFogParticles", true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private VoidFogConfig() {
    }
}
