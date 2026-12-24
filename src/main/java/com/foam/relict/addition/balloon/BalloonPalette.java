package com.foam.relict.addition.balloon;

import net.minecraft.world.item.DyeColor;

/** Shared icon, model, and burst palette, ordered by vanilla DyeColor ID. */
public final class BalloonPalette {
    private static final int[] COLORS = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F,
            0xF38BAA, 0x474F52, 0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x262428};

    private BalloonPalette() {}
    public static int rgb(DyeColor color) { return COLORS[color.getId()]; }
}
