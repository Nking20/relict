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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class OldWorldMap extends MapItem {
    public static final int SIZE=128, SCALE=32, WIDTH=SIZE*SCALE;
    private static final int MAX_MARKS=96;
    public static final int MAX_NAME=32;
    private static final Set<String> PUBLIC=Set.of("old_village","notch_manor","brick_pyramid","old_desert_temple",
            "classic_jungle_temple","old_stone_tower","lumber_mill","rail_depot","coast_light","moai","dolmen",
            "sphinx","shadow_lodge","human_manor","human_hamlet","human_mining_house","gobekli_tepe",
            "sun_gate","stonehenge","obelisk","tiwanaku_sun_gate");
    private static final DeferredRegister<MapDecorationType> ICONS=DeferredRegister.create(Registries.MAP_DECORATION_TYPE,RelictMod.MODID);
    private static final Map<String,Holder<MapDecorationType>> GLYPHS=new HashMap<>();
    static {
        for(String kind:List.of("moai","stonehenge","sphinx","manor","album","wonder","lodge","site"))
            GLYPHS.put(kind,ICONS.register("survey_"+kind,()->new MapDecorationType(
                    ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"survey_"+kind),true,-1,false,false)));
    }
    public static void register(IEventBus modBus){ICONS.register(modBus);}
    private static final byte[] PALETTE={0,MapColor.WATER.getPackedId(MapColor.Brightness.NORMAL),
            MapColor.SAND.getPackedId(MapColor.Brightness.HIGH),MapColor.SNOW.getPackedId(MapColor.Brightness.NORMAL),
            MapColor.PLANT.getPackedId(MapColor.Brightness.LOW),MapColor.COLOR_PURPLE.getPackedId(MapColor.Brightness.LOWEST),
            MapColor.STONE.getPackedId(MapColor.Brightness.NORMAL),MapColor.GRASS.getPackedId(MapColor.Brightness.NORMAL)};
    public OldWorldMap(Properties properties){super(properties);}

    public static int origin(int coordinate){return Math.floorDiv(coordinate,WIDTH)*WIDTH;}
    private static int pixel(int base,int position){return Math.floorDiv(position-base,SCALE);}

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
        data.project(display,level);
        return display;
    }

    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,List<Component> tooltip,TooltipFlag flag){
        tooltip.add(Component.translatable("message.relict.survey.size"));
        if(surveyId(stack)!=null)tooltip.add(Component.translatable("message.relict.survey.marker_usage"));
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
            view.addDecoration(MapDecorationTypes.PLAYER,level,key,(player.getX()-data.x)/SCALE-64,
                    (player.getZ()-data.z)/SCALE-64,player.getYRot(),null);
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

    @Override public InteractionResult useOn(UseOnContext context){
        if(!context.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)
                ||!context.getLevel().getBlockState(context.getClickedPos()).is(com.foam.relict.registry.ModBlocks.OLD_ALBUM.get())
                ||surveyId(context.getItemInHand())==null)return InteractionResult.PASS;
        if(context.getLevel().isClientSide)return InteractionResult.SUCCESS;
        if(!(context.getLevel() instanceof ServerLevel level))return InteractionResult.PASS;
        if(!(context.getPlayer() instanceof ServerPlayer player))return InteractionResult.PASS;
        var data=sheet(player,context.getItemInHand(),false);
        if(data==null)return InteractionResult.PASS;
        var position=context.getClickedPos();
        var gate=com.foam.relict.block.AlbumGate.openAt(level,position);
        if(gate!=null)position=gate.base();
        var custom=context.getItemInHand().get(DataComponents.CUSTOM_NAME);
        if(data.editAlbum(position.getX()-data.x,position.getZ()-data.z,player.isShiftKeyDown(),custom==null?"":custom.getString())){
            display(level,context.getItemInHand(),data);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    public static void markGate(ServerPlayer player,ServerLevel level,BlockPos album){
        if(!level.dimension().equals(OldWorldKeys.OLD_WORLD))return;
        // Inventory and offhand only; don't mark maps the player did not actually carry.
        for(int i=0;i<player.getInventory().getContainerSize();i++){
            var data=sheet(player,player.getInventory().getItem(i),false);
            if(data!=null){data.mark(album,"album");display(level,player.getInventory().getItem(i),data);}
        }
    }

    public record Mark(int x,int z,String kind,String name,int exactX,int exactZ){
        public Mark(int x,int z,String kind){this(x,z,kind,"",x*SCALE,z*SCALE);}
    }
    static String cleanName(String raw){
        var clean=new StringBuilder();
        raw.codePoints().filter(c->!Character.isISOControl(c)&&Character.getType(c)!=Character.FORMAT&&c!=0xa7)
                .limit(MAX_NAME).forEach(clean::appendCodePoint);
        var value=clean.toString().strip();
        int end=Math.min(value.length(),MAX_NAME);
        if(end<value.length()&&Character.isHighSurrogate(value.charAt(end-1)))end--;
        return value.substring(0,end);
    }
    static final class Data extends SavedData{
        final int x,z;
        MapId displayId;
        private MapItemSavedData projected;
        private List<Mark> lastMarks=List.of();
        private boolean needsColors=true;
        private final Set<UUID> displayedPlayers=new HashSet<>();
        byte[] colors=new byte[SIZE*SIZE];
        final List<Mark> marks=new ArrayList<>();
        Data(int x,int z){this.x=x;this.z=z;}
        boolean contains(int x,int z){return x>=0&&z>=0&&x<SIZE&&z<SIZE;}
        void mark(BlockPos at,String kind){
            int px=pixel(x,at.getX()),pz=pixel(z,at.getZ());
            if(!contains(px,pz)||marks.size()>=MAX_MARKS)return;
            var entry=new Mark(px,pz,kind,"",at.getX()-x,at.getZ()-z);
            if(marks.stream().anyMatch(m->m.exactX==entry.exactX&&m.exactZ==entry.exactZ&&m.kind.equals(kind)))return;
            marks.add(entry);setDirty();
        }
        boolean editAlbum(int x,int z,boolean delete,String raw){
            if(!contains(Math.floorDiv(x,SCALE),Math.floorDiv(z,SCALE)))return false;
            for(int i=0;i<marks.size();i++){
                var mark=marks.get(i);
                if(mark.exactX!=x||mark.exactZ!=z||!mark.kind.equals("album"))continue;
                if(delete)marks.remove(i);
                else marks.set(i,new Mark(mark.x,mark.z,"album",cleanName(raw),x,z));
                setDirty();
                return true;
            }
            return false;
        }
        void project(MapItemSavedData map,ServerLevel level){
            if(projected!=map){lastMarks=List.of();needsColors=true;projected=map;}
            if(needsColors){
                for(int i=0;i<colors.length;i++)map.updateColor(i%SIZE,i/SIZE,PALETTE[colors[i]&7]);
                needsColors=false;
            }
            if(!lastMarks.equals(marks)){
                for(var mark:lastMarks)map.removeDecoration(markerKey(mark));
                for(var mark:marks){
                    String icon=switch(mark.kind){
                        case "moai","stonehenge","sphinx","album" -> mark.kind;
                        case "notch_manor","human_manor" -> "manor";
                        case "gobekli_tepe","sun_gate","tiwanaku_sun_gate","obelisk" -> "wonder";
                        case "shadow_lodge" -> "lodge";
                        default -> "site";
                    };
                    var name=mark.name.isEmpty()?Component.translatable("survey.relict."+mark.kind):Component.literal(mark.name);
                    map.addDecoration(GLYPHS.get(icon),level,markerKey(mark),
                            Math.clamp(mark.exactX/(double)SCALE-64,-63.0,63.0),Math.clamp(mark.exactZ/(double)SCALE-64,-63.0,63.0),0,name);
                }
                lastMarks=List.copyOf(marks);
            }
        }
        private static String markerKey(Mark mark){return "relict_survey/"+mark.kind+"/"+mark.exactX+"/"+mark.exactZ;}
        void survey(ServerPlayer player){
            var level=player.serverLevel();var chunks=level.getChunkSource();
            int px=pixel(x,player.getBlockX()),pz=pixel(z,player.getBlockZ());
            for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){
                int cellX=px+dx,cellZ=pz+dz;
                if(!contains(cellX,cellZ))continue;
                int bx=x+cellX*SCALE+SCALE/2,bz=z+cellZ*SCALE+SCALE/2;
                var chunk=chunks.getChunkNow(bx>>4,bz>>4);
                if(chunk==null)continue;
                var at=new BlockPos(bx,chunk.getHeight(Heightmap.Types.WORLD_SURFACE,bx&15,bz&15),bz);
                var biome=chunk.getNoiseBiome(bx>>2,at.getY()>>2,bz>>2);
                String path=biome.unwrapKey().map(k->k.location().getPath()).orElse("");
                byte color=(byte)(path.contains("ocean")||path.contains("river")?1:path.contains("desert")?2:
                        path.contains("snow")?3:path.contains("forest")||path.contains("jungle")||path.contains("woods")?4:
                        path.contains("eternal_night")||path.contains("endless_night")?5:path.contains("mountain")?6:7);
                int index=cellX+cellZ*SIZE;
                if(colors[index]!=color){colors[index]=color;needsColors=true;setDirty();}
            }
            var structures=level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            int cx=player.getBlockX()>>4,cz=player.getBlockZ()>>4;
            for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){
                var chunk=chunks.getChunkNow(cx+dx,cz+dz);
                if(chunk==null)continue;
                chunk.getAllStarts().forEach((s,start)->{
                    var key=structures.getKey(s);
                    if(key!=null&&key.getNamespace().equals(RelictMod.MODID)&&PUBLIC.contains(key.getPath())&&start.isValid())
                        mark(start.getBoundingBox().getCenter(),key.getPath());
                });
            }
        }
        @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider ignored){
            tag.putInt("X",x);tag.putInt("Z",z);tag.putByteArray("Colors",colors);if(displayId!=null)tag.putInt("DisplayId",displayId.id());
            var list=new net.minecraft.nbt.ListTag();
            for(var mark:marks){
                var n=new CompoundTag();n.putInt("X",mark.x);n.putInt("Z",mark.z);n.putInt("ExactX",mark.exactX);n.putInt("ExactZ",mark.exactZ);n.putString("Kind",mark.kind);if(!mark.name.isEmpty())n.putString("Name",mark.name);list.add(n);
            }
            tag.put("Marks",list);return tag;
        }
        static Data load(CompoundTag tag,HolderLookup.Provider ignored){
            var data=new Data(tag.getInt("X"),tag.getInt("Z"));
            if(tag.contains("DisplayId",3))data.displayId=new MapId(tag.getInt("DisplayId"));
            var colors=tag.getByteArray("Colors");
            if(colors.length==SIZE*SIZE)data.colors=colors;
            var list=tag.getList("Marks",10);
            for(int n=0;n<Math.min(MAX_MARKS,list.size());n++){
                var m=list.getCompound(n);int x=m.getInt("X"),z=m.getInt("Z");String k=m.getString("Kind");
                int ex=m.contains("ExactX")?m.getInt("ExactX"):x*SCALE,ez=m.contains("ExactZ")?m.getInt("ExactZ"):z*SCALE;
                if(data.contains(x,z)&&Math.floorDiv(ex,SCALE)==x&&Math.floorDiv(ez,SCALE)==z&&(k.equals("album")||PUBLIC.contains(k)))data.marks.add(new Mark(x,z,k,k.equals("album")?cleanName(m.getString("Name")):"",ex,ez));
            }
            return data;
        }
    }

}
