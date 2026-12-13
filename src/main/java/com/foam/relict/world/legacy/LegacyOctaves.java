package com.foam.relict.world.legacy;
import java.util.Random;
/** Exact legacy octave sampling, including its special 2D branch and Y-cell cache. */


public class LegacyOctaves {
   private ImprovedNoise[] a;
   private int b;

   public LegacyOctaves(Random var1, int var2) {
      this.b = var2;
      this.a = new ImprovedNoise[var2];

      for (int var3 = 0; var3 < var2; var3++) {
         this.a[var3] = new ImprovedNoise(var1);
      }
   }

   public double a(double var1, double var3) {
      double var5 = 0.0;
      double var7 = 1.0;

      for (int var9 = 0; var9 < this.b; var9++) {
         var5 += this.a[var9].a(var1 * var7, var3 * var7) / var7;
         var7 /= 2.0;
      }

      return var5;
   }

   public double[] a(double[] var1, int var2, int var3, int var4, int var5, int var6, int var7, double var8, double var10, double var12) {
      if (var1 == null) {
         var1 = new double[var5 * var6 * var7];
      } else {
         for (int var14 = 0; var14 < var1.length; var14++) {
            var1[var14] = 0.0;
         }
      }

      double var27 = 1.0;

      for (int var16 = 0; var16 < this.b; var16++) {
         double var17 = (double)var2 * var27 * var8;
         double var19 = (double)var3 * var27 * var10;
         double var21 = (double)var4 * var27 * var12;
         long var23 = (long)Math.floor(var17);
         long var25 = (long)Math.floor(var21);
         var17 -= (double)var23;
         var21 -= (double)var25;
         var23 %= 16777216L;
         var25 %= 16777216L;
         var17 += (double)var23;
         var21 += (double)var25;
         this.a[var16].a(var1, var17, var19, var21, var5, var6, var7, var8 * var27, var10 * var27, var12 * var27, var27);
         var27 /= 2.0;
      }

      return var1;
   }

   public double[] a(double[] var1, int var2, int var3, int var4, int var5, double var6, double var8, double var10) {
      return this.a(var1, var2, 10, var3, var4, 1, var5, var6, 1.0, var8);
   }

   /**
    * Replace only the two high-frequency limit fields' outer columns. Before Beta 1.8
    * their absolute coordinates weren't wrapped. ImprovedNoise's int floor saturates
    * (and underflows on the negative side); its fractional fade extrapolates instead.
    * Sampling absolute lattice columns keeps shared chunk edges identical.
    */
   void farLands(double[] field, int x, int y, int z, int width, int height, int depth,
                 double frequency, int edge) {
      if (edge == 0 || (!reachesEdge(x, width, edge) && !reachesEdge(z, depth, edge))) return;
      var column = new double[height];
      for (int ix = 0; ix < width; ix++) {
         long bx = (x + (long)ix) * 4;
         boolean overflowX = Math.abs(bx) >= edge;
         for (int iz = 0; iz < depth; iz++) {
            long bz = (z + (long)iz) * 4;
            boolean overflowZ = Math.abs(bz) >= edge;
            if (!overflowX && !overflowZ) continue;
            double sx = overflowX ? overflowCell(bx, edge) : x + (double)ix;
            double sz = overflowZ ? overflowCell(bz, edge) : z + (double)iz;
            java.util.Arrays.fill(column, 0.0);
            double scale = frequency, amplitude = 1.0;
            for (int octave = 0; octave < this.b; octave++) {
               double nx = sx * scale, nz = sz * scale;
               this.a[octave].a(column, overflowX ? nx : wrap(nx), y * scale, overflowZ ? nz : wrap(nz),
                     1, height, 1, scale, scale, scale, amplitude);
               scale *= .5;
               amplitude *= .5;
            }
            System.arraycopy(column, 0, field, (ix * depth + iz) * height, height);
         }
      }
   }

   private static boolean reachesEdge(int start, int count, int edge) {
      return Math.abs(start * 4L) >= edge || Math.abs((start + (long)count - 1) * 4L) >= edge;
   }

   private static double overflowCell(long block, int edge) {
      // Historical crossing is ~12,550,821, varying slightly with octave offsets.
      // Use the first four-block lattice coordinate guaranteed past it for every seed.
      return Math.copySign((12_550_828L + Math.abs(block) - edge) * .25, block);
   }

   private static double wrap(double value) {
      long whole = (long)Math.floor(value);
      return value - whole + whole % 16_777_216L;
   }
}



final class ImprovedNoise {
   private int[] d = new int[512];
   public double a;
   public double b;
   public double c;

   public ImprovedNoise() {
      this(new Random());
   }

   public ImprovedNoise(Random var1) {
      this.a = var1.nextDouble() * 256.0;
      this.b = var1.nextDouble() * 256.0;
      this.c = var1.nextDouble() * 256.0;
      int var2 = 0;

      while (var2 < 256) {
         this.d[var2] = var2++;
      }

      for (int var5 = 0; var5 < 256; var5++) {
         int var3 = var1.nextInt(256 - var5) + var5;
         int var4 = this.d[var5];
         this.d[var5] = this.d[var3];
         this.d[var3] = var4;
         this.d[var5 + 256] = this.d[var5];
      }
   }

   public double a(double var1, double var3, double var5) {
      double var7 = var1 + this.a;
      double var9 = var3 + this.b;
      double var11 = var5 + this.c;
      int var13 = (int)var7;
      int var14 = (int)var9;
      int var15 = (int)var11;
      if (var7 < (double)var13) {
         var13--;
      }

      if (var9 < (double)var14) {
         var14--;
      }

      if (var11 < (double)var15) {
         var15--;
      }

      int var16 = var13 & 0xFF;
      int var17 = var14 & 0xFF;
      int var18 = var15 & 0xFF;
      var7 -= (double)var13;
      var9 -= (double)var14;
      var11 -= (double)var15;
      double var19 = var7 * var7 * var7 * (var7 * (var7 * 6.0 - 15.0) + 10.0);
      double var21 = var9 * var9 * var9 * (var9 * (var9 * 6.0 - 15.0) + 10.0);
      double var23 = var11 * var11 * var11 * (var11 * (var11 * 6.0 - 15.0) + 10.0);
      int var25 = this.d[var16] + var17;
      int var26 = this.d[var25] + var18;
      int var27 = this.d[var25 + 1] + var18;
      int var28 = this.d[var16 + 1] + var17;
      int var29 = this.d[var28] + var18;
      int var30 = this.d[var28 + 1] + var18;
      return this.b(
         var23,
         this.b(
            var21,
            this.b(var19, this.a(this.d[var26], var7, var9, var11), this.a(this.d[var29], var7 - 1.0, var9, var11)),
            this.b(var19, this.a(this.d[var27], var7, var9 - 1.0, var11), this.a(this.d[var30], var7 - 1.0, var9 - 1.0, var11))
         ),
         this.b(
            var21,
            this.b(var19, this.a(this.d[var26 + 1], var7, var9, var11 - 1.0), this.a(this.d[var29 + 1], var7 - 1.0, var9, var11 - 1.0)),
            this.b(var19, this.a(this.d[var27 + 1], var7, var9 - 1.0, var11 - 1.0), this.a(this.d[var30 + 1], var7 - 1.0, var9 - 1.0, var11 - 1.0))
         )
      );
   }

   public final double b(double var1, double var3, double var5) {
      return var3 + var1 * (var5 - var3);
   }

   public final double a(int var1, double var2, double var4) {
      int var6 = var1 & 15;
      double var7 = (double)(1 - ((var6 & 8) >> 3)) * var2;
      double var9 = var6 < 4 ? 0.0 : (var6 != 12 && var6 != 14 ? var4 : var2);
      return ((var6 & 1) == 0 ? var7 : -var7) + ((var6 & 2) == 0 ? var9 : -var9);
   }

   public final double a(int var1, double var2, double var4, double var6) {
      int var8 = var1 & 15;
      double var9 = var8 < 8 ? var2 : var4;
      double var11 = var8 < 4 ? var4 : (var8 != 12 && var8 != 14 ? var6 : var2);
      return ((var8 & 1) == 0 ? var9 : -var9) + ((var8 & 2) == 0 ? var11 : -var11);
   }

   public double a(double var1, double var3) {
      return this.a(var1, var3, 0.0);
   }

   public void a(double[] var1, double var2, double var4, double var6, int var8, int var9, int var10, double var11, double var13, double var15, double var17) {
      if (var9 == 1) {
         int var64 = 0;
         int var66 = 0;
         int var21 = 0;
         int var69 = 0;
         double var72 = 0.0;
         double var76 = 0.0;
         int var80 = 0;
         double var82 = 1.0 / var17;

         for (int var30 = 0; var30 < var8; var30++) {
            double var83 = var2 + (double)var30 * var11 + this.a;
            int var85 = (int)var83;
            if (var83 < (double)var85) {
               var85--;
            }

            int var34 = var85 & 0xFF;
            var83 -= (double)var85;
            double var86 = var83 * var83 * var83 * (var83 * (var83 * 6.0 - 15.0) + 10.0);

            for (int var87 = 0; var87 < var10; var87++) {
               double var89 = var6 + (double)var87 * var15 + this.c;
               int var91 = (int)var89;
               if (var89 < (double)var91) {
                  var91--;
               }

               int var92 = var91 & 0xFF;
               var89 -= (double)var91;
               double var93 = var89 * var89 * var89 * (var89 * (var89 * 6.0 - 15.0) + 10.0);
               var64 = this.d[var34] + 0;
               var66 = this.d[var64] + var92;
               var21 = this.d[var34 + 1] + 0;
               var69 = this.d[var21] + var92;
               var72 = this.b(var86, this.a(this.d[var66], var83, var89), this.a(this.d[var69], var83 - 1.0, 0.0, var89));
               var76 = this.b(var86, this.a(this.d[var66 + 1], var83, 0.0, var89 - 1.0), this.a(this.d[var69 + 1], var83 - 1.0, 0.0, var89 - 1.0));
               double var94 = this.b(var93, var72, var76);
               var1[var80++] += var94 * var82;
            }
         }
      } else {
         int var19 = 0;
         double var20 = 1.0 / var17;
         int var22 = -1;
         int var23 = 0;
         int var24 = 0;
         int var25 = 0;
         int var26 = 0;
         int var27 = 0;
         int var28 = 0;
         double var29 = 0.0;
         double var31 = 0.0;
         double var33 = 0.0;
         double var35 = 0.0;

         for (int var37 = 0; var37 < var8; var37++) {
            double var38 = var2 + (double)var37 * var11 + this.a;
            int var40 = (int)var38;
            if (var38 < (double)var40) {
               var40--;
            }

            int var41 = var40 & 0xFF;
            var38 -= (double)var40;
            double var42 = var38 * var38 * var38 * (var38 * (var38 * 6.0 - 15.0) + 10.0);

            for (int var44 = 0; var44 < var10; var44++) {
               double var45 = var6 + (double)var44 * var15 + this.c;
               int var47 = (int)var45;
               if (var45 < (double)var47) {
                  var47--;
               }

               int var48 = var47 & 0xFF;
               var45 -= (double)var47;
               double var49 = var45 * var45 * var45 * (var45 * (var45 * 6.0 - 15.0) + 10.0);

               for (int var51 = 0; var51 < var9; var51++) {
                  double var52 = var4 + (double)var51 * var13 + this.b;
                  int var54 = (int)var52;
                  if (var52 < (double)var54) {
                     var54--;
                  }

                  int var55 = var54 & 0xFF;
                  var52 -= (double)var54;
                  double var56 = var52 * var52 * var52 * (var52 * (var52 * 6.0 - 15.0) + 10.0);
                  if (var51 == 0 || var55 != var22) {
                     var22 = var55;
                     var23 = this.d[var41] + var55;
                     var24 = this.d[var23] + var48;
                     var25 = this.d[var23 + 1] + var48;
                     var26 = this.d[var41 + 1] + var55;
                     var27 = this.d[var26] + var48;
                     var28 = this.d[var26 + 1] + var48;
                     var29 = this.b(var42, this.a(this.d[var24], var38, var52, var45), this.a(this.d[var27], var38 - 1.0, var52, var45));
                     var31 = this.b(var42, this.a(this.d[var25], var38, var52 - 1.0, var45), this.a(this.d[var28], var38 - 1.0, var52 - 1.0, var45));
                     var33 = this.b(var42, this.a(this.d[var24 + 1], var38, var52, var45 - 1.0), this.a(this.d[var27 + 1], var38 - 1.0, var52, var45 - 1.0));
                     var35 = this.b(
                        var42, this.a(this.d[var25 + 1], var38, var52 - 1.0, var45 - 1.0), this.a(this.d[var28 + 1], var38 - 1.0, var52 - 1.0, var45 - 1.0)
                     );
                  }

                  double var58 = this.b(var56, var29, var31);
                  double var60 = this.b(var56, var33, var35);
                  double var62 = this.b(var49, var58, var60);
                  var1[var19++] += var62 * var20;
               }
            }
         }
      }
   }
}

