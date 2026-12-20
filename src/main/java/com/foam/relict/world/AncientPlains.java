package com.foam.relict.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

/** Saved chunks keep their original biome palettes; this footprint only selects new terrain. */
public final class AncientPlains {
    public static final ResourceKey<Biome> BIOME=ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath("relict","ancient_plains"));
    static final int CELL=576;
    private AncientPlains(){}

    private static long hash(long seed,int x,int z){
        long h=seed ^ x*341873128712L ^ z*132897987541L;
        h=(h^(h>>>30))*0xbf58476d1ce4e5b9L;
        h=(h^(h>>>27))*0x94d049bb133111ebL;
        return h^(h>>>31);
    }

    static boolean region(long seed,int x,int z,int wallRadius){
        if(Math.abs(x)<384&&Math.abs(z)<384)return false;
        if(wallRadius>0&&((Math.abs(x)<20&&Math.abs(z)<=wallRadius+20)
                ||(Math.abs(z)<20&&Math.abs(x)<=wallRadius+20)))return false;
        long h=hash(seed,Math.floorDiv(x,CELL),Math.floorDiv(z,CELL));
        if((h&7)!=0)return false;
        int dx=Math.floorMod(x,CELL)-CELL/2, dz=Math.floorMod(z,CELL)-CELL/2;
        int radius=74+(int)((h>>>8)&31);
        double angle=Math.atan2(dz,dx);
        double edge=radius+7*Math.sin(angle*3+(h>>>15&7))+4*Math.cos(angle*5);
        return dx*dx+dz*dz<edge*edge;
    }

    record Surface(int y,boolean bare,boolean bedrock){}
    static Surface surface(long seed,int x,int z,int sea){
        int top=sea+5+(int)Math.round(1.7*Math.sin((x+(seed&127))/27.0)+1.5*Math.cos((z+(seed>>>8&127))/33.0));
        int cell=22;
        long h=hash(seed^0xe2bb159a7L,Math.floorDiv(x,cell),Math.floorDiv(z,cell));
        int dx=Math.floorMod(x,cell)-8-(int)(h>>>9&7),dz=Math.floorMod(z,cell)-8-(int)(h>>>12&7);
        int distance=dx*dx+dz*dz;
        boolean bare=(h&3)==0&&distance<=18;
        return new Surface(top-(bare?(distance<=4?2:1):0),bare,bare&&(h>>>3&7)==0&&distance<=2);
    }
}
