package com.foam.relict.world.legacy;
import java.util.Random;

/** Beta1.8.1 MapGenCaves/MapGenRavine. No independent large sphere feature.
 * Local workers retain the original RNG order, sine table, branching, tapered
 * tunnel walk, occasional entrance rooms, and canyon cross-section variation.
 */
public final class LegacyCaves {
    private LegacyCaves(){}
    public static void carve(long seed,int x,int z,byte[] blocks){new LegacyCaveWorker().carve(seed,x,z,blocks);new LegacyRavineWorker().carve(seed,x,z,blocks);}
}
abstract class LegacyCarverBase {
    protected int b=8;protected Random c=new Random();
    final void carve(long seed,int x,int z,byte[] blocks){
        c.setSeed(seed);long sx=c.nextLong(),sz=c.nextLong();
        for(int nx=x-b;nx<=x+b;nx++)for(int nz=z-b;nz<=z+b;nz++){c.setSeed((long)nx*sx^(long)nz*sz^seed);a(nx,nz,x,z,blocks);}
    }
    protected abstract void a(int x,int z,int chunkX,int chunkZ,byte[] blocks);
}
final class LegacyCaveMath {
    private static final float[] SIN=new float[65536];
    static{for(int i=0;i<65536;i++)SIN[i]=(float)Math.sin((double)i*Math.PI*2.0/65536.0);}
    static float a(float angle){return SIN[(int)(angle*10430.378F)&65535];}
    static float b(float angle){return SIN[(int)(angle*10430.378F+16384.0F)&65535];}
    static int b(double value){int i=(int)value;return value<i?i-1:i;}
}


final class LegacyCaveWorker extends LegacyCarverBase {
   protected void a(long var1, int var3, int var4, byte[] var5, double var6, double var8, double var10) {
      this.a(var1, var3, var4, var5, var6, var8, var10, 1.0F + this.c.nextFloat() * 6.0F, 0.0F, 0.0F, -1, -1, 0.5);
   }

   protected void a(
      long var1,
      int var3,
      int var4,
      byte[] var5,
      double var6,
      double var8,
      double var10,
      float var12,
      float var13,
      float var14,
      int var15,
      int var16,
      double var17
   ) {
      double var19 = (double)(var3 * 16 + 8);
      double var21 = (double)(var4 * 16 + 8);
      float var23 = 0.0F;
      float var24 = 0.0F;
      Random var25 = new Random(var1);
      if (var16 <= 0) {
         int var26 = this.b * 16 - 16;
         var16 = var26 - var25.nextInt(var26 / 4);
      }

      boolean var57 = false;
      if (var15 == -1) {
         var15 = var16 / 2;
         var57 = true;
      }

      int var27 = var25.nextInt(var16 / 2) + var16 / 4;

      for (boolean var28 = var25.nextInt(6) == 0; var15 < var16; var15++) {
         double var29 = 1.5 + (double)(LegacyCaveMath.a((float)var15 * (float) Math.PI / (float)var16) * var12 * 1.0F);
         double var31 = var29 * var17;
         float var33 = LegacyCaveMath.b(var14);
         float var34 = LegacyCaveMath.a(var14);
         var6 += (double)(LegacyCaveMath.b(var13) * var33);
         var8 += (double)var34;
         var10 += (double)(LegacyCaveMath.a(var13) * var33);
         if (var28) {
            var14 *= 0.92F;
         } else {
            var14 *= 0.7F;
         }

         var14 += var24 * 0.1F;
         var13 += var23 * 0.1F;
         var24 *= 0.9F;
         var23 *= 0.75F;
         var24 += (var25.nextFloat() - var25.nextFloat()) * var25.nextFloat() * 2.0F;
         var23 += (var25.nextFloat() - var25.nextFloat()) * var25.nextFloat() * 4.0F;
         if (!var57 && var15 == var27 && var12 > 1.0F && var16 > 0) {
            this.a(
               var25.nextLong(),
               var3,
               var4,
               var5,
               var6,
               var8,
               var10,
               var25.nextFloat() * 0.5F + 0.5F,
               var13 - (float) (Math.PI / 2),
               var14 / 3.0F,
               var15,
               var16,
               1.0
            );
            this.a(
               var25.nextLong(),
               var3,
               var4,
               var5,
               var6,
               var8,
               var10,
               var25.nextFloat() * 0.5F + 0.5F,
               var13 + (float) (Math.PI / 2),
               var14 / 3.0F,
               var15,
               var16,
               1.0
            );
            return;
         }

         if (var57 || var25.nextInt(4) != 0) {
            double var35 = var6 - var19;
            double var37 = var10 - var21;
            double var39 = (double)(var16 - var15);
            double var41 = (double)(var12 + 2.0F + 16.0F);
            if (var35 * var35 + var37 * var37 - var39 * var39 > var41 * var41) {
               return;
            }

            if (!(var6 < var19 - 16.0 - var29 * 2.0)
               && !(var10 < var21 - 16.0 - var29 * 2.0)
               && !(var6 > var19 + 16.0 + var29 * 2.0)
               && !(var10 > var21 + 16.0 + var29 * 2.0)) {
               int var58 = LegacyCaveMath.b(var6 - var29) - var3 * 16 - 1;
               int var36 = LegacyCaveMath.b(var6 + var29) - var3 * 16 + 1;
               int var59 = LegacyCaveMath.b(var8 - var31) - 1;
               int var38 = LegacyCaveMath.b(var8 + var31) + 1;
               int var60 = LegacyCaveMath.b(var10 - var29) - var4 * 16 - 1;
               int var40 = LegacyCaveMath.b(var10 + var29) - var4 * 16 + 1;
               if (var58 < 0) {
                  var58 = 0;
               }

               if (var36 > 16) {
                  var36 = 16;
               }

               if (var59 < 1) {
                  var59 = 1;
               }

               if (var38 > 128 - 8) {
                  var38 = 128 - 8;
               }

               if (var60 < 0) {
                  var60 = 0;
               }

               if (var40 > 16) {
                  var40 = 16;
               }

               boolean var61 = false;

               for (int var42 = var58; !var61 && var42 < var36; var42++) {
                  for (int var43 = var60; !var61 && var43 < var40; var43++) {
                     for (int var44 = var38 + 1; !var61 && var44 >= var59 - 1; var44--) {
                        int var45 = (var42 * 16 + var43) * 128 + var44;
                        if (var44 >= 0 && var44 < 128) {
                           if (var5[var45] == 8 || var5[var45] == 9) {
                              var61 = true;
                           }

                           if (var44 != var59 - 1 && var42 != var58 && var42 != var36 - 1 && var43 != var60 && var43 != var40 - 1) {
                              var44 = var59;
                           }
                        }
                     }
                  }
               }

               if (!var61) {
                  for (int var62 = var58; var62 < var36; var62++) {
                     double var63 = ((double)(var62 + var3 * 16) + 0.5 - var6) / var29;

                     for (int var64 = var60; var64 < var40; var64++) {
                        double var46 = ((double)(var64 + var4 * 16) + 0.5 - var10) / var29;
                        int var48 = (var62 * 16 + var64) * 128 + var38;
                        boolean var49 = false;
                        if (var63 * var63 + var46 * var46 < 1.0) {
                           for (int var50 = var38 - 1; var50 >= var59; var50--) {
                              double var51 = ((double)var50 + 0.5 - var8) / var31;
                              if (var51 > -0.7 && var63 * var63 + var51 * var51 + var46 * var46 < 1.0) {
                                 byte var53 = var5[var48];
                                 if (var53 == 2) {
                                    var49 = true;
                                 }

                                 if (var53 == 1 || var53 == 3 || var53 == 2) {
                                    if (var50 < 10) {
                                       var5[var48] = (byte)10;
                                    } else {
                                       var5[var48] = 0;
                                       if (var49 && var5[var48 - 1] == 3) {
                                          var5[var48 - 1] = (byte)2;
                                       }
                                    }
                                 }
                              }

                              var48--;
                           }
                        }
                     }
                  }

                  if (var57) {
                     break;
                  }
               }
            }
         }
      }
   }

   @Override
   protected void a(int var2, int var3, int var4, int var5, byte[] var6) {
      int var7 = this.c.nextInt(this.c.nextInt(this.c.nextInt(40) + 1) + 1);
      // Keep the original 1/15 starts and RNG sequence. Add one third of the adjacent roll.
      int roll = this.c.nextInt(15);
      if (roll != 0 && !(roll == 1 && this.c.nextInt(3) == 0)) {
         var7 = 0;
      }

      for (int var8 = 0; var8 < var7; var8++) {
         double var9 = (double)(var2 * 16 + this.c.nextInt(16));
         double var11 = (double)this.c.nextInt(this.c.nextInt(128 - 8) + 8);
         double var13 = (double)(var3 * 16 + this.c.nextInt(16));
         int var15 = 1;
         if (this.c.nextInt(4) == 0) {
            this.a(this.c.nextLong(), var4, var5, var6, var9, var11, var13);
            var15 += this.c.nextInt(4);
         }

         for (int var16 = 0; var16 < var15; var16++) {
            float var17 = this.c.nextFloat() * (float) Math.PI * 2.0F;
            float var18 = (this.c.nextFloat() - 0.5F) * 2.0F / 8.0F;
            float var19 = this.c.nextFloat() * 2.0F + this.c.nextFloat();
            if (this.c.nextInt(10) == 0) {
               var19 *= this.c.nextFloat() * this.c.nextFloat() * 3.0F + 1.0F;
            }

            this.a(this.c.nextLong(), var4, var5, var6, var9, var11, var13, var19, var17, var18, 0, 0, 1.0);
         }
      }
   }
}



final class LegacyRavineWorker extends LegacyCarverBase {
   private float[] a = new float[1024];

   protected void a(
      long var1,
      int var3,
      int var4,
      byte[] var5,
      double var6,
      double var8,
      double var10,
      float var12,
      float var13,
      float var14,
      int var15,
      int var16,
      double var17
   ) {
      Random var19 = new Random(var1);
      double var20 = (double)(var3 * 16 + 8);
      double var22 = (double)(var4 * 16 + 8);
      float var24 = 0.0F;
      float var25 = 0.0F;
      if (var16 <= 0) {
         int var26 = this.b * 16 - 16;
         var16 = var26 - var19.nextInt(var26 / 4);
      }

      boolean var56 = false;
      if (var15 == -1) {
         var15 = var16 / 2;
         var56 = true;
      }

      float var27 = 1.0F;

      for (int var28 = 0; var28 < 128; var28++) {
         if (var28 == 0 || var19.nextInt(3) == 0) {
            var27 = 1.0F + var19.nextFloat() * var19.nextFloat() * 1.0F;
         }

         this.a[var28] = var27 * var27;
      }

      for (; var15 < var16; var15++) {
         double var57 = 1.5 + (double)(LegacyCaveMath.a((float)var15 * (float) Math.PI / (float)var16) * var12 * 1.0F);
         double var30 = var57 * var17;
         var57 *= (double)var19.nextFloat() * 0.25 + 0.75;
         var30 *= (double)var19.nextFloat() * 0.25 + 0.75;
         float var32 = LegacyCaveMath.b(var14);
         float var33 = LegacyCaveMath.a(var14);
         var6 += (double)(LegacyCaveMath.b(var13) * var32);
         var8 += (double)var33;
         var10 += (double)(LegacyCaveMath.a(var13) * var32);
         var14 *= 0.7F;
         var14 += var25 * 0.05F;
         var13 += var24 * 0.05F;
         var25 *= 0.8F;
         var24 *= 0.5F;
         var25 += (var19.nextFloat() - var19.nextFloat()) * var19.nextFloat() * 2.0F;
         var24 += (var19.nextFloat() - var19.nextFloat()) * var19.nextFloat() * 4.0F;
         if (var56 || var19.nextInt(4) != 0) {
            double var34 = var6 - var20;
            double var36 = var10 - var22;
            double var38 = (double)(var16 - var15);
            double var40 = (double)(var12 + 2.0F + 16.0F);
            if (var34 * var34 + var36 * var36 - var38 * var38 > var40 * var40) {
               return;
            }

            if (!(var6 < var20 - 16.0 - var57 * 2.0)
               && !(var10 < var22 - 16.0 - var57 * 2.0)
               && !(var6 > var20 + 16.0 + var57 * 2.0)
               && !(var10 > var22 + 16.0 + var57 * 2.0)) {
               int var60 = LegacyCaveMath.b(var6 - var57) - var3 * 16 - 1;
               int var35 = LegacyCaveMath.b(var6 + var57) - var3 * 16 + 1;
               int var61 = LegacyCaveMath.b(var8 - var30) - 1;
               int var37 = LegacyCaveMath.b(var8 + var30) + 1;
               int var62 = LegacyCaveMath.b(var10 - var57) - var4 * 16 - 1;
               int var39 = LegacyCaveMath.b(var10 + var57) - var4 * 16 + 1;
               if (var60 < 0) {
                  var60 = 0;
               }

               if (var35 > 16) {
                  var35 = 16;
               }

               if (var61 < 1) {
                  var61 = 1;
               }

               if (var37 > 128 - 8) {
                  var37 = 128 - 8;
               }

               if (var62 < 0) {
                  var62 = 0;
               }

               if (var39 > 16) {
                  var39 = 16;
               }

               boolean var63 = false;

               for (int var41 = var60; !var63 && var41 < var35; var41++) {
                  for (int var42 = var62; !var63 && var42 < var39; var42++) {
                     for (int var43 = var37 + 1; !var63 && var43 >= var61 - 1; var43--) {
                        int var44 = (var41 * 16 + var42) * 128 + var43;
                        if (var43 >= 0 && var43 < 128) {
                           if (var5[var44] == 8 || var5[var44] == 9) {
                              var63 = true;
                           }

                           if (var43 != var61 - 1 && var41 != var60 && var41 != var35 - 1 && var42 != var62 && var42 != var39 - 1) {
                              var43 = var61;
                           }
                        }
                     }
                  }
               }

               if (!var63) {
                  for (int var64 = var60; var64 < var35; var64++) {
                     double var65 = ((double)(var64 + var3 * 16) + 0.5 - var6) / var57;

                     for (int var66 = var62; var66 < var39; var66++) {
                        double var45 = ((double)(var66 + var4 * 16) + 0.5 - var10) / var57;
                        int var47 = (var64 * 16 + var66) * 128 + var37;
                        boolean var48 = false;
                        if (var65 * var65 + var45 * var45 < 1.0) {
                           for (int var49 = var37 - 1; var49 >= var61; var49--) {
                              double var50 = ((double)var49 + 0.5 - var8) / var30;
                              if ((var65 * var65 + var45 * var45) * (double)this.a[var49] + var50 * var50 / 6.0 < 1.0) {
                                 byte var52 = var5[var47];
                                 if (var52 == 2) {
                                    var48 = true;
                                 }

                                 if (var52 == 1 || var52 == 3 || var52 == 2) {
                                    if (var49 < 10) {
                                       var5[var47] = (byte)10;
                                    } else {
                                       var5[var47] = 0;
                                       if (var48 && var5[var47 - 1] == 3) {
                                          var5[var47 - 1] = (byte)2;
                                       }
                                    }
                                 }
                              }

                              var47--;
                           }
                        }
                     }
                  }

                  if (var56) {
                     break;
                  }
               }
            }
         }
      }
   }

   protected void a(int var2, int var3, int var4, int var5, byte[] var6) {
      if (this.c.nextInt(50) == 0) {
         double var7 = (double)(var2 * 16 + this.c.nextInt(16));
         double var9 = (double)(this.c.nextInt(this.c.nextInt(40) + 8) + 20);
         double var11 = (double)(var3 * 16 + this.c.nextInt(16));
         byte var13 = 1;

         for (int var14 = 0; var14 < var13; var14++) {
            float var15 = this.c.nextFloat() * (float) Math.PI * 2.0F;
            float var16 = (this.c.nextFloat() - 0.5F) * 2.0F / 8.0F;
            float var17 = (this.c.nextFloat() * 2.0F + this.c.nextFloat()) * 2.0F;
            this.a(this.c.nextLong(), var4, var5, var6, var7, var9, var11, var17, var15, var16, 0, 0, 3.0);
         }
      }
   }
}

