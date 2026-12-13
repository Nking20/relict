package com.foam.relict.world.legacy;

/** Beta 1.8.1 island/zoom/biome/river/Voronoi pipeline.
 * Mutable legacy RNG is confined to one layer graph per worker thread.
 * landChance=10 reproduces the reference; PRIM uses 3 for more walkable land.
 */
public final class LegacyBiomeLayers {
    private final ThreadLocal<Layer[]> layers;
    public LegacyBiomeLayers(long seed,int landChance){
        if(landChance<1||landChance>10)throw new IllegalArgumentException("landChance");
        layers=ThreadLocal.withInitial(()->create(seed,landChance));
    }
    public int[] generation(int x,int z,int width,int depth){return layers.get()[0].a(x,z,width,depth);}
    public int[] surface(int x,int z,int width,int depth){return layers.get()[1].a(x,z,width,depth);}
    private static Layer[] create(long seed,int chance){
        Layer base=new Island(1L,chance);
        base=new FuzzyZoom(2000L,base);base=new AddIsland(1L,base);
        for(int i=1;i<=4;i++){base=new Zoom(2000L+i,base);base=new AddIsland(i==1?2L:3L,base);}
        Layer river=new RiverInit(100L,base);river=Zoom.a(1000L,river,6);
        river=new Smooth(1000L,new RiverLayer(1L,river));
        Layer biomes=Zoom.a(1000L,new SelectBiome(200L,base),2);
        for(int i=0;i<4;i++){biomes=new Zoom(1000L+i,biomes);if(i==0)biomes=new AddIsland(3L,biomes);}
        Layer mixed=new RiverMix(100L,new Smooth(1000L,biomes),river);
        Layer voronoi=new Voronoi(10L,mixed);mixed.b(seed);voronoi.b(seed);
        return new Layer[]{mixed,voronoi};
    }
}

/** Historical biome IDs / density parameters, independent of modern registry IDs. */
final class LegacyBiomes {
    static final LegacyBiomes[] a=new LegacyBiomes[8];
    static final LegacyBiomes b=new LegacyBiomes(0,-1F,.5F),c=new LegacyBiomes(1,.1F,.3F),
        d=new LegacyBiomes(2,.1F,.2F),e=new LegacyBiomes(3,.2F,1.8F),
        f=new LegacyBiomes(4,.1F,.3F),g=new LegacyBiomes(5,.1F,.4F),
        h=new LegacyBiomes(6,-.2F,.1F),i=new LegacyBiomes(7,-.5F,0F);
    final int y;final float q,r;final byte n,o;
    private LegacyBiomes(int id,float height,float scale){y=id;q=height;r=scale;n=(byte)(id==2?12:2);o=(byte)(id==2?12:3);a[id]=this;}
    static LegacyBiomes[] map(int[] ids){var out=new LegacyBiomes[ids.length];for(int j=0;j<ids.length;j++)out[j]=a[ids[j]];return out;}
}
abstract class Layer {
   private long b;
   protected Layer a;
   private long c;
   private long d;

   

   public Layer(long var1) {
      this.d = var1;
      this.d = this.d * (this.d * 6364136223846793005L + 1442695040888963407L);
      this.d += var1;
      this.d = this.d * (this.d * 6364136223846793005L + 1442695040888963407L);
      this.d += var1;
      this.d = this.d * (this.d * 6364136223846793005L + 1442695040888963407L);
      this.d += var1;
   }

   public void b(long var1) {
      this.b = var1;
      if (this.a != null) {
         this.a.b(var1);
      }

      this.b = this.b * (this.b * 6364136223846793005L + 1442695040888963407L);
      this.b = this.b + this.d;
      this.b = this.b * (this.b * 6364136223846793005L + 1442695040888963407L);
      this.b = this.b + this.d;
      this.b = this.b * (this.b * 6364136223846793005L + 1442695040888963407L);
      this.b = this.b + this.d;
   }

   public void a(long var1, long var3) {
      this.c = this.b;
      this.c = this.c * (this.c * 6364136223846793005L + 1442695040888963407L);
      this.c += var1;
      this.c = this.c * (this.c * 6364136223846793005L + 1442695040888963407L);
      this.c += var3;
      this.c = this.c * (this.c * 6364136223846793005L + 1442695040888963407L);
      this.c += var1;
      this.c = this.c * (this.c * 6364136223846793005L + 1442695040888963407L);
      this.c += var3;
   }

   protected int a(int var1) {
      int var2 = (int)((this.c >> 24) % (long)var1);
      if (var2 < 0) {
         var2 += var1;
      }

      this.c = this.c * (this.c * 6364136223846793005L + 1442695040888963407L);
      this.c = this.c + this.b;
      return var2;
   }

   public abstract int[] a(int var1, int var2, int var3, int var4);
}

class Island extends Layer {
   private final int landChance;
   public Island(long var1, int landChance) {
      super(var1); this.landChance = landChance;
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      int[] var5 = new int[var3 * var4];

      for (int var6 = 0; var6 < var4; var6++) {
         for (int var7 = 0; var7 < var3; var7++) {
            this.a((long)(var1 + var7), (long)(var2 + var6));
            var5[var7 + var6 * var3] = this.a(this.landChance) == 0 ? 1 : 0;
         }
      }

      if (var1 > -var3 && var1 <= 0 && var2 > -var4 && var2 <= 0) {
         var5[-var1 + -var2 * var3] = 1;
      }

      return var5;
   }
}

class FuzzyZoom extends Layer {
   public FuzzyZoom(long var1, Layer var3) {
      super(var1);
      super.a = var3;
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      int var5 = var1 >> 1;
      int var6 = var2 >> 1;
      int var7 = (var3 >> 1) + 3;
      int var8 = (var4 >> 1) + 3;
      int[] var9 = this.a.a(var5, var6, var7, var8);
      int[] var10 = new int[var7 * 2 * var8 * 2];
      int var11 = var7 << 1;

      for (int var12 = 0; var12 < var8 - 1; var12++) {
         int var13 = var12 << 1;
         int var14 = var13 * var11;
         int var15 = var9[0 + (var12 + 0) * var7];
         int var16 = var9[0 + (var12 + 1) * var7];

         for (int var17 = 0; var17 < var7 - 1; var17++) {
            this.a((long)(var17 + var5 << 1), (long)(var12 + var6 << 1));
            int var18 = var9[var17 + 1 + (var12 + 0) * var7];
            int var19 = var9[var17 + 1 + (var12 + 1) * var7];
            var10[var14] = var15;
            var10[var14++ + var11] = this.a(var15, var16);
            var10[var14] = this.a(var15, var18);
            var10[var14++ + var11] = this.b(var15, var18, var16, var19);
            var15 = var18;
            var16 = var19;
         }
      }

      int[] var20 = new int[var3 * var4];

      for (int var21 = 0; var21 < var4; var21++) {
         System.arraycopy(var10, (var21 + (var2 & 1)) * (var7 << 1) + (var1 & 1), var20, var21 * var3, var3);
      }

      return var20;
   }

   protected int a(int var1, int var2) {
      return this.a(2) == 0 ? var1 : var2;
   }

   protected int b(int var1, int var2, int var3, int var4) {
      int var5 = this.a(4);
      if (var5 == 0) {
         return var1;
      } else if (var5 == 1) {
         return var2;
      } else {
         return var5 == 2 ? var3 : var4;
      }
   }
}

class Zoom extends Layer {
   public Zoom(long var1, Layer var3) {
      super(var1);
      super.a = var3;
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      int var5 = var1 >> 1;
      int var6 = var2 >> 1;
      int var7 = (var3 >> 1) + 3;
      int var8 = (var4 >> 1) + 3;
      int[] var9 = this.a.a(var5, var6, var7, var8);
      int[] var10 = new int[var7 * 2 * var8 * 2];
      int var11 = var7 << 1;

      for (int var12 = 0; var12 < var8 - 1; var12++) {
         int var13 = var12 << 1;
         int var14 = var13 * var11;
         int var15 = var9[0 + (var12 + 0) * var7];
         int var16 = var9[0 + (var12 + 1) * var7];

         for (int var17 = 0; var17 < var7 - 1; var17++) {
            this.a((long)(var17 + var5 << 1), (long)(var12 + var6 << 1));
            int var18 = var9[var17 + 1 + (var12 + 0) * var7];
            int var19 = var9[var17 + 1 + (var12 + 1) * var7];
            var10[var14] = var15;
            var10[var14++ + var11] = this.a(var15, var16);
            var10[var14] = this.a(var15, var18);
            var10[var14++ + var11] = this.b(var15, var18, var16, var19);
            var15 = var18;
            var16 = var19;
         }
      }

      int[] var20 = new int[var3 * var4];

      for (int var21 = 0; var21 < var4; var21++) {
         System.arraycopy(var10, (var21 + (var2 & 1)) * (var7 << 1) + (var1 & 1), var20, var21 * var3, var3);
      }

      return var20;
   }

   protected int a(int var1, int var2) {
      return this.a(2) == 0 ? var1 : var2;
   }

   protected int b(int var1, int var2, int var3, int var4) {
      if (var2 == var3 && var3 == var4) {
         return var2;
      } else if (var1 == var2 && var1 == var3) {
         return var1;
      } else if (var1 == var2 && var1 == var4) {
         return var1;
      } else if (var1 == var3 && var1 == var4) {
         return var1;
      } else if (var1 == var2 && var3 != var4) {
         return var1;
      } else if (var1 == var3 && var2 != var4) {
         return var1;
      } else if (var1 == var4 && var2 != var3) {
         return var1;
      } else if (var2 == var1 && var3 != var4) {
         return var2;
      } else if (var2 == var3 && var1 != var4) {
         return var2;
      } else if (var2 == var4 && var1 != var3) {
         return var2;
      } else if (var3 == var1 && var2 != var4) {
         return var3;
      } else if (var3 == var2 && var1 != var4) {
         return var3;
      } else if (var3 == var4 && var1 != var2) {
         return var3;
      } else if (var4 == var1 && var2 != var3) {
         return var3;
      } else if (var4 == var2 && var1 != var3) {
         return var3;
      } else if (var4 == var3 && var1 != var2) {
         return var3;
      } else {
         int var5 = this.a(4);
         if (var5 == 0) {
            return var1;
         } else if (var5 == 1) {
            return var2;
         } else {
            return var5 == 2 ? var3 : var4;
         }
      }
   }

   public static Layer a(long var0, Layer var2, int var3) {
      Object var4 = var2;

      for (int var5 = 0; var5 < var3; var5++) {
         var4 = new Zoom(var0 + (long)var5, (Layer)var4);
      }

      return (Layer)var4;
   }
}

class AddIsland extends Layer {
   public AddIsland(long var1, Layer var3) {
      super(var1);
      this.a = var3;
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      int var5 = var1 - 1;
      int var6 = var2 - 1;
      int var7 = var3 + 2;
      int var8 = var4 + 2;
      int[] var9 = this.a.a(var5, var6, var7, var8);
      int[] var10 = new int[var3 * var4];

      for (int var11 = 0; var11 < var4; var11++) {
         for (int var12 = 0; var12 < var3; var12++) {
            int var13 = var9[var12 + 0 + (var11 + 0) * var7];
            int var14 = var9[var12 + 2 + (var11 + 0) * var7];
            int var15 = var9[var12 + 0 + (var11 + 2) * var7];
            int var16 = var9[var12 + 2 + (var11 + 2) * var7];
            int var17 = var9[var12 + 1 + (var11 + 1) * var7];
            this.a((long)(var12 + var1), (long)(var11 + var2));
            if (var17 != 0 || var13 == 0 && var14 == 0 && var15 == 0 && var16 == 0) {
               if (var17 != 1 || var13 == 1 && var14 == 1 && var15 == 1 && var16 == 1) {
                  var10[var12 + var11 * var3] = var17;
               } else {
                  var10[var12 + var11 * var3] = 1 - this.a(5) / 4;
               }
            } else {
               var10[var12 + var11 * var3] = 0 + this.a(3) / 2;
            }
         }
      }

      return var10;
   }
}

class RiverInit extends Layer {
   public RiverInit(long var1, Layer var3) {
      super(var1);
      this.a = var3;
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      int[] var5 = this.a.a(var1, var2, var3, var4);
      int[] var6 = new int[var3 * var4];

      for (int var7 = 0; var7 < var4; var7++) {
         for (int var8 = 0; var8 < var3; var8++) {
            this.a((long)(var8 + var1), (long)(var7 + var2));
            var6[var8 + var7 * var3] = var5[var8 + var7 * var3] > 0 ? this.a(2) + 2 : 0;
         }
      }

      return var6;
   }
}

class RiverLayer extends Layer {
   public RiverLayer(long var1, Layer var3) {
      super(var1);
      super.a = var3;
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      int var5 = var1 - 1;
      int var6 = var2 - 1;
      int var7 = var3 + 2;
      int var8 = var4 + 2;
      int[] var9 = this.a.a(var5, var6, var7, var8);
      int[] var10 = new int[var3 * var4];

      for (int var11 = 0; var11 < var4; var11++) {
         for (int var12 = 0; var12 < var3; var12++) {
            int var13 = var9[var12 + 0 + (var11 + 1) * var7];
            int var14 = var9[var12 + 2 + (var11 + 1) * var7];
            int var15 = var9[var12 + 1 + (var11 + 0) * var7];
            int var16 = var9[var12 + 1 + (var11 + 2) * var7];
            int var17 = var9[var12 + 1 + (var11 + 1) * var7];
            if (var17 == 0 || var13 == 0 || var14 == 0 || var15 == 0 || var16 == 0) {
               var10[var12 + var11 * var3] = LegacyBiomes.i.y;
            } else if (var17 == var13 && var17 == var15 && var17 == var14 && var17 == var16) {
               var10[var12 + var11 * var3] = -1;
            } else {
               var10[var12 + var11 * var3] = LegacyBiomes.i.y;
            }
         }
      }

      return var10;
   }
}

class Smooth extends Layer {
   public Smooth(long var1, Layer var3) {
      super(var1);
      super.a = var3;
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      int var5 = var1 - 1;
      int var6 = var2 - 1;
      int var7 = var3 + 2;
      int var8 = var4 + 2;
      int[] var9 = this.a.a(var5, var6, var7, var8);
      int[] var10 = new int[var3 * var4];

      for (int var11 = 0; var11 < var4; var11++) {
         for (int var12 = 0; var12 < var3; var12++) {
            int var13 = var9[var12 + 0 + (var11 + 1) * var7];
            int var14 = var9[var12 + 2 + (var11 + 1) * var7];
            int var15 = var9[var12 + 1 + (var11 + 0) * var7];
            int var16 = var9[var12 + 1 + (var11 + 2) * var7];
            int var17 = var9[var12 + 1 + (var11 + 1) * var7];
            if (var13 == var14 && var15 == var16) {
               this.a((long)(var12 + var1), (long)(var11 + var2));
               if (this.a(2) == 0) {
                  var17 = var13;
               } else {
                  var17 = var15;
               }
            } else {
               if (var13 == var14) {
                  var17 = var13;
               }

               if (var15 == var16) {
                  var17 = var15;
               }
            }

            var10[var12 + var11 * var3] = var17;
         }
      }

      return var10;
   }
}

class SelectBiome extends Layer {
   private LegacyBiomes[] b = new LegacyBiomes[]{LegacyBiomes.d, LegacyBiomes.f, LegacyBiomes.e, LegacyBiomes.h, LegacyBiomes.c, LegacyBiomes.g};

   public SelectBiome(long var1, Layer var3) {
      super(var1);
      this.a = var3;
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      int[] var5 = this.a.a(var1, var2, var3, var4);
      int[] var6 = new int[var3 * var4];

      for (int var7 = 0; var7 < var4; var7++) {
         for (int var8 = 0; var8 < var3; var8++) {
            this.a((long)(var8 + var1), (long)(var7 + var2));
            var6[var8 + var7 * var3] = var5[var8 + var7 * var3] > 0 ? this.b[this.a(this.b.length)].y : 0;
         }
      }

      return var6;
   }
}

class RiverMix extends Layer {
   private Layer b;
   private Layer c;

   public RiverMix(long var1, Layer var3, Layer var4) {
      super(var1);
      this.b = var3;
      this.c = var4;
   }

   @Override
   public void b(long var1) {
      this.b.b(var1);
      this.c.b(var1);
      super.b(var1);
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      int[] var5 = this.b.a(var1, var2, var3, var4);
      int[] var6 = this.c.a(var1, var2, var3, var4);
      int[] var7 = new int[var3 * var4];

      for (int var8 = 0; var8 < var3 * var4; var8++) {
         if (var5[var8] == LegacyBiomes.b.y) {
            var7[var8] = var5[var8];
         } else {
            var7[var8] = var6[var8] >= 0 ? var6[var8] : var5[var8];
         }
      }

      return var7;
   }
}

class Voronoi extends Layer {
   public Voronoi(long var1, Layer var3) {
      super(var1);
      super.a = var3;
   }

   @Override
   public int[] a(int var1, int var2, int var3, int var4) {
      var1 -= 2;
      var2 -= 2;
      byte var5 = 2;
      int var6 = 1 << var5;
      int var7 = var1 >> var5;
      int var8 = var2 >> var5;
      int var9 = (var3 >> var5) + 3;
      int var10 = (var4 >> var5) + 3;
      int[] var11 = this.a.a(var7, var8, var9, var10);
      int var12 = var9 << var5;
      int var13 = var10 << var5;
      int[] var14 = new int[var12 * var13];

      for (int var15 = 0; var15 < var10 - 1; var15++) {
         int var16 = var11[0 + (var15 + 0) * var9];
         int var17 = var11[0 + (var15 + 1) * var9];

         for (int var18 = 0; var18 < var9 - 1; var18++) {
            double var19 = (double)var6 * 0.9;
            this.a((long)(var18 + var7 << var5), (long)(var15 + var8 << var5));
            double var21 = ((double)this.a(1024) / 1024.0 - 0.5) * var19;
            double var23 = ((double)this.a(1024) / 1024.0 - 0.5) * var19;
            this.a((long)(var18 + var7 + 1 << var5), (long)(var15 + var8 << var5));
            double var25 = ((double)this.a(1024) / 1024.0 - 0.5) * var19 + (double)var6;
            double var27 = ((double)this.a(1024) / 1024.0 - 0.5) * var19;
            this.a((long)(var18 + var7 << var5), (long)(var15 + var8 + 1 << var5));
            double var29 = ((double)this.a(1024) / 1024.0 - 0.5) * var19;
            double var31 = ((double)this.a(1024) / 1024.0 - 0.5) * var19 + (double)var6;
            this.a((long)(var18 + var7 + 1 << var5), (long)(var15 + var8 + 1 << var5));
            double var33 = ((double)this.a(1024) / 1024.0 - 0.5) * var19 + (double)var6;
            double var35 = ((double)this.a(1024) / 1024.0 - 0.5) * var19 + (double)var6;
            int var37 = var11[var18 + 1 + (var15 + 0) * var9];
            int var38 = var11[var18 + 1 + (var15 + 1) * var9];

            for (int var39 = 0; var39 < var6; var39++) {
               int var40 = ((var15 << var5) + var39) * var12 + (var18 << var5);

               for (int var41 = 0; var41 < var6; var41++) {
                  double var42 = ((double)var39 - var23) * ((double)var39 - var23) + ((double)var41 - var21) * ((double)var41 - var21);
                  double var44 = ((double)var39 - var27) * ((double)var39 - var27) + ((double)var41 - var25) * ((double)var41 - var25);
                  double var46 = ((double)var39 - var31) * ((double)var39 - var31) + ((double)var41 - var29) * ((double)var41 - var29);
                  double var48 = ((double)var39 - var35) * ((double)var39 - var35) + ((double)var41 - var33) * ((double)var41 - var33);
                  if (var42 < var44 && var42 < var46 && var42 < var48) {
                     var14[var40++] = var16;
                  } else if (var44 < var42 && var44 < var46 && var44 < var48) {
                     var14[var40++] = var37;
                  } else if (var46 < var42 && var46 < var44 && var46 < var48) {
                     var14[var40++] = var17;
                  } else {
                     var14[var40++] = var38;
                  }
               }
            }

            var16 = var37;
            var17 = var38;
         }
      }

      int[] var52 = new int[var3 * var4];

      for (int var53 = 0; var53 < var4; var53++) {
         System.arraycopy(var14, (var53 + (var2 & var6 - 1)) * (var9 << var5) + (var1 & var6 - 1), var52, var53 * var3, var3);
      }

      return var52;
   }
}

