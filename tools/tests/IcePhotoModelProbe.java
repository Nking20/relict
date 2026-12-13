import com.foam.relict.client.IceologerRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.*;
import net.minecraft.client.model.geom.ModelPart;

/** Bake actual client mesh and inspect UVs without starting a client or claiming GPU/visual QA. */
class IcePhotoModelProbe {
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        var root=IceologerRenderer.layer().bakeRoot();
        for(var name:new String[]{"head","body","arms","right_arm","left_arm","right_leg","left_leg"})check(root.hasChild(name),"Native animation bone "+name);
        check(root.getChild("head").hasChild("hat")&&root.getChild("head").hasChild("nose")&&root.getChild("body").hasChild("collar"),"Independent hood, nose and collar");
        var cubes=ModelPart.class.getDeclaredField("cubes");cubes.setAccessible(true);
        var polys=ModelPart.Cube.class.getDeclaredField("polygons");polys.setAccessible(true);int vertices=0,parts=0;
        for(var part:root.getAllParts().toList()){
            parts++;
            for(var cube:(java.util.List<?>)cubes.get(part))for(var polygon:(Object[])polys.get(cube)){
                var field=polygon.getClass().getDeclaredField("vertices");field.setAccessible(true);
                for(var vertex:(Object[])field.get(polygon)){
                    var u=vertex.getClass().getDeclaredField("u");var v=vertex.getClass().getDeclaredField("v");u.setAccessible(true);v.setAccessible(true);
                    check(u.getFloat(vertex)>=0&&u.getFloat(vertex)<=1&&v.getFloat(vertex)>=0&&v.getFloat(vertex)<=1,"Actual baked UV stays in atlas");vertices++;
                }
            }
        }
        // Extreme spell pose: native illager animation turns separate arms around the shoulders.
        root.getChild("right_arm").zRot=(float)Math.PI*.75F;root.getChild("left_arm").zRot=-(float)Math.PI*.75F;
        int[] visited={0};root.visit(new PoseStack(),(pose,path,index,cube)->{
            check(pose.pose().isFinite(),"No nonfinite pose matrices at "+path);visited[0]++;
        });
        check(visited[0]>=10&&vertices>=240,"Complete baked mesh");
        System.out.println("ICE PHOTO MODEL PASS: "+parts+" parts, "+vertices+" UV vertices, extreme spell pose matrices finite. Not a GPU render.");
    }
}
