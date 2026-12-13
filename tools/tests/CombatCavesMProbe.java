import com.foam.relict.client.*;
import com.foam.relict.historical.NetherReactorBlock;
import com.foam.relict.registry.*;
import com.foam.relict.world.*;
import com.foam.relict.world.legacy.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Native pose matrices/UV conversion, creative policy and isolated historical cave oracle. */
class CombatCavesMProbe {
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    static final Path OUT=Path.of("build/tmp/combat-caves-m-preview");
    public static void main(String[] args)throws Exception{
        Files.createDirectories(OUT);caveOracle();poses();
        if(args.length>0&&args[0].equals("preview"))return;
        ExpansionEProbe.main(new String[0]);
        var source=PrimContentProbe.json("dimension/old_world.json").getAsJsonObject().getAsJsonObject("generator").deepCopy();source.add("settings",PrimContentProbe.json("worldgen/noise_settings/old_world.json"));
        var gen=(OldWorldChunkGenerator)ChunkGenerator.CODEC.parse(RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,ExpansionEProbe.lookupForTests),source).getOrThrow();gen.bindSeed(1030);
        var registry=new MappedRegistry<net.minecraft.world.level.biome.Biome>(Registries.BIOME,com.mojang.serialization.Lifecycle.stable());Registry.register(registry,net.minecraft.world.level.biome.Biomes.PLAINS,ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.BIOME).listElements().findFirst().orElseThrow().value());
        var chunk=new ProtoChunk(new ChunkPos(0,0),UpgradeData.EMPTY,LevelHeightAccessor.create(0,128),registry,null);
        for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=0;y<128;y++)chunk.setBlockState(new BlockPos(x,y,z),ModBlocks.STONE.get().defaultBlockState(),false);
        LevelReader waterOutside=(LevelReader)java.lang.reflect.Proxy.newProxyInstance(LevelReader.class.getClassLoader(),new Class[]{LevelReader.class},(proxy,m,a)->m.getName().equals("getFluidState")?Blocks.WATER.defaultBlockState().getFluidState():null);
        gen.applyLegacyCaves(chunk,waterOutside,1030);
        int air=0;for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=1;y<=120;y++){var s=chunk.getBlockState(new BlockPos(x,y,z));check(!s.getFluidState().is(net.minecraft.tags.FluidTags.WATER),"Caves never create underground water");if(x==0||x==15||z==0||z==15)check(!s.isAir()&&s.getFluidState().isEmpty(),"Actual neighbor-water seam remains sealed");else if(s.isAir())air++;}
        check(air>0,"Real adapter carves branching interior, not a no-op");
        check(NetherReactorBlock.canActivate(true,false)&&NetherReactorBlock.canActivate(false,false)&&!NetherReactorBlock.canActivate(true,true),"Creative/survival allowed; spectators not allowed");
        for(int base:new int[]{1,2}){var random=RandomSource.create(1030);long total=0;for(int i=0;i<100000;i++)total+=NetherReactorBlock.boostedMobCount(base,random);double ratio=total/(100000.0*base);check(Math.abs(ratio-1.2)<.005,"Reactor expected20% count: "+ratio);System.out.println("M REACTOR base="+base+" request multiplier="+ratio);}
        check(NetherReactorBlock.DURATION==1800&&NetherReactorBlock.MOB_LIMIT==4,"90s timeline and bounded crowd cap");
        ClassicBlockingPose.registerPredicates();int swords=0;
        for(var item:ModItems.ITEMS.getEntries())if(item.get() instanceof com.foam.relict.item.ClassicSwordItem){swords++;check(net.minecraft.client.renderer.item.ItemProperties.getProperty(new ItemStack(item.get()),ResourceLocation.fromNamespaceAndPath("relict","blocking"))!=null,"Blocking property registered");}
        check(swords==4,"All four owned swords");
        var root=net.minecraft.client.model.HumanoidModel.createMesh(net.minecraft.client.model.geom.builders.CubeDeformation.NONE,0).getRoot().bake(64,64);var model=new net.minecraft.client.model.HumanoidModel<>(root);
        var transform=(net.neoforged.neoforge.client.IArmPoseTransformer)ClassicArmPose.BLOCK.getParameter(1);
        for(HumanoidArm arm:HumanoidArm.values()){var part=arm==HumanoidArm.RIGHT?model.rightArm:model.leftArm;part.xRot=.4F;transform.applyTransform(model,null,arm);check(Math.abs(part.xRot-(.2F-(float)(Math.PI/10)*3))<1e-6&&part.yRot==0,"Actual 1.0 heldItem3 arm pose");}
        System.out.println("M PASS: native pose/UV and4facing3rd-hand transforms, cave oracle, live chunk adapter/water seals, creative reactor,1.2x waves,4owned blocking properties and1.0 arm pose.");
    }
    static void poses()throws Exception{
        var right=new PoseStack();ClassicBlockingPose.firstPerson(right,1,0);
        var left=new PoseStack();ClassicBlockingPose.firstPerson(left,-1,0);
        var old=new PoseStack();old.translate(.56F,-.52F,-.72F);old.mulPose(Axis.YP.rotationDegrees(45));old.scale(.4F,.4F,.4F);old.translate(-.5F,.2F,0);old.mulPose(Axis.YP.rotationDegrees(30));old.mulPose(Axis.XP.rotationDegrees(-80));old.mulPose(Axis.YP.rotationDegrees(60));old.translate(0,-.3F,0);old.scale(1.5F,1.5F,1.5F);old.mulPose(Axis.YP.rotationDegrees(50));old.mulPose(Axis.ZP.rotationDegrees(-25));old.translate(-.9375F,-.0625F,0);
        for(float u:new float[]{.05F,.4F,.9F})for(float v:new float[]{.05F,.4F,.9F}){
            var actual=right.last().pose().transformPosition(new Vector3f(u-.5F,.5F-v,.03125F));
            var expected=old.last().pose().transformPosition(new Vector3f(1-u,1-v,0));
            check(actual.distance(expected)<2e-6,"Native generated sprite maps to original maxU-first UV");
            var mirrored=left.last().pose().transformPosition(new Vector3f(u-.5F,.5F-v,.03125F));check(mirrored.distance(new Vector3f(-actual.x,actual.y,actual.z))<2e-6,"True left/right first-person mirror");
        }
        var legacy=new Matrix4f().translate(-.0625F,.4375F,.0625F).translate(.05F,0,-.1F).rotateY((float)Math.toRadians(-50)).rotateX((float)Math.toRadians(-10)).rotateZ((float)Math.toRadians(-60)).translate(0,.1875F,0).scale(.625F,-.625F,.625F).rotateX((float)Math.toRadians(-100)).rotateY((float)Math.toRadians(45)).translate(0,-.3F,0).scale(1.5F).rotateY((float)Math.toRadians(50)).rotateZ((float)Math.toRadians(-25)).translate(-.4375F,.4375F,-.03125F).scale(-1,1,1);
        var json=com.google.gson.JsonParser.parseString(Files.readString(OUT.resolve("models/iron_sword_blocking.json"))).getAsJsonObject().getAsJsonObject("display");
        var matrices=new LinkedHashMap<String,float[]>();matrices.put("right",right.last().pose().get(new float[16]));matrices.put("left",left.last().pose().get(new float[16]));matrices.put("before",new Matrix4f(right.last().pose()).scale(-1,1,1).get(new float[16]));
        for(boolean isLeft:new boolean[]{false,true}){
            var d=json.getAsJsonObject(isLeft?"thirdperson_lefthand":"thirdperson_righthand");var rotation=vec(d,"rotation");var translation=vec(d,"translation").mul(1/16F);var scale=vec(d,"scale");
            var pose=new PoseStack();pose.mulPose(Axis.XP.rotationDegrees(-90));pose.mulPose(Axis.YP.rotationDegrees(180));pose.translate((isLeft?-1:1)/16F,.125F,-.625F);
            new net.minecraft.client.renderer.block.model.ItemTransform(rotation,translation,scale).apply(isLeft,pose);
            for(int yaw:new int[]{0,90,180,270})for(float u:new float[]{-.4F,.4F})for(float v:new float[]{-.4F,.4F}){
                var point=new Vector3f(u,v,0);var expected=legacy.transformPosition(new Vector3f(point));if(isLeft)expected.x=-expected.x;
                var actual=pose.last().pose().transformPosition(new Vector3f(point));var rotate=new Matrix4f().rotateY((float)Math.toRadians(yaw));rotate.transformPosition(actual);rotate.transformPosition(expected);check(actual.distance(expected)<3e-6,"1.0 held sprite matches native3rd transform yaw="+yaw+" left="+isLeft);
            }
            matrices.put(isLeft?"third_left":"third_right",pose.last().pose().get(new float[16]));
        }
        Files.writeString(OUT.resolve("pose_matrices.json"),new com.google.gson.Gson().toJson(matrices));System.out.println("M POSE PASS: original UV mapping, left/right mirrors and4facings of native ItemTransform.");
    }
    static Vector3f vec(com.google.gson.JsonObject o,String key){var a=o.getAsJsonArray(key);return new Vector3f(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat());}
    static byte[] solid(){byte[] data=new byte[32768];Arrays.fill(data,(byte)1);for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=0;y<5;y++)data[(x*16+z)*128+y]=7;return data;}
    static void caveOracle()throws Exception{
        try(var loader=new URLClassLoader(new URL[]{Path.of("E:/另一个PCl/.minecraft/versions/b1.8.1/b1.8.1.jar").toUri().toURL()},ClassLoader.getPlatformClassLoader())){
            var world=loader.loadClass("rv");var uf=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");uf.setAccessible(true);var unsafe=(sun.misc.Unsafe)uf.get(null);Object dummy=unsafe.allocateInstance(world);
            var base=loader.loadClass("sh");var randomField=base.getDeclaredField("c");randomField.setAccessible(true);var worldField=base.getDeclaredField("d");worldField.setAccessible(true);
            long changed=0;int compared=0;
            for(long seed:new long[]{0,1030,8675309})for(int[] at:new int[][]{{0,0},{-10,12},{12,-9},{20,18}}){
                byte[] expected=solid(),actual=expected.clone();
                for(String type:new String[]{"aad","nj"}){
                    var cl=loader.loadClass(type);Object carver=cl.getConstructor().newInstance();worldField.set(carver,dummy);var random=(Random)randomField.get(carver);random.setSeed(seed);long sx=random.nextLong(),sz=random.nextLong();
                    var area=cl.getDeclaredMethod("a",world,int.class,int.class,int.class,int.class,byte[].class);area.setAccessible(true);
                    for(int x=at[0]-8;x<=at[0]+8;x++)for(int z=at[1]-8;z<=at[1]+8;z++){random.setSeed((long)x*sx^(long)z*sz^seed);area.invoke(carver,dummy,x,z,at[0],at[1],expected);}
                }
                LegacyCaves.carve(seed,at[0],at[1],actual);check(Arrays.equals(expected,actual),"Exact Beta cave+canyon bytes seed="+seed+" chunk="+Arrays.toString(at));compared+=actual.length;for(byte b:actual)if(b==0||b==10)changed++;
            }
            check(changed>1000,"Historical tunnel samples actually excavated blocks");System.out.println("M CAVE ORACLE PASS: "+compared+" exact blocks; "+changed+" excavated cells,3seeds/negative coords.");
        }
    }
}
