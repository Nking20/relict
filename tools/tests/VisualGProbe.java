import com.foam.relict.client.OldWorldDimensionEffects;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.registry.ModItems;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.control.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

/** Standalone native probe. No client, save or graphics context is opened. */
class VisualGProbe {
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    static Object allocate(Class<?> c)throws Exception{
        var u=Class.forName("sun.misc.Unsafe");var f=u.getDeclaredField("theUnsafe");f.setAccessible(true);
        return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),c);
    }
    static class BlockLevel extends ServerLevel {
        Map<BlockPos,BlockState> blocks;
        private BlockLevel(){super(null,null,null,null,null,null,null,false,0L,List.of(),true,null);}
        @Override public BlockState getBlockState(BlockPos p){return blocks.getOrDefault(p,p.getY()<=64?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());}
        @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
        @Override public boolean hasChunkAt(BlockPos p){return true;}
        @Override public Player getNearestPlayer(Entity e,double distance){return null;}
        @Override public boolean noCollision(Entity e,AABB box){
            for(var entry:blocks.entrySet()){
                var p=entry.getKey();var shape=entry.getValue().getCollisionShape(this,p).move(p.getX(),p.getY(),p.getZ());
                if(Shapes.joinIsNotEmpty(Shapes.create(box),shape,BooleanOp.AND))return false;
            }
            return true;
        }
    }
    static class TestAnimal extends Animal {
        RandomSource rng;MoveControl move;LookControl look;JumpCounter jump;
        protected TestAnimal(){super(EntityType.COW,null);}
        @Override public AgeableMob getBreedOffspring(ServerLevel l,AgeableMob p){return null;}
        @Override public boolean isFood(ItemStack stack){return false;}
        @Override public RandomSource getRandom(){return rng;}
        @Override public boolean isOnFire(){return false;}
        @Override public MoveControl getMoveControl(){return move;}
        @Override public LookControl getLookControl(){return look;}
        @Override public JumpControl getJumpControl(){return jump;}
        @Override public float maxUpStep(){return .6F;}
    }
    static class JumpCounter extends JumpControl {
        int requests;
        JumpCounter(Mob mob){super(mob);}
        @Override public void jump(){requests++;}
    }
    static TestAnimal animal(BlockLevel level)throws Exception{
        var a=(TestAnimal)allocate(TestAnimal.class);a.rng=RandomSource.create(1030);
        a.move=new MoveControl(a);a.look=new LookControl(a);a.jump=new JumpCounter(a);
        var field=Entity.class.getDeclaredField("level");field.setAccessible(true);field.set(a,level);
        field=Entity.class.getDeclaredField("position");field.setAccessible(true);field.set(a,new Vec3(.5,65,.5));
        field=Entity.class.getDeclaredField("dimensions");field.setAccessible(true);field.set(a,EntityDimensions.scalable(.9F,1.4F));
        a.setBoundingBox(new AABB(.05,65,.05,.95,66.4,.95));
        field=Entity.class.getDeclaredField("onGround");field.setAccessible(true);field.setBoolean(a,true);
        return a;
    }
    static Goal wander(TestAnimal a)throws Exception{
        var type=Class.forName("com.foam.relict.ClassicMobEvents$EarlyAnimalWander");
        var ctor=type.getDeclaredConstructor(Animal.class);ctor.setAccessible(true);var goal=(Goal)ctor.newInstance(a);
        var field=type.getDeclaredField("walkingTicks");field.setAccessible(true);field.setInt(goal,20000);
        field=type.getDeclaredField("heading");field.setAccessible(true);field.setFloat(goal,0);
        return goal;
    }
    static void movement()throws Exception{
        var level=(BlockLevel)allocate(BlockLevel.class);level.blocks=new HashMap<>();var a=animal(level);var goal=wander(a);
        for(int i=0;i<10000;i++)goal.tick();
        check(a.jump.requests==0,"10,000 actual flat-ground wander ticks must never request a jump");
        a=animal(level);a.horizontalCollision=true;goal=wander(a);
        level.blocks.put(new BlockPos(0,65,1),Blocks.STONE.defaultBlockState());goal.tick();
        check(a.jump.requests==1,"Actual one-block obstacle with headroom requests a jump");
        for(int i=0;i<15;i++)goal.tick();check(a.jump.requests==1,"No repeated jump requests during the cooldown");
        level.blocks.put(new BlockPos(0,66,1),Blocks.STONE.defaultBlockState());a=animal(level);a.horizontalCollision=true;goal=wander(a);goal.tick();
        check(a.jump.requests==0,"Two-block wall makes the animal turn/rest instead of hop");
        level.blocks.clear();level.blocks.put(new BlockPos(0,65,1),Blocks.OAK_FENCE.defaultBlockState());
        a=animal(level);a.horizontalCollision=true;goal=wander(a);goal.tick();check(a.jump.requests==0,"Tall fence is not a one-block landing");
    }
    static CraftingInput input(com.google.gson.JsonObject json,Item item){
        var pattern=json.getAsJsonArray("pattern");int width=pattern.get(0).getAsString().length();var stacks=new ArrayList<ItemStack>();
        for(var row:pattern)for(char c:row.getAsString().toCharArray())stacks.add(c==' '?ItemStack.EMPTY:new ItemStack(item));
        return CraftingInput.of(width,pattern.size(),stacks);
    }
    public static void main(String[] args)throws Exception{
        PrimContentProbe.main(args);
        BuiltInRegistries.BLOCK.forEach(b->b.getStateDefinition().getPossibleStates().forEach(BlockState::initCache));
        var effects=new OldWorldDimensionEffects();var client=(ExpansionEProbe.CallbackLevel)allocate(ExpansionEProbe.CallbackLevel.class);var colors=new org.joml.Vector3f();
        float previous=-1,maxJump=0;int distinct=0;
        for(int i=0;i<=4096;i++){
            effects.adjustLightmapColors(client,0,.2F+.8F*i/4096,1,0,0,15,colors);
            check(previous<0||colors.x>=previous-1e-7,"Dawn brightens monotonically");
            if(previous>=0){maxJump=Math.max(maxJump,colors.x-previous);if(colors.x!=previous)distinct++;}previous=colors.x;
            check(colors.x==colors.y&&colors.y==colors.z,"Neutral old lighting retained");
        }
        check(maxJump<.001F&&distinct>4000,"Continuous dawn, no 11-step brightness staircase");
        effects.adjustLightmapColors(client,0,.2F,1,0,0,15,colors);check(colors.x<.1F,"Night remains dark");
        effects.adjustLightmapColors(client,0,.2F,1,0,14,0,colors);check(colors.x>.79F,"Torch light retained");
        client.flash=2;effects.adjustLightmapColors(client,0,.2F,1,0,0,15,colors);check(colors.x==1,"Lightning retained");
        List<Registry<?>> registries=new ArrayList<>();BuiltInRegistries.REGISTRY.forEach(registries::add);
        var lookup=new RegistryAccess.ImmutableRegistryAccess(registries);var ops=RegistryOps.create(JsonOps.INSTANCE,lookup);
        try(var vanilla=new ZipFile("build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar")){
            for(String part:List.of("helmet","chestplate","leggings","boots")){
                var json=PrimContentProbe.json("recipe/classic_iron_"+part+".json").getAsJsonObject();var recipe=(ShapedRecipe)Recipe.CODEC.parse(ops,json).getOrThrow();
                check(recipe.matches(input(json,ModItems.IRON_INGOT.get()),null),"Old iron crafts old "+part);
                check(!recipe.matches(input(json,Items.IRON_INGOT),null),"Vanilla iron must not craft old "+part);
                var mixed=input(json,ModItems.IRON_INGOT.get());var stacks=new ArrayList<>(mixed.items());stacks.set(0,new ItemStack(Items.IRON_INGOT));
                check(!recipe.matches(CraftingInput.of(mixed.width(),mixed.height(),stacks),null),"Mixed iron must not craft old "+part);
                var armor=ClassicExpansion.ARMOR.get("classic_iron_"+part).get();
                check(armor.isValidRepairItem(armor.getDefaultInstance(),new ItemStack(ModItems.IRON_INGOT.get()))&&!armor.isValidRepairItem(armor.getDefaultInstance(),new ItemStack(Items.IRON_INGOT)),"Old armor repairs only with old iron");
                try(var reader=new java.io.InputStreamReader(vanilla.getInputStream(vanilla.getEntry("data/minecraft/recipe/iron_"+part+".json")),java.nio.charset.StandardCharsets.UTF_8)){
                    var normal=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();var normalRecipe=(ShapedRecipe)Recipe.CODEC.parse(ops,normal).getOrThrow();
                    check(normalRecipe.matches(input(normal,Items.IRON_INGOT),null)&&!normalRecipe.matches(input(normal,ModItems.IRON_INGOT.get()),null),"Original recipe remains independent: "+part);
                }
            }
        }
        var skin=ImageIO.read(Path.of("src/main/resources/assets/relict/textures/entity/herobrine.png").toFile());
        check(skin.getWidth()==64&&skin.getHeight()==32,"Original skin UV dimensions retained");
        try(var source=new ZipFile("build/tmp/official_old_textures/minecraft-alpha-1.0.16.jar")){
            var entry=source.getEntry("char.png");if(entry==null)entry=source.getEntry("mob/char.png");var old=ImageIO.read(source.getInputStream(entry));
            for(int y=0;y<32;y++)for(int x=0;x<64;x++){
                int expected=y==12&&(x==9||x==10||x==13||x==14)?0xffffffff:old.getRGB(x,y);
                check(skin.getRGB(x,y)==expected,"Only symmetric original eye pixels may differ at "+x+","+y);
            }
        }
        movement();
        System.out.println("G PASS: continuous 4,097-sample dawn; dark night/torch/lightning; 10,000 flat wander ticks and real step/wall/fence/cooldown decisions; symmetric original-skin eyes; all four vanilla/old/mixed iron recipes and independent old-armor repair.");
    }
}
