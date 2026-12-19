package com.foam.relict.april;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class AprilConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue DIAMOND_CHICKEN_CHANCE =
            BUILDER.defineInRange("diamondChickenChance", 0.07, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue CHICKEN_EXPLOSION_BREAKS_BLOCKS =
            BUILDER.define("diamondChickenExplosionBreaksBlocks", false);
    public static final ModConfigSpec.BooleanValue CAMERA_PRINTS=BUILDER
            .comment(
                    "Allow PE cameras to archive shareable prints in the world. Camera modes: 256x144, 256x256, 512x288, 512x512.",
                    "Right-click air to switch aspect ratio; sneak and right-click to switch between 256- and 512-pixel widths.",
                    "Disabling world prints does not disable local screenshots.",
                    "允许 PE 相机在世界中保存可共享的照片。右键空气切换画幅，潜行右键切换 256 / 512 像素宽度。关闭世界照片不影响本地截图。")
            .define("cameraPrints",true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private AprilConfig() {
    }
}
