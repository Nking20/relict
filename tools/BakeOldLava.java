import java.awt.image.BufferedImage;
import java.lang.reflect.*;
import java.net.URLClassLoader;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Offline baking of the actual 1.0 TextureLavaFX and TextureLavaFlowFX.
 * Constructors are deliberately skipped so no Minecraft blocks, window or GL initialize. */
class BakeOldLava {
    public static void main(String[] args)throws Exception{
        Path jar=Path.of(args[0]),out=Path.of(args[1]);Files.createDirectories(out);
        Class<?> unsafeClass=Class.forName("sun.misc.Unsafe");Field f=unsafeClass.getDeclaredField("theUnsafe");f.setAccessible(true);Object unsafe=f.get(null);
        try(var loader=new URLClassLoader(new java.net.URL[]{jar.toUri().toURL()},ClassLoader.getPlatformClassLoader())){
            for(String name:new String[]{"yu","ss"}){
                Class<?> type=Class.forName(name,false,loader);Object fx=unsafeClass.getMethod("allocateInstance",Class.class).invoke(unsafe,type);
                for(String field:new String[]{"g","h","i","j"}){Field a=type.getDeclaredField(field);a.setAccessible(true);a.set(fx,new float[256]);}
                Field pixels=type.getSuperclass().getDeclaredField("a");pixels.setAccessible(true);pixels.set(fx,new byte[1024]);
                Method tick=type.getMethod("a");for(int n=0;n<256;n++)tick.invoke(fx);
                int size=name.equals("ss")?32:16,frames=128;var image=new BufferedImage(size,size*frames,BufferedImage.TYPE_INT_ARGB);
                for(int frame=0;frame<frames;frame++){
                    tick.invoke(fx);byte[] rgba=(byte[])pixels.get(fx);
                    for(int y=0;y<size;y++)for(int x=0;x<size;x++){int i=((x&15)+(y&15)*16)*4;int color=0xff000000|(rgba[i]&255)<<16|(rgba[i+1]&255)<<8|(rgba[i+2]&255);image.setRGB(x,y+frame*size,color);}
                }
                ImageIO.write(image,"PNG",out.resolve(name.equals("ss")?"classic_lava_flow.png":"classic_lava_still.png").toFile());
            }
        }
        System.out.println("Baked actual 1.0 lava algorithms:128 frames each; still16px/flow32px; no client started.");
    }
}
