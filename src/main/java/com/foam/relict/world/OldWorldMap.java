package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModItems;
import java.util.*;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.network.chat.Component;


import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.world.level.saveddata.maps.*;
import net.minecraft.world.level.material.MapColor;

import net.minecraft.world.entity.decoration.ItemFrame;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class OldWorldMap extends MapItem {
    public static final int SIZE=128, SCALE=8, WIDTH=SIZE*SCALE, LEGACY_SCALE=32;
    private static final int PREVIOUS_SCALE=16, REVEAL_RADIUS=128;
    private static int storedScale(int scale){return scale==SCALE||scale==PREVIOUS_SCALE?scale:LEGACY_SCALE;}
    private static final int MAX_MARKS=96;
    private static final Set<String> PUBLIC=Set.of("old_village","notch_manor","brick_pyramid","old_desert_temple",
            "classic_jungle_temple","old_stone_tower","lumber_mill","rail_depot","coast_light","moai","dolmen",
            "sphinx","shadow_lodge","human_manor","human_hamlet","human_mining_house","gobekli_tepe",
            "sun_gate","stonehenge","obelisk","tiwanaku_sun_gate","newgrange","petra","great_zimbabwe","nan_madol",
            "ruined_album_gate","black_steve_camp","abandoned_stable");
    private static final DeferredRegister<MapDecorationType> ICONS=DeferredRegister.create(Registries.MAP_DECORATION_TYPE,RelictMod.MODID);
    private static final Map<String,Holder<MapDecorationType>> GLYPHS=new HashMap<>();
    static {
        for(String kind:java.util.stream.Stream.concat(PUBLIC.stream(),java.util.stream.Stream.of("album")).sorted().toList())
            GLYPHS.put(kind,ICONS.register("survey_"+kind,()->new MapDecorationType(
                    ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"survey_"+kind),true,-1,false,false)));
    }
    public static void register(IEventBus modBus){ICONS.register(modBus);}
    private static final byte[] PALETTE={0,MapColor.WATER.getPackedId(MapColor.Brightness.NORMAL),
            MapColor.SAND.getPackedId(MapColor.Brightness.HIGH),MapColor.SNOW.getPackedId(MapColor.Brightness.NORMAL),
            MapColor.PLANT.getPackedId(MapColor.Brightness.LOW),MapColor.COLOR_PURPLE.getPackedId(MapColor.Brightness.LOWEST),
            MapColor.STONE.getPackedId(MapColor.Brightness.NORMAL),MapColor.GRASS.getPackedId(MapColor.Brightness.NORMAL)};
    public OldWorldMap(Properties properties){super(properties);}

    public static int origin(int coordinate){return coordinate-WIDTH/2;}


    private static Data sheet(ServerPlayer player,ItemStack stack,boolean create){
        if(!stack.is(ModItems.OLD_WORLD_MAP.get()))return null;
        UUID id=surveyId(stack);
        var storage=player.server.overworld().getDataStorage();
        if(id!=null)return sheet(player.serverLevel(),stack);
        if(!create||!player.serverLevel().dimension().equals(OldWorldKeys.OLD_WORLD))return null;
        id=UUID.randomUUID();
        var idForTag=id;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putUUID("Survey",idForTag));
        var data=new Data(origin(player.getBlockX()),origin(player.getBlockZ()));
        storage.set("relict_survey_"+id,data);
        data.setDirty();
        return data;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(player instanceof ServerPlayer server){
            var data=sheet(server,stack,true);
            if(data==null){
                player.displayClientMessage(Component.translatable("message.relict.survey.unbound"),true);
                return InteractionResultHolder.fail(stack);
            }
            if(player.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(stack);
            player.getCooldowns().addCooldown(this,10);
            var spare=player.getOffhandItem();
            if(hand==InteractionHand.MAIN_HAND&&player.isShiftKeyDown()&&spare.is(this)
                    &&!spare.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().hasUUID("Survey")){
                display(server.serverLevel(),stack,data);
                var copy=stack.copyWithCount(1);
                spare.shrink(1);
                if(spare.isEmpty())player.setItemInHand(InteractionHand.OFF_HAND,copy);
                else if(!player.addItem(copy))player.drop(copy,false);
                return InteractionResultHolder.consume(stack);
            }
            if(server.serverLevel().dimension().equals(OldWorldKeys.OLD_WORLD))data.survey(server);
            display(server.serverLevel(),stack,data);
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }

    private static UUID surveyId(ItemStack stack){
        if(!stack.is(ModItems.OLD_WORLD_MAP.get()))return null;
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        return tag.hasUUID("Survey")?tag.getUUID("Survey"):null;
    }

    private static Data sheet(ServerLevel level,ItemStack stack){
        UUID id=surveyId(stack);
        return id==null?null:level.getServer().overworld().getDataStorage()
                .get(new SavedData.Factory<>(()->new Data(0,0),Data::load),"relict_survey_"+id);
    }

    private static MapItemSavedData display(ServerLevel level,ItemStack stack,Data data){
        var overworld=level.getServer().overworld();
        var id=data.displayId;
        var display=id==null?null:overworld.getMapData(id);
        if(display==null){
            if(id==null){id=overworld.getFreeMapId(); data.displayId=id;data.setDirty();}
            display=MapItemSavedData.createFresh(0,0,(byte)0,false,false,OldWorldKeys.OLD_WORLD).locked();
            overworld.setMapData(id,display);
        }
        if(!id.equals(stack.get(DataComponents.MAP_ID)))stack.set(DataComponents.MAP_ID,id);
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(tag.getInt("SurveyScale")!=data.scale)
            CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putInt("SurveyScale",data.scale));
        data.project(display,level);
        return display;
    }

    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,List<Component> tooltip,TooltipFlag flag){
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        int scale=surveyId(stack)!=null?storedScale(tag.getInt("SurveyScale")):SCALE;
        tooltip.add(Component.translatable("message.relict.survey.size",SIZE*scale,scale));
    }

    @Override public void onCraftedPostProcess(ItemStack stack,Level level){
        stack.remove(DataComponents.MAP_POST_PROCESSING);
    }

    @Override protected MapItemSavedData getCustomMapData(ItemStack stack,Level level){
        if(level instanceof ServerLevel server){
            var data=sheet(server,stack);
            return data==null?null:display(server,stack,data);
        }
        return super.getCustomMapData(stack,level);
    }

    @Override public void inventoryTick(ItemStack stack,Level level,Entity entity,int slot,boolean selected){
        if(!(entity instanceof ServerPlayer player))return;
        var data=sheet(player,stack,false);
        if(data==null)return;
        boolean held=selected||player.getOffhandItem()==stack;
        boolean here=level.dimension().equals(OldWorldKeys.OLD_WORLD);
        var id=surveyId(stack);
        boolean sheetHeld=here&&(id.equals(surveyId(player.getMainHandItem()))||id.equals(surveyId(player.getOffhandItem())));
        if(held&&here&&player.tickCount%40==0)data.survey(player);
        var view=display(player.serverLevel(),stack,data);
        view.tickCarriedBy(player,stack);
        if(held&&here){
            var key=player.getName().getString();
            view.addDecoration(MapDecorationTypes.PLAYER,level,key,(player.getX()-data.x)/data.scale-64,
                    (player.getZ()-data.z)/data.scale-64,player.getYRot(),null);
            data.displayedPlayers.add(player.getUUID());
        }else if(!sheetHeld&&data.displayedPlayers.remove(player.getUUID()))view.removeDecoration(player.getName().getString());
    }

    public static void onFrameJoin(EntityJoinLevelEvent event){
        if(event.getEntity() instanceof ItemFrame frame&&event.getLevel() instanceof ServerLevel server){
            var stack=frame.getItem();
            var data=sheet(server,stack);
            if(data!=null){
                var copy=stack.copy();
                display(server,copy,data);
                if(!Objects.equals(copy.get(DataComponents.MAP_ID),stack.get(DataComponents.MAP_ID)))frame.setItem(copy,false);
            }
        }
    }

    public static void onFrameInteract(PlayerInteractEvent.EntityInteract event){
        if(event.getTarget() instanceof ItemFrame&&event.getEntity() instanceof ServerPlayer player){
            var stack=event.getItemStack();var data=sheet(player,stack,false);
            if(data!=null)display(player.serverLevel(),stack,data);
        }
    }

    public static void markGate(ServerPlayer player,ServerLevel level,BlockPos album){
        if(!level.dimension().equals(OldWorldKeys.OLD_WORLD))return;
        // Inventory and offhand only; don't mark maps the player did not actually carry.
        for(int i=0;i<player.getInventory().getContainerSize();i++){
            var data=sheet(player,player.getInventory().getItem(i),false);
            if(data!=null){data.mark(album,"album");display(level,player.getInventory().getItem(i),data);}
        }
    }

    public record Mark(int x,int z,String kind,int exactX,int exactZ){}
    static final class Data extends SavedData{
        final int x,z,scale;
        MapId displayId;
        private MapItemSavedData projected;
        private List<Mark> lastMarks=List.of();
        private final BitSet changedColors=new BitSet(SIZE*SIZE);
        private final Set<UUID> displayedPlayers=new HashSet<>();
        byte[] colors=new byte[SIZE*SIZE];
        final List<Mark> marks=new ArrayList<>();
        Data(int x,int z){this(x,z,SCALE);}
        Data(int x,int z,int scale){this.x=x;this.z=z;this.scale=scale;}
        int pixel(int base,int position){return Math.floorDiv(position-base,scale);}
        boolean contains(int x,int z){return x>=0&&z>=0&&x<SIZE&&z<SIZE;}
        void mark(BlockPos at,String kind){
            int px=pixel(x,at.getX()),pz=pixel(z,at.getZ());
            if(!contains(px,pz)||marks.size()>=MAX_MARKS||!GLYPHS.containsKey(kind))return;
            var entry=new Mark(px,pz,kind,at.getX()-x,at.getZ()-z);
            if(marks.stream().anyMatch(m->m.exactX==entry.exactX&&m.exactZ==entry.exactZ&&m.kind.equals(kind)))return;
            marks.add(entry);setDirty();
        }
        void project(MapItemSavedData map,ServerLevel level){
            if(projected!=map){lastMarks=List.of();changedColors.set(0,colors.length);projected=map;}
            for(int i=changedColors.nextSetBit(0);i>=0;i=changedColors.nextSetBit(i+1))
                map.updateColor(i%SIZE,i/SIZE,PALETTE[colors[i]&7]);
            changedColors.clear();
            if(!lastMarks.equals(marks)){
                for(var mark:lastMarks)map.removeDecoration(markerKey(mark));
                var occupied=new HashSet<Integer>();
                // Stable order and bounded display offsets only; never alter the saved landmark coordinates.
                var ordered=marks.stream().sorted(Comparator.comparingInt(Mark::exactX)
                        .thenComparingInt(Mark::exactZ).thenComparing(Mark::kind)).toList();
                for(var mark:ordered){
                    double bx=mark.exactX/(double)scale-64,bz=mark.exactZ/(double)scale-64;
                    var position=placePin(bx,bz,occupied);
                    map.addDecoration(GLYPHS.get(mark.kind),level,markerKey(mark),position[0],position[1],0,null);
                }
                lastMarks=List.copyOf(marks);
            }
        }
        private static final int[][] PIN_OFFSETS={{0,0},{2,0},{0,2},{-2,0},{0,-2},{2,2},{-2,2},{-2,-2},{2,-2}};
        static double[] placePin(double baseX,double baseZ,Set<Integer> occupied){
            double x=Math.clamp(baseX,-63,63),z=Math.clamp(baseZ,-63,63);
            for(var offset:PIN_OFFSETS){
                double dx=Math.clamp(x+offset[0],-63,63),dz=Math.clamp(z+offset[1],-63,63);
                // MapItemSavedData rounds virtual positions to signed half-pixel map coordinates.
                int u=(int)(dx*2+.5),v=(int)(dz*2+.5);
                if(occupied.add((u+128)*256+v+128))return new double[]{dx,dz};
            }
            return new double[]{x,z};
        }
        private static String markerKey(Mark mark){return "relict_survey/"+mark.kind+"/"+mark.exactX+"/"+mark.exactZ;}
        void survey(ServerPlayer player){
            var level=player.serverLevel();var chunks=level.getChunkSource();
            int px=pixel(x,player.getBlockX()),pz=pixel(z,player.getBlockZ());
            var structures=level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            int radius=REVEAL_RADIUS/scale;
            for(int dz=-radius;dz<=radius;dz++)for(int dx=-radius;dx<=radius;dx++){
                int cellX=px+dx,cellZ=pz+dz;
                if(!contains(cellX,cellZ))continue;
                int bx=x+cellX*scale+scale/2,bz=z+cellZ*scale+scale/2;
                if(Math.hypot(bx-player.getX(),bz-player.getZ())>REVEAL_RADIUS)continue;
                var chunk=chunks.getChunkNow(bx>>4,bz>>4);
                if(chunk==null)continue;
                var at=new BlockPos(bx,chunk.getHeight(Heightmap.Types.WORLD_SURFACE,bx&15,bz&15),bz);
                var biome=chunk.getNoiseBiome(bx>>2,at.getY()>>2,bz>>2);
                String path=biome.unwrapKey().map(k->k.location().getPath()).orElse("");
                byte color=(byte)(path.contains("ocean")||path.contains("river")?1:path.contains("desert")?2:
                        path.contains("snow")?3:path.contains("forest")||path.contains("jungle")||path.contains("woods")?4:
                        path.contains("eternal_night")||path.contains("endless_night")?5:path.contains("mountain")?6:7);
                int index=cellX+cellZ*SIZE;
                if(colors[index]!=color){colors[index]=color;changedColors.set(index);setDirty();}
            }
            for(int cz=(player.getBlockZ()-REVEAL_RADIUS)>>4;cz<=(player.getBlockZ()+REVEAL_RADIUS)>>4;cz++){
                for(int cx=(player.getBlockX()-REVEAL_RADIUS)>>4;cx<=(player.getBlockX()+REVEAL_RADIUS)>>4;cx++){
                    double nearestX=Math.clamp(player.getX(),cx*16.0,cx*16.0+16);
                    double nearestZ=Math.clamp(player.getZ(),cz*16.0,cz*16.0+16);
                    if(Math.hypot(nearestX-player.getX(),nearestZ-player.getZ())>REVEAL_RADIUS)continue;
                    var chunk=chunks.getChunkNow(cx,cz);
                    if(chunk!=null)scanStarts(structures,chunk);
                }
            }
        }
        private void scanStarts(Registry<net.minecraft.world.level.levelgen.structure.Structure> structures,
                net.minecraft.world.level.chunk.ChunkAccess chunk){
            chunk.getAllStarts().forEach((structure,start)->{
                var key=structures.getKey(structure);
                if(key!=null&&key.getNamespace().equals(RelictMod.MODID)&&PUBLIC.contains(key.getPath())&&start.isValid())
                    mark(start.getBoundingBox().getCenter(),key.getPath());
            });
        }
        @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider ignored){
            tag.putInt("Scale",scale);tag.putInt("X",x);tag.putInt("Z",z);tag.putByteArray("Colors",colors);if(displayId!=null)tag.putInt("DisplayId",displayId.id());
            var list=new net.minecraft.nbt.ListTag();
            for(var mark:marks){
                var n=new CompoundTag();n.putInt("X",mark.x);n.putInt("Z",mark.z);n.putInt("ExactX",mark.exactX);n.putInt("ExactZ",mark.exactZ);n.putString("Kind",mark.kind);list.add(n);
            }
            tag.put("Marks",list);return tag;
        }
        static Data load(CompoundTag tag,HolderLookup.Provider ignored){
            var data=new Data(tag.getInt("X"),tag.getInt("Z"),storedScale(tag.getInt("Scale")));
            if(tag.contains("DisplayId",3))data.displayId=new MapId(tag.getInt("DisplayId"));
            var colors=tag.getByteArray("Colors");
            if(colors.length==SIZE*SIZE)data.colors=colors;
            var list=tag.getList("Marks",10);
            for(int n=0;n<Math.min(MAX_MARKS,list.size());n++){
                var m=list.getCompound(n);int x=m.getInt("X"),z=m.getInt("Z");String k=m.getString("Kind");
                int ex=m.contains("ExactX")?m.getInt("ExactX"):x*data.scale,ez=m.contains("ExactZ")?m.getInt("ExactZ"):z*data.scale;
                if(data.contains(x,z)&&Math.floorDiv(ex,data.scale)==x&&Math.floorDiv(ez,data.scale)==z&&(k.equals("album")||PUBLIC.contains(k)))data.marks.add(new Mark(x,z,k,ex,ez));
            }
            return data;
        }
    }

}
