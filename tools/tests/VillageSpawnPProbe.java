import com.foam.relict.april.AprilContent;
import net.minecraft.world.entity.animal.IronGolem;
import com.foam.relict.world.OldVillageStructure;
import java.lang.reflect.Method;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/** Native guard-spawn regression. Run with PrimContentProbe and ExpansionEProbe on the classpath. */
class VillageSpawnPProbe {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static class ForbiddenFullLevel extends ServerLevel {
        private ForbiddenFullLevel(){super(null,null,null,null,null,null,null,false,0L,List.of(),true,null);}
        @Override public net.minecraft.world.flag.FeatureFlagSet enabledFeatures(){return net.minecraft.world.flag.FeatureFlags.VANILLA_SET;}
        @Override public boolean noCollision(Entity entity){throw new AssertionError("Forbidden FULL-world collision lookup during generation");}
        @Override public boolean noCollision(Entity entity,AABB box){throw new AssertionError("Forbidden FULL-world collision lookup during generation");}
        @Override public BlockGetter getChunkForCollisions(int x,int z){throw new AssertionError("Forbidden FULL-world chunk access during generation");}
    }
    static class Region extends ExpansionEProbe.BlockWorld {
        final ForbiddenFullLevel full;
        final WorldBorder border=new WorldBorder();
        final List<Entity> entities=new ArrayList<>();
        int collisionChecks,regionalChunkReads;
        boolean allowEntity=true;
        Region()throws Exception{full=(ForbiddenFullLevel)ExpansionEProbe.allocate(ForbiddenFullLevel.class);}
        @Override public Object invoke(Object proxy,Method method,Object[] args)throws Throwable{
            return switch(method.getName()){
                case "getLevel"->full;
                case "noCollision"->{collisionChecks++;yield java.lang.reflect.InvocationHandler.invokeDefault(proxy,method,args);}
                case "getChunkForCollisions"->{regionalChunkReads++;yield level;}
                case "getEntityCollisions"->List.of();
                case "getWorldBorder"->border;
                case "addFreshEntity"->{if(allowEntity)entities.add((Entity)args[0]);yield allowEntity;}
                default->super.invoke(proxy,method,args);
            };
        }
    }
    static final BoundingBox CLIP=new BoundingBox(-32,0,-32,96,127,96);
    static void place(OldVillageStructure.VillagePiece piece,Region region){
        piece.postProcess(region.level,null,null,RandomSource.create(1030),CLIP,new ChunkPos(0,0),BlockPos.ZERO);
    }
    @SuppressWarnings({"unchecked","rawtypes"})
    public static void main(String[] args)throws Exception{
        ExpansionEProbe.main(args);
        // The lightweight bootstrap skips NeoForge's own attribute registration lifecycle.
        var attributeRegister=net.neoforged.neoforge.common.NeoForgeMod.class.getDeclaredField("ATTRIBUTES");
        attributeRegister.setAccessible(true);
        var frozen=net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen");frozen.setAccessible(true);
        frozen.setBoolean(net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE,false);
        var eventConstructor=net.neoforged.neoforge.registries.RegisterEvent.class.getDeclaredConstructor(net.minecraft.resources.ResourceKey.class,net.minecraft.core.Registry.class);
        eventConstructor.setAccessible(true);
        var addEntries=net.neoforged.neoforge.registries.DeferredRegister.class.getDeclaredMethod("addEntries",net.neoforged.neoforge.registries.RegisterEvent.class);
        addEntries.setAccessible(true);addEntries.invoke(attributeRegister.get(null),eventConstructor.newInstance(
            net.minecraft.core.registries.Registries.ATTRIBUTE,net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE));
        var fluidRegister=net.neoforged.neoforge.common.NeoForgeMod.class.getDeclaredField("VANILLA_FLUID_TYPES");
        fluidRegister.setAccessible(true);
        addEntries.invoke(fluidRegister.get(null),eventConstructor.newInstance(
            net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES,net.neoforged.neoforge.registries.NeoForgeRegistries.FLUID_TYPES));
        var attributes=net.neoforged.neoforge.common.CommonHooks.class.getDeclaredField("FORGE_ATTRIBUTES");
        attributes.setAccessible(true);
        ((Map)attributes.get(null)).put(AprilContent.LOVE_GOLEM.get(),IronGolem.createAttributes().build());
        int cases=0;
        for(boolean desert:new boolean[]{false,true})for(int turn=0;turn<4;turn++){
            var piece=new OldVillageStructure.VillagePiece(1,0,64,0,turn,desert);
            var region=new Region();place(piece,region);
            check(region.collisionChecks>0&&region.regionalChunkReads>0,"Real CollisionGetter uses region-local blocks");
            check(region.entities.size()==1&&region.entities.getFirst().getType()==AprilContent.LOVE_GOLEM.get(),"Love golem actually spawns");
            check(piece.createTag(null).getBoolean("GuardianAdded"),"Successful addition persists");
            var reloaded=new OldVillageStructure.VillagePiece(piece.createTag(null));place(reloaded,region);
            check(region.entities.size()==1,"Reloading does not duplicate guard");

            var blockedPiece=new OldVillageStructure.VillagePiece(1,0,64,0,turn,desert);
            var blocked=new Region();var home=blockedPiece.world(6,1,3);
            blocked.blocks.put(home,Blocks.STONE.defaultBlockState());place(blockedPiece,blocked);
            check(blocked.entities.isEmpty()&&!blockedPiece.createTag(null).getBoolean("GuardianAdded"),"Obstructed guard stays unspawned");

            var retryPiece=new OldVillageStructure.VillagePiece(1,0,64,0,turn,desert);
            var retry=new Region();retry.allowEntity=false;place(retryPiece,retry);
            check(!retryPiece.createTag(null).getBoolean("GuardianAdded"),"Rejected entity may retry");
            retry.allowEntity=true;place(retryPiece,retry);
            check(retry.entities.size()==1&&retryPiece.createTag(null).getBoolean("GuardianAdded"),"Retry succeeds without FULL-world access");
            cases+=3;
        }
        System.out.println("P PASS: "+cases+" guard spawn/blocked/retry cases across both themes and four rotations; real regional collision queries; no FULL-world queries; saved no-duplicate flag.");
    }
}
