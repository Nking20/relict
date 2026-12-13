package com.foam.relict.world;

import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.MobCategory;

/** Scope both global and per-player caps to one old-world natural-spawn check. */
public final class OldWorldSpawnCaps {
    private OldWorldSpawnCaps(){}
    private static final ThreadLocal<Boolean> OLD=ThreadLocal.withInitial(()->false);
    public static boolean check(boolean oldWorld,BooleanSupplier action){boolean previous=OLD.get();OLD.set(oldWorld);try{return action.getAsBoolean();}finally{OLD.set(previous);}}
    public static int cap(MobCategory category,int vanilla){
        if (!OLD.get()) return vanilla;
        return switch (category) {
            case MONSTER -> Math.round(vanilla * 1.2F);
            case CREATURE -> Math.round(vanilla * 1.6F);
            default -> vanilla;
        };
    }
}
