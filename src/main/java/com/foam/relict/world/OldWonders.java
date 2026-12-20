package com.foam.relict.world;

import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.prim.PrimContent;
import com.foam.relict.restoration.TempleContent;
import com.foam.relict.registry.ModBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.*;
import static com.foam.relict.world.FarmsteadStructure.id;

/** Plan in local coordinates, reject unsafe sites before writing any part of the feature. */
@EventBusSubscriber(modid="relict",bus=EventBusSubscriber.Bus.MOD)
public final class OldWonders extends Feature<NoneFeatureConfiguration> {
    private static final String[] BIOMES={"classic_chunk","infdev_chunk","error_chunk"};
    private static final String[] PICTURES={"pixel_art_eclipse","pixel_art_acorn","pixel_art_fish"};
    private final int selected;
    public OldWonders(){this(-1);}
    private OldWonders(int selected){super(NoneFeatureConfiguration.CODEC);this.selected=selected;}
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(Registries.FEATURE,id("old_wonders"),OldWonders::new);
        for(int i=0;i<3;i++){
            int index=i;
            e.register(Registries.FEATURE,id(BIOMES[i]),()->new OldWonders(index));
            e.register(Registries.FEATURE,id(PICTURES[i]),()->new OldWonders(index+3));
        }
    }
    public enum Kind { CLASSIC, INFDEV, FAULT, MOAI, QANAT, DOLMEN, MOSAIC }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
        var level=ctx.level();
        var chunk=level.getChunk(ctx.origin());
        var c=chunk.getPos().getBlockAt(8,0,8);
        if(selected>=3){
            var plan=new Plan(level,ctx.origin(),Direction.NORTH,ctx.random());
            plan.picture=true;
            plan.mosaic(selected-3,4);
            return plan.commit();
        }
        int choice=selected;
        if(choice<0){
            if(!(ctx.chunkGenerator() instanceof OldWorldChunkGenerator gen)||!level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)
                    ||!chunk.getAllReferences().isEmpty()||!TutorialRuinStructure.clearOfLandmarks(gen,
                    BoundingBox.fromCorners(c.offset(-8,0,-8),c.offset(7,128,7))))return false;
            var biome=level.getBiome(c.atY(60));
            for(int i=0;i<3;i++)if(biome.is(id(BIOMES[i])))choice=i;
            if(choice<0)return false;
            for(int x=-8;x<=7;x+=5)for(int z=-8;z<=7;z+=5)
                if(PotatoRegion.contains(level.getBiome(c.offset(x,60,z))))return false;
        }
        int y=floor(level,c);
        if(y<level.getMinBuildHeight()+4||y>level.getMaxBuildHeight()-40)return false;
        return generate(level,c.atY(y),Direction.NORTH,Kind.values()[choice],ctx.random(),ctx.chunkGenerator().getSeaLevel());
    }

    private static int floor(WorldGenLevel level,BlockPos p){
        return level.getHeight(level instanceof net.minecraft.server.level.ServerLevel?Heightmap.Types.OCEAN_FLOOR:
                Heightmap.Types.OCEAN_FLOOR_WG,p.getX(),p.getZ());
    }
    public static boolean generate(WorldGenLevel level,BlockPos origin,Direction front,Kind kind,RandomSource rng,int sea){
        return build(level,origin,front,kind,rng,origin.getY()<sea,null);
    }
    static boolean build(WorldGenLevel level,BlockPos origin,Direction front,Kind kind,RandomSource rng,boolean drowned,BoundingBox clip){
        return build(level,origin,front,kind,rng,drowned,clip,false);
    }
    static boolean build(WorldGenLevel level,BlockPos origin,Direction front,Kind kind,RandomSource rng,boolean drowned,BoundingBox clip,boolean groupedMoai){
        var plan=new Plan(level,origin,front,rng);
        plan.clip=clip;
        switch(kind){
            case CLASSIC,INFDEV,FAULT -> plan.terrain(kind);
            case MOAI -> plan.moai(drowned,groupedMoai&&clip!=null);
            case QANAT -> plan.qanat();
            case DOLMEN -> plan.dolmen();
            case MOSAIC -> plan.mosaic(rng.nextInt(3),rng.nextInt(5));
        }
        return plan.commit();
    }
    record MoaiLayout(int variant,int count) {}
    static MoaiLayout chooseMoaiLayout(RandomSource random,boolean drowned,boolean grouped){
        if(!grouped){
            int variant=drowned?0:random.nextInt(8);
            return new MoaiLayout(variant,variant==1||variant==6?3:1);
        }
        int roll=random.nextInt(100);
        if(roll<70)return new MoaiLayout(drowned||random.nextBoolean()?1:6,roll<35?2:3);
        int variant=drowned?0:switch(random.nextInt(5)){
            case 1->2;
            case 2->3;
            case 3->4;
            case 4->5;
            default->0;
        };
        return new MoaiLayout(variant,1);
    }
    private static final class Plan {
        final WorldGenLevel level;
        final BlockPos root;
        final Direction front;
        final RandomSource rng;
        final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
        final Block rock=ModBlocks.STONE.get(),soil=ModBlocks.DIRT.get(),grass=ModBlocks.GRASS_BLOCK.get();
        BoundingBox clip;
        boolean invalid,picture;
        Plan(WorldGenLevel level,BlockPos root,Direction front,RandomSource rng){
            this.level=level;this.root=root;this.front=front;this.rng=rng;
        }
        BlockPos pos(int x,int y,int z){return root.relative(front.getCounterClockWise(),x).relative(front,z).above(y);}
        int ground(int x,int z){return clip!=null?0:floor(level,pos(x,0,z))-root.getY();}
        void put(int x,int y,int z,Block block){
            var state=block.defaultBlockState();
            if(block instanceof com.foam.relict.prim.SouvenirBlock)state=state.setValue(HorizontalDirectionalBlock.FACING,front);
            if(block instanceof LeavesBlock)state=state.setValue(LeavesBlock.PERSISTENT,true);
            blocks.put(pos(x,y,z),state);
        }
        void fill(int x,int y,int z,int X,int Y,int Z,Block block){
            for(int j=y;j<=Y;j++)for(int i=x;i<=X;i++)for(int k=z;k<=Z;k++)put(i,j,k,block);
        }
        boolean natural(BlockState s){
            return s.is(Blocks.GRASS_BLOCK)||s.is(Blocks.DIRT)||s.is(Blocks.STONE)||s.is(Blocks.SAND)||s.is(rock)||s.is(soil)||s.is(grass)||s.is(ModBlocks.SAND.get())||s.is(ModBlocks.GRAVEL.get())
                    ||s.is(com.foam.relict.expansion.ClassicExpansion.SANDSTONE.get())||s.is(ModBlocks.COAL_ORE.get())
                    ||s.is(ModBlocks.IRON_ORE.get())||s.is(Blocks.SNOW_BLOCK);
        }
        boolean commit(){
            if(invalid||blocks.isEmpty())return false;
            if(clip!=null){
                for(var entry:blocks.entrySet()){
                    var p=entry.getKey();
                    if(!clip.isInside(p)||level.isOutsideBuildHeight(p)||level.getBlockEntity(p)!=null||level.getBlockState(p).is(Blocks.BEDROCK))continue;
                    place(p,entry.getValue());
                }
                return true;
            }
            for(var p:blocks.keySet()){
                if((!picture&&((p.getX()>>4)!=(root.getX()>>4)||(p.getZ()>>4)!=(root.getZ()>>4)))||level.isOutsideBuildHeight(p))return false;
                var s=level.getBlockState(p);
                if(!s.isAir()&&!s.is(Blocks.WATER)&&!natural(s)&&!s.is(Blocks.SHORT_GRASS)&&!s.is(Blocks.SNOW))return false;
            }
            blocks.forEach(this::place);
            return true;
        }
        void place(BlockPos pos,BlockState state){
            level.setBlock(pos,state,2);
            if(state.is(com.foam.relict.restoration.RestorationContent.CHEST.get())
                    &&level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity chest){
                chest.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                        id("chests/statue_cache")),level.getSeed()^pos.asLong());
            }
        }
        void base(int x,int z,int y,Block block){
            if(clip!=null){
                if(!clip.isInside(pos(x,y,z)))return;
                for(int dy=y-1;dy>=y-7;dy--){
                    var at=pos(x,dy,z);
                    if(level.isOutsideBuildHeight(at))break;
                    if(dy<y-1&&level.getBlockState(at).isSolid())break;
                    put(x,dy,z,block);
                }
                return;
            }
            int low=ground(x,z);
            if(Math.abs(low-y)>3||!natural(level.getBlockState(pos(x,low-1,z)))){invalid=true;return;}
            fill(x,Math.min(low-1,y-1),z,x,y-1,z,block);
            fill(x,y,z,x,low-1,z,Blocks.AIR);
        }

        void terrain(Kind kind){
            if(kind==Kind.INFDEV){
                int h=14+rng.nextInt(11);
                for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){
                    int r=x*x+z*z;
                    if(r>34+rng.nextInt(9))continue;
                    int top=h+(x>1?4:0);
                    if(ground(x,z)>h-10){invalid=true;return;}
                    fill(x,h-7+r/6,z,x,top-2,z,rock);
                    put(x,top-1,z,soil);put(x,top,z,grass);
                }
                tree(3,h+5,0);
                return;
            }
            for(int x=-8;x<8;x++)for(int z=-8;z<8;z++){
                int u=root.getX()+x,v=root.getZ()+z;
                var p=new BlockPos(u,root.getY(),v);
                int delta=floor(level,p)-root.getY();
                if(Math.abs(delta)>6||!level.getFluidState(p.above(delta)).isEmpty()||
                        !natural(level.getBlockState(p.above(delta-1)))){invalid=true;return;}
                int top=kind==Kind.CLASSIC?1:(x<0?5:z<0?0:3);
                for(int y=Math.min(delta,top-3);y<Math.max(delta,top);y++){
                    Block b=y>=top?Blocks.AIR:y==top-1?grass:y>=top-3?soil:rock;
                    if(kind==Kind.FAULT&&y==top-1&&rng.nextInt(11)==0)b=rng.nextBoolean()?ModBlocks.COAL_ORE.get():ModBlocks.IRON_ORE.get();
                    blocks.put(p.above(y),b.defaultBlockState());
                }
            }
            if(kind==Kind.CLASSIC){
                tree(-4,1,-3);tree(3,1,4);
                for(int x=-5;x<=4;x+=3)put(x,1,0,x<0?Blocks.POPPY:Blocks.DANDELION);
            }else{
                // Keep the cut and the severed tree aligned with the world-space fault.
                for(int x=-6;x<=5;x++)for(int y=-2;y<(x<0?2:4);y++)for(int z=-2;z<=-1;z++){
                    var p=root.offset(x,y,z);
                    if(!level.getFluidState(p).isEmpty()){invalid=true;return;}
                    blocks.put(p,Blocks.AIR.defaultBlockState());
                }
                for(int y=5;y<8;y++)blocks.put(root.offset(-3,y,3),ModBlocks.OAK_LOG.get().defaultBlockState());
            }
        }
        void tree(int x,int y,int z){
            for(int h=3;h<=5;h++){
                int r=h==5?1:2;
                for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++)
                    if(Math.abs(a)+Math.abs(b)<r*2)put(x+a,y+h,z+b,ModBlocks.OAK_LEAVES.get());
            }
            fill(x,y,z,x,y+4,z,ModBlocks.OAK_LOG.get());
        }

        void moai(boolean drowned,boolean grouped){
            var layout=chooseMoaiLayout(rng,drowned,grouped);
            int variant=layout.variant();
            boolean row=variant==1||variant==6,platform=variant==6,cap=variant==2,fallen=variant==3,quarry=variant==4;
            int y=variant==5?-4:0;
            Block t=Blocks.TUFF,brow=Blocks.POLISHED_TUFF,dark=Blocks.GRAY_TERRACOTTA;
            int count=clip!=null?layout.count():1;
            if(platform&&clip!=null){
                // A ceremonial platform connects the statues to one offering place.
                int halfWidth=count==2?8:12;
                for(int a=-halfWidth;a<=halfWidth;a++)for(int b=-3;b<=6;b++){
                    boolean edge=a==-halfWidth||a==halfWidth||b==-3||b==6;
                    base(a,b,0,edge?brow:Blocks.TUFF_BRICKS);
                    fill(a,0,b,a,0,b,edge?brow:Blocks.TUFF_BRICKS);
                }
                for(int a:new int[]{-halfWidth,halfWidth}){
                    fill(a,1,5,a,2,5,brow);
                    put(a,3,5,Blocks.CHISELED_RED_SANDSTONE);
                }
                base(0,5,0,Blocks.RED_SANDSTONE);
                fill(0,0,5,0,0,5,Blocks.RED_SANDSTONE);
                put(0,1,5,Blocks.CHISELED_RED_SANDSTONE);
            }
            for(int n=0;n<count;n++){
                int x=count==1?0:count==2?(2*n-1)*4:(n-1)*9;
                boolean capped=cap;
                boolean toppled=fallen;
                if(row&&clip!=null&&!drowned){
                    // Every statue in a row rolls its own pose and headwear.
                    int style=rng.nextInt(4);
                    capped=style==1;
                    toppled=style==2;
                }
                for(int a=-4;a<=4;a++)for(int b=-3;b<=3;b++){
                    if(Math.abs(a)+Math.abs(b)>6)continue;
                    if(y==0)base(x+a,b,0,Blocks.TUFF_BRICKS);
                }
                if(toppled){
                    for(int a=-2;a<=2;a++)for(int b=-6;b<=6;b++)base(x+a,b,0,t);
                    fill(x-2,0,-6,x+2,3,6,t);
                    fill(x-2,4,4,x+2,4,4,brow);
                    fill(x-1,4,3,x+1,4,3,dark);
                    fill(x,4,1,x,5,4,brow);
                    fill(x-1,4,-1,x+1,4,-1,dark);
                    fill(x-3,0,-5,x+3,2,-4,Blocks.TUFF_BRICKS);
                    continue;
                }
                fill(x-3,y,-2,x+3,y+1,2,Blocks.TUFF_BRICKS);
                fill(x-3,y+2,-1,x+3,y+3,1,t);
                fill(x-2,y+4,-1,x+2,y+4,1,brow);
                fill(x-1,y+5,-1,x+1,y+6,1,t);
                fill(x-2,y+6,-2,x+2,y+12,1,t);
                fill(x-2,y+7,-1,x+2,y+9,2,t);
                fill(x-1,y+6,2,x+1,y+6,2,brow);
                fill(x-1,y+7,2,x+1,y+7,2,dark);
                for(int side:new int[]{-1,1}){
                    fill(x+side*3,y+8,0,x+side*3,y+10,0,brow);
                    put(x+side,y+10,1,Blocks.BLACKSTONE);
                    put(x+2*side,y+10,1,dark);
                }
                fill(x-2,y+11,2,x+2,y+11,2,brow);
                fill(x,y+9,2,x,y+11,3,brow);
                put(x,y+9,4,t);
                fill(x-1,y+13,-1,x+1,y+13,1,t);
                if(capped){
                    fill(x-2,y+13,-2,x+2,y+14,2,Blocks.RED_SANDSTONE);
                    fill(x-1,y+15,-1,x+1,y+15,1,Blocks.CHISELED_RED_SANDSTONE);
                }
                if(quarry){
                    // Stepped quarry face, a half-carved head and loose cut blocks.
                    for(int a=-6;a<=6;a++){
                        int high=Math.max(3,11-Math.abs(a)+rng.nextInt(2));
                        for(int b=-6;b<=-3;b++){
                            Block wall=b==-3?brow:(Math.abs(a)%3==0?rock:t);
                            fill(x+a,0,b,x+a,high,b,wall);
                        }
                    }
                    int hx=x+4;
                    fill(hx-2,1,-5,hx+2,4,-4,t);
                    fill(hx-2,5,-5,hx+2,5,-4,brow);
                    fill(hx-1,3,-3,hx-1,3,-3,dark);
                    fill(hx+1,3,-3,hx+1,3,-3,dark);
                    fill(hx,3,-3,hx,5,-3,brow);
                    for(int a=-6;a<=6;a++)for(int b=3;b<=5;b++){
                        if(rng.nextInt(7)!=0)continue;
                        base(x+a,b,0,t);
                        fill(x+a,0,b,x+a,0,b,t);
                    }
                    base(x+6,1,0,brow);
                    fill(x+6,0,1,x+6,2,1,brow);
                    put(x+6,3,1,dark);
                }
            }
            if(!drowned&&rng.nextInt(3)!=0){
                int x=count==2?0:4,z=count==2?4:2;
                base(x,z,0,t);
                put(x,0,z,cap?PrimContent.RED_HAT_MOAI.get():variant==5||fallen?
                        PrimContent.MOSSY_MOAI.get():PrimContent.MOAI.get());
            }
            // One concealed cache inside a statue, including buried and toppled variants.
            if(rng.nextInt(4)!=0){
                int cacheX=count==2?(rng.nextBoolean()?-4:4):0;
                put(cacheX,y-1,0,Blocks.TUFF_BRICKS);
                put(cacheX,y,0,com.foam.relict.restoration.RestorationContent.CHEST.get());
                put(cacheX,y+1,0,Blocks.AIR);
            }
        }

        void qanat(){
            Block lining=TempleContent.CUT.get();
            // Brick jacket around the water prevents caves or loose sand draining the gallery.
            int length=clip==null?7:12;
            for(int x=-length;x<=length;x++){
                for(int z=-2;z<=2;z++){
                    int h=ground(x,z);
                    if(clip==null&&(Math.abs(h)>3||!level.getFluidState(pos(x,h,z)).isEmpty())){invalid=true;return;}
                }
                fill(x,-9,-2,x,-5,2,lining);
                if(Math.abs(x)==length)continue;
                fill(x,-7,-1,x,-6,1,Blocks.AIR);
                put(x,-8,0,Blocks.WATER);
            }
            for(int x:clip==null?new int[]{-5,0,5}:new int[]{-10,-5,0,5,10}){
                int top=ground(x,0);
                if(clip!=null&&clip.isInside(pos(x,0,0)))top=Math.clamp(floor(level,pos(x,0,0))-root.getY(),0,4);
                for(int i=-1;i<=1;i++)for(int k=-1;k<=1;k++){
                    if(i==0&&k==0)continue;
                    int rim=Math.max(top,ground(x+i,k));
                    fill(x+i,-5,k,x+i,rim-1,k,lining);
                    if(k!=1)put(x+i,rim,k,ClassicExpansion.SANDSTONE_SLAB.get());
                }
                fill(x,-5,0,x,top,0,Blocks.AIR);
                if(x==0){
                    for(int y=-5;y<top;y++)blocks.put(pos(x,y,0),Blocks.LADDER.defaultBlockState()
                            .setValue(LadderBlock.FACING,front));
                }else if(rng.nextBoolean())put(x,-6,1,ClassicExpansion.SANDSTONE.get());
            }
            if(rng.nextBoolean()){
                fill(-3,-8,2,3,-5,6,lining);
                fill(-2,-7,2,2,-6,5,Blocks.AIR);
                put(-2,-7,5,Blocks.CRAFTING_TABLE);
                put(2,-7,5,Blocks.LANTERN);
                put(0,-7,5,Blocks.BARREL);
            }
        }

        void dolmen(){
            int style=rng.nextInt(6);
            Block slab=style==1?Blocks.MOSSY_COBBLESTONE:Blocks.ANDESITE;
            int y=style==2?-1:0;
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)base(x,z,0,grass);
            if(style==0){
                fill(-2,-5,-2,2,-1,2,Blocks.MOSSY_STONE_BRICKS);
                fill(-1,-4,-1,1,-2,1,Blocks.AIR);
                put(0,-4,0,Blocks.CHISELED_STONE_BRICKS);
                put(0,-1,1,Blocks.GRAVEL);
            }
            for(int x:new int[]{-3,3})for(int z=-2;z<=2;z++){
                base(x,z,0,rock);
                if(style!=3||x<0)fill(x,y,z,x,y+(Math.abs(z)==2?1:2),z,Blocks.TUFF);
            }
            fill(-2,y,-1,-2,y+2,1,slab);
            fill(-1,y,-2,1,y+2,-2,slab);
            if(style==3){
                fill(1,0,-1,2,0,1,slab);
                fill(-1,1,-1,2,1,2,slab);
            }else{
                fill(2,y,-1,2,y+2,1,slab);
                fill(-2,y+3,-2,2,y+3,2,slab);
                for(int i=-2;i<=2;i++){
                    put(i,y+3,3,Blocks.TUFF);
                    put(i,y+3,-3,Blocks.TUFF);
                    put(i,y+4,0,Blocks.ANDESITE_SLAB);
                }
                put(2,y+3,2,Blocks.AIR);
            }
        }

        // Original 13-pixel motifs: an eclipse, a sprouting acorn, and a golden fish.
        private static final String[][] ART={
            {".....###.....","...##ooo##...","..#oo###oo#..",".#oo#...#oo#.",".#o#.....#o#.","#oo#.....#oo#",
             "#oo#..*..#oo#","#oo#.....#oo#",".#oo#...#oo#.",".#ooo###ooo#.","..#ooooooo#..","...##ooo##...",".....###....."},
            {".......####..","..###.#***#..","..#**#**##...","...##o##.....",".....#o#.....","...#######...",
             "..#ooooooo#..",".###########.","..#oo***oo#..","..#oo**ooo#..","...#ooooo#...","....#ooo#....",".....###....."},
            {".............","......##.....","....##o#.....","...#ooo####.#",".##oo**ooo##o","#o#oo***ooo#o",
             "#ooooo**oooo#","#oooo**oooo#o",".##ooooooo##o","...##oo####.#",".....##......",".............","............."}
        };
        void mosaic(int design,int wear){
            var pigment=new Block[]{Blocks.ORANGE_WOOL,Blocks.BROWN_WOOL,Blocks.YELLOW_WOOL};
            var light=new Block[]{Blocks.WHITE_WOOL,Blocks.LIME_WOOL,Blocks.ORANGE_WOOL};
            for(int x=-6;x<=6;x++){
                if(wear!=0){
                    if(!picture)base(x,0,0,rock);
                    put(x,0,0,ModBlocks.OAK_PLANKS.get());
                    if(Math.abs(x)==3)fill(x,1,0,x,5,0,ModBlocks.OAK_LOG.get());
                }
                for(int y=0;y<13;y++){
                    char c=ART[design][12-y].charAt(x+6);
                    if(c=='.'||(wear==1&&y>7+x/2)||(wear==2&&rng.nextInt(7)==0))continue;
                    Block b=c=='#'?Blocks.BLACK_WOOL:c=='o'?pigment[design]:light[design];
                    if(wear==0){
                        int h=ground(x,y-6);
                        if(Math.abs(h)>2){invalid=true;return;}
                        put(x,h-1,y-6,b);
                    }else put(x,y+1,0,b);
                }
            }
        }
    }
}
