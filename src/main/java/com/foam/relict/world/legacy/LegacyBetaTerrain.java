package com.foam.relict.world.legacy;
import java.util.*;

/** Beta 1.8.1 5x17x5 density field and 4x8x4 interpolation; 128-block world.
 * Adaptations: land ratio, submerged shore patches, PRIM palettes/vegetation/carvers.
 * This is not a claim of whole-world same-seed parity with a historical client.
 */
public final class LegacyBetaTerrain {
    public static final int HEIGHT=128;
    private final ThreadLocal<Worker> workers;
    public LegacyBetaTerrain(long seed,int landChance,int seaLevel){this(seed,landChance,seaLevel,0);}
    public LegacyBetaTerrain(long seed,int landChance,int seaLevel,int farLandsStart){
        this(seed,landChance,seaLevel,farLandsStart,null);
    }
    @FunctionalInterface public interface Uplift { boolean allowed(int x,int z); }
    public LegacyBetaTerrain(long seed,int landChance,int seaLevel,int farLandsStart,Uplift uplift){
        workers=ThreadLocal.withInitial(()->{
            Worker worker=new Worker(seed,landChance,seaLevel,farLandsStart);
            worker.uplift=uplift;
            return worker;
        });
    }
    public byte[] raw(int x,int z){return workers.get().raw(x,z);}
    public byte[] surfaced(int x,int z){var w=workers.get();byte[] data=w.raw(x,z).clone();w.a(x,z,data,LegacyBiomes.map(w.biomes.surface(x*16,z*16,16,16)));return data;}
    public double[] density(int cellX,int cellZ){var w=workers.get();w.y=LegacyBiomes.map(w.biomes.generation(cellX-2,cellZ-2,10,10));return w.a(null,cellX,0,cellZ,5,17,5);}
    private static final class Worker {
        private Uplift uplift;
        // Before surface replacement, so structure queries and actual columns agree.
        private void liftLand(int cx,int cz,byte[] blocks) {
            for(int x=0;x<16;x++) for(int z=0;z<16;z++){
                int bx=cx*16+x,bz=cz*16+z, base=(x*16+z)*HEIGHT;
                if(farWaterColumn(bx,bz)) continue;
                int top=HEIGHT-1;
                while(top>0 && blocks[base+top]==0) top--;
                if(top<seaLevel+3 || top>122 || blocks[base+top]!=1 || !uplift.allowed(bx,bz)) continue;
                int rise=Math.min(HEIGHT-1-top,Math.min(6,1+(top-seaLevel-3)/7));
                Arrays.fill(blocks,base+top+1,base+top+1+rise,(byte)1);
            }
        }
        final Random n;final LegacyOctaves o,p,q,r,a,b,c;final LegacyBiomeLayers biomes;final int seaLevel,farLandsStart;
        double[] u,v=new double[256],g,h,i,j,k;float[] l;LegacyBiomes[] y;
        final LinkedHashMap<Long,byte[]> cache=new LinkedHashMap<>(16,.75F,true){protected boolean removeEldestEntry(Map.Entry<Long,byte[]> e){return size()>16;}};
        Worker(long seed,int chance,int sea,int farLandsStart){n=new Random(seed);o=new LegacyOctaves(n,16);p=new LegacyOctaves(n,16);q=new LegacyOctaves(n,8);r=new LegacyOctaves(n,4);a=new LegacyOctaves(n,10);b=new LegacyOctaves(n,16);c=new LegacyOctaves(n,8);biomes=new LegacyBiomeLayers(seed,chance);seaLevel=sea;this.farLandsStart=farLandsStart;}
        byte[] raw(int x,int z){long key=((long)x<<32)^(z&0xffffffffL);return cache.computeIfAbsent(key,unused->{byte[] bytes=new byte[32768];a(x,z,bytes);return bytes;});}
        private boolean farWaterColumn(int x,int z){
            // Include the interpolated transition from the last ordinary lattice column.
            return farLandsStart>0 && (Math.abs((long)x)>=Math.max(1,farLandsStart-3)
                || Math.abs((long)z)>=Math.max(1,farLandsStart-3));
        }
        private void drainRoofedFarLands(int chunkX,int chunkZ,byte[] blocks){
            if(!farWaterColumn(chunkX*16,chunkZ*16)&&!farWaterColumn(chunkX*16+15,chunkZ*16+15))return;
            for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                if(!farWaterColumn(chunkX*16+x,chunkZ*16+z))continue;
                int offset=(x*16+z)*128, highest=127;
                while(highest>=0&&blocks[offset+highest]!=1)highest--;
                // The ordinary ocean still fills to sea level; not one source block
                // is inserted in enclosed or overhung honeycomb space.
                for(int y=0;y<Math.min(highest,seaLevel);y++)if(blocks[offset+y]==9)blocks[offset+y]=0;
            }
        }
public void a(int var1, int var2, byte[] var3) {
      byte var4 = 4;
      int var5 = 128 / 8;
      int var6 = seaLevel;
      int var7 = var4 + 1;
      int var8 = 128 / 8 + 1;
      int var9 = var4 + 1;
      this.y = LegacyBiomes.map(biomes.generation(var1*4-2,var2*4-2,10,10));
      this.u = this.a(this.u, var1 * var4, 0, var2 * var4, var7, var8, var9);

      for (int var10 = 0; var10 < var4; var10++) {
         for (int var11 = 0; var11 < var4; var11++) {
            for (int var12 = 0; var12 < var5; var12++) {
               double var13 = 0.125;
               double var15 = this.u[((var10 + 0) * var9 + var11 + 0) * var8 + var12 + 0];
               double var17 = this.u[((var10 + 0) * var9 + var11 + 1) * var8 + var12 + 0];
               double var19 = this.u[((var10 + 1) * var9 + var11 + 0) * var8 + var12 + 0];
               double var21 = this.u[((var10 + 1) * var9 + var11 + 1) * var8 + var12 + 0];
               double var23 = (this.u[((var10 + 0) * var9 + var11 + 0) * var8 + var12 + 1] - var15) * var13;
               double var25 = (this.u[((var10 + 0) * var9 + var11 + 1) * var8 + var12 + 1] - var17) * var13;
               double var27 = (this.u[((var10 + 1) * var9 + var11 + 0) * var8 + var12 + 1] - var19) * var13;
               double var29 = (this.u[((var10 + 1) * var9 + var11 + 1) * var8 + var12 + 1] - var21) * var13;

               for (int var31 = 0; var31 < 8; var31++) {
                  double var32 = 0.25;
                  double var34 = var15;
                  double var36 = var17;
                  double var38 = (var19 - var15) * var32;
                  double var40 = (var21 - var17) * var32;

                  for (int var42 = 0; var42 < 4; var42++) {
                     int var43 = var42 + var10 * 4 << 11 | 0 + var11 * 4 << 7 | var12 * 8 + var31;
                     int var44 = 1 << 7;
                     double var45 = 0.25;
                     double var47 = var34;
                     double var49 = (var36 - var34) * var45;

                     for (int var51 = 0; var51 < 4; var51++) {
                        int var52 = 0;
                        if (var12 * 8 + var31 < var6) {
                           var52 = 9;
                        }

                        if (var47 > 0.0) {
                           var52 = 1;
                        }

                        var3[var43] = (byte)var52;
                        var43 += var44;
                        var47 += var49;
                     }

                     var34 += var38;
                     var36 += var40;
                  }

                  var15 += var23;
                  var17 += var25;
                  var19 += var27;
                  var21 += var29;
               }
            }
         }
      }
      if (uplift!=null) liftLand(var1,var2,var3);
      drainRoofedFarLands(var1,var2,var3);
   }
public void a(int var1, int var2, byte[] var3, LegacyBiomes[] var4) {
      int var5 = seaLevel;
      this.n.setSeed((long)var1*341873128712L+(long)var2*132897987541L);
      double[] shore=this.r.a(null,var1*16+10987,var2*16-7319,16,16,.03125,.03125,.5);
      double var6 = 0.03125;
      this.v = this.r.a(this.v, var1 * 16, var2 * 16, 0, 16, 16, 1, var6 * 2.0, var6 * 2.0, var6 * 2.0);

      for (int var8 = 0; var8 < 16; var8++) {
         for (int var9 = 0; var9 < 16; var9++) {
            LegacyBiomes var10 = var4[var9 + var8 * 16];
            int var11 = (int)(this.v[var8 + var9 * 16] / 3.0 + 3.0 + this.n.nextDouble() * 0.25);
            int var12 = -1;
            byte var13 = var10.n;
            byte var14 = var10.o;

            for (int var15 = 127; var15 >= 0; var15--) {
               int var16 = (var9 * 16 + var8) * 128 + var15;
               if (var15 <= 0 + this.n.nextInt(5)) {
                  var3[var16] = (byte)7;
               } else {
                  byte var17 = var3[var16];
                  if (var17 == 0) {
                     var12 = -1;
                  } else if (var17 == 1) {
                     if (var12 == -1) {
                        boolean submerged=var15<var5 && var3[var16+1]==9;
                        if (var11 <= 0) {
                           var13 = 0;
                           var14 = (byte)1;
                        } else if (var15 >= var5 - 4 && var15 <= var5 + 1) {
                           var13 = var10.n;
                           var14 = var10.o;
                           if(submerged && var10.y!=2 && shore[var9*16+var8]>1.4){var13=13;var14=13;}
                           else if(submerged && var10.y!=2 && shore[var9*16+var8]<-.6){var13=12;var14=12;}
                        }
                        if(submerged && var15<var5-4 && var10.y!=2 && shore[var9*16+var8]>1.4){var13=13;var14=13;}

                        if (var15 < var5 && var13 == 0 && !farWaterColumn(var1*16+var9,var2*16+var8)) {
                           var13 = (byte)9;
                        }

                        var12 = var11;
                        if (var15 >= var5 - 1) {
                           var3[var16] = var13;
                        } else {
                           var3[var16] = var14;
                        }
                     } else if (var12 > 0) {
                        var12--;
                        var3[var16] = var14;
                        if (var12 == 0 && var14 == 12) {
                           var12 = this.n.nextInt(4);
                           var14 = (byte)24;
                        }
                     }
                  }
               }
            }
         }
      }
   }
private double[] a(double[] var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      if (var1 == null) {
         var1 = new double[var5 * var6 * var7];
      }

      if (this.l == null) {
         this.l = new float[25];

         for (int var8 = -2; var8 <= 2; var8++) {
            for (int var9 = -2; var9 <= 2; var9++) {
               float var10 = 10.0F / (float)Math.sqrt((float)(var8 * var8 + var9 * var9) + 0.2F);
               this.l[var8 + 2 + (var9 + 2) * 5] = var10;
            }
         }
      }

      double var44 = 684.412;
      double var45 = 684.412;
      this.j = this.a.a(this.j, var2, var4, var5, var7, 1.121, 1.121, 0.5);
      this.k = this.b.a(this.k, var2, var4, var5, var7, 200.0, 200.0, 0.5);
      this.g = this.q.a(this.g, var2, var3, var4, var5, var6, var7, var44 / 80.0, var45 / 160.0, var44 / 80.0);
      this.h = this.o.a(this.h, var2, var3, var4, var5, var6, var7, var44, var45, var44);
      this.i = this.p.a(this.i, var2, var3, var4, var5, var6, var7, var44, var45, var44);
      this.o.farLands(this.h,var2,var3,var4,var5,var6,var7,var44,farLandsStart);
      this.p.farLands(this.i,var2,var3,var4,var5,var6,var7,var44,farLandsStart);
      boolean var43 = false;
      boolean var42 = false;
      int var12 = 0;
      int var13 = 0;

      for (int var14 = 0; var14 < var5; var14++) {
         for (int var15 = 0; var15 < var7; var15++) {
            float var16 = 0.0F;
            float var17 = 0.0F;
            float var18 = 0.0F;
            byte var19 = 2;
            LegacyBiomes var20 = this.y[var14 + 2 + (var15 + 2) * (var5 + 5)];

            for (int var21 = -var19; var21 <= var19; var21++) {
               for (int var22 = -var19; var22 <= var19; var22++) {
                  LegacyBiomes var23 = this.y[var14 + var21 + 2 + (var15 + var22 + 2) * (var5 + 5)];
                  float var24 = this.l[var21 + 2 + (var22 + 2) * 5] / (var23.q + 2.0F);
                  if (var23.q > var20.q) {
                     var24 /= 2.0F;
                  }

                  var16 += var23.r * var24;
                  var17 += var23.q * var24;
                  var18 += var24;
               }
            }

            var16 /= var18;
            var17 /= var18;
            var16 = var16 * 0.9F + 0.1F;
            var17 = (var17 * 4.0F - 1.0F) / 8.0F;
            double var50 = this.k[var13] / 8000.0;
            if (var50 < 0.0) {
               var50 = -var50 * 0.3;
            }

            var50 = var50 * 3.0 - 2.0;
            if (var50 < 0.0) {
               var50 /= 2.0;
               if (var50 < -1.0) {
                  var50 = -1.0;
               }

               var50 /= 1.4;
               var50 /= 2.0;
            } else {
               if (var50 > 1.0) {
                  var50 = 1.0;
               }

               var50 /= 8.0;
            }

            var13++;

            for (int var55 = 0; var55 < var6; var55++) {
               double var56 = (double)var17;
               double var26 = (double)var16;
               var56 += var50 * 0.2;
               var56 = var56 * (double)var6 / 16.0;
               double var28 = (double)var6 / 2.0 + var56 * 4.0;
               double var30 = 0.0;
               double var32 = ((double)var55 - var28) * 12.0 * 128.0 / 128.0 / var26;
               if (var32 < 0.0) {
                  var32 *= 4.0;
               }

               double var34 = this.h[var12] / 512.0;
               double var36 = this.i[var12] / 512.0;
               double var38 = (this.g[var12] / 10.0 + 1.0) / 2.0;
               if (var38 < 0.0) {
                  var30 = var34;
               } else if (var38 > 1.0) {
                  var30 = var36;
               } else {
                  var30 = var34 + (var36 - var34) * var38;
               }

               var30 -= var32;
               if (var55 > var6 - 4) {
                  double var40 = (double)((float)(var55 - (var6 - 4)) / 3.0F);
                  var30 = var30 * (1.0 - var40) + -10.0 * var40;
               }

               var1[var12] = var30;
               var12++;
            }
         }
      }

      return var1;
   }
    }
}

