package com.foam.relict.history;

import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.HistoricalMobs.Human;
import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Stable per-structure encounter; never scans or force-loads other chunks. */
public final class HousePopulation {
    private HousePopulation() {}

    public enum Occupant { NONE, RESIDENT, WANDERER, ANOMALY }

    public static boolean choosesWanderer(long seed, int percent) {
        return RandomSource.create(seed ^ 0x81725D37L).nextInt(100) < percent;
    }

    public static Occupant select(long seed, boolean abandoned, int slot) {
        var random = RandomSource.create(seed ^ (abandoned ? 0x5F30E6B4L : 0xA8C0F51DL));
        int roll = random.nextInt(1000);
        if (slot != 0) {
            return !abandoned && roll >= 5 && roll < 365 && random.nextInt(5) == 0
                    ? Occupant.RESIDENT : Occupant.NONE;
        }
        // New dark-faced residents have dedicated lodges, not random human replacements.
        if (roll < (abandoned ? 20 : 5)) return abandoned?Occupant.NONE:Occupant.RESIDENT;
        if (roll >= (abandoned ? 200 : 365)) return Occupant.NONE;
        return abandoned || random.nextInt(5) == 0 ? Occupant.WANDERER : Occupant.RESIDENT;
    }

    public static boolean spawn(WorldGenLevel level, BoundingBox clip, BlockPos at, BlockPos home,
                                Occupant kind, long seed) {
        if (!level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD) || !clip.isInside(at)) return false;
        if (kind == Occupant.NONE) return true;
        if (!level.isEmptyBlock(at) || !level.isEmptyBlock(at.above())
                || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) return false;
        PathfinderMob mob = switch (kind) {
            case ANOMALY -> History020Mobs.LOW_HEAD_STEVE.get().create(level.getLevel());
            case WANDERER -> HistoricalContent.WANDERER.get().create(level.getLevel());
            case RESIDENT -> HistoricalContent.HUMAN_NPC.get().create(level.getLevel());
            case NONE -> null;
        };
        if (mob == null) return false;
        var random = RandomSource.create(seed ^ at.asLong());
        mob.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, random.nextFloat() * 360, 0);
        if (!level.noCollision(mob)) return false;
        if (mob instanceof Human human) human.settle(home, kind == Occupant.RESIDENT, random);
        if (mob instanceof LowHeadSteve apparition) apparition.haunt(home);
        return level.addFreshEntity(mob);
    }
}
