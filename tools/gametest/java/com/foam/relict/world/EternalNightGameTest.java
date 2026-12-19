package com.foam.relict.world;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_phase1_test")
@PrefixGameTestTemplate(false)
public final class EternalNightGameTest {
    @GameTest(batch="eternal_night_integration",template="survival_update",timeoutTicks=200)
    public static void eternalNightClockAndBoundaries(GameTestHelper test){
        var overworld=test.getLevel();var old=overworld.getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var sampler=old.getChunkSource().randomState().sampler();
        var source=old.getChunkSource().getGenerator().getBiomeSource();
        BlockPos inner=null,outer=null;
        find: for(int z=20;z<30;z++)for(int x=20;x<30;x++){
            int cz=z*768+384,cx=x*768+384;
            if(!EternalNight.region(old.getSeed(),cx,cz))continue;
            for(int off=-192;off<=192;off+=8){
                var a=new BlockPos(cx+off,64,cz);
                var b=a.east(8);
                if(source.getNoiseBiome(a.getX()>>2,16,a.getZ()>>2,sampler).is(EternalNight.BIOME)
                        &&!source.getNoiseBiome(b.getX()>>2,16,b.getZ()>>2,sampler).is(EternalNight.BIOME)){
                    inner=a;outer=b;break find;
                }
            }
        }
        test.assertTrue(inner!=null,"Fixed-seed sampling finds a real boundary in the old world's biome source");
        old.getChunk(inner);old.getChunk(outer);
        long oldTime=overworld.getDayTime();
        try{
            for(int time:new int[]{0,11999,12000,22999,23000,23999,24000,36000}){
                overworld.setDayTime(time);
                test.assertTrue(old.getDayTime()==time,"The old-world dimension reads the primary real clock");
                for(int y:new int[]{-12,64,250}){
                    var inside=Vec3.atCenterOf(inner.atY(y));var outside=Vec3.atCenterOf(outer.atY(y));
                    test.assertTrue(EternalNight.inside(old,inside)&&!EternalNight.inside(old,outside),"Column boundary ignores altitude");
                    boolean open=time==12000||time==22999||time==36000;
                    test.assertTrue(EternalNight.allowsPortalTravel(old,inside,old,outside)==open
                            &&EternalNight.allowsPortalTravel(old,outside,old,inside)==open,"Both directions follow the actual clock: "+time);
                    test.assertTrue(EternalNight.allowsPortalTravel(overworld,outside,old,inside)==open
                            &&EternalNight.allowsPortalTravel(old,inside,overworld,outside)==open,"An album portal obeys the same clock: "+time);
                    test.assertTrue(EternalNight.allowsPortalTravel(overworld,outside,old,outside),"Outside-to-outside travel must be unaffected");
                }
            }
        }finally{overworld.setDayTime(oldTime);}
        test.succeed();
    }
}
