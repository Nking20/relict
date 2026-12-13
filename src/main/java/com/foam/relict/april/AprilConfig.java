package com.foam.relict.april;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class AprilConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue DIAMOND_CHICKEN_CHANCE =
            BUILDER.defineInRange("diamondChickenChance", 0.07, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue CHICKEN_EXPLOSION_BREAKS_BLOCKS =
            BUILDER.define("diamondChickenExplosionBreaksBlocks", false);
    public static final ModConfigSpec.BooleanValue CAMERA_PRINTS=BUILDER
            .comment("Allow PE cameras to store 256x144 prints in the world and share them with viewers.")
            .define("cameraPrints",true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private AprilConfig() {
    }
}
