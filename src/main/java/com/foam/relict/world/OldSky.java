package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.prim.HerobrineEntity;
import com.foam.relict.prim.PrimContent;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Calendar derived from the synchronized day clock, including after a sleep or reload. */
@EventBusSubscriber(modid=RelictMod.MODID)
public final class OldSky {
    private OldSky() {}
    private static int draw(long day, int salt, int bound) {
        long n = (day + salt) * 0x9e3779b97f4a7c15L;
        n = (n ^ n >>> 30) * 0xbf58476d1ce4e5b9L;
        n = (n ^ n >>> 27) * 0x94d049bb133111ebL;
        return Math.floorMod(n ^ n >>> 31, bound);
    }
    public static boolean blue(long time) {
        long day = Math.floorDiv(time,24000);
        int t = Math.floorMod(time,24000);
        return day % 8 == 0 && t >= 12500 && t < 23500 && draw(day,81,5)==0;
    }
    public static boolean blue(Level level) {
        return level!=null && level.dimension().equals(OldWorldKeys.OLD_WORLD) && blue(level.getDayTime());
    }
    public static int showerTime(long time) {
        long day = Math.floorDiv(time,24000);
        int age = Math.floorMod(time,24000) - 14000 - draw(day,154,2500);
        return draw(day,991,8)==0 && age>=0 && age<2400+draw(day,723,3601) ? age : -1;
    }
    public static boolean strange(long day) { return draw(day,379,20)==0; }
    public static float fogLimit(long time) {
        long day = Math.floorDiv(time,24000);
        int t = Math.floorMod(time,24000);
        if (strange(day)) return mist(t,12400,17100,34);
        if (draw(day,104,7)==0) return mist(t,3600,8800,64);
        if (draw(day,331,4)==0 && t<2200) return mist(t,0,2200,92);
        return 192;
    }
    private static float mist(int t,int from,int to,float limit) {
        return Mth.lerp(Mth.clamp(Math.min(t-from,to-t)/500F,0,1),192,limit);
    }
    @SubscribeEvent public static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(OldWorldKeys.OLD_WORLD)
                || level.getGameTime()%20!=0) return;
        long time=level.getDayTime();
        if (blue(time) && !level.isRaining()) {
            var adv=level.getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath("relict","old_world/blue_moon"));
            if (adv!=null) for(var p:level.players()) if(!p.isSpectator() && level.canSeeSky(p.blockPosition())
                    && !p.getAdvancements().getOrStartProgress(adv).isDone()) p.getAdvancements().award(adv,"witness");
        }
        if (fogLimit(time)>35 || level.getGameTime()%200!=0 || level.random.nextInt(16)!=0) return;
        for (var p:level.players()) {
            if(p.isSpectator() || !level.canSeeSky(p.blockPosition()) || PotatoRegion.contains(level.getBiome(p.blockPosition()))
                    || !level.getEntitiesOfClass(HerobrineEntity.class,p.getBoundingBox().inflate(96)).isEmpty()) continue;
            BlockPos at=BlockPos.containing(p.position().add(p.getLookAngle().multiply(25,0,25)));
            if(!level.hasChunkAt(at)) continue;
            at=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,at);
            if(!level.getWorldBorder().isWithinBounds(at) || at.distSqr(p.blockPosition())<256
                    || Math.abs(at.getY()-p.getY())>6 || !level.getFluidState(at.below()).isEmpty()
                    || !level.getBlockState(at.below()).isSolidRender(level,at.below())) continue;
            var him=PrimContent.HEROBRINE.get().create(level);
            if(him==null) return;
            him.moveTo(at, p.getYRot()+180,0);
            if(level.noCollision(him) && !level.containsAnyLiquid(him.getBoundingBox()) && p.hasLineOfSight(him)) {
                him.watch(p);
                level.addFreshEntity(him);
                return;
            }
        }
    }
}
